#!/usr/bin/env python3
"""Work with WishlistApp's OpenProject queue and its GitHub pull requests."""

import argparse
import base64
from dataclasses import dataclass
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import shlex
import subprocess
import sys
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlencode, urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener


NEW = "New"
IN_PROGRESS = "In progress"
REVIEW = "Review"
CLOSED = "Closed"
ACTIVE = {IN_PROGRESS, REVIEW}
WORK_TYPES = {"Task", "Feature"}


class DeliveryError(Exception):
    pass


@dataclass(frozen=True)
class Config:
    origin: str
    project: str
    repository: str

    @classmethod
    def load(cls):
        path = Path(__file__).resolve().parents[1] / "agents" / "task-source.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        if data.get("kind") != "openproject":
            raise DeliveryError("Configure the OpenProject source in agents/task-source.json")
        origin = data["url"].rstrip("/")
        parsed = urlsplit(origin)
        if (parsed.scheme != "https" or not parsed.hostname or parsed.username is not None
                or parsed.password is not None or parsed.path or parsed.query or parsed.fragment
                or parsed.port == 0 or any(character.isspace() for character in origin)):
            raise DeliveryError("The OpenProject URL must be an HTTPS origin")
        slug = r"[A-Za-z0-9][A-Za-z0-9_.-]*"
        if not re.fullmatch(slug, data["project"]) or not re.fullmatch(f"{slug}/{slug}", data["repository"]):
            raise DeliveryError("Configure a project identifier and a GitHub owner/repository")
        return cls(origin, data["project"], data["repository"])

    def token(self):
        token = os.environ.get("OPENPROJECT_TOKEN")
        if token:
            return token
        path = Path.home() / ".codex" / f"{urlsplit(self.origin).hostname}.env"
        if path.is_file():
            for line in path.read_text(encoding="utf-8").splitlines():
                key, separator, value = line.strip().removeprefix("export ").partition("=")
                if separator and key.strip() == "OPENPROJECT_TOKEN":
                    fields = shlex.split(value, comments=True)
                    if len(fields) == 1:
                        return fields[0]
                    break
        raise DeliveryError(f"Supply OPENPROJECT_TOKEN for {self.origin} in the environment or {path}")


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class OpenProject:
    def __init__(self, config):
        self.config = config
        credential = base64.b64encode(f"apikey:{config.token()}".encode()).decode()
        self.authorization = f"Basic {credential}"
        self.opener = build_opener(NoRedirect)
        project = self.call(f"/api/v3/projects/{config.project}")
        if project["identifier"] != config.project:
            raise DeliveryError("OpenProject returned a different project")
        self.project = project["_links"]["self"]["href"]

    def call(self, path, *, method="GET", data=None):
        if not path.startswith("/api/v3/") or "#" in path or "\\" in path:
            raise DeliveryError("Expected a relative OpenProject API v3 path")
        headers = {"Authorization": self.authorization, "Accept": "application/hal+json"}
        payload = None
        if data is not None:
            payload = json.dumps(data).encode()
            headers["Content-Type"] = "application/json"
        request = Request(self.config.origin + path, data=payload, headers=headers, method=method)
        route = path.split("?", 1)[0]
        try:
            with self.opener.open(request, timeout=30) as response:
                return json.load(response)
        except HTTPError as error:
            raise DeliveryError(f"OpenProject {method} {route} returned HTTP {error.code}") from error
        except (URLError, TimeoutError, ValueError) as error:
            raise DeliveryError(f"Could not confirm OpenProject {method} {route}. Read it before retrying.") from error

    def collection(self, path):
        visited = set()
        while path:
            if path in visited:
                raise DeliveryError("OpenProject repeated a collection page")
            visited.add(path)
            page = self.call(path)
            yield from page["_embedded"]["elements"]
            path = page["_links"].get("nextByOffset", {}).get("href")

    def blockers(self, numbers, statuses):
        blockers = {number: [] for number in numbers}
        for offset in range(0, len(numbers), 100):
            values = [str(number) for number in numbers[offset:offset + 100]]
            query = urlencode({"filters": json.dumps([{"to": {"operator": "=", "values": values}}])})
            for relation in self.collection(f"/api/v3/relations?{query}"):
                if relation["type"] != "blocks":
                    continue
                links = relation["_links"]
                target = int(links["to"]["href"].rsplit("/", 1)[1])
                if target not in blockers:
                    continue
                source = links["from"]["href"]
                if source not in statuses:
                    statuses[source] = self.call(source)["_links"]["status"]["title"]
                if statuses[source] != CLOSED:
                    blockers[target].append(int(source.rsplit("/", 1)[1]))
        return blockers

    def queue(self):
        query = urlencode({"sortBy": json.dumps([["priority", "desc"], ["id", "asc"]]), "pageSize": 100})
        cards = [card for card in self.collection(f"{self.project}/work_packages?{query}")
                 if card["_links"]["project"]["href"] == self.project
                 and card["_links"]["type"]["title"] in WORK_TYPES]
        statuses = {card["_links"]["self"]["href"]: card["_links"]["status"]["title"] for card in cards}
        blockers = self.blockers([card["id"] for card in cards if card["_links"]["status"]["title"] == NEW], statuses)
        return [card_summary(card) for card in cards
                if card["_links"]["status"]["title"] in ACTIVE
                or (card["_links"]["status"]["title"] == NEW and not blockers[card["id"]])]


def card_summary(card):
    return {"id": card["id"], "status": card["_links"]["status"]["title"],
            "priority": card["_links"]["priority"]["title"], "title": card["subject"]}


class WorkPackage:
    def __init__(self, tracker, number):
        self.tracker = tracker
        self.number = number
        self.path = f"/api/v3/work_packages/{number}"
        self.url = f"{tracker.config.origin}/projects/{tracker.config.project}/work_packages/{number}"
        self.branch = f"op/{number}"
        self.card = tracker.call(self.path)
        if (self.card["id"] != number or self.card["_links"]["project"]["href"] != tracker.project
                or self.card["_links"]["type"]["title"] not in WORK_TYPES):
            raise DeliveryError(f"Work package {number} is outside the configured work queue")

    @property
    def status(self):
        return self.card["_links"]["status"]["title"]

    def blockers(self):
        return self.tracker.blockers([self.number], {})[self.number]

    def activities(self):
        return self.tracker.collection(f"{self.path}/activities?pageSize=100")

    def show(self, notes):
        data = {**card_summary(self.card), "url": self.url, "branch": self.branch,
                "description": (self.card.get("description") or {}).get("raw", ""), "openBlockers": self.blockers()}
        if notes:
            data["notes"] = [{"author": activity["_links"].get("user", {}).get("title"),
                              "at": activity.get("createdAt"), "body": activity["comment"]["raw"]}
                             for activity in self.activities() if (activity.get("comment") or {}).get("raw")]
        return data

    def require_status(self, allowed):
        if self.status not in allowed:
            raise DeliveryError(f"Work package {self.number} cannot take this action from {self.status}")

    def require_ready(self):
        if blocking := self.blockers():
            raise DeliveryError(f"Open blocking work packages: {', '.join(map(str, blocking))}")

    def record(self, status, event, report):
        if self.status != status:
            target = next((item for item in self.tracker.collection("/api/v3/statuses")
                           if item["name"] == status), None)
            if target is None:
                raise DeliveryError(f"OpenProject status unavailable: {status}")
            self.card = self.tracker.call(self.path, method="PATCH", data={
                "lockVersion": self.card["lockVersion"],
                "_links": {"status": {"href": target["_links"]["self"]["href"]}},
            })
            if self.status != status:
                raise DeliveryError(f"OpenProject did not confirm status {status}")
        fingerprint = hashlib.sha256(report.encode()).hexdigest()
        marker = f"WishlistApp stage record `{self.number}/{status}/{event}/{fingerprint}`"
        for activity in self.activities():
            if marker in ((activity.get("comment") or {}).get("raw") or "").splitlines():
                return
        stamp = datetime.now(timezone.utc).date().isoformat()
        text = f"{stamp} (UTC)\n\n{report}\n\n{marker}"
        posted = self.tracker.call(f"{self.path}/activities", method="POST", data={"comment": {"raw": text}})
        if (posted.get("comment") or {}).get("raw") != text:
            raise DeliveryError("OpenProject did not confirm the stage note. Re-read the card before retrying.")


def command(*args):
    environment = os.environ.copy()
    environment.pop("OPENPROJECT_TOKEN", None)
    try:
        return subprocess.run(args, env=environment, check=True, capture_output=True, text=True).stdout.strip()
    except (OSError, subprocess.CalledProcessError) as error:
        raise DeliveryError(f"Could not read {args[0]} state. Check its authentication and access.") from error


class GitHub:
    def __init__(self, config):
        self.repository = config.repository
        self.root = f"repos/{self.repository}"
        self.base = self.get(self.root)["default_branch"]

    def get(self, path, *, paginate=False):
        options = ["--paginate", "--slurp"] if paginate else []
        return json.loads(command("gh", "api", "--hostname", "github.com", *options, path))

    def owns(self, pull):
        return all(((pull[side].get("repo") or {}).get("full_name") or "").casefold() == self.repository.casefold()
                   for side in ("head", "base"))

    def locate(self, task):
        matches = []
        ambiguous = []
        legacy_url = f"{task.tracker.config.origin}/work_packages/{task.number}"
        reference = re.compile(rf"^(?:OpenProject )?(?:{re.escape(task.url)}|{re.escape(legacy_url)})/?[ \t]*$",
                               flags=re.MULTILINE)
        description = (task.card.get("description") or {}).get("raw", "")
        imported_issues = set(re.findall(rf"^GitHub issue https://github\.com/{re.escape(self.repository)}/issues/([0-9]+)[ \t]*$",
                                         description, flags=re.MULTILINE))
        pages = self.get(f"{self.root}/pulls?state=all&per_page=100", paginate=True)
        for page in pages:
            for pull in page:
                links = pull_backlinks(pull)
                if not self.owns(pull):
                    if task.url in links:
                        ambiguous.append(pull["html_url"])
                    continue
                branch = pull["head"]["ref"]
                if task.url in links or branch == task.branch:
                    matches.append(pull)
                    continue
                legacy_issue = re.match(r"^(?:fix|refactor)/issue-([0-9]+)(?:[-/]|$)", branch)
                if (legacy_issue and legacy_issue[1] in imported_issues) or reference.search(pull_text(pull)):
                    ambiguous.append(pull["html_url"])
        if len(matches) > 1:
            raise DeliveryError(f"Multiple pull requests match work package {task.number}. Reconcile them before publishing.")
        if not matches:
            if ambiguous:
                raise DeliveryError(f"Reconcile the existing OpenProject delivery in {', '.join(ambiguous)}")
            return None
        pull = self.get(f"{self.root}/pulls/{matches[0]['number']}")
        self.check_target(task, pull)
        if task.url not in pull_backlinks(pull) and pull["head"]["ref"] != task.branch:
            raise DeliveryError("The owning pull request changed during lookup. Re-read its backlink and branch.")
        return pull

    def check_target(self, task, pull):
        if not self.owns(pull) or pull["base"]["ref"] != self.base:
            raise DeliveryError("The pull request must target the configured repository and its default branch")
        links = pull_backlinks(pull)
        if links and links != {task.url}:
            raise DeliveryError("The pull request has conflicting OpenProject backlinks")

    def branch_head(self, branch):
        path = quote(branch, safe="/")
        refs = self.get(f"{self.root}/git/matching-refs/heads/{path}")
        return next((ref["object"]["sha"] for ref in refs if ref["ref"] == f"refs/heads/{branch}"), None)

    def verify_head(self, pull):
        remote = self.branch_head(pull["head"]["ref"])
        local = command("git", "rev-parse", "HEAD")
        if pull["head"]["sha"] != local or remote != local:
            raise DeliveryError("The local revision, GitHub branch and pull request head must match")
        return local


def pull_text(pull):
    body = re.sub(r"<!--.*?(?:-->|\Z)", "", pull.get("body") or "", flags=re.DOTALL)
    lines = []
    fence = ""
    for line in body.splitlines():
        match = re.match(r"^ {0,3}(`{3,}|~{3,})(.*)$", line)
        if fence:
            if match and match[1].startswith(fence) and not match[2].strip():
                fence = ""
        elif match:
            fence = match[1]
        else:
            lines.append(line)
    return "\n".join(lines)


def pull_backlinks(pull):
    return set(re.findall(r"^OpenProject (https://\S+/work_packages/[0-9]+)[ \t]*$",
                          pull_text(pull), flags=re.MULTILINE))


def locate_data(task, forge, pull):
    branch = pull["head"]["ref"] if pull else task.branch
    delivery = None
    if pull:
        delivery = {"number": pull["number"], "url": pull["html_url"], "state": pull["state"],
                    "head": pull["head"]["sha"], "mergedAt": pull["merged_at"],
                    "hasBacklink": pull_backlinks(pull) == {task.url}}
    return {"base": forge.base, "branch": branch, "remoteBranchHead": forge.branch_head(branch),
            "pullRequest": delivery}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="action", required=True)
    commands.add_parser("queue", help="List eligible New tasks and deliveries in progress or review")
    for action in ("show", "locate", "start", "note", "review", "link", "close"):
        cmd = commands.add_parser(action)
        cmd.add_argument("number", type=int)
        if action == "show":
            cmd.add_argument("--notes", action="store_true")
        if action == "start":
            cmd.add_argument("--resume", action="store_true", help="Continue an existing task or reconcile its start note")
        if action in {"start", "note", "review", "link"}:
            cmd.add_argument("--report", required=True, type=Path)
    args = parser.parse_args()
    config = Config.load()
    tracker = OpenProject(config)
    if args.action == "queue":
        print(json.dumps(tracker.queue(), ensure_ascii=False, indent=2))
        return
    if args.number <= 0:
        raise DeliveryError("Supply a positive work package number")
    task = WorkPackage(tracker, args.number)
    if args.action == "show":
        print(json.dumps(task.show(args.notes), ensure_ascii=False, indent=2))
        return
    if args.action in {"locate", "link", "close"}:
        forge = GitHub(config)
        pull = forge.locate(task)
        if args.action == "locate":
            print(json.dumps(locate_data(task, forge, pull), indent=2))
            return
        if not pull or pull_backlinks(pull) != {task.url}:
            raise DeliveryError(f"Find the owning GitHub pull request and add the line 'OpenProject {task.url}'")
    if args.action == "close":
        task.require_status(ACTIVE | {NEW, CLOSED})
        if not pull.get("merged") or not pull.get("merged_at"):
            raise DeliveryError("GitHub has not confirmed that the pull request was merged")
        report = f"Merged into `{forge.base}` at {pull['merged_at']}. {pull['html_url']}"
        task.record(CLOSED, f"merged-{pull['number']}", report)
    else:
        report = args.report.read_text(encoding="utf-8").strip()
        if not report:
            raise DeliveryError("Supply a nonempty stage report")
        if args.action == "start":
            task.require_status(ACTIVE if args.resume else {NEW})
            task.require_ready()
            task.record(REVIEW if task.status == REVIEW else IN_PROGRESS, "start", report)
        else:
            task.require_status(ACTIVE)
            if args.action in {"review", "link"}:
                task.require_ready()
            if args.action == "link":
                if pull["state"] != "open":
                    raise DeliveryError("The GitHub pull request must be open for review")
                sha = forge.verify_head(pull)
                task.record(REVIEW, "delivery", f"Verified revision `{sha}`. {pull['html_url']}\n\n{report}")
            else:
                status = REVIEW if args.action == "review" else task.status
                task.record(status, args.action, report)
    print(f"{task.url} {task.status}")


if __name__ == "__main__":
    try:
        main()
    except DeliveryError as error:
        sys.exit(str(error))
    except (KeyError, TypeError, ValueError, OSError):
        sys.exit("Could not read the source configuration, stage report, or API response")

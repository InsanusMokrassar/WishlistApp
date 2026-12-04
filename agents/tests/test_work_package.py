"""Check ownership, stage transitions and delivery without writing to a tracker."""

from contextlib import redirect_stdout
from io import StringIO
import unittest
from unittest.mock import Mock, patch

from scripts import work_package


CONFIG = work_package.Config("https://op.inmodev.ru", "wishlists", "InsanusMokrassar/WishlistApp")
PROJECT = "/api/v3/workspaces/5"
TASK_URL = f"{CONFIG.origin}/projects/wishlists/work_packages/138"


def card(number=138, status="New", project=PROJECT, kind="Task"):
    return {"id": number, "subject": f"Task {number}", "lockVersion": 4,
            "_links": {"self": {"href": f"/api/v3/work_packages/{number}"}, "project": {"href": project},
                       "status": {"title": status}, "type": {"title": kind}, "priority": {"title": "Normal"}}}


def pull(number=75, body=f"Closes #72\n\nOpenProject {TASK_URL}", merged=False, repository=CONFIG.repository):
    return {"number": number, "body": body, "state": "closed" if merged else "open", "merged": merged,
            "merged_at": "2026-12-04T10:00:00Z" if merged else None,
            "html_url": f"https://github.com/{CONFIG.repository}/pull/{number}",
            "base": {"ref": "master", "repo": {"full_name": CONFIG.repository}},
            "head": {"ref": "fix/issue-72-detekt-conventions", "sha": "published", "repo": {"full_name": repository}}}


class WorkPackageTest(unittest.TestCase):
    def setUp(self):
        self.tracker = Mock(config=CONFIG, project=PROJECT)

    def test_queue_uses_only_unblocked_tasks_and_existing_deliveries(self):
        tracker = work_package.OpenProject.__new__(work_package.OpenProject)
        tracker.project = PROJECT
        tracker.collection = Mock(side_effect=[
            [card(1, "Review"), card(2), card(3, kind="Feature"), card(4, project="/api/v3/workspaces/3"),
             card(5, kind="Summary task"), card(6, "Closed")],
            [{"type": "blocks", "_links": {"to": {"href": "/api/v3/work_packages/2"},
                                            "from": {"href": "/api/v3/work_packages/1"}}},
             {"type": "blocks", "_links": {"to": {"href": "/api/v3/work_packages/3"},
                                            "from": {"href": "/api/v3/work_packages/6"}}}],
        ])
        self.assertEqual([1, 3], [item["id"] for item in tracker.queue()])

    def test_rejects_wrong_project_and_non_task_cards(self):
        for payload in (card(project="/api/v3/workspaces/3"), card(kind="Summary task")):
            with self.subTest(payload=payload):
                self.tracker.call.return_value = payload
                with self.assertRaisesRegex(work_package.DeliveryError, "outside the configured work queue"):
                    work_package.WorkPackage(self.tracker, 138)

    def test_accepts_an_explicit_feature_card(self):
        self.tracker.call.return_value = card(kind="Feature")
        self.assertEqual(138, work_package.WorkPackage(self.tracker, 138).number)

    def test_stage_claim_uses_lock_version_and_retry_reuses_note(self):
        self.tracker.call.return_value = card()
        task = work_package.WorkPackage(self.tracker, 138)
        notes = []

        def read_collection(path):
            if path == "/api/v3/statuses":
                return [{"name": "In progress", "_links": {"self": {"href": "/api/v3/statuses/7"}}}]
            return notes

        def change(path, method, data):
            if method == "PATCH":
                self.assertEqual({"lockVersion": 4, "_links": {"status": {"href": "/api/v3/statuses/7"}}}, data)
                return card(status="In progress")
            notes.append(data)
            return data

        self.tracker.collection.side_effect = read_collection
        self.tracker.call.side_effect = change
        task.record("In progress", "start", "Accepted the task.")
        task.record("In progress", "start", "Accepted the task.")
        self.assertEqual("In progress", task.status)
        self.assertEqual(["PATCH", "POST"], [entry.kwargs["method"] for entry in self.tracker.call.call_args_list[1:]])
        self.assertIn("Accepted the task.", notes[0]["comment"]["raw"])

    def test_locate_reuses_imported_branch_and_rejects_multiple_prs(self):
        self.tracker.call.return_value = {**card(status="In progress"), "description": {
            "raw": f"GitHub issue https://github.com/{CONFIG.repository}/issues/72"}}
        task = work_package.WorkPackage(self.tracker, 138)
        reviewed = pull()
        abandoned = pull(number=69, body="Earlier attempt for #72")
        reference = pull(number=138, body=f"| Source task | [#138]({TASK_URL}) |")
        reference["head"]["ref"] = "chore/openproject-workflow"
        with patch.object(work_package.GitHub, "get", side_effect=[{"default_branch": "master"},
                                                                  [[reference, abandoned, reviewed]], reviewed,
                                                                  [{"ref": "refs/heads/fix/issue-72-detekt-conventions",
                                                                    "object": {"sha": "published"}}],
                                                                  [[reviewed], [pull(number=76)]]]):
            forge = work_package.GitHub(CONFIG)
            located = work_package.locate_data(task, forge, forge.locate(task))
            self.assertEqual("fix/issue-72-detekt-conventions", located["branch"])
            self.assertEqual("published", located["remoteBranchHead"])
            self.assertEqual(75, located["pullRequest"]["number"])
            self.assertTrue(located["pullRequest"]["hasBacklink"])
            with self.assertRaisesRegex(work_package.DeliveryError, "Multiple pull requests"):
                forge.locate(task)

    def test_rejects_fork_and_conflicting_backlink(self):
        self.tracker.call.return_value = card(status="In progress")
        task = work_package.WorkPackage(self.tracker, 138)
        with patch.object(work_package.GitHub, "get", return_value={"default_branch": "master"}):
            forge = work_package.GitHub(CONFIG)
        with self.assertRaisesRegex(work_package.DeliveryError, "configured repository"):
            forge.check_target(task, pull(repository="fork/WishlistApp"))
        with self.assertRaisesRegex(work_package.DeliveryError, "conflicting OpenProject backlinks"):
            forge.check_target(task, pull(body=f"OpenProject {TASK_URL}\nOpenProject {TASK_URL}9"))

    def test_backlink_requires_a_visible_standalone_line(self):
        body = (f"OpenProject is used for the project.\n\n```md\nOpenProject {TASK_URL}\n```\n"
                f"<!--\nOpenProject {TASK_URL}\n-->\n> OpenProject {TASK_URL}")
        self.assertEqual(set(), work_package.pull_backlinks(pull(body=body)))
        self.assertEqual({TASK_URL}, work_package.pull_backlinks(pull(body=f"{body}\n\nOpenProject {TASK_URL}")))

    def test_locate_flags_an_ambiguous_reference_before_a_new_delivery(self):
        self.tracker.call.return_value = {**card(), "description": {
            "raw": f"GitHub issue https://github.com/{CONFIG.repository}/issues/72"}}
        task = work_package.WorkPackage(self.tracker, 138)
        for legacy in (pull(body="Closes #72"), pull(repository="fork/WishlistApp")):
            with self.subTest(legacy=legacy):
                with patch.object(work_package.GitHub, "get", side_effect=[{"default_branch": "master"}, [[legacy]]]):
                    forge = work_package.GitHub(CONFIG)
                    with self.assertRaisesRegex(work_package.DeliveryError, "Reconcile the existing OpenProject delivery"):
                        forge.locate(task)

    def test_locate_checks_backlink_again_on_fresh_legacy_pr_detail(self):
        self.tracker.call.return_value = card(status="In progress")
        task = work_package.WorkPackage(self.tracker, 138)
        with patch.object(work_package.GitHub, "get", side_effect=[{"default_branch": "master"}, [[pull()]], pull(body="")]):
            forge = work_package.GitHub(CONFIG)
            with self.assertRaisesRegex(work_package.DeliveryError, "changed during lookup"):
                forge.locate(task)

    def test_delivery_requires_matching_local_remote_and_pr_head(self):
        with patch.object(work_package.GitHub, "get", return_value={"default_branch": "master"}):
            forge = work_package.GitHub(CONFIG)
        with patch.object(forge, "branch_head", return_value="published"), patch.object(work_package, "command", return_value="old"):
            with self.assertRaisesRegex(work_package.DeliveryError, "must match"):
                forge.verify_head(pull())

    def test_close_requires_github_merge_confirmation(self):
        for merged in (False, True):
            with self.subTest(merged=merged), redirect_stdout(StringIO()):
                task = Mock(url=TASK_URL)
                forge = Mock(base="master")
                forge.locate.return_value = pull(merged=merged)
                with patch("sys.argv", ["work_package.py", "close", "138"]), \
                        patch.object(work_package.Config, "load", return_value=CONFIG), \
                        patch.object(work_package, "OpenProject", return_value=self.tracker), \
                        patch.object(work_package, "WorkPackage", return_value=task), \
                        patch.object(work_package, "GitHub", return_value=forge):
                    if merged:
                        work_package.main()
                        task.require_status.assert_called_once_with({"New", "In progress", "Review", "Closed"})
                        self.assertEqual(("Closed", "merged-75"), task.record.call_args.args[:2])
                    else:
                        with self.assertRaisesRegex(work_package.DeliveryError, "has not confirmed"):
                            work_package.main()
                        task.record.assert_not_called()

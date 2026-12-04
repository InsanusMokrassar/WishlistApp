#!/usr/bin/env python3
"""Discover stage roles and evaluate one task's recorded scores without modifying them."""

import argparse
from decimal import Decimal
from fractions import Fraction
import json
from pathlib import Path


AGENTS = Path(__file__).resolve().parents[1] / "agents"
PRE = "onPreExecute"
POST = "onPostExecute"
TIERS = {"LL", "ML", "HL", "UHL"}
MEAN_QUALITY_TOLERANCE = Fraction(5, 100)


def discover(agents):
    roster = {"version": 2}
    for stage in (PRE, POST):
        directory = agents / stage
        roles = {}
        for path in sorted(directory.glob("*.md")):
            if path.is_file():
                fields = [line.removeprefix("Model tier: ").strip() for line in path.read_text(encoding="utf-8").splitlines()
                          if line.startswith("Model tier: ")]
                if len(fields) != 1 or fields[0] not in TIERS:
                    raise ValueError(f"{path}: declare exactly one Model tier from {sorted(TIERS)}")
                roles[path.stem] = fields[0]
        roster[stage] = roles
    return roster


def unique_fields(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"duplicate field {key!r}")
        result[key] = value
    return result


def read(path):
    try:
        value = json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_fields,
                           parse_float=Decimal)
        if not isinstance(value, dict):
            raise ValueError("expected a JSON object")
        return value
    except ValueError as error:
        raise ValueError(f"{path}: {error}") from error


def require_fields(record, expected, label):
    if not isinstance(record, dict) or set(record) != set(expected):
        raise ValueError(f"{label}: expected exactly {sorted(expected)}")


def names(values, label):
    if not isinstance(values, list) or not all(isinstance(v, str) and v.strip() for v in values):
        raise ValueError(f"{label}: expected a list of IDs")
    if len(set(values)) != len(values):
        raise ValueError(f"{label}: duplicate ID")
    return set(values)


def role_ids(roster, stage):
    roles = roster[stage]
    if not isinstance(roles, dict) or not all(isinstance(t, str) and t in TIERS for t in roles.values()):
        raise ValueError(f"{stage}: expected a mapping of role IDs to model tiers")
    return names(list(roles), stage)


def score(value, minimum, label):
    if type(value) not in (int, Decimal) or not minimum <= value <= 10:
        raise ValueError(f"{label}: expected a number from {minimum} to 10")
    return Fraction(value)


def initial(task, post):
    records = read(task / "targets.json")
    require_fields(records, post, "initial reviewer assessments")
    weights, targets = {}, {}
    for role, record in records.items():
        require_fields(record, ("weight", "target"), role)
        weight = score(record["weight"], 0, f"{role} weight")
        target = score(record["target"], 0, f"{role} target")
        if weight == target == 0:
            continue
        if min(weight, target) < 1:
            raise ValueError(f"{role}: use two zeros for an excluded role or positive scores of at least 1")
        weights[role], targets[role] = weight, target
    if not weights:
        raise ValueError("no active post reviewer to assess the task")
    return weights, targets


def weighted_target(weights, targets):
    return sum(weights[role] * target for role, target in targets.items()) / sum(weights.values())


def coding_model(estimates, pre, pre_only, first_round):
    require_fields(estimates, pre, "pre-stage estimates")
    active = {}
    for role, value in estimates.items():
        may_opt_out = first_round and role in pre_only
        complexity = score(value, 0 if may_opt_out else 1, f"{role} complexity")
        if complexity == 0:
            continue
        if complexity < 1:
            raise ValueError(f"{role}: active complexity starts at 1")
        active[role] = complexity
    mean = sum(active.values()) / len(active) if active else None
    tier = "ML"
    if mean is not None:
        if mean >= 9:
            tier = "UHL"
        elif mean > Fraction(15, 2):
            tier = "HL"
    return set(active), {"active_pre": sorted(active), "mean_complexity": mean, "tier": tier}


def consultation_status(directory, findings, previous_findings, unresolved):
    required = {}
    for role, current in findings.items():
        repeated = current.intersection(previous_findings.get(role, ()))
        if repeated:
            required[role] = sorted(repeated)

    path = directory / "consultations.json"
    if not path.exists():
        return required, unresolved
    record = read(path)
    require_fields(record, {"roles"} | (record.keys() & {"resolved", "follow_up"}), "consultations")
    reports = record["roles"]
    if not isinstance(reports, dict) or not reports.keys() <= required.keys():
        raise ValueError("consultations must come from the reviewers with repeated findings in this round")
    alternatives = set()
    for role, entry in reports.items():
        require_fields(entry, ("report", "outcomes"), f"{role} consultation")
        outcomes = entry["outcomes"]
        require_fields(outcomes, required[role], f"{role} repeated finding dispositions")
        if any(action not in ("alternative", "defer", "no_action") for action in outcomes.values()):
            raise ValueError("each consultation outcome must be alternative, defer or no_action")
        alternatives.update(item for item, action in outcomes.items() if action == "alternative")
        report = entry["report"]
        suffix = f"-consult-{directory.name}-{role}.md"
        if not isinstance(report, str) or Path(report).name != report or not report.endswith(suffix):
            raise ValueError(f"{role}: expected an allocated consultation step ending in {suffix}")
        step = directory.parent / report
        if step.is_symlink() or not step.is_file() or not step.read_text(encoding="utf-8").strip():
            raise ValueError(f"{role}: missing or empty consultation report {report}")

    pending = {role: ids for role, ids in required.items() if role not in reports}
    resolved = record.get("resolved", {})
    consulted_ids = {item for role in reports for item in required[role]}
    if not isinstance(resolved, dict) or not resolved.keys() <= unresolved.intersection(consulted_ids):
        raise ValueError("consultation closures must name open repeated blockers with a completed consultation")
    if any(not isinstance(ref, str) or not ref.strip() for ref in resolved.values()):
        raise ValueError("each consultation closure needs an evidence or authorized decision reference")
    follow_up = names(record.get("follow_up", []), "consultation follow-up")
    if not follow_up <= alternatives or follow_up.intersection(resolved):
        raise ValueError("follow-up items must be recommended alternatives still awaiting implementation or verification")
    return pending, (unresolved - resolved.keys()) | follow_up


def review_round(directory, weights, targets, previous_unresolved, previous_findings, roster, finding_owners):
    record = read(directory / "review.json")
    fields = {"reviews", "unresolved"}
    if roster.get("version", 1) >= 2 or previous_findings is not None or "findings" in record:
        fields.add("findings")
    if "resolved" in record:
        fields.add("resolved")
    require_fields(record, fields, "review")
    reviews = record["reviews"]
    require_fields(reviews, targets, "active reviewer scores")
    findings = None
    if "findings" in record:
        require_fields(record["findings"], targets, "findings from active reviewers")
        findings = {role: names(ids, f"{role} findings") for role, ids in record["findings"].items()}
        for role, ids in findings.items():
            for item in ids:
                owner, separator, local_id = item.partition("/")
                if separator and owner in roster[POST]:
                    if owner != role:
                        raise ValueError(f"{item!r} belongs to {owner}, but was reported by {role}")
                    if not local_id.strip():
                        raise ValueError(f"{role}: a role-qualified finding needs a local ID")
                finding_owners.setdefault(item, set()).add(role)
    unresolved = names(record["unresolved"], "unresolved acceptance items")
    resolved = record.get("resolved", {})
    require_fields(resolved, previous_unresolved - unresolved, "closure references for prior blockers")
    if any(not isinstance(ref, str) or not ref.strip() for ref in resolved.values()):
        raise ValueError("each closed blocker needs an evidence or decision reference")
    qualities, next_targets = {}, targets.copy()
    for role, entry in reviews.items():
        if isinstance(entry, dict) and "next_target" in entry:
            require_fields(entry, ("quality", "next_target", "reason"), role)
            target = score(entry["next_target"], 1, f"{role} next target")
            if abs(target - targets[role]) > 1 or not isinstance(entry["reason"], str) or not entry["reason"].strip():
                raise ValueError(f"{role}: a target change requires a reason and a delta of at most 1")
            next_targets[role] = target
        else:
            require_fields(entry, ("quality",), role)
        qualities[role] = score(entry["quality"], 0, f"{role} quality")

    below = sorted(role for role in targets if qualities[role] < targets[role])
    threshold = weighted_target(weights, targets)
    minimum_mean_quality = threshold * (1 - MEAN_QUALITY_TOLERANCE)
    mean = None if below else sum(qualities.values()) / len(qualities)
    pending, remaining = consultation_status(directory, findings or {}, previous_findings or {}, unresolved)
    # Blockers and closures address one item across reports, even when a consultation is still pending.
    for item in previous_unresolved | unresolved | remaining:
        if len(finding_owners.get(item, ())) > 1:
            raise ValueError(f"ambiguous blocker {item!r}: use a role-qualified finding ID for each reviewer")
    decision = "next_round"
    if pending:
        decision = "consult_reviewers"
    elif mean is not None and mean >= minimum_mean_quality and not remaining:
        decision = "ready_for_delivery"
    result = {
        "targets": targets, "next_targets": next_targets, "below_target": below,
        "weighted_target": threshold, "minimum_mean_quality": minimum_mean_quality,
        "mean_quality": mean, "unresolved": sorted(remaining),
        "pending_consultations": pending, "decision": decision,
    }
    return next_targets, findings, result


def evaluate(stage, task, round_number=1):
    roster = read(task / "roster.json")
    require_fields(roster, (PRE, POST, "version") if "version" in roster else (PRE, POST), "roster")
    version = roster.get("version", 1)
    if type(version) is not int or version not in (1, 2):
        raise ValueError("unsupported roster version")
    pre, post = role_ids(roster, PRE), role_ids(roster, POST)
    weights, targets = initial(task, post)
    excluded = post - weights.keys()
    pre -= excluded
    if stage == "targets":
        return {"active_pre": sorted(pre), "active_post": sorted(weights), "excluded": sorted(excluded),
                "weighted_target": weighted_target(weights, targets)}
    if round_number < 1:
        raise ValueError("round numbering starts at 1")
    previous_unresolved = set()
    previous_findings = None
    finding_owners = {}
    for number in range(1, round_number + 1):
        directory = task / f"round-{number:03d}"
        pre, model = coding_model(read(directory / "complexity.json"), pre, pre - post, number == 1)
        if number == round_number and stage == "model":
            return model
        targets, previous_findings, result = review_round(
            directory, weights, targets, previous_unresolved, previous_findings, roster, finding_owners)
        if number < round_number and result["pending_consultations"]:
            raise ValueError(f"complete the pending reviewer consultations in round {number} before starting the next round")
        previous_unresolved = set(result["unresolved"])
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="stage", required=True)
    commands.add_parser("roster")
    for stage in ("targets", "model", "review"):
        command = commands.add_parser(stage)
        command.add_argument("task", type=Path)
        if stage != "targets":
            command.add_argument("round", type=int)
    args = parser.parse_args()
    try:
        result = discover(AGENTS) if args.stage == "roster" else evaluate(
            args.stage, args.task, getattr(args, "round", 1))
    except (ValueError, OSError) as error:
        parser.exit(2, f"error: {error}\n")
    # Comparisons above use exact fractions. JSON decimals are for display only.
    print(json.dumps(result, default=float, ensure_ascii=False))


if __name__ == "__main__":
    main()

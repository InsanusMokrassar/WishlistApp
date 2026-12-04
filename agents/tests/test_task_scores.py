"""Exercise the public round commands on task records in a disposable directory."""

import json
from fractions import Fraction
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

from scripts import task_scores


class TaskScoresTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.task = Path(temp.name)
        self.store("roster.json", {
            "onPreExecute": {"architect": "HL", "designer": "ML"},
            "onPostExecute": {"architect": "HL", "designer": "ML", "security": "HL"},
        })
        self.targets = {"architect": {"weight": 9, "target": 9}, "designer": {"weight": 0, "target": 0},
                        "security": {"weight": 3, "target": 6}}
        self.store("targets.json", self.targets)
        self.store("round-001/complexity.json", {"architect": 8})

    def store(self, path, value):
        path = self.task / path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(value), encoding="utf-8")

    def review(self, quality, security, unresolved=(), **adjustment):
        self.store("round-001/review.json", {"reviews": {"architect": {"quality": quality},
                                                         "security": {"quality": security, **adjustment}},
                                             "unresolved": list(unresolved)})
        return task_scores.evaluate("review", self.task)

    def test_discovery_uses_role_files_and_their_tiers(self):
        for stage, tier in [("onPreExecute", "ML"), ("onPostExecute", "HL")]:
            directory = self.task / stage
            directory.mkdir()
            (directory / "new-role.md").write_text(f"# A new role\n\nModel tier: {tier}\n")
            (directory / "extra.txt").touch()
        final_roles = self.task / "onPostExecute/finalize"
        final_roles.mkdir()
        (final_roles / "documentation.md").write_text("# Documentation\n\nModel tier: ML\n")
        self.assertEqual({"version": 2, "onPreExecute": {"new-role": "ML"}, "onPostExecute": {"new-role": "HL"}},
                         task_scores.discover(self.task))
        role = self.task / "onPreExecute/new-role.md"
        for description in ["# Role", "Model tier: unknown", "Model tier: HL\nModel tier: ML"]:
            with self.subTest(description=description):
                role.write_text(description)
                with self.assertRaisesRegex(ValueError, "exactly one Model tier"):
                    task_scores.discover(self.task)

    def test_two_rounds_change_threshold_prospectively(self):
        initial = task_scores.evaluate("targets", self.task)
        self.assertEqual(["architect"], initial["active_pre"])
        self.assertEqual(["designer"], initial["excluded"])
        self.assertEqual(8.25, initial["weighted_target"])
        self.assertEqual("HL", task_scores.evaluate("model", self.task)["tier"])
        first = self.review(9, 6, next_target=7, reason="A persisted asset is now in scope")
        self.assertEqual(([], 7.5, 8.25, "next_round"),
                         (first["below_target"], first["mean_quality"], first["weighted_target"], first["decision"]))
        self.store("round-002/complexity.json", {"architect": 9})
        self.store("round-002/review.json", {"reviews": {"architect": {"quality": 10}, "security": {"quality": 7}},
                                            "unresolved": []})
        self.assertEqual("UHL", task_scores.evaluate("model", self.task, 2)["tier"])
        command = [sys.executable, task_scores.__file__, "review", self.task, "2"]
        second = json.loads(subprocess.check_output(command))
        self.assertEqual((8.5, 8.5, "ready_for_delivery"),
                         (second["mean_quality"], second["weighted_target"], second["decision"]))

    def test_mean_quality_tolerance_uses_the_exact_relative_boundary(self):
        for security, expected in [(6.675, "ready_for_delivery"), (7, "ready_for_delivery"),
                                   (6.674999, "next_round")]:
            with self.subTest(security=security):
                result = self.review(9, security)
                self.assertEqual(expected, result["decision"])
                self.assertEqual(Fraction(33, 4), result["weighted_target"])
                self.assertEqual(Fraction(627, 80), result["minimum_mean_quality"])

    def test_mean_quality_tolerance_still_requires_verified_items_and_individual_targets(self):
        blocked = self.review(9, 7, ["CK-Unverified"])
        self.assertEqual(["CK-Unverified"], blocked["unresolved"])
        self.assertEqual("next_round", blocked["decision"])
        below_target = self.review(8.999, 7)
        self.assertEqual(["architect"], below_target["below_target"])
        self.assertEqual("next_round", below_target["decision"])

    def test_unrounded_complexity_boundaries(self):
        self.targets["designer"] = {"weight": 2, "target": 8}
        self.store("targets.json", self.targets)
        for design, tier in [(7, "ML"), (7.000001, "HL"), (9.9999, "HL"), (10, "UHL")]:
            with self.subTest(design=design):
                self.store("round-001/complexity.json", {"architect": 8, "designer": design})
                self.assertEqual(tier, task_scores.evaluate("model", self.task)["tier"])

    def test_missing_per_role_gate_and_open_blockers_prevent_completion(self):
        missed = self.review(8.9, 10)
        self.assertEqual(["architect"], missed["below_target"])
        self.assertIsNone(missed["mean_quality"])
        self.assertEqual("next_round", missed["decision"])
        self.assertEqual("next_round", self.review(10, 10, ["CK-Docker"])["decision"])
        self.assertEqual("ready_for_delivery", self.review(10, 10)["decision"])
        self.assertEqual(["security"], self.review(10, 0)["below_target"])
        adjusted = self.review(10, 5, next_target=5, reason="The obsolete storage risk no longer applies")
        self.assertEqual(["security"], adjusted["below_target"])
        self.assertEqual((6, 5), (adjusted["targets"]["security"], adjusted["next_targets"]["security"]))
        for value in [0, 4, 7.1, 11]:
            with self.subTest(value=value), self.assertRaises(ValueError):
                self.review(9, 8, next_target=value, reason="Changed tools")
        with self.assertRaises(ValueError):
            self.review(9, 8, next_target=5, reason="")

    def test_incomplete_or_invalid_records_are_rejected(self):
        for role_keys in [("architect",), ("architect", "designer", "security")]:
            self.store("round-001/review.json", {"reviews": {r: {"quality": 10} for r in role_keys}, "unresolved": []})
            with self.assertRaisesRegex(ValueError, "active reviewer scores"):
                task_scores.evaluate("review", self.task)
        for value in [0, False, 11]:
            self.store("round-001/complexity.json", {"architect": value})
            with self.assertRaises(ValueError):
                task_scores.evaluate("model", self.task)
        self.store("targets.json", {r: {"weight": 0, "target": 0} for r in self.targets})
        with self.assertRaisesRegex(ValueError, "no active post"):
            task_scores.evaluate("targets", self.task)
        self.store("targets.json", {"architect": {"weight": 1, "target": 8}})
        with self.assertRaisesRegex(ValueError, "reviewer assessments"):
            task_scores.evaluate("targets", self.task)
        (self.task / "roster.json").write_text('{"onPreExecute": {}, "onPreExecute": {}, "onPostExecute": {}}')
        with self.assertRaisesRegex(ValueError, "duplicate"):
            task_scores.evaluate("targets", self.task)

    def test_blocker_requires_closure_evidence_across_rounds(self):
        first = self.review(10, 10, ["CK-isolation"])
        self.assertEqual("next_round", first["decision"])
        self.store("round-002/complexity.json", {"architect": 7})
        review = {"reviews": {"architect": {"quality": 10}, "security": {"quality": 10}}, "unresolved": []}
        for resolved in [{}, {"CK-isolation": ""}]:
            review["resolved"] = resolved
            self.store("round-002/review.json", review)
            with self.assertRaises(ValueError):
                task_scores.evaluate("review", self.task, 2)
        review["resolved"] = {"CK-isolation": "round-002/checks.md#isolated-database"}
        self.store("round-002/review.json", review)
        self.assertEqual("ready_for_delivery", task_scores.evaluate("review", self.task, 2)["decision"])

    def test_pre_only_exclusion_persists_and_post_only_can_review(self):
        self.store("roster.json", {"onPreExecute": {"writer": "ML"}, "onPostExecute": {"security": "HL"}})
        self.store("targets.json", {"security": {"weight": 10, "target": 8}})
        self.store("round-001/complexity.json", {"writer": 0})
        self.assertEqual({"active_pre": [], "mean_complexity": None, "tier": "ML"},
                         task_scores.evaluate("model", self.task))
        self.store("round-001/review.json", {"reviews": {"security": {"quality": 6}}, "unresolved": []})
        self.store("round-002/complexity.json", {})
        self.assertEqual("ML", task_scores.evaluate("model", self.task, 2)["tier"])
        self.store("round-002/complexity.json", {"writer": 8})
        with self.assertRaisesRegex(ValueError, "pre-stage estimates"):
            task_scores.evaluate("model", self.task, 2)

    def scored_review(self, number, architect=(), security=(), unresolved=(), quality=10):
        if number == 1:
            self.store("roster.json", {"version": 2, "onPreExecute": {"architect": "HL"},
                                      "onPostExecute": {"architect": "HL", "designer": "ML", "security": "HL"}})
        self.store(f"round-{number:03d}/complexity.json", {"architect": 8})
        self.store(f"round-{number:03d}/review.json", {
            "reviews": {"architect": {"quality": quality}, "security": {"quality": 10}},
            "findings": {"architect": list(architect), "security": list(security)},
            "unresolved": list(unresolved),
        })
        return task_scores.evaluate("review", self.task, number)

    def consultation(self, number, role, outcomes):
        step = 10 + len(list(self.task.glob("*-consult-round-*.md")))
        report = f"{step:03d}-consult-round-{number:03d}-{role}.md"
        (self.task / report).write_text(f"# {role} consultation in round {number}\n")
        return {"report": report, "outcomes": outcomes}

    def test_first_repeat_triggers_before_delivery_and_next_model(self):
        first = self.scored_review(1, security=["SEC-1"], quality=8)
        self.assertEqual(({}, "next_round"), (first["pending_consultations"], first["decision"]))
        second = self.scored_review(2, security=["SEC-1"])
        self.assertEqual(({"security": ["SEC-1"]}, "consult_reviewers"),
                         (second["pending_consultations"], second["decision"]))
        self.assertEqual(second, task_scores.evaluate("review", self.task, 2))
        self.store("round-003/complexity.json", {"architect": 8})
        with self.assertRaisesRegex(ValueError, "pending reviewer consultations in round 2"):
            task_scores.evaluate("model", self.task, 3)
        decision = self.consultation(2, "security", {"SEC-1": "no_action"})
        self.store("round-002/consultations.json", {"roles": {"security": decision}})
        self.assertEqual("ready_for_delivery", task_scores.evaluate("review", self.task, 2)["decision"])
        self.assertEqual("HL", task_scores.evaluate("model", self.task, 3)["tier"])
        third = self.scored_review(3, security=["SEC-1"])
        self.assertEqual({"security": ["SEC-1"]}, third["pending_consultations"])
        self.store("round-003/consultations.json", {"roles": {"security": decision}})
        with self.assertRaisesRegex(ValueError, "round-003-security"):
            task_scores.evaluate("review", self.task, 3)

    def test_findings_must_be_from_same_reviewer_in_adjacent_rounds(self):
        self.scored_review(1, architect=["DB-1"], security=["S-1"], quality=8)
        second = self.scored_review(2, security=["DB-1"], quality=8)
        self.assertEqual({}, second["pending_consultations"])
        third = self.scored_review(3, architect=["DB-1"], security=["S-1"])
        self.assertEqual(({}, "ready_for_delivery"), (third["pending_consultations"], third["decision"]))

    def test_consultation_groups_repeats_and_keeps_blocker_until_authorized_closure(self):
        items = ["DB-1", "DOC-1"]
        self.scored_review(1, architect=items, security=["S-1"], unresolved=["DB-1"])
        second = self.scored_review(2, architect=[*items, "NEW"], security=["S-1"], unresolved=["DB-1"])
        self.assertEqual({"architect": items, "security": ["S-1"]}, second["pending_consultations"])
        reports = {"architect": self.consultation(2, "architect", {"DB-1": "defer", "DOC-1": "no_action"})}
        self.store("round-002/consultations.json", {"roles": reports})
        self.assertEqual({"security": ["S-1"]}, task_scores.evaluate("review", self.task, 2)["pending_consultations"])
        reports["security"] = self.consultation(2, "security", {"S-1": "alternative"})
        self.store("round-002/consultations.json", {"roles": reports})
        result = task_scores.evaluate("review", self.task, 2)
        self.assertEqual((["DB-1"], "next_round"), (result["unresolved"], result["decision"]))
        self.store("round-002/consultations.json", {"roles": reports, "resolved": {"DB-1": "operator.md#deferred"}})
        result = task_scores.evaluate("review", self.task, 2)
        self.assertEqual(([], "ready_for_delivery"), (result["unresolved"], result["decision"]))
        self.assertEqual("ready_for_delivery", self.scored_review(3)["decision"])

    def test_accepted_alternative_for_repeated_advice_is_carried_to_next_round(self):
        self.scored_review(1, architect=["ENV-1"], quality=8)
        self.scored_review(2, architect=["ENV-1"])
        entry = self.consultation(2, "architect", {"ENV-1": "alternative"})
        self.store("round-002/consultations.json", {"roles": {"architect": entry}, "follow_up": ["ENV-1"]})
        result = task_scores.evaluate("review", self.task, 2)
        self.assertEqual((["ENV-1"], "next_round"), (result["unresolved"], result["decision"]))
        with self.assertRaisesRegex(ValueError, "closure references"):
            self.scored_review(3)

    def test_partial_consultation_closes_only_the_completed_reviewers_blocker(self):
        arch, sec = "architect/F-01", "security/F-01"
        for number in (1, 2):
            self.scored_review(number, architect=[arch], security=[sec], unresolved=[arch, sec])
        reports = {"architect": self.consultation(2, "architect", {arch: "alternative"})}
        record = {"roles": reports, "resolved": {arch: "storage-check.md"}}
        self.store("round-002/consultations.json", record)
        command = [sys.executable, task_scores.__file__, "review", self.task, "2"]
        for _ in range(2):
            result = json.loads(subprocess.check_output(command))
            self.assertEqual(("consult_reviewers", {"security": [sec]}, [sec]),
                             (result["decision"], result["pending_consultations"], result["unresolved"]))
        self.store("round-003/complexity.json", {"architect": 8})
        with self.assertRaisesRegex(ValueError, "pending reviewer consultations"):
            task_scores.evaluate("model", self.task, 3)
        record["resolved"][sec] = "operator-decision.md"
        self.store("round-002/consultations.json", record)
        with self.assertRaisesRegex(ValueError, "completed consultation"):
            task_scores.evaluate("review", self.task, 2)
        reports["security"] = self.consultation(2, "security", {sec: "defer"})
        self.store("round-002/consultations.json", record)
        self.assertEqual("ready_for_delivery", json.loads(subprocess.check_output(command))["decision"])

    def test_two_reviewers_cannot_share_a_global_blocker_id(self):
        self.scored_review(1, architect=["F-01"], unresolved=["F-01"])
        with self.assertRaisesRegex(ValueError, "role-qualified"):
            self.scored_review(2, architect=["F-01"], security=["F-01"], unresolved=["F-01"])

    def test_finding_qualified_with_another_reviewers_name_is_rejected(self):
        for owner in ("architect", "designer"):
            with self.subTest(owner=owner), self.assertRaisesRegex(ValueError, "belongs to"):
                self.scored_review(1, security=[f"{owner}/F-01"], unresolved=[f"{owner}/F-01"])

    def test_consultation_requires_the_original_role_all_repeated_ids_and_its_report(self):
        self.scored_review(1, security=["S-1", "S-2"], quality=8)
        self.scored_review(2, security=["S-1", "S-2"])
        entry = self.consultation(2, "security", {"S-1": "defer", "S-2": "alternative"})
        for data, message in [
            ({"roles": {"architect": entry}}, "reviewers with repeated"),
            ({"roles": {"security": dict(entry, outcomes={"S-1": "defer"})}}, "dispositions"),
            ({"roles": {"security": dict(entry, outcomes={"S-1": "defer", "S-2": "unknown"})}}, "outcome"),
            ({"roles": {"security": entry}, "follow_up": ["S-1"]}, "recommended alternatives"),
            ({"roles": {"security": entry}, "resolved": {"unrelated": "decision"}}, "open repeated blockers"),
        ]:
            with self.subTest(message=message):
                self.store("round-002/consultations.json", data)
                with self.assertRaisesRegex(ValueError, message):
                    task_scores.evaluate("review", self.task, 2)
        (self.task / entry["report"]).unlink()
        self.store("round-002/consultations.json", {"roles": {"security": entry}})
        with self.assertRaisesRegex(ValueError, "missing or empty consultation report"):
            task_scores.evaluate("review", self.task, 2)

    def test_new_rosters_require_finding_ids_from_every_active_reviewer(self):
        self.scored_review(1)
        path = self.task / "round-001/review.json"
        record = json.loads(path.read_text())
        del record["findings"]["security"]
        self.store("round-001/review.json", record)
        with self.assertRaisesRegex(ValueError, "findings from active reviewers"):
            task_scores.evaluate("review", self.task)
        del record["findings"]
        self.store("round-001/review.json", record)
        with self.assertRaisesRegex(ValueError, "findings"):
            task_scores.evaluate("review", self.task)

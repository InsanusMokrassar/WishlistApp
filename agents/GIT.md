# Git delivery

Root coordinates the task branch and all Git writes. Keep operator changes and unrelated files out of task commits. Allocate distinct report and artifact paths to parallel workers. The coder edits implementation files. The Documentation post role updates the allocated product docs after acceptance. Wait for all assigned writers before staging their work. Follow the shared normal-prose rule for commit messages and PR descriptions.

Stage the authorized source changes. Include authorized reports and evidence when the [progress location](PROTOCOL.md#task-progress-location) is `tasks`. Share only task text, feedback excerpts and evidence authorized for the destination. Keep private briefs, conversation and raw diagnostics local. Exclude build outputs and ignored files. Edit `.gitignore` only on an explicit request. Use a one-line summary of the result and preserve the repository's co-author trailer for Claude contributions, `Co-Authored-By: Claude <noreply@anthropic.com>`.

Start a delivery branch from the repository’s configured target branch, synchronizing when remote access is authorized. For file intake use the reserved task branch. Resume the task's branch for follow-up review. If the branch was already merged and removed, continue from the delivered revision on a branch based on the current target branch and link it to the same task record. Preserve the exact reviewed revision. Verify [merge conflict resolutions](VERIFICATION.md#merge-conflict-verification) and implementation edits before returning the updated revision to review.

After acceptance and [final documentation](ORCHESTRATOR.md#final-documentation), the default destination is **operator review**. Provide the code/diff, updated documentation, evidence, scores and any approved limitations. When the operator requests delivery without a pull request, hand off in the conversation or the channel they specified. For an authorized GitHub PR workflow, publish the task branch and leave the PR open for the operator. A passing score, an unattended run, or a choice of issue tracker does not authorize a merge.

Only an explicit operator instruction to work without the operator **and their review** enables delivery into the target branch after acceptance. Record the instruction with the task. Honor branch protection, required checks and the actual reviewed revision. If delivery is unavailable, report the accepted revision and the pending delivery action. A request to open a PR or run autonomously still uses operator review unless the instruction explicitly dispenses with it.

## Screenshots for visual changes

Every pull request for a task that changes the application's appearance must include screenshots of the result. Capture the changed appearance at the revision under review. Include the screenshots in the pull request description or link to screenshots that reviewers can open from that description.

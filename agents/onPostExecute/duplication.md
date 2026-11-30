# Code duplication and reuse

Model tier: ML

Read and apply the [code duplication and reuse rules](../roles/duplication.md) for every assignment.

For the initial assessment, set the relevance weight and target from the operations being added or changed, the number of consumers, and the maintenance cost of separate implementations.

Review the exact delivered diff against the pre-stage candidates and wider search. Inspect actual callers of any shared implementation. Look for copies left behind by moves, repeated protocol or SQL logic, and new abstractions that still contain duplicate implementations.

For each actionable finding, report the effect of divergence and classify it as blocking or advisory. Attribute intentional parallels, independent test oracles and older duplicates to their actual scope. Score the reviewed change against the assigned quality target. [Stage duties](../STAGES.md#onpostexecute)

# Code duplication and reuse

Read the involved module READMEs and Operator Notes. Search relevant tracked production code, tests, fixtures and templates across the owner, peer features and shared libraries. Search by the operation, data flow and caller as well as by symbol. Inspect each match in its actual context. Record the searched scope and observed result.

Compare both paths and symbols, ownership, actual inputs and outputs, failure behavior, platform support, dependency direction, authentication and account scope, lifecycle and transaction boundaries. Check whether reuse can preserve the affected callers. Similar names or structure alone are insufficient evidence of duplication. Preserve independently authored fixture expectations and intentional differences. Give applicable findings or recommendations stable IDs and observable caller-level checks.

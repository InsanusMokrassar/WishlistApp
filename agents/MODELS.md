# Role models

Each Markdown role file under `onPreExecute/` or `onPostExecute/` declares exactly one `Model tier: HL` style field. Use the tier from the assigned file for each dispatch, including initial target setting and all later rounds. Record the actual model with the report. The shipped Architect and Security use HL. The Designer uses ML for mockups and review. New roles can select LL (low), ML, HL or UHL. Bind the declared tier to an available model in the host. If that tier is unavailable, surface the missing binding before dispatch.

The application call-chain role uses ML for its initial assessment and for acceptance. The reviewer sets its own weight and quality target before round one and independently verifies affected client and server paths during acceptance. [Review role](onPostExecute/call-chain.md)

The duplication and reuse role uses ML for the pre-implementation search and the independent post-implementation review. [Pre role](onPreExecute/duplication.md) · [Post role](onPostExecute/duplication.md)

The code quality role uses ML for its initial assessment and independent post review of KDoc, code style and the refactoring pass. [Review role](onPostExecute/code-quality.md)

The Documentation post role uses ML in a separate worker after implementation acceptance. The scorer discovers top-level role files. The nested final documentation role runs outside assessment and round scoring. [Role](onPostExecute/finalize/documentation.md) · [Dispatch](ORCHESTRATOR.md#final-documentation)

## Coding model selection

Select the coder before execute in every round. Use the arithmetic mean of the active pre roles' complexity estimates on the 1–10 scale. Each role counts once. The Architect's estimate includes the coding effort. Excluded roles and post-only roles contribute no estimate.

| Unrounded mean complexity | Required coding tier | Example OpenAI binding |
|---|---|---|
| At most 7.5 | ML (standard) | Terra |
| Greater than 7.5 and less than 9 | HL (high) | Sol |
| At least 9 | UHL (very high) | Astra |

If no pre role applies, start from the source task and applicable acceptance inputs with ML and record that there were no estimates. Use an available host model bound to the selected tier. Report a missing binding before coding. Record the requested tier and actual model at dispatch. The table names example model families so hosts can bind their own available models.

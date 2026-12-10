# Notes for the paper

**Sources:**
- The files in this folder.
- The session log of the agent that built and ran Refactor Lab. Its tool calls are timestamped.
- The log of the sub-agent that ran the second batch and built the deck.

The experiment folder is **not a git repository**, so there is no git history. Where a question can't be answered from these sources, the answer says "unknown".

## Read this first: the data has more than 48 runs

`results.jsonl` holds **147 rows**, not 48:

| Batch | Rows | What it is |
|---|---|---|
| `12070716` | 3 | Smoke test on C5 only: gpt passed, claude passed, gemini returned no usable code. Not used in any analysis. |
| `12070717` | **48** | **The 48 runs you described:** 8 cases × 3 runs × {GPT `gpt-6.2-astra`, Claude Sonnet `claude-sonnet-5-5`}. |
| `12070724` | 96 | The same 8 × 3 design for 4 more models: GPT-6 `gpt-6-astra`, Claude Opus `claude-opus-5-5`, Claude Fable `claude-fable-5-2`, Claude Haiku `claude-haiku-5-5`. |

`analysis_runs.csv` has **144 rows**: batches `12070717` and `12070724`, with the smoke rows left out. The presentation reports all **6 models / 144 outputs**.

If the paper covers only GPT vs Claude, filter on `batch == 12070717`. The answers below cover those 48 runs first, then add the 6-model numbers where they differ.

---

## a. The failed runs

There are 6 failures in the 48 GPT/Claude runs, all compile errors (Gate 1 failed at `mvn compile`, so no tests ran). The harness keeps only the `[ERROR]` lines of the Maven output, up to 6 per run. Each failure's lines are in `logs/compile_errors/<run id>.log` and in the `log` field of `results.jsonl`. The compiler line below is copied exactly, with only the worktree path shortened.

| # | Model | Case | Run | Exact compiler error |
|---|---|---|---|---|
| 1 | GPT (gpt-6.2-astra) | C3 `Parser.parse` | 1 | `Parser.java:[165,36] unreported exception org.apache.commons.cli.AlreadySelectedException; must be caught or declared to be thrown` |
| 2 | Claude Sonnet (claude-sonnet-5-5) | C3 `Parser.parse` | 1 | `Parser.java:[171,36] unreported exception org.apache.commons.cli.AlreadySelectedException; must be caught or declared to be thrown` |
| 3 | Claude Sonnet | C3 `Parser.parse` | 2 | `Parser.java:[171,36] unreported exception org.apache.commons.cli.AlreadySelectedException; must be caught or declared to be thrown` |
| 4 | Claude Sonnet | C3 `Parser.parse` | 3 | `Parser.java:[175,36] unreported exception org.apache.commons.cli.AlreadySelectedException; must be caught or declared to be thrown` |
| 5 | **Claude Sonnet** | **C7 `TextHelpAppendable.adjustTableFormat`** | **1** | `help/TextHelpAppendable.java:[171,48] incompatible types: java.lang.Iterable<java.util.List<java.lang.String>> cannot be converted to java.util.Collection<java.util.List<java.lang.String>>` |
| 6 | **Claude Sonnet** | **C7 `TextHelpAppendable.adjustTableFormat`** | **3** | `help/TextHelpAppendable.java:[169,43] incompatible types: java.lang.Iterable<java.util.List<java.lang.String>> cannot be converted to java.util.Collection<java.util.List<java.lang.String>>` |

Claude Sonnet's C7 run 2 passed: it compiled and all 1,002 tests passed.

**What the errors mean** (from the error text and the saved code in `responses/`):
- **C3 errors:** the extracted helper calls code that throws the checked exception `AlreadySelectedException`, but the helper doesn't declare `throws` for it.
- **C7 errors:** the helper's parameter type is `Collection`/`List`, but the code passes it an `Iterable`.

**The other 13 failures, in the 6-model data** (batch `12070724`). These are also all compile errors, and their logs are in `logs/compile_errors/`:
- C3, `AlreadySelectedException` not declared: Opus r1–r3, Fable r1–r3, Haiku r1–r3.
- C7, `Iterable` cannot be converted to `List`: Opus r1 and r2.
- C8, `java.lang.Override is not a repeatable annotation interface`: Haiku r1 and r3.

Across all 144 runs there were 19 failures, all compile errors, with 0 test regressions.

## b. Was the prompt changed before the final version?

**No.** There is no git history, but the session log records every write to `server.ts`, and the evidence is consistent:

1. **Written once.** `server.ts` was first written at 2026-12-07 07:13:11 UTC. Its `prompt()` text then was the same as the final version.
2. **Later edits didn't touch it.** Every later edit to `server.ts` changed something else:
   - 07:15:51: the model commands, and how tests are counted;
   - 07:16:03: removed a duplicate line;
   - 07:20:30 and 07:23:00: added the gpt6, opus, fable and haiku models;
   - 07:29:24: let `RESULTS_FILE` come from an environment variable.

   None of these edits changed `prompt()`.
3. **The oldest saved prompt is identical.** That's `responses/aborted_smoke_12070714/12070714-C5-gpt-r1/prompt.txt`, from the first smoke run at 07:14 UTC. It matches, byte for byte, the template in `cases/prompt_template.txt` filled with C5's source.

So all 147 rows used the same prompt wording. The only parts that change per case are `{CLASS_NAME}` and `{ORIGINAL_METHOD_SOURCE}`.

## c. Model settings

The harness sets no temperature, top-p, seed or reasoning level for GPT or Claude. The prompt goes to the CLI on stdin.

| Model key | Exact command (`server.ts`, `MODELS`) | What else applies |
|---|---|---|
| gpt | `codex exec --skip-git-repo-check --sandbox read-only -m gpt-6.2-astra --output-last-message <answer file> - < <prompt file>` | `~/.codex/config.toml` sets `model_reasoning_effort = "medium"`. That file was last modified 2026-12-06 20:30 +03:00, before the runs, so medium reasoning most likely applied. The `-m` flag overrides the `model =` line in that file. Temperature: CLI default (unknown value). |
| gpt6 | Same as gpt, with `-m gpt-6-astra` | Same config file. |
| claude | `claude -p --model claude-sonnet-5-5 < <prompt file>` | CLI defaults. `~/.claude/settings.json` currently sets no model, effort or thinking options. It was last modified 2026-12-09, after the runs, so its exact content on 2026-12-07 is **unknown**. Temperature: CLI default (unknown value). |
| opus / fable / haiku | Same as claude, with `--model claude-opus-5-5` / `claude-fable-5-2` / `claude-haiku-5-5` | Same as claude. |
| gemini | `gemini_call.py`: a REST call to `gemini-pro-latest` with `temperature: 1.0` | Produced no usable output. Excluded. |

For the paper: "CLI defaults; Codex CLI with reasoning effort *medium* from its user config; no sampling parameters set."

## d. How the 8 methods were chosen, and why 3 were left out

The selection is in the session log, 2026-12-07 07:11:56 UTC. It was this command, run on the clean checkout:

```
.venv/bin/lizard -l java commons-cli/src/main/java --csv | awk -F, '{print $2","$1","$3","$8","$9","$10","$7}' | sort -t, -k1 -nr | head -15
```

The command sorts every method by CC, highest first. Methods with the same CC end up ordered by NLOC, highest first: `sort -nr` falls back to a reversed whole-line comparison, and the field after CC is NLOC. `analysis.json` (`dataset_scan.top`) gives the same order.

- 514 methods in `src/main`, 11 of them with CC ≥ 12.
- **The first 8 rows of that ranking became C1–C8:** CC 20, 15, 14, 13, 13, 12, 12, 12.
- The last three CC-12 methods were left out:

| Method | CC | NLOC |
|---|---|---|
| `DefaultParser.handleProperties` | 12 | 26 |
| `HelpFormatter.findWrapPos` | 12 | 24 |
| `DefaultParser.handleToken` | 12 | 21 |

**Why they were left out:** the pilot used a fixed size of 8, and these three are the shortest (lowest NLOC) of the five CC-12 methods. The three CC-12 methods that were included have NLOC 45, 43 and 40. No other reason, such as code content, appears anywhere in the record. The presentation says only that they "were left out of the pilot". Why the size was 8 and not 11 isn't written down anywhere, so that's **unknown** beyond "pilot size".

Separately, `PatternOptionBuilder.isValueCode` (CC 10, 3 NLOC) is below the CC ≥ 12 cut-off. The deck mentions it only as an example of a high CC on trivial code.

## e. Did every Gate 1 pass add at least one new helper method?

**Yes.**
- **48 GPT/Claude runs:** 42 of 42 passes added at least one new helper. The minimum was 2 helpers, and the mean was 3.30 for GPT and 4.37 for Claude.
- **All 144 runs:** 125 of 125 passes added at least one, with a minimum of 1.

**How a helper is counted:** a method Lizard finds in the spliced region whose signature didn't exist before. This is the `helpers` and `extracted` columns. All 125 passing rows have `extracted = True`.

## f. Presentation numbers that don't exactly match `results.jsonl`

I recomputed every number in the deck from `results.jsonl`. The following matched exactly:
- Gate 1 counts per model, and compile vs test failure counts;
- per-model flips and run-pair agreement;
- C3 13/18;
- mean ΔCC −9.71 and ΔNLOC −30.34;
- medians −10 / −33;
- the category × model ΔCC table;
- mean helpers per model;
- the C5 example (CC 13→3, NLOC 29→8, 3 helpers, family CC 16).

The mismatches or caveats:

1. **Scope.** The deck reports 6 models and 144 outputs, not the 48 GPT/Claude runs. For the 48 runs alone:
   - GPT 23/24, Claude Sonnet 19/24;
   - mean ΔCC −9.83 (GPT) and −9.37 (Claude);
   - mean ΔNLOC −30.83 (GPT) and −28.79 (Claude);
   - overall 42/48, mean ΔCC −9.62, mean ΔNLOC −29.90.
2. **Slide 2** says Refactor Lab "saved 144 study outputs to results.jsonl". The file has **147** rows. The 3 smoke-test rows from batch `12070716` are excluded by `analysis.py`.
3. **Slide 3** says "1,002 JUnit tests run per output". The tests ran only for outputs that compiled: 125 of 144. The 19 compile failures ran no tests.
4. **Slide 13:**
   - It shows the relative ΔCC for "Branching" as **−69.0%**. The exact mean from the data is −69.054%, which rounds to **−69.1%**.
   - The cause is double rounding: `analysis.py` stores −69.05, and the deck then formats that as −69.0.
   - The other three categories round the same either way.
5. **Slide 16** gives the reason for excluding Gemini as "API billing unavailable (HTTP 402)". The 402 response was seen in manual tests and is recorded in the session log, not in `results.jsonl`. The only Gemini row there (`12070716-C5-gemini-r1`) says `"Empty or malformed output"`.
6. **Slide 6** shows the prompt with two extra line breaks added to fit the slide, after "readability" and after "same class.". The wording is identical. The exact text is in `cases/prompt_template.txt`.
7. **Slide 5** shows C5 without its two comment lines, and the slide says so. The models received the full source, including comments (`cases/C5_processProperties_before.java`).
8. **Slide 4's** numbers (514 methods, 11 with CC ≥ 12, `isValueCode` CC 10 / 3 NLOC) come from the Lizard scan in `analysis.json`, not from `results.jsonl`. They match `analysis.json`.
9. **Slide 14** charts (`figures/time.png`, `figures/helpers.png`): I checked the helper means. The time bars are drawn from `mean_model_secs` in `analysis.json`; I didn't compare them pixel by pixel.

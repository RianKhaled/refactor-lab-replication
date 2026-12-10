# Refactor Lab: handover package

Extract Method refactoring by LLMs on 8 methods from Apache Commons CLI (commit `ef1162e`). Each output is judged by two gates:
- **Gate 1:** it compiles and all 1,002 JUnit tests pass.
- **Gate 2:** ΔCC and ΔNLOC of the target method, measured by Lizard.

Read `NOTES.md` first. It answers the paper questions and explains why `results.jsonl` has 147 rows, not 48. `ENVIRONMENT.md` has tool versions, Maven commands and run times.

Nothing in this folder was re-run or edited. `data/results.jsonl` and `data/analysis_runs.csv` are byte-identical copies of the originals:

| File | SHA-256 |
|---|---|
| `data/results.jsonl` | `69af582c3358f297cc78dbab14eb5fa20a75a192b5093986068b02b0c0379ac7` |
| `data/analysis_runs.csv` | `5235b43d9ba114e8ae05b0c8be6aaa747a0da6e5263724bd3b9d18f2c26edfa2` |

## What each file is

### `data/`
| File | What it is |
|---|---|
| `results.jsonl` | **Raw results.** One JSON object per run (147 rows), written by the harness. Fields: `id`, `batch`, `case`, `method`, `category`, `model`, `model_version`, `run`, `status`, `step`, `gate1`, `compiles`, `tests`, `failure`, `tests_summary`, `before_ccn`/`after_ccn`/`d_ccn`, `before_nloc`/`after_nloc`/`d_nloc`, `extracted`, `helpers`, `family_ccn`, `max_helper_ccn`, `model_secs`, `total_secs`, `before_code`, `after_code`, and `log` on compile failures. |
| `analysis_runs.csv` | One row per run for the 144 main runs (batches `12070717` + `12070724`). Smoke rows are excluded. |
| `analysis_summary.csv` | One row per model: pass rates, failure types, ΔCC/ΔNLOC means and medians, helpers, time. |
| `analysis.json` | Everything the deck uses: the per-model, per-case and per-category summaries, run grids, compile errors, the Lizard scan of all 514 methods, and the list of excluded rows. |
| `demo-results.jsonl` | **Not study data.** 72 rows from live demos of the UI, written to a separate file so they never mixed with the study. Kept only because it holds model responses. |

### `harness/`
| File | What it does |
|---|---|
| `server.ts` | The Refactor Lab harness (Bun). It loads cases, builds the prompt (`prompt()`), calls each model CLI (`MODELS`), makes a git worktree per run, splices the returned code over the original line range, runs `mvn -o compile` then `mvn -o test`, reads Surefire XML, measures with Lizard, finds new helper methods, and appends a row to `results.jsonl`. It also serves the UI and the API (`/api/config`, `/api/run`, `/api/results`, `/api/events`). |
| `index.html` | The browser UI: pick cases, models and runs, then watch progress live and see before/after code. |
| `metrics.py` | Lizard wrapper. Prints every function in a Java file with start/end lines, CC, NLOC and parameter count, as JSON. |
| `analysis.py` | Builds `analysis.json`, `analysis_runs.csv` and `analysis_summary.csv` from `results.jsonl`. Keeps each model's complete 8×3 batch and drops Gemini. It also rescans `commons-cli/src/main` with Lizard (the 514-method scan). |
| `gemini_call.py` | Gemini REST caller. Reads the API key from the file named in the `GEMINI_KEY_FILE` environment variable. No key is included here. Gemini produced no usable output and is excluded. |
| `cases.json` | The 8 case definitions the harness reads: id, file, method, category. |

### `cases/`
| File | What it is |
|---|---|
| `cases_detail.csv` | The 8 cases with file path, class, method, Lizard signature, **start and end line, CC, NLOC**, parameter count and category, measured by Lizard 1.26.1 on the clean checkout at `ef1162e`. |
| `prompt_template.txt` | The **exact prompt**. `{CLASS_NAME}` and `{ORIGINAL_METHOD_SOURCE}` are the only parts that change per case. |
| `C*_before.java` | The exact original method source each model received. |

### `responses/`
| File | What it is |
|---|---|
| `<run id>.java` | For each of the 147 runs, the code the harness took from the model's answer: the longest ```` ```java ```` block, or the whole answer if there was no block. This is the code that was spliced in and compiled. The same text is the `after_code` field. |
| `aborted_smoke_12070714/` | The first smoke run (07:14 UTC), stopped when the server restarted. It has no rows in `results.jsonl`. For 3 GPT runs it keeps the full `prompt.txt`, the **complete raw answer** `answer.txt`, and the `git diff` of the worktree. C4's and C6's `answer.txt` files are empty. Most likely those calls were stopped before they finished, but the record doesn't show it directly. |

**What wasn't saved:**
- **Raw answers for the 147 rows.** The harness deleted each run's worktree when it finished, and the full CLI answer, including any text outside the code block, went with it. Only the extracted code survives.
- **Full Maven logs.** The harness kept only the `[ERROR]` lines of failed compiles. For passing runs it kept only the Surefire test count (`tests_summary`).

### `logs/compile_errors/`
`<run id>.log` holds the saved `[ERROR]` lines (up to 6) of the Maven compile for each of the 19 failed runs. These are the only build logs the harness saved.

### `figures/` and `deck/`
| File | What it is |
|---|---|
| `figures/*.png` | The chart images on the slides: Gate 1 pass rate, consistency, ΔCC by category, helpers, and time. `uj-logo.png` is the university logo. |
| `deck/build_deck.py` | Builds every chart (matplotlib) and the PowerPoint (python-pptx) from `analysis.json`. It reads `../analysis.json` and writes to `assets/`. |
| `deck/Part3-Refactoring-Results.pptx` / `.pdf` | The presentation, 17 slides. |

### Not included
- The `commons-cli` checkout and every git worktree.
- `target/` folders, `.venv`, caches and `.DS_Store`.
- An unused `jsoup` checkout (commit `d90d575`) that was cloned as a candidate subject and never run.

## Reproduce one run from a clean machine

**Requirements:**
- JDK 21 and Maven 3.9.
- Python 3.9+.
- Bun 1.4.
- git.
- Model CLIs, logged in, that can reach the same model ids. Use `codex` for GPT and `claude` for Claude. The model ids (`gpt-6.2-astra`, `claude-sonnet-5-5`, …) are hard-coded in `MODELS` in `server.ts`.

I wrote these steps from the harness code. I did not test them on a fresh machine.

```bash
mkdir refactor-lab && cd refactor-lab
cp /path/to/handover/harness/{server.ts,index.html,metrics.py,analysis.py,gemini_call.py,cases.json} .

git clone https://github.com/apache/commons-cli.git
git -C commons-cli checkout ef1162e8ff788607cb23cb907824f9ec6f45c98c

python3 -m venv .venv
.venv/bin/pip install lizard==1.26.1

(cd commons-cli && mvn -q test -Drat.skip -Djacoco.skip -Dmaven.javadoc.skip -Danimal.sniffer.skip)

RESULTS_FILE=repro-results.jsonl PORT=4317 bun server.ts &

curl -s -X POST localhost:4317/api/run \
  -H 'content-type: application/json' \
  -d '{"cases":["C5"],"models":["gpt"],"runs":1,"parallel":1}'

tail -f repro-results.jsonl
```

**What each step does:**
- **Copy and clone.** The harness expects `commons-cli/`, `.venv/`, `cases.json` and `metrics.py` next to `server.ts`.
- **The one online `mvn` run** fills the local Maven cache. The harness runs Maven offline (`-o`), so this step is required.
- **`RESULTS_FILE=repro-results.jsonl`** keeps the original `results.jsonl` untouched.
- **The `curl` call** starts one run: case C5, GPT, one run. You can also open http://localhost:4317 and click the same thing in the UI.

**Changing the run:**
- **Model:** use `"claude"` for Claude Sonnet, or `gpt6`, `opus`, `fable`, `haiku`.
- **All 48 GPT/Claude runs:** `"cases":["C1","C2","C3","C4","C5","C6","C7","C8"],"models":["gpt","claude"],"runs":3,"parallel":3`.

**Rebuilding the analysis:** `analysis.py` always reads `results.jsonl` and overwrites `analysis.json` and both CSVs in its own folder. Run it on a copy, never on the originals in this package.

**Results won't match exactly.** LLM output is not deterministic, so a re-run gives a new answer.

## Paper and licence note

This package accompanies the course paper "Behavioral Preservation and Maintainability Gains in LLM-Driven Extract Method Refactoring: An Empirical Study of GPT and Claude" (CCSW 325, University of Jeddah). The paper's main analysis uses batch `12070717` (48 runs); its "Additional Models" section uses batch `12070724` (96 runs).

The files in `cases/` and the `before_code` / `after_code` fields contain source code from, or derived from, Apache Commons CLI, which is licensed under the Apache License 2.0 (https://github.com/apache/commons-cli).

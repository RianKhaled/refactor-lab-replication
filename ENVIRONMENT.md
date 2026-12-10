# Environment

Everything below was captured on the machine that ran the experiment, on **2026-12-10**. The experiment itself ran on **2026-12-07**. Tool versions can change between those dates when CLIs auto-update. The `codex` and `claude` CLIs both do this, so their versions below are today's and may not be the exact versions used on 2026-12-07. No version was logged at run time.

## Command output (verbatim)

```
$ mvn -version
Apache Maven 3.9.16 (2bdd9fddda4b155ebf8000e807eb73fd829a51d5)
Maven home: /opt/homebrew/Cellar/maven/3.9.16/libexec
Java version: 21.0.8, vendor: Eclipse Adoptium, runtime: /Users/ammar/.sdkman/candidates/java/21.0.8-tem
Default locale: en_SA, platform encoding: UTF-8
OS name: "mac os x", version: "27.2.1", arch: "aarch64", family: "mac"

$ java -version
openjdk version "21.0.8" 2025-07-15 LTS
OpenJDK Runtime Environment Temurin-21.0.8+9 (build 21.0.8+9-LTS)
OpenJDK 64-Bit Server VM Temurin-21.0.8+9 (build 21.0.8+9-LTS, mixed mode, sharing)

$ python --version
zsh:1: command not found: python

$ python3 --version
Python 3.9.6

$ .venv/bin/python --version        # the interpreter the harness uses for Lizard
Python 3.9.6

$ .venv/bin/lizard --version
1.26.1

$ .venv/bin/python -m pip show lizard
Name: lizard
Version: 1.26.1
License: MIT

$ codex --version
codex-cli 0.175.0

$ claude --version
2.1.332 (Claude Code)

$ bun --version                      # runs the harness (server.ts)
1.4.5

$ git --version
git version 2.55.0

$ sw_vers
ProductName:		macOS
ProductVersion:		27.2.1
BuildVersion:		26B131

$ uname -mrs
Darwin 27.2.0 arm64
```

There is no `python` command on this machine, only `python3`. The harness calls `.venv/bin/python`, a virtualenv made from that same `python3` (3.9.6).

## Subject code

- Repository: https://github.com/apache/commons-cli
- Commit: `ef1162e8ff788607cb23cb907824f9ec6f45c98c`. `git status` on the checkout was clean when this was written.
- Test suite: 1,002 JUnit tests. Every output that compiled reported `1002 tests run, all passing`.

## Exact Maven commands the harness runs

Each run gets its own git worktree, and both commands run inside it (`harness/server.ts`, constant `MVN`):

```
mvn -o -q -Drat.skip -Djacoco.skip -Dmaven.javadoc.skip -Danimal.sniffer.skip -Dcheckstyle.skip -Dspotbugs.skip -Dpmd.skip -Djapicmp.skip -Dcyclonedx.skip -Dmoditect.skip compile
mvn -o -q -Drat.skip -Djacoco.skip -Dmaven.javadoc.skip -Danimal.sniffer.skip -Dcheckstyle.skip -Dspotbugs.skip -Dpmd.skip -Djapicmp.skip -Dcyclonedx.skip -Dmoditect.skip test
```

- The test step runs only if compile exits with code 0.
- Gate 1 passes when `mvn test` exits with code 0 and the Surefire XML reports in `target/surefire-reports/` count more than 0 tests.
- Before the runs, the offline (`-o`) cache was filled once, online, in the clean checkout with: `mvn -q test -Drat.skip -Djacoco.skip -Dmaven.javadoc.skip -Danimal.sniffer.skip`.

## Lizard command

`.venv/bin/python metrics.py <file.java>`. This calls `lizard.analyze_file()` and returns CC (`cyclomatic_complexity`), NLOC, and the start and end line of every function in the file.

## When the runs happened

`results.jsonl` has **no per-run timestamps**. The times below come from three sources:

1. **The batch id.** The harness builds it from the UTC start time, as `MMDDHHMM` (`new Date().toISOString()`).
2. **The session log** of the agent that ran the harness. Its tool calls carry timestamps.
3. **The file modification time** of `results.jsonl`.

All times are on 2026-12-07, in UTC. Local time is UTC+3.

| Batch | Rows | Models | Start | End |
|---|---|---|---|---|
| `12070714` | 0 (never finished) | gpt | 07:14 UTC (batch id) | Stopped when the server restarted. Only 3 leftover worktrees remain (see `responses/aborted_smoke_12070714/`). |
| `12070716` | 3 (smoke test, not in the analysis) | gpt, gemini, claude (C5 only) | 07:16 UTC (batch id) | Before 07:17 UTC |
| **`12070717`** | **48: the GPT + Claude Sonnet runs** | gpt (gpt-6.2-astra), claude (claude-sonnet-5-5) | **07:17:03 UTC**: the session log shows `POST /api/run` with 8 cases × 2 models × 3 runs | **By 07:23:40 UTC.** A poll every 20 s saw the server idle at 07:23:40 with 51 rows in the file. |
| `12070724` | 96 | gpt6, opus, fable, haiku | 07:24 UTC (batch id) | 07:51:37 UTC: the last modification of `results.jsonl` (10:51:37 +03:00) |

So the 48 GPT/Claude runs took place between **2026-12-07 07:17:03 and 07:23:40 UTC**, three at a time.

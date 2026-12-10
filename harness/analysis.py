import csv
import json
import re
import statistics
import subprocess
from collections import defaultdict
from itertools import combinations
from pathlib import Path

ROOT = Path(__file__).parent
CASES = [c["id"] for c in json.loads((ROOT / "cases.json").read_text())]
RUNS = [1, 2, 3]
EXCLUDED_MODELS = {"gemini"}

rows = [json.loads(l) for l in (ROOT / "results.jsonl").read_text().splitlines() if l.strip()]


def complete(batch_rows):
    keys = {(r["case"], r["run"]) for r in batch_rows}
    return all((c, n) in keys for c in CASES for n in RUNS) and len(batch_rows) == len(CASES) * len(RUNS)


by_model_batch = defaultdict(list)
for r in rows:
    by_model_batch[(r["model"], r["batch"])].append(r)

main = {}
for (model, batch), rs in sorted(by_model_batch.items()):
    if model in EXCLUDED_MODELS or not complete(rs):
        continue
    if model not in main or batch > main[model][0]:
        main[model] = (batch, rs)

excluded = [
    {"model": m, "batch": b, "rows": len(rs), "reason": "excluded model" if m in EXCLUDED_MODELS else "not the main 8x3 batch"}
    for (m, b), rs in sorted(by_model_batch.items())
    if main.get(m, (None,))[0] != b
]


def mean(xs):
    return round(statistics.mean(xs), 2) if xs else None


def median(xs):
    return statistics.median(xs) if xs else None


def summarize(rs):
    n = len(rs)
    passed = [r for r in rs if r.get("gate1")]
    return {
        "runs": n,
        "gate1_pass": len(passed),
        "gate1_pass_rate": round(100 * len(passed) / n, 1) if n else None,
        "compile_failures": sum(r.get("failure") == "Compilation error" for r in rs),
        "test_regressions": sum(r.get("failure") == "Test regression" for r in rs),
        "no_usable_code": sum(r.get("failure") == "Empty or malformed output" for r in rs),
        "harness_errors": sum(r.get("step") == "Harness error" for r in rs),
        "extracted_runs": sum(bool(r.get("extracted")) for r in rs),
        "extraction_rate": round(100 * sum(bool(r.get("extracted")) for r in rs) / n, 1) if n else None,
        "extracted_of_passing": sum(bool(r.get("extracted")) for r in passed),
        "mean_d_ccn": mean([r["d_ccn"] for r in passed if r.get("d_ccn") is not None]),
        "median_d_ccn": median([r["d_ccn"] for r in passed if r.get("d_ccn") is not None]),
        "mean_d_nloc": mean([r["d_nloc"] for r in passed if r.get("d_nloc") is not None]),
        "median_d_nloc": median([r["d_nloc"] for r in passed if r.get("d_nloc") is not None]),
        "mean_pct_ccn_change": mean([100 * r["d_ccn"] / r["before_ccn"] for r in passed if r.get("d_ccn") is not None]),
        "mean_after_ccn": mean([r["after_ccn"] for r in passed if r.get("after_ccn") is not None]),
        "mean_before_ccn": mean([r["before_ccn"] for r in passed if r.get("before_ccn") is not None]),
        "mean_family_ccn": mean([r["family_ccn"] for r in passed if r.get("family_ccn") is not None]),
        "mean_helpers": mean([r["helpers"] for r in passed if r.get("helpers") is not None]),
        "mean_max_helper_ccn": mean([r["max_helper_ccn"] for r in passed if r.get("max_helper_ccn") is not None]),
        "mean_model_secs": mean([r["model_secs"] for r in rs if r.get("model_secs") is not None]),
        "median_model_secs": median([r["model_secs"] for r in rs if r.get("model_secs") is not None]),
    }


models = {}
for model, (batch, rs) in main.items():
    s = summarize(rs)
    s["batch"] = batch
    s["model_version"] = sorted({r.get("model_version") for r in rs if r.get("model_version")})
    grid = {c: {str(n): next(r for r in rs if r["case"] == c and r["run"] == n).get("gate1", False) for n in RUNS} for c in CASES}
    s["grid"] = grid
    s["cases_3of3_pass"] = sum(all(g.values()) for g in grid.values())
    s["cases_0of3_pass"] = sum(not any(g.values()) for g in grid.values())
    s["cases_mixed"] = [c for c, g in grid.items() if len(set(g.values())) > 1]
    s["cases_stable"] = len(CASES) - len(s["cases_mixed"])
    pairs = [(c, a, b) for c in CASES for a, b in combinations(RUNS, 2)]
    agree = sum(grid[c][str(a)] == grid[c][str(b)] for c, a, b in pairs)
    s["pair_agreement"] = {"agree": agree, "pairs": len(pairs), "rate": round(100 * agree / len(pairs), 1)}
    dccn_pairs = []
    for c in CASES:
        cr = {r["run"]: r for r in rs if r["case"] == c and r.get("gate1")}
        for a, b in combinations(RUNS, 2):
            if a in cr and b in cr:
                dccn_pairs.append(cr[a]["d_ccn"] == cr[b]["d_ccn"])
    s["pair_same_d_ccn"] = {"same": sum(dccn_pairs), "pairs": len(dccn_pairs)}
    s["compile_errors"] = [
        {"case": r["case"], "run": r["run"], "error": next((re.sub(r"^.*\.java:\[\d+,\d+\]\s*", "", l).strip() for l in (r.get("log") or "").splitlines() if ".java:[" in l), None)}
        for r in sorted(rs, key=lambda r: (r["case"], r["run"])) if r.get("failure") == "Compilation error"
    ]
    s["per_case"] = {c: summarize([r for r in rs if r["case"] == c]) for c in CASES}
    cats = sorted({r["category"] for r in rs})
    s["per_category"] = {k: summarize([r for r in rs if r["category"] == k]) for k in cats}
    models[model] = s

all_main = [r for _, rs in main.values() for r in rs]
case_info = {}
for c in CASES:
    r0 = next(r for r in all_main if r["case"] == c)
    case_info[c] = {"method": r0["method"], "category": r0["category"], "before_ccn": r0.get("before_ccn"), "before_nloc": r0.get("before_nloc")}

scan = []
for f in sorted((ROOT / "commons-cli/src/main").rglob("*.java")):
    for fn in json.loads(subprocess.run([str(ROOT / ".venv/bin/python"), str(ROOT / "metrics.py"), str(f)], capture_output=True, text=True).stdout or "[]"):
        scan.append({"file": f.name, "name": fn["name"], "ccn": fn["ccn"], "nloc": fn["nloc"]})
scan.sort(key=lambda x: (-x["ccn"], -x["nloc"]))
selected = {(case_info[c]["method"], c) for c in CASES}
dataset_scan = {
    "java_files": len({x["file"] for x in scan}),
    "methods": len(scan),
    "methods_ccn_ge_12": sum(x["ccn"] >= 12 for x in scan),
    "methods_ccn_ge_10": sum(x["ccn"] >= 10 for x in scan),
    "median_ccn": statistics.median(x["ccn"] for x in scan),
    "selected_ccn_range": [min(case_info[c]["before_ccn"] for c in CASES), max(case_info[c]["before_ccn"] for c in CASES)],
    "top": scan[:13],
}
tests_counts = sorted({int(r["tests_summary"].split()[0]) for r in all_main if r.get("tests_summary")})

out = {
    "dataset_scan": dataset_scan,
    "junit_tests_run": tests_counts,
    "main_batches": {m: b for m, (b, _) in main.items()},
    "excluded_rows": excluded,
    "cases": case_info,
    "overall": summarize(all_main),
    "overall_per_case": {c: summarize([r for r in all_main if r["case"] == c]) for c in CASES},
    "overall_per_category": {k: summarize([r for r in all_main if r["category"] == k]) for k in sorted({r["category"] for r in all_main})},
    "models": models,
}
(ROOT / "analysis.json").write_text(json.dumps(out, indent=2))

fields = ["model", "model_version", "batch", "case", "method", "category", "run", "status", "gate1", "compiles", "tests", "failure", "extracted", "helpers", "before_ccn", "after_ccn", "d_ccn", "before_nloc", "after_nloc", "d_nloc", "family_ccn", "max_helper_ccn", "model_secs", "total_secs", "tests_summary"]
with open(ROOT / "analysis_runs.csv", "w", newline="") as f:
    w = csv.DictWriter(f, fieldnames=fields, extrasaction="ignore")
    w.writeheader()
    for r in sorted(all_main, key=lambda r: (r["model"], r["case"], r["run"])):
        w.writerow(r)

sfields = ["model", "model_version", "batch", "runs", "gate1_pass", "gate1_pass_rate", "compile_failures", "test_regressions", "no_usable_code", "harness_errors", "extracted_runs", "extraction_rate", "cases_3of3_pass", "cases_stable", "mean_d_ccn", "median_d_ccn", "mean_d_nloc", "median_d_nloc", "mean_helpers", "mean_family_ccn", "mean_model_secs"]
with open(ROOT / "analysis_summary.csv", "w", newline="") as f:
    w = csv.DictWriter(f, fieldnames=sfields, extrasaction="ignore")
    w.writeheader()
    for m, s in models.items():
        w.writerow({"model": m, **s, "model_version": ";".join(s["model_version"])})

for m, s in models.items():
    print(m, s["batch"], s["model_version"], f'{s["gate1_pass"]}/{s["runs"]}', s["gate1_pass_rate"], "comp", s["compile_failures"], "reg", s["test_regressions"], "none", s["no_usable_code"], "3/3", s["cases_3of3_pass"], "stable", s["cases_stable"], "dCC", s["mean_d_ccn"], s["median_d_ccn"], "dNLOC", s["mean_d_nloc"], s["median_d_nloc"], "help", s["mean_helpers"], "secs", s["mean_model_secs"])

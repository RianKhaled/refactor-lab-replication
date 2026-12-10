import { mkdirSync, readdirSync, readFileSync, writeFileSync, appendFileSync, existsSync, rmSync } from "fs"
import { join } from "path"

const ROOT = import.meta.dir
const REPO = join(ROOT, "commons-cli")
const RUNS = join(ROOT, "runs")
const RESULTS = join(ROOT, process.env.RESULTS_FILE ?? "results.jsonl")
const LIZARD_PY = join(ROOT, ".venv/bin/python")
const PORT = Number(process.env.PORT ?? 4317)
mkdirSync(RUNS, { recursive: true })

type Case = { id: string; file: string; method: string; category: string }
type Fn = { name: string; long_name: string; start: number; end: number; ccn: number; nloc: number; params: number }

const cases: Case[] = JSON.parse(readFileSync(join(ROOT, "cases.json"), "utf8"))

const MODELS: Record<string, { label: string; cmd: (promptFile: string, outFile: string) => string[] }> = {
  gpt: { label: "OpenAI GPT-6.2", cmd: (p, o) => ["sh", "-c", `codex exec --skip-git-repo-check --sandbox read-only -m gpt-6.2-astra --output-last-message '${o}' - < '${p}' > /dev/null 2>&1; echo gpt-6.2-astra > '${o}.model'`] },
  gemini: { label: "Google Gemini Pro", cmd: (p, o) => [LIZARD_PY, join(ROOT, "gemini_call.py"), p, o] },
  gpt6: { label: "OpenAI GPT-6", cmd: (p, o) => ["sh", "-c", `codex exec --skip-git-repo-check --sandbox read-only -m gpt-6-astra --output-last-message '${o}' - < '${p}' > /dev/null 2>&1; echo gpt-6-astra > '${o}.model'`] },
  opus: { label: "Anthropic Claude Opus", cmd: (p, o) => ["sh", "-c", `claude -p --model claude-opus-5-5 < '${p}' > '${o}' 2>/dev/null; echo claude-opus-5-5 > '${o}.model'`] },
  fable: { label: "Anthropic Claude Fable", cmd: (p, o) => ["sh", "-c", `claude -p --model claude-fable-5-2 < '${p}' > '${o}' 2>/dev/null; echo claude-fable-5-2 > '${o}.model'`] },
  haiku: { label: "Anthropic Claude Haiku", cmd: (p, o) => ["sh", "-c", `claude -p --model claude-haiku-5-5 < '${p}' > '${o}' 2>/dev/null; echo claude-haiku-5-5 > '${o}.model'`] },
  claude: { label: "Anthropic Claude Sonnet", cmd: (p, o) => ["sh", "-c", `claude -p --model claude-sonnet-5-5 < '${p}' > '${o}' 2>/dev/null; echo claude-sonnet-5-5 > '${o}.model'`] },
}

const clients = new Set<ReadableStreamDefaultController>()
function emit(event: string, data: unknown) {
  const msg = `event: ${event}\ndata: ${JSON.stringify(data)}\n\n`
  for (const c of clients) {
    try { c.enqueue(msg) } catch { clients.delete(c) }
  }
}

async function sh(cmd: string[], cwd: string, timeoutMs = 600_000) {
  const p = Bun.spawn(cmd, { cwd, stdout: "pipe", stderr: "pipe", env: { ...process.env, GEMINI_KEY_FILE: process.env.GEMINI_KEY_FILE ?? "" } })
  const timer = setTimeout(() => p.kill(), timeoutMs)
  const [out, err] = await Promise.all([new Response(p.stdout).text(), new Response(p.stderr).text()])
  const code = await p.exited
  clearTimeout(timer)
  return { code, out, err }
}

async function metrics(file: string): Promise<Fn[]> {
  const r = await sh([LIZARD_PY, join(ROOT, "metrics.py"), file], ROOT)
  return JSON.parse(r.out || "[]")
}

function pickTarget(fns: Fn[], method: string) {
  return fns.filter((f) => f.name.split("::").pop() === method).sort((a, b) => b.ccn - a.ccn)[0]
}

function extractCode(text: string) {
  const blocks = [...text.matchAll(/```(?:java)?\s*\n([\s\S]*?)```/g)].map((m) => m[1])
  if (blocks.length) return blocks.sort((a, b) => b.length - a.length)[0].trim()
  return text.trim()
}

const baseline = new Map<string, { target: Fn; fns: Fn[]; source: string; lines: string[] }>()
async function getBaseline(c: Case) {
  if (baseline.has(c.id)) return baseline.get(c.id)!
  const path = join(REPO, c.file)
  const fns = await metrics(path)
  const target = pickTarget(fns, c.method)
  const lines = readFileSync(path, "utf8").split("\n")
  const source = lines.slice(target.start - 1, target.end).join("\n")
  const b = { target, fns, source, lines }
  baseline.set(c.id, b)
  return b
}

function prompt(c: Case, source: string) {
  const cls = c.file.split("/").pop()!.replace(".java", "")
  return `You are refactoring real production Java code from Apache Commons CLI, class ${cls}.
Apply the Extract Method refactoring to the method below to improve readability and reduce its cyclomatic complexity.
Constraints:
- Behavior must stay exactly the same. The project's existing JUnit tests must still pass.
- Keep the method's name, parameters, return type, annotations and thrown exceptions unchanged.
- Move cohesive blocks into new private helper methods in the same class. Do not change any other code.
- Do not add comments or Javadoc.
Output format: return ONLY one \`\`\`java code block containing the refactored method followed by the new helper methods, ready to replace the original method in place. No explanation.

Original method:
\`\`\`java
${source}
\`\`\``
}

const MVN = ["mvn", "-o", "-q", "-Drat.skip", "-Djacoco.skip", "-Dmaven.javadoc.skip", "-Danimal.sniffer.skip", "-Dcheckstyle.skip", "-Dspotbugs.skip", "-Dpmd.skip", "-Djapicmp.skip", "-Dcyclonedx.skip", "-Dmoditect.skip"]

async function runOne(c: Case, model: string, run: number, batch: string) {
  const id = `${batch}-${c.id}-${model}-r${run}`
  const dir = join(RUNS, id)
  const started = Date.now()
  const row: Record<string, unknown> = { id, batch, case: c.id, method: c.method, category: c.category, model, run, status: "running", step: "Preparing" }
  const update = (patch: Record<string, unknown>) => { Object.assign(row, patch); emit("row", row) }
  update({})
  try {
    const base = await getBaseline(c)
    update({ before_ccn: base.target.ccn, before_nloc: base.target.nloc })
    if (existsSync(dir)) rmSync(dir, { recursive: true, force: true })
    await sh(["git", "worktree", "add", "-f", "--detach", dir, "HEAD"], REPO)
    const pFile = join(dir, ".prompt.txt")
    const oFile = join(dir, ".answer.txt")
    writeFileSync(pFile, prompt(c, base.source))
    update({ step: `Asking ${MODELS[model].label}` })
    const t0 = Date.now()
    await sh(MODELS[model].cmd(pFile, oFile), dir, 600_000)
    const answer = existsSync(oFile) ? readFileSync(oFile, "utf8") : ""
    const code = extractCode(answer)
    update({ model_secs: Math.round((Date.now() - t0) / 1000), model_version: existsSync(oFile + ".model") ? readFileSync(oFile + ".model", "utf8").trim() : null })
    if (!code || !code.includes(c.method)) {
      update({ status: "failed", step: "No usable code returned", gate1: false, compiles: false, tests: false, failure: "Empty or malformed output" })
      return finish(row, started, dir, base.source, code)
    }
    const target = join(dir, c.file)
    const newLines = [...base.lines.slice(0, base.target.start - 1), ...code.split("\n"), ...base.lines.slice(base.target.end)]
    writeFileSync(target, newLines.join("\n"))
    update({ step: "Compiling" })
    const comp = await sh([...MVN, "compile"], dir)
    if (comp.code !== 0) {
      update({ status: "failed", step: "Compilation failed", gate1: false, compiles: false, tests: false, failure: "Compilation error", log: (comp.out + comp.err).split("\n").filter((l) => l.includes("ERROR")).slice(0, 6).join("\n") })
      return finish(row, started, dir, base.source, code)
    }
    update({ step: "Running JUnit tests", compiles: true })
    const test = await sh([...MVN, "test"], dir)
    const repDir = join(dir, "target/surefire-reports")
    const testsRun = existsSync(repDir) ? readdirSync(repDir).filter((f) => f.endsWith(".xml")).reduce((sum, f) => sum + Number(readFileSync(join(repDir, f), "utf8").match(/<testsuite[^>]*\stests="(\d+)"/)?.[1] ?? 0), 0) : 0
    const testsPass = test.code === 0 && testsRun > 0
    const summary = `${testsRun} tests run${testsPass ? ", all passing" : ", failures present"}`
    const after = await metrics(target)
    const beforeNames = new Set(base.fns.map((f) => f.long_name))
    const t = pickTarget(after.filter((f) => f.start >= base.target.start - 5), c.method) ?? pickTarget(after, c.method)
    const helpers = after.filter((f) => !beforeNames.has(f.long_name) && f !== t && f.start >= base.target.start - 1 && f.start <= base.target.start + code.split("\n").length)
    const familyCcn = (t?.ccn ?? 0) + helpers.reduce((s, h) => s + h.ccn, 0)
    update({
      status: testsPass ? "passed" : "failed",
      step: testsPass ? "Done" : "Tests failed",
      gate1: testsPass,
      tests: testsPass,
      tests_summary: summary,
      failure: testsPass ? null : "Test regression",
      extracted: helpers.length > 0,
      helpers: helpers.length,
      after_ccn: t?.ccn ?? null,
      after_nloc: t?.nloc ?? null,
      d_ccn: t ? t.ccn - base.target.ccn : null,
      d_nloc: t ? t.nloc - base.target.nloc : null,
      family_ccn: familyCcn,
      max_helper_ccn: helpers.length ? Math.max(...helpers.map((h) => h.ccn)) : null,
    })
    return finish(row, started, dir, base.source, code)
  } catch (e) {
    update({ status: "failed", step: "Harness error", failure: String(e) })
    return finish(row, started, dir, "", "")
  }
}

async function finish(row: Record<string, unknown>, started: number, dir: string, before: string, after: string) {
  row.total_secs = Math.round((Date.now() - started) / 1000)
  row.before_code = before
  row.after_code = after
  emit("row", row)
  appendFileSync(RESULTS, JSON.stringify(row) + "\n")
  await sh(["git", "worktree", "remove", "--force", dir], REPO)
  return row
}

let running = false
async function runBatch(caseIds: string[], models: string[], runs: number, parallel: number) {
  running = true
  const batch = new Date().toISOString().replace(/[-:T]/g, "").slice(4, 12)
  const jobs: (() => Promise<unknown>)[] = []
  for (let r = 1; r <= runs; r++) for (const cid of caseIds) for (const m of models) {
    const c = cases.find((x) => x.id === cid)
    if (c && MODELS[m]) jobs.push(() => runOne(c, m, r, batch))
  }
  emit("batch", { batch, total: jobs.length })
  let i = 0
  await Promise.all(Array.from({ length: parallel }, async () => { while (i < jobs.length) await jobs[i++]() }))
  running = false
  emit("done", { batch })
}

function allResults() {
  if (!existsSync(RESULTS)) return []
  return readFileSync(RESULTS, "utf8").trim().split("\n").filter(Boolean).map((l) => JSON.parse(l))
}

Bun.serve({
  port: PORT,
  idleTimeout: 0,
  async fetch(req) {
    const url = new URL(req.url)
    if (url.pathname === "/") return new Response(Bun.file(join(ROOT, "index.html")))
    if (url.pathname === "/api/config") {
      const enriched = await Promise.all(cases.map(async (c) => { const b = await getBaseline(c); return { ...c, ccn: b.target.ccn, nloc: b.target.nloc } }))
      return Response.json({ cases: enriched, models: Object.entries(MODELS).map(([id, m]) => ({ id, label: m.label })), running })
    }
    if (url.pathname === "/api/results") return Response.json(allResults())
    if (url.pathname === "/api/run" && req.method === "POST") {
      if (running) return Response.json({ error: "A batch is already running" }, { status: 409 })
      const b = await req.json()
      runBatch(b.cases, b.models, Math.min(3, Math.max(1, b.runs ?? 1)), Math.min(6, Math.max(1, b.parallel ?? 3)))
      return Response.json({ ok: true })
    }
    if (url.pathname === "/api/events") {
      let ctrl: ReadableStreamDefaultController
      return new Response(new ReadableStream({ start(c) { ctrl = c; clients.add(c); c.enqueue(": ok\n\n") }, cancel() { clients.delete(ctrl) } }), { headers: { "content-type": "text/event-stream", "cache-control": "no-cache" } })
    }
    return new Response("Not found", { status: 404 })
  },
})
console.log(`Refactor Lab on http://localhost:${PORT}`)

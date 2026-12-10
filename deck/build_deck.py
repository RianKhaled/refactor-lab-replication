import json
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_CONNECTOR, MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.util import Emu, Inches, Pt

DECK = Path(__file__).parent
ROOT = DECK.parent
ASSETS = DECK / "assets"
ASSETS.mkdir(exist_ok=True)

A = json.loads((ROOT / "analysis.json").read_text())
CASES_CFG = json.loads((ROOT / "cases.json").read_text())
ROWS = [json.loads(l) for l in (ROOT / "results.jsonl").read_text().splitlines() if l.strip()]
MAIN = {(r["model"], r["batch"]) for r in ROWS} & {(m, b) for m, b in A["main_batches"].items()}
MAIN_ROWS = [r for r in ROWS if (r["model"], r["batch"]) in MAIN]

ORDER = ["gpt", "gpt6", "claude", "opus", "fable", "haiku"]
NAMES = {"gpt": "GPT-6.2", "gpt6": "GPT-6", "claude": "Claude Sonnet", "opus": "Claude Opus", "fable": "Claude Fable", "haiku": "Claude Haiku"}
MODELS = [m for m in ORDER if m in A["models"]] + [m for m in A["models"] if m not in ORDER]
M = A["models"]
CASES = list(A["cases"].keys())
NM = len(MODELS)
NRUNS = len(MAIN_ROWS)

BG = RGBColor(0x0F, 0x12, 0x16)
PANEL = RGBColor(0x18, 0x1D, 0x24)
LINE = RGBColor(0x2A, 0x31, 0x3B)
TEXT = RGBColor(0xEC, 0xEF, 0xF3)
MUTED = RGBColor(0x8C, 0x96, 0xA3)
AMBER = RGBColor(0xFF, 0xB0, 0x20)
CORAL = RGBColor(0xEF, 0x5A, 0x5A)
HEX = {"bg": "#0F1216", "panel": "#181D24", "line": "#2A313B", "text": "#ECEFF3", "muted": "#8C96A3", "amber": "#FFB020", "coral": "#EF5A5A"}
FONT = "Avenir Next"
MONO = "Menlo"

plt.rcParams.update({
    "font.family": "Helvetica Neue", "font.size": 15, "font.weight": "normal", "text.color": HEX["text"], "axes.labelcolor": HEX["muted"],
    "xtick.color": HEX["muted"], "ytick.color": HEX["muted"], "axes.edgecolor": HEX["line"],
    "figure.facecolor": HEX["bg"], "axes.facecolor": HEX["bg"], "savefig.facecolor": HEX["bg"],
})


def name(m):
    return NAMES.get(m, m)


def fmt(x, d=1):
    if x is None:
        return "n/a"
    if float(x).is_integer():
        return f"{int(x)}"
    return f"{x:.{d}f}"


def signed(x, d=1):
    s = fmt(x, d)
    return s if s.startswith("-") or s == "n/a" else f"+{s}"


prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)
BLANK = prs.slide_layouts[6]
TOTAL = 17


def box(slide, x, y, w, h, fill=None, line=None, shape=MSO_SHAPE.RECTANGLE, lw=1):
    s = slide.shapes.add_shape(shape, Inches(x), Inches(y), Inches(w), Inches(h))
    if fill is None:
        s.fill.background()
    else:
        s.fill.solid()
        s.fill.fore_color.rgb = fill
    if line is None:
        s.line.fill.background()
    else:
        s.line.color.rgb = line
        s.line.width = Pt(lw)
    s.shadow.inherit = False
    if shape == MSO_SHAPE.ROUNDED_RECTANGLE:
        s.adjustments[0] = 0.06
    return s


def text(slide, x, y, w, h, runs, size=16, color=TEXT, bold=False, align=PP_ALIGN.LEFT, font=FONT, anchor=MSO_ANCHOR.TOP, spacing=1.1, after=0):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    tf.vertical_anchor = anchor
    paras = runs if isinstance(runs, list) else [runs]
    for i, p in enumerate(paras):
        para = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        para.alignment = align
        para.line_spacing = spacing
        para.space_after = Pt(after)
        segs = [(p, {})] if isinstance(p, str) else p
        for seg, st in segs:
            r = para.add_run()
            r.text = seg
            r.font.name = st.get("font", font)
            r.font.size = Pt(st.get("size", size))
            r.font.bold = st.get("bold", bold)
            r.font.color.rgb = st.get("color", color)
    return tb


def borders(table, color=LINE):
    from pptx.oxml.ns import qn
    for row in table.rows:
        for cell in row.cells:
            tcPr = cell._tc.get_or_add_tcPr()
            for idx, tag in enumerate(("a:lnL", "a:lnR", "a:lnT", "a:lnB")):
                for old in tcPr.findall(qn(tag)):
                    tcPr.remove(old)
                ln = tcPr.makeelement(qn(tag), {"w": "9525"})
                sf = ln.makeelement(qn("a:solidFill"), {})
                clr = sf.makeelement(qn("a:srgbClr"), {"val": str(color)})
                sf.append(clr)
                ln.append(sf)
                tcPr.insert(idx, ln)


def new_slide(n, kicker, title):
    s = prs.slides.add_slide(BLANK)
    s.background.fill.solid()
    s.background.fill.fore_color.rgb = BG
    box(s, 0, 0, 0.12, 7.5, fill=AMBER)
    if kicker:
        text(s, 0.75, 0.5, 9, 0.3, kicker.upper(), size=12, color=AMBER, bold=True)
    if title:
        text(s, 0.75, 0.82, 11.6, 0.9, title, size=30, bold=True)
    box(s, 0.75, 6.92, 11.83, 0.01, fill=LINE)
    text(s, 0.75, 7.02, 3, 0.25, "CCSW 325", size=11, color=MUTED, bold=True)
    text(s, 8.58, 7.02, 4, 0.25, (("Extract Method study   ", {"color": MUTED}), (f"{n:02d}", {"color": AMBER, "bold": True}), (f" / {TOTAL}", {"color": MUTED})), size=11, align=PP_ALIGN.RIGHT)
    return s


def code(slide, x, y, w, h, src, size=11):
    box(slide, x, y, w, h, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    text(slide, x + 0.25, y + 0.2, w - 0.5, h - 0.4, src.split("\n"), size=size, font=MONO, color=TEXT, spacing=1.0)


def card(slide, x, y, w, h, head, body, num=None, head_size=17, body_size=13.5):
    box(slide, x, y, w, h, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    yy = y + 0.25
    if num:
        text(slide, x + 0.3, yy, w - 0.6, 0.3, num, size=13, color=AMBER, bold=True)
        yy += 0.35
    text(slide, x + 0.3, yy, w - 0.6, 0.45, head, size=head_size, bold=True)
    text(slide, x + 0.3, yy + 0.5, w - 0.6, h - (yy - y) - 0.6, body, size=body_size, color=MUTED)


def stat(slide, x, y, big, small, w=3, big_size=54):
    text(slide, x, y, w, 0.9, big, size=big_size, bold=True, color=AMBER)
    text(slide, x, y + 0.95, w, 0.6, small, size=15, color=TEXT)


def picture(slide, path, x, y, w=None, h=None):
    return slide.shapes.add_picture(str(path), Inches(x), Inches(y), Inches(w) if w else None, Inches(h) if h else None)


def arrow(slide, x1, y1, x2, y2, color=AMBER, w=1.75):
    c = slide.shapes.add_connector(MSO_CONNECTOR.STRAIGHT, Inches(x1), Inches(y1), Inches(x2), Inches(y2))
    c.line.color.rgb = color
    c.line.width = Pt(w)
    ln = c.line._get_or_add_ln()
    from pptx.oxml.ns import qn
    tail = ln.makeelement(qn("a:tailEnd"), {"type": "triangle", "w": "med", "len": "med"})
    ln.append(tail)
    return c


def savefig(fig, fname):
    p = ASSETS / fname
    fig.savefig(p, dpi=220, bbox_inches="tight", pad_inches=0.05)
    plt.close(fig)
    return p


def clean(ax, grid_axis="y"):
    for sp in ["top", "right"]:
        ax.spines[sp].set_visible(False)
    ax.spines["left"].set_color(HEX["line"])
    ax.spines["bottom"].set_color(HEX["line"])
    ax.grid(axis=grid_axis, color=HEX["line"], linewidth=0.8)
    ax.set_axisbelow(True)
    ax.tick_params(length=0)


versions = {m: ", ".join(M[m]["model_version"]) for m in MODELS}
cat_counts = {}
for c in CASES:
    cat_counts[A["cases"][c]["category"]] = cat_counts.get(A["cases"][c]["category"], 0) + 1
cat_order = sorted(cat_counts, key=lambda k: (-cat_counts[k], k))
cls = {c["id"]: c["file"].split("/")[-1].replace(".java", "") for c in CASES_CFG}
ov = A["overall"]
ds = A["dataset_scan"]
tests_n = A["junit_tests_run"][0]
best_rate = max(M[m]["gate1_pass_rate"] for m in MODELS)
best = [m for m in MODELS if M[m]["gate1_pass_rate"] == best_rate]
worst_rate = min(M[m]["gate1_pass_rate"] for m in MODELS)
worst = [m for m in MODELS if M[m]["gate1_pass_rate"] == worst_rate]


def join_names(ms):
    ns = [name(m) for m in ms]
    return ns[0] if len(ns) == 1 else ", ".join(ns[:-1]) + " and " + ns[-1]


s = prs.slides.add_slide(BLANK)
s.background.fill.solid()
s.background.fill.fore_color.rgb = BG
box(s, 0, 0, 0.12, 7.5, fill=AMBER)
text(s, 0.75, 0.6, 9, 0.3, "UNIVERSITY OF JEDDAH / CCSW 325 / PART 3", size=13, color=AMBER, bold=True)
picture(s, ASSETS / "uj-logo.png", 11.45, 0.45, h=1.15)
text(s, 0.75, 1.3, 8.0, 2.0, ["Refactoring Java with LLMs:", "Extract Method", (("under two gates", {"color": AMBER}),)], size=38, bold=True, spacing=0.95)
text(s, 0.75, 3.3, 7.6, 0.6, "Part of: Behavioral Preservation and Maintainability Gains in LLM-Driven Code Refactoring: An Empirical Study", size=13, color=MUTED)
text(s, 0.75, 4.15, 5, 0.3, "PROJECT TEAM", size=12, color=AMBER, bold=True)
team = ["Rian Othaib", "Ammar Babasit", "Ibrahim Abualghayth", "Mohammed Al-Qasabji", "Mohammed Mamdouh"]
text(s, 0.75, 4.5, 5, 2.2, team, size=17, spacing=1.25)
text(s, 5.2, 4.15, 3.5, 0.3, "SUPERVISOR", size=12, color=AMBER, bold=True)
text(s, 5.2, 4.5, 3.5, 0.4, "Mohammad Alahmadi", size=17)
bx, by = 9.0, 2.35
box(s, bx, by, 3.4, 1.25, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
text(s, bx + 0.25, by + 0.2, 3, 0.3, "processProperties()", size=13, font=MONO, color=TEXT)
text(s, bx + 0.25, by + 0.6, 3, 0.5, (("CC ", {"color": MUTED}), ("13", {"color": TEXT, "bold": True}), ("  ·  NLOC ", {"color": MUTED}), ("29", {"color": TEXT, "bold": True})), size=13)
hy = 4.55
for i, h in enumerate(["processProperty()", "addPropertyValueIfEmpty()", "isEnabledPropertyValue()"]):
    yy = hy + i * 0.62
    box(s, bx + 0.55, yy, 2.85, 0.46, fill=PANEL, line=AMBER, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    text(s, bx + 0.7, yy + 0.1, 2.7, 0.3, h, size=11, font=MONO)
    c = s.shapes.add_connector(MSO_CONNECTOR.ELBOW, Inches(bx + 0.3), Inches(by + 1.25), Inches(bx + 0.55), Inches(yy + 0.23))
    c.line.color.rgb = AMBER
    c.line.width = Pt(1.25)
text(s, bx + 0.55, by + 1.42, 2.9, 0.4, (("after: CC ", {"color": MUTED}), ("3", {"color": AMBER, "bold": True}), ("  ·  NLOC ", {"color": MUTED}), ("8", {"color": AMBER, "bold": True}), ("  ·  3 helpers", {"color": MUTED})), size=12)
box(s, 0.75, 6.92, 11.83, 0.01, fill=LINE)
text(s, 0.75, 7.02, 3, 0.25, "CCSW 325", size=11, color=MUTED, bold=True)
text(s, 8.58, 7.02, 4, 0.25, (("01", {"color": AMBER, "bold": True}), (f" / {TOTAL}", {"color": MUTED})), size=11, align=PP_ALIGN.RIGHT)

s = new_slide(2, "Experiment", "What we tested")
text(s, 0.75, 1.75, 11.8, 0.6, ((f"{len(CASES)} methods", {"color": AMBER}), (" × ", {"color": MUTED}), ("3 runs", {"color": AMBER}), (" × ", {"color": MUTED}), (f"{NM} models", {"color": AMBER}), (" = ", {"color": MUTED}), (f"{NRUNS} refactorings", {"color": TEXT})), size=30, bold=True)
card(s, 0.75, 2.75, 3.6, 3.2, "The same 8 methods", ["The most complex methods in Apache Commons CLI, by Lizard cyclomatic complexity."], num="01")
card(s, 4.6, 2.75, 3.6, 3.2, "One prompt, three runs", ["Each model got an identical Extract Method prompt, three independent times per method."], num="02")
box(s, 8.45, 2.75, 4.13, 3.2, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
text(s, 8.75, 3.0, 3.6, 0.3, "03", size=13, color=AMBER, bold=True)
text(s, 8.75, 3.35, 3.6, 0.4, f"{NM} models", size=17, bold=True)
ml = [((name(m) + "  ", {"color": TEXT, "bold": True, "size": 13}), (versions[m], {"color": MUTED, "font": MONO, "size": 11})) for m in MODELS]
text(s, 8.75, 3.85, 3.7, 2.0, ml, size=13, spacing=1.18)
text(s, 0.75, 6.2, 11.8, 0.5, f"Refactor Lab ran one request per method, run and model, and saved {NRUNS} study outputs to results.jsonl.", size=14, color=MUTED)

s = new_slide(3, "Dataset", "The methods the models refactored")
stat(s, 0.75, 1.9, str(len(CASES)), "study methods (C1–C8)")
stat(s, 0.75, 3.75, f"{tests_n:,}", "JUnit tests run per output")
text(s, 4.4, 1.95, 8, 0.4, "Study methods by category", size=15, color=MUTED, bold=True)
maxc = max(cat_counts.values())
for i, k in enumerate(cat_order):
    yy = 2.5 + i * 0.75
    text(s, 4.4, yy, 4.0, 0.4, k, size=16)
    box(s, 8.5, yy + 0.04, 3.2 * cat_counts[k] / maxc, 0.34, fill=AMBER)
    text(s, 8.6 + 3.2 * cat_counts[k] / maxc, yy, 0.6, 0.4, str(cat_counts[k]), size=16, bold=True)
box(s, 4.4, 5.6, 8.18, 0.9, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
text(s, 4.65, 5.72, 7.8, 0.7, [(("Source: ", {"color": MUTED}), ("Apache Commons CLI", {"bold": True}), (", git commit ", {"color": MUTED}), ("ef1162e", {"font": MONO})), ((f"Its own {tests_n:,}-test JUnit 5 suite is the behavior oracle.", {"color": MUTED}),)], size=14)

s = new_slide(4, "Dataset preparation", "How we picked the 8 methods")
steps = [(f"{ds['methods']}", f"methods in src/main scanned with Lizard"), ("CC", "ranked by cyclomatic complexity"), (f"{ds['methods_ccn_ge_12']}", "methods have CC ≥ 12"), (f"{len(CASES)}", f"taken as C1–C8 (CC {ds['selected_ccn_range'][0]}–{ds['selected_ccn_range'][1]})")]
for i, (b, t) in enumerate(steps):
    x = 0.75 + i * 3.05
    box(s, x, 1.85, 2.7, 1.45, fill=PANEL, line=AMBER if i == 3 else LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    text(s, x + 0.22, 1.97, 2.3, 0.6, b, size=28, bold=True, color=AMBER)
    text(s, x + 0.22, 2.62, 2.35, 0.6, t, size=12.5, color=TEXT)
    if i < 3:
        arrow(s, x + 2.75, 2.58, x + 3.0, 2.58)
tbl_rows = [("Case", "Method", "Class", "CC", "NLOC", "Category")] + [(c, A["cases"][c]["method"] + "()", cls[c], str(A["cases"][c]["before_ccn"]), str(A["cases"][c]["before_nloc"]), A["cases"][c]["category"]) for c in CASES]
colw = [0.55, 2.68, 1.8, 0.45, 0.62, 2.33]
tb = s.shapes.add_table(len(tbl_rows), len(colw), Inches(0.75), Inches(3.55), Inches(sum(colw)), Inches(0.3 * len(tbl_rows))).table
for j, w in enumerate(colw):
    tb.columns[j].width = Inches(w)
for i, row in enumerate(tbl_rows):
    tb.rows[i].height = Inches(0.3)
    for j, v in enumerate(row):
        cell = tb.cell(i, j)
        cell.fill.solid()
        cell.fill.fore_color.rgb = PANEL if i else LINE
        cell.margin_top = cell.margin_bottom = Inches(0.02)
        cell.margin_left = Inches(0.08)
        p = cell.text_frame.paragraphs[0]
        r = p.add_run()
        r.text = v
        r.font.size = Pt(10.5)
        r.font.name = MONO if j == 1 else FONT
        r.font.bold = i == 0
        r.font.color.rgb = AMBER if (i == 0 or j == 0) else TEXT
skipped = [x for x in ds["top"] if x["ccn"] >= 12 and x["name"].split("::")[-1] not in {A["cases"][c]["method"] for c in CASES}]
ivc = next((x for x in ds["top"] if x["name"].endswith("isValueCode")), None)
note = []
if ivc:
    note.append(f"Skipped trivial switch-style code: isValueCode() scores CC {ivc['ccn']} in {ivc['nloc']} NLOC from one boolean chain, with nothing to extract.")
if skipped:
    note.append(f"{len(skipped)} other CC-12 methods were left out of the pilot: " + ", ".join(x["name"].split("::")[-1] + "()" for x in skipped) + ".")
borders(tb)
text(s, 9.38, 3.55, 3.2, 3.0, note, size=12.5, color=MUTED, spacing=1.15)

c5 = next(r for r in MAIN_ROWS if r["case"] == "C5")
c5_lines = []
for l in c5["before_code"].split("\n"):
    st = l.strip()
    if st.startswith("//"):
        continue
    if "//" in l and '"' not in l.split("//", 1)[1]:
        l = l.split("//", 1)[0].rstrip()
    c5_lines.append(l[4:] if l.startswith("    ") else l)
s = new_slide(5, "Study method C5", "Example: Parser.processProperties()")
code(s, 0.75, 1.75, 8.6, 5.0, "\n".join(c5_lines), size=9.5)
stat(s, 9.65, 1.8, str(A["cases"]["C5"]["before_ccn"]), "cyclomatic complexity", w=3.4)
stat(s, 9.65, 3.35, str(A["cases"]["C5"]["before_nloc"]), "lines of code (NLOC)", w=2.95)
text(s, 9.65, 4.95, 2.95, 1.8, [f"Category: {A['cases']['C5']['category']}.", "One loop holds a chain of nested if / else branches and a try / catch.", "Comment lines are omitted here; the models saw the full source."], size=12.5, color=MUTED, spacing=1.15)

s = new_slide(6, "Prompt design", "Every model got the same prompt")
prompt_txt = """You are refactoring real production Java code from Apache Commons CLI, class {Class}.
Apply the Extract Method refactoring to the method below to improve readability
and reduce its cyclomatic complexity.
Constraints:
- Behavior must stay exactly the same. The project's existing JUnit tests must still pass.
- Keep the method's name, parameters, return type, annotations and thrown exceptions unchanged.
- Move cohesive blocks into new private helper methods in the same class.
  Do not change any other code.
- Do not add comments or Javadoc.
Output format: return ONLY one ```java code block containing the refactored method
followed by the new helper methods, ready to replace the original method in place.
No explanation.

Original method:
```java
{original method source}
```"""
code(s, 0.75, 1.75, 8.75, 4.95, prompt_txt, size=10)
card(s, 9.75, 1.75, 2.83, 2.35, "Identical input", ["Only the class name and the method source change per case. Same text for every model and run."], body_size=12.5)
card(s, 9.75, 4.35, 2.83, 2.35, "Zero-shot, one turn", ["No examples, no repair loop. The returned java block is spliced in place of the original lines."], body_size=12.5)

ex = next(r for r in MAIN_ROWS if r["case"] == "C5" and r["model"] == "gpt" and r["run"] == 1)
s = new_slide(7, "Live demo", "How Refactor Lab runs and scores one output")
flow = ["Fresh git\nworktree", "Send prompt\nto model", "Splice code\ninto file", "mvn -o\ncompile", f"{tests_n:,} JUnit\ntests", "Lizard\nCC / NLOC"]
fw = 1.78
for i, f in enumerate(flow):
    x = 0.75 + i * (fw + 0.23)
    box(s, x, 1.8, fw, 0.95, fill=PANEL, line=AMBER if i in (3, 4) else (AMBER if i == 5 else LINE), shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    text(s, x, 1.8, fw, 0.95, f.split("\n"), size=13, align=PP_ALIGN.CENTER, anchor=MSO_ANCHOR.MIDDLE, bold=True, spacing=1.0)
    if i < len(flow) - 1:
        arrow(s, x + fw + 0.02, 2.27, x + fw + 0.21, 2.27)
text(s, 0.75 + 3 * (fw + 0.23), 2.85, 2 * fw + 0.23, 0.3, "Gate 1: behavior", size=11.5, color=AMBER, bold=True, align=PP_ALIGN.CENTER)
text(s, 0.75 + 5 * (fw + 0.23), 2.85, fw, 0.3, "Gate 2: metrics", size=11.5, color=AMBER, bold=True, align=PP_ALIGN.CENTER)
after_main = ex["after_code"].split("\n\n")[0]
after_lines = [l[4:] if l.startswith("    ") else l for l in after_main.split("\n")]
helpers_sig = [l.strip().rstrip("{").strip() for l in ex["after_code"].split("\n") if l.strip().startswith("private ")]
code(s, 0.75, 3.35, 7.75, 3.35, "\n".join(after_lines + [""] + [h.replace(" throws ParseException", "") + " { … }" for h in helpers_sig]), size=10)
text(s, 8.7, 3.35, 3.9, 0.35, f"C5 · {name(ex['model'])} · run {ex['run']}", size=14, color=AMBER, bold=True)
text(s, 8.7, 3.8, 3.9, 0.6, (("CC ", {"color": MUTED}), (f"{ex['before_ccn']} → {ex['after_ccn']}", {"bold": True})), size=24)
text(s, 8.7, 4.4, 3.9, 0.6, (("NLOC ", {"color": MUTED}), (f"{ex['before_nloc']} → {ex['after_nloc']}", {"bold": True})), size=24)
text(s, 8.7, 5.1, 3.9, 1.5, [f"{ex['helpers']} new private helpers; family CC {ex['family_ccn']}.", f"Compiled; {int(ex['tests_summary'].split()[0]):,} tests run, all passing." if ex.get("tests") else ex["tests_summary"]], size=13, color=MUTED, spacing=1.15)

s = new_slide(8, "Evaluation metrics", "How we evaluated each output")
cw = 2.8
cards = [
    ("Gate 1: behavior", f"Pass = mvn compile succeeds AND the full {tests_n:,}-test JUnit suite passes AND tests actually ran (> 0)."),
    ("Gate 2: metrics", "ΔCC and ΔNLOC of the target method, after − before, by Lizard. Negative = simpler. Only on Gate 1 passes."),
    ("Extraction", "At least one new method appears in the spliced region. We count helpers and family CC (target + helpers)."),
    ("Consistency", "Same case, three independent runs. A case is 3/3 when every run passes Gate 1. Plus pairwise run agreement."),
]
for i, (h, b) in enumerate(cards):
    card(s, 0.75 + i * (cw + 0.21), 1.85, cw, 3.7, h, [b], num=f"0{i + 1}", head_size=17, body_size=14)
text(s, 0.75, 5.85, 11.8, 0.8, [(("ΔCC = CC(after) − CC(before)", {"font": MONO, "color": AMBER}), ("    on the target method only; helpers are reported separately as family CC.", {"color": MUTED}))], size=13)

s = new_slide(9, "Evaluation", "The final labels after both gates")
stat(s, 0.75, 1.8, str(NRUNS), "labeled outputs", w=3)
text(s, 0.75, 3.4, 3.1, 3.2, ["Labels come from the harness, not from manual scoring.", "Columns: compiles, tests, gate1, failure, extracted, helpers, before/after CC and NLOC, ΔCC, ΔNLOC, family CC, model time."], size=12.5, color=MUTED, spacing=1.15)
ex_rows = sorted([r for r in MAIN_ROWS if r["case"] == "C3" and r["run"] == 1], key=lambda r: MODELS.index(r["model"]))
hdr = ("Model", "Case", "Run", "Compiles", "Tests", "Gate 1", "Helpers", "ΔCC", "ΔNLOC")
yn = lambda v: "yes" if v else "no"
trs = [hdr] + [(name(r["model"]), r["case"], str(r["run"]), yn(r.get("compiles")), yn(r.get("tests")), "pass" if r.get("gate1") else "fail", fmt(r.get("helpers")) if r.get("helpers") is not None else "–", signed(r.get("d_ccn")) if r.get("d_ccn") is not None else "–", signed(r.get("d_nloc")) if r.get("d_nloc") is not None else "–") for r in ex_rows]
colw = [1.75, 0.6, 0.5, 0.95, 0.7, 0.75, 0.85, 0.65, 0.8]
tb = s.shapes.add_table(len(trs), len(colw), Inches(4.2), Inches(1.85), Inches(sum(colw)), Inches(0.42 * len(trs))).table
for j, w in enumerate(colw):
    tb.columns[j].width = Inches(w)
for i, row in enumerate(trs):
    tb.rows[i].height = Inches(0.42)
    for j, v in enumerate(row):
        cell = tb.cell(i, j)
        cell.fill.solid()
        cell.fill.fore_color.rgb = PANEL if i else LINE
        cell.vertical_anchor = MSO_ANCHOR.MIDDLE
        cell.margin_left = Inches(0.08)
        p = cell.text_frame.paragraphs[0]
        r = p.add_run()
        r.text = v
        r.font.size = Pt(12)
        r.font.name = FONT
        r.font.bold = i == 0
        r.font.color.rgb = AMBER if i == 0 else (CORAL if v == "fail" else (AMBER if v == "pass" else TEXT))
borders(tb)
text(s, 4.2, 1.95 + 0.42 * len(trs), 8.4, 0.4, "Excerpt: case C3, run 1, every model (from analysis_runs.csv).", size=11.5, color=MUTED)

s = new_slide(10, "Results", f"{join_names(best)} passed Gate 1 most often ({fmt(best_rate)}%)")
fig, ax = plt.subplots(figsize=(8.2, 4.6))
vals = [M[m]["gate1_pass_rate"] for m in MODELS]
bars = ax.bar([name(m).replace("Claude ", "Claude\n") for m in MODELS], vals, color=[HEX["amber"] if v == best_rate else "#6B5A33" for v in vals], width=0.6)
for b, m in zip(bars, MODELS):
    ax.text(b.get_x() + b.get_width() / 2, b.get_height() + 1.5, f"{fmt(M[m]['gate1_pass_rate'])}%", ha="center", color=HEX["text"], fontsize=15, fontweight="bold")
ax.set_ylim(0, 110)
ax.set_yticks([0, 25, 50, 75, 100])
ax.set_yticklabels(["0%", "25%", "50%", "75%", "100%"])
ax.tick_params(axis="x", labelsize=12 if NM > 4 else 14, colors=HEX["text"])
clean(ax)
picture(s, savefig(fig, "pass_rate.png"), 0.75, 1.8, w=8.0)
ry = 1.85
for m in MODELS:
    text(s, 9.15, ry, 3.5, 0.3, name(m), size=13.5, bold=True)
    text(s, 9.15, ry + 0.3, 3.5, 0.3, f"{M[m]['gate1_pass']}/{M[m]['runs']} passed · {M[m]['compile_failures']} compile, {M[m]['test_regressions']} test fails", size=11.5, color=MUTED)
    ry += 4.7 / max(NM, 1) if NM > 4 else 0.85
text(s, 0.75, 6.5, 8.2, 0.3, f"Each bar = Gate 1 passes out of 24 runs (8 methods × 3 runs).", size=11.5, color=MUTED)

s = new_slide(11, "Results", "Outcome grid: every run, by model and case")
gx0, gy0 = 2.75, 2.1
cwid = 1.12
dot = 0.24
rowh = min(0.7, 3.7 / max(NM, 1))
for j, c in enumerate(CASES):
    text(s, gx0 + j * cwid, gy0 - 0.45, cwid, 0.3, c, size=13, bold=True, color=MUTED, align=PP_ALIGN.CENTER)
for i, m in enumerate(MODELS):
    yy = gy0 + i * rowh
    text(s, 0.75, yy - 0.02, 2.0, 0.35, name(m), size=14, bold=True)
    for j, c in enumerate(CASES):
        for k in range(3):
            r = next(x for x in MAIN_ROWS if x["model"] == m and x["case"] == c and x["run"] == k + 1)
            x = gx0 + j * cwid + 0.16 + k * 0.29
            if r.get("gate1"):
                box(s, x, yy, dot, dot, fill=AMBER, shape=MSO_SHAPE.OVAL)
            elif r.get("failure") == "Compilation error":
                box(s, x, yy, dot, dot, fill=CORAL, shape=MSO_SHAPE.OVAL)
            elif r.get("failure") == "Test regression":
                box(s, x, yy, dot, dot, line=CORAL, shape=MSO_SHAPE.OVAL, lw=2)
            else:
                box(s, x, yy, dot, dot, line=MUTED, shape=MSO_SHAPE.OVAL, lw=1.5)
    text(s, gx0 + len(CASES) * cwid + 0.1, yy - 0.02, 1.0, 0.35, f"{M[m]['gate1_pass']}/24", size=14, bold=True, color=AMBER)
ly = gy0 + NM * rowh + 0.25
leg = [("Gate 1 pass", AMBER, None), ("Compile failure", CORAL, None), ("Test regression", None, CORAL), ("No usable code", None, MUTED)]
for i, (l, f, ln) in enumerate(leg):
    x = 0.75 + i * 2.6
    box(s, x, ly + 0.03, 0.2, 0.2, fill=f, line=ln, shape=MSO_SHAPE.OVAL, lw=2)
    text(s, x + 0.32, ly, 2.2, 0.3, l, size=12.5, color=MUTED)
text(s, 0.75, ly + 0.45, 11.8, 0.3, "Three dots per case = runs 1, 2, 3 in order.", size=11.5, color=MUTED)

s = new_slide(12, "Results", "Run consistency: which cases flipped between runs")
fig, ax = plt.subplots(figsize=(7.6, 4.4))
yl = [name(m) for m in MODELS][::-1]
p3 = [M[m]["cases_3of3_pass"] for m in MODELS][::-1]
mx = [len(M[m]["cases_mixed"]) for m in MODELS][::-1]
z3 = [M[m]["cases_0of3_pass"] for m in MODELS][::-1]
ax.barh(yl, p3, color=HEX["amber"], height=0.55, label="3/3 pass")
ax.barh(yl, mx, left=p3, color="#6B5A33", height=0.55, label="mixed (flips)")
ax.barh(yl, z3, left=[a + b for a, b in zip(p3, mx)], color=HEX["coral"], height=0.55, label="0/3 pass")
for i, (a, b, c) in enumerate(zip(p3, mx, z3)):
    ax.text(a / 2, i, str(a), ha="center", va="center", color=HEX["bg"], fontweight="bold", fontsize=14)
    if b:
        ax.text(a + b / 2, i, str(b), ha="center", va="center", color=HEX["text"], fontweight="bold", fontsize=14)
    if c:
        ax.text(a + b + c / 2, i, str(c), ha="center", va="center", color=HEX["bg"], fontweight="bold", fontsize=14)
ax.set_xlim(0, len(CASES))
ax.set_xlabel("cases (of 8)")
ax.tick_params(axis="y", colors=HEX["text"], labelsize=13)
ax.legend(loc="upper center", bbox_to_anchor=(0.5, -0.17), ncol=3, frameon=False, labelcolor=HEX["muted"], fontsize=12)
clean(ax, "x")
picture(s, savefig(fig, "consistency.png"), 0.75, 1.75, w=7.3)
ry = 1.85
step = min(0.8, 4.8 / max(NM, 1))
for m in MODELS:
    mixed = M[m]["cases_mixed"]
    pa = M[m]["pair_agreement"]
    text(s, 8.4, ry, 4.2, 0.3, (((name(m) + "  "), {"bold": True}), (f"{pa['agree']}/{pa['pairs']} run pairs agree", {"color": AMBER, "size": 12})), size=13.5)
    text(s, 8.4, ry + 0.3, 4.2, 0.3, ("Flipped: " + ", ".join(mixed)) if mixed else "No flips", size=11.5, color=MUTED)
    ry += step

cats = list(A["overall_per_category"].keys())
cats.sort(key=lambda k: A["overall_per_category"][k]["mean_d_ccn"] if A["overall_per_category"][k]["mean_d_ccn"] is not None else 0)
biggest = cats[0]
s = new_slide(13, "Results", f"Biggest CC drop: {biggest.lower()}")
fig, ax = plt.subplots(figsize=(6.0, 4.2))
cv = [A["overall_per_category"][k]["mean_d_ccn"] for k in cats][::-1]
lab = [f"{k}\n({cat_counts[k]} method{'s' if cat_counts[k] > 1 else ''}, {A['overall_per_category'][k]['gate1_pass']} passing runs)" for k in cats][::-1]
ax.barh(lab, cv, color=HEX["amber"], height=0.55)
for i, v in enumerate(cv):
    ax.text(v - 0.25, i, fmt(v, 2), ha="right", va="center", color=HEX["text"], fontsize=14, fontweight="bold")
ax.set_xlim(min(cv) * 1.35, 0)
ax.set_xlabel("mean ΔCC on Gate 1 passes (all models)")
ax.tick_params(axis="y", colors=HEX["text"], labelsize=11.5)
clean(ax, "x")
picture(s, savefig(fig, "dcc_category.png"), 0.6, 1.75, w=6.1)
short = {k: k.replace("Long method with nested loops", "Nested loops").replace("Long method with branching", "Branching").replace("Deep conditional chain", "Deep cond.").replace("String formatting logic", "String fmt.") for k in cats}
hdr = ["Mean ΔCC"] + [name(m).replace("Claude ", "") for m in MODELS]
trs = [hdr] + [[short[k]] + [fmt(M[m]["per_category"][k]["mean_d_ccn"], 1) if k in M[m]["per_category"] else "–" for m in MODELS] for k in cats]
colw = [1.3] + [min(0.85, 4.55 / NM)] * NM
tb = s.shapes.add_table(len(trs), len(colw), Inches(12.58 - sum(colw)), Inches(1.95), Inches(sum(colw)), Inches(0.45 * len(trs))).table
for j, w in enumerate(colw):
    tb.columns[j].width = Inches(w)
for i, row in enumerate(trs):
    tb.rows[i].height = Inches(0.45)
    for j, v in enumerate(row):
        cell = tb.cell(i, j)
        cell.fill.solid()
        cell.fill.fore_color.rgb = PANEL if i else LINE
        cell.vertical_anchor = MSO_ANCHOR.MIDDLE
        cell.margin_left = cell.margin_right = Inches(0.05)
        p = cell.text_frame.paragraphs[0]
        p.alignment = PP_ALIGN.LEFT if j == 0 else PP_ALIGN.CENTER
        r = p.add_run()
        r.text = v
        r.font.size = Pt(10.5 if i == 0 else 11.5)
        r.font.name = FONT
        r.font.bold = i == 0 or j == 0
        r.font.color.rgb = AMBER if i == 0 else TEXT
borders(tb)
pct = {k: A["overall_per_category"][k]["mean_pct_ccn_change"] for k in cats}
text(s, 12.58 - sum(colw), 2.1 + 0.45 * len(trs), sum(colw), 1.6, ["Relative change, all models: " + "; ".join(f"{short[k]} {fmt(pct[k], 1)}%" for k in cats) + ".", "Categories start from different CC, so compare the relative change too."], size=11.5, color=MUTED, spacing=1.15)

s = new_slide(14, "Results", "Cost: response time and helpers per refactoring")
fig, ax = plt.subplots(figsize=(6.0, 4.2))
tv = [M[m]["mean_model_secs"] for m in MODELS]
b = ax.bar([name(m).replace("Claude ", "") for m in MODELS], tv, color=HEX["amber"], width=0.6)
for bb, v in zip(b, tv):
    ax.text(bb.get_x() + bb.get_width() / 2, v + max(tv) * 0.02, fmt(v, 1), ha="center", color=HEX["text"], fontsize=13, fontweight="bold")
ax.set_ylabel("mean model time per call (s)")
ax.set_ylim(0, max(tv) * 1.18)
ax.tick_params(axis="x", colors=HEX["text"], labelsize=12)
clean(ax)
picture(s, savefig(fig, "time.png"), 0.75, 1.75, w=5.9)
fig, ax = plt.subplots(figsize=(5.6, 4.2))
xs = [M[m]["mean_helpers"] for m in MODELS]
ys = [M[m]["mean_d_ccn"] for m in MODELS]
ax.scatter(xs, ys, s=140, color=HEX["amber"], zorder=3)
for m, x, y in zip(MODELS, xs, ys):
    ax.annotate(name(m).replace("Claude ", ""), (x, y), textcoords="offset points", xytext=(8, 6), color=HEX["text"], fontsize=12)
ax.set_xlabel("mean helpers created (Gate 1 passes)")
ax.set_ylabel("mean ΔCC (Gate 1 passes)")
pad = 0.4
ax.set_xlim(min(xs) - pad, max(xs) + pad + 0.5)
ax.set_ylim(min(ys) - 0.6, max(ys) + 0.6)
clean(ax, "both")
picture(s, savefig(fig, "helpers.png"), 6.95, 1.75, w=5.6)
text(s, 0.75, 6.35, 11.8, 0.5, "Model time = wall-clock seconds for the CLI call (codex exec for GPT, claude -p for Claude), including CLI start-up. Build and test time excluded.", size=11.5, color=MUTED)

fastest = min(MODELS, key=lambda m: M[m]["mean_model_secs"])
slowest = max(MODELS, key=lambda m: M[m]["mean_model_secs"])
most_h = max(MODELS, key=lambda m: M[m]["mean_helpers"])
least_h = min(MODELS, key=lambda m: M[m]["mean_helpers"])
total_comp = ov["compile_failures"]
total_reg = ov["test_regressions"]
case_fail = {c: A["overall_per_case"][c]["runs"] - A["overall_per_case"][c]["gate1_pass"] for c in CASES}
hard = max(case_fail, key=case_fail.get)
hards = [c for c in CASES if case_fail[c] == case_fail[hard]]
s = new_slide(15, "Results summary", "Key insights")
ins = [
    (f"{join_names(best)} kept behavior most often", f"{fmt(best_rate)}% Gate 1 pass rate; lowest was {join_names(worst)} at {fmt(worst_rate)}%. Overall {ov['gate1_pass']}/{ov['runs']} outputs passed."),
    ("Every failure was a compile error" if total_reg == 0 and ov["no_usable_code"] == 0 else "Failures split across compile and tests", f"{total_comp} compile failures, {total_reg} test regressions, {ov['no_usable_code']} empty outputs across {ov['runs']}." + (" Every output that compiled passed all tests." if total_reg == 0 else "")),
    ((f"{A['cases'][hard]['method']}() ({hard}) was the hardest case" if len(hards) == 1 else " and ".join(f"{A['cases'][c]['method']}() ({c})" for c in hards) + " were hardest"), f"{case_fail[hard]} of {A['overall_per_case'][hard]['runs']} runs failed Gate 1 across all models" + ("" if len(hards) == 1 else " in each") + ". " + "; ".join(sorted({e['error'].split(';')[0].split(':')[0] for m in MODELS for e in M[m]['compile_errors'] if e['case'] in hards and e['error']})) + "."),
    (f"Passing refactorings cut CC by {fmt(abs(ov['mean_d_ccn']), 1)} on average", f"Mean ΔCC {fmt(ov['mean_d_ccn'], 2)}, ΔNLOC {fmt(ov['mean_d_nloc'], 2)} on {ov['gate1_pass']} passes. {name(most_h)} made the most helpers ({fmt(M[most_h]['mean_helpers'], 2)}), {name(least_h)} the fewest ({fmt(M[least_h]['mean_helpers'], 2)})."),
]
for i, (h, b) in enumerate(ins):
    x = 0.75 + (i % 2) * 6.0
    y = 1.85 + (i // 2) * 2.45
    box(s, x, y, 5.8, 2.2, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    box(s, x, y + 0.3, 0.07, 1.6, fill=AMBER)
    text(s, x + 0.35, y + 0.28, 5.2, 0.8, h, size=17, bold=True)
    text(s, x + 0.35, y + 1.1, 5.2, 1.0, b, size=13, color=MUTED, spacing=1.12)

s = new_slide(16, "Conclusion", "What this experiment tells us")
text(s, 0.75, 1.85, 6.6, 3.8, [
    f"All {NM} models applied Extract Method on {len(CASES)} hard methods; {ov['gate1_pass']} of {ov['runs']} outputs kept the {tests_n:,} tests green.",
    f"When they passed, the target method got much simpler: median ΔCC {fmt(ov['median_d_ccn'])}, median ΔNLOC {fmt(ov['median_d_nloc'])}.",
    "Run-to-run differences matter: checking 3 runs per case exposed flips that one run would hide.",
    "Two automatic gates (tests, then metrics) are enough to label every output without manual review.",
], size=15.5, spacing=1.15, after=12)
box(s, 7.75, 1.85, 4.83, 4.75, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
text(s, 8.05, 2.05, 4.3, 0.3, "LIMITATIONS", size=12, color=AMBER, bold=True)
text(s, 8.05, 2.45, 4.3, 4.0, [
    f"Pilot: {len(CASES)} methods from one project (Apache Commons CLI).",
    "Lizard-only metrics (CC, NLOC); no PMD smells or readability ratings.",
    "Behavior = the existing JUnit suite; untested paths may still change.",
    "3 runs per case; one prompt; no repair loop.",
    "Gemini excluded: API billing unavailable (HTTP 402).",
], size=13, color=MUTED, spacing=1.12, after=8)

s = new_slide(17, "Study resources", "Code, tools and related work")
res = [
    ("Apache Commons CLI", "github.com/apache/commons-cli  ·  commit ef1162e"),
    ("Lizard", "github.com/terryyin/lizard  ·  cyclomatic complexity and NLOC"),
    ("Maven Surefire / JUnit 5", f"maven.apache.org/surefire  ·  junit.org/junit5  ·  {tests_n:,}-test suite"),
    ("SWE-Refactor benchmark", "Related work: a benchmark for evaluating LLM-driven code refactoring"),
]
for i, (h, b) in enumerate(res):
    y = 1.9 + i * 1.12
    box(s, 0.75, y, 11.83, 0.95, fill=PANEL, line=LINE, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    text(s, 1.05, y + 0.14, 4.0, 0.35, h, size=17, bold=True)
    text(s, 1.05, y + 0.52, 11.2, 0.35, b, size=13, color=MUTED, font=FONT)

out = DECK / "Part3-Refactoring-Results.pptx"
prs.save(out)
print(out)

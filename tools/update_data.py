"""Refresh the FDA drug list inside index.html from a newer CSV.

Usage:  python tools/update_data.py path/to/ALL_DrugProducts.csv
Meal flags are carried over by generic name from the current index.html;
new generic names start with the flag off.
"""
import csv, datetime, json, re, sys

INDEX = "index.html"
ws = lambda s: re.sub(r"\s+", " ", (s or "")).strip()

def cls(s):
    t = s.lower().strip()
    if t in ("rx", "none", "n/a", ""): return "Prescription (RX)" if t == "rx" else ""
    if "prescription" in t: return "Prescription (RX)"
    if "over-the-counter" in t or "otc" in t: return "OTC"
    if "household" in t: return "Household Remedy (HR)"
    return ws(s)

html = open(INDEX, encoding="utf-8").read()
m = re.search(r'(<script type="application/json" id="fda">)(.*?)(</script>)', html, re.S)
old = json.loads(m.group(2))
meal = {r[0].lower(): r[8] for r in old["r"] if r[8]}
F, C, M, rows = {}, {}, {}, []
def ix(d, k):
    d.setdefault(k.lower(), [len(d), k]); return d[k.lower()][0]
for x in csv.DictReader(open(sys.argv[1], encoding="utf-8-sig")):
    g = ws(x["Generic Name"])
    if not g: continue
    b = ws(x["Brand Name"]); b = "" if b.lower() in ("none", "n/a", "") else b
    try: e = datetime.datetime.strptime(ws(x["Expiry Date"]), "%d %B %Y").strftime("%Y-%m-%d")
    except ValueError: e = ""
    rows.append([g, b, ws(x["Dosage Strength"]), ix(F, ws(x["Dosage Form"])), ix(C, cls(x["Classification"])),
                 ix(M, ws(x["Manufacturer"]).rstrip(",")), ws(x["Registration Number"]), e, meal.get(g.lower(), 0)])
lst = lambda d: [v[1] for v in sorted(d.values())]
data = json.dumps({"f": lst(F), "c": lst(C), "m": lst(M), "r": rows}, ensure_ascii=False, separators=(",", ":")).replace("<", "\\u003c")
open(INDEX, "w", encoding="utf-8").write(html[:m.start(2)] + data + html[m.end(2):])
print(len(rows), "products written to", INDEX)

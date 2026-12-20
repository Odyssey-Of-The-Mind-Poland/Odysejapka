#!/usr/bin/env python3
"""Spontany słowne (twórcze/pospolite) z arkuszy legacy -> JSON dla parityTest.
Użycie: extract_spontan.py <katalog xlsx> <meta.json {id:{title}}> <katalog wyjściowy>"""
import sys, os, re, json, glob, site
sys.path.append(site.getusersitepackages())
import openpyxl

src, meta_path, out = sys.argv[1:4]
manual_out = sys.argv[4] if len(sys.argv) > 4 else None  # słownie-ręczne (z kolumną „Współpraca") trafiają tu
meta = json.load(open(meta_path))
os.makedirs(out, exist_ok=True)
ok = skipped = 0
skips = []
for f in sorted(glob.glob(os.path.join(src, "*.xlsx"))):
    fid = os.path.basename(f)[:-5]
    title = meta.get(fid, {}).get("title", fid)
    wb = openpyxl.load_workbook(f, data_only=True)
    ws = wb.worksheets[0]
    rows = [list(r) for r in ws.iter_rows(values_only=True)]
    text = "\n".join(str(c) for r in rows for c in r if c is not None)
    if "twórczych" not in text:
        skips.append((title, "nie jest spontanem słownym")); skipped += 1; continue
    m = re.search(r"Problem\s*(\d+)\s*\|\s*Grupa Wiekowa\s*(\d+)", text)
    if not m:
        skips.append((title, "brak problemu/grupy")); skipped += 1; continue
    hdr = next((i for i, r in enumerate(rows) if r and r[0] == "Drużyna"), None)
    if hdr is None:
        skips.append((title, "brak nagłówka")); skipped += 1; continue
    h = rows[hdr]
    pairs = []  # (kolumna twórczych, kolumna pospolitych)
    for c in range(1, len(h) - 1):
        if h[c] and "twórczych" in str(h[c]) and h[c + 1] and "pospolitych" in str(h[c + 1]) and c < 7 + 4:
            pairs.append((c, c + 1))
    total_col = max(i for i, v in enumerate(h) if v and "Ostateczna suma punktów" in str(v)) if any(
        v and "Ostateczna suma punktów" in str(v) for v in h) else None
    # ostatnie dwie pary to „ostateczne sumy" – bierzemy tylko kolumny pod nagłówkiem „Sędzia"
    judge_hdr = rows[hdr - 1]
    # kolumny sędziów leżą przed „Ostateczna suma…"; imiona sędziów z nagłówka celowo pomijamy (dane osobowe)
    final_col = next((i for i, v in enumerate(judge_hdr) if v and "Ostateczna" in str(v)), 99)
    pairs = [(a, b) for a, b in pairs if a < final_col]
    if not pairs or total_col is None:
        skips.append((title, "brak kolumn sędziów/sumy")); skipped += 1; continue
    coop_cols = [i for i, v in enumerate(h) if v and str(v).startswith("Współpraca")]
    if coop_cols:
        if not manual_out:
            skips.append((title, "słowno-ręczny (kolumna Współpraca)")); skipped += 1; continue
        os.makedirs(manual_out, exist_ok=True)
    teams = []
    for r in rows[hdr + 1:]:
        if not r or not r[0] or not isinstance(r[total_col], (int, float)):
            continue
        entries = []
        for a, b in pairs:
            cr, co = r[a], r[b]
            if isinstance(cr, (int, float)) and isinstance(co, (int, float)):
                entries.append({"creative": cr, "common": co})
        if len(entries) != len(pairs):
            continue
        if coop_cols:
            if not all(isinstance(r[c], (int, float)) for c in coop_cols): continue
            teams.append({"name": str(r[0]).strip(), "fields": [], "verbal": entries, "legacyTotal": round(float(r[total_col]), 4),
                          "judges": [{"creativity": 0.0, "teamwork": float(r[c])} for c in coop_cols]})
            continue
        teams.append({"name": str(r[0]).strip(), "entries": entries, "legacyTotal": round(float(r[total_col]), 4)})
    if not teams:
        skips.append((title, "brak drużyn z wynikami")); skipped += 1; continue
    if coop_cols:
        doc = {"source": {"id": fid, "title": title}, "name": title, "type": "VERBAL_MANUAL", "problem": int(m.group(1)),
               "age": int(m.group(2)), "judgeCount": len(pairs), "fields": [], "teams": teams}
        safe = re.sub(r"[^A-Za-z0-9]+", "_", title)[:60]
        json.dump(doc, open(os.path.join(manual_out, f"{safe}-{fid[:6]}.json"), "w"), ensure_ascii=False, indent=1)
        ok += 1; continue
    doc = {"source": {"id": fid, "title": title}, "problem": int(m.group(1)), "age": int(m.group(2)),
           "judgeCount": len(pairs), "teams": teams}
    safe = re.sub(r"[^A-Za-z0-9]+", "_", title)[:60]
    json.dump(doc, open(os.path.join(out, f"{safe}-{fid[:6]}.json"), "w"), ensure_ascii=False, indent=1)
    ok += 1
print(f"OK {ok}, pominięto {skipped}")
for t, why in skips: print("  -", t, "|", why)

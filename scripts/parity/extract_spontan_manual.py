#!/usr/bin/env python3
"""Spontany ręczne (MANUAL / VERBAL_MANUAL) z arkuszy legacy -> JSON dla parityTest.

Definicję pól (mnożnik / wyrażenie / TAK-NIE) odczytujemy z formuły „Ostatecznej sumy punktów" pierwszego wiersza
drużyny, więc test porównuje nasz kalkulator z dokładnie tym, co liczył arkusz.
Użycie: extract_spontan_manual.py <katalog xlsx> <meta.json {id:{title}}> <katalog wyjściowy>"""
import sys, os, re, json, glob, site
sys.path.append(site.getusersitepackages())
import openpyxl
from openpyxl.utils import column_index_from_string as ci, get_column_letter as cl

src, meta_path, out = sys.argv[1:4]
meta = json.load(open(meta_path))
os.makedirs(out, exist_ok=True)

REF = r"\$?([A-Z]{1,2})\$?\d+"


def strip_parens(s):
    while s.startswith("(") and s.endswith(")"):
        depth = 0
        for i, ch in enumerate(s):
            depth += ch == "("
            depth -= ch == ")"
            if depth == 0 and i < len(s) - 1:
                return s
        s = s[1:-1]
    return s


def split_terms(f):
    terms, depth, cur, sign = [], 0, "", 1
    for ch in f:
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
        if depth == 0 and ch in "+-" and cur:
            terms.append((sign, cur)); cur = ""; sign = 1 if ch == "+" else -1; continue
        if depth == 0 and ch == "-" and not cur:
            sign = -1; continue
        cur += ch
    if cur: terms.append((sign, cur))
    return terms


def expand(arg):
    cols = []
    for part in arg.split(","):
        m = re.fullmatch(r"\$?([A-Z]+)\$?\d+:\$?([A-Z]+)\$?\d+", part)
        if m:
            cols += [cl(i) for i in range(ci(m.group(1)), ci(m.group(2)) + 1)]
        else:
            m = re.fullmatch(REF, part)
            cols.append(m.group(1))
    return cols


def num(v):
    if v is None or v == "": return 0.0
    if isinstance(v, str):
        s = v.strip().upper()
        if s == "TAK": return 1.0
        if s == "NIE": return 0.0
        try: return float(s.replace(",", "."))
        except ValueError: return 0.0
    return float(v)


def parse(path, title):
    wbf = openpyxl.load_workbook(path, data_only=False)
    wbv = openpyxl.load_workbook(path, data_only=True)
    docs = []
    for wsf in wbf.worksheets:
        wsv = wbv[wsf.title]
        rf = [list(r) for r in wsf.iter_rows()]
        rv = [[c.value for c in r] for r in wsv.iter_rows()]
        hi = next((i for i, r in enumerate(rf) if r and r[0].value == "Drużyna"), None)
        if hi is None: continue
        text = " ".join(str(c) for r in rv[:8] for c in r if c is not None)
        m = re.search(r"Problem\s*(\d+)\s*\|\s*Grupa Wiekowa\s*(\d+)", text) or \
            re.search(r"P(\d)G(\d)", wsf.title) or re.search(r"P(\d)G(\d)", title)
        if not m: docs.append(("skip", wsf.title, "brak problemu/grupy")); continue
        problem, age = int(m.group(1)), int(m.group(2))
        name = next((str(r[0]) for r in rv[:4] if r and r[0] and "Problem" not in str(r[0]) and "|" not in str(r[0])), title)
        name = re.sub(r"\s+", " ", name.replace("\xa0", " ")).strip()
        hdr = [(" ".join(str(c.value).split()) if c.value else "") for c in rf[hi]]
        sub = [(" ".join(str(c).split()) if c else "") for c in rv[hi - 1]] if hi > 0 else []
        # pierwszy wiersz z formułą sumy
        total_row = total = None
        for i in range(hi + 1, len(rf)):
            cands = [c for c in rf[i] if isinstance(c.value, str) and c.value.startswith("=") and "BŁĄD" not in c.value
                     and "+" in c.value and "COUNT(" not in c.value.split("+")[0][:8]]
            if not cands:
                cands = [c for c in rf[i] if isinstance(c.value, str) and c.value.startswith("=") and "BŁĄD" not in c.value
                         and c.value.upper().startswith("=IF(COUNT(")]
            if cands:
                total_row, total = i, cands[-1]; break
        if total is None: docs.append(("skip", wsf.title, "brak formuły sumy")); continue
        formula = re.sub(r"\s+", "", total.value[1:])
        row = rf[total_row]
        tcol = ci(total.column_letter) - 1

        def derived(col):  # kolumna wyliczana ROUNDDOWN(X/n) -> (źródło, n)
            v = row[ci(col) - 1].value
            if isinstance(v, str):
                mm = re.search(r"ROUNDDOWN\(" + REF + r"/(\d+)", re.sub(r"\s+", "", v).upper())
                if mm: return mm.group(1), int(mm.group(2))
            return None

        def header(col):
            return hdr[ci(col) - 1] or sub[ci(col) - 1] if ci(col) - 1 < len(hdr) else ""

        fields, judge_groups, verbal = [], [], None
        kind = "MANUAL"
        base = re.sub(r"^Kopia ", "", title).split(" - ")[0]
        conn = base in ("Połączcie pola",)
        vm = base in ("Na obcej planecie", "Mapa pewnej krainy", "Historia o Zuchu i Złolu")
        problems = []

        if vm:
            kind = "VERBAL_MANUAL"
            k = next(i for i in range(1, len(hdr)) if "twórczych" in hdr[i]) - 1
            block = k + 3
            judges = len(re.findall(r"Suma odpowiedzi twórczych", " ".join(hdr)))
            def team_row(r):
                items, ver = [], []
                for j in range(judges):
                    b = 1 + j * block
                    items.append(sum(num(r[b + t]) for t in range(k)))
                    ver.append((num(r[b + k]), num(r[b + k + 1])))
                return items, ver
        elif conn:
            kind = "MANUAL"
            # trzech sędziów wpisuje te same liczby połączeń; liczymy z bloku sędziego 1 (L,M,N), gdy sędziowie się zgadzają
            fields = [("Suma połączeń", "MULTIPLIER", 1.0, None, 0.0, "L"),
                      ("Połączenia tylko jednego koloru", "MULTIPLIER", 5.0, None, 0.0, "M"),
                      ("Połączenia wszystkich pól jednego koloru", "MULTIPLIER", 15.0, None, 0.0, "N")]
            judge_groups = [["O", "AD", "AS"], ["P", "AE", "AT"]]
        else:
            f = formula.upper()
            mm = re.fullmatch(r"IF\(COUNT\([^)]*\)=COLUMNS\([^)]*\),(.*),\"\"\)", formula, re.I)
            if mm: f = mm.group(1).upper()
            # IFS z kategoriami (Domino struktur) – pola kategorialne
            cats = []
            for ifs in re.finditer(r"\+IFS\(" + REF + r"=\"NIEULEGŁAUSZKODZENIU\",0," + REF + r"=\"ULEGŁAUSZKODZENIU\",(\d+)," + REF + r"=\"ZAWALIŁASIĘ\",(\d+)", formula.upper()):
                cats.append((ifs.group(1), int(ifs.group(3)), int(ifs.group(5))))
            f = re.sub(r"\+IFS\(.*?TRUE,0\)", "", f)
            for col, dmg, col_collapse in cats:
                fields.append((header(col) or f"Kategoria {col}", "EXPRESSION", 1.0,
                               f"IF(v=0,0,IF(v=1,{dmg},{col_collapse}))", 0.0, col, "CATEGORY"))
            for sign, t in split_terms(f):
                t = strip_parens(t)
                if not t: continue
                s = float(sign)
                mt = re.fullmatch(REF, t)
                if mt:
                    fields.append((None, "MULTIPLIER", s, None, 0.0, mt.group(1))); continue
                mt = re.fullmatch(REF + r"\*(\d+(?:\.\d+)?)", t) or re.fullmatch(r"(\d+(?:\.\d+)?)\*" + REF, t)
                if mt and not t.startswith(("AVERAGE", "SUM")):
                    a, b = mt.groups()
                    col, mult = (a, float(b)) if a.isalpha() else (b, float(a))
                    fields.append((None, "MULTIPLIER", s * mult, None, 0.0, col)); continue
                mt = re.fullmatch(REF + r"\*" + REF, t)
                if mt:
                    fields.append((None, "MULTIPLIER", s, None, 0.0, mt.group(1), "COLMULT", mt.group(2))); continue
                mt = re.fullmatch(r"\(?(?:QUOTIENT|ROUNDDOWN)\(" + REF + r"[,/](\d+)(?:,0)?\)\)?(?:\*(\d+|" + REF + "))?", t)
                if mt:
                    col, n, k2 = mt.group(1), int(mt.group(2)), mt.group(3)
                    if k2 and not k2.isdigit():
                        fields.append((None, "EXPRESSION", s, f"FLOOR(v/{n})", 0.0, col, "COLMULT", re.match(REF, k2).group(1))); continue
                    k = float(k2) if k2 else 1.0
                    fields.append((None, "EXPRESSION", 1.0, f"FLOOR(v/{n})*{s * k:g}", 0.0, col)); continue
                mt = re.fullmatch(r"\(\(" + REF + r"\)/(\d+)\)\*(\d+)", t)
                if mt:
                    fields.append((None, "MULTIPLIER", s * float(mt.group(3)) / float(mt.group(2)), None, 0.0, mt.group(1))); continue
                mt = re.fullmatch(r"IF\(" + REF + r"=\"TAK\",(\d+(?:\.\d+)?),0\)", t)
                if mt:
                    fields.append((None, "BOOLEAN", 1.0, None, s * float(mt.group(2)), mt.group(1))); continue
                mt = re.fullmatch(r"AVERAGE\((.*)\)", t) or re.fullmatch(r"\(?SUM\(([^()]*)\)\)?/3", t)
                if mt:
                    judge_groups.append(expand(mt.group(1))); continue
                problems.append(t)
            if problems:
                docs.append(("skip", wsf.title, "nieobsłużone człony formuły: " + "; ".join(problems[:3]))); continue
            # resolve derived columns -> source
            resolved = []
            for fe in fields:
                col = fe[5]
                d = derived(col)
                if d and fe[1] == "MULTIPLIER" and not (len(fe) > 6 and fe[6] == "COLMULT" and False):
                    src_col, n = d
                    k = fe[2]
                    resolved.append((None, "EXPRESSION", 1.0, f"FLOOR(v/{n})*{k:g}", 0.0, src_col) + tuple(fe[6:]))
                elif d and fe[1] == "BOOLEAN":
                    resolved.append(fe)
                else:
                    resolved.append(fe)
            fields = resolved
            # kolumny sędziów: dwie grupy po n = kreatywność/współpraca; jedna grupa o długości 2n = pary; 3 = pojedyncze
            judges_total = None

        # sędziowie
        if not vm:
            if len(judge_groups) == 2 and len(judge_groups[0]) == len(judge_groups[1]):
                jcols = list(zip(judge_groups[0], judge_groups[1]))
            elif len(judge_groups) == 1 and len(judge_groups[0]) % 2 == 0:
                g = judge_groups[0]; jcols = list(zip(g[0::2], g[1::2]))
            elif len(judge_groups) == 1:
                jcols = [(c, None) for c in judge_groups[0]]
            else:
                docs.append(("skip", wsf.title, "nie rozpoznano kolumn sędziów")); continue
            single_teamwork = len(judge_groups) == 1 and len(judge_groups[0]) % 2 == 1 and header(judge_groups[0][0]).startswith("Współpraca")
            judges = len(jcols)

        # nazwy pól i stałe mnożniki z kolumn „Mnożnik"
        spec, used = [], set()
        colmult = {}
        for fe in fields:
            col = fe[5]
            nm = fe[0] or header(col) or "Pole"
            nm = re.sub(r"\s*:$", "", nm)
            if nm in used: nm = f"{nm} ({col})"
            used.add(nm)
            spec.append((nm,) + tuple(fe[1:]))

        teams = []
        for i in range(total_row, len(rv)):
            r = rv[i]
            if not r or not r[0] or not isinstance(r[tcol], (int, float)): continue
            fv = rf[i][tcol].value
            if not (isinstance(fv, str) and fv.startswith("=")):
                hardcoded.append(f"{title} [{wsf.title}] {r[0]}"); continue  # wynik wpisany ręcznie, nie z formuły
            entries, judge_entries, ver_entries = [], [], []
            if vm:
                items, ver = team_row(r)
                judge_entries = [{"creativity": items[j], "teamwork": 0.0} for j in range(len(items))]
                ver_entries = [{"creative": c, "common": o} for c, o in ver]
            else:
                if conn:
                    cols_j1 = [r[ci(c) - 1] for c in ("L", "M", "N")]
                    ok = all(num(r[ci(a) - 1]) == num(r[ci(b) - 1]) == num(r[ci(c) - 1]) for a, b, c in
                             (("L", "AA", "AP"), ("M", "AB", "AQ"), ("N", "AC", "AR")))
                    if not ok: continue
                for fe in spec:
                    col = fe[5]
                    v = num(r[ci(col) - 1])
                    if len(fe) > 6 and fe[6] == "COLMULT":
                        continue
                    if len(fe) > 6 and fe[6] == "CATEGORY":
                        s = str(r[ci(col) - 1]).strip().lower()
                        v = {"nie uległa uszkodzeniu": 0.0, "uległa uszkodzeniu": 1.0, "zawaliła się": 2.0}.get(s, 0.0)
                    entries.append({"field": fe[0], "value": v})
                for a, b in jcols:
                    if single_teamwork:
                        judge_entries.append({"creativity": 0.0, "teamwork": num(r[ci(a) - 1])})
                    else:
                        judge_entries.append({"creativity": num(r[ci(a) - 1]), "teamwork": num(r[ci(b) - 1]) if b else 0.0})
            teams.append({"name": str(r[0]).strip(), "fields": entries, "judges": judge_entries,
                          "verbal": ver_entries, "legacyTotal": round(float(r[tcol]), 4)})

        # stałe mnożniki z kolumn „Mnożnik" (muszą być jednakowe we wszystkich wierszach)
        out_fields = []
        bad = None
        for fe in spec:
            nm, ftype, mult, expr, tv, col = fe[:6]
            if len(fe) > 6 and fe[6] == "COLMULT":
                vals = {num(rv[i][ci(fe[7]) - 1]) for i in range(total_row, len(rv)) if rv[i] and rv[i][0] and isinstance(rv[i][tcol], (int, float))}
                if len(vals) != 1:
                    bad = f"mnożnik z kolumny {fe[7]} różny między drużynami"; break
                k = vals.pop()
                if ftype == "EXPRESSION": expr = f"{expr}*{k:g}"
                else: mult = mult * k
            out_fields.append({"name": nm, "fieldType": ftype, "multiplier": mult, "expression": expr, "trueValue": tv})
        if bad: docs.append(("skip", wsf.title, bad)); continue
        if not teams: docs.append(("skip", wsf.title, "brak drużyn z wynikami")); continue
        docs.append(("ok", wsf.title, {
            "source": {"id": os.path.basename(path)[:-5], "title": title, "tab": wsf.title},
            "name": name, "type": kind, "problem": problem, "age": age, "judgeCount": 3 if not vm else judges,
            "fields": out_fields, "columns": {fe[0]: fe[5] for fe in spec}, "teams": teams}))
    return docs


ok = 0
skips = []
hardcoded = []
for f in sorted(glob.glob(os.path.join(src, "*.xlsx"))):
    fid = os.path.basename(f)[:-5]
    title = meta.get(fid, {}).get("title", fid)
    try:
        wbt = openpyxl.load_workbook(f, data_only=True)
        txt = " ".join(str(c) for r in wbt.worksheets[0].iter_rows(values_only=True) for c in r if c is not None)
    except Exception as e:
        skips.append((title, f"błąd odczytu {e}")); continue
    if "twórczych" in txt and "Ostateczna suma punktów" in txt and "Kreatywność" not in txt:
        continue  # słowny, obsługuje extract_spontan.py
    for status, tab, d in parse(f, title):
        if status == "skip":
            skips.append((f"{title} [{tab}]", d)); continue
        safe = re.sub(r"[^A-Za-z0-9]+", "_", title)[:50] + "-" + re.sub(r"[^A-Za-z0-9]+", "_", tab)[:12] + "-" + fid[:6]
        d.pop("columns", None)
        json.dump(d, open(os.path.join(out, safe + ".json"), "w"), ensure_ascii=False, indent=1)
        ok += 1
for h in hardcoded: skips.append((h, "wynik wpisany ręcznie (bez formuły) – wiersz pominięty"))
print(f"OK {ok}, pominięto {len(skips)}")
for t, why in skips: print("  -", t, "|", why)

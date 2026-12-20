#!/usr/bin/env python3
"""
Parsuje arkusze drużyn z legacy systemu (Google Sheets wyeksportowane do .xlsx) do JSON-ów dla testów zgodności
(`src/parityTest`, zob. parity-tests.md).

Z każdego arkusza powstaje:
  * szablon (template)  – definicja formularza w formacie `ProblemForm` + kolejność wierszy; deduplikowany
                          do `templates/<sezon>-<poziom>-P<n>-<hash>.json`,
  * dane sędziów (input) – punkty wpisane przez sędziów (DT A/B, styl, kary, waga), czas i godzina występu,
  * surowa punktacja (legacy) – to, co policzył arkusz (`Arkusz Ocen Surowych` + wiersz ZSP).

    python3 scripts/parity/extract_parity.py <katalog z .xlsx> <links.json> <manifest.json> <katalog wyjściowy>

`links.json`    – [{zsp, sheet, row, id}] (wiersz ZSP z linkiem do arkusza drużyny),
`manifest.json` – {<id ZSP>: {season, level, city}}.
Korzysta z parsera szablonów z scripts/import-forms/import_forms.py (ta sama logika wierszy D/F/E).
"""
import datetime
import hashlib
import importlib.util
import json
import re
import sys
from pathlib import Path

import openpyxl

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("import_forms", HERE.parent / "import-forms" / "import_forms.py")
imp = importlib.util.module_from_spec(spec)
spec.loader.exec_module(imp)
clean = imp.clean

# ---- kontekst bieżącego arkusza (parser z import_forms ma na sztywno kolumny sędziów) -----------------------
CTX = {}
SCORING_ROWS = []   # (wiersz arkusza, wpis) w kolejności parsowania
PENALTY_ROWS = []   # (wiersz arkusza, wpis | "OVERTIME")


def my_judges(ws, r):
    a = not all(imp.blocked(ws.cell(r, c)) for c in CTX["a_cols"])
    b = not all(imp.blocked(ws.cell(r, c)) for c in CTX["b_cols"])
    if a and b:
        return "A_PLUS_B"
    if not a and not b:
        raise ValueError(f"wiersz {r}: żaden sędzia nie ocenia pozycji")
    return "A" if a else "B"


def my_scoring_rule(ws, r, range_text, where):
    nums = [int(n) for n in re.findall(r"\d+", range_text)]
    judge_type = my_judges(ws, r)
    no_element = ws.cell(r, CTX["ne_col"]).value in (False, True, "FALSE", "TRUE")
    if re.search(r"\bdo\b", range_text):
        mx = nums[1]
        if mx not in imp.RANGES:
            raise ValueError(f"{where}: brak skali 1-{mx}")
        return {"scoringType": "SUBJECTIVE", "noElementEnabled": no_element, "judges": judge_type,
                "subjectiveRange": imp.RANGES[mx], "objectiveBucket": None}
    key = tuple(nums)
    if key not in imp.BUCKETS:
        raise ValueError(f"{where}: brak koszyka {key}")
    return {"scoringType": "OBJECTIVE", "noElementEnabled": no_element, "judges": judge_type,
            "subjectiveRange": None, "objectiveBucket": imp.BUCKETS[key]}


_orig_scoring = imp.scoring
_orig_penalty = imp.penalty


def rec_scoring(ws, r, name, rng, idx=0):
    e = _orig_scoring(ws, r, name, rng, idx)
    SCORING_ROWS.append((r, e))
    return e


def rec_penalty(name, c, b, ws, r):
    # Kara za czas bywa w arkuszu zwykłym wierszem „–30 pkt"; w systemie liczy ją backend z czasu występu.
    if re.match(r"Przekroczenie regulaminowego czasu", name):
        PENALTY_ROWS.append((r, "OVERTIME"))
        return "OVERTIME"
    e = _orig_penalty(name, c, b, ws, r)
    rng = e.get("penaltyRange") if isinstance(e, dict) else None
    if rng and rng["min"] > rng["max"]:  # „od –5 do 0 pkt"
        rng["min"], rng["max"] = rng["max"], rng["min"]
    PENALTY_ROWS.append((r, e))
    return e


imp.judges = my_judges
imp.scoring_rule = my_scoring_rule
imp.scoring = rec_scoring
imp.penalty = rec_penalty


# ---- pomocnicze --------------------------------------------------------------------------------------------
def num(v):
    if isinstance(v, bool) or v is None or v == "":
        return None
    if isinstance(v, (int, float)):
        return float(v) if not float(v).is_integer() else int(v)
    try:
        f = float(str(v).replace(",", "."))
        return int(f) if f.is_integer() else f
    except ValueError:
        return None


def hhmm(v):
    if isinstance(v, datetime.datetime):
        return v.strftime("%H:%M")
    if isinstance(v, datetime.time):
        return v.strftime("%H:%M")
    return clean(v)


def judge_cols(ws):
    for r in range(1, 14):
        cells = {c: clean(ws.cell(r, c).value) for c in range(4, 11)}
        if any(re.fullmatch(r"SĘDZIA A\d?", v) for v in cells.values()):
            a = [c for c, v in cells.items() if re.fullmatch(r"SĘDZIA A\d?", v)]
            b = [c for c, v in cells.items() if re.fullmatch(r"SĘDZIA B\d?", v)]
            ne = [c for c, v in cells.items() if v.startswith("BRAK ELEMENTU")]
            if not (a and b and ne):
                raise ValueError(f"nagłówek sędziów w wierszu {r} niekompletny: {cells}")
            return r, a, b, ne[0]
    raise ValueError("brak nagłówka SĘDZIA A")


def count_after(ws, label, rows=range(1, 80)):
    for r in rows:
        for c in range(1, 12):
            if label in clean(ws.cell(r, c).value):
                return num(ws.cell(r, c + 1).value)
    return None


def style_cols(ws, f):
    """Kolumny punktów sędziów stylu i kolumna „element nie został zaprezentowany" w nagłówku F. Styl."""
    cells = {c: clean(ws.cell(f, c).value) for c in range(4, 11)}
    scores = [c for c, v in cells.items() if re.fullmatch(r"SĘDZIA\s*\d*", v)]
    absent = [c for c, v in cells.items() if v.startswith("ELEMENT NIE")]
    if not scores:
        raise ValueError(f"nagłówek stylu niekompletny: {cells}")
    # starsze arkusze nie opisują kolumny „element nie został zaprezentowany" – jest zaraz za sędziami
    return scores, absent[0] if absent else scores[-1] + 1


def template_hash(obj):
    return hashlib.sha1(json.dumps(obj, sort_keys=True, ensure_ascii=False).encode()).hexdigest()[:8]


def flat(entries):
    for e in entries:
        yield e
        yield from flat(e.get("entries", []))


def extract(path, season, level):
    wb = openpyxl.load_workbook(path, data_only=True)
    if wb.sheetnames[:2] != ["Arkusz Ocen Cząstkowych", "Arkusz Ocen Surowych"]:
        raise ValueError(f"nieznane zakładki {wb.sheetnames}")
    ws, raw = wb.worksheets[0], wb.worksheets[1]
    SCORING_ROWS.clear()
    PENALTY_ROWS.clear()
    imp.warnings.clear()

    hdr, a_cols, b_cols, ne_col = judge_cols(ws)
    CTX.update(a_cols=a_cols, b_cols=b_cols, ne_col=ne_col)
    m = re.match(r"Problem (\d)", clean(ws.cell(1, 1).value))
    if not m:
        raise ValueError("brak numeru problemu w A1")
    problem = int(m.group(1))

    d = imp.find_row(ws, r"^D\. ")
    f = imp.find_row(ws, r"^F\. ", d)
    e = imp.find_row(ws, r"^E\. ", f)
    k = imp.find_row(ws, r"^KOMENTARZE", e)
    dt_end = f
    for r in range(d + 1, f):
        if "LICZBA SĘDZIÓW STYLU" in clean(ws.cell(r, 4).value):
            dt_end = r
            break
    for r in range(d + 1, dt_end):
        if clean(ws.cell(r, 1).value).startswith("Utrzymane"):
            dt_end = r
            break
    penalties, overtime = imp.parse_penalties(ws, e + 1, k, problem)
    # Kara za czas (problemy 3 i 5) nie jest wpisem w formularzu – backend dokłada ją sam (ProblemFormService)
    form = {"dtEntries": imp.parse_dt(ws, d + 1, dt_end), "styleEntries": imp.parse_style(ws, f + 1, e),
            "penaltyEntries": penalties}

    # ---- liczba sędziów
    n_a = count_after(ws, "LICZBA SĘDZIÓW A")
    n_b = count_after(ws, "LICZBA SĘDZIÓW B")
    n_s = count_after(ws, "LICZBA SĘDZIÓW STYLU")
    s_cols, s_absent = style_cols(ws, f)
    judges = {"dtA": int(n_a) if n_a is not None else len(a_cols),
              "dtB": int(n_b) if n_b is not None else len(b_cols),
              "style": int(n_s) if n_s is not None else len(s_cols)}
    warnings = list(imp.warnings)

    # ---- wejście sędziów: DT
    dt_input = []
    for r, entry in SCORING_ROWS:
        a_vals = [num(ws.cell(r, c).value) for c in a_cols[:judges["dtA"]]]
        b_vals = [num(ws.cell(r, c).value) for c in b_cols[:judges["dtB"]]]
        extra = [ws.cell(r, c).value for c in a_cols[judges["dtA"]:] + b_cols[judges["dtB"]:]]
        if any(v not in (None, "") for v in extra):
            warnings.append(f"wiersz {r}: punkty od sędziego spoza liczby sędziów: {extra}")
        no_el = ws.cell(r, ne_col).value is True
        dt_input.append({"row": r, "name": entry["name"], "a": a_vals, "b": b_vals, "noElement": no_el})

    if all(v is None for e_ in dt_input for v in e_["a"] + e_["b"]):
        raise ValueError("pusty arkusz (nikt nie punktował)")

    # ---- styl
    style_input = []
    r = f + 1
    for sr in range(f + 1, e):
        if not re.fullmatch(r"\d+\.", clean(ws.cell(sr, 1).value)):
            continue
        vals = [num(ws.cell(sr, c).value) for c in s_cols[:judges["style"]]]
        style_input.append({"row": sr, "name": clean(ws.cell(sr, 2).value), "scores": vals,
                            "notPresented": ws.cell(sr, s_absent).value is True})

    # ---- kary
    pen_input = []
    for r, entry in PENALTY_ROWS:
        pen_input.append({"row": r, "name": entry if isinstance(entry, str) else entry["name"],
                          "type": "OVERTIME" if isinstance(entry, str) else entry["penaltyType"],
                          "checked": ws.cell(r, 4).value is True, "points": num(ws.cell(r, 5).value),
                          "f": ws.cell(r, 6).value if ws.cell(r, 6).value not in (None, "") else None})

    # ---- waga (problem 4)
    weights = None
    for r in range(d + 1, f):
        if clean(ws.cell(r, 1).value).startswith("Utrzymane"):
            weights = []
            for wr in range(r + 1, f):
                lab = clean(ws.cell(wr, 1).value)
                if lab == "TB" or re.fullmatch(r"#\d+", lab):
                    v = num(ws.cell(wr, 2).value)
                    if v is not None:
                        weights.append(v)
            break

    # ---- legacy: arkusz surowy
    legacy = {"dt": [], "penalties": [], "style": [], "dtTotal": None, "penaltyTotal": None, "styleTotal": None,
              "weight": None, "weightAfterPenalties": None}
    section = None
    for rr in range(1, raw.max_row + 1):
        b, c_, d_, e_ = (clean(raw.cell(rr, 2).value), clean(raw.cell(rr, 3).value),
                         clean(raw.cell(rr, 4).value), raw.cell(rr, 5).value)
        if re.match(r"^D\. ", b):
            section = "dt"
        elif re.match(r"^E\. ", b):
            section = "penalties"
        elif re.match(r"^F\. ", b):
            section = "style"
        if c_.startswith("SUMA PUNKTÓW ZA ROZWIĄZANIE"):
            legacy["dtTotal"] = num(e_)
        elif c_.startswith("SUMA PUNKTÓW KARNYCH"):
            legacy["penaltyTotal"] = num(e_)
        elif c_.startswith("SUMA PUNKTÓW ZA STYL"):
            legacy["styleTotal"] = num(e_)
        elif b.startswith("UTRZYMANY CIĘŻAR"):
            legacy["weight"] = num(raw.cell(rr, 4).value)
        elif section and num(e_) is not None and re.fullmatch(r"(\d+|[a-z])\.", b) or \
                (section and num(e_) is not None and not b and c_):
            legacy[section].append({"row": rr, "label": b, "name": c_, "value": num(e_)})
    # waga po uwzględnieniu kar (arkusz cząstkowy)
    for r in range(d + 1, f):
        if "Po uwzględnieniu" in clean(ws.cell(r, 4).value):
            legacy["weightAfterPenalties"] = num(ws.cell(r, 5).value)
        if "Łączny" in clean(ws.cell(r, 4).value) and weights is not None:
            legacy["weightSheetTotal"] = num(ws.cell(r, 5).value)

    # ---- czas
    t_at, t_len = ws.cell(2, 6).value, ws.cell(3, 6).value
    if isinstance(t_len, (datetime.time, datetime.datetime)):
        perf_time = {"minutes": t_len.hour, "seconds": t_len.minute}
    else:
        perf_time = None
    performance = {"at": hhmm(t_at), "time": perf_time}

    tpl = {"problem": problem, "title": re.sub(r"\s*\|\s*Grupa wiekowa.*$", "", clean(ws.cell(1, 1).value)),
           "hasOvertimeRow": overtime is not None, "form": form,
           "scoringRows": [{"row": r, "name": en["name"]} for r, en in SCORING_ROWS]}
    return {"problem": problem, "judges": judges, "form": form, "tpl": tpl, "performance": performance,
            "input": {"dt": dt_input, "style": style_input, "penalties": pen_input, "weights": weights},
            "legacy": legacy, "warnings": warnings}


ZSP_COLS = {"code": r"^Kod drużyny", "member": r"^Numer", "league": r"^Liga", "team": r"^Drużyna$",
            "city": r"^Miejscowość", "dt": r"^Punktacja\s*DT", "style": r"^Punktacja\s*STYL", "penalty": r"^KARNE",
            "balsa": r"^Balsa", "anomaly": r"^Anomalia", "spontan": r"^Spontan$"}


def zsp_row(zsp_path, sheet, row, cache={}):
    if zsp_path not in cache:
        cache[zsp_path] = openpyxl.load_workbook(zsp_path, data_only=True)
    ws = cache[zsp_path][sheet]
    cols = {}
    for r in range(1, 6):
        for c in range(1, ws.max_column + 1):
            v = re.sub(r"\s+", " ", str(ws.cell(r, c).value or "")).strip()
            for key, pat in ZSP_COLS.items():
                if key not in cols and re.match(pat, v):
                    cols[key] = c
    out = {}
    for key, c in cols.items():
        v = ws.cell(row, c).value
        out[key] = num(v) if key in ("dt", "style", "penalty", "balsa", "spontan") else (clean(v) or None)
    return out


def main():
    raw_dir, links_p, manifest_p, out_dir = (Path(x) for x in sys.argv[1:5])
    links = json.load(open(links_p))
    manifest = json.load(open(manifest_p))
    templates_dir = out_dir / "templates"
    templates_dir.mkdir(parents=True, exist_ok=True)
    report = {"ok": 0, "skipped": [], "warn": []}
    seen = set()
    parsed = []
    for l in sorted(links, key=lambda x: (x["zsp"], x["sheet"], x["row"])):
        if l["id"] in seen:
            continue
        seen.add(l["id"])
        p = raw_dir / f"{l['id']}.xlsx"
        meta = manifest.get(l["zsp"])
        if not p.exists() or not meta:
            report["skipped"].append((l["id"], "brak pliku/manifestu"))
            continue
        try:
            res = extract(p, meta["season"], meta["level"])
        except Exception as ex:  # noqa: BLE001
            report["skipped"].append((l["id"], f"{type(ex).__name__}: {ex}"))
            continue
        parsed.append((l, meta, res, zsp_row(raw_dir / f"{l['zsp']}.xlsx", l["sheet"], l["row"])))

    # Pozycje stylu wybierane przez drużynę: w szablonie puste, w arkuszu drużyny wpisana jest jej własna nazwa.
    # Rozpoznajemy je po tym, że w obrębie sezonu/poziomu/problemu nazwa na danej pozycji się zmienia.
    names = {}
    for l, meta, res, _ in parsed:
        for i, st in enumerate(res["form"]["styleEntries"]):
            names.setdefault((meta["season"], meta["level"], res["problem"], i), set()).add(st["name"])
    for l, meta, res, _ in parsed:
        for i, st in enumerate(res["form"]["styleEntries"]):
            if len(names[(meta["season"], meta["level"], res["problem"], i)]) > 1:
                res["input"]["style"][i]["teamName"] = st["name"]
                st.update(name="Element wybrany przez drużynę", styleType="FREE_TEAM_CHOICE")
        res["tpl"]["form"] = res["form"]

    for l, meta, res, zsp in parsed:
        tpl = res["tpl"]
        key = f"{meta['season']}-{meta['level']}-P{res['problem']}-{template_hash(tpl)}"
        tpath = templates_dir / f"{key}.json"
        if not tpath.exists():
            tpath.write_text(json.dumps(tpl, ensure_ascii=False, indent=None, separators=(",", ":")))
        city_dir = f"{meta['season']}-{meta['level']}" + (f"-{meta['city']}" if meta.get("city") else "")
        sdir = out_dir / "sheets" / city_dir
        sdir.mkdir(parents=True, exist_ok=True)
        code = zsp.get("code") or f"P{res['problem']}_{l['id'][:6]}"
        doc = {"source": {"season": meta["season"], "level": meta["level"], "city": meta.get("city"),
                          "zspSheet": l["sheet"], "zspRow": l["row"], "file": l["id"]},
               "team": {"code": zsp.get("code"), "name": zsp.get("team"), "city": zsp.get("city"),
                        "league": zsp.get("league")},
               "template": key, "problem": res["problem"], "judges": res["judges"],
               "performance": res["performance"], "input": res["input"], "legacy": res["legacy"], "zsp": zsp}
        (sdir / f"{code}-{l['id'][:6]}.json").write_text(json.dumps(doc, ensure_ascii=False, indent=None,
                                                                      separators=(",", ":")))
        report["ok"] += 1
        for w in res["warnings"]:
            report["warn"].append((l["id"], w))
    print(json.dumps({"ok": report["ok"], "skipped": len(report["skipped"]), "warn": len(report["warn"])}))
    (out_dir / "_report.json").write_text(json.dumps(report, ensure_ascii=False, indent=1))


if __name__ == "__main__":
    main()

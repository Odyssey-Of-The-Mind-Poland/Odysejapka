#!/usr/bin/env python3
"""
Importuje arkusze sędziowskie (Excel/Google Sheets, katalog `sheets/P1.xlsx` … `P5.xlsx`) jako definicje
formularzy problemów (tabela `problem_form`) w LOKALNEJ bazie dev (kontener `odysejapka-postgres-1`, port 24889).

Nadpisuje formularze problemów 1–5 (problem 0 / Juniorzy zostaje bez zmian). Tylko lokalnie – nie odpalaj na prodzie.

    pip3 install openpyxl
    python3 scripts/import-forms/import_forms.py --dry-run     # tylko pokaż wynik (JSON) i ostrzeżenia
    python3 scripts/import-forms/import_forms.py               # zapisz do bazy
    python3 scripts/import-forms/import_forms.py --wipe-results  # + usuń wypełnione formularze (team_results)

Co jest brane z arkusza „Arkusz Ocen Cząstkowych":
  * D. Punktacja  -> dtEntries   (nagłówek bez zakresu = Section, wiersz z pod-wierszami = Group, reszta = Scoring)
  * F. Styl       -> styleEntries (puste pozycje = FREE_TEAM_CHOICE)
  * E. Punkty karne -> penaltyEntries (+ overtime dla problemów artystycznych 3 i 5)
Sędziów (A/B) odczytujemy z zaciemnionych (#434343) komórek kolumn „SĘDZIA A1..B2";
„BRAK ELEMENTU" = pole z wartością FALSE (checkbox) w kolumnie H.
"""
import argparse
import json
import re
import subprocess
import sys
from pathlib import Path

try:
    import openpyxl
except ImportError:
    sys.exit("Brak openpyxl: pip3 install openpyxl")

HERE = Path(__file__).resolve().parent
CONTAINER = "odysejapka-postgres-1"
DB = ("odyseja", "odyseja")  # user, baza
BLOCKED = "434343"
ARTISTIC = {3, 5}  # jak ProblemType.of

# Wartości 0/5/10/15… -> ObjectiveBuckets
BUCKETS = {
    (0, 3): "ZERO_THREE",
    (0, 4): "ZERO_FOUR"
    (0, 5): "ZERO_FIVE",
    (0, 5, 10): "ZERO_FIVE_TEN",
    (0, 10): "ZERO_TEN",
    (0, 10, 20): "ZERO_TEN_TWENTY",
    (0, 5, 10, 15): "ZERO_FIVE_TEN_FIFTEEN",
}
# max punktów -> SubjectiveRanges
RANGES = {5: "ONE_TO_FIVE", 7: "ONE_TO_SEVEN", 8: "ONE_TO_EIGHT", 10: "ONE_TO_TEN", 15: "ONE_TO_FIFTEEN",
          20: "ONE_TO_TWENTY", 23: "ONE_TO_TWENTY_THREE", 25: "ONE_TO_TWENTY_FIVE"}

warnings = []


def clean(text):
    if text is None:
        return ""
    return re.sub(r"\s+", " ", str(text)).strip()


def title(text):
    return clean(text).rstrip(":").strip()


def blocked(cell):
    f = cell.fill
    return bool(f and f.fill_type and str(f.fgColor.rgb)[-6:] == BLOCKED)


def judges(ws, r):
    a = not (blocked(ws.cell(r, 4)) and blocked(ws.cell(r, 5)))
    b = not (blocked(ws.cell(r, 6)) and blocked(ws.cell(r, 7)))
    if a and b:
        return "A_PLUS_B"
    return "A" if a else "B"


def scoring_rule(ws, r, range_text, where):
    nums = [int(n) for n in re.findall(r"\d+", range_text)]
    judge_type = judges(ws, r)
    no_element = ws.cell(r, 8).value in (False, "FALSE")
    if re.search(r"\bdo\b", range_text):  # "1 do 15 punktów" -> subiektywna
        mx = nums[1]
        if mx not in RANGES:
            raise ValueError(f"{where}: brak skali 1-{mx}")
        return {"scoringType": "SUBJECTIVE", "noElementEnabled": no_element, "judges": judge_type,
                "subjectiveRange": RANGES[mx], "objectiveBucket": None}
    key = tuple(nums)
    if key not in BUCKETS:
        raise ValueError(f"{where}: brak koszyka {key}")
    return {"scoringType": "OBJECTIVE", "noElementEnabled": no_element, "judges": judge_type,
            "subjectiveRange": None, "objectiveBucket": BUCKETS[key]}


def parse_dt(ws, start, end):
    """Wiersze start..end-1 (po nagłówku „D. Punktacja")."""
    rows = []
    for r in range(start, end):
        a, b, c = clean(ws.cell(r, 1).value), clean(ws.cell(r, 2).value), clean(ws.cell(r, 3).value)
        if a or b or c:
            kind = "num" if re.fullmatch(r"\d+\.", a) else "let" if re.fullmatch(r"[a-z]\.", a) else "sub"
            rows.append((r, kind, b, c))

    entries = []
    i = 0
    while i < len(rows):
        r, kind, name, rng = rows[i]
        i += 1
        if kind == "num" and rng:
            entries.append(scoring(ws, r, name, rng))
        elif kind == "num":
            children = []
            while i < len(rows) and rows[i][1] != "num":
                r2, k2, n2, rng2 = rows[i]
                i += 1
                subs = []
                while i < len(rows) and rows[i][1] == "sub":
                    subs.append(rows[i])
                    i += 1
                if subs:  # pozycja z podpunktami -> Group
                    children.append({"type": "SCORING_GROUP", "name": title(n2), "translation": None,
                                     "sortIndex": len(children),
                                     "entries": [scoring(ws, rs, ns, rngs, idx) for idx, (rs, _, ns, rngs) in enumerate(subs)]})
                else:
                    children.append(scoring(ws, r2, n2, rng2, len(children)))
            entries.append({"type": "SECTION", "name": title(name), "translation": None, "entries": children})
        else:
            warnings.append(f"wiersz {r}: nieoczekiwany wiersz '{name}' – pominięty")
    for idx, e in enumerate(entries):
        e["sortIndex"] = idx
    return entries


def scoring(ws, r, name, rng, idx=0):
    return {"type": "SCORING", "name": title(name), "translation": None, "sortIndex": idx,
            "scoring": scoring_rule(ws, r, rng, f"wiersz {r} '{name[:40]}'")}


def parse_style(ws, start, end):
    out = []
    for r in range(start, end):
        a, b, c = clean(ws.cell(r, 1).value), clean(ws.cell(r, 2).value), clean(ws.cell(r, 3).value)
        if not re.fullmatch(r"\d+\.", a):
            continue
        out.append({"name": title(b) or "Element wybrany przez drużynę", "translation": None,
                    "styleType": "PREDEFINED" if b else "FREE_TEAM_CHOICE", "sortIndex": len(out)})
    return out


def num(text):
    return float(text)


def parse_penalties(ws, start, end, problem):
    """Zwraca (penaltyEntries, overtime)."""
    entries, overtime = [], None
    path = []  # [(poziom, tekst)] kontekst nagłówków (np. P4 pkt 10 -> a -> (1))
    last_item = ""
    for r in range(start, end):
        a, b, c = clean(ws.cell(r, 1).value), clean(ws.cell(r, 2).value), clean(ws.cell(r, 3).value)
        if not (a or b or c):
            continue
        if re.fullmatch(r"\d+\.", a):
            path = []
            last_item = title(b)
            if not c:
                path = [last_item.split("–")[0].strip()]  # nagłówek bez kary (np. P4 pkt 10), skrócony
                continue
            name = last_item
        elif re.fullmatch(r"[a-z]\.", a):
            path = path[:1] + [title(b)]
            if not c:
                continue
            name = " – ".join(path)
        else:  # wiersz bez numeru: kontynuacja albo podpunkt
            base = " – ".join(path) if path else last_item
            name = f"{base} – {title(b)}" if b else f"{base} ({c})"
            if not c:
                continue
        entry = penalty(name, c, b, ws, r)
        if entry == "OVERTIME":
            if problem not in ARTISTIC:
                warnings.append(f"P{problem} wiersz {r}: kara za czas w problemie technicznym – pominięta")
            overtime = {"points": 1, "seconds": 2.0}
            continue
        entry["sortIndex"] = len(entries)
        entries.append(entry)
    return entries, overtime


def penalty(name, c, b, ws, r):
    low = c.lower()
    base = {"name": title(name), "translation": None}
    if "za ci" in low:  # sic: w arkuszu bywa literówka „ciężąr"
        return {**base, "penaltyType": "ZERO_BALSA"}
    if "rozp." in low:  # „–1 pkt. / każde rozp. 2 s." – liczone z czasu występu
        return "OVERTIME"
    if "za każde" in low:  # P4 nadwaga: –2 pkt. za każde 0.1 g – wpisuje sędzia, więc zakres
        warnings.append(f"wiersz {r}: '{c}' -> RANGE 2–40 (do weryfikacji)")
        return {**base, "penaltyType": "RANGE", "penaltyRange": {"min": 2.0, "max": 40.0}}
    nums = [float(n) for n in re.findall(r"\d+(?:\.\d+)?", c.replace(",", "."))]
    if re.search(r"\bdo\b", low) and len(nums) == 2:
        # P2 walizka: „–2 do –10" z opisem progów (2 / 5 / 10) w nazwie
        if "walizka" in name.lower():
            return {**base, "penaltyType": "DISCRETE", "penaltyDiscrete": {"values": [2.0, 5.0, 10.0]}}
        return {**base, "penaltyType": "RANGE", "penaltyRange": {"min": nums[0], "max": nums[1]}}
    if len(nums) == 1:
        return {**base, "penaltyType": "SINGLE", "penaltySingle": {"value": nums[0]}}
    raise ValueError(f"wiersz {r}: nie rozumiem kary '{c}'")


def find_row(ws, pattern, after=1):
    for r in range(after, ws.max_row + 1):
        if re.match(pattern, clean(ws.cell(r, 1).value)):
            return r
    raise ValueError(f"brak wiersza {pattern}")


def assign_ids(form):
    n = [1]

    def take():
        v = n[0]
        n[0] += 1
        return v

    def walk(e):
        e["id"] = take()
        for ch in e.get("entries", []):
            walk(ch)

    for e in form["dtEntries"]:
        walk(e)
    for e in form["styleEntries"] + form["penaltyEntries"]:
        e["id"] = take()
    return n[0]  # next_entry_id


def parse_sheet(path, problem):
    ws = openpyxl.load_workbook(path).worksheets[0]
    d = find_row(ws, r"^D\. ")
    f = find_row(ws, r"^F\. ", d)
    e = find_row(ws, r"^E\. ", f)
    k = find_row(ws, r"^KOMENTARZE", e)
    # Pozycje DT kończą się przed wierszem „LICZBA SĘDZIÓW STYLU" (kolumna D) albo przed „F. Styl".
    dt_end = f
    for r in range(d + 1, f):
        if "LICZBA SĘDZIÓW STYLU" in clean(ws.cell(r, 4).value):
            dt_end = r
            break
    # P4: pod punktacją jest tabela „Utrzymane obciążenie" (obsługuje ją osobny moduł) – odetnij.
    for r in range(d + 1, dt_end):
        if clean(ws.cell(r, 1).value).startswith("Utrzymane"):
            dt_end = r
            break
    penalties, overtime = parse_penalties(ws, e + 1, k, problem)
    form = {"dtEntries": parse_dt(ws, d + 1, dt_end), "styleEntries": parse_style(ws, f + 1, e),
            "penaltyEntries": penalties, "overtime": overtime}
    next_id = assign_ids(form)
    return form, next_id


def sql_for(problem, form, next_id):
    js = json.dumps(form, ensure_ascii=False)
    assert "$json$" not in js
    stmts = [
        f"update problem_form set form_data = $json${js}$json$::jsonb, next_entry_id = {next_id} where problem = {problem};",
        f"insert into problem_form (problem, form_data, next_entry_id) select {problem}, $json${js}$json$::jsonb, {next_id} "
        f"where not exists (select 1 from problem_form where problem = {problem});",
    ]
    return "\n".join(stmts)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--wipe-results", action="store_true", help="usuń wypełnione formularze (team_results)")
    args = ap.parse_args()

    sql = ["begin;"]
    for p in range(1, 6):
        form, next_id = parse_sheet(HERE / "sheets" / f"P{p}.xlsx", p)
        n_dt = sum(1 for _ in flat(form["dtEntries"]))
        print(f"P{p}: {n_dt} pozycji DT, {len(form['styleEntries'])} stylu, {len(form['penaltyEntries'])} kar"
              f"{', overtime' if form['overtime'] else ''}", file=sys.stderr)
        if args.dry_run:
            out = HERE / "out"
            out.mkdir(exist_ok=True)
            (out / f"P{p}.json").write_text(json.dumps(form, ensure_ascii=False, indent=2))
        sql.append(sql_for(p, form, next_id))
    if args.wipe_results:
        sql.append("delete from team_results;")
    sql.append("commit;")
    for w in warnings:
        print("UWAGA:", w, file=sys.stderr)
    if args.dry_run:
        print("Dry-run: JSON-y w scripts/import-forms/out/ (nic nie zapisano do bazy)", file=sys.stderr)
        return
    res = subprocess.run(["docker", "exec", "-i", CONTAINER, "psql", "-v", "ON_ERROR_STOP=1", "-U", DB[0], "-d", DB[1]],
                         input="\n".join(sql), text=True, capture_output=True)
    sys.stderr.write(res.stderr)
    if res.returncode:
        sys.exit("Import nie powiódł się (transakcja wycofana).")
    left = subprocess.run(["docker", "exec", CONTAINER, "psql", "-At", "-U", DB[0], "-d", DB[1], "-c",
                           "select count(*) from team_results"], text=True, capture_output=True).stdout.strip()
    print(f"OK – zapisano formularze problemów 1–5. Wypełnionych formularzy (team_results) w bazie: {left}"
          f"{' – mogą wskazywać na stare id pozycji, użyj --wipe-results' if left != '0' else ''}.", file=sys.stderr)


def flat(entries):
    for e in entries:
        yield e
        yield from flat(e.get("entries", []))


if __name__ == "__main__":
    main()

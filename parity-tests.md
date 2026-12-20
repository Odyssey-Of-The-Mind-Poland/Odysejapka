# Testy zgodności z legacy arkuszami Google

System formularzy to port arkuszy Google (szablony `*_KOD_NAZWA`, ZSP, arkusze spontanów). Te testy sprawdzają,
że nasz backend liczy to samo co legacy: te same wiersze i przedziały punktacji, te same sumy DT / styl / kary / waga.

Osobny zestaw testów (`src/parityTest`), **nie wchodzi w `./gradlew test` ani `check`**:

```bash
JAVA_HOME=/Users/grzybek/Library/Java/JavaVirtualMachines/temurin-25.0.5.1/Contents/Home ./gradlew parityTest
./gradlew parityTest -Dparity.only=2026-FO/P2G2    # podzbiór: fragment ścieżki arkusza
```

## Pipeline (e2e, tylko publiczne endpointy, jak reszta testów)

1. **szablon**: formularz problemu z arkusza trafia do `PUT /api/v1/form/{problem}`,
2. **drużyna**: miasto (FO = `FINAL`, FR = `REGIONAL`), liczba sędziów A/B/styl z arkusza, występ w grupie z kodu drużyny,
3. **oceny sędziów**: `PUT /api/v1/form/{performanceId}/result` z punktami wpisanymi w arkuszu,
4. **porównanie**: `GET /api/v1/form/{performanceId}/result` z tym, co policzył arkusz (`Arkusz Ocen Surowych`):
   sumy DT / styl / kary / ciężar (P4), każdy wiersz DT i stylu, brak błędów walidacji.

## Dane (`src/parityTest/resources/parity`)

Wygenerowane jednorazowo z arkuszy, żeby testy nie zależały od Google API:

| Plik | Zawartość |
|---|---|
| `templates/<sezon>-<FO\|FR>-P<n>-<hash>.json` | szablon: `ProblemForm` (DT, styl, kary) + kolejność wierszy, deduplikowany |
| `sheets/<sezon>-<poziom>[-<miasto>]/<kod>-<id>.json` | jedna drużyna: odwołanie do szablonu, liczba sędziów, czas, **oceny sędziów**, **surowa punktacja legacy**, wiersz ZSP |

Skąd: arkusze drużyn z wierszy ZSP (kolumna „LINK DO ARKUSZA"), sezony 2025 i 2026 (FO + FR).
Imiona sędziów i podpisy trenerów nie trafiają do JSON-ów.

### Jak odświeżyć dane

1. Wyeksportować arkusze (`/spreadsheets/d/<id>/export?format=xlsx`) do jednego katalogu jako `<id>.xlsx`
   (w tym ZSP-y), plus `links.json` (`[{zsp, sheet, row, id}]`) i `manifest.json` (`{<id ZSP>: {season, level, city}}`).
2. `python3 scripts/parity/extract_parity.py <katalog xlsx> links.json manifest.json src/parityTest/resources/parity`
   (potrzebne `pip3 install openpyxl`). Parser szablonów to `scripts/import-forms/import_forms.py`.

## Czego jeszcze nie ma

- Arkusze w starym układzie (podpozycje bez zakresu punktów, np. „I. sztuczka #1" w problemie 2 z 2025) – parser je pomija;
  lista w raporcie ekstraktora.
- ZSP 2023/2024 oraz FR 2025 Poznań i Warszawa nie mają linków do arkuszy drużyn.
- Wynik końcowy (skalowanie RAK) pokrywa `RealLifeTMTest` na CSV z TM.

## Spontany

Dwa testy, oba przez `SpontanController`: definicja spontanu -> grupa i liczba sędziów -> `PUT /api/v1/spontan/result/{performanceId}`
-> porównanie `rawSpontan` z „Ostateczną sumą punktów" z arkusza.

- **Słowne** (`SpontanParityTest`, `parity/spontan`): sumy twórcze/pospolite, wynik = (Σtwórcze·5 + Σpospolite) / sędziowie. 82 arkusze.
- **Ręczne** (`ManualSpontanParityTest`, `parity/spontan-manual`): 122 arkusze, ok. 30 różnych spontanów („Wieża do podziału",
  „Pomysłowe połączenia", „Domino struktur", „Zagroda dla zwierząt", „Co skrywa pokrywa?" itd.). Definicję pól
  (`MULTIPLIER`, `EXPRESSION` = `FLOOR(v/n)*k`, `BOOLEAN` TAK/NIE, kategorie uszkodzeń jako `IF(v=0,…)`) ekstraktor **odczytuje
  z formuły arkusza**, więc porównujemy nasz kalkulator z tym, co faktycznie liczył legacy. Punkty sędziów (kreatywność/współpraca)
  idą jako `manualJudgeEntries`.

Generowanie (kolejność ma znaczenie – słowne z kolumną „Współpraca" trafiają do katalogu ręcznych):

```bash
python3 scripts/parity/extract_spontan_manual.py <xlsx ręczne> meta.json src/parityTest/resources/parity/spontan-manual
python3 scripts/parity/extract_spontan.py <xlsx słowne> meta.json src/parityTest/resources/parity/spontan src/parityTest/resources/parity/spontan-manual
```
(`meta.json` = `{id arkusza: {title}}`; arkusze to eksport xlsx z Drive, trzymane poza repo.)

Poza zestawem: spontany z 2023 (FO2023, brak formuł w arkuszu), „Za co ile punktów" (mnożnik wpisywany osobno dla każdej
drużyny – nasze pole ma stały), jeden wiersz z wynikiem wpisanym ręcznie zamiast formułą (Sopot, „Od brzegu do brzegu").
„Połączcie pola" liczone tylko dla drużyn, u których trzej sędziowie wpisali te same liczby (inaczej legacy zeruje składnik).

## Wyniki (ostatni przebieg)

- Formularze: 891 arkuszy, 0 niezgodności; 1 znana różnica (poniżej).
- Spontany słowne: 82/82. Spontany ręczne: 117/122, **5 pominiętych** (`assumeFalse`) – patrz luka.

**Luka w backendzie (do decyzji):** `SpontanScoreCalculator` dla `VERBAL_MANUAL` liczy tylko część ręczną i **ignoruje `verbalEntries`**.
Legacy dla „Na obcej planecie", „Mapa pewnej krainy", „Historia o Zuchu i Złolu" i słownych z „Współpracą w Części I"
(np. „Pomysłowy podział") liczył (Σ ocen sędziów + 5·Σtwórcze + Σpospolite) / sędziowie. Po naprawie kalkulatora usuń `assumeFalse`
w `ManualSpontanParityTest` – dane są gotowe.

Znane różnice w formularzach (`KNOWN_PENALTY_DIFFERENCES` w `FormParityTest`):
- `2026-FR-Trzebnica/P5G2_TRZ_048` – czas 8:10, reguła „−1 pkt za napoczęte 2 s powyżej 8 min" daje 5 pkt, arkusz 6
  (czas w arkuszu zaokrąglony do 10 s, najpewniej sędzia wpisał 8:11) – nie błąd systemu.

Walidacja ostrzejsza niż legacy (np. `ENTRY:all-judges-required`, brak czasu/godziny występu) nie wpływa na punkty;
zbierana do `build/parity-report/validation-issues.txt` zamiast oblewać testy.

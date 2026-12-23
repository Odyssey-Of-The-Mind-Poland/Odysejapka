# Arkusz drużyny: braki a błędy

Brak (jeszcze nie wpisane) to normalny stan pracy, błąd (wpisane źle) wymaga poprawki. Nie mogą wyglądać tak samo.

## Rodzaje uwag

| `severity` | Kolor | Co | Blokuje zatwierdzenie |
|---|---|---|---|
| `MISSING` | niebieski | godzina i czas występu, punkty sędziów (DT, styl), wymagane komentarze | tak |
| `ERROR` | czerwony | złe sekundy, przekroczony limit czasu, różne punkty w ocenie obiektywnej, niedozwolone ciężary | tak |
| `ANOMALY` | żółty | brak elementu, naliczone karne | nie |

## Stan na tabeli drużyn

W tej kolejności: Zatwierdzone, Nieocenione, `Błędy: n`, `W trakcie 14/18`, Anomalia, Ocenione.

Licznik liczy pozycje: godzina, czas, każdy wpis DT i stylu, każda nałożona kara. Tabela pokazuje ostatni zapis.

## Arkusz

- Zapis jest zawsze możliwy. Po zapisie toast „Zostało do uzupełnienia: n” z przyciskiem „Pokaż”.
- Panel nad arkuszem (od `sm`): listy „Do uzupełnienia” i „Błędy”, pozycje przenoszą do pola.
- Przycisk „Zostało n” przy akcjach skacze po kolejnych brakach (na telefonie zastępuje panel).
- Puste pola z brakiem mają niebieską przerywaną ramkę, wiersz pasek i podpis („brakuje: A2, B1”).
  Oznaczenie znika od razu po wpisaniu; nowe braki pojawiają się po zapisie.
- „Zatwierdź arkusz” przy brakach lub błędach jest aktywny i pokazuje, co trzeba poprawić.
- Świeży arkusz nie pokazuje niczego.

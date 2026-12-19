# AGENTS.md — Odysejapka

Aplikacja turniejowa Odyssey of the Mind Polska (OotM): harmonogram, wyniki, formularze sędziowskie, spontany,
informacje dla uczestników. Użytkownik pisze po polsku i oczekuje odpowiedzi po polsku.

## Elementy systemu

| Element | Gdzie | Stack | Uwagi |
|---|---|---|---|
| Backend | `src/` (ten repo) | Kotlin 2.3, Spring Boot 3.5, JDK 25, JPA, Liquibase, PostgreSQL 12 | pakiet `odyseja.odysejapka`, port lokalnie 8081, na prodzie 8082 |
| Panel (forms-ui) | `forms-ui/` | SvelteKit 2, Svelte 5, shadcn-svelte, Tailwind 4, Auth.js + Auth0 | **to jest aktualny panel**, lokalnie port 5172, na prodzie 3001 |
| `odyseja-ui` | `odyseja-ui/` | stary UI | **deprecated** — nie dotykać, nie budować, nie wdrażać |
| Aplikacja mobilna | repo `OdysejaMobile` (`~/IdeaProjects/OdysejaMobile`, GitHub `Odyssey-Of-The-Mind-Poland/OdysejaMobile`) | Flutter, buduje też PWA | domyślny branch `main`; katalog `odysejamobile/` w tym repo to zbędny stub (commit 0faeb17) |

Domeny prod: `panel.odyseja.org` (forms-ui), `api.odyseja.org` (backend), `app.odyseja.org` (PWA),
`dokploy.odyseja.org` (panel Dokploya). Auth: Auth0 (`odyseja.eu.auth0.com`). Błędy/uptime: Sentry (org
`odyssey-of-the-mind-poland`; projekty backend, `frontend` = forms-ui, mobile).

## Struktura backendu

`src/main/kotlin/odyseja/odysejapka/<moduł>`: `city`, `info`, `stage`, `timetable`, `problem`, `form` (definicje i
wypełnione formularze sędziowskie), `spontan`, `sponsor`, `rak`, `zsp`, `sak`/`gad`/`drive`/`fixer` (integracje
Google), `auth`/`roles`/`security`/`users`, `change` (wersjonowanie zmian dla aplikacji mobilnej), `chat`, `qr`.
Migracje: `src/main/resources/db/changelog/NNN-*.xml` + `db.changelog-master.xml`. Testy: `src/test/kotlin`.
Swagger: `/swagger-ui/index.html`. Health: `/actuator/health`.

## Lokalnie

- Baza: `docker compose up -d` (Postgres 12 na porcie **24889**, user/hasło/baza `odyseja`).
- Backend: IntelliJ run config `Odysejapka` albo `OdysejapkaApplication.kt`. Bez kluczy Google ustaw
  `GOOGLE_API_ENABLED=false` (podstawia atrapy adapterów).
- Panel: `cd forms-ui && cp .env.example .env` (wypełnić Auth0/`AUTH_SECRET`, `BACKEND_URL=http://localhost:8081`),
  `npm ci && npm run dev`. Sprawdzenia: `npm run check`, `npm run lint`.
- **Backend wymaga JDK 25** (biblioteka `typst-java` używa FFM; PDF-y renderuje natywny Typst w procesie, bez
  zewnętrznych usług) **i działającego Dockera (Testcontainers).** Domyślne JDK 24 na tej maszynie nie wystarcza:
  ```bash
  JAVA_HOME=/Users/grzybek/Library/Java/JavaVirtualMachines/temurin-25.0.5.1/Contents/Home ./gradlew test
  ```
- PDF-y (formularz drużyny, wyniki): szablony `src/main/resources/templates/typst/*.typ`, render przez
  `pdf/TypstRenderer`. Testy zapisują PDF-y do `build/test-output/` — obejrzyj po zmianie szablonu.
  `ktlintCheck` jest już czerwony na masterze (~2000 uwag) — nie traktuj tego jako błędu własnych zmian.
- Użytkownik często uruchamia własny backend z IntelliJ na dev bazie (port 24889) na branchu, nad którym
  pracujesz — patrz zasady Liquibase niżej.

## Zasady pracy (preferencje użytkownika)

- Nowe funkcje: najpierw przemyśl UX i zapisz notatkę w root-owym `.md` (jak `spontany.md`, `info-content-plan.md`),
  UI robisz w **`forms-ui`**, backend pokrywasz testami Springa z `controllerClientFactory` (controller-client,
  styl `OdysejaDsl`).
- **Nie commituj i nie pushuj**, dopóki użytkownik o to nie poprosi. `git add -A` po zakończeniu zmiany jest OK
  (nowe i usunięte pliki też), po sprawdzeniu `git status --short` — bez artefaktów builda i sekretów.
  Commity kończ stopką `Co-Authored-By` wg bieżących zasad środowiska.
- Użytkownik prosi o poprawkę wprost → zmieniaj kod; prosi o wyjaśnienie/review → **nie poprawiaj**, tylko tłumacz.
- Push na `master` uruchamia CI i wdrożenie na prod (patrz niżej) — dlatego "wypchnij na mmastera" znaczy
  "wdróż na prod". Działa to bez PR (użytkownik często pushuje bezpośrednio na master).

### Liquibase / schemat bazy

- **Nigdy nie edytuj changesetu, który mógł już zostać uruchomiony** (dev baza użytkownika, prod). Zmiana
  checksumu = błąd startu. Każda zmiana schematu/danych to nowy changeset z kolejnym numerem (po `028`
  następny to `029`). Przed ruszeniem istniejącego: `select id, md5sum from databasechangelog` (read-only).
- Migracje sprawdzaj na kopii (`pg_dump` do kontenera jednorazowego), nie na bazie użytkownika.
- W `sql`/`changeSet` unikaj gołego `?` (operator jsonb) — Liquibase/JDBC traktuje go jako parametr; użyj
  `jsonb_exists(...)` lub funkcji (to wywaliło migrację 028, commit 23dc737).
- Hibernate `ddl-auto` domyślnie `update` — schemat i tak ma żyć w changesetach.
- Zmiany struktury JSON formularzy (`problem_form`, zgłoszone formularze) wymagają migracji danych, bo stare
  rekordy na prodzie nie przejdą deserializacji (zob. 024, 027, 028) — to najczęstsza przyczyna 500 po deployu.

## Wdrożenie na prod

### Architektura

Jeden serwer VPS (OVH, Debian) z **Dokployem** (Docker Swarm + Traefik). Stack to jeden zasób
"Docker Compose" w Dokployu (`composeId` w GitHub variable `DOKPLOY_COMPOSE_ID`), definicja w repo:
`deployment/dokploy/docker-compose.yml` — serwisy `postgres` (12, wolumen `postgres-data`), `backend`
(`ghcr.io/odyssey-of-the-mind-poland/odysejapka-backend`), `forms-ui` (`...-forms-ui`), `pwa`
(`ghcr.io/odyssey-of-the-mind-poland/odysejamobile-pwa`, z repo OdysejaMobile). Sekrety i wartości środowiskowe
(`POSTGRES_PASSWORD`, `JWT_SECRET`, `AUTH_SECRET`, `AUTH0_*`, `*_SENTRY_DSN`) ustawia się w
zakładce Environment w Dokployu, **nie** w repo. Domeny dopina się w zakładce Domains w Dokployu (compose nie
publikuje portów). Na prodzie `GOOGLE_API_ENABLED=false`.

Stary serwer (`ssh grzybek`, kontenery `backend-dev`, `postgres-odyseja-dev` itd.) to poprzedni prod sprzed
migracji z 2026-11-29 — traktuj jako wygaszany/archiwalny, nie wdrażaj tam.

### Pipeline (CI/CD) — `.github/workflows/ci.yml`

1. Każdy PR i push na `master`: job `test` (`./gradlew test`, JDK 25).
2. Push na `master`, po zielonych testach, równolegle: budowa i push obrazów do GHCR
   (`...-backend:latest` i `:<sha>`, `...-forms-ui:latest` i `:<sha>`; pakiety publiczne). `GIT_SHA` trafia do
   Sentry jako release.
3. Job `deploy` (gdy zmienna repo `DOKPLOY_DEPLOY_ENABLED=true`, obecnie włączona): `POST
   $DOKPLOY_URL/api/compose.deploy` z `x-api-key` (secret `DOKPLOY_API_KEY`). Dokploy ściąga `latest`
   (`pull_policy: always`) i restartuje stack.
4. Opcjonalnie secret `SENTRY_AUTH_TOKEN` włącza upload source map forms-ui.

Czyli: **merge/push na `master` = wdrożenie na prod** (ok. 5–8 min). Status: `gh run list --limit 3`,
`gh run watch <id> --exit-status`. PWA wdraża własny CI w repo OdysejaMobile (push na `main`, potem wyzwala
deploy tego samego stacku).

### Dostęp do serwera

```bash
ssh odyseja          # wpis w ~/.ssh/config: HostName 57.129.152.117, User debian, klucz ~/.ssh/ovh_vps_ed25519
```

Użytkownik `debian` ma `sudo` bez hasła; Docker wymaga `sudo`. Drugi użytkownik na serwerze to `przemek`
(współpracownik). Nazwy kontenerów w stacku: `odysejapka-hxzqzh-backend-1`, `odysejapka-hxzqzh-forms-ui-1`,
`odysejapka-hxzqzh-postgres-1` (sprawdź aktualne: `sudo docker ps --format '{{.Names}} {{.Status}}'`).
Dokploy: `https://dokploy.odyseja.org` (konto admina ma użytkownik; klucz API do `/api/*` tylko w GitHub secret).

Przydatne komendy:

```bash
# status
ssh odyseja 'sudo docker ps --format "{{.Names}} {{.Status}}"'
# logi backendu (ostatnie 15 min, tylko błędy)
ssh odyseja 'sudo docker logs --since 15m odysejapka-hxzqzh-backend-1 2>&1 | grep -E "ERROR|Caused by|Started"'
# ostatnio zastosowane changesety
ssh odyseja 'sudo docker exec odysejapka-hxzqzh-postgres-1 psql -U odyseja -d odyseja -At -c "select id from databasechangelog order by orderexecuted desc limit 3"'
# zdrowie z zewnątrz
curl -s https://api.odyseja.org/actuator/health
```

Zrzut bazy prod (np. do testu migracji lokalnie), plik trzymaj poza repo i usuń po użyciu — to dane prod:

```bash
ssh odyseja 'sudo docker exec odysejapka-hxzqzh-postgres-1 pg_dump -U odyseja -d odyseja --no-owner --no-acl' > /tmp/odyseja-prod.sql
```

Uwaga przy restore: duże obiekty (`pg_largeobject`, obrazki sponsorów) — przed `DROP SCHEMA` usuń je
(`lo_unlink`), a odczyt obrazków wymaga `@Transactional` (Large Objects nie działają w auto-commit; to była
przyczyna 500 na `GET /sponsor/{id}`).

### Procedura wdrożenia zmiany

1. Lokalnie: `JAVA_HOME=<JDK25> ./gradlew test` (+ `npm run check` w `forms-ui`, jeśli ruszałeś panel).
2. Jeśli zmieniasz schemat/format danych: nowy changeset + test migracji na kopii danych.
3. Dopiero na prośbę użytkownika: commit, `git push origin master`.
4. `gh run watch`, po zielonym CI odczekaj ~1–2 min na restart i sprawdź: `docker ps`, logi backendu pod kątem
   `Started` / błędów Liquibase, `curl .../actuator/health`, kluczowe endpointy (np. `/api/v1/city`, `/teams`).
5. Przy awarii: logi backendu → przyczyna (najczęściej migracja albo deserializacja starych danych JSON) →
   poprawka jako **nowa** migracja → push. Rollback obrazu: w Dokployu ustaw `IMAGE_TAG=<poprzedni sha>` i redeploy
   (obrazy są tagowane SHA), ale zmian schematu to nie cofa.

### Znane pułapki

- Lockfile `forms-ui/package-lock.json` musi być zgodny z `package.json` (`npm ci` w CI padało przy rozjazdzie).
- Obraz backendu kopiuje jar z `build/libs/Odysejapka-0.0.1-SNAPSHOT.jar` — CI robi `bootJar` przed buildem obrazu.
- Zmienne forms-ui `ORIGIN`, `AUTH0_*`, `BACKEND_URL` muszą się zgadzać z domeną; nowe domeny trzeba dodać też w
  Auth0 (Allowed Callback/Logout URLs, Web Origins).
- Regionalne miasta (`REGIONAL`) mają dokładnie jedno Info (backend odrzuca drugie, 400).
- Aplikacja mobilna używa `/api/v3/info` z fallbackiem na v1 przy 404/405; wersjonowanie zmian przez moduł `change`.

## Do posprzątania po migracji (2026-11-29)

Odwołaj stary klucz API Dokploya (wklejony w czat 2026-11-28), usuń tymczasowe wpisy Auth0 dla
`panel.cinamemycel.ovh`, nieużywane sekrety GitHub po starym deployu przez SSH (`DEPLOY_*`, `DOCKER_PASSWORD`,
`POSTGRES_PASSWORD`, `FORMS_UI_AUTH*`), lokalne zrzuty bazy prod w scratchpadzie, sprawdź rolę zaproszonego konta
w Sentry, dodaj Sentry uptime monitor dla `app.odyseja.org`.

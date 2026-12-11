# cost-splitting-backend

Spring Boot backend for the cost-splitting app. It currently provides authentication: registration, login with JWT access tokens and rotating refresh tokens, and Google/Apple sign-in.

The frontend is in [cost-splitting-frontend](https://github.com/bjankov/cost-splitting-frontend).

## Requirements

- Java 25 or newer (the Gradle wrapper is included, no separate Gradle install needed)
- Docker (Docker Desktop on macOS), running before you start the app

## Running locally

```bash
export JWT_SECRET=$(openssl rand -base64 48)
./gradlew bootRun
```

The API is then available on `http://localhost:8080`.

On startup, Spring Boot uses `compose.yaml` to start a PostgreSQL container automatically, and Flyway creates the tables. You don't need to set up a database yourself.

### Environment variables

| Variable | Required | Description |
| --- | --- | --- |
| `JWT_SECRET` | yes | Key used to sign JWTs, at least 32 bytes. If it changes, existing tokens stop working. |
| `GOOGLE_CLIENT_IDS` | no | Google OAuth client IDs, needed only for Google sign-in. |
| `APPLE_CLIENT_ID` | no | Apple client ID, needed only for Apple sign-in. |

## Tests

```bash
./gradlew test
```

Tests use Testcontainers, so Docker must be running.

## API

All endpoints are under `/api/auth`.

| Method | Path | Body | Description |
| --- | --- | --- | --- |
| POST | `/register` | `{ fullName, email, phone, password }` | Create an account. Email or phone is required. |
| POST | `/login` | `{ identifier, password }` | Log in with email or phone. Returns `{ accessToken, refreshToken, tokenType, expiresIn, user }`. |
| POST | `/refresh` | `{ refreshToken }` | Get a new access token and refresh token. |
| POST | `/logout` | `{ refreshToken }` | Revoke the refresh token. |
| POST | `/oauth/google` | `{ idToken, fullName? }` | Sign in with a Google ID token. |
| POST | `/oauth/apple` | `{ idToken, fullName? }` | Sign in with an Apple ID token. |
| GET | `/me` | none, needs `Authorization: Bearer <accessToken>` | Get the logged-in user. |

Errors are returned as `{ code, message, fieldErrors? }`.

## Design patterns

Svaki od 4 člana tima implementira po jedan obrazac iz svake kategorije u svom modulu
(ukupno 12). Svaka klasa ima na vrhu datoteke detaljan komentar: problem, zašto taj obrazac,
kako radi i uloge u obrascu.

| Dev | Modul | Creational | Structural | Behavioral |
|-----|-------|-----------|------------|-----------|
| 1 | `auth` | Factory Method | Adapter | Template Method |
| 2 | `split` | Builder | Decorator | Strategy |
| 3 | `group`, `expense` | Prototype | Composite | State |
| 4 | `settlement`, `notification` | Abstract Factory | Facade | Observer |

### Developer 1 - Auth

| Obrazac | Klasa | Problem koji rješava | Zašto baš taj obrazac |
|---|---|---|---|
| **Factory Method** (Creational) | `auth/verifier/ProviderIdTokenVerifier` (+ `GoogleIdTokenVerifier`, `AppleIdTokenVerifier`) | `IdTokenVerifier` je ručno gradio dva JWT decodera i birao ih `switch`-em; novi provider je tražio izmjenu na tri mjesta. | Algoritam provjere je isti, razlikuje se samo gradnja decodera. Factory Method to izdvaja u apstraktnu metodu `createDecoder()`; novi provider je nova podklasa bez diranja postojećih (Open/Closed). |
| **Adapter** (Structural) | `auth/verifier/JwtIdentityAdapter` (cilj: `IdentityAssertion`) | Spring `Jwt` je generičan, a Google i Apple se razlikuju (`email_verified` je boolean odnosno string). | Adapter pretvara tuđe sučelje u ono koje naša domena očekuje i drži sve razlike na jednom mjestu, bez izmjene klase `Jwt`. |
| **Template Method** (Behavioral) | `auth/login/LoginFlow` (+ `PasswordLoginFlow`, `OAuthLoginFlow`) | Prijava lozinkom i prijava preko Googlea/Applea imaju isti kostur (autentificiraj → provjeri aktivan račun → izdaj tokene), a koraci 2 i 3 bili su napisani dvaput u `AuthService`; pravilo "onemogućen korisnik se ne prijavljuje" bilo je na dva mjesta. | Kostur je fiksan (`final login()`) u nadklasi, a podklase daju samo korak koji se razlikuje (`authenticate()`). Podklasa ne može preskočiti provjeru aktivnog računa, što je ovdje sigurnosno svojstvo; novi način prijave je nova podklasa s jednom metodom. |

### Developer 2 - Split

| Obrazac | Klasa | Problem koji rješava | Zašto baš taj obrazac |
|---|---|---|---|
| **Builder** (Creational) | `split/model/SplitRequest.Builder` | Konstruktor `new SplitRequest(long, mode, List<ShareInput>)` je nečitljiv; značenje `value` ovisi o načinu podjele. | Zahtjev se slaže korak po korak fluentno, a `build()` ide kroz isti validirajući konstruktor pa se ne može napraviti neispravan zahtjev. |
| **Decorator** (Structural) | `split/AuditingSplitCalculator` | Treba logirati i brojati svaku podjelu bez dodirivanja `SplitEngine`a i bez kopiranja logiranja u klijente. | Isto sučelje (`SplitCalculator`) i delegiranje: ponašanje se dodaje omatanjem, klijenti ne vide razliku, a omotači se mogu slagati (kasnije cache/metrike). |
| **Strategy** (Behavioral) | `split/strategy/SplitStrategy` (+ `Equal/Ratio/ExactSplitStrategy`, kontekst `SplitEngine`) | Više algoritama podjele bez golemog `switch`-a. | Algoritmi su zamjenjivi iza zajedničkog sučelja; engine bira strategiju u vrijeme izvođenja prema `SplitMode`. |

### Developer 3 - Grupe i troškovi

| Obrazac | Klasa | Problem koji rješava | Zašto baš taj obrazac |
|---|---|---|---|
| **Prototype** (Creational) | `expense/Expense.copy()` (+ `common/Prototype`, `BillCategory.copy()`) | "Ponovi trošak": ručno slaganje novog troška traži poznavanje svih polja i ugniježđenih objekata. | Objekt sam zna kako se duboko kopirati i što kopija ne smije naslijediti (id, status, udjele); original ostaje netaknut. |
| **Composite** (Structural) | `expense/bill/BillComponent`, `BillCategory` (čvor), `BillItem` (list) | Račun ima kategorije i stavke; ukupni iznos i prikaz ne smiju ovisiti o tome je li element stavka ili kategorija. | Listovi i čvorovi dijele sučelje, pa `totalCents()` i `itemCount()` rade rekurzivno do bilo koje dubine bez `instanceof`. |
| **State** (Behavioral) | `expense/ExpenseState` (+ `Draft/Confirmed/SettledState`, kontekst `Expense`) | Što se smije s troškom ovisi o fazi (DRAFT → CONFIRMED → SETTLED); `if (status == …)` bi se ponavljao u svakoj metodi. | Svako stanje je klasa koja zna što je dopušteno; nedopušten prijelaz je nemoguć po konstrukciji (409), a novo stanje je nova klasa. |

### Developer 4 - Salda i obavijesti

| Obrazac | Klasa | Problem koji rješava | Zašto baš taj obrazac |
|---|---|---|---|
| **Abstract Factory** (Creational) | `notification/NotificationFactory` (+ `InAppNotificationFactory`, `EmailNotificationFactory`) | Svaki kanal traži par srodnih objekata (formatiranje + isporuka) koji se ne smiju miješati među kanalima. | Konkretna tvornica po kanalu jamči usklađenu obitelj proizvoda; `NotificationDispatcher` radi samo s apstrakcijama, novi kanal je nova tvornica. |
| **Facade** (Structural) | `settlement/SettlementFacade` (+ `BalanceCalculator`, `DebtSimplifier`) | Prikaz salda koordinira pet podsustava (članstvo, troškovi, salda, pojednostavljenje, imena); controller bi bio pun logike. | Jedno jednostavno sučelje (`report`, `settleAll`) skriva redoslijed koraka; podsustavi ostaju neovisni i zasebno testabilni. |
| **Observer** (Behavioral) | `notification/ExpenseObserver`, `ExpenseEventPublisher` (+ `NotificationObserver`, `AuditLogObserver`) | `ExpenseService` ne smije znati tko sve reagira na potvrdu troška (obavijesti, audit, kasnije webhook). | Subject objavljuje događaj, promatrači se sami pretplate; novi promatrač je nova `@Component` klasa bez izmjene postojećeg koda. |


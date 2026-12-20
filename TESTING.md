# Testiranje backenda

Projektni zadatak: unit i integracijski testovi za svaku klasu, pokrivenost ≥ 80 % (klase, metode, linije, grananja), testovi u CI/CD pipelineu, dokumentirani izvještaji.

## Vrste testova

| Vrsta | Što radi | Mockovi | Gdje |
|---|---|---|---|
| **Unit** | Jedna klasa u izolaciji | **Da**: susjedni slojevi (repozitorij, servisi, vanjski pozivi) su Mockito mockovi. Čista domena (npr. `Expense`, Composite, State) je stvarna. | `src/test/java/.../<modul>/*Test.java` |
| **Integracijski** | Cijeli put kroz aplikaciju | **Ne**: pravi Spring kontekst, pravi sigurnosni filter, pravi PostgreSQL (Testcontainers) | klase koje nasljeđuju `AbstractIntegrationTest` / `AbstractApiIntegrationTest` (`*IntegrationTest`, `*FlowTest`) |

Integracijski testovi koriste PostgreSQL u Dockeru (isti motor kao produkcija, uključujući Flyway migracije), a ne H2. Baza se čisti prije svakog testa (`TRUNCATE TABLE users CASCADE`), pa su testovi neovisni.

## Pokretanje

```bash
./gradlew test     # svi testovi + JaCoCo izvještaj (potreban je Docker)
./gradlew build    # testovi + provjera praga pokrivenosti (>= 80 %)
```

## Izvještaji

| Izvještaj | Lokacija |
|---|---|
| **HTML pokrivenost (za obranu)** | `build/reports/jacoco/test/html/index.html` |
| HTML izvještaj testova | `build/reports/tests/test/index.html` |
| JUnit XML | `build/test-results/test/*.xml` |
| JaCoCo XML | `build/reports/jacoco/test/jacocoTestReport.xml` |

## Prag pokrivenosti

`build.gradle.kts` definira četiri pravila (`CLASS`, `METHOD`, `LINE`, `BRANCH`), svako ≥ 0,80. Ako je ijedno ispod praga, `./gradlew build` pada. Izuzeta je samo klasa `CostSplittingBackendApplication` (samo `main` metoda).

## CI/CD

`.github/workflows/ci.yaml` pokreće `./gradlew build` na svaki push na `main` i svaki pull request, ispisuje sažetak pokrivenosti i objavljuje artefakte `backend-coverage-html` i `backend-test-report` (i kad build padne).

## Podjela po developerima

Dev 1: auth, user, common. Dev 2: split. Dev 3: group, expense. Dev 4: notification, settlement. Matrica klasa i testova nalazi se u dokumentu o testiranju.

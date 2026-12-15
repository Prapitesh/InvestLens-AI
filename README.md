# InvestLens AI

Educational financial digital twin and investment scenario comparison prototype. Java 21, Spring Boot, Spring Data JPA, H2/PostgreSQL, Spring AI/Ollama and PDFBox.

## Run locally
Open `backend/pom.xml` as a Maven project in IntelliJ, select JDK 21 and run `InvestLensApplication.main()`. Alternatively:
```sh
cd backend
mvn test
mvn spring-boot:run
```

The backend listens on http://localhost:8080. PostgreSQL is the default runtime database. The local development connection uses database `lens` on `127.0.0.1:5432`, with username `postgres`. All Spring configuration is in `backend/src/main/resources/application.properties`.

Set the password locally using the `INVESTLENS_DB_PASSWORD` environment variable in IntelliJ, or create an ignored `backend/.env` file containing `INVESTLENS_DB_PASSWORD=your-local-password`. Never commit the .env file or real credentials. Run from the backend folder or repository root. Hibernate automatic schema updates are for development only. The product catalog is seeded on startup; user accounts persist in PostgreSQL. Personal financial profiles are processed on demand and are not stored.

H2 is a test-only dependency. Automated controller tests explicitly override the datasource with an in-memory H2 database, so they do not write test accounts to the local PostgreSQL database. To verify PostgreSQL explicitly from the backend folder, set `INVESTLENS_VERIFY_POSTGRES=true` in the terminal environment and run `mvn -Dtest=LensDatabaseTest test`. The database write test rolls back its transaction.

The optional `backend/requests.http` file contains manual IntelliJ HTTP Client requests for every API. It is not required by the running application; the automated tests are in `src/test/java`.

## Local AI
Start Ollama, install the model `llama3.2:3b` if it is missing, and call the explanation endpoint. Spring AI sends the computed results and a small set of relevant educational reference summaries to the local model. Reference retrieval is keyword-based, not vector search. If AI is unavailable, the response contains an explicitly labeled deterministic fallback. The Java calculation response is separate from the AI explanation.

## Endpoints
| Method | Path | Request |
|---|---|---|
| GET | /api/health | None |
| GET | /api/products | None |
| POST | /api/budget | FinancialProfile |
| POST | /api/recommendations | FinancialProfile |
| POST | /api/stress | StressRequest |
| POST | /api/calculate | CalculationRequest |
| POST | /api/simulations/monte-carlo | SimulationRequest |
| POST | /api/simulations/withdrawal | WithdrawalRequest |
| POST | /api/ai/explain | AiExplanationRequest |
| POST | /api/reports/pdf | FinancialProfile |

Example financial profile:
```json
{"salary":50000,"expenses":25000,"emi":5000,"monthlyReserve":5000,"emergencySavings":90000,"desiredMonthlyInvestment":5000,"months":60,"riskTolerance":"LOW","needsEarlyWithdrawal":true}
```

Monte Carlo example (amount is monthly unless lumpSum is true):
```json
{"amount":5000,"months":60,"lumpSum":false,"expectedAnnualReturn":10,"annualVolatility":20,"annualInflation":6,"goalInTodaysMoney":300000,"seed":42}
```

Withdrawal example:
```json
{"amount":10000,"plannedMonths":24,"withdrawalMonth":12,"annualRate":10,"withdrawalPenaltyPercent":2,"lumpSum":true}
```

## Testing
`mvn test` runs controller integration tests with MockMvc and actual H2/JPA services, financial-engine unit tests, simulation tests, mocked AI response/fallback tests, and PDF generation/content tests. The opt-in LiveBackendTest starts a real HTTP server, calls all 16 endpoints with PostgreSQL and Ollama, verifies PDF contents and removes its synthetic account. With the local database and Ollama running, set INVESTLENS_VERIFY_POSTGRES=true and INVESTLENS_VERIFY_LIVE=true in the terminal environment, then run mvn clean verify. The normal build skips the three opt-in database and live tests.

## Assumptions and limitations
- Rates, product constraints and platform examples are illustrative, not verified live offers. Actual mutual fund risk depends on the scheme.
- Lump-sum and recurring projections use effective annual scenario rates; actual bank FD/RD compounding rules can differ.
- Monte Carlo uses 2,000 seeded paths under an illustrative lognormal monthly-return model, not calibrated forecasts. The real median is discounted for assumed inflation.
- The withdrawal charge is hypothetical and applied to accumulated value, not a specific provider's terms.
- AI may make mistakes; it cannot execute trades and does not guarantee returns.
- The application is a local educational prototype, not a production financial service. Verified scheme-specific terms and live rates, production security, and frontend integration are not complete.

## Authentication and portfolio APIs

The backend is bound to loopback by default. Health, catalog and provider endpoints are public locally; all financial POST endpoints require an opaque bearer token.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/auth/register | Create a local account and obtain a token |
| POST | /api/auth/login | Sign in and rotate the token |
| GET | /api/auth/me | Verify the active account |
| POST | /api/auth/logout | Revoke the current token |
| POST | /api/portfolio/allocate | Search illustrative allocations subject to risk and budget limits |
| GET | /api/providers?productId=rd | Find relevant providers and official source links |

Register with a username (3-40 ASCII letters, digits, underscores, dots or hyphens) and a password (at least 8 characters, no more than 72 UTF-8 bytes). Passwords are BCrypt-hashed. Use the returned token in the Authorization header as Bearer TOKEN. Tokens expire after two hours, are rotated on login and are lost when the process restarts. Accounts and the product catalog persist in PostgreSQL. H2 is used only for isolated automated tests. Financial profiles are not stored.

Portfolio allocation is an educational grid search over illustrative products in 10% budget steps, using a weighted base/adverse return objective, risk-level constraints, and minimum contributions. It does not use historical covariance or claim mathematically optimal market portfolios.

The provider directory contains five official provider links checked on 2026-12-15. It distinguishes bank deposits from mutual-fund platforms. It does not quote live rates or compare actual scheme-specific costs. Consult the provider for current terms.

## Quality checks

Run `mvn clean verify` in the backend folder. Checkstyle enforces the rules in checkstyle.xml and JaCoCo generates the coverage report at target/site/jacoco/index.html. The style rules are a project-specific baseline rather than certification of all industry standards.

Local security is intended for the prototype. Do not expose the HTTP server publicly without HTTPS, rate limiting, account recovery, persistent session management, deployment-specific CORS configuration, and a security review. The frontend is not implemented yet.

## Collaboration
Develop on stage. The repository owner reviews changes before merging into protected main.

## Acknowledgments
AI-assisted coding used in development. Educational references: SEBI Investor (https://investor.sebi.gov.in/) and DICGC (https://www.dicgc.org.in/FAQs). See KnowledgeService for the specific retrieved links. Verify and disclose all tools and contributions in the hackathon submission.
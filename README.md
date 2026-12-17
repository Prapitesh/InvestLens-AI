# InvestLens

Educational financial digital twin and investment scenario comparison prototype. Java 21, Spring Boot, Spring Data JPA, H2/PostgreSQL, PDFBox and a curated rule-based explanation engine.

## Run locally
Open `backend/pom.xml` as a Maven project in IntelliJ, select JDK 21 and run `InvestLensApplication.main()`. Alternatively:
```sh
cd backend
mvn test
mvn spring-boot:run
```

The backend listens on http://localhost:8080. PostgreSQL is the default runtime database. Create an empty database named `lens` first using pgAdmin or `CREATE DATABASE lens;` in a PostgreSQL SQL session. The local development connection uses database `lens` on `127.0.0.1:5432`, with username `postgres`. All Spring configuration is in `backend/src/main/resources/application.properties`.

Set the password locally using the `INVESTLENS_DB_PASSWORD` environment variable in IntelliJ, or create an ignored `backend/.env` file containing `INVESTLENS_DB_PASSWORD=your-local-password`. Never commit the .env file or real credentials. Run from the backend folder or repository root. Hibernate automatic schema updates are for development only. The product catalog is seeded on startup; user accounts persist in PostgreSQL. Personal financial profiles are processed on demand and are not stored.

H2 is a test-only dependency. Automated controller tests explicitly override the datasource with an in-memory H2 database, so they do not write test accounts to the local PostgreSQL database. To verify PostgreSQL explicitly from the backend folder, set `INVESTLENS_VERIFY_POSTGRES=true` in the terminal environment and run `mvn -Dtest=LensDatabaseTest test`. The database write test rolls back its transaction.

The optional `backend/requests.http` file contains manual IntelliJ HTTP Client requests for every API. It is not required by the running application; the automated tests are in `src/test/java`.

## Evidence and explanations
The application uses deterministic Java calculations and keyword-based retrieval of curated educational sources. No LLM, model server, API key or paid AI service is required. The legacy /api/ai/explain endpoint is retained for compatibility and always returns generatedByAi=false; /api/ai/evidence provides the supported cited topics.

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
`mvn test` runs controller integration tests with MockMvc and actual H2/JPA services, financial-engine unit tests, simulation tests, deterministic explanation tests, and PDF generation/content tests. The opt-in LiveBackendTest starts a real HTTP server, calls all 16 endpoints with PostgreSQL, verifies PDF contents and removes its synthetic account. With the local database running, set INVESTLENS_VERIFY_POSTGRES=true and INVESTLENS_VERIFY_LIVE=true in the terminal environment, then run mvn clean verify. The normal build skips the three opt-in database and live tests.

## Assumptions and limitations
- Rates, product constraints and platform examples are illustrative, not verified live offers. Actual mutual fund risk depends on the scheme.
- Lump-sum and recurring projections use effective annual scenario rates; actual bank FD/RD compounding rules can differ.
- Monte Carlo uses 2,000 seeded paths under an illustrative lognormal monthly-return model, not calibrated forecasts. The real median is discounted for assumed inflation.
- The withdrawal charge is hypothetical and applied to accumulated value, not a specific provider's terms.
- Curated explanations are educational; they cannot execute trades or guarantee returns.
- The application is a local educational prototype, not a production financial service. Verified scheme-specific terms and live rates, production security and independent model validation are not complete.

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

Local security is intended for the prototype. Do not expose the HTTP server publicly without HTTPS, rate limiting, account recovery, persistent session management, deployment-specific CORS configuration, and a security review. The React frontend uses a loopback Vite proxy.

## Advanced risk lab and evidence workflow

The advanced prototype adds the following endpoints (bearer token required unless marked public):

| Method | Path | Purpose |
|---|---|---|
| POST | /api/risk/scenario | Monthly stress timeline and P10/P50/P90 simulated outcomes |
| POST | /api/risk/resilience | Compound household crisis, reverse stress limits, corrective actions and liquidity heatmap |
| POST | /api/risk/historical | Empirical daily 95% VaR/CVaR, drawdown, cumulative return and rolling VaR coverage |
| POST | /api/portfolio/compare | Same-budget benchmark and sensitivity comparison |
| POST | /api/ai/evidence | Allowlisted educational topics with claim citations, source check date and limitations |
| GET | /api/demo/presets | Synthetic profile presets (public) |
| POST | /api/demo/start | Local demo session (public, loopback only) |
| POST | /api/reports/risk-pdf | Risk scenario PDF |
| POST | /api/share | Explicitly consent to saving a summary for 24 hours |
| GET | /api/share/{id} | Read-only summary (public locally, opaque ID) |
| POST | /api/share/{id}/revoke | Revoke an owned summary |

Risk scenarios include BASELINE, MARKET_CRASH, RECESSION, JOB_LOSS, SALARY_REDUCTION and EMERGENCY_EXPENSE. A crash applies a hypothetical product-risk-weighted shock. Recession includes a 30% salary reduction; a job-loss scenario removes salary for the selected disruption duration. Essential cash deficits draw from emergency savings; forced liquidation and reserve replenishment are not modeled. Portfolio drawdown excludes contributions, and recovery may not occur within the modeled horizon. Current portfolio weights are optional and must total 100 when supplied. Return and volatility inputs are illustrative, not calibrated historical estimates.

Historical risk accepts ordered daily return percentages plus source name, HTTPS URL and date range. For reproducible real data use the official NSE Indices historical download (https://www.niftyindices.com/reports/historical-data), calculate consecutive close-to-close percentage returns, and enter the series in date order. It is not bundled or independently verified. The rolling VaR coverage check uses preceding 20 observations and does not backtest an allocation strategy. A synthetic test series must not be presented as historical evidence.

The evidence endpoint restricts the supported topics to risk, affordability, why this result, SIP versus RD, withdrawal and fees. It returns extractive summaries with citations, and rejects other topics. Source pages were checked on 2026-12-17; dates do not guarantee future freshness. The legacy explanation endpoint also returns deterministic summaries. Financial calculations are always performed by typed Java services.

Demo account demo_investlens is reserved and seeded with a random BCrypt password, never printed or committed. The local one-click demo flow uses synthetic profile presets and does not store profiles. Sharing saves only summary values and an owner identifier, not raw salary, expenses or credentials, in shared_results. Links are read-only, expire after 24 hours, and can be revoked by their creator. They work on this local deployment only; do not expose the loopback demo API publicly. Financial results may still be sensitive; explicit consent is required.

## React dashboard

Start the verified PostgreSQL-backed Spring Boot server, then open a second terminal:
```powershell
cd frontend
npm ci
npm run dev -- --port 5174
```
Open http://127.0.0.1:5174. If it is occupied, use port 5173 and set INVESTLENS_FRONTEND_URL for the browser tests. Vite proxies all /api requests to the backend on port 8080. Use `npm run build` for the frontend bundle. Both servers bind to loopback. Passwords are never stored in browser storage. A valid bearer session and its current workspace are stored in tab-scoped sessionStorage so a refresh restores the dashboard, inputs, last completed analysis, evidence, historical results and active share. Reload validates the token using /api/auth/me before revealing the dashboard. Sign-out clears local session data and revokes the server token when reachable. Tokens expire after two hours and are invalid after a backend restart; browser storage clearing or opening a separate new tab may require signing in again. Tab-scoped browser storage is suitable for this localhost prototype, not a substitute for secure HttpOnly cookie-based production authentication.

### Verified browser demo

Dashboard screenshot: [docs/dashboard-demo.png](docs/dashboard-demo.png). From frontend, run node scripts/smoke.mjs with the backend and frontend running on ports 8080 and 5174 (or set INVESTLENS_FRONTEND_URL). It launches an isolated Chrome/Edge profile, verifies the demo, crash and job-loss workflow, and captures the synthetic-data dashboard.

### Three-minute demo walkthrough
- 0:00–0:30: click Start demo to load the synthetic first-job profile, crash simulation and benchmark results.
- 0:30–1:15: review the crash drawdown, P10/P50/P90 outcomes and assumptions. Switch to Job loss, run analysis, and compare emergency cash and portfolio values.
- 1:15–2:00: compare recommended, equal-weight, current and low-risk contribution strategies and sensitivity rows.
- 2:00–2:30: review cited evidence, why this result and invalidators.
- 2:30–3:00: export the risk PDF and create a consent-based read-only local link; revoke the link after the demo.

Use the historical risk workspace for imported data. No verified historical dataset or allocation-strategy backtest is bundled. The rolling VaR diagnostic is available for user-supplied daily returns.

## Collaboration
Develop on stage. The repository owner reviews changes before merging into protected main.

## Acknowledgments
AI-assisted coding used in development. Educational references: SEBI Investor (https://investor.sebi.gov.in/) and DICGC (https://www.dicgc.org.in/FAQs). See KnowledgeService for the specific retrieved links. Verify and disclose all tools and contributions in the hackathon submission.
## Postman API regression

Import `backend/postman/InvestLens.postman_collection.json` into Postman and run the collection in order against the running local Spring Boot server on port 8080. It exercises all 27 distinct REST endpoints through 42 requests and 77 assertions, including all six risk scenarios, authorization failures, validation, PDF downloads, citations, and deterministic explanations. Historical return inputs are synthetic QA data, not historical evidence. The collection contains no real credentials. It generates a disposable `qa_` account and uses collection variables for transient tokens. A manual run creates a test account; delete only that specific generated account after the run. Demo sessions are independent; use a synthetic profile and revoke links before ending the session. Run with Newman from the repository root using `npx --yes newman@6.2.1 run backend/postman/InvestLens.postman_collection.json --timeout-request 120000`. The local database must be running.

## Playwright frontend regression

From `frontend`, run `npm ci`, `npx playwright install chromium`, then `npx playwright test`. Start the backend and local frontend first. The default test URL is `http://127.0.0.1:5174`; set `INVESTLENS_FRONTEND_URL` to the active loopback frontend URL if needed. Use `npx playwright test --ui` for the visual runner or `npx playwright show-report` for the HTML report. The suite uses isolated synthetic demo sessions. Each demo owns its own share links; normal account login still rotates its token. The tests cover landing and authentication form switching, all four presets, custom profile, allocation validation, six scenarios, stale inputs, cited evidence, synthetic historical returns, PDF download, share consent and revocation, mobile overflow and sign-out. The refresh regression also registers and signs in using a synthetic QA account, verifies workspace restoration, logout and revocation, checks expiration and retry after a transient verification error. That test leaves a synthetic account in the local database unless separately removed. The tests do not independently verify every financial formula. Reports and traces are local and ignored by Git.

## Coding standards

Java uses constructor injection, typed request/response records, Bean Validation and separated controllers, services and repositories. Run `mvn validate` from backend to enforce the configured Checkstyle rules, including names, braces, imports and one statement per line. This rule set is a baseline rather than full industry-standard certification.

React, JavaScript, CSS, HTML, browser tests and supporting scripts use Prettier. From frontend, run `npm ci`, `npm run format:check` to verify formatting, `npm run format` to normalize it, `npm run build` and `npm test` against the running local application. Prettier is a formatter, not a semantic linter or security scanner.

## Research-based resilience boundary

The sixth workspace combines sustained income loss, a persistent living-cost uplift, a one-time emergency cost and a separate portfolio market shock. It returns the first unfunded month, exact cash shortfall, maximum covered duration and reverse income/market loss boundaries. A 35-cell heatmap and alternative corrective actions make the model reproducible. See [scientific methodology and independent arithmetic example](docs/RESILIENCE_METHODOLOGY.md). The deterministic model is separate from the original Monte Carlo scenarios; existing PDF and share exports cover the original stress scenarios only. The published narrated demo predates this module.

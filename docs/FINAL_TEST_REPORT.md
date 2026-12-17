# InvestLens — Final verification report

**Verification date:** 17 December 2026 (IST)
**Target:** Local STEM for Tomorrow hackathon demonstration; not a production financial service.

## Current release verification (without a language model)

- 17 December 2026: 106 Maven tests passed, zero failures, errors or skipped tests, including live PostgreSQL integration.
- Executable backend rebuilt successfully; JAR inspection confirms no Spring AI or Ollama libraries.
- Live backend health returned UP and PostgreSQL.
- All 10 Playwright tests passed in 41.4 seconds against the rebuilt application on the normal local ports.
- Vite production build succeeded. The saved Playwright run status is passed with no failed tests.
- The cited evidence assistant and deterministic explanation endpoint remain functional. The optional generated commentary, model configuration and model dependencies were removed. The updated Postman collection passed on the final running backend using Newman 6.2.1: 42 requests, 42 test scripts, 77 assertions, zero failures, 7.8 seconds total, 101 ms average response time (17 December 2026).
- The repository retains its original name for compatibility. Describe the submission as a mathematical simulation and rule-based evidence application rather than an LLM-powered product.
## Previous release checks (before removal of the optional language model)

| Check | Result |
|---|---|
| Maven test suite, with INVESTLENS_VERIFY_LIVE and INVESTLENS_VERIFY_POSTGRES enabled | 100 passed, 0 failures, 0 errors, 0 skipped |
| Live backend integration | 1 passed, including actual PostgreSQL, HTTP authentication, PDF and Ollama generation |
| Live PostgreSQL repository tests | 2 passed; test transaction rolled back |
| Cash allocation regression | 2 passed |
| Spring Boot executable JAR | Packaging succeeded after releasing the running JAR's Windows file lock |
| Playwright against updated backend on 8080 and frontend on 5174 | 5 passed, 0 failed, 48.7 seconds |
| Vite production build | Succeeded |
| Earlier Postman baseline | 39 requests, 69 assertions, zero failures; final-build rerun also passed |
| Source link reachability | Five curated SEBI Investor/DICGC pages opened on 17 December 2026 |

## Browser coverage

The browser tests exercise account error handling, demo login, four presets, custom inputs, all six scenarios, four benchmark strategies, seven sensitivity rows, evidence topics, deterministic explanations, PDF download, share consent, clipboard, independent demo sessions and share revocation, historical risk and responsive layouts at 320, 390, 768, 1024 and 1440 pixels. The human-style journey checks displayed values against API results and selected independent arithmetic checks. The historical series is explicitly synthetic and unverified. Screenshots are included in the local Playwright HTML report.

## Defects corrected

- Explicit Playwright frontend URL; independent demo sessions and share ownership; narrow-screen layout overflow.
- Proposed allocation weights now include the unallocated cash share in the fixed-weight blended return model, rather than scaling invested weights to 100%. Cash is modeled at zero return. The model is not a trade execution engine.
- First-job demo resets duration, expense and inflation as well as the profile, without unnecessarily changing an existing authenticated session.
- A created share remains revocable after profile changes or a new analysis. Creating a second link is disabled until revocation. Sign-out warns when a link remains active. Clipboard success/failure feedback is displayed.

## Reproduce locally

Start PostgreSQL. No language model is required. Configure the ignored backend/.env with the local database password according to README. Use JDK 21.

From backend, with the running executable JAR stopped if packaging is required:

```powershell
$env:INVESTLENS_VERIFY_LIVE='true'
$env:INVESTLENS_VERIFY_POSTGRES='true'
mvn test
mvn -DskipTests package
java -jar target/investlens-backend-0.1.0-SNAPSHOT.jar
```

From frontend in a separate terminal:

```powershell
npm ci
npx playwright install chromium
npm run dev -- --port 5174
```

From another frontend terminal:

```powershell
npx playwright test --config playwright.config.js
npm run build
npx playwright show-report
```

Do not publish the local test reports or credentials. Use the tracked collection in backend/postman for repeatable API checks.

## Limitations and responsible use

This is a localhost educational prototype. All product returns, volatility and shock assumptions are illustrative, not real-time offers or calibrated forecasts. The historical tool evaluates user-supplied returns and rolling VaR coverage, not a verified allocation-strategy backtest. The evidence assistant retrieves curated summaries, not vector-based RAG. No generative model is used in the current release. Financial estimates exclude real fees, taxes, execution constraints and many market dynamics. The fixed-weight stress model does not enforce minimum trade sizes during reduced-income months. Authentication tokens are in-memory and local HTTP is not suitable for a public deployment. A full security penetration test, accessibility audit, cross-browser suite, production hosting and independent model validation were not completed.

The final Maven tests passed before packaging; the first packaging attempt failed due to the running JAR file lock, and a separate packaging run succeeded after stopping that instance. All final browser checks were executed against the rebuilt application. The final-build Newman rerun subsequently passed all 69 assertions. It used a synthetic QA account; logout and share revocation were verified, but account deletion was not performed. This report is not a guarantee of bug-free operation.
## Release handoff and reproducibility audit

- All five Playwright browser tests passed again after the final branding cleanup (33.5 seconds); frontend production build passed.
- Java line coverage from the full live test run: 97.34% (JaCoCo). This is line coverage, not proof of complete behavior coverage.
- Production npm dependency audit reported zero known vulnerabilities at the time of the check; this does not cover backend dependencies or constitute a penetration test.
- Extracted a fresh submission archive into an isolated temporary directory. npm ci --offline and npm run build passed. Maven offline tests passed: 97 executed successfully, three opt-in live PostgreSQL tests skipped by design. Those three were verified in the earlier full 100-test live run. The fresh-copy test used locally cached dependencies, not a pristine machine.
- README setup instructions specify creation of the lens database and consistent default frontend port 5174. Current dashboard screenshot is included. No language model is required; public-facing branding uses InvestLens.
- No functional regression failure remains. Deployment hardening, independent financial validation and full accessibility/security certification remain outside the hackathon prototype scope.

## Coding standards follow-up

- Reviewed the repository inventory, controller/service/repository separation, input DTO validation, authentication, core financial calculations and React components. This was a targeted architecture and source review, not an independent exhaustive manual review of every line and method.
- Maven Checkstyle validation passed with zero reported violations under the repository's configured rules.
- Added pinned Prettier as a development-only dependency; formatted all frontend source, CSS, HTML, scripts, tests and Vite/Playwright configuration. `npm run format:check` passed for all 17 matched files. The frontend production build and all five live Playwright tests passed again (26.2 seconds).
- Added reproducible frontend format, format:check and test commands. No intentional business-logic changes were introduced by formatting. Full semantic linting, independent security review and formal financial-model verification are not claimed.
## Presentation corrections

- Risk recovery now distinguishes no modeled market shock from failure to recover within the investment horizon. Numeric recovery durations use correct singular/plural wording.
- Historical rolling VaR coverage uses correct singular/plural labels and distinguishes insufficient rolling observations from zero exceedances.
- Both assumption panels use readable labeled tables, with explicit units, separate benchmark product rates and wrapping for narrow screens. Financial calculation and API contracts are unchanged.
- Frontend formatting check, production build and all five Playwright regression tests passed (26.7 seconds), including the updated assumptions, recovery and historical-risk assertions.
## Session persistence and refresh regression

- Real account login and independent demo sessions now survive a refresh within the same tab after backend identity verification. Entered financial fields, last completed analysis, historical results, selected evidence and active sharing controls are restored.
- Sign-out clears tab-scoped data, resets dashboard fields and revokes the backend token when the server is reachable. Passwords are never saved. Expired or revoked sessions return to sign-in; temporary verification failure permits retry instead of silently discarding an active session.
- Frontend formatting check and production build passed. All 8 Playwright tests passed in 30.7 seconds, including three new session lifecycle tests. The tests verified a synthetic account's real registration/login and revocation, a demo's full refresh restoration, and handling of expired/revoked sessions and a simulated network failure.
- Existing backend API and token lifetime are unchanged. Server tokens remain in-memory (two-hour lifetime; backend restart invalidates them). Browser session storage is readable by same-origin scripts and may contain entered financial values until sign-out, expiry or tab closure. This is a localhost prototype; production deployment requires a dedicated secure session architecture and independent security review.
- One synthetic QA account was registered by the new tests; its token was revoked, but the account row was not deleted. No real credentials were used.
## Final release regression and media verification

- Corrected report branding in both PDF generators and clarified risk recovery in the PDF. Added an API-level PDF text regression check.
- Guarded PDF and share responses against session changes, disabled repeat revocation while busy, and handle already-absent shares. Added a browser test proving that a revoked active session clears the private workspace upon a protected action.
- Full Maven run with both live PostgreSQL flags: 101 tests, 0 failures, 0 errors, 0 skipped. Rebuilt the executable JAR and restarted the local backend; health returned UP and PostgreSQL. Newman: 39 requests, 69 assertions, 0 failures, 5.8 seconds, 68 ms average. All 9 Playwright tests passed (47.9 seconds), and formatting and frontend build passed.
- Fixed recording finalization and added optional isolated output directory and shortened smoke mode. Ran that smoke workflow to completion against the rebuilt backend: seven PNGs, a PDF and a 2,592,331-byte WebM were produced. The submission gallery and sample PDF were refreshed. The published narrated video remains the earlier demonstration, not the shortened smoke recording.
- The backend restart invalidated prior tokens. Session refresh remains tab-scoped, server tokens expire after two hours, and fresh synthetic QA accounts from live tests remain in the local database. No actual personal credentials or database contents are included in the archive.
- Scope is the tested local educational prototype, not production hosting, independent model validation, full penetration testing or formal accessibility certification. Only Chromium-based browser automation and simulated viewport sizes are verified.

## Research-based resilience release

- Added authenticated POST /api/risk/resilience, deterministic compound-crisis modeling, integer-paisa cash calculations, reverse thresholds, alternative corrective actions and a 35-cell liquidity heatmap.
- Added five independent arithmetic unit tests, three Postman requests and one browser regression for refresh, recalculation, 320px layout and sign-out. Initial browser run exposed an incorrectly scoped test locator; correcting the locator produced a passing isolated test and a full 10/10 rerun (41.4 seconds).
- Full Maven suite: 106 tests, zero failures, zero errors, zero skipped (live PostgreSQL enabled). Newman: 42 requests, 77 assertions, zero failures (7.8 seconds). Production build and format checks passed.
- Research basis and assumptions are described in RESILIENCE_METHODOLOGY.md. The calculation is educational, not regulatory compliance, empirical validation or a recommendation to cut essential expenses. PDF/share functionality and the published narrated video still cover the original stress scenarios. New screenshot 08-Resilience-boundary.png captured from the running application.

# Financial resilience and reverse stress testing

## Research basis and contribution

The IMF working paper [A Generalized Framework for the Assessment of Household Financial Vulnerability (2017)](https://www.elibrary.imf.org/view/journals/001/2017/228/article-A001-en.xml) uses income, living costs, debt payments and liquid assets to assess household financial vulnerability. The [Reserve Bank of India reverse stress testing guidance](https://www.rbi.org.in/Scripts/NotificationPreVersion.aspx?Histid=104&id=13127) discusses identifying the stress conditions that would cause a specified adverse outcome. InvestLens adapts these ideas into a deterministic household education exercise, not a reproduction of either research model or a regulatory compliance test.

Prior art includes household stress testing, portfolio risk analysis and reverse stress testing. The contribution is an integrated, reproducible learning workflow: set a compound crisis, identify the first unfunded month, reverse-search two independent failure boundaries, calculate alternative corrective actions, and explore an income-loss/duration matrix. No claim of worldwide originality, patentability or validated prediction is made.

## Exact model

The household starts with liquid emergency cash C and a separate portfolio P. Let Y be monthly income, E essential living expenses (excluding EMI), D monthly EMI, L income-loss fraction, G immediate living-cost increase fraction, H one-time emergency expense, T crisis duration, M portfolio market-loss fraction, and F minimum acceptable portfolio value.

- Stressed income I = round(Y * (1 - L), 2).
- Stressed living costs A = round(E * (1 + G), 2).
- Monthly essential obligations O = A + D.
- The first month has additional cost H. Later months do not.
- Required initial cash R(T) = max(0, O + H - I) + (T - 1) * max(0, O - I).
- Remaining emergency cash = max(0, C - R(T)); unfunded obligations = max(0, R(T) - C).
- Portfolio after immediate market shock = round(P * (1 - M), 2). The portfolio passes if this value is at least F.
- Monthly reserve contributions and investment contributions pause during this crisis exercise. A monthly surplus offsets obligations in that month but is not added to emergency cash. No asset sale, borrowing, insurance payment, recovery growth, annual inflation trajectory or income recovery is modeled. The cost-increase input is an immediate persistent uplift, not an annual inflation rate.

Cash coverage and portfolio floor are separate criteria. A portfolio below its floor does not cause a cash shortfall by itself. An unfunded expense is not an estimate of default probability.

## Reverse boundaries and corrective actions

- Maximum covered duration: search integer months 1 through 24; zero indicates no covered month. A result of 24 means coverage through the tested limit, not proof of indefinite coverage.
- Maximum income loss: binary search the largest feasible loss in steps of 0.01 percentage points at the chosen crisis duration. Null indicates even zero loss fails the cash condition.
- Maximum market loss: binary search the largest feasible loss at the user-specified portfolio floor, independently of household liquidity. Null indicates the floor already exceeds the starting portfolio.
- Additional emergency cash: the exact shortfall, added before month one.
- Alternative monthly cost cut: binary search the smallest constant cut to stressed living costs in paisa increments; fixed EMI and one-time emergency expense cannot be cut. Null indicates even eliminating modeled living costs does not solve the shortfall. A cut is a mathematical alternative, not an instruction to reduce essential needs.
- Heatmap: 5 income loss levels (0, 25, 50, 75, 100%) x 7 durations (1, 3, 6, 9, 12, 18, 24 months); selected starting cash, cost uplift and emergency expense held constant. Covered = positive cash remaining; reserve exhausted = no shortfall and zero cash; shortfall = obligations unfunded.

Money is represented as integer paisa internally. Percentage-scaled amounts use HALF_UP rounding; reverse searches operate on discrete monotonic predicates. This model is deterministic; the existing 1,000-path market simulation remains a distinct feature.

## Independent arithmetic example

Synthetic first-job profile: monthly income INR 50,000, living costs INR 25,000, EMI INR 5,000, emergency cash INR 90,000 and portfolio INR 100,000. Apply 100% income loss, a 10% living-cost increase, INR 20,000 one-time expense, six crisis months, 30% market loss and INR 70,000 portfolio floor.

- Monthly obligations: INR 32,500.
- Total required liquid cash: INR 215,000.
- Unfunded obligations and additional cash needed: INR 125,000.
- First unfunded month: 3; maximum covered duration: 2 months.
- Maximum feasible income loss: 58.33%; 58.34% fails.
- Minimum monthly living-cost cut: INR 20,833.34.
- Stressed portfolio: INR 70,000; maximum feasible market loss: 30.00%.

The unit tests verify these exact values plus exact depletion, infeasible boundaries, and no automatic reserve replenishment. The Postman collection verifies the authenticated endpoint, invalid duration and missing authorization. The browser test covers the results, heatmap, refresh, modified inputs and sign-out.

## Reproduce

Start the local backend and frontend. Sign in or start the demo. Select **06 Resilience boundary**, then **Calculate resilience boundary**. Change inputs and run again. The screen marks old results as stale when inputs change and preserves the workspace across refresh within a valid tab session.

API: authenticated POST /api/risk/resilience. The request uses FinancialProfile plus durationMonths, incomeLossPercent, costIncreasePercent, emergencyExpense, startingPortfolio, marketLossPercent and portfolioFloor. This endpoint does not modify a database record or submit trades. Existing PDF/share functionality covers the original stress scenario, not this new resilience worksheet.

The research sources inform the model; independent empirical validation, regulatory compliance, financial advice and probability of bankruptcy are outside its scope.

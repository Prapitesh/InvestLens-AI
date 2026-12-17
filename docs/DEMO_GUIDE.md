# InvestLens — Three-minute demonstration guide

Use synthetic data only. Open http://127.0.0.1:5174 with the Spring Boot backend on 8080, PostgreSQL running.

| Time | Action and narration |
|---|---|
| 0:00–0:30 | Click Start demo. Explain the first-job profile: income, essential spending, reserves, emergency savings, investment target and horizon. |
| 0:30–1:10 | Show Market crash: projected portfolio, drawdown, purchasing power and P10/P50/P90. Choose Job loss and run the analysis. Show the emergency-fund impact. |
| 1:10–1:45 | Review recommended, equal-weight, current and low-risk benchmarks. Explain the effect of assumptions using sensitivity rows. |
| 1:45–2:15 | Choose affordability or SIP versus RD in Evidence assistant. Show cited sources, reasoning and invalidators. |
| 2:15–2:40 | Demonstrate historical risk with explicitly synthetic daily returns (21 observations, -10, nineteen zeros, -12, with dates 2024-01-01 to 2024-02-01). Explain that VaR/CVaR and rolling coverage are educational diagnostics. |
| 2:40–3:00 | Download the PDF; optionally create and revoke a read-only link. Conclude that InvestLens helps people understand trade-offs before making decisions, not predict guaranteed returns. |

Before recording: confirm PostgreSQL connected, verify Start demo, close any sensitive tabs, and use the sample profile. Do not expose passwords or share tokens. Show the real working application and disclose AI-assisted development.

Submission checklist: check the event's actual requirements, review the Git diff, push the reviewed stage branch, ensure the submitted repository link references the intended code and is accessible to judges, include README and this guide, and record/upload the demonstration if required. Do not claim real market forecasting, investment advice, verified historical performance or production-grade security.

## New resilience workspace (current release)

For a current live demonstration, prioritize section 06 after the first-job profile: use the prefilled six-month compound crisis, calculate the boundary, show month 3 as the first unfunded month, INR 125,000 cash shortfall, 58.33% maximum income loss and 30% maximum market loss. Explain the 35-cell liquidity heatmap and that the corrective expense cut is a hypothetical mathematical alternative, not advice to cut necessities. Open the methodology disclosure. The existing published video illustrates the earlier five-section release; the new gallery image shows section 06.

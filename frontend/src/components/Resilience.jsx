import React, { useEffect, useState } from "react";
import { pct, post } from "../api.js";
import { readPanel, savePanel } from "../session.js";
import { Metrics } from "./Risk.jsx";

const money = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(value));

const defaults = {
  durationMonths: 6,
  incomeLossPercent: 100,
  costIncreasePercent: 10,
  emergencyExpense: 20000,
  marketLossPercent: 30,
  portfolioFloor: 70000,
};

const controls = [
  ["durationMonths", "Crisis duration (months)", 1, 24, 1],
  ["incomeLossPercent", "Income loss (%)", 0, 100, 0.01],
  ["costIncreasePercent", "Living-cost increase (%)", 0, 100, 0.01],
  ["emergencyExpense", "One-time crisis expense (INR)", 0, 100000000, 0.01],
  ["marketLossPercent", "Portfolio market loss (%)", 0, 100, 0.01],
  ["portfolioFloor", "Minimum portfolio value (INR)", 0, 1000000000, 0.01],
];

const statusLabels = {
  COVERED: "Covered",
  DEPLETED: "Reserve exhausted",
  SHORTFALL: "Shortfall",
};

function Heatmap({ result }) {
  return (
    <>
      <h3>Resilience boundary: income loss versus duration</h3>
      <p>
        Each cell holds living-cost increase, emergency expense and starting
        cash constant. Market loss affects the separate portfolio floor, not
        this liquidity map.
      </p>
      <div className="table-wrap">
        <table className="resilience-map" aria-label="Resilience heatmap">
          <thead>
            <tr>
              <th scope="col">Income loss</th>
              {result.heatmapDurations.map((month) => (
                <th key={month} scope="col">
                  {month} mo
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {result.heatmap.map((row) => (
              <tr key={row.incomeLossPercent}>
                <th scope="row">{row.incomeLossPercent}%</th>
                {row.cells.map((cell) => (
                  <td
                    key={cell.months}
                    className={"resilience-cell " + cell.status.toLowerCase()}
                  >
                    <strong>{statusLabels[cell.status]}</strong>
                    <small>
                      {cell.status === "SHORTFALL"
                        ? money(cell.unfundedExpenses) + " gap"
                        : money(cell.remainingCash) + " left"}
                    </small>
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

export default function Resilience({ profile, startingPortfolio, token }) {
  const [saved] = useState(() => readPanel("resilience", token));
  const [inputs, setInputs] = useState(saved?.inputs ?? defaults);
  const [result, setResult] = useState(saved?.result ?? null);
  const [executed, setExecuted] = useState(saved?.executed ?? null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const request = {
    profile,
    startingPortfolio: Number(startingPortfolio),
    ...Object.fromEntries(
      Object.entries(inputs).map(([key, value]) => [key, Number(value)]),
    ),
  };
  const stale =
    executed && JSON.stringify(executed) !== JSON.stringify(request);

  useEffect(() => {
    savePanel("resilience", token, "", { inputs, result, executed });
  }, [token, inputs, result, executed]);

  async function analyze(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const response = await post("/risk/resilience", request, token);
      setResult(response);
      setExecuted(request);
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <section id="resilience" className="panel">
      <header className="section-head">
        <div>
          <span className="eyebrow">06 / REVERSE STRESS TEST</span>
          <h2>Financial resilience boundary</h2>
          <p>
            Combine income loss, higher essential costs, a one-time emergency
            and a market decline. Find how far your finances can bend before a
            defined limit fails.
          </p>
        </div>
        <span className="tag">ILLUSTRATIVE MODEL</span>
      </header>
      <p>
        Uses the current financial profile above: emergency savings{" "}
        {money(profile.emergencySavings)}, monthly income{" "}
        {money(profile.salary)}, existing portfolio {money(startingPortfolio)}.
        Enter hypothetical values only.
      </p>
      <form onSubmit={analyze}>
        <div className="form-grid">
          {controls.map(([key, label, min, max, step]) => (
            <label key={key}>
              {label}
              <input
                type="number"
                required
                min={min}
                max={max}
                step={step}
                value={inputs[key]}
                onChange={(event) =>
                  setInputs((previous) => ({
                    ...previous,
                    [key]: event.target.value,
                  }))
                }
              />
            </label>
          ))}
        </div>
        <button type="submit" disabled={busy}>
          {busy ? "Calculating boundary..." : "Calculate resilience boundary"}
        </button>
      </form>
      {error && (
        <p role="alert" className="error">
          {error}
        </p>
      )}
      {stale && (
        <p className="notice">
          Inputs changed. Results below refer to the last completed resilience
          analysis.
        </p>
      )}
      {result && (
        <>
          <p role="status" className="notice">
            {result.liquidityCovered
              ? "Essential obligations covered."
              : "Essential obligations become unfunded."}{" "}
            {result.portfolioFloorMet
              ? "Portfolio floor met."
              : "Portfolio falls below its target floor."}
          </p>
          <Metrics
            items={[
              ["Unfunded essentials", money(result.unfundedExpenses)],
              ["Emergency cash remaining", money(result.remainingCash)],
              [
                "First unfunded month",
                result.firstUnfundedMonth ?? "None in crisis",
              ],
              ["Stressed portfolio", money(result.stressedPortfolio)],
            ]}
          />
          <h3>Reverse stress limits</h3>
          <Metrics
            items={[
              [
                "Maximum covered duration",
                result.maximumCoveredMonths === 24
                  ? "24+ months (tested to 24)"
                  : result.maximumCoveredMonths + " months",
              ],
              [
                "Maximum income loss",
                result.maximumIncomeLossPercent == null
                  ? "No feasible loss level"
                  : pct(result.maximumIncomeLossPercent),
              ],
              [
                "Maximum market loss",
                result.maximumMarketLossPercent == null
                  ? "Floor already unmet"
                  : pct(result.maximumMarketLossPercent),
              ],
              ["Portfolio floor gap", money(result.portfolioFloorGap)],
            ]}
          />
          <h3>Minimum corrective actions</h3>
          <Metrics
            items={[
              [
                "Additional emergency cash",
                money(result.additionalCashNeeded),
                "One-time amount at crisis start",
              ],
              [
                "Alternative monthly living-cost cut",
                result.minimumMonthlyExpenseCut == null
                  ? "Not feasible"
                  : money(result.minimumMonthlyExpenseCut),
                "EMI and emergency expense stay fixed",
              ],
            ]}
          />
          <p>
            Cash top-up and monthly cost reduction are alternative modeled
            actions, not simultaneous requirements or investment advice. The
            portfolio floor is assessed separately and assets are not sold to
            fund expenses.
          </p>
          <Heatmap result={result} />
          <details>
            <summary>Month-by-month cash flow</summary>
            <div className="table-wrap">
              <table aria-label="Monthly resilience cash flow">
                <thead>
                  <tr>
                    {[
                      "Month",
                      "Income",
                      "Obligations",
                      "Cash remaining",
                      "Unfunded",
                    ].map((label) => (
                      <th scope="col" key={label}>
                        {label}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {result.timeline.map((month) => (
                    <tr key={month.month}>
                      <th scope="row">{month.month}</th>
                      <td>{money(month.income)}</td>
                      <td>{money(month.obligations)}</td>
                      <td>{money(month.remainingCash)}</td>
                      <td>{money(month.unfundedExpenses)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </details>
          <details>
            <summary>Scientific methodology and limitations</summary>
            <p>{result.methodology}</p>
            <p>
              Monthly deficit = max(0, essential expenses + EMI + emergency cost
              − stressed income). Required initial cash = sum of monthly
              deficits. The reverse solver searches a monotonic boundary, and
              corrective cuts are searched to the nearest paisa.
            </p>
            <p>
              Research context:{" "}
              <a
                href="https://www.elibrary.imf.org/view/journals/001/2017/228/article-A001-en.xml"
                target="_blank"
                rel="noreferrer"
              >
                IMF household vulnerability framework (2017)
              </a>{" "}
              and{" "}
              <a
                href="https://www.rbi.org.in/Scripts/NotificationPreVersion.aspx?Histid=104&id=13127"
                target="_blank"
                rel="noreferrer"
              >
                RBI reverse stress testing guidance
              </a>
              . This simplified household adaptation is not a regulatory stress
              test or an independently validated forecast.
            </p>
          </details>
        </>
      )}
    </section>
  );
}

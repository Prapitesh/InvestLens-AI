import React, { useState } from "react";
import { money, pct, human } from "../api.js";
import { RiskAssumptions } from "./Assumptions.jsx";
export function Metrics({ items }) {
  return (
    <div className="metrics">
      {items.map(([label, value, note]) => (
        <article key={label} className="metric">
          <span>{label}</span>
          <strong>{value}</strong>
          {note && <small>{note}</small>}
        </article>
      ))}
    </div>
  );
}
function Timeline({ data }) {
  const w = 700,
    h = 210,
    p = 38,
    max = Math.max(1, ...data.map((t) => t.portfolio));
  const path = (k) =>
    data
      .map(
        (t, i) =>
          (i ? "L" : "M") +
          (p + (i * (w - 2 * p)) / Math.max(1, data.length - 1)).toFixed(1) +
          " " +
          (h - p - (t[k] / max) * (h - 2 * p)).toFixed(1),
      )
      .join(" ");
  return (
    <div className="chart">
      <svg
        viewBox={"0 0 " + w + " " + h}
        role="img"
        aria-label="Nominal and real portfolio trajectory"
      >
        {[0, 0.25, 0.5, 0.75, 1].map((n) => (
          <g key={n}>
            <line
              x1={p}
              x2={w - p}
              y1={h - p - n * (h - 2 * p)}
              y2={h - p - n * (h - 2 * p)}
              stroke="#dce5df"
              strokeDasharray="4 4"
            />
            <text
              x={p}
              y={h - p - n * (h - 2 * p) - 5}
              fontSize="10"
              fill="#59776b"
            >
              {money(max * n)}
            </text>
          </g>
        ))}
        <path
          d={path("portfolio")}
          fill="none"
          stroke="#168363"
          strokeWidth="3"
        />
        <path
          d={path("inflationAdjustedPortfolio")}
          fill="none"
          stroke="#c78243"
          strokeWidth="2"
          strokeDasharray="5 4"
        />
        <text x={p} y={h - 5} fontSize="12" fill="#59776b">
          Month 1
        </text>
        <text x={w - p} y={h - 5} fontSize="12" fill="#59776b" textAnchor="end">
          Month {data.length}
        </text>
      </svg>
      <div className="legend">
        ● Nominal &nbsp;&nbsp; <span>● Inflation-adjusted</span>
      </div>
    </div>
  );
}
function ShareControls({ share, revoke, busy }) {
  const [copyStatus, setCopyStatus] = useState("");
  async function copy() {
    try {
      await navigator.clipboard.writeText(share.url);
      setCopyStatus("Link copied.");
    } catch {
      setCopyStatus(
        "Could not copy automatically. Select the link to copy it manually.",
      );
    }
  }
  return share ? (
    <div className="notice">
      <p>
        Previously created summary link. Revoke before creating another link.
      </p>
      <a href={share.url} target="_blank" rel="noreferrer">
        {share.url}
      </a>
      <div className="actions">
        <button className="secondary" onClick={copy}>
          Copy
        </button>
        <button className="secondary" onClick={revoke} disabled={busy}>
          Revoke
        </button>
      </div>
      {copyStatus && <p role="status">{copyStatus}</p>}
    </div>
  ) : null;
}
export default function Risk({ result, pdf, makeShare, share, revoke, busy }) {
  if (!result)
    return (
      <section id="risk" className="panel">
        <h2>Risk lab</h2>
        <p>Run an analysis to populate the dashboard.</p>
        <ShareControls {...{ share, revoke, busy }} />
      </section>
    );
  return (
    <section id="risk" className="panel">
      <header className="section-head">
        <div>
          <span className="eyebrow">02 / STRESS TEST</span>
          <h2>{human(result.scenario)}</h2>
          <p>How disruption changes the modeled financial future.</p>
        </div>
        <span className="tag">SIMULATED</span>
      </header>
      <p>
        {result.assumptions.allocationBasis}. Cash weight:{" "}
        {pct(result.assumptions.unallocatedCashWeightPercent ?? 0)}.
        Illustrative fixed-weight model, not an investment order.
      </p>
      <Metrics
        items={[
          ["Stressed final value", money(result.finalPortfolio), "Nominal"],
          [
            "Purchasing power",
            money(result.realFinalPortfolio),
            "Today’s rupees",
          ],
          [
            "Maximum drawdown",
            pct(result.maximumDrawdownPercent),
            "Excludes contributions",
          ],
          [
            "Emergency savings left",
            money(result.remainingEmergencySavings),
            "Unfunded: " + money(result.unfundedExpenses),
          ],
        ]}
      />
      <div className="split">
        <div>
          <h3>Portfolio trajectory</h3>
          <Timeline data={result.timeline} />
        </div>
        <div className="range">
          <h3>Outcome range</h3>
          <p>1,000 simulated paths</p>
          {[
            ["P10", result.nominalP10],
            ["Median", result.nominalP50],
            ["P90", result.nominalP90],
            ["Unstressed baseline", result.baselineFinalPortfolio],
          ].map(([l, v]) => (
            <div className="range-row" key={l}>
              <span>{l}</span>
              <b>{money(v)}</b>
            </div>
          ))}
          <div className="range-row">
            <span>Recovery</span>
            <b>
              {result.recoveryMonths != null
                ? result.recoveryMonths +
                  (result.recoveryMonths === 1 ? " month" : " months")
                : result.assumptions.oneTimeMarketShockPercent > 0
                  ? "Not recovered within horizon"
                  : "Not applicable (no market shock)"}
            </b>
          </div>
          <small>Percentiles are not guarantees.</small>
        </div>
      </div>
      <div className="actions">
        <button onClick={pdf} disabled={busy}>
          Export risk PDF
        </button>
        <button
          className="secondary"
          onClick={makeShare}
          disabled={busy || !!share}
        >
          Create read-only link
        </button>
      </div>
      <ShareControls {...{ share, revoke, busy }} />
      <details>
        <summary>Assumptions and invalidators</summary>
        <RiskAssumptions assumptions={result.assumptions} />
        {[...result.reasons, ...result.invalidators].map((x) => (
          <p key={x}>• {x}</p>
        ))}
      </details>
    </section>
  );
}

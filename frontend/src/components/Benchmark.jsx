import React from "react";
import { money, human } from "../api.js";
import { BenchmarkAssumptions } from "./Assumptions.jsx";
export default function Benchmark({ result: r }) {
  if (!r) return null;
  const max = Math.max(
    1,
    ...r.comparisons.filter((c) => c.available).map((c) => c.favorableValue),
  );
  return (
    <section className="panel" id="benchmark">
      <header className="section-head">
        <div>
          <span className="eyebrow">03 / BENCHMARKS</span>
          <h2>Compare before you commit</h2>
          <p>Same monthly budget: {money(r.monthlyBudget)}.</p>
        </div>
        <span className="tag">SIMULATED</span>
      </header>
      <div className="benchmark-grid">
        {r.comparisons.map((c) => (
          <article
            className={
              "benchmark " + (c.strategy === "RECOMMENDED" ? "recommended" : "")
            }
            key={c.strategy}
          >
            <h3>{human(c.strategy)}</h3>
            {c.available ? (
              <>
                <strong>{money(c.baseValue)}</strong>
                <small>Base maturity</small>
                <div className="bar">
                  <span style={{ width: (100 * c.baseValue) / max + "%" }} />
                </div>
                {[
                  ["Adverse", c.adverseValue],
                  ["Favorable", c.favorableValue],
                  ["Real base", c.realBaseValue],
                  ...Object.entries(c.monthlyAllocation).map(([id, v]) => [
                    id.toUpperCase() + " / mo",
                    v,
                  ]),
                  ["Cash / mo", c.unallocatedMonthly],
                ].map(([l, v]) => (
                  <div key={l} className="range-row">
                    <span>{l}</span>
                    <b>{money(v)}</b>
                  </div>
                ))}
                {c.warnings.map((w) => (
                  <p className="warning" key={w}>
                    {w}
                  </p>
                ))}
              </>
            ) : (
              <p>Unavailable for these inputs.</p>
            )}
          </article>
        ))}
      </div>
      <h3>Before and after contribution changes</h3>
      {r.proposedContributionChanges.length ? (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                {[
                  "Product",
                  "Current",
                  "Proposed",
                  "Monthly change",
                  "Projected impact",
                  "Reason",
                ].map((t) => (
                  <th key={t}>{t}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {r.proposedContributionChanges.map((c) => (
                <tr key={c.productId}>
                  <td>{c.productId}</td>
                  <td>{money(c.currentMonthly)}</td>
                  <td>{money(c.proposedMonthly)}</td>
                  <td>{money(c.monthlyChange)}</td>
                  <td>{money(c.projectedBaseImpact)}</td>
                  <td>{c.reason}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <p>No contribution changes or current weights were supplied.</p>
      )}
      <h3>Sensitivity analysis</h3>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {["Assumption", "Value", "Budget/mo", "Nominal", "Real"].map(
                (t) => (
                  <th key={t}>{t}</th>
                ),
              )}
            </tr>
          </thead>
          <tbody>
            {r.sensitivity.map((s, i) => (
              <tr key={i}>
                <td>{s.assumption}</td>
                <td>{s.value}</td>
                <td>{money(s.monthlyBudget)}</td>
                <td>{money(s.nominalFinalValue)}</td>
                <td>{money(s.realFinalValue)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <details>
        <summary>Assumptions and limitations</summary>
        <BenchmarkAssumptions assumptions={r.assumptions} />
        {[...r.reasons, ...r.invalidators].map((x) => (
          <p key={x}>• {x}</p>
        ))}
      </details>
    </section>
  );
}

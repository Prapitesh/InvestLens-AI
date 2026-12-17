import React from "react";
import { money, pct } from "../api.js";

function AssumptionTable({ rows }) {
  return (
    <div className="table-wrap">
      <table className="assumption-table" aria-label="Model assumptions">
        <thead>
          <tr>
            <th scope="col">Assumption</th>
            <th scope="col">Value</th>
          </tr>
        </thead>
        <tbody>
          {rows.map(([label, value]) => (
            <tr key={label}>
              <th scope="row">{label}</th>
              <td>{value ?? "Not available"}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function RiskAssumptions({ assumptions: a }) {
  const weights = Object.entries(a.weightsPercent ?? {});
  return (
    <AssumptionTable
      rows={[
        [
          "Portfolio allocation",
          weights.length
            ? weights
                .map(([id, weight]) => id.toUpperCase() + ": " + pct(weight))
                .join(", ")
            : "Unallocated cash",
        ],
        ["Unallocated cash weight", pct(a.unallocatedCashWeightPercent)],
        ["Allocation basis", a.allocationBasis],
        ["Annual return", pct(a.annualReturnPercent)],
        ["Annual volatility", pct(a.annualVolatilityPercent)],
        ["One-time market shock", pct(a.oneTimeMarketShockPercent)],
        ["Salary reduction", pct(a.salaryReductionPercent)],
        ["Disruption duration", a.disruptionMonths + " months"],
        ["One-time emergency expense", money(a.oneTimeEmergencyExpense)],
        ["Annual inflation", pct(a.annualInflationPercent)],
        ["Simulation paths", a.paths?.toLocaleString("en-IN")],
        ["Random seed", a.seed],
        ["Allocation model", a.allocationModel],
        ["Cash treatment", a.cashTreatment],
      ]}
    />
  );
}

export function BenchmarkAssumptions({ assumptions: a }) {
  return (
    <>
      <AssumptionTable
        rows={[
          ["Monthly budget", money(a.monthlyBudget)],
          ["Investment horizon", a.months + " months"],
          ["Annual inflation", pct(a.annualInflationPercent)],
          ["Cash return", pct(a.cashReturnPercent)],
          ["Contribution timing", a.contributionTiming],
          ["Comparison basis", a.comparisonBasis],
          ["Sensitivity method", a.sensitivityMethod],
        ]}
      />
      <h3>Illustrative annual product rates</h3>
      <div className="table-wrap">
        <table aria-label="Illustrative annual product rates">
          <thead>
            <tr>
              {["Product", "Adverse", "Base", "Favorable"].map((label) => (
                <th scope="col" key={label}>
                  {label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {(a.productRates ?? []).map((rate) => (
              <tr key={rate.id}>
                <th scope="row">{rate.id.toUpperCase()}</th>
                <td>{pct(rate.adverse)}</td>
                <td>{pct(rate.base)}</td>
                <td>{pct(rate.favorable)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

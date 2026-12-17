import React, { useState, useEffect } from "react";
import { api, money, pct, human } from "../api.js";
import { Metrics } from "./Risk.jsx";
export default function Shared({ id }) {
  const [data, setData] = useState(null),
    [error, setError] = useState("");
  useEffect(() => {
    api("/share/" + encodeURIComponent(id))
      .then(setData)
      .catch((e) => setError(e.message));
  }, [id]);
  return (
    <main className="shared panel">
      <span className="eyebrow">INVESTLENS / READ ONLY</span>
      <h1>Shared scenario</h1>
      {error ? (
        <p className="error">{error}</p>
      ) : data ? (
        <>
          <span className="tag">SIMULATED</span>
          <h2>{human(data.scenario)}</h2>
          <Metrics
            items={[
              ["Final value", money(data.finalPortfolio)],
              ["Real value", money(data.realFinalPortfolio)],
              ["Drawdown", pct(data.maximumDrawdownPercent)],
              [
                "P10–P90",
                money(data.nominalP10) + " – " + money(data.nominalP90),
              ],
            ]}
          />
          <p>Expires {new Date(data.expiresAt).toLocaleString()}</p>
          <p>{data.notice}</p>
        </>
      ) : (
        <p>Loading…</p>
      )}
      <a href="/">Back to InvestLens</a>
    </main>
  );
}

import React, { useState, useEffect } from "react";
import { readPanel, savePanel } from "../session.js";
import { post, pct } from "../api.js";
import { Metrics } from "./Risk.jsx";
export default function Historical({ token }) {
  const [saved] = useState(() => readPanel("historical", token));
  const [source, setSource] = useState(saved?.source ?? ""),
    [url, setUrl] = useState(
      saved?.url ?? "https://www.niftyindices.com/reports/historical-data",
    ),
    [start, setStart] = useState(saved?.start ?? ""),
    [end, setEnd] = useState(saved?.end ?? ""),
    [returns, setReturns] = useState(saved?.returns ?? ""),
    [result, setResult] = useState(saved?.result ?? null),
    [error, setError] = useState(""),
    [busy, setBusy] = useState(false);
  useEffect(() => {
    savePanel("historical", token, "", {
      source,
      url,
      start,
      end,
      returns,
      result,
    });
  }, [token, source, url, start, end, returns, result]);
  async function run() {
    setBusy(true);
    setError("");
    setResult(null);
    try {
      const values = returns
        .trim()
        .split(/[\s,;]+/)
        .filter(Boolean)
        .map(Number);
      if (values.length < 20 || values.some((v) => !Number.isFinite(v)))
        throw Error("Enter at least 20 valid daily returns.");
      setResult(
        await post(
          "/risk/historical",
          {
            source,
            sourceUrl: url,
            startDate: start,
            endDate: end,
            dailyReturnsPercent: values,
          },
          token,
        ),
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <section className="panel" id="historical">
      <span className="eyebrow">05 / HISTORICAL RISK</span>
      <h2>Backtesting workspace</h2>
      <p>
        Supply dated daily percentage returns in chronological order. No real
        data series is bundled.{" "}
        <a
          href="https://www.niftyindices.com/reports/historical-data"
          target="_blank"
          rel="noreferrer"
        >
          Official NSE data
        </a>
        .
      </p>
      <div className="form-grid">
        <label>
          Source
          <input value={source} onChange={(e) => setSource(e.target.value)} />
        </label>
        <label>
          Source URL
          <input
            type="url"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
          />
        </label>
        <label>
          First date
          <input
            type="date"
            value={start}
            onChange={(e) => setStart(e.target.value)}
          />
        </label>
        <label>
          Last date
          <input
            type="date"
            value={end}
            onChange={(e) => setEnd(e.target.value)}
          />
        </label>
      </div>
      <label>
        Daily returns (%)
        <textarea
          rows="4"
          value={returns}
          onChange={(e) => setReturns(e.target.value)}
          placeholder="Comma- or newline-separated percentage returns"
        />
      </label>
      <button onClick={run} disabled={busy}>
        Calculate historical risk
      </button>
      {error && <p className="error">{error}</p>}
      {result && (
        <>
          <span className="tag">USER-SUPPLIED HISTORICAL · UNVERIFIED</span>
          <Metrics
            items={[
              ["Daily VaR (95%)", pct(result.dailyVar95Percent)],
              ["Daily CVaR (95%)", pct(result.dailyCvar95Percent)],
              ["Max drawdown", pct(result.maximumDrawdownPercent)],
              ["Cumulative return", pct(result.cumulativeReturnPercent)],
            ]}
          />
          <p>
            Rolling VaR coverage:{" "}
            {result.backtestDays === 0 ? (
              "Not enough observations for rolling coverage (requires more than 20 returns)."
            ) : (
              <>
                {result.varExceedances}{" "}
                {result.varExceedances === 1 ? "exceedance" : "exceedances"}{" "}
                over {result.backtestDays}{" "}
                {result.backtestDays === 1 ? "observation" : "observations"} (
                {pct(result.exceedanceRatePercent)}).
              </>
            )}
          </p>
          <p>{result.assumption}</p>
        </>
      )}
    </section>
  );
}

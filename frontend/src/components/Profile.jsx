import React from "react";
const fields = [
  ["salary", "Monthly take-home income"],
  ["expenses", "Essential expenses"],
  ["emi", "Monthly EMI"],
  ["monthlyReserve", "Monthly reserve"],
  ["emergencySavings", "Emergency savings"],
  ["desiredMonthlyInvestment", "Target monthly investment"],
];
export default function Profile({
  profile,
  setProfile,
  presets,
  choose,
  starting,
  setStarting,
  weights,
  setWeights,
  inflation,
  setInflation,
  busy,
}) {
  const update = (k, v) => setProfile((p) => ({ ...p, [k]: v }));
  return (
    <section id="profile" className="panel">
      <header className="section-head">
        <div>
          <span className="eyebrow">01 / FINANCIAL PROFILE</span>
          <h2>Your financial baseline</h2>
          <p>Choose a synthetic preset or enter your own values.</p>
        </div>
        <span className="tag">INR</span>
      </header>
      <div className="actions">
        {presets.map((p) => (
          <button
            className="secondary"
            key={p.id}
            type="button"
            disabled={busy}
            onClick={() => choose(p)}
          >
            {p.label}
          </button>
        ))}
      </div>
      <div className="form-grid">
        {fields.map(([k, l]) => (
          <label key={k}>
            {l}
            <input
              required
              min="0"
              max="100000000"
              step=".01"
              type="number"
              value={profile[k]}
              onChange={(e) => update(k, e.target.value)}
            />
          </label>
        ))}
        <label>
          Horizon (months)
          <input
            required
            min="1"
            max="360"
            type="number"
            value={profile.months}
            onChange={(e) => update("months", e.target.value)}
          />
        </label>
        <label>
          Risk tolerance
          <select
            value={profile.riskTolerance}
            onChange={(e) => update("riskTolerance", e.target.value)}
          >
            <option>LOW</option>
            <option>MEDIUM</option>
            <option>HIGH</option>
          </select>
        </label>
        <label>
          Existing portfolio value
          <input
            required
            type="number"
            min="0"
            max="1000000000"
            value={starting}
            onChange={(e) => setStarting(e.target.value)}
          />
        </label>
        <label>
          Annual inflation (%)
          <input
            required
            type="number"
            min="0"
            max="30"
            step=".1"
            value={inflation}
            onChange={(e) => setInflation(e.target.value)}
          />
        </label>
      </div>
      <label className="check">
        <input
          type="checkbox"
          checked={profile.needsEarlyWithdrawal}
          onChange={(e) => update("needsEarlyWithdrawal", e.target.checked)}
        />
        Early withdrawal may be necessary
      </label>
      <details open>
        <summary>Current allocation weights (%)</summary>
        <p>
          Total must equal 100%, or use all zeros to omit current allocation.
        </p>
        <div className="form-grid weights">
          {["rd", "debt", "hybrid", "equity"].map((id) => (
            <label key={id}>
              {id.toUpperCase()}
              <input
                type="number"
                min="0"
                max="100"
                step=".01"
                value={weights[id] ?? 0}
                onChange={(e) =>
                  setWeights((w) => ({ ...w, [id]: e.target.value }))
                }
              />
            </label>
          ))}
        </div>
      </details>
    </section>
  );
}

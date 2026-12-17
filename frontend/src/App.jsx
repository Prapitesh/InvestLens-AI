import React, { useState, useEffect } from "react";
import { api, post } from "./api.js";
import Profile from "./components/Profile.jsx";
import Risk from "./components/Risk.jsx";
import Benchmark from "./components/Benchmark.jsx";
import Evidence from "./components/Evidence.jsx";
import Historical from "./components/Historical.jsx";
import Shared from "./components/Shared.jsx";

const initial = {
  salary: 50000,
  expenses: 25000,
  emi: 5000,
  monthlyReserve: 5000,
  emergencySavings: 90000,
  desiredMonthlyInvestment: 10000,
  months: 60,
  riskTolerance: "HIGH",
  needsEarlyWithdrawal: true,
};
const scenarios = [
  ["MARKET_CRASH", "Market crash"],
  ["JOB_LOSS", "Job loss"],
  ["RECESSION", "Recession"],
  ["SALARY_REDUCTION", "Salary reduction"],
  ["EMERGENCY_EXPENSE", "Emergency expense"],
  ["BASELINE", "Baseline"],
];
function Dashboard() {
  const [session, setSession] = useState(null),
    [presets, setPresets] = useState([]),
    [profile, setProfile] = useState(initial);
  const [starting, setStarting] = useState(100000),
    [weights, setWeights] = useState({ equity: 60, rd: 40 }),
    [inflation, setInflation] = useState(6);
  const [scenario, setScenario] = useState("MARKET_CRASH"),
    [duration, setDuration] = useState(3),
    [expense, setExpense] = useState(40000);
  const [result, setResult] = useState(null),
    [benchmark, setBenchmark] = useState(null),
    [evidence, setEvidence] = useState(null),
    [executed, setExecuted] = useState(null),
    [share, setShare] = useState(null);
  const [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [health, setHealth] = useState(null),
    [username, setUsername] = useState(""),
    [password, setPassword] = useState(""),
    [register, setRegister] = useState(false);
  useEffect(() => {
    api("/health")
      .then(setHealth)
      .catch(() => setHealth({ status: "DOWN" }));
    api("/demo/presets")
      .then(setPresets)
      .catch(() => {});
  }, []);
  const numeric = (p) =>
    Object.fromEntries(
      Object.entries(p).map(([k, v]) => [
        k,
        typeof initial[k] === "number" ? Number(v) : v,
      ]),
    );
  function choose(p) {
    setProfile(p.profile);
    setStarting(p.startingPortfolio);
    setWeights(p.currentWeights);
    setResult(null);
    setBenchmark(null);
    setEvidence(null);
    setExecuted(null);
  }
  function request(
    p = profile,
    s = starting,
    w = weights,
    scenarioValue = scenario,
    months = duration,
    cost = expense,
    rate = inflation,
  ) {
    const currentWeights = Object.fromEntries(
      Object.entries(w)
        .map(([k, v]) => [k, Number(v)])
        .filter(([, v]) => v !== 0),
    );
    const total = Object.values(currentWeights).reduce((a, b) => a + b, 0);
    if (
      Object.values(currentWeights).some(
        (v) => !Number.isFinite(v) || v < 0 || v > 100,
      ) ||
      (total !== 0 && Math.abs(total - 100) > 1e-8)
    )
      throw Error("Current weights must total 100%, or all be zero.");
    return {
      profile: numeric(p),
      scenario: scenarioValue,
      startingPortfolio: Number(s),
      emergencyExpense: Number(cost),
      disruptionMonths: Number(months),
      annualInflation: Number(rate),
      currentWeights,
    };
  }
  async function run(auth, input) {
    setBusy(true);
    setError("");
    setResult(null);
    setBenchmark(null);
    setEvidence(null);
    setExecuted(null);
    try {
      const [r, b, e] = await Promise.all([
        post("/risk/scenario", input, auth.token),
        post(
          "/portfolio/compare",
          {
            profile: input.profile,
            annualInflation: input.annualInflation,
            currentWeights: input.currentWeights,
          },
          auth.token,
        ),
        post(
          "/ai/evidence",
          { profile: input.profile, question: "sip versus rd" },
          auth.token,
        ),
      ]);
      setResult(r);
      setBenchmark(b);
      setEvidence(e);
      setExecuted(input);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function demo() {
    setBusy(true);
    setError("");
    try {
      const [auth, list] = await Promise.all([
        session ? Promise.resolve(session) : post("/demo/start"),
        api("/demo/presets"),
      ]);
      setSession(auth);
      setPresets(list);
      const p = list.find((x) => x.id === "first-job") || list[0];
      choose(p);
      setScenario("MARKET_CRASH");
      setDuration(3);
      setExpense(40000);
      setInflation(6);
      await run(
        auth,
        request(
          p.profile,
          p.startingPortfolio,
          p.currentWeights,
          "MARKET_CRASH",
          3,
          40000,
          6,
        ),
      );
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }
  async function auth(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      setSession(
        await post("/auth/" + (register ? "register" : "login"), {
          username,
          password,
        }),
      );
      setPassword("");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function logout() {
    if (
      share &&
      !window.confirm(
        "Your shared link remains readable until expiry. Sign out anyway? Revoke it first if you want to remove access.",
      )
    )
      return;
    try {
      await post("/auth/logout", undefined, session.token);
    } catch {}
    setSession(null);
    setResult(null);
    setBenchmark(null);
    setEvidence(null);
    setExecuted(null);
    setShare(null);
    setError("");
  }
  async function pdf() {
    setBusy(true);
    setError("");
    try {
      const blob = await api("/reports/risk-pdf", {
        method: "POST",
        body: executed,
        token: session.token,
        binary: true,
      });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "investlens-risk-report.pdf";
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function makeShare() {
    if (share) return;
    if (
      !window.confirm(
        "Share these financial estimates for 24 hours? Anyone with the local link can read the summary; raw inputs and passwords are not shared.",
      )
    )
      return;
    setBusy(true);
    setError("");
    try {
      const data = await post(
        "/share",
        { scenario: executed, consent: true },
        session.token,
      );
      setShare({
        ...data,
        url: location.origin + "/?share=" + encodeURIComponent(data.id),
      });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function revoke() {
    try {
      await post("/share/" + share.id + "/revoke", undefined, session.token);
      setShare(null);
    } catch (e) {
      setError(e.message);
    }
  }
  let stale = false;
  if (executed) {
    try {
      stale = JSON.stringify(executed) !== JSON.stringify(request());
    } catch {
      stale = true;
    }
  }
  return (
    <div className="shell">
      <aside>
        <a className="brand" href="/">
          <span className="logo">IL</span>
          <span>
            InvestLens<small>FINANCIAL RISK LAB</small>
          </span>
        </a>
        <nav>
          {[
            ["profile", "01", "Financial profile"],
            ["risk", "02", "Stress testing"],
            ["benchmark", "03", "Benchmarks"],
            ["evidence", "04", "Evidence assistant"],
            ["historical", "05", "Historical risk"],
          ].map(([id, n, t]) => (
            <a key={id} href={"#" + id}>
              <span>{n}</span>
              {t}
            </a>
          ))}
        </nav>
        <div className="sidebar-note">
          Local educational prototype<p>Java · PostgreSQL · React</p>
        </div>
      </aside>
      <main>
        <header className="topbar">
          <div>
            <span className="eyebrow">INTELLIGENT FINANCIAL DIGITAL TWIN</span>
            <p>Decision support, not prediction certainty.</p>
          </div>
          <div className="actions">
            <span
              className={
                "status " + (health?.status === "UP" ? "online" : "offline")
              }
            >
              {health?.status === "UP"
                ? health.database + " connected"
                : "Backend unavailable"}
            </span>
            {session && (
              <button className="secondary" onClick={logout} disabled={busy}>
                Sign out
              </button>
            )}
          </div>
        </header>
        <section className="hero">
          <div>
            <span className="eyebrow">INVEST WITH CONTEXT</span>
            <h1>
              Know your risk.
              <br />
              Plan for the unexpected.
            </h1>
            <p>
              Compare strategies, simulate market shocks and income disruption,
              and understand the evidence behind your decisions.
            </p>
          </div>
          <div className="hero-side">
            <span>STRESS TEST LAB</span>
            <strong>6</strong>
            <small>Scenario types</small>
            <hr />
            <span>MONTE CARLO</span>
            <strong>1,000</strong>
            <small>Paths per scenario</small>
          </div>
        </section>
        {error && (
          <div className="error" role="alert">
            {error}
          </div>
        )}
        {!session ? (
          <section className="panel landing">
            <div>
              <span className="eyebrow">THREE-MINUTE DEMO</span>
              <h2>Explore a synthetic first-job profile</h2>
              <p>
                One click loads a demo account, a market crash, four benchmark
                strategies and cited explanations. No real financial information
                required.
              </p>
              <button disabled={busy} onClick={demo}>
                {busy ? "Connecting…" : "Start demo →"}
              </button>
            </div>
            <form onSubmit={auth}>
              <h3>{register ? "Create account" : "Sign in"}</h3>
              <label>
                Username
                <input
                  required
                  autoComplete="username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                />
              </label>
              <label>
                Password
                <input
                  required
                  minLength="8"
                  type="password"
                  autoComplete={register ? "new-password" : "current-password"}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                />
              </label>
              <div className="actions">
                <button type="submit" disabled={busy}>
                  {register ? "Register" : "Sign in"}
                </button>
                <button
                  className="secondary"
                  type="button"
                  onClick={() => setRegister((x) => !x)}
                >
                  {register ? "Use existing account" : "Create account"}
                </button>
              </div>
            </form>
          </section>
        ) : (
          <>
            <div className="sessionline">
              <span>Signed in: {session.username}</span>
              <button className="secondary" disabled={busy} onClick={demo}>
                Run first-job demo
              </button>
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                try {
                  run(session, request());
                } catch (err) {
                  setError(err.message);
                }
              }}
            >
              <Profile
                {...{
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
                }}
              />
              <section className="panel">
                <span className="eyebrow">CHOOSE A DISRUPTION</span>
                <h3>What if life changes?</h3>
                <div className="actions">
                  {scenarios.map(([id, label]) => (
                    <button
                      type="button"
                      key={id}
                      className={scenario === id ? "selected" : "secondary"}
                      onClick={() => setScenario(id)}
                    >
                      {label}
                    </button>
                  ))}
                </div>
                <div className="form-grid">
                  <label>
                    Disruption duration (months)
                    <input
                      type="number"
                      required
                      min="1"
                      max="24"
                      value={duration}
                      onChange={(e) => setDuration(e.target.value)}
                    />
                  </label>
                  <label>
                    Emergency expense (INR)
                    <input
                      type="number"
                      required
                      min="0"
                      max="100000000"
                      value={expense}
                      onChange={(e) => setExpense(e.target.value)}
                    />
                  </label>
                </div>
                <button type="submit" disabled={busy}>
                  {busy ? "Running analysis…" : "Run risk analysis →"}
                </button>
              </section>
            </form>
            {stale && (
              <div className="notice">
                Inputs changed. Results below refer to your last executed
                scenario.
              </div>
            )}
            <Risk {...{ result, pdf, makeShare, share, revoke, busy }} />
            <Benchmark result={benchmark} />
            <Evidence
              key={executed ? JSON.stringify(executed) : "none"}
              profile={executed?.profile || numeric(profile)}
              token={session.token}
              initial={evidence}
            />
            <Historical token={session.token} />
          </>
        )}
        <footer>
          InvestLens · Educational simulations only. No guaranteed returns or
          live rates. Verify actual product terms.
        </footer>
      </main>
    </div>
  );
}
export default function App() {
  const share = new URLSearchParams(location.search).get("share");
  return share ? <Shared id={share} /> : <Dashboard />;
}

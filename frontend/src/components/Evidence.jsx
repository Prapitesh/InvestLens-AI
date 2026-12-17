import React, { useState, useEffect } from "react";
import { readPanel, savePanel } from "../session.js";
import { post } from "../api.js";

export default function Evidence({ profile, token, initial, scope }) {
  const [saved] = useState(() => readPanel("evidence", token, scope));
  const [topic, setTopic] = useState(saved?.topic ?? "sip versus rd");
  const [result, setResult] = useState(saved?.result ?? initial);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    savePanel("evidence", token, scope, { topic, result });
  }, [token, scope, topic, result]);
  async function ask() {
    setBusy(true);
    setError("");
    try {
      setResult(
        await post("/ai/evidence", { profile, question: topic }, token),
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <section id="evidence" className="panel">
      <span className="eyebrow">04 / EVIDENCE</span>
      <h2>Know why, not just what</h2>
      <p>
        Curated educational sources and Java-calculated figures. No language
        model or external AI service required.
      </p>
      <label>
        Supported topic
        <select value={topic} onChange={(e) => setTopic(e.target.value)}>
          {[
            "sip versus rd",
            "risk",
            "affordability",
            "withdrawal",
            "fees",
            "why this result",
          ].map((t) => (
            <option key={t}>{t}</option>
          ))}
        </select>
      </label>
      <div className="actions">
        <button onClick={ask} disabled={busy}>
          {busy ? "Loading explanation…" : "Get cited explanation"}
        </button>
      </div>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      {result && (
        <>
          <p className="answer">{result.answer}</p>
          <div className="split">
            <div>
              <h3>Why this result</h3>
              {result.whyThisResult.map((x) => (
                <p key={x}>• {x}</p>
              ))}
            </div>
            <div>
              <h3>What could invalidate this</h3>
              {result.whatCouldInvalidate.map((x) => (
                <p key={x}>• {x}</p>
              ))}
            </div>
          </div>
          <h3>Sources and freshness</h3>
          {result.citations.map((c) => (
            <div className="source" key={c.id}>
              <a href={c.url} target="_blank" rel="noreferrer">
                [{c.id}] {c.title}
              </a>
              <small>Checked {c.sourceCheckedOn}</small>
            </div>
          ))}
          <p>{result.notice}</p>
        </>
      )}
    </section>
  );
}

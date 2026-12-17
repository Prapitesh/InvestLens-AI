import { spawn } from "node:child_process";
import {
  mkdtemp,
  readFile,
  writeFile,
  rm,
  mkdir,
  access,
} from "node:fs/promises";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";

const base = process.env.INVESTLENS_FRONTEND_URL || "http://127.0.0.1:5174";
const url = new URL(base);
if (url.hostname !== "127.0.0.1" && url.hostname !== "localhost")
  throw Error("Smoke test requires a local deployment");
const candidates = [
  process.env.CHROME_PATH,
  "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
  "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
  "/usr/bin/chromium",
].filter(Boolean);
let browserPath;
for (const p of candidates) {
  try {
    await access(p);
    browserPath = p;
    break;
  } catch {}
}
if (!browserPath) throw Error("Set CHROME_PATH to Chrome or Edge");
const profile = await mkdtemp(join(tmpdir(), "investlens-browser-"));
const browser = spawn(
  browserPath,
  [
    "--headless=new",
    "--disable-gpu",
    "--no-first-run",
    "--no-default-browser-check",
    "--remote-debugging-port=0",
    "--remote-debugging-address=127.0.0.1",
    "--user-data-dir=" + profile,
    "about:blank",
  ],
  { stdio: "ignore", windowsHide: true },
);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
async function until(fn, description, timeout = 30000) {
  const end = Date.now() + timeout;
  while (Date.now() < end) {
    try {
      const result = await fn();
      if (result) return result;
    } catch {}
    await sleep(250);
  }
  throw Error("Timed out: " + description);
}
let ws;
try {
  const port = await until(
    async () =>
      Number(
        (await readFile(join(profile, "DevToolsActivePort"), "utf8")).split(
          /\r?\n/,
        )[0],
      ),
    "Chrome startup",
  );
  const page = await until(
    async () =>
      (
        await (await fetch("http://127.0.0.1:" + port + "/json/list")).json()
      ).find((t) => t.type === "page"),
    "browser target",
  );
  ws = new WebSocket(page.webSocketDebuggerUrl);
  await new Promise((ok, fail) => {
    ws.addEventListener("open", ok, { once: true });
    ws.addEventListener("error", fail, { once: true });
  });
  let id = 0;
  const pending = new Map();
  const errors = [];
  ws.addEventListener("message", (event) => {
    const msg = JSON.parse(event.data);
    if (msg.id && pending.has(msg.id)) {
      const { ok, fail } = pending.get(msg.id);
      pending.delete(msg.id);
      if (msg.error) fail(Error(msg.error.message));
      else ok(msg.result);
    }
    if (msg.method === "Runtime.exceptionThrown")
      errors.push(msg.params.exceptionDetails.text);
  });
  const cdp = (method, params = {}) =>
    new Promise((ok, fail) => {
      const key = ++id;
      pending.set(key, { ok, fail });
      ws.send(JSON.stringify({ id: key, method, params }));
      setTimeout(() => {
        if (pending.delete(key)) fail(Error("CDP timeout: " + method));
      }, 15000).unref();
    });
  const evaluate = async (expression) => {
    const r = await cdp("Runtime.evaluate", {
      expression,
      returnByValue: true,
      awaitPromise: true,
    });
    if (r.exceptionDetails) throw Error(r.exceptionDetails.text);
    return r.result.value;
  };
  await cdp("Page.enable");
  await cdp("Runtime.enable");
  await cdp("Emulation.setDeviceMetricsOverride", {
    width: 1440,
    height: 1000,
    deviceScaleFactor: 1,
    mobile: false,
  });
  await cdp("Page.navigate", { url: base });
  await until(
    () =>
      evaluate(
        "document.body?.innerText.includes('PostgreSQL connected') && [...document.querySelectorAll('button')].some(b=>b.textContent.includes('Start demo'))",
      ),
    "connected landing page",
  );
  await evaluate(
    "[...document.querySelectorAll('button')].find(b=>b.textContent.includes('Start demo')).click()",
  );
  try {
    await until(
      () =>
        evaluate(
          "document.querySelector('#risk h2')?.textContent==='Market crash' && document.querySelectorAll('#benchmark .benchmark').length===4 && document.querySelectorAll('#evidence .source').length>0",
        ),
      "live demo results",
      15000,
    );
  } catch (e) {
    console.log(await evaluate("document.body.innerText"));
    console.log(errors);
    throw e;
  }
  const text = await evaluate("document.querySelector('#risk').innerText");
  if (!text.includes("SIMULATED") || !text.includes("Maximum drawdown"))
    throw Error("Risk display missing");
  await evaluate(
    "document.querySelector('#risk').scrollIntoView({block:'start'});",
  );
  await sleep(500);
  const shot = await cdp("Page.captureScreenshot", {
    format: "png",
    captureBeyondViewport: false,
  });
  const out = resolve("../docs/dashboard-demo.png");
  await mkdir(resolve("../docs"), { recursive: true });
  await writeFile(out, Buffer.from(shot.data, "base64"));
  console.log("Actual browser screenshot:", out);
  await evaluate(
    "[...document.querySelectorAll('button')].find(b=>b.textContent==='Job loss').click()",
  );
  await sleep(300);
  await evaluate(
    "[...document.querySelectorAll('button')].find(b=>b.textContent.includes('Run risk analysis')).click()",
  );
  await until(
    () =>
      evaluate(
        "document.querySelector('#risk h2')?.textContent==='Job loss' && document.querySelectorAll('#benchmark .benchmark').length===4",
      ),
    "job loss workflow",
    45000,
  );
  if (errors.length)
    throw Error("Browser runtime errors: " + errors.join("; "));
  console.log(
    "BROWSER SMOKE PASS: landing, demo, crash, benchmark cards, citations, job loss",
  );
  await cdp("Browser.close").catch(() => {});
} finally {
  ws?.close();
  browser.kill();
  await sleep(600);
  await rm(profile, {
    recursive: true,
    force: true,
    maxRetries: 5,
    retryDelay: 500,
  }).catch(() => {});
}

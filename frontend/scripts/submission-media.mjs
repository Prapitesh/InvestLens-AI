import { chromium } from "playwright";
import { mkdir, stat } from "node:fs/promises";
import { join } from "node:path";
import { homedir } from "node:os";

const dest =
  process.env.INVESTLENS_MEDIA_DIR ||
  join(homedir(), "Downloads", "InvestLens-Submission");
const gallery = join(dest, "Image-Gallery");
await mkdir(gallery, { recursive: true });
const browser = await chromium.launch({ headless: true });
const context = await browser.newContext({
  viewport: { width: 1440, height: 960 },
  deviceScaleFactor: 1,
  acceptDownloads: true,
  recordVideo: { dir: dest, size: { width: 1440, height: 960 } },
});
const page = await context.newPage();
const video = page.video();
const base = process.env.INVESTLENS_FRONTEND_URL || "http://127.0.0.1:5174";
const wait = (ms) =>
  page.waitForTimeout(process.env.INVESTLENS_MEDIA_SMOKE === "true" ? 100 : ms);
const click = (name) => page.getByRole("button", { name, exact: true }).click();
const shot = async (name, selector) => {
  if (selector) {
    await page.locator(selector).scrollIntoViewIfNeeded();
    await page.locator(selector).screenshot({
      path: join(gallery, name + ".png"),
      animations: "disabled",
    });
  } else {
    await page.screenshot({
      path: join(gallery, name + ".png"),
      animations: "disabled",
    });
  }
  console.log("Captured " + name);
};
const caption = async (heading, body) => {
  await page.evaluate(
    ({ heading, body }) => {
      let el = document.getElementById("submission-caption");
      if (!el) {
        el = document.createElement("div");
        el.id = "submission-caption";
        Object.assign(el.style, {
          position: "fixed",
          bottom: "14px",
          left: "50%",
          transform: "translateX(-50%)",
          width: "min(950px,92vw)",
          background: "#102e29",
          color: "#fff",
          padding: "14px 22px",
          borderRadius: "12px",
          boxShadow: "0 3px 18px #0004",
          zIndex: "99999",
          fontFamily: "Arial,sans-serif",
          pointerEvents: "none",
        });
        const title = document.createElement("strong");
        title.style.cssText =
          "display:block;font-size:19px;margin-bottom:5px;color:#adf3d2";
        const text = document.createElement("span");
        text.style.cssText = "font-size:18px;line-height:1.35";
        el.append(title, text);
        document.body.append(el);
      }
      el.children[0].textContent = heading;
      el.children[1].textContent = body;
      el.style.visibility = "visible";
    },
    { heading, body },
  );
};
const clearCaption = async () =>
  page.evaluate(() => {
    const el = document.getElementById("submission-caption");
    if (el) el.style.visibility = "hidden";
  });
const run = async (name) => {
  await click(name);
  await page.getByRole("button", { name: /Run risk analysis/ }).click();
  await page
    .locator("#risk")
    .getByRole("heading", { name, exact: true })
    .waitFor({ timeout: 30000 });
};
try {
  await page.goto(base);
  await page.getByText("PostgreSQL connected").waitFor({ timeout: 15000 });
  await shot("01-Landing");
  await caption(
    "InvestLens — Intelligent Financial Risk Lab",
    "Financial uncertainty affects students and first-time investors. This educational app helps explore trade-offs before making decisions.",
  );
  await wait(12000);
  await page.getByRole("button", { name: /Start demo/ }).click();
  await page
    .locator("#risk h2")
    .getByText("Market crash", { exact: true })
    .waitFor({ timeout: 30000 });
  const profile = page.locator("#profile");
  await profile.scrollIntoViewIfNeeded();
  await caption(
    "01 / Financial profile",
    "A synthetic first-job profile requires no real financial data. Change income, expenses, savings, investment horizon and risk tolerance.",
  );
  await wait(6500);
  await profile.getByLabel("Monthly take-home income").fill("60000");
  await profile.getByLabel("Essential expenses").fill("30000");
  await profile.getByLabel("Emergency savings").fill("105000");
  await clearCaption();
  await shot("02-Financial-profile", "#profile");
  await caption(
    "Custom profile",
    "This example uses INR 60,000 income, INR 30,000 essential expenses and INR 10,000 monthly investment. Portfolio weights are 60% equity and 40% RD.",
  );
  await wait(10000);
  await run("Market crash");
  await clearCaption();
  await shot("03-Market-crash", "#risk");
  await caption(
    "02 / Stress testing — market crash",
    "The Java engine models a hypothetical shock and 1,000 Monte Carlo paths. See drawdown, inflation-adjusted purchasing power and the P10/P50/P90 range.",
  );
  await wait(16000);
  await run("Job loss");
  await clearCaption();
  await shot("04-Job-loss", "#risk");
  await caption(
    "Job loss — compare the consequences",
    "Three months without income reduce contributions and draw down emergency savings. These are simulated outcomes, not guaranteed forecasts.",
  );
  await wait(15000);
  await clearCaption();
  await shot("05-Portfolio-benchmarks", "#benchmark");
  await caption(
    "03 / Portfolio benchmarks",
    "Compare recommended, equal-weight, current and low-risk strategies on the same budget. Sensitivity analysis shows how assumptions affect projections.",
  );
  await wait(18000);
  const evidence = page.locator("#evidence");
  await evidence.scrollIntoViewIfNeeded();
  await evidence.getByLabel("Supported topic").selectOption("affordability");
  const received = page.waitForResponse(
    (r) =>
      r.url().endsWith("/api/ai/evidence") && r.request().method() === "POST",
  );
  await evidence.getByRole("button", { name: "Get cited explanation" }).click();
  if (!(await received).ok()) throw Error("Evidence request failed");
  await evidence.locator(".answer").waitFor();
  await clearCaption();
  await shot("06-Evidence-assistant", "#evidence");
  await caption(
    "04 / Evidence assistant",
    "Curated educational references and Java-calculated figures explain affordability, risks and limitations. No language model or paid AI API is required.",
  );
  await wait(17000);
  const h = page.locator("#historical");
  await h.scrollIntoViewIfNeeded();
  await h
    .getByLabel("Source", { exact: true })
    .fill("Synthetic demonstration data");
  await h.getByLabel("Source URL").fill("https://example.com");
  await h.getByLabel("First date").fill("2024-01-01");
  await h.getByLabel("Last date").fill("2024-02-01");
  await h
    .getByLabel("Daily returns (%)")
    .fill([-10, ...Array(19).fill(0), -12].join(","));
  await h.getByRole("button", { name: "Calculate historical risk" }).click();
  await h.getByText("Daily VaR (95%)", { exact: true }).waitFor();
  await clearCaption();
  await shot("07-Historical-risk", "#historical");
  await caption(
    "05 / Historical risk",
    "Enter an ordered return series to calculate empirical VaR, CVaR, drawdown and rolling VaR coverage. The example is synthetic and is not verified market history.",
  );
  await wait(18000);
  await page.locator("#risk").scrollIntoViewIfNeeded();
  const dl = page.waitForEvent("download");
  await click("Export risk PDF");
  await (await dl).saveAs(join(dest, "InvestLens-sample-risk-report.pdf"));
  await caption(
    "Download a report",
    "Export a PDF of the modeled scenario for offline review. Read-only summary sharing requires explicit consent and supports revocation.",
  );
  await wait(11000);
  await page.evaluate(() => window.scrollTo(0, 0));
  await caption(
    "Built for STEM",
    "Java + Spring Boot + PostgreSQL + React. Mathematical simulation, statistics and software engineering make financial risk easier to understand.",
  );
  await wait(10000);
  await clearCaption();
  await click("Sign out");
  console.log("Demo workflow completed");
  await context.close();
  const output = join(dest, "InvestLens-Demo.webm");
  await video.saveAs(output);
  console.log("Video saved:", output, (await stat(output)).size, "bytes");
  console.log("Gallery:", gallery);
} finally {
  await browser.close();
}

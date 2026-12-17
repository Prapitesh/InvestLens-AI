import { test, expect as baseExpect } from "@playwright/test";

const frontendUrl =
  process.env.INVESTLENS_FRONTEND_URL || "http://127.0.0.1:5174";
const expect = baseExpect.configure({ timeout: 15000 });

const money = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(value);
const pct = (value) => Number(value).toFixed(2) + "%";

test("human-style demo journey: five sections and independent concurrent sessions", async ({
  page,
  browser,
}, testInfo) => {
  test.setTimeout(180_000);
  const errors = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await page.goto(frontendUrl);
  await expect(page.getByText("PostgreSQL connected")).toBeVisible({
    timeout: 15000,
  });
  await page.getByRole("button", { name: /Start demo/ }).click();
  const profile = page.locator("#profile"),
    risk = page.locator("#risk"),
    benchmark = page.locator("#benchmark"),
    evidence = page.locator("#evidence"),
    historical = page.locator("#historical");
  const screenshot = async (name, section) => {
    await section.scrollIntoViewIfNeeded();
    await testInfo.attach(name, {
      body: await section.screenshot(),
      contentType: "image/png",
    });
  };
  const metric = async (section, label, value) => {
    const card = section
      .locator(".metric")
      .filter({ has: section.page().getByText(label, { exact: true }) });
    await expect(card.locator("strong")).toHaveText(value, { timeout: 15000 });
  };
  const nav = async (name, id) => {
    await page
      .locator("nav")
      .getByRole("link", { name: new RegExp(name) })
      .click();
    await expect(page).toHaveURL(new RegExp("#" + id + "$"));
  };
  await expect(
    risk.getByRole("heading", { name: "Market crash", exact: true }),
  ).toBeVisible({ timeout: 15000 });
  // Open a second real demo session without ending the first.
  const other = await browser.newContext();
  const second = await other.newPage();
  try {
    await second.goto(frontendUrl);
    await second.getByRole("button", { name: /Start demo/ }).click();
    await expect(second.locator("#risk h2")).toHaveText("Market crash", {
      timeout: 15000,
    });
    await test.step("01 Financial profile - choose preset and enter custom values", async () => {
      await nav("Financial profile", "profile");
      await profile
        .getByRole("button", { name: "First job", exact: true })
        .click();
      const values = {
        "Monthly take-home income": "60000",
        "Essential expenses": "30000",
        "Monthly EMI": "5000",
        "Monthly reserve": "5000",
        "Emergency savings": "105000",
        "Target monthly investment": "10000",
        "Horizon (months)": "60",
        "Existing portfolio value": "100000",
        "Annual inflation (%)": "6",
        RD: "40",
        DEBT: "0",
        HYBRID: "0",
        EQUITY: "60",
      };
      for (const [label, value] of Object.entries(values)) {
        await profile.getByLabel(label, { exact: true }).fill(value);
        await expect(profile.getByLabel(label, { exact: true })).toHaveValue(
          value,
        );
      }
      await profile.getByLabel("Risk tolerance").selectOption("HIGH");
      await profile.getByLabel("Early withdrawal may be necessary").check();
      await page.getByLabel("Disruption duration (months)").fill("3");
      await page.getByLabel("Emergency expense (INR)").fill("40000");
      await screenshot("01-financial-profile", profile);
    });
    let result, comparison;
    await test.step("02 Stress testing - execute each scenario and verify displayed output", async () => {
      const names = [
        ["Baseline", "BASELINE"],
        ["Market crash", "MARKET_CRASH"],
        ["Job loss", "JOB_LOSS"],
        ["Recession", "RECESSION"],
        ["Salary reduction", "SALARY_REDUCTION"],
        ["Emergency expense", "EMERGENCY_EXPENSE"],
      ];
      const results = {};
      for (const [label, key] of names) {
        await page.getByRole("button", { name: label, exact: true }).click();
        const riskResponse = page.waitForResponse(
          (r) =>
            r.url().endsWith("/api/risk/scenario") &&
            r.request().method() === "POST",
          { timeout: 30000 },
        );
        const benchmarkResponse = page.waitForResponse(
          (r) =>
            r.url().endsWith("/api/portfolio/compare") &&
            r.request().method() === "POST",
          { timeout: 30000 },
        );
        await page.getByRole("button", { name: /Run risk analysis/ }).click();
        const [rr, br] = await Promise.all([riskResponse, benchmarkResponse]);
        expect(rr.status(), label + " API status").toBe(200);
        expect(br.status(), label + " benchmark status").toBe(200);
        result = await rr.json();
        comparison = await br.json();
        results[key] = result;
        expect(result.scenario).toBe(key);
        expect(result.timeline).toHaveLength(60);
        expect(result.nominalP10).toBeLessThanOrEqual(result.nominalP50);
        expect(result.nominalP50).toBeLessThanOrEqual(result.nominalP90);
        expect(result.realFinalPortfolio).toBeCloseTo(
          result.finalPortfolio / Math.pow(1.06, 5),
          1,
        );
        await expect(
          risk.getByRole("heading", { name: label, exact: true }),
        ).toBeVisible({ timeout: 15000 });
        await metric(
          risk,
          "Stressed final value",
          money(result.finalPortfolio),
        );
        await metric(
          risk,
          "Purchasing power",
          money(result.realFinalPortfolio),
        );
        await metric(
          risk,
          "Maximum drawdown",
          pct(result.maximumDrawdownPercent),
        );
        await metric(
          risk,
          "Emergency savings left",
          money(result.remainingEmergencySavings),
        );
        await expect(
          risk.getByRole("img", {
            name: "Nominal and real portfolio trajectory",
          }),
        ).toBeVisible();
        await expect(benchmark.locator(".benchmark")).toHaveCount(4);
        const recovery =
          result.recoveryMonths != null
            ? result.recoveryMonths +
              (result.recoveryMonths === 1 ? " month" : " months")
            : result.assumptions.oneTimeMarketShockPercent > 0
              ? "Not recovered within horizon"
              : "Not applicable (no market shock)";
        await expect(
          risk
            .locator(".range-row")
            .filter({ hasText: "Recovery" })
            .locator("b"),
        ).toHaveText(recovery);
        await nav("Stress testing", "risk");
        await screenshot("02-" + key.toLowerCase(), risk);
      }
      expect(results.BASELINE.totalContributions).toBe(600000);
      expect(results.MARKET_CRASH.maximumDrawdownPercent).toBeGreaterThan(0);
      expect(results.MARKET_CRASH.finalPortfolio).toBeLessThan(
        results.BASELINE.finalPortfolio,
      );
      expect(results.JOB_LOSS.timeline[0].salary).toBe(0);
      expect(results.JOB_LOSS.timeline[0].contribution).toBe(0);
      expect(results.JOB_LOSS.remainingEmergencySavings).toBe(0);
      expect(results.JOB_LOSS.totalContributions).toBe(570000);
      expect(results.SALARY_REDUCTION.timeline[0].salary).toBe(42000);
      expect(results.RECESSION.timeline[0].salary).toBe(42000);
      expect(results.EMERGENCY_EXPENSE.remainingEmergencySavings).toBe(90000);
      // Second browser is still authenticated; logging it out cannot terminate the first.
      await second.getByRole("button", { name: "Sign out" }).click();
    });
    await test.step("03 Benchmarks - compare four cards, allocation and sensitivity", async () => {
      await nav("Benchmarks", "benchmark");
      expect(comparison.monthlyBudget).toBe(10000);
      expect(comparison.sensitivity).toHaveLength(7);
      for (const item of comparison.comparisons) {
        const title = item.strategy
          .toLowerCase()
          .replaceAll("_", " ")
          .replace(/^./, (c) => c.toUpperCase());
        const card = benchmark.locator(".benchmark").filter({
          has: benchmark
            .page()
            .getByRole("heading", { name: title, exact: true }),
        });
        await expect(card).toBeVisible();
        if (item.available) {
          await expect(card.locator("strong")).toHaveText(
            money(item.baseValue),
          );
          const allocated = Object.values(item.monthlyAllocation).reduce(
            (a, b) => a + b,
            0,
          );
          expect(allocated + item.unallocatedMonthly).toBeCloseTo(10000, 2);
        }
      }
      await expect(
        benchmark.locator("table").nth(1).locator("tbody tr"),
      ).toHaveCount(7);
      await benchmark
        .getByText("Assumptions and limitations", { exact: true })
        .click();
      await expect(
        benchmark.getByRole("table", { name: "Model assumptions" }),
      ).toBeVisible();
      await screenshot("03-benchmarks", benchmark);
      await benchmark
        .getByText("Assumptions and limitations", { exact: true })
        .click();
    });
    await test.step("04 Evidence assistant - choose topic and compare answer and citations", async () => {
      await nav("Evidence assistant", "evidence");
      await evidence
        .getByLabel("Supported topic")
        .selectOption("affordability");
      const received = page.waitForResponse(
        (r) =>
          r.url().endsWith("/api/ai/evidence") &&
          r.request().method() === "POST",
      );
      await evidence
        .getByRole("button", { name: "Get cited explanation" })
        .click();
      const rr = await received;
      expect(rr.ok()).toBeTruthy();
      const answer = await rr.json();
      expect(answer.supported).toBe(true);
      await expect(evidence.locator(".answer")).toHaveText(answer.answer);
      await expect(evidence.locator(".source")).toHaveCount(
        answer.citations.length,
      );
      for (const citation of answer.citations) {
        await expect(
          evidence.locator(".source a").filter({ hasText: citation.title }),
        ).toHaveAttribute("href", citation.url);
      }
      await expect(
        evidence.getByRole("heading", { name: "Why this result" }),
      ).toBeVisible();
      await expect(
        evidence.getByRole("heading", { name: "What could invalidate this" }),
      ).toBeVisible();
      await screenshot("04-evidence-assistant", evidence);
    });
    await test.step("05 Historical risk - enter dated series, verify VaR and drawdown", async () => {
      await nav("Historical risk", "historical");
      await historical
        .getByLabel("Source", { exact: true })
        .fill("Synthetic QA data - not actual NSE returns");
      await historical.getByLabel("Source URL").fill("https://example.com");
      await historical.getByLabel("First date").fill("2024-01-01");
      await historical.getByLabel("Last date").fill("2024-02-01");
      await historical
        .getByLabel("Daily returns (%)")
        .fill([-10, ...Array(19).fill(0), -12].join(","));
      const received = page.waitForResponse(
        (r) =>
          r.url().endsWith("/api/risk/historical") &&
          r.request().method() === "POST",
      );
      await historical
        .getByRole("button", { name: "Calculate historical risk" })
        .click();
      const rr = await received;
      expect(rr.ok()).toBeTruthy();
      const data = await rr.json();
      expect(data.observations).toBe(21);
      expect(data.varExceedances).toBe(1);
      expect(data.backtestDays).toBe(1);
      await expect(
        historical.getByText(
          "Rolling VaR coverage: 1 exceedance over 1 observation (100.00%).",
          { exact: true },
        ),
      ).toBeVisible();
      await metric(historical, "Daily VaR (95%)", "10.00%");
      await metric(historical, "Daily CVaR (95%)", "11.00%");
      await metric(historical, "Max drawdown", "20.80%");
      await metric(historical, "Cumulative return", "-20.80%");
      await expect(historical.getByText(/UNVERIFIED/)).toBeVisible();
      await screenshot("05-historical-risk", historical);
    });
    await expect(page.getByRole("alert")).toHaveCount(0);
    await page.getByRole("button", { name: "Sign out" }).click();
    await expect(
      page.getByRole("button", { name: /Start demo/ }),
    ).toBeVisible();
    expect(errors).toEqual([]);
  } finally {
    await other.close();
  }
});

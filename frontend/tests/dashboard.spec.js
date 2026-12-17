import { test, expect as baseExpect } from "@playwright/test";
import { readFile } from "node:fs/promises";

// Explicit URL also works in an already-open UI runner without a loaded baseURL.
const frontendUrl =
  process.env.INVESTLENS_FRONTEND_URL || "http://127.0.0.1:5174";
const expect = baseExpect.configure({ timeout: 15000 });

test("landing page and connected backend", async ({ page }) => {
  await page.goto(frontendUrl);
  await expect(page.getByText("PostgreSQL connected")).toBeVisible();
  await expect(page.getByRole("button", { name: /Start demo/ })).toBeVisible();
  await expect(
    page.getByRole("button", { name: "Sign in", exact: true }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(
    page.getByRole("button", { name: "Register", exact: true }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Use existing account" }).click();
  await expect(
    page.getByRole("button", { name: "Sign in", exact: true }),
  ).toBeVisible();
});

// Each synthetic demo has its own session and share ownership.
test("demo financial profile, all scenarios, evidence, PDF, sharing and mobile", async ({
  page,
  browser,
}) => {
  test.setTimeout(120_000);
  const errors = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto(frontendUrl);
  await expect(page.getByText("PostgreSQL connected")).toBeVisible();
  await page.getByRole("button", { name: /Start demo/ }).click();
  const profile = page.locator("#profile");
  const risk = page.locator("#risk");
  const benchmark = page.locator("#benchmark");
  const evidence = page.locator("#evidence");
  const historical = page.locator("#historical");
  const run = async (name) => {
    await page.getByRole("button", { name, exact: true }).click();
    await page.getByRole("button", { name: /Run risk analysis/ }).click();
    await expect(
      risk.getByRole("heading", { name, exact: true }),
    ).toBeVisible();
    await expect(benchmark.locator(".benchmark")).toHaveCount(4);
  };
  await test.step("Demo loads market crash, benchmarks and evidence", async () => {
    await expect(
      risk.getByRole("heading", { name: "Market crash", exact: true }),
    ).toBeVisible();
    await expect(
      risk.getByRole("img", { name: "Nominal and real portfolio trajectory" }),
    ).toBeVisible();
    await expect(benchmark.locator(".benchmark")).toHaveCount(4);
    await expect(evidence.locator(".source").first()).toBeVisible();
  });
  await test.step("Four financial presets and custom profile", async () => {
    for (const [label, salary] of [
      ["Student", "18000"],
      ["Family", "100000"],
      ["Near retirement", "85000"],
      ["First job", "50000"],
    ]) {
      await profile.getByRole("button", { name: label, exact: true }).click();
      await expect(profile.getByLabel("Monthly take-home income")).toHaveValue(
        salary,
      );
    }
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
    };
    for (const [label, value] of Object.entries(values)) {
      await profile.getByLabel(label, { exact: true }).fill(value);
      await expect(profile.getByLabel(label, { exact: true })).toHaveValue(
        value,
      );
    }
    await profile.getByLabel("Risk tolerance").selectOption("HIGH");
    await profile.getByLabel("Early withdrawal may be necessary").check();
  });
  await test.step("Invalid weight validation", async () => {
    await profile.getByLabel("RD", { exact: true }).fill("30");
    await page.getByRole("button", { name: /Run risk analysis/ }).click();
    await expect(page.getByRole("alert")).toContainText("total 100%");
    await profile.getByLabel("RD", { exact: true }).fill("40");
    await profile.getByLabel("EQUITY", { exact: true }).fill("60");
  });
  await test.step("All six risk scenarios and stale result warning", async () => {
    await run("Market crash");
    await profile.getByLabel("Monthly take-home income").fill("65000");
    await expect(
      page.getByText("Inputs changed.", { exact: false }),
    ).toBeVisible();
    for (const name of [
      "Job loss",
      "Recession",
      "Salary reduction",
      "Emergency expense",
      "Baseline",
    ])
      await run(name);
    await expect(
      benchmark.getByRole("heading", { name: "Sensitivity analysis" }),
    ).toBeVisible();
  });
  await test.step("Cited explanation and historical input validation", async () => {
    await evidence.getByLabel("Supported topic").selectOption("affordability");
    const response = page.waitForResponse(
      (r) =>
        r.url().includes("/api/ai/evidence") && r.request().method() === "POST",
    );
    await evidence
      .getByRole("button", { name: "Get cited explanation" })
      .click();
    expect((await response).ok()).toBeTruthy();
    await expect(evidence.locator(".answer")).toBeVisible();
    await historical
      .getByRole("button", { name: "Calculate historical risk" })
      .click();
    await expect(
      historical.getByText("Enter at least 20 valid daily returns."),
    ).toBeVisible();
    await historical
      .getByLabel("Source", { exact: true })
      .fill("Synthetic QA series");
    await historical.getByLabel("Source URL").fill("https://example.com");
    await historical.getByLabel("First date").fill("2024-01-01");
    await historical.getByLabel("Last date").fill("2024-02-01");
    await historical
      .getByLabel("Daily returns (%)")
      .fill([-10, ...Array(19).fill(0), -12].join(","));
    await historical
      .getByRole("button", { name: "Calculate historical risk" })
      .click();
    await expect(
      historical.getByText("Daily VaR (95%)", { exact: true }),
    ).toBeVisible();
    await expect(historical.getByText(/UNVERIFIED/)).toBeVisible();
  });
  await test.step("Download a genuine PDF", async () => {
    const downloaded = page.waitForEvent("download");
    await risk.getByRole("button", { name: "Export risk PDF" }).click();
    const download = await downloaded;
    expect(download.suggestedFilename()).toBe("investlens-risk-report.pdf");
    const bytes = await readFile(await download.path());
    expect(bytes.subarray(0, 4).toString()).toBe("%PDF");
  });
  await test.step("Share consent, anonymous read-only view and revoke", async () => {
    page.once("dialog", (dialog) => dialog.dismiss());
    await risk.getByRole("button", { name: "Create read-only link" }).click();
    await expect(risk.getByRole("button", { name: "Revoke" })).toHaveCount(0);
    page.once("dialog", (dialog) => dialog.accept());
    await risk.getByRole("button", { name: "Create read-only link" }).click();
    await expect(risk.getByRole("button", { name: "Revoke" })).toBeVisible();
    const url = await risk.locator(".notice a").getAttribute("href");
    const context = await browser.newContext();
    try {
      const shared = await context.newPage();
      await shared.goto(url);
      await expect(
        shared.getByRole("heading", { name: "Shared scenario" }),
      ).toBeVisible();
      await expect(
        shared.getByRole("heading", { name: "Baseline", exact: true }),
      ).toBeVisible();
      await expect(shared.locator("input")).toHaveCount(0);
      await risk.getByRole("button", { name: "Revoke" }).click();
      await expect(risk.getByRole("button", { name: "Revoke" })).toHaveCount(0);
      await shared.reload();
      await expect(shared.locator(".error")).toBeVisible();
    } finally {
      await context.close();
    }
  });
  await test.step("Mobile and sign out", async () => {
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(
      risk.getByRole("heading", { name: "Baseline", exact: true }),
    ).toBeVisible();
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth + 2,
      ),
    ).toBeTruthy();
    await page.getByRole("button", { name: "Sign out" }).click();
    await expect(
      page.getByRole("button", { name: /Start demo/ }),
    ).toBeVisible();
  });
  expect(errors).toEqual([]);
});

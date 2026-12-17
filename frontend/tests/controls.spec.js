import { test, expect as baseExpect } from "@playwright/test";
import { randomUUID } from "node:crypto";

const frontendUrl =
  process.env.INVESTLENS_FRONTEND_URL || "http://127.0.0.1:5174";
const expect = baseExpect.configure({ timeout: 15000 });

test("authentication rejection and recovery through the real UI", async ({
  page,
}) => {
  await page.goto(frontendUrl);
  await expect(page.getByText("PostgreSQL connected")).toBeVisible();
  const username = page.getByLabel("Username");
  const password = page.getByLabel("Password");
  await username.fill("missing_" + randomUUID().slice(0, 8));
  await password.fill("synthetic-test-password");
  const login = page.waitForResponse(
    (r) =>
      r.url().endsWith("/api/auth/login") && r.request().method() === "POST",
  );
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  expect((await login).status()).toBe(401);
  await expect(page.getByRole("alert")).toBeVisible();
  await page
    .getByRole("button", { name: "Create account", exact: true })
    .click();
  await username.fill("demo_investlens");
  const registration = page.waitForResponse(
    (r) =>
      r.url().endsWith("/api/auth/register") && r.request().method() === "POST",
  );
  await page.getByRole("button", { name: "Register", exact: true }).click();
  expect((await registration).status()).toBe(409);
  await expect(page.getByRole("alert")).toBeVisible();
  await page.getByRole("button", { name: "Use existing account" }).click();
  await expect(
    page.getByRole("button", { name: "Sign in", exact: true }),
  ).toBeVisible();
});

test("remaining UI controls, input bounds, cited evidence, clipboard and adaptive layouts", async ({
  page,
  context,
}) => {
  test.setTimeout(180_000);
  const errors = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await context.grantPermissions(["clipboard-read", "clipboard-write"], {
    origin: new URL(frontendUrl).origin,
  });
  await page.goto(frontendUrl);
  await page.getByRole("button", { name: /Start demo/ }).click();
  const profile = page.locator("#profile"),
    risk = page.locator("#risk"),
    benchmark = page.locator("#benchmark"),
    evidence = page.locator("#evidence");
  await expect(
    risk.getByRole("heading", { name: "Market crash", exact: true }),
  ).toBeVisible();
  const run = page.getByRole("button", { name: /Run risk analysis/ });
  await test.step("Sidebar navigation and expandable details", async () => {
    for (const [text, id] of [
      ["Financial profile", "profile"],
      ["Stress testing", "risk"],
      ["Benchmarks", "benchmark"],
      ["Evidence assistant", "evidence"],
      ["Historical risk", "historical"],
    ]) {
      await page
        .locator("nav")
        .getByRole("link", { name: new RegExp(text) })
        .click();
      await expect(page).toHaveURL(new RegExp("#" + id + "$"));
      await expect(page.locator("#" + id)).toBeInViewport();
    }
    for (const section of [risk, benchmark]) {
      await section.locator("summary").click();
      await expect(
        section.getByRole("table", {
          name: "Model assumptions",
          includeHidden: true,
        }),
      ).toBeVisible();
      await section.locator("summary").click();
      await expect(
        section.getByRole("table", {
          name: "Model assumptions",
          includeHidden: true,
        }),
      ).toBeHidden();
    }
    await profile.locator("summary").click();
    await expect(profile.getByLabel("RD", { exact: true })).toBeHidden();
    await profile.locator("summary").click();
    await expect(profile.getByLabel("RD", { exact: true })).toBeVisible();
  });
  await test.step("Native validation and editable controls", async () => {
    const checks = [
      ["Monthly take-home income", "-1", "rangeUnderflow"],
      ["Essential expenses", "", "valueMissing"],
      ["Monthly EMI", "100000001", "rangeOverflow"],
      ["Monthly reserve", "0.001", "stepMismatch"],
      ["Emergency savings", "-1", "rangeUnderflow"],
      ["Target monthly investment", "", "valueMissing"],
      ["Horizon (months)", "0", "rangeUnderflow"],
      ["Existing portfolio value", "1000000001", "rangeOverflow"],
      ["Annual inflation (%)", "31", "rangeOverflow"],
      ["Disruption duration (months)", "25", "rangeOverflow"],
      ["Emergency expense (INR)", "-1", "rangeUnderflow"],
      ["RD", "101", "rangeOverflow"],
    ];
    for (const [label, value, flag] of checks) {
      const field = page.getByLabel(label, { exact: true }),
        previous = await field.inputValue();
      await field.fill(value);
      expect(
        await field.evaluate((el, key) => el.validity[key], flag),
        label,
      ).toBeTruthy();
      await run.click();
      expect(
        await field.evaluate((el) => el.validity.valid),
        label,
      ).toBeFalsy();
      await field.fill(previous);
    }
    await profile.getByLabel("Monthly take-home income").fill("0");
    expect(
      await profile
        .getByLabel("Monthly take-home income")
        .evaluate((el) => el.validity.valid),
    ).toBeTruthy();
    await profile.getByLabel("Monthly take-home income").fill("50000.25");
    for (const level of ["LOW", "MEDIUM", "HIGH"]) {
      await profile.getByLabel("Risk tolerance").selectOption(level);
      await expect(profile.getByLabel("Risk tolerance")).toHaveValue(level);
    }
    const early = profile.getByLabel("Early withdrawal may be necessary");
    await early.uncheck();
    await expect(early).not.toBeChecked();
    await early.check();
    await profile.getByLabel("DEBT", { exact: true }).fill("20");
    await profile.getByLabel("HYBRID", { exact: true }).fill("20");
    await profile.getByLabel("RD", { exact: true }).fill("30");
    await profile.getByLabel("EQUITY", { exact: true }).fill("30");
    await page.getByLabel("Disruption duration (months)").fill("2");
    await page.getByLabel("Emergency expense (INR)").fill("10000");
    const response = page.waitForResponse(
      (r) =>
        r.url().endsWith("/api/risk/scenario") &&
        r.request().method() === "POST",
    );
    await run.click();
    const r = await response;
    expect(r.ok()).toBeTruthy();
    const input = r.request().postDataJSON();
    expect(input.profile.salary).toBe(50000.25);
    expect(input.currentWeights).toEqual({
      rd: 30,
      debt: 20,
      hybrid: 20,
      equity: 30,
    });
    expect(input.disruptionMonths).toBe(2);
    expect(input.emergencyExpense).toBe(10000);
    await expect(
      risk.getByRole("heading", { name: "Market crash", exact: true }),
    ).toBeVisible();
    await expect(benchmark.locator(".benchmark")).toHaveCount(4);
  });
  await test.step("All six evidence topics without a model server", async () => {
    for (const topic of [
      "sip versus rd",
      "risk",
      "affordability",
      "withdrawal",
      "fees",
      "why this result",
    ]) {
      await evidence.getByLabel("Supported topic").selectOption(topic);
      const response = page.waitForResponse(
        (r) =>
          r.url().endsWith("/api/ai/evidence") &&
          r.request().method() === "POST",
      );
      await evidence
        .getByRole("button", { name: "Get cited explanation" })
        .click();
      const r = await response;
      expect(r.ok()).toBeTruthy();
      const data = await r.json();
      expect(data.supported).toBe(true);
      expect(data.citations.length).toBeGreaterThan(0);
      await expect(evidence.locator(".answer")).toHaveText(data.answer);
    }
    await expect(
      evidence.getByRole("button", { name: "Get cited explanation" }),
    ).toBeEnabled();
  });
  await test.step("Clipboard action and share cleanup", async () => {
    page.once("dialog", (d) => d.accept());
    await risk.getByRole("button", { name: "Create read-only link" }).click();
    const revoke = risk.getByRole("button", { name: "Revoke", exact: true });
    await expect(revoke).toBeVisible();
    try {
      const link = await risk.locator(".notice a").getAttribute("href");
      await risk.getByRole("button", { name: "Copy", exact: true }).click();
      await expect
        .poll(() => page.evaluate(() => navigator.clipboard.readText()))
        .toBe(link);
      await expect(
        risk.getByRole("button", { name: "Create read-only link" }),
      ).toBeDisabled();
      await profile
        .getByRole("button", { name: "Family", exact: true })
        .click();
      await expect(revoke).toBeVisible();
      await expect(risk.locator(".notice a")).toHaveAttribute("href", link);
      await run.click();
      await expect(
        risk.getByRole("heading", { name: "Market crash", exact: true }),
      ).toBeVisible();
      await expect(risk.locator(".notice a")).toHaveAttribute("href", link);
    } finally {
      await revoke.click();
      await expect(revoke).toHaveCount(0);
    }
  });
  await test.step("Desktop, tablet and mobile widths; repeat demo and sign out", async () => {
    for (const width of [1440, 1024, 768, 390, 320]) {
      await page.setViewportSize({ width, height: 900 });
      expect(
        await page.evaluate(
          () => document.documentElement.scrollWidth <= innerWidth + 2,
        ),
        "width " + width,
      ).toBeTruthy();
    }
    await page.setViewportSize({ width: 1440, height: 1000 });
    await page.getByRole("button", { name: "Run first-job demo" }).click();
    await expect(
      risk.getByRole("heading", { name: "Market crash", exact: true }),
    ).toBeVisible();
    await expect(profile.getByLabel("Monthly take-home income")).toHaveValue(
      "50000",
    );
    await expect(page.getByLabel("Disruption duration (months)")).toHaveValue(
      "3",
    );
    await expect(page.getByLabel("Emergency expense (INR)")).toHaveValue(
      "40000",
    );
    await expect(profile.getByLabel("Annual inflation (%)")).toHaveValue("6");
    await expect(
      page.getByText("Inputs changed.", { exact: false }),
    ).toHaveCount(0);
    await page.getByRole("button", { name: "Sign out" }).click();
    await expect(
      page.getByRole("button", { name: /Start demo/ }),
    ).toBeVisible();
  });
  expect(errors).toEqual([]);
});

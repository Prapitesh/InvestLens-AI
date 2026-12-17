import { test, expect } from "@playwright/test";
import { randomUUID } from "node:crypto";

const url = process.env.INVESTLENS_FRONTEND_URL || "http://127.0.0.1:5174";
const sessionKey = "investlens.tab.v1.session";

async function savedSession(page) {
  await expect
    .poll(() =>
      page.evaluate((key) => Boolean(sessionStorage.getItem(key)), sessionKey),
    )
    .toBe(true);
  return page.evaluate(
    (key) => JSON.parse(sessionStorage.getItem(key)),
    sessionKey,
  );
}
async function assertCleared(page, token) {
  await expect(page.getByRole("button", { name: /Start demo/ })).toBeVisible();
  await expect
    .poll(() =>
      page.evaluate(
        () =>
          Object.keys(sessionStorage).filter((k) =>
            k.startsWith("investlens.tab.v1."),
          ).length,
      ),
    )
    .toBe(0);
  if (token) {
    const response = await page.request.get(url + "/api/auth/me", {
      headers: { Authorization: "Bearer " + token },
    });
    expect(response.status()).toBe(401);
  }
  await page.reload();
  await expect(page.getByRole("button", { name: /Start demo/ })).toBeVisible();
}

test("demo refresh restores authentication, inputs, analysis, historical data, evidence and share", async ({
  page,
}) => {
  await page.goto(url);
  await page.getByRole("button", { name: /Start demo/ }).click();
  const risk = page.locator("#risk");
  await expect(
    risk.getByRole("heading", { name: "Market crash", exact: true }),
  ).toBeVisible();
  const session = await savedSession(page);
  await page.getByLabel("Monthly take-home income").fill("68000");
  await page.getByRole("button", { name: "Job loss", exact: true }).click();
  await page.getByRole("button", { name: /Run risk analysis/ }).click();
  await expect(
    risk.getByRole("heading", { name: "Job loss", exact: true }),
  ).toBeVisible();
  const value = await risk
    .locator(".metric")
    .first()
    .locator("strong")
    .innerText();
  const historical = page.locator("#historical");
  await historical
    .getByLabel("Source", { exact: true })
    .fill("Synthetic refresh example");
  await historical.getByLabel("Source URL").fill("https://example.com");
  await historical.getByLabel("First date").fill("2024-01-01");
  await historical.getByLabel("Last date").fill("2024-02-01");
  await historical
    .getByLabel("Daily returns (%)")
    .fill([-10, ...Array(19).fill(0), -12].join(","));
  await historical
    .getByRole("button", { name: "Calculate historical risk" })
    .click();
  await expect(historical.getByText("10.00%", { exact: true })).toBeVisible();
  const evidence = page.locator("#evidence");
  await evidence.getByLabel("Supported topic").selectOption("fees");
  await evidence.getByRole("button", { name: "Get cited explanation" }).click();
  await expect(
    evidence.getByRole("button", { name: "Get cited explanation" }),
  ).toBeEnabled();
  const answer = await evidence.locator(".answer").innerText();
  page.once("dialog", (dialog) => dialog.accept());
  await risk.getByRole("button", { name: "Create read-only link" }).click();
  await expect(risk.getByRole("button", { name: "Revoke" })).toBeVisible();
  const share = await risk.locator(".notice a").getAttribute("href");
  await page.reload();
  await expect(page.getByText("Signed in: demo_investlens")).toBeVisible();
  expect((await savedSession(page)).token).toBe(session.token);
  await expect(page.getByLabel("Monthly take-home income")).toHaveValue(
    "68000",
  );
  await expect(
    risk.getByRole("heading", { name: "Job loss", exact: true }),
  ).toBeVisible();
  await expect(risk.locator(".metric").first().locator("strong")).toHaveText(
    value,
  );
  await expect(historical.getByLabel("Source", { exact: true })).toHaveValue(
    "Synthetic refresh example",
  );
  await expect(historical.getByText("10.00%", { exact: true })).toBeVisible();
  await expect(evidence.getByLabel("Supported topic")).toHaveValue("fees");
  await expect(evidence.locator(".answer")).toHaveText(answer);
  await expect(risk.locator(".notice a")).toHaveAttribute("href", share);
  await risk.getByRole("button", { name: "Revoke" }).click();
  await expect(risk.getByRole("button", { name: "Revoke" })).toHaveCount(0);
  await page.getByRole("button", { name: "Sign out" }).click();
  await assertCleared(page, session.token);
});

test("registered account login persists across refresh; logout revokes token and clears private data", async ({
  page,
}) => {
  const username = "qa_refresh_" + randomUUID().slice(0, 12);
  const password = "Synthetic-test-" + randomUUID();
  await page.goto(url);
  await page
    .getByRole("button", { name: "Create account", exact: true })
    .click();
  await page.getByLabel("Username").fill(username);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Register", exact: true }).click();
  await expect(page.getByText("Signed in: " + username)).toBeVisible();
  const registered = await savedSession(page);
  await page.getByRole("button", { name: "Sign out" }).click();
  await assertCleared(page, registered.token);
  await page.getByLabel("Username").fill(username);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  await expect(page.getByText("Signed in: " + username)).toBeVisible();
  const session = await savedSession(page);
  await page.getByLabel("Monthly take-home income").fill("75000");
  await page.reload();
  await expect(page.getByText("Signed in: " + username)).toBeVisible();
  await expect(page.getByLabel("Monthly take-home income")).toHaveValue(
    "75000",
  );
  expect((await savedSession(page)).token).toBe(session.token);
  expect(
    await page.evaluate(
      (secret) => JSON.stringify(sessionStorage).includes(secret),
      password,
    ),
  ).toBe(false);
  await page.getByRole("button", { name: "Sign out" }).click();
  await assertCleared(page, session.token);
  await page.getByRole("button", { name: /Start demo/ }).click();
  await expect(page.getByLabel("Monthly take-home income")).toHaveValue(
    "50000",
  );
  await page.getByRole("button", { name: "Sign out" }).click();
  await assertCleared(page);
});

test("temporary verification failure permits retry; revoked and expired sessions do not restore", async ({
  page,
}) => {
  await page.goto(url);
  await page.getByRole("button", { name: /Start demo/ }).click();
  await expect(page.locator("#risk h2")).toHaveText("Market crash");
  const session = await savedSession(page);
  await page.route("**/api/auth/me", (route) => route.abort());
  await page.reload();
  await expect(
    page.getByRole("heading", { name: "Session verification unavailable" }),
  ).toBeVisible();
  expect((await savedSession(page)).token).toBe(session.token);
  await page.unroute("**/api/auth/me");
  await page.getByRole("button", { name: "Retry session" }).click();
  await expect(page.locator("#risk h2")).toHaveText("Market crash");
  const revoked = await page.request.post(url + "/api/auth/logout", {
    headers: { Authorization: "Bearer " + session.token },
  });
  expect(revoked.status()).toBe(204);
  await page.reload();
  await expect(page.getByRole("alert")).toContainText(
    "expired or been revoked",
  );
  await assertCleared(page, session.token);
  await page.getByRole("button", { name: /Start demo/ }).click();
  await expect(page.locator("#risk h2")).toHaveText("Market crash");
  const expiring = await savedSession(page);
  await page.evaluate((key) => {
    const saved = JSON.parse(sessionStorage.getItem(key));
    saved.expiresAt = new Date(Date.now() - 1000).toISOString();
    sessionStorage.setItem(key, JSON.stringify(saved));
  }, sessionKey);
  await page.reload();
  await assertCleared(page);
  await page.request.post(url + "/api/auth/logout", {
    headers: { Authorization: "Bearer " + expiring.token },
  });
});

test("a revoked active session clears private workspace on the next protected action", async ({
  page,
}) => {
  await page.goto(url);
  await page.getByRole("button", { name: /Start demo/ }).click();
  await expect(page.locator("#risk h2")).toHaveText("Market crash");
  const session = await savedSession(page);
  const revoke = await page.request.post(url + "/api/auth/logout", {
    headers: { Authorization: "Bearer " + session.token },
  });
  expect(revoke.status()).toBe(204);
  await page.getByRole("button", { name: "Export risk PDF" }).click();
  await expect(page.getByRole("alert")).toContainText(
    "expired or been revoked",
  );
  await assertCleared(page, session.token);
});

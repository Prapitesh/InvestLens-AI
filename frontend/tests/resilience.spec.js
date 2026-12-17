import { test, expect } from "@playwright/test";

test("compound resilience boundaries, heatmap, refresh and logout", async ({
  page,
}) => {
  await page.goto("/");
  await page.getByRole("button", { name: /Start demo/ }).click();
  await expect(page.locator("#risk h2")).toHaveText("Market crash");
  await page.getByRole("link", { name: /Resilience boundary/ }).click();
  const section = page.locator("#resilience");
  await section
    .getByRole("button", { name: "Calculate resilience boundary" })
    .click();
  await expect(
    section.getByText("Essential obligations become unfunded.", {
      exact: false,
    }),
  ).toBeVisible();
  const metric = (label) =>
    section
      .locator(".metric")
      .filter({ has: page.getByText(label, { exact: true }) })
      .locator("strong");
  await expect(metric("Unfunded essentials")).toHaveText("₹1,25,000.00");
  await expect(metric("Maximum covered duration")).toHaveText("2 months");
  await expect(metric("Maximum income loss")).toHaveText("58.33%");
  await expect(metric("Alternative monthly living-cost cut")).toHaveText(
    "₹20,833.34",
  );
  await expect(
    section
      .getByRole("table", { name: "Resilience heatmap" })
      .locator("tbody td"),
  ).toHaveCount(35);
  await page.setViewportSize({ width: 320, height: 850 });
  expect(
    await page.evaluate(() => document.documentElement.scrollWidth),
  ).toBeLessThanOrEqual(321);
  await page.reload();
  await expect(metric("Unfunded essentials")).toHaveText("₹1,25,000.00");
  await section.getByLabel("Crisis duration (months)").fill("3");
  await expect(
    section.getByText("Inputs changed.", { exact: false }),
  ).toBeVisible();
  await section
    .getByRole("button", { name: "Calculate resilience boundary" })
    .click();
  await expect(metric("Unfunded essentials")).toHaveText("₹27,500.00");
  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page.getByRole("button", { name: /Start demo/ })).toBeVisible();
  expect(
    await page.evaluate(() =>
      sessionStorage.getItem("investlens.tab.v1.resilience"),
    ),
  ).toBeNull();
});

/* eslint-disable @typescript-eslint/no-require-imports -- Local browser regression. */
const assert = require("node:assert/strict");
const { chromium, expect } = require("@playwright/test");

const sample = {
  sportSpaceId: "a0000000-0000-4000-8000-000000000001",
  spaceName: "Cancha QA",
  venueName: "Complejo QA",
  venueAddress: "Piura",
  sportCode: "FOOTBALL",
  formatCode: "FOOTBALL_7",
  skillLevel: "ALL_LEVELS",
  maxPlayers: 14,
  minPlayers: 5,
  availablePlayers: 12,
  occupiedPlayers: 2,
  organizerCounts: true,
  currency: "PEN",
  visibility: "PUBLIC",
  status: "PUBLISHED",
  startsAt: "2099-12-08T23:00:00Z",
  endsAt: "2099-12-09T00:00:00Z",
  cancellationPolicy: "Datos de prueba",
  managedByCurrentUser: false,
  participantPreview: [],
  organizerDisplayName: null,
  organizerAvatarUrl: null,
  surfaceName: null,
  amenityNames: [],
};
const matches = [
  {
    ...sample,
    id: "first",
    publicSlug: "economico",
    title: "Partido económico",
    priceMinor: 900,
  },
  {
    ...sample,
    id: "second",
    publicSlug: "noche",
    title: "Partido noche",
    priceMinor: 1800,
  },
];

async function main() {
  const base = process.env.MOBILE_BASE_URL || "http://127.0.0.1:3002";
  assert.ok(["127.0.0.1", "localhost"].includes(new URL(base).hostname));
  const browser = await chromium.launch({ headless: true });
  try {
    for (const width of [320, 393, 1280]) {
      const page = await browser.newPage({ viewport: { width, height: 760 } });
      await page.route("**/*", (route) => {
        const url = new URL(route.request().url());
        if (!["127.0.0.1", "localhost"].includes(url.hostname))
          return route.abort();
        if (url.pathname.startsWith("/api/v1/"))
          return route.fulfill({
            json: url.pathname === "/api/v1/matches" ? matches : [],
          });
        return route.continue();
      });
      await page.goto(base + "/partidos");
      await expect(
        page.getByText("Partido económico", { exact: true }),
      ).toBeVisible();
      await expect(
        page.getByText("Partido noche", { exact: true }),
      ).toBeVisible();
      const button = page.getByRole("button", { name: "Filtros", exact: true });
      await expect(button).toBeVisible();
      assert.ok((await button.boundingBox()).height >= 44);
      await expect(page.getByLabel("Precio máximo")).not.toBeVisible();
      await button.click();
      const dialog = page.getByRole("dialog", { name: "Filtros de partidos" });
      await dialog.getByLabel("Precio máximo").selectOption("10");
      await dialog.getByRole("button", { name: "Ver resultados" }).click();
      await expect(dialog).not.toBeVisible();
      const active = page.getByRole("button", {
        name: "Filtros (1)",
        exact: true,
      });
      await expect(active).toBeFocused();
      await expect(
        page.getByText("Partido noche", { exact: true }),
      ).toHaveCount(0);
      await expect(page.getByText("1 partido", { exact: true })).toBeVisible();
      await active.click();
      await dialog
        .getByRole("button", { name: "Limpiar", exact: true })
        .click();
      await page.keyboard.press("Escape");
      await expect(button).toBeFocused();
      await expect(
        page.getByText("Partido noche", { exact: true }),
      ).toBeVisible();
      assert.equal(
        await page.evaluate(
          () => document.documentElement.scrollWidth > innerWidth + 1,
        ),
        false,
      );
      console.log(
        `${width}px: results first, price filter, count, reset and focus passed`,
      );
      await page.close();
    }
  } finally {
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});

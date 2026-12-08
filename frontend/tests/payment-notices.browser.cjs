/* eslint-disable @typescript-eslint/no-require-imports -- browser regression using synthetic identities */
const assert = require("node:assert/strict");
const { chromium, expect } = require("@playwright/test");

async function main() {
  const base = process.env.A11Y_BASE_URL || "http://localhost:3002";
  assert.ok(["localhost", "127.0.0.1"].includes(new URL(base).hostname));
  const browser = await chromium.launch({ headless: true, channel: "chrome" });
  try {
    for (const width of [320, 393, 1280]) {
      const context = await browser.newContext({
        viewport: { width, height: 820 },
      });
      let signedIn = false;
      await context.route("**/*", (route) => {
        const url = new URL(route.request().url());
        if (!["localhost", "127.0.0.1"].includes(url.hostname))
          return route.abort();
        if (!url.pathname.startsWith("/api/v1/")) return route.continue();
        return handleApi(route, url);
      });
      let read = false;
      let unavailable = false;
      let puts = 0;
      const id = "b4e79cf0-35bc-4a06-ab9b-af896765def1";
      let uploaded = false;
      const proofId = "47cf62bf-29a8-49cb-96b6-c5eb85cd419c";
      const revisionId = "5290e033-59cb-4004-96c3-cc756573ac98";
      const matchId = "29fd1d81-290f-4cdc-afc3-c1736895484d";
      const targetId = "166c4f4e-5895-428d-b68c-b3293f86b5f0";
      function handleApi(route, url) {
        const path = url.pathname.replace("/api/v1", "");
        if (!signedIn) {
          assert.ok(
            !path.startsWith("/me/payment-notices"),
            "No refresh for guests",
          );
        }
        if (path === `/me/payment-notices/${id}/read`) {
          assert.equal(route.request().method(), "PUT");
          assert.equal(
            route.request().headers().authorization,
            "Bearer local-qa",
          );
          puts++;
          read = true;
          return route.fulfill({ status: 204 });
        }
        const proof = {
          id: proofId,
          targetType: "RESERVATION",
          targetId,
          payerName: "Jugador QA",
          amountMinor: 2500,
          currency: "PEN",
          method: "YAPE",
          plan: "DEPOSIT",
          status: "CORRECTION_REQUIRED",
          holderName: "Receptor QA",
          phone: "999999999",
          reviewNote: "Muestra la operación completa.",
          reference: "PRUEBA",
          createdAt: new Date().toISOString(),
          reviewExpiresAt: new Date(Date.now() + 3600000).toISOString(),
          hasImage: true,
          ownPayment: true,
          canReview: false,
          observationCount: 3,
          canCorrect: !uploaded,
        };
        const revision = {
          ...proof,
          id: revisionId,
          status: "PENDING_REVIEW",
          reviewNote: null,
          canCorrect: false,
        };
        if (path === "/external-payments/capabilities")
          return route.fulfill({ json: { enabled: true } });
        if (path === "/external-payments") {
          assert.equal(url.searchParams.get("targetId"), targetId);
          return route.fulfill({
            json: uploaded ? [proof, revision] : [proof],
          });
        }
        if (path === `/external-payments/${proofId}/correction`) {
          assert.equal(route.request().method(), "POST");
          assert.ok(route.request().headers()["idempotency-key"]);
          assert.match(route.request().postData(), /name="file"/);
          uploaded = true;
          return route.fulfill({ json: revision });
        }
        if (path === "/me/payment-notices") {
          if (unavailable) return route.fulfill({ status: 503, json: {} });
          return route.fulfill({
            json: {
              unread: read ? 0 : 1,
              items: [
                {
                  id,
                  targetId,
                  proofId,
                  observationCount: 3,
                  targetType: "RESERVATION",
                  action: "CORRECTION_REQUIRED",
                  read,
                  occurredAt: "2026-12-07T14:00:00Z",
                },
                {
                  id: "b4e79cf0-35bc-4a06-ab9b-af896765def2",
                  targetId,
                  proofId: matchId,
                  targetType: "MATCH",
                  action: "PROOF_SUBMITTED",
                  read: true,
                  occurredAt: "2026-12-07T13:00:00Z",
                },
              ],
            },
          });
        }
        if (path === "/venues/districts") {
          return route.fulfill({ json: ["Veintiséis de Octubre", "Piura"] });
        }
        if (path === "/venues")
          return route.fulfill({ json: { items: [], total: 0 } });
        return route.fulfill({ json: [] });
      }
      const page = await context.newPage();
      await page.goto(base + "/canchas");
      await expect(
        page
          .getByRole("button", { name: "Iniciar sesión", exact: true })
          .first(),
      ).toBeVisible();
      await expect(
        page.getByRole("button", { name: /Avisos de pagos/ }),
      ).toHaveCount(0);
      signedIn = true;
      await context.addInitScript(
        (key) =>
          sessionStorage.setItem(
            key,
            JSON.stringify({
              profile: { sub: "local-payments-qa", name: "Usuario de prueba" },
              access_token: "local-qa",
              id_token: "local-qa",
              expires_at: Math.floor(Date.now() / 1000) + 1800,
              token_type: "Bearer",
            }),
          ),
        `oidc.user:${process.env.NEXT_PUBLIC_OIDC_ISSUER}:${process.env.NEXT_PUBLIC_OIDC_CLIENT_ID}`,
      );
      await page.reload();
      const bell = page.getByRole("button", { name: /Avisos de pagos/ });
      await expect(bell).toHaveAccessibleName("Avisos de pagos: 1 sin leer");
      assert.equal(
        await page.evaluate(
          () => document.documentElement.scrollWidth > innerWidth + 1,
        ),
        false,
      );
      await bell.click();
      const sheet = page.getByRole("dialog", { name: "Avisos de pagos" });
      await expect(sheet.getByText("Comprobante observado 3/3")).toBeVisible();
      await expect(
        sheet.getByRole("link", { name: "Ver observación" }),
      ).toHaveAttribute(
        "href",
        `/comprobantes/${proofId}?tipo=RESERVATION&objetivo=${targetId}`,
      );
      await expect(
        sheet.getByRole("link", { name: "Revisar comprobante" }),
      ).toHaveAttribute(
        "href",
        `/comprobantes/${matchId}?tipo=MATCH&objetivo=${targetId}`,
      );
      if (width === 393 && process.env.PAYMENT_NOTICE_CAPTURE) {
        await page.screenshot({
          path: process.env.PAYMENT_NOTICE_CAPTURE,
          animations: "disabled",
        });
      }
      await sheet.getByRole("button", { name: "Marcar como leído" }).click();
      await expect(bell).toHaveAccessibleName("Avisos de pagos");
      await expect(
        sheet.getByRole("button", { name: "Marcar como leído" }),
      ).toHaveCount(0);
      assert.equal(puts, 1);
      await page.keyboard.press("Escape");
      await expect(sheet).not.toBeVisible();
      await expect(bell).toBeFocused();
      unavailable = true;
      await bell.click();
      await expect(
        sheet.getByText("No pudimos cargar los avisos."),
      ).toBeVisible();
      unavailable = false;
      await sheet.getByRole("button", { name: "Actualizar avisos" }).click();
      await expect(
        sheet.getByText("No pudimos cargar los avisos."),
      ).not.toBeVisible();
      await expect(sheet.getByText("Comprobante por revisar")).toBeVisible();
      await sheet.getByRole("link", { name: "Ver observación" }).click();
      await expect(
        page.getByRole("heading", { name: "Observado 3/3" }),
      ).toBeVisible();
      await expect(
        page.getByText("Muestra la operación completa."),
      ).toBeVisible();
      await expect(
        page.getByText(/Esta es tu última corrección/),
      ).toBeVisible();
      await page.getByLabel("Nueva imagen del comprobante").setInputFiles({
        name: "synthetic.png",
        mimeType: "image/png",
        buffer: Buffer.from("fake QA fixture"),
      });
      await page.getByRole("button", { name: "Volver a adjuntar" }).click();
      await expect(
        page.getByRole("heading", { name: "Enviado, pendiente de validación" }),
      ).toBeVisible();
      await expect(
        page.getByRole("button", { name: "Volver a adjuntar" }),
      ).toHaveCount(0);
      assert.ok(uploaded);
      assert.equal(
        await page.evaluate(
          () => document.documentElement.scrollWidth > innerWidth + 1,
        ),
        false,
      );
      await context.close();
      console.log(
        `${width}px: guest, badge, read, retry, keyboard, exact proof and last correction passed`,
      );
    }
  } finally {
    await browser.close();
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});

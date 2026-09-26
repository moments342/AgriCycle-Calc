import { test, expect } from "@playwright/test";

test("login recusado mostra orientação legível e preserva os campos", async ({ page }) => {
  await page.goto("/");
  await page.getByLabel("E-mail", { exact: true }).fill("inexistente@agricycle.local");
  await page.getByLabel("Senha", { exact: true }).fill("SenhaIncorreta!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await expect(page.getByRole("alert")).toHaveText("E-mail ou senha incorretos. Confira os dados e tente novamente.");
  await expect(page.getByLabel("E-mail", { exact: true })).toHaveValue("inexistente@agricycle.local");
  await expect(page.getByLabel("Senha", { exact: true })).toHaveValue("SenhaIncorreta!");
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy();
});

test("falha de conexão apresenta orientação e permite tentar novamente", async ({ page }) => {
  await page.goto("/");
  await page.route("**/api/autenticacao/entrar", route => route.abort("failed"));
  await page.getByLabel("E-mail", { exact: true }).fill("pessoa@agricycle.local");
  await page.getByLabel("Senha", { exact: true }).fill("SenhaDigitada!");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText("Confira sua conexão");
  await expect(page.getByRole("alert")).not.toContainText("Failed to fetch");
  await expect(page.getByLabel("Senha", { exact: true })).toHaveValue("SenhaDigitada!");
  await expect(page.getByRole("button", { name: "Entrar", exact: true })).toBeEnabled();
});

import { expect, type Page } from "@playwright/test";

/** Confere a relação visual entre a ajuda, seu texto e os controles da tela real. */
export async function conferirAjudasAlinhadas(page: Page) {
  const ajudas = await page.locator(".mt-context-help-trigger:visible").evaluateAll(botoes => {
    const modal = document.querySelector(":modal");
    return botoes.filter(botao => !modal || modal.contains(botao)).map(botao => {
      let texto = botao.parentElement!.previousSibling;
      while (texto && !texto.textContent?.trim()) texto = texto.previousSibling;
      if (!texto) throw new Error(`Ajuda sem texto associado: ${botao.getAttribute("aria-label")}`);
      const intervalo = document.createRange(); intervalo.selectNodeContents(texto);
      const rotulo = texto instanceof Element ? texto.getBoundingClientRect() : intervalo.getBoundingClientRect();
      const alvo = botao.getBoundingClientRect(), icone = botao.querySelector(".mt-context-help-icon")!.getBoundingClientRect();
      const invadidos = [...(modal ?? document).querySelectorAll("input,select,textarea")].filter(campo => {
        if (!campo.checkVisibility()) return false;
        const r = campo.getBoundingClientRect();
        return Math.min(r.right, alvo.right) - Math.max(r.left, alvo.left) > 1 && Math.min(r.bottom, alvo.bottom) - Math.max(r.top, alvo.top) > 1;
      }).map(campo => campo.id || campo.tagName);
      return { nome: botao.getAttribute("aria-label"), desnivel: Math.abs(rotulo.y + rotulo.height / 2 - alvo.y - alvo.height / 2),
        alvo: [alvo.width, alvo.height], icone: [icone.width, icone.height], dentro: alvo.left >= 0 && alvo.right <= innerWidth, invadidos };
    });
  });
  expect(ajudas.length).toBeGreaterThan(0);
  for (const ajuda of ajudas) {
    expect(ajuda.desnivel, ajuda.nome!).toBeLessThanOrEqual(3);
    expect(ajuda.alvo, ajuda.nome!).toEqual([24, 24]);
    expect(ajuda.icone, ajuda.nome!).toEqual([16, 16]);
    expect(ajuda.dentro, ajuda.nome!).toBeTruthy();
    expect(ajuda.invadidos, ajuda.nome!).toEqual([]);
  }
}

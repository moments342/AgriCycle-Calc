import { afterEach, expect, it, vi } from "vitest";
import { api } from "./api";
import { trabalhoApi } from "./trabalhoApi";

afterEach(() => vi.restoreAllMocks());

it("apresenta somente a orientação recebida ao recusar o login", async () => {
  vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response(JSON.stringify({
    status: 401, message: "E-mail ou senha incorretos. Confira os dados e tente novamente.", path: "/api/autenticacao/entrar",
  }), { status: 401, headers: { "Content-Type": "application/json" } }));
  await expect(api.entrar("pessoa@exemplo.com", "senha")).rejects.toMatchObject({
    message: "E-mail ou senha incorretos. Confira os dados e tente novamente.",
  });
});

it("orienta a recuperar uma confirmação quando a conexão falha durante o salvamento", async () => {
  vi.spyOn(globalThis, "fetch").mockRejectedValue(new TypeError("Failed to fetch"));
  await expect(trabalhoApi.criarProjeto("sessao", { nome: "Projeto", versaoEsperada: 0, chaveIdempotente: "tentativa" }))
    .rejects.toMatchObject({ message: "Não recebemos a confirmação. Mantenha esta tela aberta. Confira sua conexão e tente novamente sem alterar os dados." });
});

it("não sugere salvamento quando a falha está no acesso ou na leitura da lista", async () => {
  vi.spyOn(globalThis, "fetch").mockRejectedValue(new TypeError("Failed to fetch"));
  const mensagem = "O serviço não respondeu. Confira sua conexão e tente novamente.";
  await expect(api.entrar("pessoa@exemplo.com", "senha")).rejects.toThrow(mensagem);
  await expect(trabalhoApi.projetos("sessao")).rejects.toThrow(mensagem);
});

it("oculta uma página técnica de indisponibilidade e preserva o status da resposta", async () => {
  vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response("<html>Bad Gateway</html>", { status: 502 }));
  await expect(trabalhoApi.projetos("sessao")).rejects.toMatchObject({
    status: 502, message: "O serviço está indisponível no momento. Mantenha esta tela aberta e tente novamente em instantes.",
  });
});

it("explica que uma resposta incompleta ainda não confirma o salvamento", async () => {
  vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response("{", { status: 200 }));
  await expect(trabalhoApi.criarProjeto("sessao", { nome: "Projeto", versaoEsperada: 0, chaveIdempotente: "tentativa" }))
    .rejects.toMatchObject({ message: "A resposta chegou incompleta e não conseguimos confirmar o resultado. Mantenha esta tela aberta e tente novamente sem alterar os dados." });
});

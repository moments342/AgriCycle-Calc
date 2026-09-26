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
    .rejects.toMatchObject({ message: "Não conseguimos receber a resposta. Confira sua conexão e tente novamente. Se você estava salvando, mantenha esta tela aberta para confirmar a mesma tentativa." });
});

it("oculta uma página técnica de indisponibilidade e preserva o status da resposta", async () => {
  vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response("<html>Bad Gateway</html>", { status: 502 }));
  await expect(trabalhoApi.projetos("sessao")).rejects.toMatchObject({
    status: 502, message: "O serviço está indisponível no momento. Aguarde um pouco e tente novamente. Se você estava salvando, mantenha esta tela aberta até confirmar o resultado.",
  });
});

it("explica que uma resposta incompleta ainda não confirma o salvamento", async () => {
  vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response("{", { status: 200 }));
  await expect(trabalhoApi.criarProjeto("sessao", { nome: "Projeto", versaoEsperada: 0, chaveIdempotente: "tentativa" }))
    .rejects.toMatchObject({ message: "A resposta chegou incompleta e não conseguimos confirmar o resultado. Mantenha esta tela aberta e tente novamente para conferir a mesma tentativa." });
});

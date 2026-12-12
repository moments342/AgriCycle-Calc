import { createElement } from "react";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ciclosApi, type Ciclo, type DocumentoAgricola } from "./ciclosApi";
import { ErroTrabalho } from "./trabalhoApi";
import { useRascunhoCiclo } from "./useRascunhoCiclo";
import { usePercursoCiclo } from "./usePercursoCiclo";

function ciclo(nome = "Milho", versao = 1): Ciclo {
  return {
    id: "ciclo", revisaoId: "revisao", numero: 1, estado: "RASCUNHO", versao,
    documento: { schemaVersao: 11, nome, culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30",
      area: { valor: "2", unidade: "ha", escala: 6 }, producao: { valor: "6", unidade: "t", escala: 6 }, talhaoIds: [], etapas: [] },
    pendencias: [], producaoTotal: { valor: "6", unidade: "t", escala: 6 },
    pontoRetomada: { subsecao: "CULTURA", versao: 1 },
    distribuicaoTerritorial: { situacao: "NAO_APLICAVEL", motivo: "Sem Talhões" },
  };
}

function respostaPendente() {
  let resolver: (resposta: Ciclo) => void = () => { throw new Error("Resposta não preparada"); };
  let rejeitar: (erro: Error) => void = () => { throw new Error("Resposta não preparada"); };
  const promessa = new Promise<Ciclo>((resolve, reject) => { resolver = resolve; rejeitar = reject; });
  return { promessa, resolver, rejeitar };
}

const telas: ReactTestRenderer[] = [];
function montar(inicial = ciclo(), somenteLeitura = false) {
  let rascunho: ReturnType<typeof useRascunhoCiclo> | undefined;
  function Observador() { rascunho = useRascunhoCiclo("token", inicial, somenteLeitura); return null; }
  act(() => { telas.push(create(createElement(Observador))); });
  const atual = () => {
    if (!rascunho) throw new Error("Rascunho não montado");
    return rascunho;
  };
  return { atual, alterar: (documento: DocumentoAgricola) => act(() => atual().alterar(documento)) };
}

beforeEach(() => {
  vi.useFakeTimers();
  const eventos = new EventTarget();
  vi.stubGlobal("window", { setTimeout, clearTimeout,
    addEventListener: eventos.addEventListener.bind(eventos), removeEventListener: eventos.removeEventListener.bind(eventos) });
});
afterEach(() => {
  act(() => { telas.splice(0).forEach(tela => tela.unmount()); });
  vi.restoreAllMocks(); vi.unstubAllGlobals(); vi.useRealTimers();
});

it.each(["dataInicial", "dataFinal"] as const)("ao editar %s, o percurso exige reconfirmar o período de metais", campo => {
  const inicial = ciclo();
  inicial.documento.metais = { anoReferencia: "2026", baseAnualConfirmada: true };
  let fluxo!: ReturnType<typeof usePercursoCiclo>;
  function Observador() {
    fluxo = usePercursoCiclo({ token: "token", inicial, comTalhoes: false, somenteLeitura: false, onConcluido: vi.fn() });
    return null;
  }
  act(() => { telas.push(create(createElement(Observador))); });
  act(() => fluxo.alterar({ ...fluxo.documento, nome: "Milho revisado" }));
  expect(fluxo.documento.metais?.baseAnualConfirmada).toBe(true);
  act(() => fluxo.alterar({ ...fluxo.documento, [campo]: "2026-02-15" }));
  expect(fluxo.documento.metais).toEqual({ anoReferencia: "2026", baseAnualConfirmada: false });
  expect(inicial.documento.metais.baseAnualConfirmada).toBe(true);
});

describe("confirmação do Rascunho do Ciclo", () => {
  it("desfazer antes do envio recupera a confirmação sem escrever", async () => {
    const salvar = vi.spyOn(ciclosApi, "salvar");
    const inicial = ciclo(), r = montar(inicial);
    expect(r.atual().documentoConfirmado).toBe(true);
    r.alterar({ ...inicial.documento, nome: "Temporário" });
    expect(r.atual().documentoConfirmado).toBe(false);
    r.alterar({ ...inicial.documento });
    expect(r.atual().documentoConfirmado).toBe(true);
    await act(async () => { await vi.advanceTimersByTimeAsync(600); });
    expect(salvar).not.toHaveBeenCalled();
  });

  it("só confirma o autosave depois da resposta e adota a representação recebida", async () => {
    const resposta = respostaPendente(), inicial = ciclo(), r = montar(inicial);
    const salvar = vi.spyOn(ciclosApi, "salvar").mockReturnValue(resposta.promessa);
    const documento = { ...inicial.documento, nome: "Milho atualizado" };
    r.alterar(documento);
    await act(async () => { await vi.advanceTimersByTimeAsync(600); });
    expect(salvar).toHaveBeenCalledTimes(1);
    expect(r.atual().documentoConfirmado).toBe(false);
    expect(r.atual().confirmado).toEqual(inicial);
    const { nome, ...campos } = documento;
    const salvo = { ...inicial, versao: 2, documento: { nome, ...campos } };
    await act(async () => { resposta.resolver(salvo); });
    expect(r.atual().documentoConfirmado).toBe(true);
    expect(r.atual().documento).toEqual(salvo.documento);
    expect(r.atual().confirmadoAtual()).toEqual(salvo);
    expect(salvar).toHaveBeenCalledTimes(1);
  });

  it("aguarda todos os envios quando há edição durante a resposta", async () => {
    const primeira = respostaPendente(), segunda = respostaPendente(), inicial = ciclo(), r = montar(inicial);
    const salvar = vi.spyOn(ciclosApi, "salvar").mockReturnValueOnce(primeira.promessa).mockReturnValueOnce(segunda.promessa);
    const documento1 = { ...inicial.documento, nome: "Primeiro envio" }, documento2 = { ...inicial.documento, nome: "Edição durante envio" };
    r.alterar(documento1);
    let envio: Promise<boolean> | undefined;
    act(() => { envio = r.atual().salvar(); });
    r.alterar(documento2);
    await act(async () => { primeira.resolver({ ...inicial, documento: documento1, versao: 2 }); });
    expect(r.atual().documento).toEqual(documento2);
    expect(r.atual().documentoConfirmado).toBe(false);
    expect(salvar).toHaveBeenCalledTimes(2);
    expect(salvar.mock.calls[1][2]).toMatchObject({ documento: documento2, versaoEsperada: 2 });
    await act(async () => {
      segunda.resolver({ ...inicial, documento: documento2, versao: 3 });
      expect(await envio).toBe(true);
    });
    expect(r.atual().documentoConfirmado).toBe(true);
    expect(r.atual().confirmado.versao).toBe(3);
    expect(salvar.mock.calls[1][2].chaveIdempotente).not.toBe(salvar.mock.calls[0][2].chaveIdempotente);
  });

  it("desfazer durante um envio não confirma a versão antiga", async () => {
    const primeira = respostaPendente(), segunda = respostaPendente(), inicial = ciclo(), r = montar(inicial);
    vi.spyOn(ciclosApi, "salvar").mockReturnValueOnce(primeira.promessa).mockReturnValueOnce(segunda.promessa);
    const documento = { ...inicial.documento, nome: "Enviado" };
    r.alterar(documento);
    let envio: Promise<boolean> | undefined;
    act(() => { envio = r.atual().salvar(); });
    r.alterar({ ...inicial.documento });
    expect(r.atual().documentoConfirmado).toBe(false);
    await act(async () => { primeira.resolver({ ...inicial, documento, versao: 2 }); });
    expect(r.atual().documentoConfirmado).toBe(false);
    await act(async () => { segunda.resolver({ ...inicial, versao: 3 }); await envio; });
    expect(r.atual().documentoConfirmado).toBe(true);
  });

  it("recupera o mesmo comando incerto antes de enviar uma edição desfeita", async () => {
    const inicial = ciclo(), r = montar(inicial), documento = { ...inicial.documento, nome: "Recibo perdido" };
    const salvar = vi.spyOn(ciclosApi, "salvar").mockRejectedValueOnce(new Error("Resposta perdida"))
      .mockResolvedValueOnce({ ...inicial, documento, versao: 2 }).mockResolvedValueOnce({ ...inicial, versao: 3 });
    r.alterar(documento);
    await act(async () => { expect(await r.atual().salvar()).toBe(false); });
    r.alterar({ ...inicial.documento });
    expect(r.atual().documentoConfirmado).toBe(false);
    expect(r.atual().erro).not.toBe("");
    await act(async () => { expect(await r.atual().salvar()).toBe(false); });
    expect(salvar).toHaveBeenCalledTimes(1);
    await act(async () => { expect(await r.atual().salvar(true)).toBe(true); });
    expect(salvar).toHaveBeenCalledTimes(3);
    expect(salvar.mock.calls[1][2]).toEqual(salvar.mock.calls[0][2]);
    expect(salvar.mock.calls[2][2]).toMatchObject({ documento: inicial.documento, versaoEsperada: 2 });
    expect(salvar.mock.calls[2][2].chaveIdempotente).not.toBe(salvar.mock.calls[0][2].chaveIdempotente);
    expect(r.atual().documentoConfirmado).toBe(true);
  });

  it("corrigir uma rejeição confirmada envia outro comando", async () => {
    const inicial = ciclo(), r = montar(inicial);
    const salvar = vi.spyOn(ciclosApi, "salvar").mockRejectedValueOnce(new ErroTrabalho(400, "Dado rejeitado"))
      .mockResolvedValueOnce({ ...inicial, documento: { ...inicial.documento, nome: "Corrigido" }, versao: 2 });
    r.alterar({ ...inicial.documento, nome: "Rejeitado" });
    await act(async () => { expect(await r.atual().salvar()).toBe(false); });
    expect(r.atual().documentoConfirmado).toBe(false);
    r.alterar({ ...inicial.documento, nome: "Corrigido" });
    expect(r.atual().erro).toBe("");
    await act(async () => { expect(await r.atual().salvar()).toBe(true); });
    expect(salvar.mock.calls[1][2].chaveIdempotente).not.toBe(salvar.mock.calls[0][2].chaveIdempotente);
    expect(salvar.mock.calls[1][2].versaoEsperada).toBe(1);
    expect(r.atual().documentoConfirmado).toBe(true);
  });

  it("aproveita a correção feita durante uma resposta de rejeição", async () => {
    const resposta = respostaPendente(), inicial = ciclo(), r = montar(inicial);
    const documento = { ...inicial.documento, nome: "Corrigido antes da rejeição" };
    const salvar = vi.spyOn(ciclosApi, "salvar").mockReturnValueOnce(resposta.promessa)
      .mockResolvedValueOnce({ ...inicial, documento, versao: 2 });
    r.alterar({ ...inicial.documento, nome: "Rejeitado" });
    let envio: Promise<boolean> | undefined;
    act(() => { envio = r.atual().salvar(); });
    r.alterar(documento);
    await act(async () => { resposta.rejeitar(new ErroTrabalho(400, "Dado rejeitado")); expect(await envio).toBe(true); });
    expect(r.atual().documentoConfirmado).toBe(true);
    expect(r.atual().documento).toEqual(documento);
    expect(salvar.mock.calls[1][2].chaveIdempotente).not.toBe(salvar.mock.calls[0][2].chaveIdempotente);
  });

  it.each([false, true])("conflito só confirma depois de reconciliar, manterLocal=%s", async manterLocal => {
    const inicial = ciclo(), servidor = ciclo("Outra aba", 2), r = montar(inicial);
    const documento = { ...inicial.documento, nome: "Minha edição" };
    const salvar = vi.spyOn(ciclosApi, "salvar").mockRejectedValueOnce(new ErroTrabalho(409, "Versão mudou"))
      .mockResolvedValueOnce({ ...servidor, documento, versao: 3 });
    vi.spyOn(ciclosApi, "obter").mockResolvedValue(servidor);
    r.alterar(documento);
    await act(async () => { expect(await r.atual().salvar()).toBe(false); });
    expect(r.atual().conflito).toBe(true);
    expect(r.atual().documentoConfirmado).toBe(false);
    r.alterar({ ...inicial.documento });
    expect(r.atual().documentoConfirmado).toBe(false);
    r.alterar(documento);
    await act(async () => { await r.atual().comparar(); });
    expect(r.atual().documento).toEqual(documento);
    expect(r.atual().documentoConfirmado).toBe(false);
    await act(async () => { await r.atual().reconciliar(manterLocal); });
    expect(r.atual().conflito).toBe(false);
    expect(r.atual().documentoConfirmado).toBe(true);
    expect(r.atual().documento).toEqual(manterLocal ? documento : servidor.documento);
    expect(salvar).toHaveBeenCalledTimes(manterLocal ? 2 : 1);
    if (manterLocal) expect(salvar.mock.calls[1][2].versaoEsperada).toBe(2);
  });

  it("consulta somente leitura mantém a confirmação sem escrever", async () => {
    const salvar = vi.spyOn(ciclosApi, "salvar"), r = montar(ciclo(), true);
    expect(r.atual().documentoConfirmado).toBe(true);
    await act(async () => { expect(await r.atual().salvar()).toBe(true); await vi.advanceTimersByTimeAsync(1000); });
    expect(salvar).not.toHaveBeenCalled();
  });
});

import { useEffect, useRef, useState } from "react";
import { ciclosApi, type Ciclo, type DocumentoAgricola } from "./ciclosApi";
import { ErroTrabalho } from "./trabalhoApi";
import { useRascunhoCiclo } from "./useRascunhoCiclo";
import { secaoCicloValida } from "./rotasTrabalho";

const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não recebemos a confirmação. Mantenha esta tela aberta e confirme novamente para conferir o resultado da mesma tentativa.";

const temNitrogenioTotalEsterco = (documento: DocumentoAgricola) => documento.etapas.some(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])]
  .some(entrada => entrada.esterco?.percentualN !== undefined || entrada.esterco?.fonte !== undefined));
const temDadosCarbono = (documento: DocumentoAgricola) => {
  const contexto = documento.contextoCarbono;
  const contextoPreenchido = !!contexto && (!!contexto.fracaoCarbonoMateriaSeca?.valor || !!contexto.fonteFracaoCarbono || Object.values(contexto.lucBrluc ?? {}).some(valor => typeof valor === "string" ? !!valor : !!valor?.valor));
  return contextoPreenchido || documento.etapas.some(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])].some(entrada => !!entrada.co2Fossil));
};
const temDadosMetais = (documento: DocumentoAgricola) => !!documento.metais || documento.etapas.some(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])].some(entrada => !!entrada.metais));

type OpcoesPercurso = {
  token: string; inicial: Ciclo; somenteLeitura: boolean; comTalhoes: boolean;
  inicioConsulta?: string; onConcluido: () => void; onSecao?: (secao: string) => void;
};

export function secaoDisponivel(secao: string, documento: DocumentoAgricola) {
  if (["OPERACOES", "RESIDUOS"].includes(secao) || secao.startsWith("ETAPA:") && !documento.etapas.some(e => e.id === secao.slice(6))) return "ETAPAS";
  return secaoCicloValida(secao) ?? "CULTURA";
}

/** Coordena o percurso sem misturar o Documento agrícola com o Ponto de retomada. */
export function usePercursoCiclo({ token, inicial, somenteLeitura: leituraInicial, comTalhoes, inicioConsulta, onConcluido, onSecao }: OpcoesPercurso) {
  const rascunho = useRascunhoCiclo(token, inicial, leituraInicial);
  const { somenteLeitura } = rascunho;
  const [secao, setSecao] = useState(() => secaoDisponivel(inicioConsulta ?? inicial.pontoRetomada.subsecao, rascunho.documento));
  const secaoAtual = useRef(secao);
  const ponto = useRef(inicial.pontoRetomada), pontoExecutando = useRef<Promise<void> | null>(null);
  const [erroRetomada, setErroRetomada] = useState("");
  const [conclusaoPendente, setConclusaoPendente] = useState(false);
  const pendente = useRef(false);

  const [destinos, setDestinos] = useState<Ciclo[]>([]), [destinoId, setDestinoId] = useState("");
  const [mensagemCopia, setMensagemCopia] = useState(""), [copiando, setCopiando] = useState(false);
  const copiaPendente = useRef<{ destinoId: string; comando: Parameters<typeof ciclosApi.copiar>[2] } | null>(null);

  const [aberto, setAberto] = useState(false), [ocupado, setOcupado] = useState(false), [erroConclusao, setErroConclusao] = useState("");
  const [conflitoConclusao, setConflitoConclusao] = useState(false), [incerta, setIncerta] = useState(false);
  const [erroValidacao, setErroValidacao] = useState(false);
  const [preparado, setPreparado] = useState<{ ciclo: Ciclo; comando: Parameters<typeof ciclosApi.concluir>[2] } | null>(null);
  const confirmando = useRef(false);
  const acionadorConclusao = useRef<HTMLElement | null>(null);

  function alterar(documento: DocumentoAgricola) {
    if (somenteLeitura || pendente.current) return;
    const anterior = rascunho.documento;
    if (documento.metais?.baseAnualConfirmada && (documento.dataInicial !== anterior.dataInicial || documento.dataFinal !== anterior.dataFinal)) {
      documento = { ...documento, metais: { ...documento.metais, baseAnualConfirmada: false } };
    }
    const versao = documento.etapas.some(e => [...e.entradas, ...(e.recortes?.flatMap(r => r.entradas) ?? [])].some(i => i.pestLci)) ? 9
      : temDadosMetais(documento) || documento.erosao ? 7 : temDadosCarbono(documento) ? 5
        : documento.contextoAmbiental || temNitrogenioTotalEsterco(documento) ? 4
          : comTalhoes || documento.ocupacoes || documento.etapas.some(e => e.solo) ? 3 : 2;
    rascunho.alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, versao) });
  }
  const retomadaPendente = () => !somenteLeitura && ponto.current.subsecao !== secaoAtual.current;

  async function guardarSaida() {
    await pontoExecutando.current;
    // Os campos continuam editáveis enquanto o servidor confirma a seção.
    if (pendente.current) return false;
    const salvo = await rascunho.salvar();
    if (retomadaPendente()) {
      setErroRetomada("Ainda não confirmamos onde você parou. Use Confirmar seção atual antes de sair para conseguir retomar daqui.");
      return false;
    }
    return salvo && !pendente.current;
  }
  useEffect(() => {
    const prevenir = (event: BeforeUnloadEvent) => {
      if (pendente.current || retomadaPendente()) { event.preventDefault(); event.returnValue = ""; }
    };
    window.addEventListener("beforeunload", prevenir);
    return () => window.removeEventListener("beforeunload", prevenir);
  }, [somenteLeitura]);

  async function navegar(proxima: string, registrar = true) {
    if (pendente.current) return;
    if (registrar && secaoAtual.current !== proxima) onSecao?.(proxima);
    secaoAtual.current = proxima;
    setSecao(proxima);
    if (somenteLeitura) return;
    const trabalho = (pontoExecutando.current ?? Promise.resolve()).then(async () => {
      if ((ponto.current.versao > 0 && ponto.current.subsecao === proxima) || pendente.current) return;
      try {
        if (!await rascunho.salvar()) return;
        ponto.current = await ciclosApi.retomar(token, inicial.id, { subsecao: proxima, versaoEsperada: ponto.current.versao, chaveIdempotente: crypto.randomUUID() });
        setErroRetomada("");
      } catch (error) { setErroRetomada("Ainda não confirmamos onde você parou. " + mensagem(error)); }
    });
    pontoExecutando.current = trabalho;
    await trabalho;
  }
  useEffect(() => {
    if (!inicioConsulta) return;
    const destino = secaoDisponivel(inicioConsulta, rascunho.documento);
    if (destino !== secaoAtual.current || retomadaPendente()) void navegar(destino, false);
  }, [inicioConsulta]);
  async function avancar(proxima: string) {
    if (!pendente.current && await rascunho.salvar()) await navegar(proxima);
  }
  async function confirmarSecao() {
    try {
      await pontoExecutando.current;
      ponto.current = (await ciclosApi.obter(token, inicial.id)).pontoRetomada;
      setErroRetomada("");
      await navegar(secaoAtual.current);
    } catch (error) { setErroRetomada(mensagem(error)); }
  }

  async function prepararCopia() {
    if (somenteLeitura || pendente.current) return;
    setMensagemCopia("");
    if (!await rascunho.salvar()) return;
    try {
      const encontrados = (await ciclosApi.listar(token, inicial.revisaoId)).ciclos.filter(c => c.id !== inicial.id && c.estado === "RASCUNHO");
      setDestinos(encontrados);
      if (!encontrados.length) setMensagemCopia("Inicie outro Ciclo neste Inventário para receber a cópia.");
    } catch (error) { setMensagemCopia(mensagem(error)); }
  }
  async function copiar(etapaId: string) {
    if (somenteLeitura || pendente.current || copiando || !destinoId) return;
    const destino = destinos.find(c => c.id === destinoId);
    if (!destino || !await rascunho.salvar()) return;
    setCopiando(true);
    try {
      copiaPendente.current ??= {
        destinoId, comando: { origemCicloId: inicial.id, origemVersaoEsperada: rascunho.confirmadoAtual().versao,
          etapaId, versaoEsperada: destino.versao, chaveIdempotente: crypto.randomUUID() },
      };
      await ciclosApi.copiar(token, copiaPendente.current.destinoId, copiaPendente.current.comando);
      copiaPendente.current = null;
      setMensagemCopia("Etapa copiada. As próximas edições serão independentes.");
      setDestinos([]); setDestinoId("");
    } catch (error) {
      setMensagemCopia(mensagem(error));
      if (error instanceof ErroTrabalho && error.status === 409) {
        copiaPendente.current = null; setDestinos([]); setDestinoId("");
        setMensagemCopia("A origem ou o destino da cópia mudou. Volte aos Ciclos, confira os dados atualizados e escolha novamente a etapa e o destino.");
      }
    } finally { setCopiando(false); }
  }

  async function prepararConclusao(acionador: HTMLElement) {
    if (somenteLeitura || ocupado) return;
    acionadorConclusao.current = acionador;
    if (incerta && preparado) { setAberto(true); return; }
    setOcupado(true); setErroConclusao(""); setErroValidacao(false);
    try {
      if (!await rascunho.salvar()) return;
      const ciclo = rascunho.confirmadoAtual(), revisao = await ciclosApi.listar(token, ciclo.revisaoId);
      if (!rascunho.aindaConfirmado(ciclo))
        throw new Error("Você alterou os dados durante a consulta. Confira os campos e use Concluir Ciclo novamente.");
      const servidor = revisao.ciclos.find(c => c.id === ciclo.id);
      if (!servidor || servidor.versao !== ciclo.versao || servidor.estado !== "RASCUNHO")
        throw new Error("O Ciclo mudou desde que você abriu esta tela. Volte à lista, reabra o preenchimento e confira os dados antes de concluir.");
      setPreparado({ ciclo, comando: { versaoEsperada: ciclo.versao, revisaoVersaoEsperada: revisao.revisaoVersao, chaveIdempotente: crypto.randomUUID() } });
      setConflitoConclusao(false); setAberto(true);
    } catch (error) { setErroConclusao(mensagem(error)); } finally { setOcupado(false); }
  }
  function aguardarConfirmacao(valor: boolean) { pendente.current = valor; setConclusaoPendente(valor); }
  async function concluir() {
    if (!preparado || conflitoConclusao || confirmando.current || ocupado || somenteLeitura) return;
    confirmando.current = true;
    setOcupado(true); setErroConclusao(""); setErroValidacao(false); aguardarConfirmacao(true);
    try {
      await ciclosApi.concluir(token, preparado.ciclo.id, preparado.comando);
      setIncerta(false); setAberto(false); aguardarConfirmacao(false); onConcluido();
    } catch (error) {
      setErroConclusao(mensagem(error));
      setConflitoConclusao(error instanceof ErroTrabalho && error.status === 409);
      setErroValidacao(error instanceof ErroTrabalho && (error.status === 400 || error.status === 422));
      const respostaIncerta = !(error instanceof ErroTrabalho) || error.status >= 500;
      setIncerta(respostaIncerta); aguardarConfirmacao(respostaIncerta);
    } finally { confirmando.current = false; setOcupado(false); }
  }

  return {
    documento: rascunho.documento, confirmado: rascunho.confirmado, documentoConfirmado: rascunho.documentoConfirmado, somenteLeitura, alterar,
    rascunho: { estado: rascunho.estado, erro: rascunho.erro, conflito: rascunho.conflito, servidor: rascunho.servidor,
      comparar: rascunho.comparar, reconciliar: rascunho.reconciliar, tentarSalvar: () => rascunho.salvar(true) },
    secao, navegar, avancar, guardarSaida, erroRetomada: somenteLeitura ? "" : erroRetomada, confirmarSecao, conclusaoPendente,
    copia: { destinos, destinoId, selecionarDestino: setDestinoId, mensagem: mensagemCopia, ocupada: copiando, preparar: prepararCopia, confirmar: copiar },
    conclusao: { aberto, ocupado, erro: erroConclusao, erroValidacao, conflito: conflitoConclusao, ciclo: preparado?.ciclo,
      revisaoVersao: preparado?.comando.revisaoVersaoEsperada, acionador: acionadorConclusao,
      preparar: prepararConclusao, confirmar: concluir, fechar: () => setAberto(false) },
  };
}
export type ControleConclusaoCiclo = ReturnType<typeof usePercursoCiclo>["conclusao"];

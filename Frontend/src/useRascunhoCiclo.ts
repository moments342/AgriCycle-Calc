import { useCallback, useEffect, useRef, useState } from "react";
import { cicloEditavel, ciclosApi, type Ciclo, type DocumentoAgricola, type SalvarCiclo } from "./ciclosApi";
import { ErroTrabalho } from "./trabalhoApi";

const estadosSalvamento = {
  CONFIRMADO: "Salvo no servidor",
  AGUARDANDO: "Alterações aguardando salvamento",
  SALVANDO: "Salvando…",
  SEM_CONFIRMACAO: "Alterações sem confirmação",
};
const mensagemConflito = "Outra aba alterou este Ciclo. Seus campos continuam nesta tela. Use Comparar com o servidor para escolher quais dados manter.";

/** Uma requisição por vez; o recibo incerto é reenviado antes de qualquer edição posterior. */
export function useRascunhoCiclo(token: string, inicial: Ciclo, leituraInicial: boolean) {
  const [documento, setDocumento] = useState(inicial.documento);
  const [confirmado, setConfirmado] = useState(inicial);
  const somenteLeitura = leituraInicial || !cicloEditavel(confirmado);
  const [situacao, setSituacao] = useState<keyof typeof estadosSalvamento>("CONFIRMADO");
  const [erro, setErro] = useState("");
  const [servidor, setServidor] = useState<Ciclo | null>(null);
  const comparacao = useRef(0);
  const atual = useRef(inicial.documento), base = useRef(inicial);
  const tentativa = useRef<SalvarCiclo | null>(null), executando = useRef<Promise<boolean> | null>(null);
  const bloqueio = useRef<"rejeicao" | "incerteza" | "conflito" | null>(null), sessao = useRef(crypto.randomUUID());
  const diferente = () => JSON.stringify(atual.current) !== JSON.stringify(base.current.documento);
  const aindaConfirmado = (ciclo: Ciclo) => base.current === ciclo && !bloqueio.current && !tentativa.current && !diferente();
  function alterar(proximo: DocumentoAgricola) {
    if (somenteLeitura) return;
    atual.current = proximo; setDocumento(proximo);
    if (bloqueio.current === "rejeicao") { bloqueio.current = null; setErro(""); }
    // Desfazer uma edição antes do envio recupera o documento já confirmado.
    // Um comando em andamento ou com recibo incerto ainda precisa de confirmação.
    if (!bloqueio.current) setSituacao(!diferente() && !tentativa.current && !executando.current ? "CONFIRMADO" : "AGUARDANDO");
  }
  const salvar = useCallback(async (repetir = false): Promise<boolean> => {
    if (somenteLeitura) return true;
    if (executando.current) return executando.current;
    if (bloqueio.current === "conflito" || (bloqueio.current && !repetir)) return false;
    bloqueio.current = null; setErro("");
    const trabalho = (async () => {
      while (tentativa.current || diferente()) {
        const reenvio = !!tentativa.current;
        tentativa.current ??= { documento: atual.current, versaoEsperada: base.current.versao, sessaoEdicao: sessao.current, chaveIdempotente: crypto.randomUUID() };
        setSituacao("SALVANDO");
        let resposta: Ciclo | undefined;
        try {
          resposta = await ciclosApi.salvar(token, inicial.id, tentativa.current);
          // Um recibo repetido descreve a gravação original. Outra aba pode ter gravado depois.
          if (reenvio) {
            const vigente = await ciclosApi.obter(token, inicial.id);
            if (vigente.versao !== resposta.versao || vigente.estado !== resposta.estado)
              throw new ErroTrabalho(409, mensagemConflito);
            resposta = vigente;
          }
          // Adota a representação confirmada se nenhuma edição ocorreu durante a chamada.
          // A ordem dos campos JSON pode mudar no servidor sem mudar o documento.
          if (atual.current === tentativa.current.documento) {
            atual.current = resposta.documento; setDocumento(resposta.documento);
          }
          base.current = resposta; setConfirmado(resposta); tentativa.current = null;
        } catch (error) {
          const rejeicao = !resposta && error instanceof ErroTrabalho && error.status === 400;
          if (rejeicao) {
            // Rejeição confirmada não é recibo incerto: a correção deve gerar outro comando.
            const documentoRejeitado = tentativa.current?.documento;
            tentativa.current = null;
            if (atual.current !== documentoRejeitado) continue;
          }
          const versao = error instanceof ErroTrabalho && error.status === 409;
          bloqueio.current = versao ? "conflito" : rejeicao ? "rejeicao" : "incerteza";
          setSituacao("SEM_CONFIRMACAO");
          setErro(versao ? mensagemConflito
            : error instanceof ErroTrabalho ? error.message : "Não recebemos a confirmação do salvamento. Seus campos continuam nesta tela; mantenha-a aberta e use Tentar salvar novamente.");
          return false;
        }
      }
      setSituacao("CONFIRMADO"); return true;
    })();
    executando.current = trabalho;
    try { return await trabalho; } finally { executando.current = null; }
  }, [token, inicial.id, somenteLeitura]);
  useEffect(() => {
    if (somenteLeitura || erro || !diferente()) return;
    const timer = window.setTimeout(() => { void salvar(); }, 600);
    return () => window.clearTimeout(timer);
  }, [documento, erro, salvar, somenteLeitura]);
  useEffect(() => {
    const prevenir = (event: BeforeUnloadEvent) => { if (diferente() || tentativa.current) { event.preventDefault(); event.returnValue = ""; } };
    window.addEventListener("beforeunload", prevenir);
    return () => window.removeEventListener("beforeunload", prevenir);
  }, []);
  async function comparar() {
    if (bloqueio.current !== "conflito") return;
    const consulta = ++comparacao.current;
    setServidor(null);
    try {
      const resposta = await ciclosApi.obter(token, inicial.id);
      if (consulta !== comparacao.current) return;
      setServidor(resposta); setErro(mensagemConflito);
    } catch (error) {
      if (consulta !== comparacao.current) return;
      setErro(error instanceof Error ? error.message : "Não foi possível consultar os dados salvos. Confira sua conexão e tente novamente. Mantenha esta tela aberta se houver alterações.");
    }
  }
  async function reconciliar(manterLocal: boolean) {
    if (!servidor || bloqueio.current !== "conflito") return;
    if (manterLocal && (somenteLeitura || !cicloEditavel(servidor))) return;
    comparacao.current++;
    base.current = servidor; setConfirmado(servidor); tentativa.current = null;
    if (!manterLocal) { atual.current = servidor.documento; setDocumento(servidor.documento); }
    bloqueio.current = null; setErro(""); setServidor(null);
    setSituacao(manterLocal ? "SALVANDO" : "CONFIRMADO");
    if (manterLocal) await salvar(true);
  }
  // Igualdade com uma versão antiga não resolve um envio ou recibo ainda pendente.
  const conflito = bloqueio.current === "conflito";
  const documentoConfirmado = somenteLeitura || (situacao === "CONFIRMADO" && !erro && aindaConfirmado(confirmado));
  return { documento, confirmado, somenteLeitura, documentoConfirmado, confirmadoAtual: () => base.current,
    estado: estadosSalvamento[situacao], erro, conflito, servidor, alterar, salvar, comparar, reconciliar };
}

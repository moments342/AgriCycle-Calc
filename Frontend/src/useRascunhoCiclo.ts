import { useCallback, useEffect, useRef, useState } from "react";
import { ciclosApi, type Ciclo, type DocumentoAgricola, type SalvarCiclo } from "./ciclosApi";
import { ErroTrabalho } from "./trabalhoApi";

const estadosSalvamento = {
  CONFIRMADO: "Salvo no servidor",
  AGUARDANDO: "Alterações aguardando salvamento",
  SALVANDO: "Salvando…",
  SEM_CONFIRMACAO: "Alterações sem confirmação",
};

/** Uma requisição por vez; o recibo incerto é reenviado antes de qualquer edição posterior. */
export function useRascunhoCiclo(token: string, inicial: Ciclo, somenteLeitura: boolean) {
  const [documento, setDocumento] = useState(inicial.documento);
  const [confirmado, setConfirmado] = useState(inicial);
  const [situacao, setSituacao] = useState<keyof typeof estadosSalvamento>("CONFIRMADO");
  const [erro, setErro] = useState("");
  const [conflito, setConflito] = useState(false);
  const [servidor, setServidor] = useState<Ciclo | null>(null);
  const atual = useRef(inicial.documento), base = useRef(inicial);
  const tentativa = useRef<SalvarCiclo | null>(null), executando = useRef<Promise<boolean> | null>(null);
  const bloqueado = useRef(false), sessao = useRef(crypto.randomUUID());
  const rejeitado = useRef(false);
  const diferente = () => JSON.stringify(atual.current) !== JSON.stringify(base.current.documento);
  function alterar(proximo: DocumentoAgricola) {
    atual.current = proximo; setDocumento(proximo);
    if (rejeitado.current) { rejeitado.current = false; bloqueado.current = false; setErro(""); }
    // Desfazer uma edição antes do envio recupera o documento já confirmado.
    // Um comando em andamento ou com recibo incerto ainda precisa de confirmação.
    if (!bloqueado.current) setSituacao(!diferente() && !tentativa.current && !executando.current ? "CONFIRMADO" : "AGUARDANDO");
  }
  const salvar = useCallback(async (repetir = false): Promise<boolean> => {
    if (somenteLeitura) return true;
    if (executando.current) return executando.current;
    if (bloqueado.current && !repetir) return false;
    bloqueado.current = false; rejeitado.current = false; setErro("");
    const trabalho = (async () => {
      while (tentativa.current || diferente()) {
        tentativa.current ??= { documento: atual.current, versaoEsperada: base.current.versao, sessaoEdicao: sessao.current, chaveIdempotente: crypto.randomUUID() };
        setSituacao("SALVANDO");
        try {
          const resposta = await ciclosApi.salvar(token, inicial.id, tentativa.current);
          // Adota a representação confirmada se nenhuma edição ocorreu durante a chamada.
          // A ordem dos campos JSON pode mudar no servidor sem mudar o documento.
          if (atual.current === tentativa.current.documento) {
            atual.current = resposta.documento; setDocumento(resposta.documento);
          }
          base.current = resposta; setConfirmado(resposta); tentativa.current = null;
        } catch (error) {
          if (error instanceof ErroTrabalho && error.status === 400) {
            // Rejeição confirmada não é recibo incerto: a correção deve gerar outro comando.
            const documentoRejeitado = tentativa.current?.documento;
            tentativa.current = null;
            if (atual.current !== documentoRejeitado) continue;
            rejeitado.current = true;
          }
          const versao = error instanceof ErroTrabalho && error.status === 409;
          bloqueado.current = true; setConflito(versao); setSituacao("SEM_CONFIRMACAO");
          setErro(versao ? "Outra aba alterou este Ciclo. Seus campos continuam nesta tela; use Comparar com o servidor para escolher quais dados manter."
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
    try { setServidor(await ciclosApi.obter(token, inicial.id)); }
    catch (error) { setErro(error instanceof Error ? error.message : "Não foi possível consultar os dados salvos. Confira sua conexão e tente novamente; mantenha esta tela aberta se houver alterações."); }
  }
  async function reconciliar(manterLocal: boolean) {
    if (!servidor) return;
    base.current = servidor; setConfirmado(servidor); tentativa.current = null;
    if (!manterLocal) { atual.current = servidor.documento; setDocumento(servidor.documento); }
    bloqueado.current = false; setErro(""); setConflito(false); setServidor(null);
    setSituacao(manterLocal ? "SALVANDO" : "CONFIRMADO");
    if (manterLocal) await salvar(true);
  }
  // Igualdade com uma versão antiga não resolve um envio ou recibo ainda pendente.
  const documentoConfirmado = somenteLeitura || (situacao === "CONFIRMADO" && !erro && !conflito && !tentativa.current && !diferente());
  return { documento, confirmado, documentoConfirmado, confirmadoAtual: () => base.current,
    estado: estadosSalvamento[situacao], erro, conflito, servidor, alterar, salvar, comparar, reconciliar };
}

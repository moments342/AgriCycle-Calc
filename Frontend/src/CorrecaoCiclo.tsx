import { useRef, useState } from "react";
import { ciclosApi, documentoPrecisaMigracao, type Ciclo } from "./ciclosApi";
import { Dialogo } from "./Organizacao";
import { ErroTrabalho } from "./trabalhoApi";
import { IconeInventario } from "./IconeInventario";

type Acao = "reabrir" | "recalcular" | "descartar" | "restaurar" | "migrar";
const textos: Record<Acao, { nome: string; confirmar: string; explicacao: string }> = {
  reabrir: { nome: "Reabrir", confirmar: "Confirmar reabertura", explicacao: "O Ciclo voltará ao preenchimento. Seus resultados sairão da prévia e continuarão disponíveis no histórico." },
  recalcular: { nome: "Recalcular", confirmar: "Confirmar recálculo", explicacao: "Serão recalculados os resultados desatualizados ou pendentes e seus dependentes. Resultados independentes atuais serão preservados. O Ciclo continuará concluído." },
  descartar: { nome: "Descartar", confirmar: "Confirmar descarte", explicacao: "O Ciclo ficará fora da Revisão ativa. Seus dados e histórico serão preservados e você poderá restaurá-lo." },
  restaurar: { nome: "Restaurar", confirmar: "Confirmar restauração", explicacao: "O Ciclo voltará ao preenchimento. Confira os dados antes de concluir novamente." },
  migrar: { nome: "Atualizar documento", confirmar: "Confirmar atualização do documento", explicacao: "O documento será atualizado para permitir a edição. Os dados anteriores serão preservados. Campos que exigem decisão continuarão pendentes; nenhum resultado será calculado." },
};
export function CorrecaoCiclo({ token, ciclo, revisaoVersao, onSalvo, onRecalculo }: {
  token: string; ciclo: Ciclo; revisaoVersao: number; onSalvo: () => void; onRecalculo: () => void;
}) {
  const [acao, setAcao] = useState<Acao | null>(null), [ocupado, setOcupado] = useState(false), [erro, setErro] = useState(""), [conflito, setConflito] = useState(false);
  const chave = useRef("");
  const acoes: Acao[] = ciclo.estado === "CONCLUIDO" ? ["reabrir", "recalcular"] : ciclo.estado === "DESCARTADO" ? ["restaurar"] : documentoPrecisaMigracao(ciclo.documento) ? ["migrar", "descartar"] : ["descartar"];
  async function executar() {
    if (!acao || conflito) return;
    setOcupado(true); setErro("");
    try {
      const comando = { versaoEsperada: ciclo.versao, chaveIdempotente: chave.current };
      if (acao === "recalcular") await ciclosApi.recalcular(token, ciclo.id, { ...comando, revisaoVersaoEsperada: revisaoVersao });
      else await ciclosApi[acao](token, ciclo.id, comando);
      setAcao(null); if (acao === "recalcular") onRecalculo(); else onSalvo();
    } catch (e) { setErro(e instanceof Error ? e.message : "Não recebemos a confirmação. Mantenha esta tela aberta e confirme novamente para conferir o resultado da mesma tentativa."); setConflito(e instanceof ErroTrabalho && e.status === 409); }
    finally { setOcupado(false); }
  }
  return <>
    {acoes.map(a => <button key={a} className={`mt-cycle-row-action${a === "descartar" ? " mt-cycle-row-discard" : ""}`} aria-label={`${textos[a].nome} Ciclo ${ciclo.numero}`} onClick={() => { chave.current = crypto.randomUUID(); setAcao(a); setErro(""); setConflito(false); }}>{a === "descartar" && <IconeInventario nome="trash" />}{textos[a].nome}</button>)}
    {acao && <Dialogo titulo={`${textos[acao].nome} Ciclo ${ciclo.numero}`} ocupado={ocupado} onFechar={() => setAcao(null)}>
      <p>{textos[acao].explicacao}</p>{erro && <p role="alert" className="mt-error">{erro}</p>}
      {conflito ? <button onClick={() => { setAcao(null); onSalvo(); }}>Recarregar Ciclos</button> : <button className="mt-primary" disabled={ocupado} onClick={() => void executar()}>{textos[acao].confirmar}</button>}
    </Dialogo>}
  </>;
}

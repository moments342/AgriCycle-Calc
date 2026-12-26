import { useRef, useState } from "react";
import { ciclosApi, documentoPrecisaMigracao, type Ciclo } from "./ciclosApi";
import { Dialogo } from "./Organizacao";
import { ErroTrabalho } from "./trabalhoApi";
import { IconeInventario } from "./IconeInventario";

type Acao = "descartar" | "restaurar" | "migrar";
const textos: Record<Acao, { nome: string; confirmar: string; explicacao: string }> = {
  descartar: { nome: "Descartar", confirmar: "Confirmar descarte", explicacao: "O Ciclo ficará fora da Revisão ativa. Seus dados e histórico serão preservados e você poderá restaurá-lo." },
  restaurar: { nome: "Restaurar", confirmar: "Confirmar restauração", explicacao: "O Ciclo voltará a fazer parte da Revisão. Confira os dados e as pendências de preenchimento." },
  migrar: { nome: "Atualizar documento", confirmar: "Confirmar atualização do documento", explicacao: "O documento será atualizado para permitir a edição. Os dados anteriores serão preservados. Campos que exigem decisão continuarão pendentes." },
};
export function CorrecaoCiclo({ token, ciclo, onSalvo }: {
  token: string; ciclo: Ciclo; onSalvo: () => void;
}) {
  const [acao, setAcao] = useState<Acao | null>(null), [ocupado, setOcupado] = useState(false), [erro, setErro] = useState(""), [conflito, setConflito] = useState(false);
  const chave = useRef("");
  const acoes: Acao[] = ciclo.estado === "DESCARTADO" ? ["restaurar"] : documentoPrecisaMigracao(ciclo.documento) ? ["migrar", "descartar"] : ["descartar"];
  async function executar() {
    if (!acao || conflito) return;
    setOcupado(true); setErro("");
    try {
      const comando = { versaoEsperada: ciclo.versao, chaveIdempotente: chave.current };
      await ciclosApi[acao](token, ciclo.id, comando);
      setAcao(null); onSalvo();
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

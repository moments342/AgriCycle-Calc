import { BotaoAgricola } from "./ControlesAgricolas";
import { useRef, useState, type RefObject } from "react";
import { Dialogo } from "./Organizacao";

/** Só altera o rascunho após uma escolha explícita e mantém a navegação no grupo. */
export function ConfirmarRemocao({ rotulo, descricao, confirmacao, onRemover, focoAposRemover }: {
  rotulo: string; descricao: string; confirmacao: string; onRemover: () => void; focoAposRemover: RefObject<HTMLElement>;
}) {
  const [aberto, setAberto] = useState(false);
  const acionador = useRef<HTMLButtonElement>(null), confirmada = useRef(false);
  return <>
    <BotaoAgricola type="button" ref={acionador} onClick={() => { confirmada.current = false; setAberto(true); }}>{rotulo}</BotaoAgricola>
    {aberto && <Dialogo titulo={rotulo} ocupado={false} onFechar={() => setAberto(false)}
      retornarFoco={() => confirmada.current ? focoAposRemover.current : acionador.current}>
      <p>{descricao}</p>
      <div className="mt-actions"><BotaoAgricola type="button" onClick={() => setAberto(false)}>Manter dados</BotaoAgricola>
        <BotaoAgricola type="button" onClick={() => { confirmada.current = true; onRemover(); setAberto(false); }}>{confirmacao}</BotaoAgricola></div>
    </Dialogo>}
  </>;
}

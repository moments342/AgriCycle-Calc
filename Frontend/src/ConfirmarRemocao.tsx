import { useRef, useState, type RefObject } from "react";
import { Dialogo } from "./Organizacao";

/** Só altera o rascunho após uma escolha explícita e mantém a navegação no grupo. */
export function ConfirmarRemocao({ rotulo, descricao, confirmacao, onRemover, focoAposRemover }: {
  rotulo: string; descricao: string; confirmacao: string; onRemover: () => void; focoAposRemover: RefObject<HTMLElement>;
}) {
  const [aberto, setAberto] = useState(false);
  const acionador = useRef<HTMLButtonElement>(null), confirmada = useRef(false);
  return <>
    <button type="button" ref={acionador} onClick={() => { confirmada.current = false; setAberto(true); }}>{rotulo}</button>
    {aberto && <Dialogo titulo={rotulo} ocupado={false} onFechar={() => setAberto(false)}
      retornarFoco={() => confirmada.current ? focoAposRemover.current : acionador.current}>
      <p>{descricao}</p>
      <div className="mt-actions"><button type="button" onClick={() => setAberto(false)}>Manter dados</button>
        <button type="button" onClick={() => { confirmada.current = true; onRemover(); setAberto(false); }}>{confirmacao}</button></div>
    </Dialogo>}
  </>;
}

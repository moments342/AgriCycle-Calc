import { useId, useRef, useState, type ReactNode } from "react";

/** Ajuda por clique, toque ou teclado; não participa do documento agrícola. */
export function AjudaContextual({ sobre, children }: { sobre: string; children: ReactNode }) {
  const id = useId(), botao = useRef<HTMLButtonElement>(null);
  const [aberta, setAberta] = useState(false);
  function fechar() { setAberta(false); botao.current?.focus(); }
  return <span className="mt-context-help" onKeyDown={e => { if (e.key === "Escape" && aberta) { e.preventDefault(); fechar(); } }}>
    <button type="button" ref={botao} className="mt-context-help-trigger" aria-label={`Ajuda sobre ${sobre}`} aria-expanded={aberta} aria-controls={id} onClick={() => setAberta(v => !v)}>?</button>
    {aberta && <span id={id} role="region" aria-label={`Ajuda: ${sobre}`} className="mt-context-help-content">{children}<button type="button" onClick={fechar}>Fechar ajuda</button></span>}
  </span>;
}

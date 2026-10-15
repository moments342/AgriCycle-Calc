import { useEffect, useId, useLayoutEffect, useRef, useState, type CSSProperties, type ReactNode } from "react";

const useClientLayoutEffect = typeof window === "undefined" ? useEffect : useLayoutEffect;

/** Ajuda por hover, foco de teclado ou toque; não participa do documento agrícola. */
export function AjudaContextual({ sobre, children }: { sobre: string; children: ReactNode }) {
  const id = useId(), botao = useRef<HTMLButtonElement>(null);
  const raiz = useRef<HTMLSpanElement>(null), conteudo = useRef<HTMLSpanElement>(null);
  const [aberta, setAberta] = useState(false);
  const [posicao, setPosicao] = useState<CSSProperties>({ left: 0, top: 0 });
  const [lado, setLado] = useState("abaixo");
  const espera = useRef<ReturnType<typeof setTimeout>>(), ponteiro = useRef("");
  const devolvendoFoco = useRef(false);
  function cancelarEspera() { clearTimeout(espera.current); }
  function abrir() { cancelarEspera(); setAberta(true); }
  function fechar() { cancelarEspera(); setAberta(false); }
  function fecharComFoco() { fechar(); devolvendoFoco.current = true; botao.current?.focus(); devolvendoFoco.current = false; }
  useEffect(() => () => cancelarEspera(), []);

  useClientLayoutEffect(() => {
    if (!aberta) return;
    function posicionar() {
      if (!botao.current || !conteudo.current) return;
      const alvo = botao.current.getBoundingClientRect(), painel = conteudo.current.getBoundingClientRect();
      const margem = 16, intervalo = 12;
      const abaixo = alvo.bottom + intervalo;
      const acima = abaixo + painel.height > window.innerHeight - margem && alvo.top > window.innerHeight - alvo.bottom;
      const top = acima ? alvo.top - painel.height - intervalo : abaixo;
      const left = Math.max(margem, Math.min(alvo.left - 16, window.innerWidth - painel.width - margem));
      setLado(acima ? "acima" : "abaixo");
      setPosicao({
        left,
        top: Math.max(margem, Math.min(top, window.innerHeight - painel.height - margem)),
        "--help-arrow": `${Math.max(18, Math.min(alvo.left + alvo.width / 2 - left, painel.width - 18))}px`,
      } as CSSProperties);
    }
    posicionar();
    window.addEventListener("resize", posicionar);
    window.addEventListener("scroll", posicionar, true);
    return () => { window.removeEventListener("resize", posicionar); window.removeEventListener("scroll", posicionar, true); };
  }, [aberta, children]);

  useEffect(() => {
    if (!aberta) return;
    function sair(evento: Event) {
      if (evento.target instanceof Node && !raiz.current?.contains(evento.target)) fechar();
    }
    document.addEventListener("pointerdown", sair);
    document.addEventListener("focusin", sair);
    return () => { document.removeEventListener("pointerdown", sair); document.removeEventListener("focusin", sair); };
  }, [aberta]);

  return <span ref={raiz} className="mt-context-help"
    onPointerEnter={e => { if (e.pointerType !== "touch") { cancelarEspera(); espera.current = setTimeout(() => setAberta(true), 350); } }}
    onPointerLeave={e => { if (e.pointerType !== "touch") { cancelarEspera(); if (!raiz.current?.contains(document.activeElement) || !botao.current?.matches(":focus-visible")) espera.current = setTimeout(() => setAberta(false), 180); } }}
    onFocus={e => { if (!devolvendoFoco.current && e.target === botao.current && botao.current.matches(":focus-visible")) abrir(); }}
    onKeyDown={e => { if (e.key === "Escape") { e.preventDefault(); e.stopPropagation(); fecharComFoco(); } }}>
    <button type="button" ref={botao} className="mt-context-help-trigger" aria-label={`Ajuda sobre ${sobre}`} aria-expanded={aberta} aria-controls={aberta ? id : undefined} aria-describedby={aberta ? `${id}-texto` : undefined}
      onPointerDown={e => { ponteiro.current = e.pointerType; }} onClick={e => { if (e.detail === 0) abrir(); else if (ponteiro.current === "touch") { cancelarEspera(); setAberta(v => !v); } }}><span className="mt-context-help-icon" aria-hidden="true">?</span></button>
    {aberta && <span ref={conteudo} id={id} role="region" aria-label={`Ajuda: ${sobre}`} className="mt-context-help-content" data-lado={lado} style={posicao}>
      <span className="mt-context-help-scroll"><span id={`${id}-texto`} className="mt-context-help-text">{children}</span><button type="button" className="mt-context-help-close" onClick={fecharComFoco}>Fechar ajuda</button></span>
    </span>}
  </span>;
}

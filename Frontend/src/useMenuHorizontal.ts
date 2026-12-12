import { useEffect, useRef } from "react";

// Rola apenas a faixa de botões, sem trocar a seleção nem deslocar a página.
export function useMenuHorizontal(secao: string, item?: string) {
  const ref = useRef<HTMLElement>(null);
  useEffect(() => {
    const nav = ref.current;
    if (!nav) return;
    const revelar = () => {
      if (nav.scrollWidth <= nav.clientWidth) return;
      const botao = nav.querySelector<HTMLElement>("button:focus-visible") ?? nav.querySelector<HTMLElement>("button[aria-current]");
      if (!botao) return;
      const faixa = nav.getBoundingClientRect(), atual = botao.getBoundingClientRect();
      const margem = 6; // Inclui o contorno de foco.
      if (atual.left < faixa.left + margem) nav.scrollLeft += atual.left - faixa.left - margem;
      else if (atual.right > faixa.right - margem) nav.scrollLeft += atual.right - faixa.right + margem;
    };
    const aoFocar = (evento: FocusEvent) => {
      if (evento.target instanceof HTMLButtonElement && evento.target.matches(":focus-visible")) revelar();
    };
    revelar();
    nav.addEventListener("focusin", aoFocar);
    const observer = new ResizeObserver(revelar);
    observer.observe(nav);
    return () => {
      nav.removeEventListener("focusin", aoFocar);
      observer.disconnect();
    };
  }, [secao, item]);
  return ref;
}

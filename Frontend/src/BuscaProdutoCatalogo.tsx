import { useContext, useId, useLayoutEffect, useMemo, useRef, useState, type KeyboardEvent, type RefObject } from "react";
import type { ProdutoIcv } from "./catalogoInsumosIcv";
import { ContextoLeituraAgricola, InputAgricola } from "./ControlesAgricolas";
import { normalizarBusca } from "./formatacaoTrabalho";

export type OpcaoProduto = {
  nome: string;
  rotulo: string;
  referencia?: ProdutoIcv;
  substancias?: string[];
};

export function filtrarProdutos(opcoes: OpcaoProduto[], busca: string) {
  const termo = normalizarBusca(busca);
  const encontrados = opcoes.filter(p => normalizarBusca([
    p.rotulo, p.nome, p.referencia?.nome, ...(p.substancias ?? []),
  ].join(" ")).includes(termo));
  return encontrados.sort((a, b) =>
    Number(normalizarBusca(b.rotulo) === termo) - Number(normalizarBusca(a.rotulo) === termo)
    || a.rotulo.localeCompare(b.rotulo, "pt-BR"));
}

/** O foco permanece na busca. Tab leva direto à opção manual depois da lista. */
export function BuscaProdutoCatalogo({ defensivo, inicial, buscaRef, opcoes, selecionado, selecionar, cancelar }: {
  defensivo?: boolean;
  inicial?: boolean;
  buscaRef: RefObject<HTMLInputElement>;
  opcoes: OpcaoProduto[];
  selecionado: string;
  selecionar: (produto: OpcaoProduto, acionador: HTMLInputElement) => void;
  cancelar?: () => void;
}) {
  const listaId = useId(), buscaId = useId();
  const listaRef = useRef<HTMLUListElement>(null);
  const opcaoAtiva = useRef<HTMLLIElement>(null);
  const leitura = useContext(ContextoLeituraAgricola);
  const [aberto, setAberto] = useState(true);
  const [busca, setBusca] = useState("");
  const [indice, setIndice] = useState(-1);
  const encontrados = useMemo(() => aberto && !leitura ? filtrarProdutos(opcoes, busca) : [], [opcoes, busca, aberto, leitura]);
  const ativo = encontrados[indice];

  useLayoutEffect(() => {
    opcaoAtiva.current?.scrollIntoView({ block: "nearest" });
  }, [indice]);

  function escolher(i: number) {
    if (!buscaRef.current || !encontrados[i]) return;
    setIndice(i);
    selecionar(encontrados[i], buscaRef.current);
  }

  function navegar(evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.nativeEvent.isComposing) return;
    if (evento.key === "Escape") {
      evento.preventDefault();
      evento.stopPropagation();
      if (cancelar) cancelar();
      else {
        setBusca("");
        setIndice(-1);
        setAberto(false);
      }
    } else if (evento.key === "ArrowDown" || evento.key === "ArrowUp") {
      evento.preventDefault();
      setAberto(true);
      const total = aberto ? encontrados.length : opcoes.length;
      if (!total) return;
      const proximo = evento.key === "ArrowDown" ? indice + 1 : indice < 0 ? total - 1 : indice - 1;
      setIndice(Math.max(0, Math.min(total - 1, proximo)));
    } else if (evento.key === "Enter") {
      evento.preventDefault();
      if (!aberto) setAberto(true);
      else if (ativo || encontrados.length === 1) escolher(ativo ? indice : 0);
    }
  }

  return <>
    <label htmlFor={buscaId} className="mt-product-search">{defensivo ? "Buscar no catálogo" : "Buscar produto no catálogo"}</label>
    <InputAgricola id={buscaId} ref={buscaRef} type="text" role="combobox" autoComplete="off"
      data-catalogo-inicial={inicial ? "" : undefined} data-requisito-campo={defensivo ? undefined : "produtoCatalogo"}
      aria-autocomplete="list" aria-expanded={!!encontrados.length} aria-controls={listaId}
      aria-activedescendant={ativo ? `${listaId}-${indice}` : undefined}
      value={busca} placeholder={defensivo ? "Nome comercial ou substância" : "Nome do fertilizante"}
      onClick={() => setAberto(true)} onChange={evento => {
        setBusca(evento.target.value);
        setIndice(-1);
        setAberto(true);
        listaRef.current?.scrollTo({ top: 0 });
      }} onKeyDown={navegar} />
    <ul id={listaId} ref={listaRef} role="listbox" tabIndex={-1} aria-label={defensivo ? "Defensivos do catálogo" : "Fertilizantes do catálogo"}
      className="mt-product-options" hidden={!encontrados.length}>
      {encontrados.map((opcao, i) => <li key={opcao.referencia?.codigo ?? opcao.nome} id={`${listaId}-${i}`} role="option"
        aria-selected={opcao.nome === selecionado || opcao.referencia?.codigo === selecionado}
        data-ativo={i === indice} ref={i === indice ? opcaoAtiva : undefined}
        onMouseDown={evento => evento.preventDefault()} onClick={() => escolher(i)}>{opcao.rotulo}</li>)}
    </ul>
    {aberto && !leitura && !encontrados.length && <p className="mt-product-empty" role="status">
      {defensivo ? "Nenhum defensivo encontrado." : "Nenhum fertilizante encontrado para esta busca."}
    </p>}
  </>;
}

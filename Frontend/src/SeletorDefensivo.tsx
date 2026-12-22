import { useEffect, useId, useLayoutEffect, useRef, useState, type KeyboardEvent, type RefObject } from "react";
import { produtosIcv, rotuloIcv, type ProdutoIcv } from "./catalogoInsumosIcv";
import { classeDaSubstancia, defensivoPorNome, defensivos } from "./defensivosCatalogo";
import { BotaoAgricola, InputAgricola } from "./ControlesAgricolas";
import { IconeInventario } from "./IconeInventario";

const normalizar = (texto: string) => texto.trim().normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("pt-BR");

const referencias = produtosIcv("DEFENSIVO").map(referencia => ({
  nome: referencia.produto ?? referencia.nome,
  rotulo: rotuloIcv(referencia),
  referencia,
}));
const nomesComReferencia = new Set(referencias.map(opcao => normalizar(opcao.nome)));
const opcoes = [
  ...referencias,
  ...defensivos.filter(produto => !nomesComReferencia.has(normalizar(produto.nome)))
    .map(produto => ({ nome: produto.nome, rotulo: produto.nome, referencia: undefined })),
].sort((a, b) => a.rotulo.localeCompare(b.rotulo, "pt-BR")).map(opcao => ({
  ...opcao,
  classes: opcao.referencia?.classe ? [opcao.referencia.classe]
    : defensivoPorNome(opcao.nome)?.principiosAtivos.map(ativo => ativo.classe)
      ?? (opcao.referencia?.substancia ? [classeDaSubstancia(opcao.nome)] : []),
  chave: opcao.referencia?.codigo ?? opcao.nome,
  rotuloNormalizado: normalizar(opcao.rotulo),
  termos: normalizar([
    opcao.rotulo, opcao.nome, opcao.referencia?.nome,
    ...(defensivoPorNome(opcao.nome)?.principiosAtivos.map(ativo => ativo.substancia) ?? []),
  ].join(" ")),
}));

export function SeletorDefensivo({ classe, acionadorRef, rotulo, selecionado, selecionar, informarManual }: {
  classe: ProdutoIcv["classe"];
  acionadorRef: RefObject<HTMLButtonElement>;
  rotulo?: string;
  selecionado: string;
  selecionar: (nome: string, acionador: HTMLElement, referencia?: ProdutoIcv) => void;
  informarManual: (acionador: HTMLButtonElement) => void;
}) {
  const painelId = useId(), listaId = useId(), buscaId = useId();
  const seletorRef = useRef<HTMLDivElement>(null);
  const buscaRef = useRef<HTMLInputElement>(null);
  const listaRef = useRef<HTMLUListElement>(null);
  const opcaoAtiva = useRef<HTMLLIElement>(null);
  const [aberto, setAberto] = useState(false);
  const [busca, setBusca] = useState("");
  const [indiceAtivo, setIndiceAtivo] = useState(-1);
  const filtro = normalizar(busca);
  const encontrados = aberto && classe ? opcoes.filter(opcao => opcao.classes.includes(classe) && opcao.termos.includes(filtro))
    .sort((a, b) => Number(b.rotuloNormalizado === filtro) - Number(a.rotuloNormalizado === filtro)) : [];

  useLayoutEffect(() => {
    if (aberto) buscaRef.current?.focus();
  }, [aberto]);
  useLayoutEffect(() => {
    opcaoAtiva.current?.scrollIntoView({ block: "nearest" });
  }, [indiceAtivo]);
  useEffect(() => {
    if (!aberto) return;
    function fecharAoClicarFora(evento: PointerEvent) {
      if (evento.target instanceof Node && !seletorRef.current?.contains(evento.target)) setAberto(false);
    }
    document.addEventListener("pointerdown", fecharAoClicarFora);
    return () => document.removeEventListener("pointerdown", fecharAoClicarFora);
  }, [aberto]);

  function abrir() {
    setBusca("");
    setIndiceAtivo(-1);
    setAberto(true);
  }

  function escolher(opcao: typeof opcoes[number]) {
    const acionador = acionadorRef.current;
    if (!acionador) return;
    setAberto(false);
    selecionar(opcao.nome, acionador, opcao.referencia);
  }

  function navegar(evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.nativeEvent.isComposing || !encontrados.length) return;
    if (evento.key === "ArrowDown" || evento.key === "ArrowUp") {
      evento.preventDefault();
      const proximo = evento.key === "ArrowDown" ? indiceAtivo + 1
        : indiceAtivo < 0 ? encontrados.length - 1 : indiceAtivo - 1;
      setIndiceAtivo(Math.max(0, Math.min(encontrados.length - 1, proximo)));
    } else if (evento.key === "Enter" && (indiceAtivo >= 0 || encontrados.length === 1)) {
      evento.preventDefault();
      escolher(encontrados[Math.max(0, indiceAtivo)]);
    }
  }

  return <div ref={seletorRef} className="mt-defensivo-picker" onBlur={evento => {
    if (evento.relatedTarget && !evento.currentTarget.contains(evento.relatedTarget)) setAberto(false);
  }} onKeyDown={evento => {
    if (aberto && evento.key === "Escape" && !evento.nativeEvent.isComposing) {
      evento.preventDefault();
      evento.stopPropagation();
      setAberto(false);
      acionadorRef.current?.focus();
    }
  }}>
    <BotaoAgricola ref={acionadorRef} disabled={!classe} type="button" className="mt-defensivo-trigger" data-catalogo-inicial=""
      data-requisito-campo="produtoCatalogo" aria-expanded={aberto} aria-controls={aberto ? painelId : undefined}
      onClick={() => aberto ? setAberto(false) : abrir()} onKeyDown={evento => {
        if (!aberto && evento.key === "ArrowDown") {
          evento.preventDefault();
          abrir();
        }
      }}>
      <span>{rotulo || "Selecionar defensivo"}</span><IconeInventario nome="chevron" />
    </BotaoAgricola>
    {aberto && <div id={painelId} className="mt-defensivo-dropdown">
      <label htmlFor={buscaId} className="mt-defensivo-busca">Buscar no catálogo</label>
      <InputAgricola id={buscaId} ref={buscaRef} type="text" role="combobox" autoComplete="off"
        aria-autocomplete="list" aria-expanded="true" aria-controls={listaId}
        aria-activedescendant={indiceAtivo >= 0 ? `${listaId}-${indiceAtivo}` : undefined}
        value={busca} placeholder="Nome comercial ou substância" onChange={evento => {
          setBusca(evento.target.value);
          setIndiceAtivo(-1);
          listaRef.current?.scrollTo({ top: 0 });
        }} onKeyDown={navegar} />
      <ul id={listaId} ref={listaRef} role="listbox" aria-label="Defensivos do catálogo" className="mt-defensivo-options"
        hidden={!encontrados.length}>
        {encontrados.map((opcao, indice) => <li key={opcao.chave} id={`${listaId}-${indice}`} role="option"
          aria-selected={opcao.chave === selecionado} data-ativo={indice === indiceAtivo}
          ref={indice === indiceAtivo ? opcaoAtiva : undefined}
          onMouseDown={evento => evento.preventDefault()} onClick={() => escolher(opcao)}>{opcao.rotulo}</li>)}
      </ul>
      {!encontrados.length && <p className="mt-defensivo-vazio" role="status">Nenhum defensivo encontrado.</p>}
      <BotaoAgricola type="button" className="mt-defensivo-manual" onClick={() => {
        const acionador = acionadorRef.current;
        if (!acionador) return;
        setAberto(false);
        informarManual(acionador);
      }}>Informar produto manualmente</BotaoAgricola>
    </div>}
  </div>;
}

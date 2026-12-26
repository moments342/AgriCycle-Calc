import { useEffect, useId, useLayoutEffect, useMemo, useRef, useState, type RefObject } from "react";
import { produtosIcv, rotuloIcv, type ProdutoIcv } from "./catalogoInsumosIcv";
import { classeDaSubstancia, defensivoPorNome, defensivos } from "./defensivosCatalogo";
import { BuscaProdutoCatalogo, type OpcaoProduto } from "./BuscaProdutoCatalogo";
import { BotaoAgricola } from "./ControlesAgricolas";
import { IconeInventario } from "./IconeInventario";
import { normalizarBusca as normalizar } from "./formatacaoTrabalho";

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
].map(opcao => ({
  ...opcao,
  classes: opcao.referencia?.classe ? [opcao.referencia.classe]
    : defensivoPorNome(opcao.nome)?.principiosAtivos.map(ativo => ativo.classe)
      ?? (opcao.referencia?.substancia ? [classeDaSubstancia(opcao.nome)] : []),
  substancias: defensivoPorNome(opcao.nome)?.principiosAtivos.map(ativo => ativo.substancia),
}));

export function SeletorDefensivo({ classe, acionadorRef, rotulo, selecionado, selecionar, informarManual }: {
  classe: ProdutoIcv["classe"];
  acionadorRef: RefObject<HTMLButtonElement>;
  rotulo?: string;
  selecionado: string;
  selecionar: (nome: string, acionador: HTMLElement, referencia?: ProdutoIcv) => void;
  informarManual: (acionador: HTMLButtonElement) => void;
}) {
  const painelId = useId();
  const seletorRef = useRef<HTMLDivElement>(null);
  const buscaRef = useRef<HTMLInputElement>(null);
  const [aberto, setAberto] = useState(false);
  const disponiveis = useMemo(() => classe ? opcoes.filter(opcao => opcao.classes.includes(classe)) : [], [classe]);

  useLayoutEffect(() => {
    if (aberto) buscaRef.current?.focus();
  }, [aberto]);
  useEffect(() => {
    if (!aberto) return;
    function fecharAoClicarFora(evento: PointerEvent) {
      if (evento.target instanceof Node && !seletorRef.current?.contains(evento.target)) setAberto(false);
    }
    document.addEventListener("pointerdown", fecharAoClicarFora);
    return () => document.removeEventListener("pointerdown", fecharAoClicarFora);
  }, [aberto]);

  function escolher(opcao: OpcaoProduto) {
    const acionador = acionadorRef.current;
    if (!acionador) return;
    setAberto(false);
    selecionar(opcao.nome, acionador, opcao.referencia);
  }

  function cancelar() {
    setAberto(false);
    acionadorRef.current?.focus();
  }

  return <div ref={seletorRef} className="mt-defensivo-picker" onBlur={evento => {
    if (evento.relatedTarget && !evento.currentTarget.contains(evento.relatedTarget)) setAberto(false);
  }} onKeyDown={evento => {
    if (aberto && evento.key === "Escape" && !evento.nativeEvent.isComposing) {
      evento.preventDefault();
      evento.stopPropagation();
      cancelar();
    }
  }}>
    <BotaoAgricola ref={acionadorRef} disabled={!classe} type="button" className="mt-defensivo-trigger" data-catalogo-inicial=""
      data-requisito-campo="produtoCatalogo" aria-expanded={aberto} aria-controls={aberto ? painelId : undefined}
      onClick={() => setAberto(!aberto)} onKeyDown={evento => {
        if (!aberto && evento.key === "ArrowDown") {
          evento.preventDefault();
          setAberto(true);
        }
      }}>
      <span>{rotulo || "Selecionar defensivo"}</span><IconeInventario nome="chevron" />
    </BotaoAgricola>
    {aberto && <div id={painelId} className="mt-defensivo-dropdown">
      <BuscaProdutoCatalogo defensivo buscaRef={buscaRef} opcoes={disponiveis}
        selecionado={selecionado} selecionar={escolher} cancelar={cancelar} />
      <BotaoAgricola type="button" className="mt-product-manual" onClick={() => {
        const acionador = acionadorRef.current;
        if (!acionador) return;
        setAberto(false);
        informarManual(acionador);
      }}>Informar produto manualmente</BotaoAgricola>
    </div>}
  </div>;
}

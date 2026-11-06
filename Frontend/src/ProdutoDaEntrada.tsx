import { InputAgricola, SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { useId, useLayoutEffect, useRef, useState } from "react";
import type { EntradaAgricola } from "./ciclosApi";
import { tiposEntrada } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { rotuloFertilizante, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { Dialogo } from "./Organizacao";

const tiposCorretivo = {
  CALCARIO_DOLOMITICO: "Calcário dolomítico",
  CALCARIO_NAO_DOLOMITICO: "Calcário não dolomítico",
};

export function ProdutoDaEntrada({ item, contexto, alterar, focoQuantidade }: {
  item: EntradaAgricola; contexto: ContextoInventario; alterar: (item: EntradaAgricola) => void;
  focoQuantidade: () => HTMLInputElement | null;
}) {
  const catalogo = contexto.catalogos.fertilizantes?.dados ?? [];
  const permiteCatalogo = item.tipo === "FERTILIZANTE_MINERAL";
  const conhecido = permiteCatalogo ? encontrarComposicaoCatalogada(catalogo, item.produto) : undefined;
  const [busca, setBusca] = useState(""), [escolhendo, setEscolhendo] = useState(!item.produto);
  const [manual, setManual] = useState(!!item.produto && !conhecido);
  const [troca, setTroca] = useState<EntradaAgricola | null>(null);
  const buscaRef = useRef<HTMLInputElement>(null), manualRef = useRef<HTMLInputElement>(null), trocarRef = useRef<HTMLButtonElement>(null);
  const focoPendente = useRef<"quantidade" | "busca" | "produto" | "manual" | null>(null);
  const origemTroca = useRef<HTMLElement | null>(null), trocaConfirmada = useRef(false);
  const tipoId = useId(), tipoCorretivoId = useId();
  const mostrarManual = !permiteCatalogo || manual || (!escolhendo && !conhecido && !!item.produto);
  useLayoutEffect(() => {
    if (!focoPendente.current) return;
    const destino = focoPendente.current === "quantidade" ? focoQuantidade()
      : focoPendente.current === "busca" ? buscaRef.current
      : focoPendente.current === "manual" ? manualRef.current : trocarRef.current ?? manualRef.current;
    focoPendente.current = null;
    destino?.focus();
  });
  function solicitarTroca(proxima: EntradaAgricola, acionador: HTMLElement) {
    origemTroca.current = acionador; trocaConfirmada.current = false; setTroca(proxima);
  }
  function informarManual(acionador: HTMLButtonElement) {
    if (conhecido) solicitarTroca({ id: item.id, produto: "", tipo: item.tipo, quantidade: item.quantidade, declaracao: item.declaracao }, acionador);
    else { focoPendente.current = "manual"; setManual(true); }
  }
  function mudarTipo(tipo: EntradaAgricola["tipo"]) {
    if (tipo === item.tipo) return;
    alterar({ ...item, tipo });
    setBusca(""); setEscolhendo(!item.produto); setManual(!!item.produto);
  }
  const normalizar = (texto: string) => texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase();
  const encontrados = catalogo.filter(p => normalizar(`${rotuloFertilizante(p.nome)} ${p.nome}`).includes(normalizar(busca)));
  function escolher(produto: string, acionador: HTMLButtonElement) {
    if (!permiteCatalogo) return;
    const proxima: EntradaAgricola = { id: item.id, produto, tipo: "FERTILIZANTE_MINERAL", quantidade: item.quantidade, declaracao: item.declaracao };
    if (produto === item.produto && item.tipo === proxima.tipo) { focoPendente.current = "quantidade"; setEscolhendo(false); return; }
    if (item.produto || item.mineral || item.esterco || item.vinhaca || item.co2Fossil || item.metais || item.pestLci) solicitarTroca(proxima, acionador);
    else { focoPendente.current = "quantidade"; alterar(proxima); setEscolhendo(false); setManual(false); }
  }
  return <section className="mt-product-choice" aria-label="Produto da entrada">
    <div className="mt-product-type"><label><span id={tipoId}>Tipo de entrada</span><SelectAgricola aria-labelledby={tipoId} value={item.tipo} onChange={e => mudarTipo(e.target.value as EntradaAgricola["tipo"])}>{Object.entries(tiposEntrada).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}</SelectAgricola></label></div>
    <div className="mt-product-fields">{item.tipo === "CORRETIVO" ? <>
      <div className="mt-form-grid">
        <label>Nome do produto<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240} value={item.produto} onChange={e => alterar({ ...item, produto: e.target.value })} /></label>
        <label><span id={tipoCorretivoId}>Tipo de corretivo</span><SelectAgricola aria-labelledby={tipoCorretivoId} data-requisito-campo="co2Fossil.tipo" value={item.co2Fossil?.tipo || ""} onChange={e => alterar({ ...item, co2Fossil: { ...item.co2Fossil, tipo: e.target.value } })}>
          <option value="">Selecione</option>{Object.entries(tiposCorretivo).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}<option value="NAO_FONTE_CO2_FOSSIL">Não é fonte de CO₂ fóssil</option>
        </SelectAgricola></label>
      </div>
      {item.co2Fossil?.fonte && <details><summary>Origem registrada</summary><p>{item.co2Fossil.fonte}</p></details>}
    </> : conhecido && !escolhendo ? <><span className="mt-product-label">Produto</span><div className="mt-product-selected"><div><strong>{rotuloFertilizante(conhecido.nome)}</strong><p>{tiposEntrada[item.tipo]} · catálogo da Revisão</p></div>
      <BotaoAgricola ref={trocarRef} onClick={() => { focoPendente.current = "busca"; setEscolhendo(true); setManual(false); }}>Trocar produto</BotaoAgricola></div></>
      : <>
        {!mostrarManual && <><label>Buscar produto no catálogo<InputAgricola ref={buscaRef} type="search" data-requisito-campo="produtoCatalogo" value={busca} onChange={e => setBusca(e.target.value)} placeholder="Nome do fertilizante" /></label>
          <ul className="mt-product-options" aria-label="Produtos do catálogo">{encontrados.map(p => <li key={p.nome}><BotaoAgricola onClick={e => escolher(p.nome, e.currentTarget)}>{rotuloFertilizante(p.nome)}</BotaoAgricola></li>)}</ul>
          {!encontrados.length && <p>Nenhum fertilizante encontrado para esta busca.</p>}
          <div className="mt-actions mt-content-actions"><BotaoAgricola onClick={e => informarManual(e.currentTarget)}>Produto não encontrado · informar manualmente</BotaoAgricola>
          {item.produto && <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "produto"; setEscolhendo(false); }}>Manter produto atual</BotaoAgricola>}</div>
        </>}
        {mostrarManual && <><div className="mt-form-grid"><label>Produto ou operação<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240} value={item.produto} onChange={e => alterar({ ...item, produto: e.target.value })} /></label></div>
          {permiteCatalogo && <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "busca"; setManual(false); setEscolhendo(true); }}>Buscar no catálogo de fertilizantes</BotaoAgricola>}</>}
      </>}</div>
    {troca && <Dialogo titulo="Trocar produto da aplicação" ocupado={false} onFechar={() => setTroca(null)}
      retornarFoco={() => trocaConfirmada.current ? troca.produto ? focoQuantidade() : manualRef.current : origemTroca.current}>
      <p>O produto passará de “{rotuloProdutoEntrada(item) || "Não informado"}” para “{rotuloProdutoEntrada(troca) || "Produto manual"}”.</p>
      <p>Grupo, composição manual, classificações, densidades, teores e resultados externos desta aplicação serão substituídos pelos dados do novo produto. Confira seus complementos. Quantidade, unidade e situação serão preservadas.</p>
      <div className="mt-actions"><BotaoAgricola onClick={() => setTroca(null)}>Manter produto atual</BotaoAgricola><BotaoAgricola className="mt-primary" onClick={() => { trocaConfirmada.current = true; alterar(troca); setTroca(null); setEscolhendo(!troca.produto); setManual(!troca.produto); }}>Confirmar troca de produto</BotaoAgricola></div>
    </Dialogo>}
  </section>;
}

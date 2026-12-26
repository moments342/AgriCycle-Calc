import { InputAgricola, SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { useId, useLayoutEffect, useRef, useState } from "react";
import type { EntradaAgricola, TipoInsumo } from "./ciclosApi";
import { classesDefensivo, materiaisPlantio, tiposEntrada, tiposInsumo } from "./ciclosApi";
import { classeDaSubstancia, classeDoDefensivo, defensivos } from "./defensivosCatalogo";
import type { ContextoInventario } from "./trabalhoApi";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { rotuloFertilizante, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { Dialogo } from "./Organizacao";
import { fonteIcv, produtoIcv, produtosIcv, rotuloIcv, unidadesIcv, type ProdutoIcv } from "./catalogoInsumosIcv";
import { unidadesAplicacao } from "./AplicacoesAgricolas";
import { SeletorDefensivo } from "./SeletorDefensivo";
import { normalizarBusca } from "./formatacaoTrabalho";

const tiposCorretivo = {
  CALCARIO_DOLOMITICO: "Calcário dolomítico",
  CALCARIO_NAO_DOLOMITICO: "Calcário não dolomítico",
};

export function ProdutoDaEntrada({ item, contexto, alterar, focoQuantidade, tiposSugeridos }: {
  item: EntradaAgricola; contexto: ContextoInventario; alterar: (item: EntradaAgricola) => void;
  focoQuantidade: () => HTMLInputElement | null;
  tiposSugeridos?: readonly TipoInsumo[];
}) {
  const buscaDefensivo = item.tipo === "DEFENSIVO";
  const agua = item.tipo === "AGUA";
  const catalogo = contexto.catalogos.fertilizantes?.dados ?? [];
  const referencias = produtosIcv(item.tipo);
  const referencia = produtoIcv(item.referenciaIcv);
  const classe = item.classeDefensivo ?? referencia?.classe ?? classeDoDefensivo(item.produto)
    ?? (referencia?.substancia ? classeDaSubstancia(referencia.nome) : undefined);
  const mineral = item.tipo === "FERTILIZANTE_MINERAL";
  const permiteCatalogo = mineral || buscaDefensivo;
  const conhecido = mineral ? encontrarComposicaoCatalogada(catalogo, item.produto) : undefined;
  const nomeCatalogado = conhecido?.nome ?? referencia?.nome ?? (buscaDefensivo && defensivos.find(d => d.nome === item.produto)?.nome) ?? "";
  const [busca, setBusca] = useState(""), [escolhendo, setEscolhendo] = useState(!item.produto);
  const [manual, setManual] = useState(!!item.produto && !nomeCatalogado);
  const [confirmacao, setConfirmacao] = useState<{ entrada: EntradaAgricola; mudandoClasse: boolean } | null>(null);
  const troca = confirmacao?.entrada;
  const dadosRetirados = troca ? [
    item.mineral && item.mineral !== troca.mineral && "dados do fertilizante",
    item.esterco && item.esterco !== troca.esterco && "dados do esterco",
    item.vinhaca && item.vinhaca !== troca.vinhaca && "dados da vinhaça",
    item.metais && item.metais !== troca.metais && "teores de metais",
    item.co2Fossil && item.co2Fossil !== troca.co2Fossil && "classificação de CO₂ fóssil",
    item.pestLci?.length && item.pestLci !== troca.pestLci && "resultados PestLCI",
    item.composicaoResiduo && item.composicaoResiduo !== troca.composicaoResiduo && "composição do resíduo",
  ].filter(Boolean) : [];
  const buscaRef = useRef<HTMLInputElement>(null), manualRef = useRef<HTMLInputElement>(null), trocarRef = useRef<HTMLButtonElement>(null);
  const focoPendente = useRef<"quantidade" | "busca" | "produto" | "manual" | null>(null);
  const origemTroca = useRef<HTMLElement | null>(null), trocaConfirmada = useRef(false);
  const tipoId = useId(), tipoCorretivoId = useId(), referenciaId = useId();
  const materialId = useId(), classeId = useId();
  const mostrarManual = !permiteCatalogo || manual || (!escolhendo && !nomeCatalogado && !!item.produto);
  useLayoutEffect(() => {
    if (!focoPendente.current) return;
    const destino = focoPendente.current === "quantidade" ? focoQuantidade()
      : focoPendente.current === "busca" ? buscaRef.current
      : focoPendente.current === "manual" ? manualRef.current : trocarRef.current ?? manualRef.current;
    focoPendente.current = null;
    destino?.focus();
  });
  function solicitarTroca(proxima: EntradaAgricola, acionador: HTMLElement, mudandoClasse = false) {
    origemTroca.current = acionador;
    trocaConfirmada.current = false;
    setConfirmacao({ entrada: proxima, mudandoClasse });
  }
  function informarManual(acionador: HTMLButtonElement) {
    if (nomeCatalogado) solicitarTroca({ id: item.id, produto: "", tipo: item.tipo, classeDefensivo: buscaDefensivo ? classe : undefined, quantidade: item.quantidade, declaracao: item.declaracao }, acionador);
    else { focoPendente.current = "manual"; setManual(true); }
  }
  function mudarTipo(tipo: TipoInsumo, acionador: HTMLElement) {
    if (tipo === item.tipo) return;
    const tipoResiduo = tipo === "CINZAS_CANA" || tipo === "TORTA_FILTRO" || (!!tiposSugeridos && tipo === "VINHACA");
    const eraResiduo = item.tipo === "CINZAS_CANA" || item.tipo === "TORTA_FILTRO" || (!!tiposSugeridos && item.tipo === "VINHACA");
    const limparProduto = tipo === "AGUA" || agua || tipo === "DEFENSIVO" || buscaDefensivo;
    const sugerirResiduo = tipoResiduo && (!item.produto || (eraResiduo && item.produto === tiposEntrada[item.tipo]));
    const produto = limparProduto ? "" : sugerirResiduo ? tiposEntrada[tipo] : item.produto;
    // As unidades de contagem são oferecidas para mudas. Trocar o tipo não converte uma dose informada.
    const unidades = unidadesAplicacao(tipo, tipo === "SEMENTE" ? item.materialPlantio : undefined);
    const quantidade = tiposSugeridos && !item.quantidade.valor && !unidades.includes(item.quantidade.unidade)
      ? { ...item.quantidade, unidade: unidades[0] } : item.quantidade;
    const proxima = { ...item, tipo, produto, quantidade,
      referenciaIcv: undefined,
      mineral: referencia?.tipo === "FERTILIZANTE_MINERAL" ? undefined : item.mineral,
      co2Fossil: referencia?.tipo === "CORRETIVO" || referencia?.tipo === "FERTILIZANTE_MINERAL" ? undefined : item.co2Fossil,
      metais: referencia?.tipo === "CORRETIVO" || referencia?.tipo === "FERTILIZANTE_MINERAL" ? undefined : item.metais,
      materialPlantio: tipo === "SEMENTE" ? item.materialPlantio : undefined,
      classeDefensivo: tipo === "DEFENSIVO" ? classeDoDefensivo(produto) : undefined,
      composicaoResiduo: undefined };
    if ((limparProduto && item.produto) || item.pestLci?.length || Object.values(item.composicaoResiduo ?? {}).some(Boolean)
        || (referencia && (item.co2Fossil || item.mineral || item.metais))) {
      solicitarTroca({ ...proxima, pestLci: undefined }, acionador);
      return;
    }
    alterar(proxima);
    setBusca(""); setEscolhendo(!produto); setManual(!!produto);
  }
  const opcoesMinerais = mineral ? [
    ...catalogo.map(p => ({
      nome: p.nome, rotulo: rotuloFertilizante(p.nome),
      referencia: referencias.find(r => encontrarComposicaoCatalogada([p], r.nome)),
    })),
    ...referencias.filter(r => !encontrarComposicaoCatalogada(catalogo, r.nome))
      .map(r => ({ nome: r.nome, rotulo: rotuloIcv(r), referencia: r })),
  ] : [];
  const termo = normalizarBusca(busca);
  const encontrados = opcoesMinerais.filter(p => normalizarBusca(`${p.rotulo} ${p.nome}`).includes(termo));
  function escolher(produto: string, acionador: HTMLElement, escolhida?: ProdutoIcv) {
    if (mineral && escolhida && produto === item.produto && (!item.referenciaIcv || item.referenciaIcv === escolhida.codigo)) {
      const grupo = !item.mineral?.grupo && escolhida.grupoMineral;
      if (!item.referenciaIcv || grupo) {
        alterar({ ...item, referenciaIcv: escolhida.codigo, mineral: grupo ? { ...item.mineral, grupo } : item.mineral });
      }
      focoPendente.current = "quantidade";
      setEscolhendo(false);
      return;
    }
    if (produto === item.produto && escolhida?.codigo === item.referenciaIcv) {
      focoQuantidade()?.focus(); setEscolhendo(false); return;
    }
    const quantidade = escolhida && !item.quantidade.valor && !unidadesIcv(escolhida).includes(item.quantidade.unidade)
      ? { ...item.quantidade, unidade: unidadesIcv(escolhida)[0] } : item.quantidade;
    const proxima: EntradaAgricola = { id: item.id, produto, tipo: item.tipo, quantidade, declaracao: item.declaracao,
      referenciaIcv: escolhida?.codigo,
      mineral: escolhida?.grupoMineral ? { grupo: escolhida.grupoMineral } : undefined,
      co2Fossil: escolhida?.co2 ? { tipo: escolhida.co2, fonte: `${fonteIcv(escolhida)} · BR - Calc!E191:E192` } : undefined,
      classeDefensivo: escolhida?.classe ?? (buscaDefensivo ? classe : undefined) };
    if (item.produto || item.mineral || item.esterco || item.vinhaca || item.co2Fossil || item.metais || item.pestLci) solicitarTroca(proxima, acionador);
    else { focoPendente.current = "quantidade"; alterar(proxima); setEscolhendo(false); setManual(false); }
  }
  function selecionarReferencia(codigo: string, acionador: HTMLElement) {
    const selecionada = produtoIcv(codigo);
    if (selecionada) escolher(selecionada.produto ?? selecionada.nome, acionador, selecionada);
    else alterar({ ...item, referenciaIcv: undefined });
  }
  const seletorIcv = referencias.length > 0 && <div className="mt-select-field">
    <label htmlFor={referenciaId}>{tiposSugeridos ? "Produto do catálogo" : "Referência da planilha ICVCalc"}</label>
    <SelectAgricola id={referenciaId} data-catalogo-inicial={tiposSugeridos && !permiteCatalogo ? "" : undefined} data-requisito-campo="referenciaIcv" value={item.referenciaIcv ?? ""} onChange={e => selecionarReferencia(e.target.value, e.currentTarget)}>
      {agua ? <option value="" disabled>{!referencia && item.produto || "Selecione a água"}</option>
        : <option value="">Informar produto manualmente</option>}
      {[...new Set(referencias.map(r => r.grupo))].map(grupo => {
        const opcoes = referencias.filter(r => r.grupo === grupo).map(r => <option key={r.codigo} value={r.codigo}>{rotuloIcv(r)}</option>);
        return grupo ? <optgroup key={grupo} label={grupo}>{opcoes}</optgroup> : opcoes;
      })}
    </SelectAgricola>
  </div>;
  const legado = !(item.tipo in tiposInsumo);
  const tipoSelecionado = tiposSugeridos?.some(tipo => tipo === item.tipo);
  const seletorTipo = <label><span id={tipoId}>Tipo de entrada</span><SelectAgricola aria-labelledby={tipoId} value={legado || tipoSelecionado ? "" : item.tipo}
    onChange={e => { if (e.target.value) mudarTipo(e.target.value as TipoInsumo, e.currentTarget); }}>
    {(tiposSugeridos || legado) && <option value="" disabled>{legado ? `Manter registro anterior · ${tiposEntrada[item.tipo]}` : "Selecione"}</option>}
    {Object.entries(tiposInsumo).filter(([tipo]) => !tiposSugeridos?.some(sugerido => sugerido === tipo))
      .map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}
  </SelectAgricola></label>;
  function mudarClasse(valor: string, acionador: HTMLElement) {
    const novaClasse = (valor || undefined) as EntradaAgricola["classeDefensivo"];
    if (classe === novaClasse) return;
    if (!classe) {
      alterar({ ...item, classeDefensivo: novaClasse });
      return;
    }
    const proxima: EntradaAgricola = { id: item.id, tipo: "DEFENSIVO", classeDefensivo: novaClasse,
      produto: "", quantidade: item.quantidade, declaracao: item.declaracao };
    if (item.produto || item.referenciaIcv || item.pestLci?.length) solicitarTroca(proxima, acionador, true);
    else { alterar(proxima); setManual(false); }
  }
  const campoClasse = <label><span id={classeId}>Classe do defensivo</span>
    <SelectAgricola aria-labelledby={classeId} data-catalogo-inicial="" data-requisito-campo="classeDefensivo"
      value={classe ?? ""} onChange={e => mudarClasse(e.target.value, e.currentTarget)}>
      <option value="">Selecione</option>{Object.entries(classesDefensivo).map(([codigo, rotulo]) => <option key={codigo} value={codigo}>{rotulo}</option>)}
    </SelectAgricola>
  </label>;
  return <section className="mt-product-choice" aria-label="Produto da entrada">
    {tiposSugeridos ? <div className="mt-product-type mt-product-types">
      <fieldset><legend>Tipo de insumo</legend><div className="mt-product-type-options">
        {tiposSugeridos.map(tipo => <label className="mt-check" key={tipo}><InputAgricola type="radio" name={tipoId} checked={item.tipo === tipo} onChange={e => mudarTipo(tipo, e.currentTarget)} />{tiposEntrada[tipo]}</label>)}
      </div></fieldset>
      <details open={!tipoSelecionado || undefined}><summary>Outros tipos de insumo</summary>{seletorTipo}</details>
    </div> : <div className="mt-product-type">{seletorTipo}</div>}
    <div className="mt-product-fields">{agua ? seletorIcv : item.tipo === "CORRETIVO" ?
      <div className="mt-form-grid">
        {tiposSugeridos && seletorIcv}
        <label>Nome do produto<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240} value={item.produto} onChange={e => alterar({ ...item, produto: e.target.value })} /></label>
        <label><span id={tipoCorretivoId}>Tipo de corretivo</span><SelectAgricola aria-labelledby={tipoCorretivoId} data-requisito-campo="co2Fossil.tipo" value={item.co2Fossil?.tipo || ""} onChange={e => alterar({ ...item, co2Fossil: { ...item.co2Fossil, tipo: e.target.value } })}>
          <option value="">Selecione</option>{Object.entries(tiposCorretivo).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}<option value="NAO_FONTE_CO2_FOSSIL">Não é fonte de CO₂ fóssil</option>
        </SelectAgricola></label>
        {!tiposSugeridos && seletorIcv}
      </div>
    : buscaDefensivo ? <div className="mt-defensivo-fields">
      {campoClasse}
      {mostrarManual ? <>
        <label>Nome do produto<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240}
          value={item.produto} onChange={e => alterar({ ...item, produto: e.target.value, classeDefensivo: classe, referenciaIcv: undefined })} /></label>
        <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "produto"; setManual(false); setEscolhendo(true); }}>
          Usar catálogo de defensivos
        </BotaoAgricola>
      </> : <>
        <span className="mt-product-label">Produto</span>
        <SeletorDefensivo key={classe} classe={classe} acionadorRef={trocarRef} rotulo={nomeCatalogado ? rotuloProdutoEntrada(item) : undefined}
          selecionado={item.referenciaIcv ?? item.produto} selecionar={escolher} informarManual={informarManual} />
        {nomeCatalogado && <p>{referencia ? "Referência ICVCalc" : "Catálogo de defensivos"}</p>}
      </>}
    </div> : mineral && nomeCatalogado && !escolhendo && !manual ? <><span className="mt-product-label">Produto</span><div className="mt-product-selected"><div><strong>{rotuloProdutoEntrada(item)}</strong><p>{tiposEntrada[item.tipo]} · {conhecido ? "catálogo da Revisão" : "referência ICVCalc"}</p></div>
      <BotaoAgricola ref={trocarRef} onClick={() => { focoPendente.current = "busca"; setEscolhendo(true); setManual(false); }}>Trocar produto</BotaoAgricola></div></>
      : <>
        {!mostrarManual && <><label>Buscar produto no catálogo<InputAgricola ref={buscaRef} type="search" data-catalogo-inicial={tiposSugeridos ? "" : undefined} data-requisito-campo="produtoCatalogo" value={busca} onChange={e => setBusca(e.target.value)} placeholder="Nome do fertilizante" /></label>
          <ul className="mt-product-options" aria-label="Produtos do catálogo">{encontrados.map(p => <li key={p.referencia?.codigo ?? p.nome}><BotaoAgricola onClick={e => escolher(p.nome, e.currentTarget, p.referencia)}>{p.rotulo}</BotaoAgricola></li>)}</ul>
          {!encontrados.length && <p>Nenhum fertilizante encontrado para esta busca.</p>}
          <div className="mt-actions mt-content-actions"><BotaoAgricola onClick={e => informarManual(e.currentTarget)}>Produto não encontrado · informar manualmente</BotaoAgricola>
          {item.produto && <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "produto"; setEscolhendo(false); }}>Manter produto atual</BotaoAgricola>}</div>
        </>}
        {mostrarManual && <><div className="mt-form-grid">
          {!permiteCatalogo && seletorIcv}
          {item.tipo === "SEMENTE" && <label><span id={materialId}>Material de plantio</span><SelectAgricola aria-labelledby={materialId} data-catalogo-inicial={tiposSugeridos ? "" : undefined} data-requisito-campo="materialPlantio" value={item.materialPlantio ?? "SEMENTE"} onChange={e => alterar({ ...item, materialPlantio: e.target.value as EntradaAgricola["materialPlantio"] })}>
            {Object.entries(materiaisPlantio).map(([codigo, rotulo]) => <option key={codigo} value={codigo}>{rotulo}</option>)}
          </SelectAgricola></label>}
          <label>Nome do produto<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240} value={item.produto}
            data-catalogo-inicial={tiposSugeridos && item.tipo !== "SEMENTE" && (permiteCatalogo || !referencias.length) ? "" : undefined}
            onChange={e => alterar({ ...item, produto: e.target.value, referenciaIcv: permiteCatalogo ? undefined : item.referenciaIcv })} /></label>
        </div>
          {permiteCatalogo && <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "busca"; setManual(false); setEscolhendo(true); }}>
            Buscar no catálogo de fertilizantes
          </BotaoAgricola>}</>}
      </>}</div>
    {confirmacao && troca && <Dialogo titulo="Trocar produto da aplicação" ocupado={false} onFechar={() => setConfirmacao(null)}
      retornarFoco={() => trocaConfirmada.current && !confirmacao.mudandoClasse ? troca.produto ? focoQuantidade() : manualRef.current : origemTroca.current}>
      {confirmacao.mudandoClasse
        ? <p>A mudança de classe remove o produto atual{item.pestLci?.length ? " e os resultados PestLCI associados" : ""}. Escolha outro defensivo após confirmar.</p>
        : troca.tipo === item.tipo
        ? <p>O produto passará de “{rotuloProdutoEntrada(item) || "Não informado"}” para “{rotuloProdutoEntrada(troca) || "Produto manual"}”.</p>
        : <p>O tipo passará de “{tiposEntrada[item.tipo]}” para “{tiposEntrada[troca.tipo]}”.</p>}
      {!confirmacao.mudandoClasse && dadosRetirados.length > 0 && <p>A troca remove dados do produto anterior ({dadosRetirados.join(", ")}).</p>}
      <p>{troca.quantidade.unidade !== item.quantidade.unidade
        ? `Como a dose está em branco, a unidade sugerida passará a ser ${troca.quantidade.unidade.replace("m3", "m³")}.`
        : item.declaracao === "INFORMADO" ? "Quantidade, unidade e situação serão preservadas." : "Quantidade e unidade serão preservadas."}</p>
      {!unidadesAplicacao(troca.tipo, troca.materialPlantio, troca.referenciaIcv).includes(troca.quantidade.unidade) &&
        <p>Escolha uma unidade compatível com o novo produto e confira a dose. O sistema mantém o número digitado sem convertê-lo.</p>}
      <div className="mt-actions"><BotaoAgricola onClick={() => setConfirmacao(null)}>Manter produto atual</BotaoAgricola><BotaoAgricola className="mt-primary" onClick={() => { trocaConfirmada.current = true; alterar(troca); setConfirmacao(null); setEscolhendo(!troca.produto); setManual(!confirmacao.mudandoClasse && !troca.produto && item.tipo === troca.tipo); }}>Confirmar troca de produto</BotaoAgricola></div>
    </Dialogo>}
  </section>;
}

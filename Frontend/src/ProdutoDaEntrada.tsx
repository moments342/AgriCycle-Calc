import { InputAgricola, SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { useId, useLayoutEffect, useRef, useState } from "react";
import type { EntradaAgricola } from "./ciclosApi";
import { classesDefensivo, materiaisPlantio, tiposEntrada } from "./ciclosApi";
import { classeDoDefensivo, defensivos } from "./defensivosCatalogo";
import type { ContextoInventario } from "./trabalhoApi";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { rotuloFertilizante, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { Dialogo } from "./Organizacao";
import { fonteIcv, produtoIcv, produtosIcv, rotuloIcv, unidadesIcv, type ProdutoIcv } from "./catalogoInsumosIcv";
import { unidadesAplicacao } from "./AplicacoesAgricolas";

const tiposCorretivo = {
  CALCARIO_DOLOMITICO: "Calcário dolomítico",
  CALCARIO_NAO_DOLOMITICO: "Calcário não dolomítico",
};

export function ProdutoDaEntrada({ item, contexto, alterar, focoQuantidade, tiposSugeridos }: {
  item: EntradaAgricola; contexto: ContextoInventario; alterar: (item: EntradaAgricola) => void;
  focoQuantidade: () => HTMLInputElement | null;
  tiposSugeridos?: readonly EntradaAgricola["tipo"][];
}) {
  const buscaDefensivo = !!tiposSugeridos && item.tipo === "DEFENSIVO";
  const catalogo = contexto.catalogos.fertilizantes?.dados ?? [];
  const referencias = produtosIcv(item.tipo);
  const referencia = produtoIcv(item.referenciaIcv);
  const mineral = item.tipo === "FERTILIZANTE_MINERAL";
  const permiteCatalogo = mineral || buscaDefensivo;
  const conhecido = mineral ? encontrarComposicaoCatalogada(catalogo, item.produto) : undefined;
  const nomeCatalogado = conhecido?.nome ?? referencia?.nome ?? (buscaDefensivo && defensivos.find(d => d.nome === item.produto)?.nome) ?? "";
  const [busca, setBusca] = useState(""), [escolhendo, setEscolhendo] = useState(!item.produto);
  const [manual, setManual] = useState(!!item.produto && !nomeCatalogado);
  const [troca, setTroca] = useState<EntradaAgricola | null>(null);
  const buscaRef = useRef<HTMLInputElement>(null), manualRef = useRef<HTMLInputElement>(null), trocarRef = useRef<HTMLButtonElement>(null);
  const focoPendente = useRef<"quantidade" | "busca" | "produto" | "manual" | null>(null);
  const origemTroca = useRef<HTMLElement | null>(null), trocaConfirmada = useRef(false);
  const tipoId = useId(), tipoCorretivoId = useId(), listaDefensivosId = useId(), referenciaId = useId();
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
  function solicitarTroca(proxima: EntradaAgricola, acionador: HTMLElement) {
    origemTroca.current = acionador; trocaConfirmada.current = false; setTroca(proxima);
  }
  function informarManual(acionador: HTMLButtonElement) {
    if (nomeCatalogado) solicitarTroca({ id: item.id, produto: "", tipo: item.tipo, quantidade: item.quantidade, declaracao: item.declaracao }, acionador);
    else { focoPendente.current = "manual"; setManual(true); }
  }
  function mudarTipo(tipo: EntradaAgricola["tipo"], acionador: HTMLElement) {
    if (tipo === item.tipo) return;
    const tipoResiduo = tipo === "CINZAS_CANA" || tipo === "TORTA_FILTRO" || (!!tiposSugeridos && tipo === "VINHACA");
    const eraResiduo = item.tipo === "CINZAS_CANA" || item.tipo === "TORTA_FILTRO" || (!!tiposSugeridos && item.tipo === "VINHACA");
    const produto = tipoResiduo && (!item.produto || (eraResiduo && item.produto === tiposEntrada[item.tipo])) ? tiposEntrada[tipo] : item.produto;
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
    if (item.pestLci?.length || Object.values(item.composicaoResiduo ?? {}).some(Boolean)
        || (referencia && (item.co2Fossil || item.mineral || item.metais))) {
      solicitarTroca({ ...proxima, pestLci: undefined }, acionador);
      return;
    }
    alterar(proxima);
    setBusca(""); setEscolhendo(!item.produto); setManual(!!item.produto);
  }
  const normalizar = (texto: string) => texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase();
  const opcoesMinerais = mineral ? [
    ...catalogo.map(p => ({
      nome: p.nome, rotulo: rotuloFertilizante(p.nome),
      referencia: referencias.find(r => encontrarComposicaoCatalogada([p], r.nome)),
    })),
    ...referencias.filter(r => !encontrarComposicaoCatalogada(catalogo, r.nome))
      .map(r => ({ nome: r.nome, rotulo: rotuloIcv(r), referencia: r })),
  ] : [];
  const defensivosComReferencia = buscaDefensivo ? referencias.map(r => ({ nome: r.produto ?? r.nome, rotulo: rotuloIcv(r), referencia: r })) : [];
  const nomesComReferencia = new Set(defensivosComReferencia.map(p => normalizar(p.nome)));
  const opcoesDefensivo = buscaDefensivo ? [...defensivosComReferencia,
    ...defensivos.filter(d => !nomesComReferencia.has(normalizar(d.nome))).map(d => ({ nome: d.nome, rotulo: d.nome, referencia: undefined }))] : [];
  const encontrados = (buscaDefensivo ? opcoesDefensivo : opcoesMinerais).filter(p => normalizar(`${p.rotulo} ${p.nome}`).includes(normalizar(busca)));
  function escolher(produto: string, acionador: HTMLElement, escolhida?: ProdutoIcv) {
    if (produto === item.produto && escolhida?.codigo === item.referenciaIcv) {
      focoPendente.current = "quantidade"; setEscolhendo(false); return;
    }
    const quantidade = escolhida && !item.quantidade.valor && !unidadesIcv(escolhida).includes(item.quantidade.unidade)
      ? { ...item.quantidade, unidade: unidadesIcv(escolhida)[0] } : item.quantidade;
    const proxima: EntradaAgricola = { id: item.id, produto, tipo: item.tipo, quantidade, declaracao: item.declaracao,
      referenciaIcv: escolhida?.codigo,
      mineral: escolhida?.grupoMineral ? { grupo: escolhida.grupoMineral } : undefined,
      co2Fossil: escolhida?.co2 ? { tipo: escolhida.co2, fonte: `${fonteIcv(escolhida)} · BR - Calc!E191:E192` } : undefined,
      classeDefensivo: escolhida?.classe ?? (item.tipo === "DEFENSIVO" ? classeDoDefensivo(produto) : undefined) };
    if (produto === item.produto && !item.referenciaIcv && escolhida && mineral) {
      alterar({ ...item, referenciaIcv: escolhida.codigo }); focoPendente.current = "quantidade"; setEscolhendo(false); return;
    }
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
      <option value="">Informar produto manualmente</option>
      {[...new Set(referencias.map(r => r.grupo))].map(grupo => {
        const opcoes = referencias.filter(r => r.grupo === grupo).map(r => <option key={r.codigo} value={r.codigo}>{rotuloIcv(r)}</option>);
        return grupo ? <optgroup key={grupo} label={grupo}>{opcoes}</optgroup> : opcoes;
      })}
    </SelectAgricola>
  </div>;
  const tipoSelecionado = tiposSugeridos?.includes(item.tipo);
  const campoClasse = <label><span id={classeId}>Classe do defensivo</span><SelectAgricola aria-labelledby={classeId} data-requisito-campo="classeDefensivo" value={item.classeDefensivo ?? classeDoDefensivo(item.produto) ?? ""} onChange={e => alterar({ ...item, classeDefensivo: (e.target.value || undefined) as EntradaAgricola["classeDefensivo"] })}>
    <option value="">Selecione</option>{Object.entries(classesDefensivo).map(([codigo, rotulo]) => <option key={codigo} value={codigo}>{rotulo}</option>)}
  </SelectAgricola></label>;
  return <section className="mt-product-choice" aria-label="Produto da entrada">
    {tiposSugeridos ? <div className="mt-product-type mt-product-types">
      <fieldset><legend>Tipo de insumo</legend><div className="mt-product-type-options">
        {tiposSugeridos.map(tipo => <label className="mt-check" key={tipo}><InputAgricola type="radio" name={tipoId} checked={item.tipo === tipo} onChange={e => mudarTipo(tipo, e.currentTarget)} />{tiposEntrada[tipo]}</label>)}
      </div></fieldset>
      <details open={!tipoSelecionado || undefined}><summary>Outros tipos de insumo</summary>
        <label>Tipo de entrada<SelectAgricola value={tipoSelecionado ? "" : item.tipo} onChange={e => { if (e.target.value) mudarTipo(e.target.value as EntradaAgricola["tipo"], e.currentTarget); }}>
          <option value="">Selecione</option>{Object.entries(tiposEntrada).filter(([tipo]) => !tiposSugeridos.some(sugerido => sugerido === tipo)).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}
        </SelectAgricola></label>
      </details>
    </div> : <div className="mt-product-type"><label><span id={tipoId}>Tipo de entrada</span><SelectAgricola aria-labelledby={tipoId} value={item.tipo} onChange={e => mudarTipo(e.target.value as EntradaAgricola["tipo"], e.currentTarget)}>{Object.entries(tiposEntrada).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}</SelectAgricola></label></div>}
    <div className="mt-product-fields">{item.tipo === "CORRETIVO" ? <>
      <div className="mt-form-grid">
        {tiposSugeridos && seletorIcv}
        <label>Nome do produto<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240} value={item.produto} onChange={e => alterar({ ...item, produto: e.target.value })} /></label>
        <label><span id={tipoCorretivoId}>Tipo de corretivo</span><SelectAgricola aria-labelledby={tipoCorretivoId} data-requisito-campo="co2Fossil.tipo" value={item.co2Fossil?.tipo || ""} onChange={e => alterar({ ...item, co2Fossil: { ...item.co2Fossil, tipo: e.target.value } })}>
          <option value="">Selecione</option>{Object.entries(tiposCorretivo).map(([tipo, nome]) => <option key={tipo} value={tipo}>{nome}</option>)}<option value="NAO_FONTE_CO2_FOSSIL">Não é fonte de CO₂ fóssil</option>
        </SelectAgricola></label>
        {!tiposSugeridos && seletorIcv}
      </div>
      {item.co2Fossil?.fonte && <details><summary>Origem registrada</summary><p>{item.co2Fossil.fonte}</p></details>}
    </> : permiteCatalogo && nomeCatalogado && !escolhendo && !manual ? <><span className="mt-product-label">Produto</span><div className="mt-product-selected"><div><strong>{rotuloProdutoEntrada(item)}</strong><p>{tiposEntrada[item.tipo]} · {conhecido ? "catálogo da Revisão" : referencia ? "referência ICVCalc" : "catálogo de defensivos"}</p></div>
      <BotaoAgricola ref={trocarRef} onClick={() => { focoPendente.current = "busca"; setEscolhendo(true); setManual(false); }}>Trocar produto</BotaoAgricola></div>{buscaDefensivo && campoClasse}</>
      : <>
        {!mostrarManual && <><label>Buscar produto no catálogo<InputAgricola ref={buscaRef} type="search" data-catalogo-inicial={tiposSugeridos ? "" : undefined} data-requisito-campo="produtoCatalogo" value={busca} onChange={e => setBusca(e.target.value)} placeholder={buscaDefensivo ? "Nome comercial ou substância" : "Nome do fertilizante"} /></label>
          <ul className="mt-product-options" aria-label="Produtos do catálogo">{(buscaDefensivo ? encontrados.slice(0, 8) : encontrados).map(p => <li key={p.referencia?.codigo ?? p.nome}><BotaoAgricola onClick={e => escolher(p.nome, e.currentTarget, p.referencia)}>{p.rotulo}</BotaoAgricola></li>)}</ul>
          {buscaDefensivo && encontrados.length > 8 && <p>Use a busca para localizar outros defensivos do catálogo.</p>}
          {!encontrados.length && <p>{buscaDefensivo ? "Nenhum defensivo encontrado para esta busca." : "Nenhum fertilizante encontrado para esta busca."}</p>}
          <div className="mt-actions mt-content-actions"><BotaoAgricola onClick={e => informarManual(e.currentTarget)}>Produto não encontrado · informar manualmente</BotaoAgricola>
          {item.produto && <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "produto"; setEscolhendo(false); }}>Manter produto atual</BotaoAgricola>}</div>
        </>}
        {mostrarManual && <><div className="mt-form-grid">
          {!permiteCatalogo && seletorIcv}
          {item.tipo === "SEMENTE" && <label><span id={materialId}>Material de plantio</span><SelectAgricola aria-labelledby={materialId} data-catalogo-inicial={tiposSugeridos ? "" : undefined} data-requisito-campo="materialPlantio" value={item.materialPlantio ?? "SEMENTE"} onChange={e => alterar({ ...item, materialPlantio: e.target.value as EntradaAgricola["materialPlantio"] })}>
            {Object.entries(materiaisPlantio).map(([codigo, rotulo]) => <option key={codigo} value={codigo}>{rotulo}</option>)}
          </SelectAgricola></label>}
          <label>Produto ou operação<InputAgricola ref={manualRef} data-requisito-campo="produto" maxLength={240} value={item.produto}
            data-catalogo-inicial={tiposSugeridos && item.tipo !== "SEMENTE" && (permiteCatalogo || !referencias.length) ? "" : undefined}
            list={item.tipo === "DEFENSIVO" ? listaDefensivosId : undefined}
            onChange={e => {
              const produto = e.target.value;
              const classeAnterior = referencia?.classe ?? classeDoDefensivo(item.produto);
              const classeDefensivo = classeDoDefensivo(produto) ?? (item.classeDefensivo !== classeAnterior ? item.classeDefensivo : undefined);
              if (item.tipo === "DEFENSIVO") alterar({ ...item, produto, classeDefensivo, referenciaIcv: undefined });
              else alterar({ ...item, produto, referenciaIcv: permiteCatalogo ? undefined : item.referenciaIcv });
            }} /></label>
          {item.tipo === "DEFENSIVO" && <>
            <datalist id={listaDefensivosId}>{defensivos.map(p => <option key={p.nome} value={p.nome} />)}</datalist>
            {campoClasse}
          </>}
        </div>
          {permiteCatalogo && <BotaoAgricola className="mt-text" onClick={() => { focoPendente.current = "busca"; setManual(false); setEscolhendo(true); }}>Buscar no catálogo de fertilizantes</BotaoAgricola>}</>}
      </>}</div>
    {troca && <Dialogo titulo="Trocar produto da aplicação" ocupado={false} onFechar={() => setTroca(null)}
      retornarFoco={() => trocaConfirmada.current ? troca.produto ? focoQuantidade() : manualRef.current : origemTroca.current}>
      {troca.tipo === item.tipo
        ? <p>O produto passará de “{rotuloProdutoEntrada(item) || "Não informado"}” para “{rotuloProdutoEntrada(troca) || "Produto manual"}”.</p>
        : <p>O tipo passará de “{tiposEntrada[item.tipo]}” para “{tiposEntrada[troca.tipo]}”.</p>}
      <p>Os dados específicos da aplicação serão atualizados para o produto selecionado. Quantidade e situação serão preservadas.
        {troca.quantidade.unidade !== item.quantidade.unidade && ` Unidade sugerida ${troca.quantidade.unidade} para a dose ainda em branco.`}</p>
      <div className="mt-actions"><BotaoAgricola onClick={() => setTroca(null)}>Manter produto atual</BotaoAgricola><BotaoAgricola className="mt-primary" onClick={() => { trocaConfirmada.current = true; alterar(troca); setTroca(null); setEscolhendo(!troca.produto); setManual(!troca.produto); }}>Confirmar troca de produto</BotaoAgricola></div>
    </Dialogo>}
  </section>;
}

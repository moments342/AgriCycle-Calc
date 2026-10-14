import { useEffect, useRef, useState } from "react";
import { PreparacaoEntrega } from "./PreparacaoEntrega";
import { PreviaCiclos } from "./ResultadosCiclo";
import { ErroTrabalho, trabalhoApi, type Clima, type ContextoInventario, type FazendaTrabalho, type Inventario, type Solo } from "./trabalhoApi";
import { useComando } from "./useComando";
import { dataCivil, formatarDecimal as decimal } from "./formatacaoTrabalho";
import type { DestinoRequisito } from "./ciclosApi";
import { Ciclos, type GuardarSaida } from "./Ciclos";

import { AtualizacaoContexto } from "./AtualizacaoContexto";
import { GestaoRevisoes } from "./RevisoesInventario";
import { estadosRevisao } from "./revisoesApi";
import { PhPersonalizado, PhResumo, resolverPh } from "./PhFatores";
import { SoloNitrogenioFatores, SoloNitrogenioResumo, PrecipitacaoFatores, resolverChuva, resolverSolo } from "./SoloNitrogenioFatores";
import { AjudaContextual } from "./AjudaContextual";
import { PersonalizacaoContexto } from "./PersonalizacaoContexto";

const climas: Record<Clima, string> = { COOL: "Frio (Cool)", TEMPERATE: "Temperado (Temperate)", WARM: "Quente (Warm)" };
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";
const fatorRegional = (fatores: Record<string, string>, ...nomes: string[]) => nomes.map(nome => fatores[nome]).find(valor => valor !== undefined && valor !== "") || null;
const exibirFator = (fatores: Record<string, string>, unidade: string, ...nomes: string[]) => {
  const valor = fatorRegional(fatores, ...nomes);
  return valor === null ? "Não disponível nesta Revisão" : `${decimal(valor)} ${unidade} · Referência regional`;
};
function soloComValores(solo?: Solo): Solo | null { return solo && Object.keys(solo).length ? solo : null; }

export function ListaInventarios({ itens, onAbrir }: { itens: Inventario[]; onAbrir: (item: Inventario) => void }) {
  const [busca, setBusca] = useState("");
  const visiveis = itens.filter(i => i.nome.toLocaleLowerCase().includes(busca.toLocaleLowerCase()));
  return <section className="mt-section" aria-label="Inventários">
    <div className="mt-section-head"><h2>Inventários <span>({itens.length})</span></h2><label className="mt-search">Buscar inventário<input type="search" value={busca} onChange={e => setBusca(e.target.value)} /></label></div>
    {!itens.length ? <div className="mt-empty"><h2>Seus Inventários aparecerão aqui</h2><p>Abra uma Fazenda para preparar o primeiro Inventário.</p></div>
      : <div className="mt-inventory-list">{visiveis.map(item => <article key={item.id}>
        <div><h3>{item.nome}</h3><p>{item.revisao.contexto.fazenda.nome}</p><small>Revisão {item.revisao.numero} · {estadosRevisao[item.revisao.estado]}{item.bloqueadoParaEdicao ? " · Somente leitura" : ""}</small></div>
        <p>{dataCivil(item.revisao.dataInicial)} a {dataCivil(item.revisao.dataFinal)}</p>
        <button onClick={() => onAbrir(item)} aria-label={`Abrir inventário ${item.nome}`}>Abrir inventário</button>
      </article>)}</div>}
    {!!itens.length && !visiveis.length && <p>Nenhum Inventário encontrado para essa busca.</p>}
  </section>;
}

export function ContextoAmbiental({ contexto }: { contexto: ContextoInventario }) {
  const argila = resolverSolo(contexto, "teorArgilaPercentual");
  const corg = resolverSolo(contexto, "carbonoOrganicoSolo");
  const precipitacao = resolverChuva(contexto);
  return <dl className="mt-context-values">
    <div><dt>Região</dt><dd>{contexto.fazenda.regiao.nome}</dd></div>
    <div tabIndex={-1} data-requisito-campo="ph"><dt>pH do solo</dt><dd><PhResumo contexto={contexto} /></dd></div>
    <div tabIndex={-1} data-requisito-campo="teorArgilaPercentual"><dt>Teor de argila (%)</dt><dd>{`${argila.erro ? "pendente" : decimal(argila.valor)} ${argila.unidade} · ${argila.origem}`}</dd></div>
    <div tabIndex={-1} data-requisito-campo="precipitacao"><dt>Precipitação (mm/ano)</dt><dd>{`${precipitacao.erro ? "pendente" : decimal(precipitacao.valor)} ${precipitacao.unidade} · ${precipitacao.origem}`}</dd></div>
    <div tabIndex={-1} data-requisito-campo="carbonoOrganicoSolo"><dt>Carbono orgânico do solo (0–30 cm)</dt><dd>{`${corg.erro ? "pendente" : decimal(corg.valor)} ${corg.unidade} · ${corg.origem}`}</dd></div>
    <div><dt>Condição climática</dt><dd>{contexto.condicaoClimatica ? climas[contexto.condicaoClimatica] : "Não confirmada"}</dd></div>
    <div tabIndex={-1} data-requisito-campo="fatoresRegionais"><dt><span>Destinos regionais PestLCI</span> <AjudaContextual sobre="destinos regionais PestLCI"><span>Frações preservadas para repartir os resultados fora do campo: solo agrícola {exibirFator(contexto.fatoresRegionais, "", "agriculturalSoilFactor")}; solo natural {exibirFator(contexto.fatoresRegionais, "", "naturalVegetationFactor")}; água superficial {exibirFator(contexto.fatoresRegionais, "", "waterFactor")}.</span><span>São referências desta Revisão. A consulta não altera esses fatores; confira a referência regional antes de adotar uma atualização de contexto.</span></AjudaContextual></dt><dd>Referências preservadas na Revisão.</dd></div>
  </dl>;
}

export function InventarioDetalhe({ item: inicial, token, somenteLeitura: bloqueado, guardarSaida, onAtualizado }: { item: Inventario; token: string; somenteLeitura: boolean; guardarSaida: GuardarSaida; onAtualizado: (item: Inventario) => void }) {
  const [item, setItem] = useState(inicial);
  useEffect(() => setItem(inicial), [inicial]);
  const { revisao } = item;
  const somenteLeitura = bloqueado || revisao.estado !== "RASCUNHO" || revisao.id !== item.rascunhoAtivoId;
  const contexto = revisao.contexto;
  const [secao, setSecao] = useState("Ciclos produtivos");
  const [editorAberto, setEditorAberto] = useState(false);
  const [retornoCalculos, setRetornoCalculos] = useState<{ cicloId: string; destino: DestinoRequisito } | null>(null);
  const painelContexto = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (secao !== "Escopo e contexto" || !retornoCalculos) return;
    const { destino } = retornoCalculos;
    const talhao = ["ph", "teorArgilaPercentual", "carbonoOrganicoSolo"].includes(destino.campo) && destino.talhaoId
      ? painelContexto.current?.querySelector<HTMLElement>(`[data-talhao-id="${CSS.escape(destino.talhaoId)}"]`) : null;
    const seletor = `[data-requisito-campo="${CSS.escape(destino.campo)}"]`;
    const campo = talhao?.querySelector<HTMLElement>(`input${seletor}`) || painelContexto.current?.querySelector<HTMLElement>(`input${seletor}`)
      || talhao?.querySelector<HTMLElement>(seletor) || talhao || painelContexto.current?.querySelector<HTMLElement>(seletor);
    campo?.focus(); campo?.scrollIntoView({ block: "center" });
  }, [secao, retornoCalculos]);
  const saida = useRef<(() => Promise<boolean>) | null>(null);
  function guardar(salvar: (() => Promise<boolean>) | null) { saida.current = salvar; guardarSaida(salvar); }
  async function navegar(destino: string, retornarAosCalculos = false) {
    if (!saida.current || await saida.current()) {
      if (!retornarAosCalculos) setRetornoCalculos(null);
      setSecao(destino);
    }
  }
  function selecionar(novo: Inventario, resultados: boolean) { guardar(null); setRetornoCalculos(null); setItem(novo); setSecao(resultados ? "Resultados" : "Ciclos produtivos"); }
  return <>
    <details className={`mt-inventory-tools${editorAberto ? " mt-inventory-tools-compact" : ""}`} open={!editorAberto}>
      <summary>Contexto e ações do Inventário <span>Revisão {revisao.numero}</span></summary>
    <GestaoRevisoes token={token} item={item} bloqueado={bloqueado} antesDeAbrir={async () => !saida.current || await saida.current()}
      onSelecionar={selecionar} onAtualizado={(novo, resultados) => { selecionar(novo, resultados); onAtualizado(novo); }} />
    <nav className="mt-inventory-nav" aria-label="Áreas do Inventário">{["Visão geral", "Escopo e contexto", "Ciclos produtivos", "Resultados", "Exportações"].map(s => <button key={s} aria-current={secao === s ? "page" : undefined} onClick={() => void navegar(s)}>{s}</button>)}</nav>
    </details>
    {secao === "Exportações" ? <PreparacaoEntrega key={revisao.id} token={token} revisaoId={revisao.id} finalizada={revisao.estado === "FINALIZADA"} somenteLeitura={somenteLeitura} guardarSaida={guardar} />
      : secao === "Resultados" ? <PreviaCiclos key={revisao.id} token={token} revisaoId={revisao.id} finalizada={revisao.estado === "FINALIZADA"} oficial={revisao.id === item.revisaoOficialId} somenteLeitura={somenteLeitura} guardarSaida={guardar} onVoltar={() => void navegar("Ciclos produtivos")} /> : secao === "Escopo e contexto" ? <div ref={painelContexto}>
    {retornoCalculos && <button onClick={() => void navegar("Ciclos produtivos", true)}>Voltar a Cálculos deste Ciclo</button>}
    <div className="mt-inventory-detail">
      <section className="mt-form-panel"><div className="mt-factor-heading"><h2>Preparação salva</h2><AjudaContextual sobre="preparação salva">Os dados desta Revisão permanecem como estavam na preparação, mesmo que o cadastro da Fazenda mude.</AjudaContextual></div>
        <p>{dataCivil(revisao.dataInicial)} a {dataCivil(revisao.dataFinal)}, incluindo as duas datas.</p>
        <p>{revisao.modoTerritorial === "COM_TALHOES" ? "Com Talhões" : "Sem Talhões"} · {decimal(contexto.fazenda.areaProdutiva)} ha produtivos</p>
      </section>
      <section className="mt-form-panel"><div className="mt-factor-heading"><h2>Contexto ambiental preservado</h2><AjudaContextual sobre="contexto ambiental preservado">As referências regionais e os catálogos ficam congelados nesta Revisão. Personalizações ativas seguem sua precedência; consultar não adota atualizações.</AjudaContextual></div><ContextoAmbiental contexto={contexto} />
        <PersonalizacaoContexto token={token} revisao={revisao} somenteLeitura={somenteLeitura} onSalvo={nova => { const atualizado = { ...item, revisao: nova }; setItem(atualizado); onAtualizado(atualizado); }} />
        <small>Referência regional da planilha Agricycle. Condição climática confirmada pelo Assistente quando informada.</small>
        {!somenteLeitura && <AtualizacaoContexto token={token} revisaoId={revisao.id} climaAtual={contexto.condicaoClimatica} antesDeAbrir={async () => !saida.current || await saida.current()}
          onAdotado={nova => { guardar(null); setItem(atual => ({ ...atual, revisao: nova })); }} />}
      </section>
    </div>
    {revisao.modoTerritorial === "COM_TALHOES" && <section className="mt-section" aria-label="Talhões selecionados"><h2>Talhões selecionados</h2><ul className="mt-plot-list">{contexto.talhoes.map(t => <li key={t.id} tabIndex={-1} data-talhao-id={t.id}><div><strong>{t.nome}</strong>{t.solo && <>
      <p><PhResumo contexto={contexto} soloTalhao={t.solo} /></p>
      <SoloNitrogenioResumo contexto={contexto} soloTalhao={t.solo} />
    </>}</div><span>{decimal(t.area)} ha</span></li>)}</ul></section>}
    </div> : <Ciclos key={`${revisao.id}:${revisao.versao}:${secao}`} token={token} inventario={item} somenteLeitura={somenteLeitura} guardarSaida={guardar} visaoGeral={secao === "Visão geral"}
      onEditorAberto={setEditorAberto} retomarCalculos={retornoCalculos?.cicloId} onContexto={(cicloId, destino) => { guardar(null); setRetornoCalculos({ cicloId, destino }); setSecao("Escopo e contexto"); }} />}
  </>;
}

export function InventarioForm({ token, fazenda, onVoltar, onAtualizar, onSalvo }: {
  token: string; fazenda: FazendaTrabalho; onVoltar: () => void; onAtualizar: () => Promise<void>; onSalvo: (item: Inventario) => void;
}) {
  const [nome, setNome] = useState("");
  const [dataInicial, setDataInicial] = useState("");
  const [dataFinal, setDataFinal] = useState("");
  const [modo, setModo] = useState<"COM_TALHOES" | "SEM_TALHOES">("SEM_TALHOES");
  const [selecionados, setSelecionados] = useState<string[]>([]);
  const [clima, setClima] = useState<Clima | "">("");
  const [soloPh, setSoloPh] = useState<Solo>({ personalizacao: { ativo: false, campos: [], camposConvertidos: ["ph"] }, personalizacaoNitrogenio: {ativo:false, campos:[],camposConvertidos:["teorArgilaPercentual","carbonoOrganicoSolo"]} });
  const [chuva, setChuva] = useState<Partial<ContextoInventario>>({personalizacaoPrecipitacao:{ativo:false,campos:[],camposConvertidos:["precipitacao"]}});
  const [solosTalhoes, setSolosTalhoes] = useState<Record<string, Solo>>({});
  const [contexto, setContexto] = useState<ContextoInventario | null>(null);
  const [expandido, setExpandido] = useState(false);
  const [erro, setErro] = useState("");
  const [exibirErroSelecao, setExibirErroSelecao] = useState(false);
  const [conflito, setConflito] = useState(false);
  const [salvando, setSalvando] = useState(false);
  const [tentativaContexto, setTentativaContexto] = useState(0);
  const comando = useComando();
  useEffect(() => {
    let ativo = true;
    setContexto(null);
    trabalhoApi.contexto(token, fazenda.id).then(valor => { if (ativo) setContexto(valor); }).catch(error => { if (ativo) setErro(mensagem(error)); });
    return () => { ativo = false; };
  }, [token, fazenda.id, fazenda.versao, tentativaContexto]);
  async function salvar(event: React.FormEvent) {
    event.preventDefault(); if (conflito) return;
    setErro(""); setExibirErroSelecao(false);
    if (dataFinal < dataInicial) { setErro("A data final está antes da data inicial. Confira as duas datas; o período pode começar e terminar no mesmo dia."); return; }
    if (modo === "COM_TALHOES" && !selecionados.length) { setExibirErroSelecao(true); return; }
    const solo = soloComValores(soloPh);
    const dados = { nome, dataInicial, dataFinal, modoTerritorial: modo, talhaoIds: modo === "COM_TALHOES" ? selecionados : [],
      condicaoClimatica: clima || null, solo, precipitacao: chuva.precipitacao ?? undefined, personalizacaoPrecipitacao: chuva.personalizacaoPrecipitacao, precipitacaoNecessaria:chuva.precipitacaoNecessaria,
      solosTalhoes: modo === "COM_TALHOES" ? selecionados.flatMap(talhaoId => {
        const soloTalhao = soloComValores(solosTalhoes[talhaoId]);
        return soloTalhao ? [{ talhaoId, solo: soloTalhao }] : [];
      }) : [], versaoEsperada: fazenda.versao };
    setSalvando(true);
    try { onSalvo(await trabalhoApi.criarInventario(token, fazenda.id, comando(dados))); }
    catch (error) { setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409); }
    finally { setSalvando(false); }
  }
  return <div className="mt-form-layout"><form onSubmit={salvar}>
    <fieldset className="mt-form-panel" disabled={salvando}><legend><span>Nome e período</span> <AjudaContextual sobre="preparação do Inventário">O período inclui as duas datas e deve abranger os Ciclos avaliados. Cada Inventário é uma avaliação independente; períodos sobrepostos são permitidos. A preparação preserva o contexto e as referências da primeira Revisão.</AjudaContextual></legend><div className="mt-form-grid">
      <label className="mt-wide">Nome do inventário<input required maxLength={160} value={nome} onChange={e => setNome(e.target.value)} /></label>
      <label>Data inicial<input type="date" required value={dataInicial} onChange={e => setDataInicial(e.target.value)} /></label>
      <label>Data final<input type="date" required value={dataFinal} onChange={e => setDataFinal(e.target.value)} /></label>
    </div></fieldset>
    <fieldset className="mt-form-panel" disabled={salvando}><legend><span>Organização territorial</span> <AjudaContextual sobre="organização territorial do Inventário">Com Talhões conserva os recortes selecionados; os blocos distribuídos usam o ajuste de seu Talhão. Blocos consolidados usam o contexto geral. Dados não são repartidos automaticamente.</AjudaContextual></legend><div className="mt-territory-options">
      <label><input type="radio" name="modo" checked={modo === "SEM_TALHOES"} onChange={() => setModo("SEM_TALHOES")} />Sem Talhões</label>
      <label><input type="radio" name="modo" checked={modo === "COM_TALHOES"} onChange={() => setModo("COM_TALHOES")} />Com Talhões</label>
    </div>{modo === "COM_TALHOES" && <div className="mt-territory-options mt-plot-options">{!fazenda.talhoes.length ? <p>Esta Fazenda ainda não possui Talhões. Use o modo sem Talhões ou volte ao cadastro.</p> : fazenda.talhoes.map(t => <label key={t.id}>
      <input type="checkbox" checked={selecionados.includes(t.id)} onChange={e => setSelecionados(atuais => e.target.checked ? [...atuais, t.id] : atuais.filter(id => id !== t.id))} />{t.nome} · {decimal(t.area)} ha
    </label>)}</div>}</fieldset>
    <fieldset className="mt-form-panel" disabled={salvando}><legend>Contexto ambiental</legend>
      <p>{fazenda.regiao.nome} · {decimal(fazenda.areaProdutiva)} ha produtivos. Os dados da Fazenda e as referências ambientais serão preservados nesta Revisão.</p>
      <button type="button" aria-expanded={expandido} aria-controls="mt-contexto" onClick={() => setExpandido(v => !v)}>Conferir contexto ambiental</button>
      {expandido && <div id="mt-contexto">{contexto ? <ContextoAmbiental contexto={{ ...contexto, condicaoClimatica: clima || null }} /> : <p role="status">Carregando contexto…</p>}</div>}
      <label className="mt-climate-label"><span id="mt-clima-label">Condição climática</span><select aria-labelledby="mt-clima-label" value={clima} onChange={e => setClima(e.target.value as Clima | "")}>
        <option value="">Confirmar quando necessário</option>{Object.entries(climas).map(([valor, rotulo]) => <option key={valor} value={valor}>{rotulo}</option>)}
      </select></label><AjudaContextual sobre="Condição climática">Confirme a condição climática quando as aplicações agrícolas exigirem. Ela não é deduzida da ecozona.</AjudaContextual>
      {contexto && <PhPersonalizado nome="pH do solo" escopo="da Revisão" solo={soloPh} alterar={setSoloPh} referencia={resolverPh({ ...contexto, solo: null })} />}
      {contexto && <><PrecipitacaoFatores contexto={{...contexto,...chuva}} alterar={setChuva} /><SoloNitrogenioFatores contexto={contexto} solo={soloPh} alterar={setSoloPh}/></>}
      {modo === "COM_TALHOES" && selecionados.length > 0 && <section className="mt-area-distribution" aria-label="Ajustes de solo por Talhão"><h3>Ajustes opcionais por Talhão</h3>
        <p>Os blocos distribuídos usam o ajuste de seu Talhão. Os blocos consolidados usam o ajuste geral ou a referência regional.</p>
        {fazenda.talhoes.filter(t => selecionados.includes(t.id)).map(t => {
          const solo = solosTalhoes[t.id] ?? {};
          return <div className="mt-area-parcel" key={t.id}><h4>{t.nome}</h4><div className="mt-form-grid">
            {contexto && <PhPersonalizado nome={`pH do solo em ${t.nome}`} escopo={`do Talhão ${t.nome}`} solo={solo} alterar={valor => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: valor }))} referencia={resolverPh({ ...contexto, solo: soloPh })} />}
            {contexto && <SoloNitrogenioFatores contexto={{...contexto,solo:soloPh}} solo={solo} talhao nome={`do Talhão ${t.nome}`} alterar={valor=>setSolosTalhoes(atuais=>({...atuais,[t.id]:valor}))}/>}
          </div></div>;
        })}
      </section>}
    </fieldset>
    {erro && <p className="mt-error" role="alert">{erro}</p>}
    {exibirErroSelecao && modo === "COM_TALHOES" && !selecionados.length && <p className="mt-error" role="alert">Selecione ao menos um Talhão.</p>}
    {erro && !contexto && <button type="button" onClick={() => { setErro(""); setTentativaContexto(v => v + 1); }}>Recarregar contexto</button>}
    {conflito && <button type="button" onClick={async () => { try { await onAtualizar(); setConflito(false); setErro("Fazenda atualizada. Confira os dados e envie novamente."); } catch (error) { setErro(mensagem(error)); } }}>Recarregar Fazenda mantendo os campos</button>}
    <div className="mt-form-footer"><button type="button" className="mt-text" onClick={onVoltar} disabled={salvando}>Voltar à Fazenda</button><button className="mt-primary" disabled={salvando || conflito || !contexto}>{salvando ? "Criando…" : "Criar inventário"}</button></div>
  </form><aside className="mt-form-context"><h2>{fazenda.nome}</h2><p>{fazenda.regiao.nome} · {decimal(fazenda.areaProdutiva)} ha produtivos</p></aside></div>;
}

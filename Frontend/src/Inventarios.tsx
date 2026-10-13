import { useEffect, useRef, useState } from "react";
import { PreparacaoEntrega } from "./PreparacaoEntrega";
import { PreviaCiclos } from "./ResultadosCiclo";
import { ErroTrabalho, trabalhoApi, type Clima, type ContextoInventario, type FazendaTrabalho, type Inventario, type Solo } from "./trabalhoApi";
import { useComando } from "./useComando";
import { dataCivil, formatarDecimal as decimal } from "./formatacaoTrabalho";
import type { DestinoRequisito } from "./ciclosApi";
import { Ciclos, type GuardarSaida } from "./Ciclos";
import { DecimalAgricola } from "./AplicacoesAgricolas";
import { AtualizacaoContexto } from "./AtualizacaoContexto";
import { GestaoRevisoes } from "./RevisoesInventario";
import { estadosRevisao } from "./revisoesApi";
import { PhPersonalizado, PhResumo, resolverPh } from "./PhFatores";
import { PersonalizacaoContexto } from "./PersonalizacaoContexto";

const climas: Record<Clima, string> = { COOL: "Frio (Cool)", TEMPERATE: "Temperado (Temperate)", WARM: "Quente (Warm)" };
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";
const fatorRegional = (fatores: Record<string, string>, ...nomes: string[]) => nomes.map(nome => fatores[nome]).find(valor => valor !== undefined && valor !== "") || null;
const exibirFator = (fatores: Record<string, string>, unidade: string, ...nomes: string[]) => {
  const valor = fatorRegional(fatores, ...nomes);
  return valor === null ? "Não disponível nesta Revisão" : `${decimal(valor)} ${unidade} · Referência regional`;
};
function soloComValores(solo?: Solo): Solo | null {
  const ph = solo?.ph?.trim() ?? "";
  const argila = solo?.teorArgilaPercentual?.valor?.trim() ?? "";
  const carbono = solo?.carbonoOrganicoSolo?.valor?.trim() ?? "";
  if (!ph && !argila && !carbono && !solo?.personalizacao) return null;
  return {
    ...(ph || solo?.personalizacao ? { ph } : {}),
    ...(solo?.fonte !== undefined ? { fonte: solo.fonte } : {}),
    ...(solo?.personalizacao ? { personalizacao: solo.personalizacao } : {}),
    ...(argila ? { teorArgilaPercentual: { valor: argila, unidade: "%", fonte: solo?.teorArgilaPercentual?.fonte?.trim() ?? "" } } : {}),
    ...(carbono ? { carbonoOrganicoSolo: { valor: carbono, unidade: "t C/ha", fonte: solo?.carbonoOrganicoSolo?.fonte?.trim() ?? "" } } : {}),
  };
}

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
  const argila = contexto.solo?.teorArgilaPercentual;
  const corg = contexto.solo?.carbonoOrganicoSolo;
  const precipitacao = contexto.precipitacao;
  return <dl className="mt-context-values">
    <div><dt>Região</dt><dd>{contexto.fazenda.regiao.nome}</dd></div>
    <div tabIndex={-1} data-requisito-campo="ph"><dt>pH do solo</dt><dd><PhResumo contexto={contexto} /></dd></div>
    <div tabIndex={-1} data-requisito-campo="teorArgilaPercentual"><dt>Teor de argila (%)</dt><dd>{argila ? `${decimal(argila.valor)} ${argila.unidade} · ${argila.fonte}` : exibirFator(contexto.fatoresRegionais, "%", "clayContent")}</dd></div>
    <div tabIndex={-1} data-requisito-campo="precipitacao"><dt>Precipitação (mm/ano)</dt><dd>{precipitacao ? `${decimal(precipitacao.valor)} ${precipitacao.unidade} · ${precipitacao.fonte}` : exibirFator(contexto.fatoresRegionais, "mm/ano", "precipitationFactor")}</dd></div>
    <div tabIndex={-1} data-requisito-campo="carbonoOrganicoSolo"><dt>Carbono orgânico do solo (0–30 cm)</dt><dd>{corg ? `${decimal(corg.valor)} ${corg.unidade} · ${corg.fonte}` : exibirFator(contexto.fatoresRegionais, "t C/ha", "corg", "CORG")}</dd></div>
    <div><dt>Condição climática</dt><dd>{contexto.condicaoClimatica ? climas[contexto.condicaoClimatica] : "Não confirmada"}</dd></div>
    <div tabIndex={-1} data-requisito-campo="fatoresRegionais"><dt>Destinos regionais PestLCI</dt><dd>
      <p>Frações preservadas para repartir os resultados fora do campo: solo agrícola {exibirFator(contexto.fatoresRegionais, "", "agriculturalSoilFactor")}; solo natural {exibirFator(contexto.fatoresRegionais, "", "naturalVegetationFactor")}; água superficial {exibirFator(contexto.fatoresRegionais, "", "waterFactor")}.</p>
      <p>São referências desta Revisão. A consulta não altera esses fatores; confira a referência regional antes de adotar uma atualização de contexto.</p>
    </dd></div>
  </dl>;
}

function DadoAmbientalInput({ rotulo, unidade, valor, fonte, alterarValor, alterarFonte }: { rotulo: string; unidade: string; valor: string; fonte: string; alterarValor: (valor: string) => void; alterarFonte: (fonte: string) => void }) {
  return <div className="mt-measure mt-environmental-field"><label>{rotulo} ({unidade})<input inputMode="decimal" maxLength={80} value={valor.replace(".", ",")} onChange={e => alterarValor(e.target.value.replace(",", "."))} /></label>
    <label>Fonte de {rotulo.toLocaleLowerCase()}<input maxLength={240} required={!!valor} value={fonte} onChange={e => alterarFonte(e.target.value)} /></label>
    <small>Campo manual opcional. Sem valor, a referência regional congelada será usada.</small></div>;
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
      <section className="mt-form-panel"><h2>Preparação salva</h2>
        <p>{dataCivil(revisao.dataInicial)} a {dataCivil(revisao.dataFinal)}, incluindo as duas datas.</p>
        <p>{revisao.modoTerritorial === "COM_TALHOES" ? "Com Talhões" : "Sem Talhões"} · {decimal(contexto.fazenda.areaProdutiva)} ha produtivos</p>
        <p>Os dados desta Revisão permanecem como estavam na preparação, mesmo que o cadastro da Fazenda mude.</p>
      </section>
      <section className="mt-form-panel"><h2>Contexto ambiental preservado</h2><ContextoAmbiental contexto={contexto} />
        <PersonalizacaoContexto token={token} revisao={revisao} somenteLeitura={somenteLeitura} onSalvo={nova => { const atualizado = { ...item, revisao: nova }; setItem(atualizado); onAtualizado(atualizado); }} />
        <small>Referência regional da planilha Agricycle. Condição climática confirmada pelo Assistente quando informada.</small>
        {!somenteLeitura && <AtualizacaoContexto token={token} revisaoId={revisao.id} climaAtual={contexto.condicaoClimatica} antesDeAbrir={async () => !saida.current || await saida.current()}
          onAdotado={nova => { guardar(null); setItem(atual => ({ ...atual, revisao: nova })); }} />}
      </section>
    </div>
    {revisao.modoTerritorial === "COM_TALHOES" && <section className="mt-section" aria-label="Talhões selecionados"><h2>Talhões selecionados</h2><ul className="mt-plot-list">{contexto.talhoes.map(t => <li key={t.id} tabIndex={-1} data-talhao-id={t.id}><div><strong>{t.nome}</strong>{t.solo && <>
      <p><PhResumo contexto={contexto} soloTalhao={t.solo} /></p>
      {([['teorArgilaPercentual', 'Teor de argila'], ['carbonoOrganicoSolo', 'Carbono orgânico do solo']] as const).map(([campo, nome]) => {
        const medida = t.solo?.[campo];
        return medida ? <p key={campo} tabIndex={-1} data-requisito-campo={campo}>{nome}: {decimal(medida.valor)} {medida.unidade} · {medida.fonte || "Fonte pendente"}</p> : null;
      })}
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
  const [soloPh, setSoloPh] = useState<Solo>({ personalizacao: { ativo: false, campos: [], camposConvertidos: ["ph"] } });
  const [precipitacao, setPrecipitacao] = useState(""), [fontePrecipitacao, setFontePrecipitacao] = useState("");
  const [teorArgila, setTeorArgila] = useState(""), [fonteArgila, setFonteArgila] = useState("");
  const [carbonoOrganico, setCarbonoOrganico] = useState(""), [fonteCarbono, setFonteCarbono] = useState("");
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
    const solo = soloComValores({ ...soloPh,
      ...(teorArgila ? { teorArgilaPercentual: { valor: teorArgila, unidade: "%", fonte: fonteArgila } } : {}),
      ...(carbonoOrganico ? { carbonoOrganicoSolo: { valor: carbonoOrganico, unidade: "t C/ha", fonte: fonteCarbono } } : {}),
    });
    const dados = { nome, dataInicial, dataFinal, modoTerritorial: modo, talhaoIds: modo === "COM_TALHOES" ? selecionados : [],
      condicaoClimatica: clima || null, solo, precipitacao: precipitacao ? { valor: precipitacao, unidade: "mm/ano", fonte: fontePrecipitacao } : undefined,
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
    <fieldset className="mt-form-panel" disabled={salvando}><legend>Nome e período</legend><div className="mt-form-grid">
      <label className="mt-wide">Nome do inventário<input required maxLength={160} value={nome} onChange={e => setNome(e.target.value)} /></label>
      <label>Data inicial<input type="date" required value={dataInicial} onChange={e => setDataInicial(e.target.value)} /></label>
      <label>Data final<input type="date" required value={dataFinal} onChange={e => setDataFinal(e.target.value)} /></label>
    </div><small>O período inclui as duas datas e deve abranger os Ciclos avaliados.</small></fieldset>
    <fieldset className="mt-form-panel" disabled={salvando}><legend>Organização territorial</legend><div className="mt-territory-options">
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
      </select></label><small>Confirme a condição climática quando as aplicações agrícolas exigirem. Ela não é deduzida da ecozona.</small>
      {contexto && <PhPersonalizado nome="pH do solo" escopo="da Revisão" solo={soloPh} alterar={setSoloPh} referencia={resolverPh({ ...contexto, solo: null })} />}
      <div className="mt-form-grid">
        <DadoAmbientalInput rotulo="Precipitação anual" unidade="mm/ano" valor={precipitacao} fonte={fontePrecipitacao} alterarValor={setPrecipitacao} alterarFonte={setFontePrecipitacao} />
        <DadoAmbientalInput rotulo="Teor de argila" unidade="%" valor={teorArgila} fonte={fonteArgila} alterarValor={setTeorArgila} alterarFonte={setFonteArgila} />
        <DadoAmbientalInput rotulo="Carbono orgânico do solo (0–30 cm)" unidade="t C/ha" valor={carbonoOrganico} fonte={fonteCarbono} alterarValor={setCarbonoOrganico} alterarFonte={setFonteCarbono} />
      </div>
      {modo === "COM_TALHOES" && selecionados.length > 0 && <section className="mt-area-distribution" aria-label="Ajustes de solo por Talhão"><h3>Ajustes opcionais por Talhão</h3>
        <p>Os blocos distribuídos usam o ajuste de seu Talhão. Os blocos consolidados usam o ajuste geral ou a referência regional.</p>
        {fazenda.talhoes.filter(t => selecionados.includes(t.id)).map(t => {
          const solo = solosTalhoes[t.id] ?? {};
          return <div className="mt-area-parcel" key={t.id}><h4>{t.nome}</h4><div className="mt-form-grid">
            {contexto && <PhPersonalizado nome={`pH do solo em ${t.nome}`} escopo={`do Talhão ${t.nome}`} solo={solo} alterar={valor => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: valor }))} referencia={resolverPh({ ...contexto, solo: soloPh })} />}
            <DadoAmbientalInput rotulo={`Teor de argila em ${t.nome}`} unidade="%" valor={solo.teorArgilaPercentual?.valor ?? ""} fonte={solo.teorArgilaPercentual?.fonte ?? ""}
              alterarValor={valor => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: { ...solo, teorArgilaPercentual: { valor, unidade: "%", fonte: solo.teorArgilaPercentual?.fonte ?? "" } } }))}
              alterarFonte={fonte => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: { ...solo, teorArgilaPercentual: { valor: solo.teorArgilaPercentual?.valor ?? "", unidade: "%", fonte } } }))} />
            <DadoAmbientalInput rotulo={`Carbono orgânico em ${t.nome} (0–30 cm)`} unidade="t C/ha" valor={solo.carbonoOrganicoSolo?.valor ?? ""} fonte={solo.carbonoOrganicoSolo?.fonte ?? ""}
              alterarValor={valor => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: { ...solo, carbonoOrganicoSolo: { valor, unidade: "t C/ha", fonte: solo.carbonoOrganicoSolo?.fonte ?? "" } } }))}
              alterarFonte={fonte => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: { ...solo, carbonoOrganicoSolo: { valor: solo.carbonoOrganicoSolo?.valor ?? "", unidade: "t C/ha", fonte } } }))} />
          </div></div>;
        })}
      </section>}
    </fieldset>
    {erro && <p className="mt-error" role="alert">{erro}</p>}
    {exibirErroSelecao && modo === "COM_TALHOES" && !selecionados.length && <p className="mt-error" role="alert">Selecione ao menos um Talhão.</p>}
    {erro && !contexto && <button type="button" onClick={() => { setErro(""); setTentativaContexto(v => v + 1); }}>Recarregar contexto</button>}
    {conflito && <button type="button" onClick={async () => { try { await onAtualizar(); setConflito(false); setErro("Fazenda atualizada. Confira os dados e envie novamente."); } catch (error) { setErro(mensagem(error)); } }}>Recarregar Fazenda mantendo os campos</button>}
    <div className="mt-form-footer"><button type="button" className="mt-text" onClick={onVoltar} disabled={salvando}>Voltar à Fazenda</button><button className="mt-primary" disabled={salvando || conflito || !contexto}>{salvando ? "Criando…" : "Criar inventário"}</button></div>
  </form><aside className="mt-form-context"><h2>{fazenda.nome}</h2><p>Cada Inventário é uma avaliação independente. Períodos sobrepostos são permitidos.</p><p>A preparação define as referências da primeira Revisão.</p></aside></div>;
}

import { useEffect, useState } from "react";
import { ErroTrabalho, trabalhoApi, type Clima, type ContextoInventario, type FazendaTrabalho, type Inventario, type Solo } from "./trabalhoApi";
import { useComando } from "./useComando";
import { formatarDecimal as decimal } from "./formatacaoTrabalho";
import { Ciclos, type GuardarSaida } from "./Ciclos";
import { DecimalAgricola } from "./AplicacoesAgricolas";

const dataCivil = (valor: string) => valor.split("-").reverse().join("/");
const climas: Record<Clima, string> = { COOL: "Frio (Cool)", TEMPERATE: "Temperado (Temperate)", WARM: "Quente (Warm)" };
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível concluir a operação.";

export function ListaInventarios({ itens, onAbrir }: { itens: Inventario[]; onAbrir: (item: Inventario) => void }) {
  const [busca, setBusca] = useState("");
  const visiveis = itens.filter(i => i.nome.toLocaleLowerCase().includes(busca.toLocaleLowerCase()));
  return <section className="mt-section" aria-label="Inventários">
    <div className="mt-section-head"><h2>Inventários <span>({itens.length})</span></h2><label className="mt-search">Buscar inventário<input type="search" value={busca} onChange={e => setBusca(e.target.value)} /></label></div>
    {!itens.length ? <div className="mt-empty"><h2>Seus Inventários aparecerão aqui</h2><p>Abra uma Fazenda para preparar o primeiro Inventário.</p></div>
      : <div className="mt-inventory-list">{visiveis.map(item => <article key={item.id}>
        <div><h3>{item.nome}</h3><p>{item.revisao.contexto.fazenda.nome}</p><small>Revisão {item.revisao.numero} · Rascunho{item.bloqueadoParaEdicao ? " · Somente leitura" : ""}</small></div>
        <p>{dataCivil(item.revisao.dataInicial)} a {dataCivil(item.revisao.dataFinal)}</p>
        <button onClick={() => onAbrir(item)} aria-label={`Abrir inventário ${item.nome}`}>Abrir inventário</button>
      </article>)}</div>}
    {!!itens.length && !visiveis.length && <p>Nenhum Inventário encontrado para essa busca.</p>}
  </section>;
}

export function ContextoAmbiental({ contexto }: { contexto: ContextoInventario }) {
  return <dl className="mt-context-values">
    <div><dt>Região</dt><dd>{contexto.fazenda.regiao.nome}</dd></div>
    <div><dt>pH do solo</dt><dd><span>{decimal(contexto.solo?.ph ?? contexto.fatoresRegionais.soilPh)}</span> · {contexto.solo ? `Ajuste da Revisão: ${contexto.solo.fonte}` : "Referência regional"}</dd></div>
    <div><dt>Teor de argila (%)</dt><dd>{decimal(contexto.fatoresRegionais.clayContent)}</dd></div>
    <div><dt>Precipitação (mm/ano)</dt><dd>{decimal(contexto.fatoresRegionais.precipitationFactor)}</dd></div>
    <div><dt>Condição climática</dt><dd>{contexto.condicaoClimatica ? climas[contexto.condicaoClimatica] : "Não confirmada"}</dd></div>
  </dl>;
}

export function InventarioDetalhe({ item, token, somenteLeitura, guardarSaida }: { item: Inventario; token: string; somenteLeitura: boolean; guardarSaida: GuardarSaida }) {
  const { revisao } = item;
  const contexto = revisao.contexto;
  return <>
    <div className="mt-inventory-detail">
      <section className="mt-form-panel"><p className="mt-revision-state">Revisão {revisao.numero} · Rascunho</p><h2>Preparação salva</h2>
        <p>{dataCivil(revisao.dataInicial)} a {dataCivil(revisao.dataFinal)}, incluindo as duas datas.</p>
        <p>{revisao.modoTerritorial === "COM_TALHOES" ? "Com Talhões" : "Sem Talhões"} · {decimal(contexto.fazenda.areaProdutiva)} ha produtivos</p>
        <p>Os dados desta Revisão permanecem como estavam na preparação, mesmo que o cadastro da Fazenda mude.</p>
      </section>
      <section className="mt-form-panel"><h2>Contexto ambiental preservado</h2><ContextoAmbiental contexto={contexto} />
        <small>Referência regional da planilha Agricycle. Condição climática confirmada pelo Assistente quando informada.</small>
      </section>
    </div>
    {revisao.modoTerritorial === "COM_TALHOES" && <section className="mt-section" aria-label="Talhões selecionados"><h2>Talhões selecionados</h2><ul className="mt-plot-list">{contexto.talhoes.map(t => <li key={t.id}><div><strong>{t.nome}</strong>{t.solo && <p>pH {decimal(t.solo.ph)} · {t.solo.fonte}</p>}</div><span>{decimal(t.area)} ha</span></li>)}</ul></section>}
    <Ciclos token={token} inventario={item} somenteLeitura={somenteLeitura} guardarSaida={guardarSaida} />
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
  const [ph, setPh] = useState(""), [fontePh, setFontePh] = useState("");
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
    if (dataFinal < dataInicial) { setErro("A data final deve ser igual ou posterior à inicial."); return; }
    if (modo === "COM_TALHOES" && !selecionados.length) { setExibirErroSelecao(true); return; }
    const dados = { nome, dataInicial, dataFinal, modoTerritorial: modo, talhaoIds: modo === "COM_TALHOES" ? selecionados : [],
      condicaoClimatica: clima || null, solo: ph ? { ph, fonte: fontePh } : null,
      solosTalhoes: modo === "COM_TALHOES" ? selecionados.filter(id => solosTalhoes[id]?.ph).map(talhaoId => ({ talhaoId, solo: solosTalhoes[talhaoId] })) : [], versaoEsperada: fazenda.versao };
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
      <div className="mt-form-grid"><DecimalAgricola nome="pH do solo (ajuste opcional)" valor={ph} alterar={setPh} />
        {ph && <label>Fonte do pH<input required maxLength={240} value={fontePh} onChange={e => setFontePh(e.target.value)} /></label>}
      </div><small>O ajuste substitui o pH regional para os Ciclos desta Revisão. Sem ajuste, será usada a referência regional preservada.</small>
      {modo === "COM_TALHOES" && selecionados.length > 0 && <section className="mt-area-distribution" aria-label="Ajustes de solo por Talhão"><h3>Ajustes opcionais por Talhão</h3>
        <p>Os blocos distribuídos usam o ajuste de seu Talhão. Os blocos consolidados usam o ajuste geral ou a referência regional.</p>
        {fazenda.talhoes.filter(t => selecionados.includes(t.id)).map(t => {
          const solo = solosTalhoes[t.id] ?? { ph: "", fonte: "" };
          return <div className="mt-area-parcel" key={t.id}><h4>{t.nome}</h4><div className="mt-form-grid">
            <DecimalAgricola nome={`pH do solo em ${t.nome}`} valor={solo.ph} alterar={valor => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: { ...solo, ph: valor } }))} />
            {solo.ph && <label>Fonte do pH em {t.nome}<input required maxLength={240} value={solo.fonte} onChange={e => setSolosTalhoes(atuais => ({ ...atuais, [t.id]: { ...solo, fonte: e.target.value } }))} /></label>}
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

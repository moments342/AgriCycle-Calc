import { useEffect, useRef, useState, type ReactNode, type Ref } from "react";
import { Exportacoes } from "./Exportacoes";
import { PreviaCiclos } from "./ResultadosCiclo";
import { ErroTrabalho, trabalhoApi, localizacaoFazenda, type Clima, type ContextoInventario, type FazendaTrabalho, type Inventario, type Solo } from "./trabalhoApi";
import { useComando } from "./useComando";
import { useMenuHorizontal } from "./useMenuHorizontal";
import { dataCivil, normalizarBusca, formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import type { DestinoRequisito } from "./ciclosApi";
import type { CorrecaoSolicitada, PendenciaDocumento } from "./pendenciasCiclo";
import { Ciclos, type GuardarSaida } from "./Ciclos";
import { VisaoGeralInventario } from "./VisaoGeralInventario";

import { AtualizacaoContexto } from "./AtualizacaoContexto";
import { GestaoRevisoes } from "./RevisoesInventario";
import { estadosRevisao, revisoesApi } from "./revisoesApi";
import { PhResumo } from "./PhFatores";
import { SoloNitrogenioResumo, resolverChuva, resolverSolo } from "./SoloNitrogenioFatores";
import { AjudaContextual } from "./AjudaContextual";
import { PersonalizacaoContexto } from "./PersonalizacaoContexto";
import { FatoresContexto } from "./FatoresContexto";
import { IconeInventario } from "./IconeInventario";
import { useNavegacaoTrabalho } from "./useNavegacaoTrabalho";
import type { AreaInventario } from "./rotasTrabalho";
import "./inventario.css";

const areasInventario = [
  { nome: "Visão geral", icone: "overview" }, { nome: "Escopo e contexto", icone: "context" },
  { nome: "Ciclos produtivos", icone: "cycles" }, { nome: "Resultados", icone: "results" }, { nome: "Exportações", icone: "exports" },
] as const;

const climas: Record<Clima, string> = { COOL: "Frio", TEMPERATE: "Temperado", WARM: "Quente" };
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";
function soloComValores(solo?: Solo): Solo | null { return solo && Object.keys(solo).length ? solo : null; }

export function ListaInventarios({ itens, onAbrir }: { itens: Inventario[]; onAbrir: (item: Inventario) => void }) {
  const [busca, setBusca] = useState("");
  const filtro = normalizarBusca(busca);
  const visiveis = itens.filter(i => normalizarBusca(i.nome).includes(filtro));
  return <section className="mt-section" aria-label="Inventários">
    <div className="mt-section-head"><h2>Inventários <span>({filtro ? `${visiveis.length} de ${itens.length}` : itens.length})</span></h2><label className="mt-search">Buscar inventário<input type="search" value={busca} onChange={e => setBusca(e.target.value)} /></label></div>
    {!itens.length ? <div className="mt-empty"><p>Esta Fazenda ainda não tem Inventários.</p></div>
      : <div className="mt-inventory-list">{visiveis.map(item => <article key={item.id}>
        <div><h3>{item.nome}</h3><small>Revisão {item.revisao.numero} · {item.revisao.id === item.revisaoOficialId ? "Oficial" : estadosRevisao[item.revisao.estado]}{item.bloqueadoParaEdicao ? " · Somente leitura" : ""}</small></div>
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
  function valor(dado: ReturnType<typeof resolverSolo>) {
    return `${dado.erro ? "Valor pendente" : `${formatarDecimal(dado.valor)}${dado.unidade === "%" ? "" : " "}${dado.unidade}`} · ${dado.origem}`;
  }
  return <dl className="mt-context-values">
    <div><dt>Município</dt><dd>{localizacaoFazenda(contexto.fazenda)}</dd></div>
    <div tabIndex={-1} data-requisito-campo="ph"><dt>pH do solo</dt><dd><PhResumo contexto={contexto} /></dd></div>
    <div tabIndex={-1} data-requisito-campo="teorArgilaPercentual"><dt>Teor de argila</dt><dd>{valor(argila)}</dd></div>
    <div tabIndex={-1} data-requisito-campo="precipitacao"><dt>Precipitação</dt><dd>{valor(precipitacao)}</dd></div>
    <div tabIndex={-1} data-requisito-campo="carbonoOrganicoSolo"><dt>Carbono orgânico do solo (0–30 cm)</dt><dd>{valor(corg)}</dd></div>
    <div><dt>Condição climática</dt><dd>{contexto.condicaoClimatica ? climas[contexto.condicaoClimatica] : "Não confirmada"}</dd></div>
  </dl>;
}

export function InventarioDetalhe({ item: inicial, token, somenteLeitura: bloqueado, guardarSaida, onAtualizado, onVoltar, acoesCadastro, tituloRef }: { item: Inventario; token: string; somenteLeitura: boolean; guardarSaida: GuardarSaida; onAtualizado: (item: Inventario) => void; onVoltar: () => void; acoesCadastro?: ReactNode; tituloRef?: Ref<HTMLHeadingElement> }) {
  const [item, setItem] = useState(inicial);
  useEffect(() => setItem(inicial), [inicial]);
  const { revisao } = item;
  const somenteLeitura = bloqueado || revisao.estado !== "RASCUNHO" || revisao.id !== item.rascunhoAtivoId;
  const { rota, atualizar: atualizarRota } = useNavegacaoTrabalho();
  const secao = rota.area ?? "Visão geral";
  const emContexto = secao === "Escopo e contexto";
  // Antes da primeira leitura editável, atualizar também os rascunhos salvos
  // com versões anteriores dos cálculos. As próximas edições já fazem isso ao salvar.
  const [sincronizada, setSincronizada] = useState("");
  const [contextoConferido, setContextoConferido] = useState(false);
  const [erroCalculo, setErroCalculo] = useState("");
  const [tentativa, setTentativa] = useState(0);
  useEffect(() => {
    if (somenteLeitura) { setSincronizada(""); return; }
    if (!emContexto) setContextoConferido(false);
    if (sincronizada === revisao.id && (!emContexto || contextoConferido)) return;
    let cancelada = false;
    setErroCalculo("");
    async function atualizar() {
      try {
        // Edições nos ciclos avançam a versão da revisão. Ao entrar no contexto,
        // carregamos a versão que deve acompanhar a próxima alteração dos fatores.
        const versao = sincronizada === revisao.id ? null : await revisoesApi.sincronizarCalculos(token, revisao.id);
        if (cancelada) return;
        if (versao !== revisao.versao) {
          const atual = await revisoesApi.obter(token, revisao.id);
          if (cancelada) return;
          setItem(anterior => ({ ...anterior, revisao: atual }));
        }
        setContextoConferido(emContexto);
        setSincronizada(revisao.id);
      } catch (erro) {
        if (!cancelada) setErroCalculo(mensagem(erro));
      }
    }
    void atualizar();
    return () => { cancelada = true; };
  }, [token, revisao.id, revisao.versao, somenteLeitura, sincronizada, tentativa, emContexto, contextoConferido]);
  const contexto = revisao.contexto;
  function setSecao(area: AreaInventario) {
    if (area !== secao || rota.apenasPendencias) atualizarRota({ area, cicloId: undefined, secao: undefined, consulta: undefined, previa: undefined, cicloPreviaId: undefined, apenasPendencias: undefined });
  }
  const [editorAberto, setEditorAberto] = useState(false);
  const [correcao, setCorrecao] = useState<CorrecaoSolicitada>();
  useEffect(() => { if (correcao && correcao.cicloId !== rota.cicloId) setCorrecao(undefined); }, [rota.cicloId, correcao]);
  function abrirCiclo(cicloId: string, pendencia?: PendenciaDocumento, corrigir?: { motor?: string }) {
    setCorrecao(!somenteLeitura && (pendencia || corrigir) ? { cicloId, pendencia, motor: corrigir?.motor } : undefined);
    atualizarRota({ area: "Ciclos produtivos", cicloId, secao: undefined, previa: undefined, consulta: undefined,
      cicloPreviaId: undefined, apenasPendencias: undefined });
  }
  function verPendencias() {
    atualizarRota({ area: "Resultados", apenasPendencias: true, cicloId: undefined, secao: undefined,
      previa: undefined, cicloPreviaId: undefined, consulta: undefined });
  }
  const corrigirCiclo = somenteLeitura ? undefined : (id: string, motor?: string) => abrirCiclo(id, undefined, { motor });
  const [retornoCalculos, setRetornoCalculos] = useState<{ cicloId: string; destino: DestinoRequisito } | null>(null);
  const painelContexto = useRef<HTMLDivElement>(null);
  const conferindo = !somenteLeitura && (sincronizada !== revisao.id || emContexto && !contextoConferido);
  const menuAreas = useMenuHorizontal(secao, conferindo ? "aguardando" : "pronto");
  const menu = useRef<HTMLDetailsElement>(null);
  useEffect(() => {
    function fecharFora(evento: MouseEvent) { if (!document.querySelector("dialog:modal") && evento.target instanceof Node && !menu.current?.contains(evento.target)) menu.current?.removeAttribute("open"); }
    function fecharTeclado(evento: KeyboardEvent) {
      if (evento.key === "Escape" && menu.current?.open && !document.querySelector("dialog:modal")) { menu.current.open = false; menu.current.querySelector("summary")?.focus(); }
    }
    document.addEventListener("click", fecharFora); document.addEventListener("keydown", fecharTeclado);
    return () => { document.removeEventListener("click", fecharFora); document.removeEventListener("keydown", fecharTeclado); };
  }, []);
  useEffect(() => {
    if (conferindo || secao !== "Escopo e contexto" || !retornoCalculos) return;
    const { destino } = retornoCalculos;
    const talhao = ["ph", "teorArgilaPercentual", "carbonoOrganicoSolo"].includes(destino.campo) && destino.talhaoId
      ? painelContexto.current?.querySelector<HTMLElement>(`[data-talhao-id="${CSS.escape(destino.talhaoId)}"]`) : null;
    const seletor = `[data-requisito-campo="${CSS.escape(destino.campo)}"]`;
    const campo = talhao?.querySelector<HTMLElement>(`input${seletor}`) || painelContexto.current?.querySelector<HTMLElement>(`input${seletor}`)
      || talhao?.querySelector<HTMLElement>(seletor) || talhao || painelContexto.current?.querySelector<HTMLElement>(seletor);
    campo?.focus(); campo?.scrollIntoView({ block: "center" });
  }, [secao, retornoCalculos, conferindo]);
  const saida = useRef<(() => Promise<boolean>) | null>(null);
  function guardar(salvar: (() => Promise<boolean>) | null) { saida.current = salvar; guardarSaida(salvar); }
  async function navegar(destino: AreaInventario, retornarAosCalculos = false) {
    if (!saida.current || await saida.current()) {
      if (!retornarAosCalculos) setRetornoCalculos(null);
      menu.current?.removeAttribute("open");
      if (retornarAosCalculos && retornoCalculos) atualizarRota({ area: destino, cicloId: retornoCalculos.cicloId, secao: undefined, consulta: true, previa: undefined });
      else setSecao(destino);
    }
  }
  function selecionar(novo: Inventario, resultados: boolean) {
    guardar(null); setRetornoCalculos(null); setItem(novo);
    atualizarRota({ revisaoId: novo.revisao.id, area: resultados ? "Resultados" : "Ciclos produtivos", cicloId: undefined, secao: undefined, consulta: undefined, previa: undefined, cicloPreviaId: undefined, apenasPendencias: undefined });
  }
  const estado = revisao.id === item.revisaoOficialId ? "Oficial" : estadosRevisao[revisao.estado];
  if (conferindo) return erroCalculo
    ? <section className="mt-section"><p role="alert" className="mt-error">{erroCalculo}</p>
      <button onClick={() => setTentativa(n => n + 1)}>Tentar novamente</button>
      <button onClick={onVoltar}>Voltar aos inventários</button></section>
    : <p role="status">{emContexto ? "Conferindo o contexto…" : "Conferindo os cálculos do inventário…"}</p>;
  return <GestaoRevisoes token={token} item={item} bloqueado={bloqueado} antesDeAbrir={async () => !saida.current || await saida.current()}
    onVerPendencias={verPendencias}
    onSelecionar={selecionar} onAtualizado={(novo, resultados) => { selecionar(novo, resultados); onAtualizado(novo); }}>
    {({ acoes, conferirFinalizacao, historico, descarte, erro, possuiAcoes }) => <div className={`mt-inventory-workspace${editorAberto ? " mt-inventory-editing" : ""}`}>
      <details className={`mt-inventory-tools mt-inventory-sidebar${editorAberto ? " mt-inventory-tools-compact" : ""}`} open={!editorAberto}>
        <summary>Contexto e ações do Inventário <span>Revisão {revisao.numero}</span></summary>
        <div className="mt-inventory-sidebar-inner">
          <nav ref={menuAreas} className="mt-inventory-side-nav" aria-label="Áreas do Inventário">{areasInventario.map(s => <button key={s.nome} aria-current={secao === s.nome ? "page" : undefined} onClick={() => void navegar(s.nome)}><IconeInventario nome={s.icone} />{s.nome}</button>)}</nav>
          <div className="mt-inventory-sidebar-foot">{!item.revisaoOficialId && <p>Sem resultado oficial</p>}{historico}</div>
        </div>
      </details>
      <div className="mt-inventory-content">
        <header className="mt-inventory-heading"><div><h1 ref={tituloRef} tabIndex={-1}>{item.nome}</h1><div className="mt-inventory-title-meta"><span>{/^fazenda\b/i.test(contexto.fazenda.nome) ? contexto.fazenda.nome : `Fazenda ${contexto.fazenda.nome}`}</span><h2>Revisão {revisao.numero} · <span className={`mt-inventory-badge${revisao.estado === "FINALIZADA" ? " mt-inventory-badge-final" : ""}`}>{estado}</span></h2></div></div>
          <div className="mt-inventory-heading-actions"><button className="mt-inventory-back" onClick={onVoltar} aria-label="Inventários da Fazenda"><IconeInventario nome="back" /><span>Inventários da Fazenda</span></button>
            <details className={`mt-inventory-actions-menu${!possuiAcoes && !acoesCadastro ? " mt-inventory-actions-consulta" : ""}`} ref={menu}><summary aria-label="Ações do Inventário"><IconeInventario nome="more" /></summary><div className="mt-inventory-menu-content" aria-label="Ações do Inventário">
              {acoes}<div className="mt-inventory-history-mobile">{historico}</div>{acoesCadastro}{descarte}
            </div></details>
          </div>
        </header>
        {!item.rascunhoAtivoId && <p className="mt-inventory-notice">Sem rascunho ativo</p>}
        {revisao.id === item.rascunhoAtivoId && item.revisaoOficialId && <p className="mt-inventory-notice">Correção em andamento. O Resultado oficial permanece preservado.</p>}
        {erro}
    {secao === "Exportações" ? <Exportacoes key={revisao.id} token={token} item={item} bloqueado={bloqueado} />
      : secao === "Resultados" ? <PreviaCiclos key={`${revisao.id}:${!!rota.apenasPendencias}`} token={token} revisaoId={revisao.id}
        apenasPendenciasInicial={rota.apenasPendencias} onCorrigirCiclo={corrigirCiclo}
        finalizada={revisao.estado === "FINALIZADA"} oficial={revisao.id === item.revisaoOficialId} podeExportar={!bloqueado} somenteLeitura={somenteLeitura} guardarSaida={guardar} onVoltar={() => void navegar("Ciclos produtivos")} /> : secao === "Escopo e contexto" ? <div ref={painelContexto}>
    {retornoCalculos && <div className="mt-actions mt-content-actions"><button onClick={() => void navegar("Ciclos produtivos", true)}>Voltar a Cálculos deste Ciclo</button></div>}
    <div className="mt-inventory-detail">
      <section className="mt-form-panel"><div className="mt-factor-heading"><h2>Preparação salva</h2><AjudaContextual sobre="preparação salva">É o conjunto de dados escolhido para esta Revisão: período, organização territorial e contexto da Fazenda. Ele fica preservado para que a avaliação continue usando a mesma base, mesmo se o cadastro da Fazenda mudar depois.</AjudaContextual></div>
        <p>{dataCivil(revisao.dataInicial)} a {dataCivil(revisao.dataFinal)}, incluindo as duas datas.</p>
        <p>{revisao.modoTerritorial === "COM_TALHOES" ? "Com Talhões" : "Sem Talhões"} · {formatarDecimal(contexto.fazenda.areaProdutiva)} ha produtivos</p>
      </section>
      <section className="mt-form-panel"><div className="mt-factor-heading"><h2>Contexto ambiental preservado</h2><AjudaContextual sobre="contexto ambiental preservado">Reúne os catálogos de culturas e insumos e as referências ambientais usadas nesta Revisão. Esses dados indicam a origem dos valores automáticos dos cálculos. Consultar o contexto não incorpora atualizações; adotar outro contexto exige uma ação explícita.</AjudaContextual></div><ContextoAmbiental contexto={contexto} />
        <PersonalizacaoContexto token={token} revisao={revisao} somenteLeitura={somenteLeitura} onSalvo={nova => { const atualizado = { ...item, revisao: nova }; setItem(atualizado); onAtualizado(atualizado); }} />
        {revisao.estado === "RASCUNHO" && contexto.condicaoClimatica !== "WARM" && <small>O clima acima é o que foi salvo nesta revisão. Novos cálculos usam a condição climática Quente.</small>}
        {!somenteLeitura && <AtualizacaoContexto token={token} revisaoId={revisao.id} antesDeAbrir={async () => !saida.current || await saida.current()}
          onAdotado={nova => { guardar(null); setItem(atual => ({ ...atual, revisao: nova })); }} />}
      </section>
    </div>
    {revisao.modoTerritorial === "COM_TALHOES" && <section className="mt-section" aria-label="Talhões selecionados"><h2>Talhões selecionados</h2><ul className="mt-plot-list">{contexto.talhoes.map(t => <li key={t.id} tabIndex={-1} data-talhao-id={t.id}><div><strong>{t.nome}</strong>
      <p><PhResumo contexto={contexto} soloTalhao={t.solo} /></p>
      <SoloNitrogenioResumo contexto={contexto} soloTalhao={t.solo} />
    </div><span>{formatarDecimal(t.area)} ha</span></li>)}</ul></section>}
    </div> : secao === "Visão geral" ? <VisaoGeralInventario key={`${revisao.id}:${revisao.versao}`} token={token} revisao={revisao}
      onAbrirCiclo={abrirCiclo} onVerPendencias={verPendencias}
      onCiclos={() => void navegar("Ciclos produtivos")} onResultados={() => void navegar("Resultados")} onFinalizar={conferirFinalizacao} />
      : <Ciclos key={`${revisao.id}:${revisao.versao}`} token={token} inventario={item} podeExportar={!bloqueado} somenteLeitura={somenteLeitura} guardarSaida={guardar}
      correcao={correcao} onCorrigirCiclo={corrigirCiclo} onAbrirCiclo={abrirCiclo}
      onEditorAberto={setEditorAberto} onContexto={(cicloId, destino) => { guardar(null); setRetornoCalculos({ cicloId, destino }); setSecao("Escopo e contexto"); }} />}
      </div>
    </div>}
  </GestaoRevisoes>;
}

export function InventarioForm({ token, fazenda, onVoltar, onAtualizar, onSalvo }: {
  token: string; fazenda: FazendaTrabalho; onVoltar: () => void; onAtualizar: () => Promise<void>; onSalvo: (item: Inventario) => void;
}) {
  const [nome, setNome] = useState("");
  const [dataInicial, setDataInicial] = useState("");
  const [dataFinal, setDataFinal] = useState("");
  const [modo, setModo] = useState<"COM_TALHOES" | "SEM_TALHOES">("SEM_TALHOES");
  const [selecionados, setSelecionados] = useState<string[]>([]);
  const clima: Clima = "WARM";
  const [soloPh, setSoloPh] = useState<Solo>({ personalizacao: { ativo: false, campos: [], camposConvertidos: ["ph"] }, personalizacaoNitrogenio: {ativo:false, campos:[],camposConvertidos:["teorArgilaPercentual","carbonoOrganicoSolo"]} });
  const [chuva, setChuva] = useState<Partial<ContextoInventario>>({personalizacaoPrecipitacao:{ativo:false,campos:[],camposConvertidos:["precipitacao"]}});
  const [solosTalhoes, setSolosTalhoes] = useState<Record<string, Solo>>({});
  const [contexto, setContexto] = useState<ContextoInventario | null>(null);
  const [erro, setErro] = useState("");
  const [recarregada, setRecarregada] = useState(false);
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
    setErro(""); setRecarregada(false); setExibirErroSelecao(false);
    if (dataFinal < dataInicial) { setErro("A data final deve ser igual ou posterior à data inicial."); return; }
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
  const comTalhoes = modo === "COM_TALHOES";
  return <div className="mt-form-layout"><form onSubmit={salvar}>
    <fieldset className="mt-form-panel" disabled={salvando}><legend><span>Nome e período</span> <AjudaContextual sobre="preparação do Inventário">O nome identifica a avaliação desta Fazenda. O período delimita as datas em que todos os Ciclos avaliados devem caber, incluindo o dia inicial e o final. Inventários são avaliações independentes da mesma Fazenda e podem ter períodos sobrepostos.</AjudaContextual></legend><div className="mt-form-grid">
      <label className="mt-wide">Nome do inventário<input required maxLength={160} value={nome} onChange={e => setNome(e.target.value)} /></label>
      <label>Data inicial<input type="date" required value={dataInicial} onChange={e => setDataInicial(e.target.value)} /></label>
      <label>Data final<input type="date" required value={dataFinal} onChange={e => setDataFinal(e.target.value)} /></label>
    </div></fieldset>
    <fieldset className="mt-form-panel" disabled={salvando}><legend><span>Organização territorial</span> <AjudaContextual sobre="organização territorial do Inventário">Sem divisão por Talhão, informe a área e a produção total de cada Ciclo. No modo Por Talhão, você pode iniciar um Ciclo de verão e outro de inverno em cada Talhão e informar a produtividade por hectare.</AjudaContextual></legend><p>Como deseja informar os dados da área produtiva?</p><div className="mt-territory-options">
      <label><input type="radio" name="modo" checked={modo === "SEM_TALHOES"} onChange={() => setModo("SEM_TALHOES")} />Toda a área produtiva em uma única entrada</label>
      <label><input type="radio" name="modo" checked={modo === "COM_TALHOES"} onChange={() => setModo("COM_TALHOES")} />Por Talhão</label>
    </div>{modo === "COM_TALHOES" && <><p>Selecione os Talhões que participarão do Inventário.</p><div className="mt-territory-options mt-plot-options">{!fazenda.talhoes.length ? <p>Esta Fazenda ainda não possui Talhões. Use a entrada para toda a área produtiva ou volte ao cadastro.</p> : fazenda.talhoes.map(t => <label key={t.id}>
      <input type="checkbox" checked={selecionados.includes(t.id)} onChange={e => setSelecionados(atuais => e.target.checked ? [...atuais, t.id] : atuais.filter(id => id !== t.id))} />{t.nome} · {formatarDecimal(t.area)} ha
    </label>)}</div></>}</fieldset>
    <fieldset className="mt-form-panel" disabled={salvando}><legend>Contexto ambiental</legend>
      <div id="mt-contexto">{contexto ? <ContextoAmbiental contexto={{ ...contexto, ...chuva, solo: soloPh, condicaoClimatica: clima }} /> : !erro && <p role="status">Carregando contexto…</p>}</div>
      {contexto && <FatoresContexto contexto={{ ...contexto, ...chuva }} solo={soloPh} alterarSolo={setSoloPh} alterarChuva={setChuva}
        talhoes={modo === "COM_TALHOES" ? fazenda.talhoes.filter(t => selecionados.includes(t.id)).map(t => ({ ...t, solo: solosTalhoes[t.id] ?? {} })) : []}
        alterarTalhao={(id, solo) => setSolosTalhoes(atuais => ({ ...atuais, [id]: solo }))} />}
    </fieldset>
    {erro && <p className="mt-error" role="alert">{erro}</p>}
    {recarregada && contexto && !erro && <p role="status">Fazenda atualizada. Confira os dados e envie novamente.</p>}
    {exibirErroSelecao && modo === "COM_TALHOES" && !selecionados.length && <p className="mt-error" role="alert">Selecione ao menos um Talhão.</p>}
    {erro && !contexto && <button type="button" onClick={() => { setErro(""); setTentativaContexto(v => v + 1); }}>Recarregar contexto</button>}
    {conflito && <button type="button" onClick={async () => { try { await onAtualizar(); setConflito(false); setErro(""); setRecarregada(true); } catch (error) { setErro(mensagem(error)); } }}>Recarregar Fazenda mantendo os campos</button>}
    <div className="mt-form-footer"><button type="button" className="mt-text" onClick={onVoltar} disabled={salvando}>Voltar à Fazenda</button><button className="mt-primary" disabled={salvando || conflito || !contexto}>{salvando ? "Criando…" : "Criar inventário"}</button></div>
  </form><aside className="mt-form-context"><h2>{fazenda.nome}</h2><p>{localizacaoFazenda(fazenda)} · {formatarDecimal(fazenda.areaProdutiva)} ha produtivos</p></aside></div>;
}

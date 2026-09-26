import { ResiduosCicloForm, ResumoResiduos } from "./ResiduosCiclo";
import { CorrecaoCiclo } from "./CorrecaoCiclo";
import { useEffect, useRef, useState } from "react";
import { PestLciEntrada, ResumoPestLci } from "./PestLciCiclo";
import type { Inventario } from "./trabalhoApi";
import { ciclosApi, estadosCiclo, etapasAgricolas, tiposEntrada, type Ciclo, type DocumentoAgricola, type EtapaAgricola, type EntradaAgricola, type Declaracao, type TipoEtapa, type Medida, type ModoFonte, type ParcelaProducao, type RecorteEtapa, type OverviewEtapa, type ContextoAmbientalCiclo, type ContextoCarbonoCiclo, type LucBrlucCiclo } from "./ciclosApi";
import { useComando } from "./useComando";
import { useRascunhoCiclo } from "./useRascunhoCiclo";
import "./ciclos.css";
import { AplicacaoAgricola, unidadesAplicacao, DecimalAgricola, nomesGruposAnimais } from "./AplicacoesAgricolas";
import { ConclusaoCiclo, PreviaCiclos } from "./ResultadosCiclo";
import { Dialogo } from "./Organizacao";
import { OcupacaoCiclo, tiposOcupacao } from "./OcupacaoCiclo";
import { QueimaCicloForm, ResumoQueima } from "./QueimaCiclo";
import { ErosaoCiclo, ResumoErosaoCiclo } from "./ErosaoCiclo";
import { MetaisCiclo, ResumoMetaisCiclo, TeoresMetaisAplicacao } from "./MetaisCiclo";
import { OperacoesCicloForm, ResumoOperacoes } from "./OperacoesCiclo";

export type GuardarSaida = (guardar: (() => Promise<boolean>) | null) => void;
const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não foi possível concluir. Tente novamente.";
const declaracoes: Record<Declaracao, string> = { AUSENTE: "Ainda não informado", INFORMADO: "Informado", NAO_OCORREU: "Não ocorreu" };
const percurso = [
  { id: "CULTURA", nome: "Perfil produtivo", titulo: "Descreva o que foi produzido", descricao: "Cultura, período, área e produção na mesma ficha do Ciclo." },
  { id: "ETAPAS", nome: "Insumos agrícolas", titulo: "Organize o manejo do Ciclo", descricao: "Selecione as etapas realizadas e detalhe os insumos de cada uma." },
  { id: "PARAMETROS", nome: "Parâmetros ambientais", titulo: "Confira os parâmetros ambientais", descricao: "Informe os dados específicos da produção e do manejo deste Ciclo." },
  { id: "CONCLUSAO", nome: "Revisão e conclusão", titulo: "Confira antes de concluir", descricao: "Revise o que foi salvo e as pendências do preenchimento." },
];
const manejos = [["ETAPAS", "Etapas agrícolas"], ["OPERACOES", "Operações e combustíveis"], ["QUEIMA", "Queima de biomassa"], ["RESIDUOS", "Resíduos sólidos"]];
const grupoSecao = (secao: string) => secao === "PRODUCAO" ? "CULTURA" : secao.startsWith("ETAPA") || manejos.some(([id]) => id === secao) ? "ETAPAS" : secao;
const temNitrogenioTotalEsterco = (documento: DocumentoAgricola) => documento.etapas.some(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])]
  .some(entrada => entrada.esterco?.percentualN !== undefined || entrada.esterco?.fonte !== undefined));
const temDadosCarbono = (documento: DocumentoAgricola) => {
  const contexto = documento.contextoCarbono;
  const contextoPreenchido = !!contexto && (!!contexto.fracaoCarbonoMateriaSeca?.valor || !!contexto.fonteFracaoCarbono || Object.values(contexto.lucBrluc ?? {}).some(valor => typeof valor === "string" ? !!valor : !!valor?.valor));
  const entradaClassificada = documento.etapas.some(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])].some(entrada => !!entrada.co2Fossil));
  return contextoPreenchido || entradaClassificada;
};
const temDadosMetais = (documento: DocumentoAgricola) => !!documento.metais || documento.etapas.some(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])].some(entrada => !!entrada.metais));

export function Ciclos({ token, inventario, somenteLeitura, guardarSaida, visaoGeral = false }: {
  token: string; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida; visaoGeral?: boolean;
}) {
  const [lista, setLista] = useState<Ciclo[]>([]), [versao, setVersao] = useState(inventario.revisao.versao);
  const [ativo, setAtivo] = useState<Ciclo | null>(null), [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false), [carregando, setCarregando] = useState(true);
  const [previa, setPrevia] = useState(false);
  const [concluido, setConcluido] = useState<Ciclo | null>(null);
  const [inicioConsulta, setInicioConsulta] = useState<string>();
  const comando = useComando();
  async function carregar() {
    setCarregando(true);
    try { const dados = await ciclosApi.listar(token, inventario.revisao.id); setLista(dados.ciclos); setVersao(dados.revisaoVersao); setErro(""); }
    catch (error) { setErro(mensagem(error)); } finally { setCarregando(false); }
  }
  useEffect(() => { void carregar(); }, [token, inventario.revisao.id]);
  async function iniciar() {
    setOcupado(true); setErro("");
    try { setAtivo(await ciclosApi.criar(token, inventario.revisao.id, comando({ versaoEsperada: versao }))); setInicioConsulta(undefined); setPrevia(false); setConcluido(null); }
    catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  async function abrir(ciclo: Ciclo, consultarPerfil = false) {
    setOcupado(true);
    try { setAtivo(await ciclosApi.obter(token, ciclo.id)); setInicioConsulta(consultarPerfil ? "CULTURA" : undefined); setPrevia(false); setErro(""); }
    catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  if (previa) return <>{concluido && <section className="mt-cycle-completed" aria-label="Próximo passo"><h2>Ciclo {concluido.numero} concluído</h2><p>Consulte a prévia abaixo ou continue o cadastro de outra cultura.</p>
    {erro && <p role="alert">{erro}</p>}<div className="mt-actions">
      {!somenteLeitura && <button className="mt-primary" disabled={ocupado || carregando || !!erro} onClick={() => void iniciar()}>Adicionar outro Ciclo</button>}
      {inventario.revisao.modoTerritorial === "COM_TALHOES" && <button disabled={ocupado} onClick={() => void abrir(concluido, true)}>Revisar distribuição territorial</button>}
      {erro && <button onClick={() => void carregar()}>Recarregar Ciclos</button>}</div></section>}
    <PreviaCiclos token={token} revisaoId={inventario.revisao.id} finalizada={inventario.revisao.estado === "FINALIZADA"} oficial={inventario.revisao.id === inventario.revisaoOficialId} somenteLeitura={somenteLeitura} guardarSaida={guardarSaida} onVoltar={() => { setPrevia(false); void carregar(); }} /></>;
  if (ativo) return <EditorCiclo key={ativo.id} token={token} inicial={ativo} inventario={inventario} somenteLeitura={somenteLeitura || ativo.estado !== "RASCUNHO" || ativo.documento.schemaVersao < 10}
    guardarSaida={guardarSaida} inicioConsulta={inicioConsulta} onVoltar={() => { setAtivo(null); void carregar(); }} onConcluido={() => { setConcluido(ativo); setAtivo(null); setPrevia(true); void carregar(); }} />;
  return <section className="mt-section" aria-label="Ciclos produtivos"><div className="mt-section-head"><div><h2>{visaoGeral ? "Visão geral do Inventário" : "Ciclos produtivos"}</h2><p>Preencha cada cultura no seu período e retome de onde parou.</p></div>
    <div className="mt-actions"><button onClick={() => setPrevia(true)}>{inventario.revisao.estado === "FINALIZADA" ? "Consultar resultado finalizado" : "Ver prévia"}</button>{!somenteLeitura && <button className="mt-primary" disabled={ocupado || carregando || !!erro} onClick={() => void iniciar()}>Iniciar Ciclo</button>}</div></div>
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>Recarregar Ciclos</button></div>}
    {visaoGeral && !carregando && !erro && <dl className="mt-inventory-overview"><div><dt>Em preenchimento</dt><dd>{lista.filter(c => c.estado === "RASCUNHO").length}</dd></div><div><dt>Concluídos</dt><dd>{lista.filter(c => c.estado === "CONCLUIDO").length}</dd></div><div><dt>Descartados</dt><dd>{lista.filter(c => c.estado === "DESCARTADO").length}</dd></div></dl>}
    {carregando ? <p role="status">Carregando Ciclos…</p> : !lista.length ? <p>Nenhum Ciclo cadastrado.</p> : <div className="mt-inventory-list">{lista.map(ciclo => <article key={ciclo.id}>
      <div><h3>{ciclo.documento.nome || `Ciclo ${ciclo.numero}`}</h3><small>Ciclo {ciclo.numero} · {estadosCiclo[ciclo.estado]}</small><p>{ciclo.pendencias.length} pendências de preenchimento</p></div>
      <div className="mt-actions"><button disabled={ocupado} aria-label={`Retomar Ciclo ${ciclo.numero}`} onClick={() => void abrir(ciclo)}>{ciclo.estado === "RASCUNHO" && ciclo.documento.schemaVersao >= 10 ? "Retomar preenchimento" : "Consultar Ciclo"}</button>
      {!somenteLeitura && <CorrecaoCiclo token={token} ciclo={ciclo} revisaoVersao={versao} onSalvo={() => void carregar()} onRecalculo={() => setPrevia(true)} />}</div></article>)}</div>}
  </section>;
}

function EditorCiclo({ token, inicial, inventario, somenteLeitura, guardarSaida, inicioConsulta, onVoltar, onConcluido }: {
  token: string; inicial: Ciclo; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida; inicioConsulta?: string; onVoltar: () => void; onConcluido: () => void;
}) {
  const [conclusaoPendente, setConclusaoPendente] = useState(false);
  const rascunho = useRascunhoCiclo(token, inicial, somenteLeitura);
  const { documento, confirmado } = rascunho;
  const alterar = (proximo: DocumentoAgricola) => rascunho.alterar({ ...proximo, schemaVersao: Math.max(proximo.schemaVersao,
    proximo.etapas.some(e => [...e.entradas, ...(e.recortes?.flatMap(r => r.entradas) ?? [])].some(i => i.pestLci)) ? 9 : temDadosMetais(proximo) || proximo.erosao ? 7 : temDadosCarbono(proximo) ? 5 : proximo.contextoAmbiental || temNitrogenioTotalEsterco(proximo) ? 4
      : inventario.revisao.modoTerritorial === "COM_TALHOES" || proximo.ocupacoes || proximo.etapas.some(e => e.solo) ? 3 : 2) });
  const [secao, setSecao] = useState(inicioConsulta ?? inicial.pontoRetomada.subsecao);
  const [tipoEtapa, setTipoEtapa] = useState<TipoEtapa>("CORRECAO_SOLO");
  const [etapaId, setEtapaId] = useState(inicial.pontoRetomada.subsecao.startsWith("ETAPA:") ? inicial.pontoRetomada.subsecao.slice(6) : documento.etapas[0]?.id);
  const [erroRetomada, setErroRetomada] = useState("");
  const ponto = useRef(inicial.pontoRetomada), pontoExecutando = useRef<Promise<void> | null>(null);
  const [destinos, setDestinos] = useState<Ciclo[]>([]), [destinoId, setDestinoId] = useState("");
  const [mensagemCopia, setMensagemCopia] = useState(""), [copiando, setCopiando] = useState(false);
  const comandoCopia = useComando();
  const copiaPendente = useRef<{ destinoId: string; comando: Parameters<typeof ciclosApi.copiar>[2] } | null>(null);
  const etapa = documento.etapas.find(e => e.id === etapaId) ?? documento.etapas[0];
  const contexto = inventario.revisao.contexto;
  const grupo = grupoSecao(secao);
  const passo = Math.max(0, percurso.findIndex(p => p.id === grupo));
  const tituloSecao = useRef<HTMLHeadingElement>(null);
  useEffect(() => { tituloSecao.current?.focus(); }, [secao]);
  const retomadaPendente = () => !somenteLeitura && ponto.current.subsecao !== secao;
  async function guardarAtual() {
    if (conclusaoPendente) return false;
    const salvo = await rascunho.salvar();
    await pontoExecutando.current;
    if (retomadaPendente()) {
      setErroRetomada("A seção visitada não foi confirmada. Confirme a seção atual antes de sair para retomar neste mesmo ponto.");
      return false;
    }
    return salvo;
  }
  useEffect(() => { guardarSaida(guardarAtual); return () => guardarSaida(null); }, [guardarSaida, rascunho.salvar, conclusaoPendente, secao, somenteLeitura]);
  useEffect(() => {
    const prevenir = (event: BeforeUnloadEvent) => { if (retomadaPendente()) { event.preventDefault(); event.returnValue = ""; } };
    window.addEventListener("beforeunload", prevenir);
    return () => window.removeEventListener("beforeunload", prevenir);
  }, [secao, somenteLeitura]);
  async function navegar(proxima: string) {
    setSecao(proxima);
    if (somenteLeitura || conclusaoPendente) return;
    const trabalho = (pontoExecutando.current ?? Promise.resolve()).then(async () => {
      if (ponto.current.subsecao === proxima) return;
      try {
        if (!await rascunho.salvar()) return;
        ponto.current = await ciclosApi.retomar(token, inicial.id, { subsecao: proxima, versaoEsperada: ponto.current.versao, chaveIdempotente: crypto.randomUUID() });
        setErroRetomada("");
      } catch (error) { setErroRetomada("A seção visitada não foi confirmada. " + mensagem(error)); }
    });
    pontoExecutando.current = trabalho;
    await trabalho;
  }
  function atualizarEtapa(proxima: EtapaAgricola) { alterar({ ...documento, etapas: documento.etapas.map(e => e.id === proxima.id ? proxima : e) }); }
  function adicionarEtapa() {
    const nova: EtapaAgricola = { id: crypto.randomUUID(), tipo: tipoEtapa, nome: etapasAgricolas[tipoEtapa], declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [] };
    alterar({ ...documento, etapas: [...documento.etapas, nova] }); setEtapaId(nova.id); void navegar("ETAPA:" + nova.id);
  }
  async function prepararCopia() {
    setMensagemCopia("");
    if (!await rascunho.salvar()) return;
    try {
      const encontrados = (await ciclosApi.listar(token, inicial.revisaoId)).ciclos.filter(c => c.id !== inicial.id && c.estado === "RASCUNHO");
      setDestinos(encontrados);
      if (!encontrados.length) setMensagemCopia("Inicie outro Ciclo neste Inventário para receber a cópia.");
    }
    catch (error) { setMensagemCopia(mensagem(error)); }
  }
  async function copiar() {
    if (!etapa || !destinoId) return;
    const destino = destinos.find(c => c.id === destinoId);
    if (!destino || !await rascunho.salvar()) return;
    setCopiando(true);
    try {
      if (!copiaPendente.current) {
        const origem = rascunho.confirmadoAtual();
        copiaPendente.current = { destinoId, comando: comandoCopia({ origemCicloId: inicial.id, origemVersaoEsperada: origem.versao, etapaId: etapa.id, versaoEsperada: destino.versao }) };
      }
      await ciclosApi.copiar(token, copiaPendente.current.destinoId, copiaPendente.current.comando);
      copiaPendente.current = null;
      setMensagemCopia("Etapa copiada. As próximas edições serão independentes."); setDestinos([]); setDestinoId("");
    } catch (error) {
      setMensagemCopia(mensagem(error));
      // Um conflito não aplicou o comando. Nova conferência explícita permite refazê-lo.
      if (error instanceof Error && "status" in error && error.status === 409) {
        copiaPendente.current = null; setDestinos([]); setDestinoId("");
        setMensagemCopia("A origem ou o destino mudou. Volte aos Ciclos e reabra o preenchimento para conferir antes de copiar novamente.");
      }
    } finally { setCopiando(false); }
  }
  return <section className="mt-cycle-editor" aria-label={`Preenchimento do Ciclo ${inicial.numero}`}>
    <header className="mt-cycle-head"><div><small>Ciclo {inicial.numero} · {estadosCiclo[inicial.estado]}</small><h2>{documento.nome || "Novo Ciclo produtivo"}</h2><p role="status">{somenteLeitura ? "Somente leitura" : rascunho.estado}</p></div>
      <button disabled={conclusaoPendente} onClick={async () => { if (await guardarAtual()) onVoltar(); }}>Voltar aos Ciclos</button></header>
    {conclusaoPendente && <p role="status" className="mt-cycle-pending">Conclusão aguardando confirmação. Use Concluir Ciclo para confirmar o mesmo comando antes de editar ou sair.</p>}
    {rascunho.erro && <div className="mt-error" role="alert"><p>{rascunho.erro}</p>{rascunho.conflito
      ? <button onClick={() => void rascunho.comparar()}>Comparar com o servidor</button>
      : <button onClick={() => void rascunho.salvar(true)}>Tentar salvar novamente</button>}</div>}
    {rascunho.servidor && <section className="mt-form-panel"><h3>Escolha os dados para continuar</h3><p>Confira as duas versões. Usar os campos desta tela substituirá o documento do servidor mostrado abaixo.</p>
      <div className="mt-cycle-comparison"><ResumoDocumento titulo="Nesta tela" documento={documento} inventario={inventario} /><ResumoDocumento titulo="No servidor" documento={rascunho.servidor.documento} inventario={inventario} /></div>
      <div className="mt-actions"><button onClick={() => void rascunho.reconciliar(false)}>Usar dados do servidor</button><button onClick={() => void rascunho.reconciliar(true)}>Usar meus campos após comparação</button></div></section>}
    {erroRetomada && <div role="alert" className="mt-error"><p>{erroRetomada}</p><button onClick={async () => {
      try { ponto.current = (await ciclosApi.obter(token, inicial.id)).pontoRetomada; setErroRetomada(""); await navegar(secao); }
      catch (error) { setErroRetomada(mensagem(error)); }
    }}>Confirmar seção atual</button></div>}
    {somenteLeitura && <section className="mt-form-panel"><ResumoDocumento titulo="Documento consultado" documento={documento} inventario={inventario} /></section>}
    <div className="mt-cycle-layout"><aside className="mt-cycle-guide">
      <nav aria-label="Preenchimento do Ciclo"><p>Percurso do Ciclo</p>{percurso.map((p, i) => <button key={p.id} aria-current={grupo === p.id ? "step" : undefined} onClick={() => void navegar(p.id)}><span aria-hidden="true">{String(i + 1).padStart(2, "0")}</span><strong>{p.nome}</strong></button>)}</nav>
      <section className="mt-cycle-scope" aria-label="Contexto do Ciclo"><h3>{contexto.fazenda.nome}</h3><p>{inventario.nome} · Revisão {inventario.revisao.numero}</p>
        <p>{inventario.revisao.modoTerritorial === "COM_TALHOES" ? `${documento.talhaoIds.length} Talhões no Ciclo` : "Sem Talhões"}</p>
        <p>{contexto.fazenda.regiao.nome}</p><small>O progresso depende dos dados salvos. Visitar uma seção não a conclui.</small></section>
    </aside><div className="mt-cycle-content">
    <div className="mt-cycle-screen-head"><div><h2 ref={tituloSecao} tabIndex={-1}>{percurso[passo].titulo}</h2><p>{percurso[passo].descricao}</p></div><span>{passo + 1} de {percurso.length}</span></div>
    {grupo === "ETAPAS" && <nav className="mt-cycle-manejo" aria-label="Manejo do Ciclo">{manejos.map(([id, nome]) => <button key={id} aria-current={secao.startsWith(id === "ETAPAS" ? "ETAPA" : id) ? "page" : undefined} onClick={() => void navegar(id)}>{nome}</button>)}</nav>}
    {confirmado.distribuicaoTerritorial.situacao === "NAO_APLICAVEL" && <p className="mt-cycle-territory">Distribuição por Talhão: Não aplicável. {confirmado.distribuicaoTerritorial.motivo}</p>}
    <fieldset className="mt-form-panel mt-cycle-fields" disabled={somenteLeitura || conclusaoPendente}>
      {grupo === "CULTURA" && <><legend>Perfil produtivo</legend><section className="mt-profile-part" aria-label="Cultura e período"><h3>1. Cultura e período</h3><p>Identifique a cultura e o intervalo de produção deste Ciclo.</p><div className="mt-form-grid">
        <label>Nome do Ciclo<input maxLength={160} value={documento.nome} onChange={e => alterar({ ...documento, nome: e.target.value })} /></label>
        <Selecao rotulo="Cultura" valor={documento.culturaCodigo} onChange={valor => alterar({ ...documento, culturaCodigo: valor })} opcoes={{ "": "Selecione quando souber", ...Object.fromEntries(contexto.catalogos.culturas.dados.map(c => [c.codigo, c.nome])) }} />
        <label>Início do Ciclo<input type="date" value={documento.dataInicial} onChange={e => alterar({ ...documento, dataInicial: e.target.value })} /></label>
        <label>Fim do Ciclo<input type="date" value={documento.dataFinal} onChange={e => alterar({ ...documento, dataFinal: e.target.value })} /></label>
      </div></section><section className="mt-profile-part" aria-label="Área e produção"><h3>2. Área e produção</h3><p>Informe os números da mesma cultura e do período acima.</p>
        <div className="mt-form-grid"><CampoMedida rotulo="Área do Ciclo" medida={documento.area} onChange={area => alterar({ ...documento, area })} /></div>
        {inventario.revisao.modoTerritorial === "COM_TALHOES" && <AreasTerritoriais documento={documento} contexto={contexto} alterar={alterar} />}
        <Producao documento={documento} inventario={inventario} alterar={alterar} totalConfirmado={JSON.stringify(documento) === JSON.stringify(confirmado.documento) ? confirmado.producaoTotal : undefined} />
        <OcupacaoCiclo token={token} cicloId={inicial.id} documento={documento} inventario={inventario} alterar={alterar} /></section></>}
      {secao === "PARAMETROS" && <><legend>Parâmetros ambientais</legend>
        <section className="mt-environment-reference"><h3>Dados específicos do Ciclo</h3><p>Os fatores regionais preservados nesta Revisão estão em Escopo e contexto, no Inventário. Os dados abaixo complementam essa referência apenas para este Ciclo.</p></section>
        <ContextoAmbientalCicloForm contexto={documento.contextoAmbiental ?? {}} alterar={contextoAmbiental => alterar({ ...documento, contextoAmbiental })}
          contextoCarbono={documento.contextoCarbono ?? {}} alterarCarbono={contextoCarbono => alterar({ ...documento, contextoCarbono })} />
        <ErosaoCiclo documento={documento} inventario={inventario} alterar={alterar} />
        <MetaisCiclo documento={documento} contextoAmbiental={documento.contextoAmbiental} alterar={metais => alterar({ ...documento, metais })} /></>}
      {secao === "CONCLUSAO" && <><legend>Revisão do Ciclo</legend><ResumoDocumento titulo="Dados deste Ciclo" documento={documento} inventario={inventario} /></>}
      {secao === "RESIDUOS" && <><legend>Resíduos sólidos</legend><ResiduosCicloForm documento={documento} contexto={contexto} alterar={alterar} /></>}
      {secao === "QUEIMA" && <><legend>Queima de biomassa</legend><QueimaCicloForm documento={documento} inventario={inventario} alterar={alterar} /></>}
      {secao === "OPERACOES" && <><legend>Operações e combustíveis</legend><OperacoesCicloForm documento={documento} alterar={alterar} /></>}
      {secao.startsWith("ETAPA") && <><legend>Etapas agrícolas</legend><div className="mt-actions mt-stage-add"><Selecao rotulo="Etapa a adicionar" valor={tipoEtapa} opcoes={etapasAgricolas} onChange={v => setTipoEtapa(v as TipoEtapa)} /><button onClick={adicionarEtapa}>Adicionar etapa</button></div>
        {!documento.etapas.length ? <p>Adicione apenas as etapas que deseja preencher neste Ciclo.</p> : <div className="mt-stages-layout"><nav aria-label="Etapas selecionadas">{documento.etapas.map((e, posicao) => <div className="mt-stage-nav" key={e.id}>
          <button aria-current={etapa?.id === e.id ? "step" : undefined} onClick={() => { setEtapaId(e.id); void navegar("ETAPA:" + e.id); }}>{posicao + 1}. {e.nome || etapasAgricolas[e.tipo]}</button>
          <div><button aria-label={`Mover etapa ${posicao + 1} para cima`} disabled={posicao === 0} onClick={() => alterar({ ...documento, etapas: mover(documento.etapas, e.id, -1) })}>↑</button><button aria-label={`Mover etapa ${posicao + 1} para baixo`} disabled={posicao === documento.etapas.length - 1} onClick={() => alterar({ ...documento, etapas: mover(documento.etapas, e.id, 1) })}>↓</button></div></div>)}</nav>
          {etapa && <section className="mt-stage-detail"><div className="mt-section-head"><h3>{etapasAgricolas[etapa.tipo]}</h3><button onClick={() => { alterar({ ...documento, etapas: documento.etapas.filter(e => e.id !== etapa.id) }); void navegar("ETAPAS"); }}>Remover etapa</button></div>
            <div className="mt-form-grid"><label>Nome da etapa<input maxLength={160} value={etapa.nome} onChange={e => atualizarEtapa({ ...etapa, nome: e.target.value })} /></label><Selecao rotulo="Situação da etapa" valor={etapa.declaracao} opcoes={declaracoes} onChange={v => atualizarEtapa({ ...etapa, declaracao: v as Declaracao })} /></div>
            <section className="mt-area-distribution" aria-label="Contexto específico da etapa"><label className="mt-check"><input type="checkbox" checked={!!etapa.solo}
              onChange={e => atualizarEtapa({ ...etapa, solo: e.target.checked ? { ph: "", fonte: "" } : undefined })} />Informar pH específico desta etapa</label>
              {etapa.solo && <><p>Este pH será usado nas aplicações minerais da etapa e prevalece sobre o contexto do Talhão e da Revisão.</p><div className="mt-form-grid">
                <DecimalAgricola nome="pH específico da etapa" valor={etapa.solo.ph} alterar={ph => atualizarEtapa({ ...etapa, solo: { ph, fonte: etapa.solo?.fonte || "" } })} />
                <label>Fonte do pH da etapa<input maxLength={240} value={etapa.solo.fonte} onChange={e => atualizarEtapa({ ...etapa, solo: { ph: etapa.solo?.ph || "", fonte: e.target.value } })} /></label>
              </div></>}
            </section>
            <EntradasDaEtapa key={etapa.id} etapa={etapa} documento={documento} inventario={inventario} alterar={atualizarEtapa} />
            <ResumoEtapa contexto={contexto} resumo={JSON.stringify(documento) === JSON.stringify(confirmado.documento) ? confirmado.overviewEtapas?.find(r => r.etapaId === etapa.id) : undefined} />
            <div className="mt-actions"><button onClick={() => void prepararCopia()}>Copiar para outro Ciclo</button></div>
            {!!destinos.length && <div className="mt-stage-copy"><Selecao rotulo="Ciclo de destino" valor={destinoId} opcoes={{ "": "Selecione o destino", ...Object.fromEntries(destinos.map(c => [c.id, `Ciclo ${c.numero} · ${c.documento.nome || "Sem nome"}`])) }} onChange={setDestinoId} /><button disabled={!destinoId || copiando} onClick={() => void copiar()}>Confirmar cópia</button></div>}
            {mensagemCopia && <p role="status">{mensagemCopia}</p>}
          </section>}</div>}</>}
    </fieldset>
    <div className="mt-cycle-navigation">{passo > 0 && <button className="mt-text" onClick={() => void navegar(percurso[passo - 1].id)}>Voltar</button>}{passo < percurso.length - 1 && <button className="mt-primary" disabled={conclusaoPendente} onClick={async () => { if (await rascunho.salvar()) await navegar(percurso[passo + 1].id); }}>Salvar e continuar</button>}</div>
    <details className="mt-cycle-pending"><summary>Pendências do último salvamento ({confirmado.pendencias.length})</summary><p>Você pode continuar preenchendo e sair com os dados incompletos.</p><ul>{confirmado.pendencias.map((p, i) => <li key={`${p.campo}-${i}`}>{p.mensagem}</li>)}</ul></details>
    {!somenteLeitura && <ConclusaoCiclo token={token} salvar={rascunho.salvar} obterConfirmado={rascunho.confirmadoAtual} onConcluido={onConcluido} aoAguardarConfirmacao={setConclusaoPendente} />}
    </div></div>
  </section>;
}

function Selecao({ rotulo, valor, opcoes, onChange, rotuloVisivel }: { rotulo: string; valor: string; opcoes: Record<string, string>; onChange: (v: string) => void; rotuloVisivel?: string }) {
  const id = useRef(crypto.randomUUID());
  return <label><span id={id.current}>{rotuloVisivel ?? rotulo}</span><select aria-label={rotuloVisivel ? rotulo : undefined} aria-labelledby={rotuloVisivel ? undefined : id.current} value={valor} onChange={e => onChange(e.target.value)}>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}</select></label>;
}
function unidadeHumana(unidade: string) {
  return (({ fracao: "fração", razao: "razão" } as Record<string, string>)[unidade] || unidade)
    .replace(/CO2/g, "CO₂").replace(/NO3/g, "NO₃").replace(/N2O/g, "N₂O");
}
function CampoMedida({ rotulo, medida, onChange, unidadesPermitidas, unidadeCompacta }: { rotulo: string; medida: Medida; onChange: (v: Medida) => void; unidadesPermitidas?: string[]; unidadeCompacta?: boolean }) {
  return <div className="mt-measure"><label>{rotulo}<input inputMode="decimal" maxLength={80} value={medida.valor.replace(".", ",")} onChange={e => onChange({ ...medida, valor: e.target.value.replace(",", ".") })} /></label>
    {unidadesPermitidas ? <Selecao rotulo={`Unidade de ${rotulo.toLocaleLowerCase()}`} rotuloVisivel={unidadeCompacta ? "Unidade" : undefined} valor={medida.unidade} opcoes={Object.fromEntries(unidadesPermitidas.map(u => [u, unidadeHumana(u)]))} onChange={unidade => onChange({ ...medida, unidade })} /> : <span>{unidadeHumana(medida.unidade)}</span>}
    <small>Até {medida.escala} casas decimais. Valores incompletos ficam pendentes.</small></div>;
}
type CampoMedidaContexto = "irrigacaoMmAno" | "profundidadeRaizM" | "nitrogenioAbsorvidoCulturaKgNHa"
  | "nitrogenioPastejoCppKgN" | "nitrogenioPastejoSoKgN" | "fracaoMateriaSecaManual"
  | "fracaoResiduosRemovida" | "areaQueimadaHa" | "fracaoAreaRenovadaAnualmente" | "perdaCarbonoSoloTC"
  | "relacaoCnMateriaOrganicaSolo" | "areaSoloOrganicoHa";
type DefinicaoMedidaContexto = { campo: CampoMedidaContexto; rotulo: string; fonteRotulo: string; unidade: string; unidades: string[]; ajuda?: string };
const definicoesMedidaContexto: DefinicaoMedidaContexto[] = [
  { campo: "irrigacaoMmAno", rotulo: "Irrigação anual", fonteRotulo: "Fonte da irrigação", unidade: "mm/ano", unidades: ["mm/ano"] },
  { campo: "profundidadeRaizM", rotulo: "Profundidade efetiva de raiz", fonteRotulo: "Fonte da profundidade efetiva de raiz", unidade: "m", unidades: ["m", "cm"] },
  { campo: "nitrogenioAbsorvidoCulturaKgNHa", rotulo: "Nitrogênio absorvido pela cultura", fonteRotulo: "Fonte do nitrogênio absorvido pela cultura", unidade: "kg N/ha", unidades: ["kg N/ha"] },
  { campo: "nitrogenioPastejoCppKgN", rotulo: "Nitrogênio do pastejo CPP", fonteRotulo: "Fonte do nitrogênio do pastejo CPP", unidade: "kg N", unidades: ["kg N/ha", "kg N"], ajuda: "CPP: bovinos, suínos e aves." },
  { campo: "nitrogenioPastejoSoKgN", rotulo: "Nitrogênio do pastejo SO", fonteRotulo: "Fonte do nitrogênio do pastejo SO", unidade: "kg N", unidades: ["kg N/ha", "kg N"], ajuda: "SO: ovinos e outros animais." },
  { campo: "fracaoMateriaSecaManual", rotulo: "Fração manual de matéria seca", fonteRotulo: "Fonte da fração de matéria seca", unidade: "fracao", unidades: ["fracao", "%"] },
  { campo: "fracaoResiduosRemovida", rotulo: "Fração de resíduos removida", fonteRotulo: "Fonte da fração de resíduos removida", unidade: "fracao", unidades: ["fracao", "%"] },
  { campo: "areaQueimadaHa", rotulo: "Área efetivamente queimada", fonteRotulo: "Fonte da área efetivamente queimada", unidade: "ha", unidades: ["ha"] },
  { campo: "fracaoAreaRenovadaAnualmente", rotulo: "Fração da área renovada por ano", fonteRotulo: "Fonte da fração da área renovada por ano", unidade: "fracao", unidades: ["fracao", "%"] },
  { campo: "perdaCarbonoSoloTC", rotulo: "Perda de carbono do solo", fonteRotulo: "Fonte da perda de carbono do solo", unidade: "t C", unidades: ["t C", "t C/ha", "kg C", "kg C/ha"] },
  { campo: "relacaoCnMateriaOrganicaSolo", rotulo: "Relação C/N da matéria orgânica", fonteRotulo: "Fonte da relação C/N da matéria orgânica", unidade: "C/N", unidades: ["C/N", "razao"] },
  { campo: "areaSoloOrganicoHa", rotulo: "Área de solo orgânico", fonteRotulo: "Fonte da área de solo orgânico", unidade: "ha", unidades: ["ha"] },
];
const medidaVazia = (unidade: string): Medida => ({ valor: "", unidade, escala: 6 });

function CampoContextoMedida({ contexto, definicao, alterar }: { contexto: ContextoAmbientalCiclo; definicao: DefinicaoMedidaContexto; alterar: (proximo: ContextoAmbientalCiclo) => void }) {
  const medida = contexto[definicao.campo] ?? medidaVazia(definicao.unidade);
  const fonte = contexto.origens?.[definicao.campo] ?? "";
  function alterarMedida(proximo: Medida) {
    const origens = { ...(contexto.origens ?? {}) };
    if (!proximo.valor.trim()) {
      delete origens[definicao.campo];
      const semCampo = { ...contexto, origens };
      delete semCampo[definicao.campo];
      alterar(semCampo);
    } else alterar({ ...contexto, [definicao.campo]: proximo });
  }
  return <div className="mt-cycle-context-field">
    <CampoMedida rotulo={`${definicao.rotulo} (${unidadeHumana(medida.unidade)})`} medida={medida} unidadeCompacta unidadesPermitidas={definicao.unidades}
      onChange={alterarMedida} />
    {definicao.ajuda && <small>{definicao.ajuda}</small>}
    <label>{definicao.fonteRotulo}<input maxLength={400} required={!!medida.valor && (definicao.campo !== "fracaoMateriaSecaManual" || medidaPositiva(medida))} value={fonte}
      onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), [definicao.campo]: e.target.value } })} /></label>
  </div>;
}

const tiposSoloOrganico: Record<string, string> = { "": "Não informar solo orgânico", SELECT: "Sem solo orgânico selecionado", GRASSLAND: "Pastagem", PEATLANDS_MANAGED_FOR_EXTRACTION: "Turfeira manejada para extração" };
const tiposResiduoQueimado: Record<string, string> = { "": "Não informar resíduo", WHEAT_RESIDUES: "Resíduos de trigo", MAIZE_RESIDUES: "Resíduos de milho", RICE_RESIDUES: "Resíduos de arroz", SUGARCANE: "Cana-de-açúcar", OTHER_CROPS: "Outras culturas" };
function CampoContextoTexto({ contexto, campo, rotulo, opcoes, alterar }: { contexto: ContextoAmbientalCiclo; campo: "tipoSoloOrganico" | "tipoResiduoQueimado"; rotulo: string; opcoes: Record<string, string>; alterar: (proximo: ContextoAmbientalCiclo) => void }) {
  const valor = contexto[campo] ?? "", fonte = contexto.origens?.[campo] ?? "";
  return <div className="mt-cycle-context-field">
    <Selecao rotulo={rotulo} valor={valor} opcoes={opcoes} onChange={proximo => { const origens = { ...(contexto.origens ?? {}) }; if (!proximo) delete origens[campo]; alterar({ ...contexto, [campo]: proximo || undefined, origens }); }} />
    <label>Fonte do {rotulo.toLocaleLowerCase()}<input maxLength={400} required={!!valor && !(campo === "tipoSoloOrganico" && valor === "SELECT")} value={fonte}
      onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), [campo]: e.target.value } })} /></label>
  </div>;
}

/** Formulário dos dados que pertencem ao Ciclo; chuva, argila e Corg seguem a Revisão/Talhão. */
export function ContextoAmbientalCicloForm({ contexto, alterar, contextoCarbono, alterarCarbono }: { contexto: ContextoAmbientalCiclo; alterar: (proximo: ContextoAmbientalCiclo) => void;
  contextoCarbono?: ContextoCarbonoCiclo; alterarCarbono?: (proximo: ContextoCarbonoCiclo) => void }) {
  return <section className="mt-cycle-context" aria-label="Dados ambientais do Ciclo">
    <h3>Dados ambientais do Ciclo</h3>
    <p>Informe somente medidas próprias deste Ciclo e registre a fonte. Chuva, argila e carbono orgânico do solo continuam no contexto congelado da Revisão ou do Talhão.</p>
    <label className="mt-check"><input type="checkbox" checked={contexto.baseProducao === "MASSA_FRESCA"}
      onChange={e => { const origens = { ...(contexto.origens ?? {}) }; if (e.target.checked) alterar({ ...contexto, baseProducao: "MASSA_FRESCA" }); else { delete origens.baseProducao; alterar({ ...contexto, baseProducao: undefined, origens }); } }} />A produção informada corresponde à massa fresca colhida</label>
    {contexto.baseProducao === "MASSA_FRESCA" && <label>Fonte da base de produção<input maxLength={400} required value={contexto.origens?.baseProducao ?? ""}
      onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), baseProducao: e.target.value } })} /></label>}
    <section aria-label="Água, raiz e nitrogênio"><h4>Água, raiz e nitrogênio</h4><div className="mt-form-grid">
      {definicoesMedidaContexto.slice(0, 7).map(definicao => <CampoContextoMedida key={definicao.campo} contexto={contexto} definicao={definicao} alterar={alterar} />)}
    </div></section>
    <section aria-label="Resíduos e solo orgânico"><h4>Resíduos e solo orgânico</h4><div className="mt-form-grid">
      {definicoesMedidaContexto.slice(7).filter(definicao => definicao.campo !== "areaQueimadaHa").map(definicao => <CampoContextoMedida key={definicao.campo} contexto={contexto} definicao={definicao} alterar={alterar} />)}
      <CampoContextoTexto contexto={contexto} campo="tipoSoloOrganico" rotulo="Tipo de solo orgânico" opcoes={tiposSoloOrganico} alterar={alterar} />
    </div></section>
    {contextoCarbono && alterarCarbono && <ContextoCarbonoCicloForm contexto={contextoCarbono} alterar={alterarCarbono} />}
  </section>;
}

function CampoTextoCarbono({ rotulo, valor, obrigatorio, maxLength = 400, onChange }: { rotulo: string; valor?: string; obrigatorio?: boolean; maxLength?: number; onChange: (valor: string) => void }) {
  return <label>{rotulo}<input maxLength={maxLength} required={obrigatorio} value={valor ?? ""} onChange={e => onChange(e.target.value)} /></label>;
}

function medidaPositiva(medida: Medida) {
  const valor = Number(medida.valor.replace(",", "."));
  return Number.isFinite(valor) && valor > 0;
}

function atualizarLucBrluc(contexto: ContextoCarbonoCiclo, alterar: (proximo: ContextoCarbonoCiclo) => void, campo: keyof LucBrlucCiclo, valor: string | Medida | undefined) {
  const luc = { ...(contexto.lucBrluc ?? {}), [campo]: valor };
  if (!luc.taxa?.valor && !luc.fonteLuc && !luc.periodoBrluc && !luc.produtoAgricola && !luc.geografiaBrluc) {
    const semLuc = { ...contexto }; delete semLuc.lucBrluc; alterar(semLuc); return;
  }
  alterar({ ...contexto, lucBrluc: luc });
}

/** Dados de Carbono que pertencem ao Ciclo e não ao contexto congelado da Revisão/Talhão. */
export function ContextoCarbonoCicloForm({ contexto, alterar }: { contexto: ContextoCarbonoCiclo; alterar: (proximo: ContextoCarbonoCiclo) => void }) {
  const fracao = contexto.fracaoCarbonoMateriaSeca ?? medidaVazia("fracao");
  const taxa = contexto.lucBrluc?.taxa ?? medidaVazia("tCO2/ha/ano");
  const lucPositivo = medidaPositiva(taxa);
  return <section className="mt-cycle-carbon" aria-label="Dados de Carbono do Ciclo">
    <h3>Carbono do Ciclo</h3>
    <p>O motor usa a produção do Ciclo, a fração de matéria seca informada acima ou a referência disponível da cultura e a fração de carbono padrão quando não houver valor manual.</p>
    <div className="mt-form-grid">
      <div className="mt-cycle-context-field"><CampoMedida rotulo="Fração manual de carbono da matéria seca (fração)" medida={fracao} unidadeCompacta unidadesPermitidas={["fracao", "%"]}
        onChange={proximo => { if (!proximo.valor.trim()) { const semFracao = { ...contexto }; delete semFracao.fracaoCarbonoMateriaSeca; delete semFracao.fonteFracaoCarbono; alterar(semFracao); } else alterar({ ...contexto, fracaoCarbonoMateriaSeca: proximo }); }} />
        <CampoTextoCarbono rotulo="Fonte da fração manual de carbono" obrigatorio={medidaPositiva(fracao)} valor={contexto.fonteFracaoCarbono}
          onChange={fonteFracaoCarbono => alterar({ ...contexto, fonteFracaoCarbono })} />
      </div>
    </div>
    <section aria-label="Mudança de uso da terra"><h4>Mudança de uso da terra · BRLUC</h4>
      <p>Informe uma taxa externa anual somente quando houver referência. Zero é um valor válido; deixar a taxa vazia mantém este motor sem entrada e não equivale a zero.</p>
      <div className="mt-form-grid">
        <div className="mt-cycle-context-field"><CampoMedida rotulo="Taxa anual de LUC (tCO₂/ha/ano)" medida={taxa}
          onChange={proximo => atualizarLucBrluc(contexto, alterar, "taxa", proximo.valor.trim() ? proximo : undefined)} /></div>
        <CampoTextoCarbono rotulo="Fonte da taxa anual de LUC" maxLength={240} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.fonteLuc}
          onChange={fonteLuc => atualizarLucBrluc(contexto, alterar, "fonteLuc", fonteLuc)} />
        <CampoTextoCarbono rotulo="Período de referência BRLUC" maxLength={120} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.periodoBrluc}
          onChange={periodoBrluc => atualizarLucBrluc(contexto, alterar, "periodoBrluc", periodoBrluc)} />
        <CampoTextoCarbono rotulo="Produto agrícola da referência LUC" maxLength={160} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.produtoAgricola}
          onChange={produtoAgricola => atualizarLucBrluc(contexto, alterar, "produtoAgricola", produtoAgricola)} />
        <CampoTextoCarbono rotulo="Geografia da referência BRLUC" maxLength={240} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.geografiaBrluc}
          onChange={geografiaBrluc => atualizarLucBrluc(contexto, alterar, "geografiaBrluc", geografiaBrluc)} />
      </div>
    </section>
  </section>;
}
function Producao({ documento, inventario, alterar, totalConfirmado }: { documento: DocumentoAgricola; inventario: Inventario; alterar: (d: DocumentoAgricola) => void; totalConfirmado?: Medida }) {
  const modo = documento.producaoTerritorial?.modo ?? "CONSOLIDADA";
  const [troca, setTroca] = useState<ModoFonte | null>(null);
  const parcelas = documento.producaoTerritorial?.parcelas ?? [];
  const ids = [...new Set([...documento.talhaoIds, ...parcelas.map(p => p.talhaoId)])];
  const vazia = (talhaoId: string): ParcelaProducao => ({ talhaoId, declaracao: "AUSENTE", quantidade: { valor: "", unidade: "t", escala: 6 } });
  function atualizar(parcela: ParcelaProducao) {
    alterar({ ...documento, producaoTerritorial: { modo: "DISTRIBUIDA", parcelas: ids.map(id => id === parcela.talhaoId ? parcela : parcelas.find(p => p.talhaoId === id) ?? vazia(id)) } });
  }
  function confirmarTroca() {
    if (!troca) return;
    alterar({ ...documento, producao: { valor: "", unidade: "t", escala: 6 }, producaoTerritorial: { modo: troca, parcelas: troca === "DISTRIBUIDA" ? documento.talhaoIds.map(vazia) : [] } });
    setTroca(null);
  }
  return <><p>Informe a produção colhida quando estiver disponível. O rascunho pode permanecer incompleto.</p>
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <Selecao rotulo="Fonte da produção" valor={modo} opcoes={{ CONSOLIDADA: "Valor consolidado do Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} onChange={v => { if (v !== modo) setTroca(v as ModoFonte); }} />}
    {modo === "CONSOLIDADA" ? <div className="mt-form-grid"><CampoMedida rotulo="Produção colhida" medida={documento.producao} onChange={producao => alterar({ ...documento, producao })} unidadesPermitidas={["t", "kg"]} unidadeCompacta /></div>
      : <section aria-label="Produção por Talhão"><p>O total soma a produção informada em cada Talhão. Declare também onde não houve colheita.</p>
        {!documento.talhaoIds.length && <p>Selecione os Talhões no Perfil produtivo.</p>}
        <div className="mt-form-grid">{ids.map(id => {
          const nome = inventario.revisao.contexto.talhoes.find(t => t.id === id)?.nome ?? "Talhão fora do contexto";
          const parcela = parcelas.find(p => p.talhaoId === id) ?? vazia(id);
          return <section className="mt-area-parcel" key={id}><h3>{nome}</h3><Selecao rotulo={`Situação da produção em ${nome}`} valor={parcela.declaracao} opcoes={declaracoes} onChange={v => atualizar({ ...parcela, declaracao: v as Declaracao })} />
            {!documento.talhaoIds.includes(id) && <p>Fora dos participantes. Reselecione o Talhão ou remova seus dados no Perfil produtivo.</p>}
            {(parcela.declaracao === "INFORMADO" || parcela.quantidade.valor !== "") && <CampoMedida rotulo={`Produção em ${nome}`} medida={parcela.quantidade} unidadesPermitidas={["t", "kg"]} onChange={quantidade => atualizar({ ...parcela, quantidade })} />}
          </section>;
        })}</div>
        <p role="status">{totalConfirmado?.valor ? `Produção total: ${totalConfirmado.valor.replace(".", ",")} ${totalConfirmado.unidade}` : "Produção total aguardando preenchimento e salvamento das parcelas."}</p>
      </section>}
    {troca && <DialogoTrocaFonte titulo="Trocar fonte da produção" onFechar={() => setTroca(null)} onConfirmar={confirmarTroca}
      mensagem={troca === "DISTRIBUIDA" ? "O valor consolidado será retirado. Preencha a produção de cada Talhão; os valores não serão distribuídos automaticamente." : "As parcelas de produção serão retiradas. Informe um novo valor consolidado para o Ciclo."} />}
  </>;
}
function AreasTerritoriais({ documento, contexto, alterar }: { documento: DocumentoAgricola; contexto: Inventario["revisao"]["contexto"]; alterar: (d: DocumentoAgricola) => void }) {
  const parcelas = documento.areasTalhoes ?? [];
  const [remover, setRemover] = useState<string | null>(null);
  const idsComDados = [...new Set([...parcelas.map(p => p.talhaoId), ...(documento.producaoTerritorial?.parcelas.map(p => p.talhaoId) ?? []),
    ...documento.etapas.flatMap(e => [...e.fonte.talhaoIds, ...(e.recortes?.map(r => r.talhaoId) ?? [])]), ...(documento.queima?.recortes.map(r => r.talhaoId) ?? [])])];
  const talhoes = [...contexto.talhoes, ...idsComDados.filter(id => !contexto.talhoes.some(t => t.id === id)).map(id => ({ id, nome: `Talhão fora do contexto (${id})`, area: "" }))];
  function selecionar(id: string, selecionado: boolean) {
    const ids = selecionado ? [...documento.talhaoIds, id] : documento.talhaoIds.filter(atual => atual !== id);
    alterar({ ...documento, talhaoIds: ids, areasTalhoes: [...parcelas, ...ids.filter(talhaoId => !parcelas.some(p => p.talhaoId === talhaoId))
      .map(talhaoId => ({ talhaoId, area: { valor: "", unidade: "ha", escala: 6 } }))] });
  }
  function confirmarRemocao() {
    if (!remover) return;
    alterar({ ...documento, areasTalhoes: parcelas.filter(p => p.talhaoId !== remover),
      queima: documento.queima ? { ...documento.queima, recortes: documento.queima.recortes.filter(r => r.talhaoId !== remover) } : undefined,
      producaoTerritorial: documento.producaoTerritorial ? { ...documento.producaoTerritorial, parcelas: documento.producaoTerritorial.parcelas.filter(p => p.talhaoId !== remover) } : undefined,
      etapas: documento.etapas.map(e => ({ ...e, fonte: { ...e.fonte, talhaoIds: e.fonte.talhaoIds.filter(id => id !== remover) },
        recortes: e.recortes?.filter(r => r.talhaoId !== remover) })) });
    setRemover(null);
  }
  return <section className="mt-area-distribution"><h3>Talhões participantes</h3>
    <p>Distribua a área do Ciclo nos recortes ocupados. A soma deve coincidir exatamente com a área informada acima.</p>
    <div className="mt-form-grid">{talhoes.map(t => <div key={t.id} className="mt-area-parcel">
      <div className="mt-territory-options"><label><input type="checkbox" disabled={!contexto.talhoes.some(atual => atual.id === t.id)} checked={documento.talhaoIds.includes(t.id)} onChange={e => selecionar(t.id, e.target.checked)} />{t.nome}</label></div>
      {t.area && <small>Área disponível: {t.area.replace(".", ",")} ha</small>}
      {!documento.talhaoIds.includes(t.id) && idsComDados.includes(t.id) && <><p>Fora dos participantes. Os dados permanecem salvos até sua remoção explícita.</p><button onClick={() => setRemover(t.id)}>Remover dados de {t.nome}</button></>}
      {(documento.talhaoIds.includes(t.id) || parcelas.some(p => p.talhaoId === t.id)) && <CampoMedida rotulo={`Área do Ciclo em ${t.nome}`} medida={parcelas.find(p => p.talhaoId === t.id)?.area ?? { valor: "", unidade: "ha", escala: 6 }}
        onChange={area => alterar({ ...documento, areasTalhoes: parcelas.some(p => p.talhaoId === t.id) ? parcelas.map(p => p.talhaoId === t.id ? { ...p, area } : p) : [...parcelas, { talhaoId: t.id, area }] })} />}
    </div>)}</div>
    {remover && <Dialogo titulo={`Remover dados de ${talhoes.find(t => t.id === remover)?.nome}`} ocupado={false} onFechar={() => setRemover(null)}>
      <p>A área, produção e entradas deste Talhão serão retiradas do rascunho atual. As versões anteriores permanecem no histórico.</p>
      <div className="mt-actions"><button onClick={() => setRemover(null)}>Manter dados</button><button className="mt-primary" onClick={confirmarRemocao}>Confirmar remoção dos dados</button></div>
    </Dialogo>}
  </section>;
}
function EntradasDaEtapa({ etapa, documento, inventario, alterar }: { etapa: EtapaAgricola; documento: DocumentoAgricola; inventario: Inventario; alterar: (e: EtapaAgricola) => void }) {
  const [troca, setTroca] = useState<ModoFonte | null>(null);
  const contexto = inventario.revisao.contexto;
  const vazio = (talhaoId: string): RecorteEtapa => ({ talhaoId, declaracao: "AUSENTE", entradas: [] });
  const ids = [...new Set([...documento.talhaoIds, ...etapa.fonte.talhaoIds, ...(etapa.recortes?.map(r => r.talhaoId) ?? [])])];
  function atualizar(recorte: RecorteEtapa) {
    alterar({ ...etapa, fonte: { modo: "DISTRIBUIDA", talhaoIds: documento.talhaoIds }, recortes: ids.map(id => id === recorte.talhaoId ? recorte : etapa.recortes?.find(r => r.talhaoId === id) ?? vazio(id)) });
  }
  function confirmarTroca() {
    if (!troca) return;
    alterar({ ...etapa, entradas: [], fonte: { modo: troca, talhaoIds: troca === "DISTRIBUIDA" ? documento.talhaoIds : [] }, recortes: troca === "DISTRIBUIDA" ? documento.talhaoIds.map(vazio) : [] });
    setTroca(null);
  }
  return <div className="mt-stage-source">
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <Selecao rotulo="Fonte territorial" valor={etapa.fonte.modo} opcoes={{ CONSOLIDADA: "Valor consolidado do Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} onChange={v => { if (v !== etapa.fonte.modo) setTroca(v as ModoFonte); }} />}
    {etapa.fonte.modo === "CONSOLIDADA" ? <ListaEntradas entradas={etapa.entradas} contexto={contexto} alterar={entradas => alterar({ ...etapa, entradas })} />
      : <><p>Preencha as aplicações de cada Talhão ou declare Não ocorreu.</p>{!documento.talhaoIds.length && <p>Selecione os Talhões no Perfil produtivo.</p>}
        {ids.map(id => {
          const nome = contexto.talhoes.find(t => t.id === id)?.nome ?? "Talhão fora do contexto";
          const recorte = etapa.recortes?.find(r => r.talhaoId === id) ?? vazio(id);
          return <section className="mt-stage-parcel" aria-label={`Recorte ${nome}`} key={id}><h3>{nome}</h3>
            {!documento.talhaoIds.includes(id) && <p>Fora dos participantes. Reselecione o Talhão ou remova seus dados no Perfil produtivo.</p>}
            <Selecao rotulo="Situação do recorte" valor={recorte.declaracao} opcoes={declaracoes} onChange={v => atualizar({ ...recorte, declaracao: v as Declaracao })} />
            {(recorte.declaracao === "INFORMADO" || recorte.entradas.length > 0) && <ListaEntradas entradas={recorte.entradas} contexto={contexto} alterar={entradas => atualizar({ ...recorte, entradas })} />}
          </section>;
        })}</>}
    {troca && <DialogoTrocaFonte titulo="Trocar fonte da etapa" onFechar={() => setTroca(null)} onConfirmar={confirmarTroca}
      mensagem={troca === "DISTRIBUIDA" ? "As entradas consolidadas serão retiradas. Preencha cada Talhão; os valores não serão distribuídos automaticamente." : "As entradas dos Talhões serão retiradas. Preencha novas entradas consolidadas para o Ciclo."} />}
  </div>;
}
function DialogoTrocaFonte({ titulo, mensagem, onFechar, onConfirmar }: { titulo: string; mensagem: string; onFechar: () => void; onConfirmar: () => void }) {
  return <Dialogo titulo={titulo} ocupado={false} onFechar={onFechar}><p>{mensagem}</p>
    <div className="mt-actions"><button onClick={onFechar}>Manter fonte atual</button><button className="mt-primary" onClick={onConfirmar}>Confirmar troca de fonte</button></div>
  </Dialogo>;
}
function ListaEntradas({ entradas, contexto, alterar }: { entradas: EntradaAgricola[]; contexto: Inventario["revisao"]["contexto"]; alterar: (entradas: EntradaAgricola[]) => void }) {
  return <>{entradas.map((entrada, posicao) => <Entrada key={entrada.id} item={entrada} contexto={contexto} posicao={posicao} total={entradas.length}
    onChange={item => alterar(entradas.map(e => e.id === item.id ? item : e))} onRemover={() => alterar(entradas.filter(e => e.id !== entrada.id))} onMover={direcao => alterar(mover(entradas, entrada.id, direcao))} />)}
    <div className="mt-actions"><button onClick={() => alterar([...entradas, { id: crypto.randomUUID(), produto: "", tipo: "MATERIAL", quantidade: { valor: "", unidade: "kg/ha", escala: 6 }, declaracao: "INFORMADO" }])}>Adicionar entrada</button></div>
  </>;
}
function ResumoEtapa({ resumo, contexto }: { resumo?: OverviewEtapa; contexto: Inventario["revisao"]["contexto"] }) {
  const regras = { PONDERACAO_POR_MASSA: "Ponderação pela massa aplicada", PONDERACAO_POR_VOLUME: "Ponderação pelo volume aplicado", PRESERVADO_POR_ENTRADA: "Valores preservados por entrada; cada recorte usa seu próprio fator" };
  return <section className="mt-stage-overview" aria-label="Resumo derivado da etapa"><h4>Resumo da etapa</h4>
    {!resumo ? <p>Aguardando o salvamento dos campos atuais.</p> : resumo.situacao === "PENDENTE" ? <p>Confira as pendências da etapa e das áreas para consultar o resumo.</p> : <>
      <p>{resumo.produtos.situacao === "VARIA_POR_TALHAO" ? "Varia por Talhão" : resumo.produtos.situacao === "NAO_OCORREU" ? "Não ocorreu" : resumo.produtos.situacao === "NAO_INFORMADO" ? "Produto comercial não informado" : "Produtos informados"}{resumo.produtos.valores.length > 0 ? ` · ${resumo.produtos.valores.join(", ")}` : ""}</p>
      <dl>{resumo.quantidades.map((q, i) => <div key={`${q.tipo}-${q.medida.unidade}-${i}`}><dt>{tiposEntrada[q.tipo]}</dt><dd>{q.medida.valor.replace(".", ",")} {q.medida.unidade}</dd>
        <dd><small>{q.regra === "PONDERACAO_POR_AREA" ? "Ponderação pela área do Ciclo" : "Soma das quantidades informadas"}</small></dd></div>)}</dl>
      {!!resumo.campos?.length && <dl>{resumo.campos.map(c => <div key={c.codigo}><dt>{c.rotulo}</dt>
        <dd>{c.situacao === "PENDENTE" ? "Confira os dados de composição para completar este resumo." : c.situacao === "SEM_BASE" ? "Sem quantidade aplicada para ponderar." : c.situacao === "VARIA_POR_TALHAO" ? "Varia por Talhão" : c.valor !== null ? `${c.valor.replace(".", ",")} ${c.unidade}` : "Valores informados por entrada"}</dd>
        <dd><small>{regras[c.regra]}</small><details><summary>Valores e fontes considerados</summary><ul>{c.origens.map(o => <li key={o.entradaId}>
          {o.talhaoId ? contexto.talhoes.find(t => t.id === o.talhaoId)?.nome ?? "Talhão fora do contexto" : "Ciclo consolidado"} · {o.produto}: {o.valor === null ? "Ainda não informado" : c.codigo === "GRUPO_ANIMAL" ? nomesGruposAnimais[o.valor] ?? o.valor : `${o.valor.replace(".", ",")} ${c.unidade}`} · {o.fonte || "Fonte pendente"}
        </li>)}</ul></details></dd>
      </div>)}</dl>}
      <p>Os resumos descrevem o preenchimento. O cálculo utiliza as aplicações e os fatores próprios de cada recorte.</p>
    </>}
  </section>;
}
function Entrada({ item, contexto, posicao, total, onChange, onRemover, onMover }: { item: EntradaAgricola; contexto: Inventario["revisao"]["contexto"]; posicao: number; total: number; onChange: (item: EntradaAgricola) => void; onRemover: () => void; onMover: (d: number) => void }) {
  return <section className="mt-entry" aria-label={`Entrada ${posicao + 1}`}><header><h3>Entrada {posicao + 1}</h3><div className="mt-actions"><button aria-label={`Mover entrada ${posicao + 1} para cima`} disabled={posicao === 0} onClick={() => onMover(-1)}>↑</button><button aria-label={`Mover entrada ${posicao + 1} para baixo`} disabled={posicao === total - 1} onClick={() => onMover(1)}>↓</button><button onClick={onRemover}>Remover entrada</button></div></header>
    <div className="mt-form-grid"><label>Produto ou operação<input maxLength={240} value={item.produto} onChange={e => onChange({ ...item, produto: e.target.value })} /></label><Selecao rotulo="Tipo de entrada" valor={item.tipo} opcoes={tiposEntrada} onChange={tipo => onChange({ ...item, tipo: tipo as EntradaAgricola["tipo"] })} />
      <CampoMedida rotulo="Quantidade" medida={item.quantidade} unidadesPermitidas={[...new Set([item.quantidade.unidade, ...unidadesAplicacao(item.tipo)])]} onChange={quantidade => onChange({ ...item, quantidade })} /><Selecao rotulo="Situação da entrada" valor={item.declaracao} opcoes={declaracoes} onChange={declaracao => onChange({ ...item, declaracao: declaracao as Declaracao })} /></div>
    <AplicacaoAgricola item={item} contexto={contexto} alterar={onChange} /><TeoresMetaisAplicacao item={item} alterar={onChange} /><PestLciEntrada item={item} alterar={onChange} /></section>;
}
function mover<T extends { id: string }>(itens: T[], id: string, direcao: number) {
  const origem = itens.findIndex(i => i.id === id), destino = origem + direcao;
  if (origem < 0 || destino < 0 || destino >= itens.length) return itens;
  const copia = [...itens]; [copia[origem], copia[destino]] = [copia[destino], copia[origem]]; return copia;
}
function resumoContextoAmbiental(contexto?: ContextoAmbientalCiclo, carbono?: ContextoCarbonoCiclo) {
  if (!contexto && !carbono) return [];
  if (!contexto) contexto = {};
  const medidas = definicoesMedidaContexto.flatMap(definicao => {
    const medida = contexto[definicao.campo], fonte = contexto.origens?.[definicao.campo];
    return medida?.valor || fonte ? [`${definicao.rotulo}: ${medida?.valor || "ausente"} ${unidadeHumana(medida?.unidade || definicao.unidade)} · ${fonte || "Fonte pendente"}`] : [];
  });
  const textos = (["tipoSoloOrganico", "tipoResiduoQueimado"] as const).flatMap(campo => {
    const valor = contexto[campo], fonte = contexto.origens?.[campo];
    const nome = campo === "tipoSoloOrganico" ? "Tipo de solo orgânico" : "Tipo de resíduo queimado";
    const rotulo = campo === "tipoSoloOrganico" ? tiposSoloOrganico[valor || ""] : tiposResiduoQueimado[valor || ""];
    const origem = campo === "tipoSoloOrganico" && valor === "SELECT" ? "Sem fator de solo orgânico" : fonte || "Fonte pendente";
    return valor || fonte ? [`${nome}: ${rotulo || "Opção não reconhecida"} · ${origem}`] : [];
  });
  const baseProducao = contexto.baseProducao === "MASSA_FRESCA"
    ? [`Base da produção: massa fresca colhida · ${contexto.origens?.baseProducao || "Fonte pendente"}`] : [];
  const carbonoResumo = carbono?.fracaoCarbonoMateriaSeca?.valor
    ? [`Fração manual de carbono da matéria seca: ${carbono.fracaoCarbonoMateriaSeca.valor.replace(".", ",")} ${unidadeHumana(carbono.fracaoCarbonoMateriaSeca.unidade)} · ${carbono.fonteFracaoCarbono || (Number(carbono.fracaoCarbonoMateriaSeca.valor) === 0 ? "Zero utiliza a fração padrão" : "Fonte pendente")}`] : [];
  const luc = carbono?.lucBrluc;
  const lucResumo = luc?.taxa?.valor
    ? [`Taxa anual de LUC: ${luc.taxa.valor.replace(".", ",")} ${unidadeHumana(luc.taxa.unidade)} · ${Number(luc.taxa.valor) === 0 ? "Zero informado explicitamente; metadados opcionais" : [luc.fonteLuc || "Fonte pendente", luc.periodoBrluc || "Período pendente", luc.produtoAgricola || "Produto pendente", luc.geografiaBrluc || "Geografia pendente"].join(" · ")}`] : [];
  return [...baseProducao, ...medidas, ...textos, ...carbonoResumo, ...lucResumo];
}
function ResumoDocumento({ titulo, documento, inventario }: { titulo: string; documento: DocumentoAgricola; inventario: Inventario }) {
  const contexto = inventario.revisao.contexto;
  const talhoes = (ids: string[]) => ids.map(id => contexto.talhoes.find(t => t.id === id)?.nome || `Talhão fora do contexto (${id})`).join(", ") || "nenhum";
  const cultura = contexto.catalogos.culturas.dados.find(c => c.codigo === documento.culturaCodigo)?.nome || documento.culturaCodigo || "Cultura pendente";
  const contextoResumo = resumoContextoAmbiental(documento.contextoAmbiental, documento.contextoCarbono);
  return <section aria-label={titulo}><h4>{titulo}</h4><p>{documento.nome || "Sem nome"} · {cultura}</p><p>{documento.dataInicial || "Início pendente"} a {documento.dataFinal || "Fim pendente"}</p>
    <p>Área: {documento.area.valor || "ausente"} {documento.area.unidade} · {documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Produção distribuída" : `Produção: ${documento.producao.valor || "ausente"} ${documento.producao.unidade}`}</p><p>Talhões participantes: {talhoes(documento.talhaoIds)}</p>
    {!!documento.areasTalhoes?.length && <ul>{documento.areasTalhoes.map(p => <li key={p.talhaoId}>Área em {talhoes([p.talhaoId])}: {p.area.valor || "ausente"} {p.area.unidade}</li>)}</ul>}
    {!!documento.producaoTerritorial?.parcelas.length && <ul>{documento.producaoTerritorial.parcelas.map(p => <li key={p.talhaoId}>Produção em {talhoes([p.talhaoId])}: {p.quantidade.valor || "ausente"} {p.quantidade.unidade} · {declaracoes[p.declaracao]}</li>)}</ul>}
    {!!documento.ocupacoes?.length && <ul>{documento.ocupacoes.map(o => <li key={`${o.cicloId}/${o.talhaoId}`}>{tiposOcupacao[o.tipo]} · {o.talhaoId ? talhoes([o.talhaoId]) : "Fazenda"}<small> · Ciclo relacionado: {o.cicloId}</small></li>)}</ul>}
    {contextoResumo.length ? <section aria-label="Resumo dos dados ambientais do Ciclo"><h5>Dados ambientais do Ciclo</h5><ul>{contextoResumo.map(item => <li key={item}>{item}</li>)}</ul></section>
      : <p>Dados ambientais do Ciclo: nenhum ajuste informado; chuva, argila e Corg usam o contexto da Revisão ou do Talhão.</p>}
    <section aria-label="Resumo de erosão e fósforo"><h5>Erosão e fósforo para água superficial</h5><ResumoErosaoCiclo documento={documento} inventario={inventario} /></section>
    <section aria-label="Resumo de metais pesados"><h5>Metais pesados</h5><ResumoMetaisCiclo metais={documento.metais} contextoAmbiental={documento.contextoAmbiental} /></section>
    <section aria-label="Resumo da queima"><h5>Queima de biomassa</h5><ResumoQueima documento={documento} inventario={inventario} /></section>
    <ResumoResiduos residuos={documento.residuosSolidos} />
    <section aria-label="Resumo das operações"><h5>Operações e combustíveis</h5><ResumoOperacoes operacoes={documento.operacoes} /></section>
    {documento.etapas.map(e => <div key={e.id}><strong>{e.nome} · {declaracoes[e.declaracao]}</strong><p>{etapasAgricolas[e.tipo]} · {e.fonte.modo === "CONSOLIDADA" ? "Fonte consolidada" : "Fonte distribuída"} · Talhões: {talhoes(e.fonte.talhaoIds)}</p>
      {e.solo && <p>pH da etapa: {e.solo.ph || "ausente"} · {e.solo.fonte || "Fonte pendente"}</p>}
      <ResumoEntradas entradas={e.entradas} />
      {e.recortes?.map(r => <section key={r.talhaoId}><h5>{talhoes([r.talhaoId])} · {declaracoes[r.declaracao]}</h5><ResumoEntradas entradas={r.entradas} /></section>)}
    </div>)}
  </section>;
}
function ResumoEntradas({ entradas }: { entradas: EntradaAgricola[] }) {
  if (!entradas.length) return null;
  return <ul>{entradas.map(i => <li key={i.id}><p>{i.produto || "Produto pendente"}: {i.quantidade.valor || "ausente"} {i.quantidade.unidade} · {tiposEntrada[i.tipo]} · {declaracoes[i.declaracao]}</p>
    {i.mineral && <><p>Grupo mineral: {i.mineral.grupo || "ausente"}{i.mineral.densidadeKgM3 ? ` · Densidade: ${i.mineral.densidadeKgM3} kg/m³` : ""}</p>
      {i.mineral.composicaoManual && <p>Composição manual: N {i.mineral.composicaoManual.percentualN || "ausente"}%, P₂O₅ {i.mineral.composicaoManual.percentualP2o5 || "ausente"}%, K₂O {i.mineral.composicaoManual.percentualK2o || "ausente"}% · {i.mineral.composicaoManual.fonte || "Fonte pendente"}</p>}</>}
    {i.esterco && <p>Esterco: {i.esterco.grupoAnimal || "Grupo pendente"} · {i.esterco.tipo || "Tipo pendente"} · Fator sazonal: {i.esterco.fatorSazonalPercentual || "ausente"}%{i.esterco.densidadeKgM3 ? ` · Densidade: ${i.esterco.densidadeKgM3} kg/m³` : ""}{i.esterco.percentualN ? ` · N total: ${i.esterco.percentualN}% · ${i.esterco.fonte || "Fonte pendente"}` : " · N total não informado"}</p>}
    {i.vinhaca && <p>Vinhaça: {i.vinhaca.origemTeorN === "PADRAO_BR" ? "Teor padrão brasileiro" : `Teor manual de N: ${i.vinhaca.nitrogenioTotalKgNM3 || "ausente"} kg N/m³ · ${i.vinhaca.fonte || "Fonte pendente"}`}</p>}
    {i.metais && <p>Metais: {i.metais.teores?.unidade || "unidade pendente"} · {i.metais.teores?.fonte || "Fonte pendente"}</p>}
    <ResumoPestLci registros={i.pestLci} />
  </li>)}</ul>;
}

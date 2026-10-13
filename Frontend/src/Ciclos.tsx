import { ContextoEditorParametros, EditorParametros, erroMedidaParametro, valorParametro, type Parametro } from "./EditorParametros";
import { orientacaoAmbiental } from "./orientacaoAmbiental";
import { CalculosDoCiclo } from "./CalculosDoCiclo";
import { useRequisitosCalculo } from "./useRequisitosCalculo";
import { ResumoRequisitosCiclo } from "./ResumoRequisitosCiclo";
import { gruposAmbientais, grupoAmbientalDaSecao, grupoAmbientalDoCampo, secaoAmbiental, contextoDoGrupo, resumoGrupoAmbiental, type GrupoAmbiental } from "./gruposAmbientais";
import { ProdutoDaEntrada } from "./ProdutoDaEntrada";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { localizarPendencia } from "./pendenciasCiclo";
import { rotuloCultura, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { dataCivil } from "./formatacaoTrabalho";
import type { DestinoRequisito } from "./ciclosApi";
import { ResiduosCicloForm, ResumoResiduos } from "./ResiduosCiclo";
import { CorrecaoCiclo } from "./CorrecaoCiclo";
import { PhPersonalizado, PhResumo, resolverPh } from "./PhFatores";
import { useEffect, useId, useRef, useState } from "react";
import { CampoDecimal } from "./CampoDecimal";
import { PestLciEntrada, ResumoPestLci } from "./PestLciCiclo";
import type { Inventario } from "./trabalhoApi";
import { ciclosApi, estadosCiclo, etapasAgricolas, tiposEntrada, type Ciclo, type DocumentoAgricola, type EtapaAgricola, type EntradaAgricola, type Declaracao, type TipoEtapa, type Medida, type ModoFonte, type ParcelaProducao, type RecorteEtapa, type OverviewEtapa, type ContextoAmbientalCiclo, type ContextoCarbonoCiclo, type LucBrlucCiclo } from "./ciclosApi";
import { useComando } from "./useComando";
import { usePercursoCiclo } from "./usePercursoCiclo";
import "./ciclos.css";
import { AplicacaoAgricola, unidadesAplicacao, DecimalAgricola, nomesGruposAnimais, grupos, tiposEsterco } from "./AplicacoesAgricolas";
import { ConclusaoCiclo, PreviaCiclos } from "./ResultadosCiclo";
import { Dialogo } from "./Organizacao";
import { OcupacaoCiclo, tiposOcupacao } from "./OcupacaoCiclo";
import { QueimaCicloForm, ResumoQueima } from "./QueimaCiclo";
import { ErosaoCiclo, ResumoErosaoCiclo } from "./ErosaoCiclo";
import { MetaisCiclo, ResumoMetaisCiclo, TeoresMetaisAplicacao } from "./MetaisCiclo";
import { OperacoesCicloForm, ResumoOperacoes } from "./OperacoesCiclo";

export type GuardarSaida = (guardar: (() => Promise<boolean>) | null) => void;
const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";
const declaracoes: Record<Declaracao, string> = { AUSENTE: "Ainda não informado", INFORMADO: "Informado", NAO_OCORREU: "Não ocorreu" };
const percurso = [
  { id: "CULTURA", nome: "Perfil produtivo", titulo: "Descreva o que foi produzido", descricao: "Cultura, período, área e produção na mesma ficha do Ciclo." },
  { id: "ETAPAS", nome: "Insumos agrícolas", titulo: "Organize o manejo do Ciclo", descricao: "Selecione as etapas realizadas e detalhe os insumos de cada uma." },
  { id: "PARAMETROS", nome: "Parâmetros ambientais", titulo: "Confira os parâmetros ambientais", descricao: "Informe os dados específicos da produção e do manejo deste Ciclo." },
  { id: "CONCLUSAO", nome: "Revisão e conclusão", titulo: "Confira antes de concluir", descricao: "Revise o que foi salvo e as pendências do preenchimento." },
];
const manejos = [["ETAPAS", "Etapas agrícolas"], ["OPERACOES", "Operações e combustíveis"], ["QUEIMA", "Queima de biomassa"], ["RESIDUOS", "Resíduos sólidos"]];
const grupoSecao = (secao: string) => secao === "PRODUCAO" ? "CULTURA" : secao.startsWith("PARAMETROS") ? "PARAMETROS" : secao.startsWith("ETAPA") || manejos.some(([id]) => id === secao) ? "ETAPAS" : secao;
export function Ciclos({ token, inventario, somenteLeitura, guardarSaida, visaoGeral = false, onContexto, retomarCalculos, onEditorAberto }: {
  token: string; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida; visaoGeral?: boolean; onContexto?: (cicloId: string, destino: DestinoRequisito) => void; retomarCalculos?: string; onEditorAberto?: (aberto: boolean) => void;
}) {
  const [lista, setLista] = useState<Ciclo[]>([]), [versao, setVersao] = useState(inventario.revisao.versao);
  const [ativo, setAtivo] = useState<Ciclo | null>(null), [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false), [carregando, setCarregando] = useState(true);
  const [previa, setPrevia] = useState(false);
  const [concluido, setConcluido] = useState<Ciclo | null>(null);
  const [inicioConsulta, setInicioConsulta] = useState<string>();
  const comando = useComando();
  const editorAberto = !!ativo && !previa;
  useEffect(() => { onEditorAberto?.(editorAberto); return () => onEditorAberto?.(false); }, [editorAberto, onEditorAberto]);
  async function carregar() {
    setCarregando(true);
    try { const dados = await ciclosApi.listar(token, inventario.revisao.id); setLista(dados.ciclos); setVersao(dados.revisaoVersao); setErro(""); }
    catch (error) { setErro(mensagem(error)); } finally { setCarregando(false); }
  }
  useEffect(() => { void carregar(); }, [token, inventario.revisao.id]);
  useEffect(() => { if (retomarCalculos) void ciclosApi.obter(token, retomarCalculos).then(setAtivo).catch(error => setErro(mensagem(error))); }, [token, retomarCalculos]);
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
  if (ativo) return <EditorCiclo key={ativo.id} token={token} inicial={ativo} inventario={inventario} somenteLeitura={somenteLeitura || ativo.estado !== "RASCUNHO" || ativo.documento.schemaVersao < 11}
    guardarSaida={guardarSaida} inicioConsulta={inicioConsulta} onContexto={onContexto} consultaInicial={retomarCalculos === ativo.id} onVoltar={() => { setAtivo(null); void carregar(); }} onConcluido={() => { setConcluido(ativo); setAtivo(null); setPrevia(true); void carregar(); }} />;
  return <section className="mt-section mt-cycle-list" aria-label="Ciclos produtivos"><div className="mt-section-head"><div><h2>{visaoGeral ? "Visão geral do Inventário" : "Ciclos produtivos"}</h2><p>Preencha cada cultura no seu período e retome de onde parou.</p></div>
    <div className="mt-actions"><button onClick={() => setPrevia(true)}>{inventario.revisao.estado === "FINALIZADA" ? "Consultar resultado finalizado" : "Ver prévia"}</button>{!somenteLeitura && <button className="mt-primary" disabled={ocupado || carregando || !!erro} onClick={() => void iniciar()}>Iniciar Ciclo</button>}</div></div>
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>Recarregar Ciclos</button></div>}
    {visaoGeral && !carregando && !erro && <dl className="mt-inventory-overview"><div><dt>Em preenchimento</dt><dd>{lista.filter(c => c.estado === "RASCUNHO").length}</dd></div><div><dt>Concluídos</dt><dd>{lista.filter(c => c.estado === "CONCLUIDO").length}</dd></div><div><dt>Descartados</dt><dd>{lista.filter(c => c.estado === "DESCARTADO").length}</dd></div></dl>}
    {carregando ? <p role="status">Carregando Ciclos…</p> : !lista.length ? <p>Nenhum Ciclo cadastrado.</p> : <div className="mt-inventory-list">{lista.map(ciclo => <article key={ciclo.id}>
      <div><h3>{ciclo.documento.nome || `Ciclo ${ciclo.numero}`}</h3><small>Ciclo {ciclo.numero} · {estadosCiclo[ciclo.estado]}</small><p>{ciclo.pendencias.length === 0 ? "Nenhuma pendência de preenchimento" : `${ciclo.pendencias.length} ${ciclo.pendencias.length === 1 ? "pendência" : "pendências"} de preenchimento`}</p><small>Esta verificação não confirma os requisitos nem os resultados dos cálculos.</small></div>
      <div className="mt-actions"><button disabled={ocupado} aria-label={`${!somenteLeitura && ciclo.estado === "RASCUNHO" && ciclo.documento.schemaVersao >= 11 ? "Retomar preenchimento do Ciclo" : "Consultar Ciclo"} ${ciclo.numero}`} onClick={() => void abrir(ciclo)}>{!somenteLeitura && ciclo.estado === "RASCUNHO" && ciclo.documento.schemaVersao >= 11 ? "Retomar preenchimento" : "Consultar Ciclo"}</button>
      {!somenteLeitura && <CorrecaoCiclo token={token} ciclo={ciclo} revisaoVersao={versao} onSalvo={() => void carregar()} onRecalculo={() => setPrevia(true)} />}</div></article>)}</div>}
  </section>;
}

function EditorCiclo({ token, inicial, inventario, somenteLeitura, guardarSaida, inicioConsulta, onVoltar, onConcluido, onContexto, consultaInicial = false }: {
  token: string; inicial: Ciclo; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida; inicioConsulta?: string; onContexto?: (cicloId: string, destino: DestinoRequisito) => void; consultaInicial?: boolean; onVoltar: () => void; onConcluido: () => void;
}) {
  const fluxo = usePercursoCiclo({ token, inicial, somenteLeitura, inicioConsulta, onConcluido,
    comTalhoes: inventario.revisao.modoTerritorial === "COM_TALHOES" });
  const { documento, confirmado, alterar, rascunho, secao, navegar, erroRetomada, conclusaoPendente } = fluxo;
  const dadosSalvos = JSON.stringify(documento) === JSON.stringify(confirmado.documento);
  const { destinos, destinoId, selecionarDestino: setDestinoId, mensagem: mensagemCopia, ocupada: copiando } = fluxo.copia;
  const [tipoEtapa, setTipoEtapa] = useState<TipoEtapa>("CORRECAO_SOLO");
  const [etapaId, setEtapaId] = useState(inicial.pontoRetomada.subsecao.startsWith("ETAPA:") ? inicial.pontoRetomada.subsecao.slice(6) : documento.etapas[0]?.id);
  const etapa = documento.etapas.find(e => e.id === etapaId) ?? documento.etapas[0];
  const quantidadeEntradas = etapa ? etapa.entradas.length + (etapa.recortes?.reduce((total, recorte) => total + recorte.entradas.length, 0) ?? 0) : 0;
  const contexto = inventario.revisao.contexto;
  const grupo = grupoSecao(secao);
  const documentoConfirmado = somenteLeitura || (rascunho.estado === "Salvo no servidor" && !rascunho.conflito && !rascunho.erro && dadosSalvos);
  const passo = Math.max(0, percurso.findIndex(p => p.id === grupo));
  const [consultaAberta, setConsultaAberta] = useState(consultaInicial), [retornoConsulta, setRetornoConsulta] = useState(false);
  const consultaRequisitos = useRequisitosCalculo(token, confirmado, contexto, documentoConfirmado, consultaAberta || grupo === "PARAMETROS" || secao === "CONCLUSAO" || fluxo.conclusao.aberto);
  const [foco, setFoco] = useState<DestinoRequisito | null>(null);
  const [retornoRevisao, setRetornoRevisao] = useState<string | null>(null), [focoRevisao, setFocoRevisao] = useState<string | null>(null);
  const ambiental = grupoAmbientalDaSecao(secao);
  const ultimoGrupoAmbiental = useRef(ambiental);
  useEffect(() => { if (grupo === "PARAMETROS") ultimoGrupoAmbiental.current = ambiental; }, [grupo, ambiental]);
  const indiceAmbiental = gruposAmbientais.findIndex(g => g.id === ambiental);
  const editor = useRef<HTMLElement>(null), botaoConsulta = useRef<HTMLButtonElement>(null);
  const tituloSecao = useRef<HTMLHeadingElement>(null);
  const avisoSalvamento = useRef<HTMLDivElement>(null), avisoRetomada = useRef<HTMLDivElement>(null);
  const adicionarEtapaRef = useRef<HTMLButtonElement>(null);
  function mostrarControle(destino: HTMLElement | null | undefined) {
    destino?.focus({ preventScroll: true });
    destino?.scrollIntoView({ block: "center" });
  }
  useEffect(() => {
    if (!foco || consultaAberta) return;
    const nomeCampo = foco.campo.replace(/^contexto(?:Ambiental|Carbono)\./, "").replace(/^metais\./, "").replace(/^erosao(?:\.consolidada|\/talhao:[^/]+)?[./]/, "");
    const seletor = [...new Set([foco.campo, nomeCampo, nomeCampo.replace(/\.valor$/, "")])].map(campo => `[data-requisito-campo="${CSS.escape(campo)}"]`).join(",");
    const container = foco.entradaId ? editor.current?.querySelector(`[data-entrada-id="${CSS.escape(foco.entradaId)}"]`)
      : foco.talhaoId ? [...(editor.current?.querySelectorAll(`[data-talhao-id="${CSS.escape(foco.talhaoId)}"]`) ?? [])].find(p => p.querySelector(seletor))
        : foco.etapaId ? editor.current?.querySelector(`[data-etapa-id="${CSS.escape(foco.etapaId)}"]`) : editor.current;
    const campo = container?.querySelector<HTMLElement>(seletor)
      ?? ((foco.secao === "PARAMETROS" || foco.campo === "ph" || foco.campo === "solo.fonte") ? editor.current?.querySelector<HTMLElement>(seletor) : null);
    const destino = (campo?.matches(":disabled") ? editor.current?.querySelector<HTMLElement>(".mt-parameter-editor h4") : campo) ?? (foco.etapaId ? container?.querySelector<HTMLElement>("input:not(:disabled),select:not(:disabled)") ?? container?.querySelector<HTMLElement>("summary") : null)
      ?? (grupo === "PARAMETROS" ? editor.current?.querySelector<HTMLElement>(".mt-environment-active h3") : null) ?? tituloSecao.current;
    for (let pai = destino?.parentElement; pai; pai = pai.parentElement) if (pai instanceof HTMLDetailsElement) pai.open = true;
    destino?.focus(); destino?.scrollIntoView({ block: "center" }); setFoco(null);
  }, [foco, consultaAberta, secao, etapa?.id]);
  async function irAoRequisito(destino: DestinoRequisito, retornarAosCalculos = true) {
    if (!await fluxo.guardarSaida()) return;
    if (destino.secao === "CONTEXTO") { onContexto?.(inicial.id, destino); return; }
    if (destino.etapaId) setEtapaId(destino.etapaId);
    const proxima = destino.secao === "PARAMETROS" ? secaoAmbiental(grupoAmbientalDoCampo(destino.campo)) : destino.secao;
    await navegar(proxima); setConsultaAberta(false); setRetornoConsulta(retornarAosCalculos); setFoco(destino);
  }
  async function editarRevisao(destino: DestinoRequisito, chave: string) {
    setRetornoRevisao(chave); await irAoRequisito(destino, false);
  }
  function completarRequisito(destino: DestinoRequisito) {
    setRetornoRevisao("requisitos"); void irAoRequisito(destino, false);
  }
  async function voltarRevisao() {
    if (!await fluxo.guardarSaida()) return;
    await navegar("CONCLUSAO"); setFocoRevisao(retornoRevisao); setRetornoRevisao(null);
  }
  useEffect(() => {
    if (!focoRevisao || secao !== "CONCLUSAO") return;
    const destino = focoRevisao === "requisitos" ? editor.current?.querySelector<HTMLElement>(".mt-requirements-summary h3")
      : editor.current?.querySelector<HTMLElement>(`[data-revisao-editar="${CSS.escape(focoRevisao)}"]`);
    destino?.focus(); destino?.scrollIntoView({ block: "center" }); setFocoRevisao(null);
  }, [focoRevisao, secao]);
  function fecharConsulta() { setConsultaAberta(false); botaoConsulta.current?.focus(); }

  useEffect(() => {
    if (!foco && !consultaAberta) {
      const titulo = grupo === "PARAMETROS" ? editor.current?.querySelector<HTMLElement>(".mt-environment-active h3") : tituloSecao.current;
      titulo?.focus();
    }
  }, [secao]);
  useEffect(() => { guardarSaida(fluxo.guardarSaida); return () => guardarSaida(null); }, [guardarSaida, fluxo.guardarSaida]);
  function atualizarEtapa(proxima: EtapaAgricola) { alterar({ ...documento, etapas: documento.etapas.map(e => e.id === proxima.id ? proxima : e) }); }
  function adicionarEtapa() {
    const nova: EtapaAgricola = { id: crypto.randomUUID(), tipo: tipoEtapa, nome: etapasAgricolas[tipoEtapa], declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [] };
    alterar({ ...documento, etapas: [...documento.etapas, nova] }); setEtapaId(nova.id); void navegar("ETAPA:" + nova.id);
  }
  return <section ref={editor} className="mt-cycle-editor" aria-label={`Preenchimento do Ciclo ${inicial.numero}`}>
    <header className="mt-cycle-head"><div className="mt-cycle-identity"><h2>{documento.nome || "Novo Ciclo produtivo"}</h2><div className="mt-cycle-meta"><small>Ciclo {inicial.numero} · {estadosCiclo[inicial.estado]}</small></div></div>
      <div className="mt-actions"><button ref={botaoConsulta} disabled={conclusaoPendente} onClick={() => setConsultaAberta(true)}>{retornoConsulta && !consultaAberta ? "Voltar a Cálculos deste Ciclo" : "Cálculos deste Ciclo"}</button>
        <button disabled={conclusaoPendente} onClick={async () => { if (await fluxo.guardarSaida()) onVoltar(); }}>Voltar aos Ciclos</button></div></header>
    <div className="mt-cycle-savebar" aria-label="Salvamento e navegação do Ciclo" role="region">
      <p role="status" aria-atomic="true" data-situacao={somenteLeitura ? "consulta" : rascunho.erro ? "erro" : rascunho.estado === "Salvo no servidor" && dadosSalvos ? "salvo" : "aguardando"}>{somenteLeitura ? "Somente leitura" : rascunho.estado}</p>
      <button className="mt-text" onClick={() => mostrarControle(editor.current?.querySelector<HTMLButtonElement>('.mt-cycle-guide button[aria-current]'))}>Ir ao percurso</button>
      {(rascunho.erro || erroRetomada) && <button className="mt-cycle-save-issue" onClick={() => mostrarControle(rascunho.erro ? avisoSalvamento.current : avisoRetomada.current)}>{rascunho.erro ? "Ver falha no salvamento" : "Ver falha na retomada"}</button>}
    </div>
    {conclusaoPendente && <p role="status" className="mt-cycle-pending">Ainda não recebemos a confirmação da conclusão. Seus campos ficam protegidos até você usar Concluir Ciclo novamente para conferir o resultado.</p>}
    {rascunho.erro && <div ref={avisoSalvamento} tabIndex={-1} className="mt-error" role="alert"><p>{rascunho.erro}</p>{rascunho.conflito
      ? <button onClick={() => void rascunho.comparar()}>Comparar com o servidor</button>
      : <button onClick={() => void rascunho.tentarSalvar()}>Tentar salvar novamente</button>}</div>}
    {rascunho.servidor && <section className="mt-form-panel"><h3>Escolha os dados para continuar</h3><p>Confira as duas versões. Se você escolher os campos desta tela, eles substituirão os dados salvos mostrados abaixo.</p>
      <div className="mt-cycle-comparison"><ResumoDocumento nivel={4} titulo="Nesta tela" documento={documento} inventario={inventario} /><ResumoDocumento nivel={4} titulo="No servidor" documento={rascunho.servidor.documento} inventario={inventario} /></div>
      <div className="mt-actions"><button onClick={() => void rascunho.reconciliar(false)}>Usar dados do servidor</button><button onClick={() => void rascunho.reconciliar(true)}>Usar meus campos após comparação</button></div></section>}
    {erroRetomada && <div ref={avisoRetomada} tabIndex={-1} role="alert" className="mt-error"><p>{erroRetomada}</p><button onClick={() => void fluxo.confirmarSecao()}>Confirmar seção atual</button></div>}
    {somenteLeitura && <section className="mt-form-panel"><ResumoDocumento titulo="Documento consultado" documento={documento} inventario={inventario} /></section>}
    <CalculosDoCiclo ciclo={confirmado} consulta={consultaRequisitos} contexto={contexto} aberto={consultaAberta} somenteLeitura={somenteLeitura}
      confirmado={documentoConfirmado}
      onDestino={irAoRequisito} onFechar={fecharConsulta} />
    <div className="mt-cycle-layout"><div className="mt-cycle-guide">
      <nav aria-label="Preenchimento do Ciclo"><p>Percurso do Ciclo</p>{percurso.map((p, i) => <button key={p.id} aria-current={grupo === p.id ? "step" : undefined} onClick={() => void navegar(p.id === "PARAMETROS" ? secaoAmbiental(ultimoGrupoAmbiental.current) : p.id)}><span aria-hidden="true">{String(i + 1).padStart(2, "0")}</span><strong>{p.nome}</strong></button>)}</nav>
      <details className="mt-cycle-scope"><summary>Contexto do Ciclo</summary><h3>{contexto.fazenda.nome}</h3><p>{inventario.nome} · Revisão {inventario.revisao.numero}</p>
        <p>{inventario.revisao.modoTerritorial === "COM_TALHOES" ? `${documento.talhaoIds.length} Talhões no Ciclo` : "Sem Talhões"}</p>
        <p>{contexto.fazenda.regiao.nome}</p>
        {confirmado.distribuicaoTerritorial.situacao === "NAO_APLICAVEL" && <p className="mt-cycle-territory">Distribuição por Talhão: Não aplicável. {confirmado.distribuicaoTerritorial.motivo}</p>}
        <small>O progresso depende dos dados salvos. Visitar uma seção não a conclui.</small></details>
    </div><div className="mt-cycle-content">
    <div className="mt-cycle-screen-head"><div><h2 ref={tituloSecao} tabIndex={-1}>{percurso[passo].titulo}</h2><p>{percurso[passo].descricao}</p></div><span>{passo + 1} de {percurso.length}</span></div>
    {secao === "CONCLUSAO" && <ResumoRequisitosCiclo ciclo={confirmado} contexto={contexto} consulta={consultaRequisitos} confirmado={documentoConfirmado}
      somenteLeitura={somenteLeitura} ocupado={conclusaoPendente} onDestino={completarRequisito} onConsulta={() => setConsultaAberta(true)} />}
    {grupo === "ETAPAS" && <nav className="mt-cycle-manejo" aria-label="Manejo do Ciclo">{manejos.map(([id, nome]) => <button key={id} aria-current={secao.startsWith(id === "ETAPAS" ? "ETAPA" : id) ? "page" : undefined} onClick={() => void navegar(id)}>{nome}</button>)}</nav>}
    {somenteLeitura && secao.startsWith("ETAPA") && etapa && <PhPersonalizado nome="pH específico da etapa" escopo="da etapa" solo={etapa.solo} iniciado={!!etapa.solo}
      referencia={resolverPh(contexto)} referencias={etapa.fonte.modo === "DISTRIBUIDA" ? contexto.talhoes.filter(t => documento.talhaoIds.includes(t.id)).map(t => ({ ...resolverPh(contexto, null, t.solo), nome: t.nome })) : undefined} alterar={() => undefined} somenteLeitura />}
    <fieldset className="mt-form-panel mt-cycle-fields" disabled={(somenteLeitura && grupo !== "PARAMETROS") || conclusaoPendente}>
      {grupo === "CULTURA" && <><legend>Perfil produtivo</legend><section className="mt-profile-part" aria-label="Cultura e período"><h3>1. Cultura e período</h3><p>Identifique a cultura e o intervalo de produção deste Ciclo.</p><div className="mt-form-grid">
        <label>Nome do Ciclo<input maxLength={160} value={documento.nome} onChange={e => alterar({ ...documento, nome: e.target.value })} /></label>
        <Selecao campo="culturaCodigo" rotulo="Cultura" valor={documento.culturaCodigo} onChange={valor => alterar({ ...documento, culturaCodigo: valor })} opcoes={{ "": "Selecione quando souber", ...Object.fromEntries(contexto.catalogos.culturas.dados.map(c => [c.codigo, rotuloCultura(c.codigo, c.nome)])) }} />
        <label>Início do Ciclo<input data-requisito-campo="periodo" type="date" value={documento.dataInicial} onChange={e => alterar({ ...documento, dataInicial: e.target.value })} /></label>
        <label>Fim do Ciclo<input type="date" value={documento.dataFinal} onChange={e => alterar({ ...documento, dataFinal: e.target.value })} /></label>
      </div></section><section className="mt-profile-part" aria-label="Área e produção"><h3>2. Área e produção</h3><p>Informe os números da mesma cultura e do período acima.</p>
        <div className="mt-form-grid"><CampoMedida positivo campo="area" rotulo="Área do Ciclo" medida={documento.area} onChange={area => alterar({ ...documento, area })} /></div>
        {inventario.revisao.modoTerritorial === "COM_TALHOES" && <AreasTerritoriais documento={documento} contexto={contexto} alterar={alterar} />}
        <Producao documento={documento} inventario={inventario} alterar={alterar} totalConfirmado={JSON.stringify(documento) === JSON.stringify(confirmado.documento) ? confirmado.producaoTotal : undefined} />
        <OcupacaoCiclo token={token} cicloId={inicial.id} documento={documento} inventario={inventario} alterar={alterar} /></section></>}
      {grupo === "PARAMETROS" && <><legend>Parâmetros ambientais</legend>
        <p>Confira um parâmetro por vez. Os demais valores e fontes continuam disponíveis para consulta.</p>
        <details className="mt-environment-navigation"><summary>Grupos ambientais <span>{indiceAmbiental + 1} de {gruposAmbientais.length} · {gruposAmbientais[indiceAmbiental].nome}</span></summary>
        <nav className="mt-environment-index" aria-label="Grupos ambientais">{gruposAmbientais.map((g, i) => {
          const pendencias = confirmado.pendencias.filter(p => localizarPendencia(p, confirmado).destino.secao.startsWith("PARAMETROS") && grupoAmbientalDoCampo(p.campo) === g.id).length;
          return <button key={g.id} aria-label={g.nome} aria-current={ambiental === g.id ? "step" : undefined} onClick={() => void fluxo.avancar(secaoAmbiental(g.id))}>
            <strong>{i + 1}. {g.nome}</strong><span>{resumoGrupoAmbiental(documento, g.id)}</span>
            {pendencias > 0 && <small>{pendencias} {pendencias === 1 ? "pendência no último salvamento" : "pendências no último salvamento"}</small>}</button>;
        })}</nav></details>
        <details className="mt-environment-reference"><summary>Referências da Revisão e dos Talhões</summary><p>Chuva, argila e carbono orgânico do solo usam as referências salvas em Escopo e contexto. Os dados destes grupos complementam essa referência para o Ciclo.</p>
          {onContexto && <button onClick={() => void irAoRequisito({ secao: "CONTEXTO", campo: "", etapaId: null, entradaId: null, talhaoId: null }, false)}>Consultar Escopo e contexto</button>}</details>
        <ContextoEditorParametros.Provider value={{ destino: foco, somenteLeitura,
          orientacao: orientacaoAmbiental(confirmado, consultaRequisitos.dados, documentoConfirmado, ambiental), onDestino: d => void irAoRequisito(d, false) }}>
        {!documentoConfirmado && <p role="status">As sugestões dos cálculos aguardam o salvamento. Confira os campos; resolva eventuais falhas ou conflitos antes de consultar a versão atual.</p>}
        {documentoConfirmado && consultaRequisitos.carregando && <p role="status">Consultando requisitos do documento salvo…</p>}
        {documentoConfirmado && consultaRequisitos.erro && <div role="alert"><p>Orientação indisponível. {consultaRequisitos.erro}</p><button onClick={consultaRequisitos.atualizar}>Tentar consultar requisitos novamente</button></div>}
        <div className="mt-environment-active" key={ambiental}>
          <h3 tabIndex={-1}>{gruposAmbientais[indiceAmbiental].nome}</h3>
          {!["EROSAO", "METAIS", "LUC"].includes(ambiental) && <ContextoAmbientalCicloForm grupo={ambiental} contexto={documento.contextoAmbiental ?? {}} alterar={contextoAmbiental => alterar({ ...documento, contextoAmbiental })}
            contextoCarbono={documento.contextoCarbono ?? {}} alterarCarbono={contextoCarbono => alterar({ ...documento, contextoCarbono })} />}
          {ambiental === "LUC" && <EditorParametros parametros={[{ id: "lucBrluc.taxa", rotulo: "Taxa anual de LUC", valor: valorParametro(documento.contextoCarbono?.lucBrluc?.taxa, "tCO₂/ha/ano"), fonte: documento.contextoCarbono?.lucBrluc?.fonteLuc || "Referência externa não informada",
            erro: erroMedidaParametro(documento.contextoCarbono?.lucBrluc?.taxa, documento.contextoCarbono?.lucBrluc?.fonteLuc, !!documento.contextoCarbono?.lucBrluc?.taxa && medidaPositiva(documento.contextoCarbono.lucBrluc.taxa)),
            editor: <ContextoCarbonoCicloForm grupo="LUC" contexto={documento.contextoCarbono ?? {}} alterar={contextoCarbono => alterar({ ...documento, contextoCarbono })} /> }]} />}
          {ambiental === "EROSAO" && <ErosaoCiclo documento={documento} inventario={inventario} alterar={alterar} />}
          {ambiental === "METAIS" && <MetaisCiclo documento={documento} contextoAmbiental={documento.contextoAmbiental} alterar={metais => alterar({ ...documento, metais })} />}
        </div></ContextoEditorParametros.Provider></>}
      {secao === "CONCLUSAO" && <><legend>Revisão do Ciclo</legend><RevisaoResumida documento={documento} inventario={inventario} onEditar={somenteLeitura ? undefined : editarRevisao} /></>}
      {secao === "RESIDUOS" && <><legend>Resíduos sólidos</legend><ResiduosCicloForm documento={documento} contexto={contexto} alterar={alterar} /></>}
      {secao === "QUEIMA" && <><legend>Queima de biomassa</legend><QueimaCicloForm documento={documento} inventario={inventario} alterar={alterar} /></>}
      {secao === "OPERACOES" && <><legend>Operações e combustíveis</legend><OperacoesCicloForm documento={documento} alterar={alterar} /></>}
      {secao.startsWith("ETAPA") && <><legend>Etapas agrícolas</legend><div className="mt-actions mt-stage-add"><Selecao campo="etapas" rotulo="Etapa a adicionar" valor={tipoEtapa} opcoes={etapasAgricolas} onChange={v => setTipoEtapa(v as TipoEtapa)} /><button ref={adicionarEtapaRef} onClick={adicionarEtapa}>Adicionar etapa</button></div>
        {!documento.etapas.length ? <p>Adicione apenas as etapas que deseja preencher neste Ciclo.</p> : <div className="mt-stages-layout"><nav aria-label="Etapas selecionadas">{documento.etapas.map((e, posicao) => <div className="mt-stage-nav" key={e.id}>
          <button aria-current={etapa?.id === e.id ? "step" : undefined} onClick={() => { setEtapaId(e.id); void navegar("ETAPA:" + e.id); }}>{posicao + 1}. {e.nome || etapasAgricolas[e.tipo]}</button>
          <div><button aria-label={`Mover etapa ${posicao + 1} para cima`} disabled={posicao === 0} onClick={() => alterar({ ...documento, etapas: mover(documento.etapas, e.id, -1) })}>↑</button><button aria-label={`Mover etapa ${posicao + 1} para baixo`} disabled={posicao === documento.etapas.length - 1} onClick={() => alterar({ ...documento, etapas: mover(documento.etapas, e.id, 1) })}>↓</button></div></div>)}</nav>
          {etapa && <section className="mt-stage-detail" data-etapa-id={etapa.id}><div className="mt-section-head"><h3>{etapasAgricolas[etapa.tipo]}</h3><ConfirmarRemocao rotulo="Remover etapa" confirmacao="Confirmar remoção da etapa" focoAposRemover={adicionarEtapaRef}
            descricao={`A etapa “${etapa.nome || etapasAgricolas[etapa.tipo]}” será retirada deste rascunho com ${quantidadeEntradas} ${quantidadeEntradas === 1 ? "entrada" : "entradas"}, incluindo os dados por Talhão. A remoção será salva automaticamente.`}
            onRemover={() => { alterar({ ...documento, etapas: documento.etapas.filter(e => e.id !== etapa.id) }); void navegar("ETAPAS"); }} /></div>
            <div className="mt-form-grid"><label>Nome da etapa<input maxLength={160} value={etapa.nome} onChange={e => atualizarEtapa({ ...etapa, nome: e.target.value })} /></label><Selecao campo="declaracao" rotulo="Situação da etapa" valor={etapa.declaracao} opcoes={declaracoes} onChange={v => atualizarEtapa({ ...etapa, declaracao: v as Declaracao })} /></div>
            {!somenteLeitura && <PhPersonalizado nome="pH específico da etapa" escopo="da etapa" solo={etapa.solo} iniciado={!!etapa.solo}
              referencia={resolverPh(contexto)} referencias={etapa.fonte.modo === "DISTRIBUIDA" ? contexto.talhoes.filter(t => documento.talhaoIds.includes(t.id)).map(t => ({ ...resolverPh(contexto, null, t.solo), nome: t.nome })) : undefined} alterar={solo => atualizarEtapa({ ...etapa, solo })} />}
            <EntradasDaEtapa key={etapa.id} etapa={etapa} documento={documento} inventario={inventario} alterar={atualizarEtapa} />
            <ResumoEtapa etapa={etapa} contexto={contexto} resumo={JSON.stringify(documento) === JSON.stringify(confirmado.documento) ? confirmado.overviewEtapas?.find(r => r.etapaId === etapa.id) : undefined} />
            <div className="mt-actions"><button onClick={() => void fluxo.copia.preparar()}>Copiar para outro Ciclo</button></div>
            {!!destinos.length && <div className="mt-stage-copy"><Selecao rotulo="Ciclo de destino" valor={destinoId} opcoes={{ "": "Selecione o destino", ...Object.fromEntries(destinos.map(c => [c.id, `Ciclo ${c.numero} · ${c.documento.nome || "Sem nome"}`])) }} onChange={setDestinoId} /><button disabled={!destinoId || copiando} onClick={() => void fluxo.copia.confirmar(etapa.id)}>Confirmar cópia</button></div>}
            {mensagemCopia && <p role="status">{mensagemCopia}</p>}
          </section>}</div>}</>}
    </fieldset>
    {retornoRevisao && secao !== "CONCLUSAO" && <div className="mt-actions mt-review-return"><button disabled={conclusaoPendente} onClick={() => void voltarRevisao()}>Salvar e voltar à revisão</button></div>}
    <div className="mt-cycle-navigation">{grupo === "PARAMETROS" ? <>
      <span>Grupo {indiceAmbiental + 1} de {gruposAmbientais.length}</span>
      <button className="mt-text" disabled={conclusaoPendente} onClick={() => void fluxo.avancar(indiceAmbiental > 0 ? secaoAmbiental(gruposAmbientais[indiceAmbiental - 1].id) : "ETAPAS")}>Anterior</button>
      <button disabled={conclusaoPendente} onClick={() => void fluxo.avancar(indiceAmbiental < gruposAmbientais.length - 1 ? secaoAmbiental(gruposAmbientais[indiceAmbiental + 1].id) : "CONCLUSAO")}>Deixar para depois</button>
      <button className="mt-primary" disabled={conclusaoPendente} onClick={() => void fluxo.avancar(indiceAmbiental < gruposAmbientais.length - 1 ? secaoAmbiental(gruposAmbientais[indiceAmbiental + 1].id) : "CONCLUSAO")}>{indiceAmbiental < gruposAmbientais.length - 1 ? "Salvar e continuar" : "Salvar e revisar Ciclo"}</button>
    </> : <>{passo > 0 && <button className="mt-text" onClick={() => void navegar(percurso[passo - 1].id)}>Voltar</button>}{passo < percurso.length - 1 && <button className="mt-primary" disabled={conclusaoPendente} onClick={() => void fluxo.avancar(percurso[passo + 1].id)}>Salvar e continuar</button>}</>}</div>
    <section className="mt-cycle-pending" data-pendente={confirmado.pendencias.length > 0 || !dadosSalvos} aria-label="Verificação do preenchimento">
      <details><summary>Pendências de preenchimento ({confirmado.pendencias.length})</summary>
        <p>Verificação do documento no último salvamento. Você pode salvar dados incompletos; corrija os itens abaixo antes de concluir o Ciclo.</p>
        {confirmado.pendencias.length ? <ul className="mt-validation-list">{confirmado.pendencias.map((p, i) => {
          const localizada = localizarPendencia(p, confirmado);
          return <li key={`${p.campo}-${i}`}><strong>{localizada.rotulo}</strong><p>{localizada.mensagem}</p>
            {!somenteLeitura && <button disabled={conclusaoPendente || !dadosSalvos} onClick={() => void irAoRequisito(localizada.destino, false)}>Corrigir {localizada.rotulo}</button>}</li>;
        })}</ul> : <p>Nenhuma pendência de preenchimento no documento salvo.</p>}
      </details>
      {!dadosSalvos && <p role="status">Há alterações ainda não confirmadas. Aguarde o salvamento para conferir as pendências atualizadas.</p>}
      <p>Esta contagem não inclui todos os requisitos dos cálculos. Mesmo sem pendências de preenchimento, alguns resultados podem continuar pendentes.</p>
      <button disabled={conclusaoPendente} onClick={() => setConsultaAberta(true)}>Consultar requisitos dos cálculos</button>
    </section>
    {!somenteLeitura && <ConclusaoCiclo controle={fluxo.conclusao} onCorrigir={destino => { void irAoRequisito(destino, false); }}
      requisitos={fluxo.conclusao.ciclo && <ResumoRequisitosCiclo ciclo={fluxo.conclusao.ciclo} contexto={contexto} consulta={consultaRequisitos} confirmado={documentoConfirmado}
        somenteLeitura={somenteLeitura} ocupado={fluxo.conclusao.ocupado} naConfirmacao revisaoVersao={fluxo.conclusao.revisaoVersao}
        onDestino={destino => { fluxo.conclusao.acionador.current = null; fluxo.conclusao.fechar(); completarRequisito(destino); }}
        onConsulta={() => { fluxo.conclusao.acionador.current = null; fluxo.conclusao.fechar(); setConsultaAberta(true); }} />} />}
    </div></div>
  </section>;
}

function Selecao({ rotulo, valor, opcoes, onChange, rotuloVisivel, campo }: { campo?: string; rotulo: string; valor: string; opcoes: Record<string, string>; onChange: (v: string) => void; rotuloVisivel?: string }) {
  const id = useRef(crypto.randomUUID());
  return <label><span id={id.current}>{rotuloVisivel ?? rotulo}</span><select data-requisito-campo={campo} aria-label={rotuloVisivel ? rotulo : undefined} aria-labelledby={rotuloVisivel ? undefined : id.current} value={valor} onChange={e => onChange(e.target.value)}>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}</select></label>;
}
function unidadeHumana(unidade: string) {
  return (({ fracao: "fração", razao: "razão" } as Record<string, string>)[unidade] || unidade)
    .replace(/CO2/g, "CO₂").replace(/NO3/g, "NO₃").replace(/N2O/g, "N₂O");
}
function CampoMedida({ rotulo, medida, onChange, unidadesPermitidas, unidadeCompacta, campo, positivo = false, maximo, pendente, descricaoId }: { campo?: string; rotulo: string; medida: Medida; onChange: (v: Medida) => void; unidadesPermitidas?: string[]; unidadeCompacta?: boolean; positivo?: boolean; maximo?: number; pendente?: boolean; descricaoId?: string }) {
  return <div className="mt-measure"><CampoDecimal nome={rotulo} campo={campo} valor={medida.valor} escala={medida.escala}
    positivo={positivo} maximo={maximo} pendente={pendente} descricaoId={descricaoId} unidade={unidadeHumana(medida.unidade)} alterar={valor => onChange({ ...medida, valor })} />
    {unidadesPermitidas ? <Selecao campo={campo?.endsWith(".valor") ? campo.replace(/\.valor$/, ".unidade") : campo ? `${campo}.unidade` : undefined} rotulo={`Unidade de ${rotulo.toLocaleLowerCase()}`} rotuloVisivel={unidadeCompacta ? "Unidade" : undefined} valor={medida.unidade} opcoes={Object.fromEntries(unidadesPermitidas.map(u => [u, unidadeHumana(u)]))} onChange={unidade => onChange({ ...medida, unidade })} /> : <span>{unidadeHumana(medida.unidade)}</span>}
    </div>;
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
  const fonteId = useId();
  const faltaFonte = !!medida.valor && (definicao.campo !== "fracaoMateriaSecaManual" || medidaPositiva(medida)) && !fonte.trim();
  function alterarMedida(proximo: Medida) {
    alterar({ ...contexto, [definicao.campo]: proximo });
  }
  return <div className="mt-cycle-context-field">
    <CampoMedida campo={definicao.campo} rotulo={`${definicao.rotulo} (${unidadeHumana(medida.unidade)})`} medida={medida} unidadeCompacta unidadesPermitidas={definicao.unidades.length > 1 ? definicao.unidades : undefined}
      pendente={!!contexto[definicao.campo]} maximo={medida.unidade === "%" ? 100 : medida.unidade === "fracao" ? 1 : undefined}
      onChange={alterarMedida} />
    {definicao.ajuda && <small>{definicao.ajuda}</small>}
    <label>{definicao.fonteRotulo}<input data-requisito-campo={`origens.${definicao.campo}`} maxLength={400} required={!!medida.valor && (definicao.campo !== "fracaoMateriaSecaManual" || medidaPositiva(medida))} aria-invalid={faltaFonte || undefined} aria-describedby={faltaFonte ? fonteId : undefined} value={fonte}
      onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), [definicao.campo]: e.target.value } })} /></label>
    {faltaFonte && <small className="mt-field-error" id={fonteId}>Informe {definicao.fonteRotulo.toLocaleLowerCase()}.</small>}
  </div>;
}

const tiposSoloOrganico: Record<string, string> = { "": "Não informar solo orgânico", SELECT: "Sem solo orgânico selecionado", GRASSLAND: "Pastagem", PEATLANDS_MANAGED_FOR_EXTRACTION: "Turfeira manejada para extração" };
const tiposResiduoQueimado: Record<string, string> = { "": "Não informar resíduo", WHEAT_RESIDUES: "Resíduos de trigo", MAIZE_RESIDUES: "Resíduos de milho", RICE_RESIDUES: "Resíduos de arroz", SUGARCANE: "Cana-de-açúcar", OTHER_CROPS: "Outras culturas" };
function CampoContextoTexto({ contexto, campo, rotulo, opcoes, alterar }: { contexto: ContextoAmbientalCiclo; campo: "tipoSoloOrganico" | "tipoResiduoQueimado"; rotulo: string; opcoes: Record<string, string>; alterar: (proximo: ContextoAmbientalCiclo) => void }) {
  const valor = contexto[campo] ?? "", fonte = contexto.origens?.[campo] ?? "";
  return <div className="mt-cycle-context-field">
    <Selecao campo={campo} rotulo={rotulo} valor={valor} opcoes={opcoes} onChange={proximo => { const origens = { ...(contexto.origens ?? {}) }; if (!proximo) delete origens[campo]; alterar({ ...contexto, [campo]: proximo || undefined, origens }); }} />
    <label>Fonte do {rotulo.toLocaleLowerCase()}<input data-requisito-campo={`origens.${campo}`} maxLength={400} required={!!valor && !(campo === "tipoSoloOrganico" && valor === "SELECT")} value={fonte}
      onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), [campo]: e.target.value } })} /></label>
  </div>;
}

/** Formulário dos dados que pertencem ao Ciclo; chuva, argila e Corg seguem a Revisão/Talhão. */
export function ContextoAmbientalCicloForm({ contexto, alterar, contextoCarbono, alterarCarbono, grupo }: { grupo?: GrupoAmbiental; contexto: ContextoAmbientalCiclo; alterar: (proximo: ContextoAmbientalCiclo) => void;
  contextoCarbono?: ContextoCarbonoCiclo; alterarCarbono?: (proximo: ContextoCarbonoCiclo) => void }) {
  if (grupo) {
    const parametros: Parametro[] = definicoesMedidaContexto.filter(d => d.campo !== "areaQueimadaHa" && grupoAmbientalDoCampo(d.campo) === grupo).map(d => ({
      id: d.campo, rotulo: d.rotulo, valor: valorParametro(contexto[d.campo], unidadeHumana(d.unidade)), fonte: contexto.origens?.[d.campo] || "Fonte não informada",
      erro: erroMedidaParametro(contexto[d.campo], contexto.origens?.[d.campo], d.campo !== "fracaoMateriaSecaManual" || !!contexto[d.campo]?.valor && medidaPositiva(contexto[d.campo]!), contexto[d.campo]?.unidade === "%" ? 100 : d.unidade === "fracao" ? 1 : undefined),
      editor: <CampoContextoMedida contexto={contexto} definicao={d} alterar={alterar} />,
    }));
    if (grupo === "PRODUCAO") {
      parametros.unshift({ id: "baseProducao", rotulo: "Base da produção", valor: contexto.baseProducao === "MASSA_FRESCA" ? "Massa fresca colhida" : "Massa fresca não declarada", fonte: contexto.origens?.baseProducao || "Fonte não informada",
        erro: contexto.baseProducao === "MASSA_FRESCA" && !contexto.origens?.baseProducao?.trim() ? "Informe a fonte da base de produção." : "",
        editor: <><label className="mt-check"><input data-requisito-campo="baseProducao" type="checkbox" checked={contexto.baseProducao === "MASSA_FRESCA"}
          onChange={e => { const origens = { ...(contexto.origens ?? {}) }; if (e.target.checked) alterar({ ...contexto, baseProducao: "MASSA_FRESCA" }); else { delete origens.baseProducao; alterar({ ...contexto, baseProducao: undefined, origens }); } }} />A produção informada corresponde à massa fresca colhida</label>
          {contexto.baseProducao === "MASSA_FRESCA" && <label>Fonte da base de produção<input data-requisito-campo="origens.baseProducao" maxLength={400} required value={contexto.origens?.baseProducao ?? ""} onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), baseProducao: e.target.value } })} /></label>}</> });
      if (contextoCarbono && alterarCarbono) parametros.push({ id: "fracaoCarbonoMateriaSeca", rotulo: "Fração manual de carbono da matéria seca", valor: valorParametro(contextoCarbono.fracaoCarbonoMateriaSeca, "fração"), fonte: contextoCarbono.fonteFracaoCarbono || (contextoCarbono.fracaoCarbonoMateriaSeca ? "Fonte não informada" : "Padrão do cálculo quando não houver ajuste manual"),
        erro: erroMedidaParametro(contextoCarbono.fracaoCarbonoMateriaSeca, contextoCarbono.fonteFracaoCarbono, !!contextoCarbono.fracaoCarbonoMateriaSeca && medidaPositiva(contextoCarbono.fracaoCarbonoMateriaSeca), contextoCarbono.fracaoCarbonoMateriaSeca?.unidade === "%" ? 100 : 1),
        editor: <ContextoCarbonoCicloForm grupo="PRODUCAO" contexto={contextoCarbono} alterar={alterarCarbono} /> });
    }
    if (grupo === "SOLO") parametros.push({ id: "tipoSoloOrganico", rotulo: "Tipo de solo orgânico", valor: tiposSoloOrganico[contexto.tipoSoloOrganico || ""], fonte: contexto.origens?.tipoSoloOrganico || "Fonte não informada",
      erro: contexto.tipoSoloOrganico && contexto.tipoSoloOrganico !== "SELECT" && !contexto.origens?.tipoSoloOrganico?.trim() ? "Informe a fonte do tipo de solo orgânico." : "",
      editor: <CampoContextoTexto contexto={contexto} campo="tipoSoloOrganico" rotulo="Tipo de solo orgânico" opcoes={tiposSoloOrganico} alterar={alterar} /> });
    return <EditorParametros parametros={parametros} />;
  }
  return <section className="mt-cycle-context" aria-label="Dados ambientais do Ciclo">
    {!grupo && <h3>Dados ambientais do Ciclo</h3>}
    <p>Informe as medidas deste grupo com suas fontes. Campos vazios continuam pendentes quando exigidos pelo cálculo.</p>
    {(!grupo || grupo === "PRODUCAO") && <><label className="mt-check"><input data-requisito-campo="baseProducao" type="checkbox" checked={contexto.baseProducao === "MASSA_FRESCA"}
      onChange={e => { const origens = { ...(contexto.origens ?? {}) }; if (e.target.checked) alterar({ ...contexto, baseProducao: "MASSA_FRESCA" }); else { delete origens.baseProducao; alterar({ ...contexto, baseProducao: undefined, origens }); } }} />A produção informada corresponde à massa fresca colhida</label>
    {contexto.baseProducao === "MASSA_FRESCA" && <label>Fonte da base de produção<input data-requisito-campo="origens.baseProducao" maxLength={400} required value={contexto.origens?.baseProducao ?? ""}
      onChange={e => alterar({ ...contexto, origens: { ...(contexto.origens ?? {}), baseProducao: e.target.value } })} /></label>}</>}
    <div className="mt-form-grid">
      {definicoesMedidaContexto.filter(d => d.campo !== "areaQueimadaHa" && (!grupo || grupoAmbientalDoCampo(d.campo) === grupo)).map(definicao => <CampoContextoMedida key={definicao.campo} contexto={contexto} definicao={definicao} alterar={alterar} />)}
      {(!grupo || grupo === "SOLO") && <CampoContextoTexto contexto={contexto} campo="tipoSoloOrganico" rotulo="Tipo de solo orgânico" opcoes={tiposSoloOrganico} alterar={alterar} />}
    </div>
    {(!grupo || grupo === "PRODUCAO") && contextoCarbono && alterarCarbono && <ContextoCarbonoCicloForm grupo={grupo} contexto={contextoCarbono} alterar={alterarCarbono} />}
  </section>;
}

function CampoTextoCarbono({ campo, rotulo, valor, obrigatorio, maxLength = 400, onChange }: { campo?: string; rotulo: string; valor?: string; obrigatorio?: boolean; maxLength?: number; onChange: (valor: string) => void }) {
  return <label>{rotulo}<input data-requisito-campo={campo} maxLength={maxLength} required={obrigatorio} value={valor ?? ""} onChange={e => onChange(e.target.value)} /></label>;
}

function medidaPositiva(medida: Medida) {
  const valor = Number(medida.valor.replace(",", "."));
  return Number.isFinite(valor) && valor > 0;
}

function atualizarLucBrluc(contexto: ContextoCarbonoCiclo, alterar: (proximo: ContextoCarbonoCiclo) => void, campo: keyof LucBrlucCiclo, valor: string | Medida | undefined) {
  const luc = { ...(contexto.lucBrluc ?? {}), [campo]: valor };
  if (!luc.taxa && !luc.fonteLuc && !luc.periodoBrluc && !luc.produtoAgricola && !luc.geografiaBrluc) {
    const semLuc = { ...contexto }; delete semLuc.lucBrluc; alterar(semLuc); return;
  }
  alterar({ ...contexto, lucBrluc: luc });
}

/** Dados de Carbono que pertencem ao Ciclo e não ao contexto congelado da Revisão/Talhão. */
export function ContextoCarbonoCicloForm({ contexto, alterar, grupo }: { grupo?: GrupoAmbiental; contexto: ContextoCarbonoCiclo; alterar: (proximo: ContextoCarbonoCiclo) => void }) {
  const fracao = contexto.fracaoCarbonoMateriaSeca ?? medidaVazia("fracao");
  const taxa = contexto.lucBrluc?.taxa ?? medidaVazia("tCO2/ha/ano");
  const lucPositivo = medidaPositiva(taxa);
  return <section className="mt-cycle-carbon" aria-label="Dados de Carbono do Ciclo">
    {grupo !== "LUC" && <>{!grupo && <h3>Carbono do Ciclo</h3>}
    <p>A remoção usa a produção fresca do Ciclo. Matéria seca manual positiva exige fonte; quando ausente ou zero, usa a referência disponível da cultura. Carbono manual positivo exige fonte; quando ausente ou zero, usa a fração 0,475 do método. Os valores preenchidos permanecem salvos.</p>
    <div className="mt-form-grid">
      <div className="mt-cycle-context-field"><CampoMedida campo="fracaoCarbonoMateriaSeca" rotulo={`Fração manual de carbono da matéria seca (${unidadeHumana(fracao.unidade)})`} medida={fracao} unidadeCompacta unidadesPermitidas={["fracao", "%"]}
        pendente={!!contexto.fracaoCarbonoMateriaSeca} maximo={fracao.unidade === "%" ? 100 : 1}
        onChange={proximo => alterar({ ...contexto, fracaoCarbonoMateriaSeca: proximo })} />
        <CampoTextoCarbono campo="fonteFracaoCarbono" rotulo="Fonte da fração manual de carbono" obrigatorio={medidaPositiva(fracao)} valor={contexto.fonteFracaoCarbono}
          onChange={fonteFracaoCarbono => alterar({ ...contexto, fonteFracaoCarbono })} />
      </div>
    </div></>}
    {grupo !== "PRODUCAO" && <section aria-label="Mudança de uso da terra"><h4>Mudança de uso da terra · BRLUC</h4>
      <p>Informe a taxa externa anual e, se positiva, sua fonte, período, produto e geografia. A taxa não é estimada pela região nem repartida pelos dias do Ciclo. Zero é válido; deixar a taxa vazia mantém o cálculo pendente e não equivale a zero.</p>
      <div className="mt-form-grid">
        <div className="mt-cycle-context-field"><CampoMedida campo="lucBrluc.taxa" rotulo="Taxa anual de LUC (tCO₂/ha/ano)" medida={taxa}
          pendente={!!contexto.lucBrluc?.taxa} onChange={proximo => atualizarLucBrluc(contexto, alterar, "taxa", proximo)} /></div>
        <CampoTextoCarbono campo="lucBrluc.fonteLuc" rotulo="Fonte da taxa anual de LUC" maxLength={240} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.fonteLuc}
          onChange={fonteLuc => atualizarLucBrluc(contexto, alterar, "fonteLuc", fonteLuc)} />
        <CampoTextoCarbono campo="lucBrluc.periodoBrluc" rotulo="Período de referência BRLUC" maxLength={120} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.periodoBrluc}
          onChange={periodoBrluc => atualizarLucBrluc(contexto, alterar, "periodoBrluc", periodoBrluc)} />
        <CampoTextoCarbono campo="lucBrluc.produtoAgricola" rotulo="Produto agrícola da referência LUC" maxLength={160} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.produtoAgricola}
          onChange={produtoAgricola => atualizarLucBrluc(contexto, alterar, "produtoAgricola", produtoAgricola)} />
        <CampoTextoCarbono campo="lucBrluc.geografiaBrluc" rotulo="Geografia da referência BRLUC" maxLength={240} obrigatorio={lucPositivo} valor={contexto.lucBrluc?.geografiaBrluc}
          onChange={geografiaBrluc => atualizarLucBrluc(contexto, alterar, "geografiaBrluc", geografiaBrluc)} />
      </div>
    </section>}
  </section>;
}
function Producao({ documento, inventario, alterar, totalConfirmado }: { documento: DocumentoAgricola; inventario: Inventario; alterar: (d: DocumentoAgricola) => void; totalConfirmado?: Medida }) {
  const ajudaId = useId();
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
  return <><h4>{modo === "CONSOLIDADA" ? "Produção total colhida no Ciclo" : "Produção total colhida por Talhão"}</h4>
    <p id={ajudaId}>{modo === "CONSOLIDADA" ? "Informe o total colhido em toda a área deste Ciclo, em kg ou t." : "Em cada Talhão, informe o total colhido na área ocupada por este Ciclo, em kg ou t."} Produtividade é a produção por hectare (kg/ha ou t/ha). Se você tem a produtividade, multiplique pela área correspondente antes de preencher.</p>
    <p>Exemplo: 7.000 kg/ha × 10 ha = 70.000 kg = 70 t. Digite 70000 e selecione kg, ou 70 e selecione t. Trocar a unidade não converte o número digitado.</p>
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <Selecao rotulo="Fonte da produção" valor={modo} opcoes={{ CONSOLIDADA: "Valor consolidado do Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} onChange={v => { if (v !== modo) setTroca(v as ModoFonte); }} />}
    {modo === "CONSOLIDADA" ? <div className="mt-form-grid"><CampoMedida positivo campo="producao" rotulo="Produção colhida" descricaoId={ajudaId} medida={documento.producao} onChange={producao => alterar({ ...documento, producao })} unidadesPermitidas={["t", "kg"]} unidadeCompacta /></div>
      : <section aria-label="Produção por Talhão" data-requisito-campo="producao" tabIndex={-1}><p>O total soma a produção informada em cada Talhão. Declare também onde não houve colheita.</p>
        {!documento.talhaoIds.length && <p>Selecione os Talhões no Perfil produtivo.</p>}
        <div className="mt-form-grid">{ids.map(id => {
          const nome = inventario.revisao.contexto.talhoes.find(t => t.id === id)?.nome ?? "Talhão fora do contexto";
          const parcela = parcelas.find(p => p.talhaoId === id) ?? vazia(id);
          return <section className="mt-area-parcel" data-talhao-id={id} key={id}><h3>{nome}</h3><Selecao campo="declaracaoProducao" rotulo={`Situação da produção em ${nome}`} valor={parcela.declaracao} opcoes={declaracoes} onChange={v => atualizar({ ...parcela, declaracao: v as Declaracao })} />
            {!documento.talhaoIds.includes(id) && <p>Fora dos participantes. Reselecione o Talhão ou remova seus dados no Perfil produtivo.</p>}
            {(parcela.declaracao === "INFORMADO" || parcela.quantidade.valor !== "") && <CampoMedida positivo campo="producao" rotulo={`Produção em ${nome}`} descricaoId={ajudaId} medida={parcela.quantidade} unidadesPermitidas={["t", "kg"]} onChange={quantidade => atualizar({ ...parcela, quantidade })} />}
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
  return <section data-requisito-campo="areasTalhoes" tabIndex={-1} className="mt-area-distribution"><h3>Talhões participantes</h3>
    <p>Distribua a área do Ciclo nos recortes ocupados. A soma deve coincidir exatamente com a área informada acima.</p>
    <div className="mt-form-grid">{talhoes.map(t => <div data-talhao-id={t.id} key={t.id} className="mt-area-parcel">
      <div className="mt-territory-options"><label><input type="checkbox" disabled={!contexto.talhoes.some(atual => atual.id === t.id)} checked={documento.talhaoIds.includes(t.id)} onChange={e => selecionar(t.id, e.target.checked)} />{t.nome}</label></div>
      {t.area && <small>Área disponível: {t.area.replace(".", ",")} ha</small>}
      {!documento.talhaoIds.includes(t.id) && idsComDados.includes(t.id) && <><p>Fora dos participantes. Os dados permanecem salvos até sua remoção explícita.</p><button onClick={() => setRemover(t.id)}>Remover dados de {t.nome}</button></>}
      {(documento.talhaoIds.includes(t.id) || parcelas.some(p => p.talhaoId === t.id)) && <CampoMedida positivo campo="areaTalhao" rotulo={`Área do Ciclo em ${t.nome}`} medida={parcelas.find(p => p.talhaoId === t.id)?.area ?? { valor: "", unidade: "ha", escala: 6 }}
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
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <Selecao campo="fonte.modo" rotulo="Fonte territorial" valor={etapa.fonte.modo} opcoes={{ CONSOLIDADA: "Valor consolidado do Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} onChange={v => { if (v !== etapa.fonte.modo) setTroca(v as ModoFonte); }} />}
    {etapa.fonte.modo === "CONSOLIDADA" ? <ListaEntradas entradas={etapa.entradas} contexto={contexto} alterar={entradas => alterar({ ...etapa, entradas })} />
      : <><p>Preencha as aplicações de cada Talhão ou declare Não ocorreu.</p>{!documento.talhaoIds.length && <p>Selecione os Talhões no Perfil produtivo.</p>}
        {ids.map(id => {
          const nome = contexto.talhoes.find(t => t.id === id)?.nome ?? "Talhão fora do contexto";
          const recorte = etapa.recortes?.find(r => r.talhaoId === id) ?? vazio(id);
          return <section data-talhao-id={id} className="mt-stage-parcel" aria-label={`Recorte ${nome}`} key={id}><h3>{nome}</h3>
            {!documento.talhaoIds.includes(id) && <p>Fora dos participantes. Reselecione o Talhão ou remova seus dados no Perfil produtivo.</p>}
            <Selecao campo="declaracao" rotulo="Situação do recorte" valor={recorte.declaracao} opcoes={declaracoes} onChange={v => atualizar({ ...recorte, declaracao: v as Declaracao })} />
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
  const adicionarRef = useRef<HTMLButtonElement>(null);
  return <>{entradas.map((entrada, posicao) => <Entrada key={entrada.id} item={entrada} contexto={contexto} posicao={posicao} total={entradas.length}
    onChange={item => alterar(entradas.map(e => e.id === item.id ? item : e))} onRemover={() => alterar(entradas.filter(e => e.id !== entrada.id))} onMover={direcao => alterar(mover(entradas, entrada.id, direcao))} focoAposRemover={adicionarRef} />)}
    <div className="mt-actions"><button ref={adicionarRef} onClick={() => alterar([...entradas, { id: crypto.randomUUID(), produto: "", tipo: "MATERIAL", quantidade: { valor: "", unidade: "kg/ha", escala: 6 }, declaracao: "INFORMADO" }])}>Adicionar entrada</button></div>
  </>;
}
function ResumoEtapa({ resumo, contexto, etapa }: { resumo?: OverviewEtapa; contexto: Inventario["revisao"]["contexto"]; etapa: EtapaAgricola }) {
  const entradas = [...etapa.entradas, ...(etapa.recortes?.flatMap(r => r.entradas) ?? [])];
  function produto(nome: string) {
    const entrada = entradas.find(e => e.produto === nome);
    return entrada ? rotuloProdutoEntrada(entrada) : nome;
  }
  const regras = { PONDERACAO_POR_MASSA: "Ponderação pela massa aplicada", PONDERACAO_POR_VOLUME: "Ponderação pelo volume aplicado", PRESERVADO_POR_ENTRADA: "Valores preservados por entrada; cada recorte usa seu próprio fator" };
  return <section className="mt-stage-overview" aria-label="Resumo derivado da etapa"><details><summary>Resumo da etapa · produtos, totais e fontes</summary>
    {!resumo ? <p>Aguardando o salvamento dos campos atuais.</p> : resumo.situacao === "PENDENTE" ? <p>Confira as pendências da etapa e das áreas para consultar o resumo.</p> : <>
      <p>{resumo.produtos.situacao === "VARIA_POR_TALHAO" ? "Varia por Talhão" : resumo.produtos.situacao === "NAO_OCORREU" ? "Não ocorreu" : resumo.produtos.situacao === "NAO_INFORMADO" ? "Produto comercial não informado" : "Produtos informados"}{resumo.produtos.valores.length > 0 ? ` · ${resumo.produtos.valores.map(produto).join(", ")}` : ""}</p>
      <dl>{resumo.quantidades.map((q, i) => <div key={`${q.tipo}-${q.medida.unidade}-${i}`}><dt>{tiposEntrada[q.tipo]}</dt><dd>{q.medida.valor.replace(".", ",")} {q.medida.unidade}</dd>
        <dd><small>{q.regra === "PONDERACAO_POR_AREA" ? "Ponderação pela área do Ciclo" : "Soma das quantidades informadas"}</small></dd></div>)}</dl>
      {!!resumo.campos?.length && <dl>{resumo.campos.map(c => <div key={c.codigo}><dt>{c.rotulo}</dt>
        <dd>{c.situacao === "PENDENTE" ? "Confira os dados de composição para completar este resumo." : c.situacao === "SEM_BASE" ? "Sem quantidade aplicada para ponderar." : c.situacao === "VARIA_POR_TALHAO" ? "Varia por Talhão" : c.valor !== null ? `${c.valor.replace(".", ",")} ${c.unidade}` : "Valores informados por entrada"}</dd>
        <dd><small>{regras[c.regra]}</small><details><summary>Valores e fontes considerados</summary><ul>{c.origens.map(o => <li key={o.entradaId}>
          {o.talhaoId ? contexto.talhoes.find(t => t.id === o.talhaoId)?.nome ?? "Talhão fora do contexto" : "Ciclo consolidado"} · {produto(o.produto)}: {o.valor === null ? "Ainda não informado" : c.codigo === "GRUPO_ANIMAL" ? nomesGruposAnimais[o.valor] ?? o.valor : `${o.valor.replace(".", ",")} ${c.unidade}`} · {o.fonte || "Fonte pendente"}
        </li>)}</ul></details></dd>
      </div>)}</dl>}
      <p>Os resumos descrevem o preenchimento. O cálculo utiliza as aplicações e os fatores próprios de cada recorte.</p>
    </>}
  </details></section>;
}
function Entrada({ item, contexto, posicao, total, onChange, onRemover, onMover, focoAposRemover }: { item: EntradaAgricola; contexto: Inventario["revisao"]["contexto"]; posicao: number; total: number; onChange: (item: EntradaAgricola) => void; onRemover: () => void; onMover: (d: number) => void; focoAposRemover: React.RefObject<HTMLElement> }) {
  const [aberta, setAberta] = useState(!item.produto || !item.quantidade.valor || item.declaracao === "AUSENTE");
  const campos = useRef<HTMLDivElement>(null);
  return <section data-entrada-id={item.id} className="mt-entry" aria-label={`Entrada ${posicao + 1}`}><details open={aberta} onToggle={e => setAberta(e.currentTarget.open)}>
    <summary><strong>Entrada {posicao + 1} · {rotuloProdutoEntrada(item) || "Escolher produto"}</strong><span>{item.quantidade.valor ? `${item.quantidade.valor.replace(".", ",")} ${unidadeHumana(item.quantidade.unidade)}` : "Quantidade pendente"} · {declaracoes[item.declaracao]}</span><small>{aberta ? "Recolher aplicação" : "Ver ou editar aplicação"}</small></summary>
    <div className="mt-entry-fields" ref={campos}><ProdutoDaEntrada item={item} contexto={contexto} alterar={onChange}
      focoQuantidade={() => campos.current?.querySelector<HTMLInputElement>('[data-requisito-campo="quantidade.valor"]') ?? null} />
    <div className="mt-form-grid">
      <CampoMedida campo="quantidade.valor" rotulo="Quantidade" medida={item.quantidade} unidadesPermitidas={[...new Set([item.quantidade.unidade, ...unidadesAplicacao(item.tipo)])]} onChange={quantidade => onChange({ ...item, quantidade })} /><Selecao campo="declaracao" rotulo="Situação da entrada" valor={item.declaracao} opcoes={declaracoes} onChange={declaracao => onChange({ ...item, declaracao: declaracao as Declaracao })} /></div>
    <AplicacaoAgricola produtoSelecionado item={item} contexto={contexto} alterar={onChange} /><TeoresMetaisAplicacao item={item} alterar={onChange} /><PestLciEntrada item={item} alterar={onChange} />
    <div className="mt-actions mt-entry-actions"><button aria-label={`Mover entrada ${posicao + 1} para cima`} disabled={posicao === 0} onClick={() => onMover(-1)}>Mover para cima</button><button aria-label={`Mover entrada ${posicao + 1} para baixo`} disabled={posicao === total - 1} onClick={() => onMover(1)}>Mover para baixo</button><ConfirmarRemocao rotulo="Remover entrada" confirmacao="Confirmar remoção da entrada" focoAposRemover={focoAposRemover} descricao={`A entrada ${posicao + 1} “${rotuloProdutoEntrada(item) || "Produto não informado"}” e seus dados serão retirados deste rascunho. A remoção será salva automaticamente.`} onRemover={onRemover} /></div>
    </div></details></section>;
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
    return medida || fonte ? [`${definicao.rotulo}: ${medida?.valor?.replace(".", ",") || "Número pendente"} ${unidadeHumana(medida?.unidade || definicao.unidade)} · ${fonte || "Fonte pendente"}`] : [];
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
  const carbonoResumo = carbono?.fracaoCarbonoMateriaSeca || carbono?.fonteFracaoCarbono
    ? [`Fração manual de carbono da matéria seca: ${carbono.fracaoCarbonoMateriaSeca?.valor?.replace(".", ",") || "Número pendente"} ${unidadeHumana(carbono.fracaoCarbonoMateriaSeca?.unidade || "fracao")} · ${carbono.fonteFracaoCarbono || (carbono.fracaoCarbonoMateriaSeca?.valor && Number(carbono.fracaoCarbonoMateriaSeca.valor) === 0 ? "Zero utiliza a fração padrão" : "Fonte pendente")}`] : [];
  const luc = carbono?.lucBrluc;
  const lucResumo = luc
    ? [`Taxa anual de LUC: ${luc.taxa?.valor?.replace(".", ",") || "Número pendente"} ${unidadeHumana(luc.taxa?.unidade || "tCO2/ha/ano")} · ${luc.taxa?.valor && Number(luc.taxa.valor) === 0 ? "Zero informado explicitamente; metadados opcionais" : [luc.fonteLuc || "Fonte pendente", luc.periodoBrluc || "Período pendente", luc.produtoAgricola || "Produto pendente", luc.geografiaBrluc || "Geografia pendente"].join(" · ")}`] : [];
  return [...baseProducao, ...medidas, ...textos, ...carbonoResumo, ...lucResumo];
}
function RevisaoResumida({ documento, inventario, onEditar }: { documento: DocumentoAgricola; inventario: Inventario; onEditar?: (destino: DestinoRequisito, chave: string) => void }) {
  function editar(chave: string, rotulo: string, secao: string, campo = "", etapaId: string | null = null, entradaId: string | null = null, talhaoId: string | null = null) {
    return onEditar && <button data-revisao-editar={chave} onClick={() => onEditar({ secao, campo, etapaId, entradaId, talhaoId }, chave)}>{rotulo}</button>;
  }
  const cultura = inventario.revisao.contexto.catalogos.culturas.dados.find(c => c.codigo === documento.culturaCodigo);
  return <section className="mt-review-summary" aria-label="Dados deste Ciclo">
    <section><div className="mt-review-row"><div><h3>Perfil produtivo</h3><p>{rotuloCultura(documento.culturaCodigo, cultura?.nome || documento.culturaCodigo) || "Cultura pendente"} · {documento.dataInicial ? dataCivil(documento.dataInicial) : "Início pendente"} a {documento.dataFinal ? dataCivil(documento.dataFinal) : "Fim pendente"}</p>
      <p>{documento.area.valor || "Área pendente"} {documento.area.unidade} · {documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Produção distribuída nos Talhões" : `Produção total: ${documento.producao.valor || "pendente"} ${documento.producao.unidade}`}</p></div>{editar("producao", "Editar produção", "CULTURA", "producao")}</div></section>
    <section><div className="mt-review-row"><h3>Etapas e aplicações</h3>{editar("etapas", "Editar etapas", "ETAPAS", "etapas")}</div>
      {!documento.etapas.length && <p>Nenhuma etapa informada.</p>}
      {documento.etapas.map(etapa => <section key={etapa.id} className="mt-review-stage"><div className="mt-review-row"><h4>{etapa.nome || etapasAgricolas[etapa.tipo]} · {declaracoes[etapa.declaracao]}</h4>{editar(etapa.id, "Editar esta etapa", `ETAPA:${etapa.id}`, "declaracao", etapa.id)}</div>
        {etapa.recortes?.map(recorte => <p key={recorte.talhaoId}>{inventario.revisao.contexto.talhoes.find(t => t.id === recorte.talhaoId)?.nome || "Talhão fora do contexto"} · {declaracoes[recorte.declaracao]}</p>)}
        {[{ talhaoId: null, entradas: etapa.entradas }, ...(etapa.recortes ?? [])].flatMap(recorte => recorte.entradas.map(entrada => <div className="mt-review-application" key={entrada.id}>
          <div className="mt-review-row"><p><strong>{rotuloProdutoEntrada(entrada) || "Produto pendente"}</strong> · {entrada.quantidade.valor || "Quantidade pendente"} {unidadeHumana(entrada.quantidade.unidade)} · {declaracoes[entrada.declaracao]}{recorte.talhaoId ? ` · ${inventario.revisao.contexto.talhoes.find(t => t.id === recorte.talhaoId)?.nome || "Talhão fora do contexto"}` : ""}</p>
            {editar(entrada.id, "Editar esta aplicação", `ETAPA:${etapa.id}`, "quantidade.valor", etapa.id, entrada.id, recorte.talhaoId)}</div>
          <details><summary>Composição e fontes da aplicação</summary><ResumoEntradas entradas={[entrada]} /></details>
        </div>))}
      </section>)}
    </section>
    {([
      ["OPERACOES", "Operações e combustíveis", "Editar operações", documento.operacoes ? documento.operacoes.modo === "RESUMIDO" ? "Modo resumido · conferir consumo e fonte" : `${documento.operacoes.operacoes.length} operações registradas` : "Nenhuma operação informada", !!documento.operacoes, <ResumoOperacoes operacoes={documento.operacoes} />],
      ["QUEIMA", "Queima de biomassa", "Editar queima", documento.queima?.modo === "DISTRIBUIDA" ? `${documento.queima.recortes.length} declarações por Talhão` : declaracoes[documento.queima?.consolidada?.declaracao ?? "AUSENTE"], !!documento.queima, <ResumoQueima documento={documento} inventario={inventario} />],
      ["RESIDUOS", "Resíduos sólidos", "Editar resíduos", documento.residuosSolidos?.length ? `${documento.residuosSolidos.length} declarações registradas` : "Nenhum resíduo informado", !!documento.residuosSolidos?.length, <ResumoResiduos nivel={4} residuos={documento.residuosSolidos} />],
    ] as const).map(([secao, titulo, acao, estado, temDados, resumo]) => <section key={secao}><div className="mt-review-row"><div><h3>{titulo}</h3><p>{estado}</p></div>{editar(secao, acao, secao)}</div>{temDados && <details><summary>Ver declaração e dados</summary>{resumo}</details>}</section>)}
    {gruposAmbientais.map(g => {
      const linhas = resumoContextoAmbiental(contextoDoGrupo(documento, g.id), g.id === "PRODUCAO" ? { fracaoCarbonoMateriaSeca: documento.contextoCarbono?.fracaoCarbonoMateriaSeca, fonteFracaoCarbono: documento.contextoCarbono?.fonteFracaoCarbono } : g.id === "LUC" ? { lucBrluc: documento.contextoCarbono?.lucBrluc } : undefined);
      return <section key={g.id}><div className="mt-review-row"><div><h3>{g.nome}</h3><p>{resumoGrupoAmbiental(documento, g.id)}</p></div>{editar(g.id, `Editar ${g.id === "EROSAO" ? "erosão" : g.nome.toLocaleLowerCase()}`, secaoAmbiental(g.id))}</div>
        {(g.id === "EROSAO" ? !!documento.erosao : g.id === "METAIS" ? !!documento.metais : linhas.length > 0) && <details><summary>Ver dados e fontes de {g.nome.toLocaleLowerCase()}</summary>{g.id === "EROSAO" ? <ResumoErosaoCiclo documento={documento} inventario={inventario} /> : g.id === "METAIS" ? <ResumoMetaisCiclo metais={documento.metais} contextoAmbiental={documento.contextoAmbiental} /> : <ul>{linhas.map(linha => <li key={linha}>{linha}</li>)}</ul>}</details>}
      </section>;
    })}
  </section>;
}

function ResumoDocumento({ titulo, documento, inventario, nivel = 3 }: { titulo: string; documento: DocumentoAgricola; inventario: Inventario; nivel?: 3 | 4 }) {
  const Titulo = nivel === 3 ? "h3" : "h4", Subtitulo = nivel === 3 ? "h4" : "h5";
  const contexto = inventario.revisao.contexto;
  const talhoes = (ids: string[]) => ids.map(id => contexto.talhoes.find(t => t.id === id)?.nome || `Talhão fora do contexto (${id})`).join(", ") || "nenhum";
  const culturaOriginal = contexto.catalogos.culturas.dados.find(c => c.codigo === documento.culturaCodigo)?.nome || documento.culturaCodigo;
  const cultura = rotuloCultura(documento.culturaCodigo, culturaOriginal) || "Cultura pendente";
  const contextoResumo = resumoContextoAmbiental(documento.contextoAmbiental, documento.contextoCarbono);
  return <section className="mt-document-summary" aria-label={titulo}><Titulo>{titulo}</Titulo><p>{documento.nome || "Sem nome"} · {cultura}</p><p>{documento.dataInicial ? dataCivil(documento.dataInicial) : "Início pendente"} a {documento.dataFinal ? dataCivil(documento.dataFinal) : "Fim pendente"}</p>
    <p>Área: {documento.area.valor || "ausente"} {documento.area.unidade} · {documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Produção total: soma dos Talhões" : `Produção total: ${documento.producao.valor || "ausente"} ${documento.producao.unidade}`}</p><p>Talhões participantes: {talhoes(documento.talhaoIds)}</p>
    {!!documento.areasTalhoes?.length && <ul>{documento.areasTalhoes.map(p => <li key={p.talhaoId}>Área em {talhoes([p.talhaoId])}: {p.area.valor || "ausente"} {p.area.unidade}</li>)}</ul>}
    {!!documento.producaoTerritorial?.parcelas.length && <ul>{documento.producaoTerritorial.parcelas.map(p => <li key={p.talhaoId}>Produção total em {talhoes([p.talhaoId])}: {p.quantidade.valor || "ausente"} {p.quantidade.unidade} · {declaracoes[p.declaracao]}</li>)}</ul>}
    {!!documento.ocupacoes?.length && <ul>{documento.ocupacoes.map(o => <li key={`${o.cicloId}/${o.talhaoId}`}>{tiposOcupacao[o.tipo]} · {o.talhaoId ? talhoes([o.talhaoId]) : "Fazenda"}<small> · Ciclo relacionado: {o.cicloId}</small></li>)}</ul>}
    {contextoResumo.length ? <section aria-label="Resumo dos dados ambientais do Ciclo"><Subtitulo className="mt-summary-subtitle">Dados ambientais do Ciclo</Subtitulo><ul>{contextoResumo.map(item => <li key={item}>{item}</li>)}</ul></section>
      : <p>Dados ambientais do Ciclo: nenhum ajuste informado; chuva, argila e Corg usam o contexto da Revisão ou do Talhão.</p>}
    <section aria-label="Resumo de erosão e fósforo"><Subtitulo className="mt-summary-subtitle">Erosão e fósforo para água superficial</Subtitulo><ResumoErosaoCiclo documento={documento} inventario={inventario} /></section>
    <section aria-label="Resumo de metais pesados"><Subtitulo className="mt-summary-subtitle">Metais pesados</Subtitulo><ResumoMetaisCiclo metais={documento.metais} contextoAmbiental={documento.contextoAmbiental} /></section>
    <section aria-label="Resumo da queima"><Subtitulo className="mt-summary-subtitle">Queima de biomassa</Subtitulo><ResumoQueima documento={documento} inventario={inventario} /></section>
    <ResumoResiduos nivel={nivel === 3 ? 4 : 5} residuos={documento.residuosSolidos} />
    <section aria-label="Resumo das operações"><Subtitulo className="mt-summary-subtitle">Operações e combustíveis</Subtitulo><ResumoOperacoes operacoes={documento.operacoes} /></section>
    {documento.etapas.map(e => <div key={e.id}><strong>{e.nome} · {declaracoes[e.declaracao]}</strong><p>{etapasAgricolas[e.tipo]} · {e.fonte.modo === "CONSOLIDADA" ? "Fonte consolidada" : "Fonte distribuída"} · Talhões: {talhoes(e.fonte.talhaoIds)}</p>
      {e.fonte.modo === "CONSOLIDADA" ? <p><PhResumo contexto={contexto} soloEtapa={e.solo} /></p> : e.recortes?.map(r => <p key={`ph-${r.talhaoId}`}>{talhoes([r.talhaoId])}: <PhResumo contexto={contexto} soloEtapa={e.solo} soloTalhao={contexto.talhoes.find(t => t.id === r.talhaoId)?.solo} /></p>)}
      <ResumoEntradas entradas={e.entradas} />
      {e.recortes?.map(r => <section key={r.talhaoId}><Subtitulo className="mt-summary-subtitle">{talhoes([r.talhaoId])} · {declaracoes[r.declaracao]}</Subtitulo><ResumoEntradas entradas={r.entradas} /></section>)}
    </div>)}
  </section>;
}
function ResumoEntradas({ entradas }: { entradas: EntradaAgricola[] }) {
  if (!entradas.length) return null;
  return <ul>{entradas.map(i => <li key={i.id}><p>{rotuloProdutoEntrada(i) || "Produto pendente"}: {i.quantidade.valor || "ausente"} {i.quantidade.unidade} · {tiposEntrada[i.tipo]} · {declaracoes[i.declaracao]}</p>
    {i.mineral && <><p>Grupo mineral: {grupos[i.mineral.grupo as keyof typeof grupos] || i.mineral.grupo || "ausente"}{i.mineral.densidadeKgM3 ? ` · Densidade: ${i.mineral.densidadeKgM3} kg/m³` : ""}</p>
      {i.mineral.composicaoManual && <p>Composição manual: N {i.mineral.composicaoManual.percentualN || "ausente"}%, P₂O₅ {i.mineral.composicaoManual.percentualP2o5 || "ausente"}%, K₂O {i.mineral.composicaoManual.percentualK2o || "ausente"}% · {i.mineral.composicaoManual.fonte || "Fonte pendente"}</p>}</>}
    {i.esterco && <p>Esterco: {nomesGruposAnimais[i.esterco.grupoAnimal || ""] || i.esterco.grupoAnimal || "Grupo pendente"} · {tiposEsterco[i.esterco.grupoAnimal || ""]?.[i.esterco.tipo || ""] || i.esterco.tipo || "Tipo pendente"} · Fator sazonal: {i.esterco.fatorSazonalPercentual || "ausente"}%{i.esterco.densidadeKgM3 ? ` · Densidade: ${i.esterco.densidadeKgM3} kg/m³` : ""}{i.esterco.percentualN ? ` · N total: ${i.esterco.percentualN}% · ${i.esterco.fonte || "Fonte pendente"}` : " · N total não informado"}</p>}
    {i.vinhaca && <p>Vinhaça: {i.vinhaca.origemTeorN === "PADRAO_BR" ? "Teor padrão brasileiro" : `Teor manual de N: ${i.vinhaca.nitrogenioTotalKgNM3 || "ausente"} kg N/m³ · ${i.vinhaca.fonte || "Fonte pendente"}`}</p>}
    {i.metais && <p>Metais: {i.metais.teores?.unidade || "unidade pendente"} · {i.metais.teores?.fonte || "Fonte pendente"}</p>}
    <ResumoPestLci registros={i.pestLci} />
  </li>)}</ul>;
}

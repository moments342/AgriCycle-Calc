import { textoReferencia } from "./textoReferencia";
import { ResumoVinhaca } from "./VinhacaFatores";
import { useMenuHorizontal } from "./useMenuHorizontal";
import { ProducaoFatores, fracaoEfetivaProducao, referenciaMateriaSeca } from "./ProducaoFatores";
import { RenovacaoFatores, renovacaoEfetiva } from "./RenovacaoFatores";
import { irrigacaoAtual, laminaAnual, parametroIrrigacao, type Irrigacao } from "./IrrigacaoInsumos";
import { AjudaContextual } from "./AjudaContextual";
import { ContextoLeituraAgricola, InputAgricola, SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { ContextoEditorParametros, EditorParametros, erroMedidaParametro, valorParametro, type Parametro } from "./EditorParametros";
import { orientacaoAmbiental } from "./orientacaoAmbiental";
import { CalculosDoCiclo } from "./CalculosDoCiclo";
import { useRequisitosCalculo } from "./useRequisitosCalculo";
import { ResumoRequisitosCiclo } from "./ResumoRequisitosCiclo";
import { gruposAmbientais, grupoAmbientalDaSecao, grupoAmbientalDoCampo, secaoAmbiental, contextoDoGrupo, resumoGrupoAmbiental, type GrupoAmbiental } from "./gruposAmbientais";
import { ProdutoDaEntrada } from "./ProdutoDaEntrada";
import { produtoIcv, rotuloIcv } from "./catalogoInsumosIcv";
import { classesDefensivo, materiaisPlantio } from "./ciclosApi";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { correcoesPorCampo, localizarPendencia, type CorrecaoSolicitada, type PendenciaDocumento } from "./pendenciasCiclo";
import { PendenciasPreenchimento } from "./PendenciasPreenchimento";
import { ordenarCulturas, rotuloCultura, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { dataCivil, formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { IconeInventario } from "./IconeInventario";
import type { DestinoRequisito, ModelosSafra, NovaSafra, TipoInsumo } from "./ciclosApi";
import { CorrecaoCiclo } from "./CorrecaoCiclo";
import { PhResumo } from "./PhFatores";
import { createContext, useContext, useEffect, useId, useLayoutEffect, useRef, useState, type ReactNode } from "react";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { SeletorUnidade, unidadeHumana } from "./SeletorUnidade";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { PestLciEntrada, ResumoPestLci, AjudaConsultaPestLci } from "./PestLciCiclo";
import type { Inventario } from "./trabalhoApi";
import { cicloEditavel, ciclosApi, estadosCiclo, estacoesCiclo, etapasAgricolas, etapasDisponiveis, insumoAtivo, tiposEntrada, type Ciclo, type EstacaoCiclo, type DocumentoAgricola, type EtapaAgricola, type EntradaAgricola, type Declaracao, type TipoEtapa, type TipoEtapaDisponivel, type Medida, type ModoFonte, type ParcelaProducao, type RecorteEtapa, type OverviewEtapa, type ContextoAmbientalCiclo, type ContextoCarbonoCiclo } from "./ciclosApi";
import { useComando } from "./useComando";
import { secaoDisponivel, usePercursoCiclo } from "./usePercursoCiclo";
import { useNavegacaoTrabalho } from "./useNavegacaoTrabalho";
import "./ciclos.css";
import { AplicacaoAgricola, percentualAgricola, unidadesAplicacao, DecimalAgricola, nomesGruposAnimais, grupos, tiposEsterco } from "./AplicacoesAgricolas";
import { PreviaCiclos } from "./ResultadosCiclo";
import { Dialogo } from "./Organizacao";
import { OcupacaoCiclo, tiposOcupacao } from "./OcupacaoCiclo";
import { QueimaCicloForm, ResumoQueima } from "./QueimaCiclo";
import { ErosaoCiclo, ResumoErosaoCiclo } from "./ErosaoCiclo";
import { MetaisCiclo, ResumoMetaisCiclo, TeoresMetaisAplicacao, ResumoTeoresMetaisAplicacao } from "./MetaisCiclo";

export type GuardarSaida = (guardar: (() => Promise<boolean>) | null) => void;
const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";
const declaracoes: Record<Declaracao, string> = { AUSENTE: "Ainda não informado", INFORMADO: "Informado", NAO_OCORREU: "Não ocorreu" };
// Expansão é estado de navegação da tela; nunca faz parte do documento salvo.
const ExpansaoInsumos = createContext<{ abertas: Record<string, boolean>; alternar: (id: string, aberta: boolean) => void }>({ abertas: {}, alternar: () => undefined });
function DetalheInsumo({ id, titulo, resumo, children, classe = "mt-entry-complement", inicialAberto = false }: {
  id: string; titulo: string; resumo?: ReactNode; children: ReactNode; classe?: string; inicialAberto?: boolean;
}) {
  const { abertas, alternar } = useContext(ExpansaoInsumos);
  return <details className={classe} open={abertas[id] ?? inicialAberto} onToggle={e => alternar(id, e.currentTarget.open)}>
    <summary><div><strong>{titulo}</strong>{resumo && <div className="mt-complement-summary">{resumo}</div>}</div><IconeInventario nome="chevron" /></summary>
    <div className="mt-complement-body">{children}</div>
  </details>;
}
function etapaAtiva(etapa: EtapaAgricola) {
  return etapa.tipo in etapasDisponiveis;
}
function contarAplicacoes(etapa: EtapaAgricola) {
  return etapa.fonte.modo === "DISTRIBUIDA" ? etapa.recortes?.reduce((total, recorte) => total + recorte.entradas.filter(insumoAtivo).length, 0) ?? 0 : etapa.entradas.filter(insumoAtivo).length;
}
const percurso = [
  { id: "CULTURA", nome: "Perfil produtivo", titulo: "Descreva o que foi produzido", descricao: "Cultura, período, área e produção na mesma ficha do Ciclo." },
  { id: "ETAPAS", nome: "Insumos agrícolas", titulo: "Organize o manejo do Ciclo", descricao: "Selecione as etapas realizadas e detalhe os insumos de cada uma." },
  { id: "PARAMETROS", nome: "Parâmetros ambientais", titulo: "Confira os parâmetros ambientais", descricao: "Informe os dados específicos da produção e do manejo deste Ciclo." },
  { id: "CONCLUSAO", nome: "Revisão do Ciclo", titulo: "Confira os dados do Ciclo", descricao: "Revise o que foi salvo e as pendências do preenchimento." },
];
const manejos = [["ETAPAS", "Etapas agrícolas"], ["QUEIMA", "Queima de biomassa"]];
const grupoSecao = (secao: string, comTalhoes = false) => secao === "PRODUCAO" ? "CULTURA"
  : secao.startsWith("PARAMETROS") || (comTalhoes && secao === "QUEIMA") ? "PARAMETROS"
    : secao.startsWith("ETAPA") || secao === "QUEIMA" ? "ETAPAS" : secao;
export function Ciclos({ token, inventario, podeExportar, somenteLeitura, guardarSaida, onContexto, onEditorAberto, correcao, onCorrigirCiclo, onAbrirCiclo }: {
  correcao?: CorrecaoSolicitada; onCorrigirCiclo?: (id: string, motor?: string) => void;
  onAbrirCiclo: (id: string, pendencia: PendenciaDocumento) => void;
  token: string; inventario: Inventario; podeExportar?: boolean; somenteLeitura: boolean; guardarSaida: GuardarSaida; onContexto?: (cicloId: string, destino: DestinoRequisito) => void; onEditorAberto?: (aberto: boolean) => void;
}) {
  const [lista, setLista] = useState<Ciclo[]>([]), [versao, setVersao] = useState(inventario.revisao.versao);
  const [modelos, setModelos] = useState<ModelosSafra>({});
  const [oferta, setOferta] = useState<{ safra: NovaSafra; origem: Ciclo; destino: string } | null>(null);
  const [ativo, setAtivo] = useState<Ciclo | null>(null), [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false), [carregando, setCarregando] = useState(true);
  const { rota, atualizar: atualizarRota } = useNavegacaoTrabalho();
  const previa = !!rota.previa;
  const origemPrevia = rota.cicloPreviaId;
  function setPrevia(valor: boolean) {
    atualizarRota({ previa: valor || undefined, cicloPreviaId: valor ? rota.cicloId : undefined, cicloId: undefined, secao: undefined, consulta: undefined });
  }
  const [tentativaAbertura, setTentativaAbertura] = useState(0);
  const [erroAbertura, setErroAbertura] = useState("");
  const comando = useComando();
  const comTalhoes = inventario.revisao.modoTerritorial === "COM_TALHOES";
  const talhoes = inventario.revisao.contexto.talhoes;
  const ciclosAvulsos = comTalhoes ? lista.filter(ciclo => !ciclo.documento.safra || !talhoes.some(talhao => talhao.id === ciclo.documento.talhaoIds[0])) : lista;
  const editorAberto = !!ativo && !previa;
  useEffect(() => { onEditorAberto?.(editorAberto); return () => onEditorAberto?.(false); }, [editorAberto, onEditorAberto]);
  async function carregar() {
    setCarregando(true);
    try {
      const dados = await ciclosApi.listar(token, inventario.revisao.id);
      setLista(dados.ciclos); setVersao(dados.revisaoVersao); setModelos(dados.modelosSafra ?? {}); setErro("");
    }
    catch (error) { setErro(mensagem(error)); } finally { setCarregando(false); }
  }
  // Também atualiza os modelos ao voltar pelo histórico do navegador.
  useLayoutEffect(() => {
    if (!rota.cicloId) void carregar();
  }, [token, inventario.revisao.id, rota.cicloId, previa]);
  useEffect(() => {
    let vigente = true;
    if (!rota.cicloId) { setAtivo(null); return; }
    if (ativo?.id === rota.cicloId) return;
    setAtivo(null); setErroAbertura("");
    ciclosApi.obter(token, rota.cicloId).then(ciclo => {
      if (!vigente) return;
      if (ciclo.revisaoId !== inventario.revisao.id) throw new Error("Este Ciclo pertence a outra Revisão. Volte aos Ciclos e escolha um desta Revisão.");
      setAtivo(ciclo);
    }).catch(error => { if (vigente) setErroAbertura(mensagem(error)); });
    return () => { vigente = false; };
  }, [token, rota.cicloId, inventario.revisao.id, tentativaAbertura]);
  function selecionar(ciclo: Ciclo, perfil = false) {
    setAtivo(ciclo); setErro("");
    atualizarRota({ cicloId: ciclo.id, secao: secaoDisponivel(perfil ? "CULTURA" : ciclo.pontoRetomada.subsecao, ciclo.documento), previa: undefined, cicloPreviaId: undefined, consulta: undefined });
  }
  function iniciarSafra(talhao: { id: string; nome: string }, estacao: EstacaoCiclo) {
    const safra = { talhaoId: talhao.id, estacao };
    const modelo = modelos[estacao];
    const origem = modelo && !modelo.automatico && lista.find(c => c.id === modelo.cicloId);
    if (origem) setOferta({ safra, origem, destino: talhao.nome });
    else void iniciar(safra);
  }
  async function iniciar(safra?: NovaSafra) {
    setOcupado(true); setErro("");
    try {
      const versaoEsperada = versao;
      const ciclo = await ciclosApi.criar(token, inventario.revisao.id, comando(safra ? { versaoEsperada, ...safra } : { versaoEsperada }));
      selecionar(ciclo, !!safra);
    }
    catch (error) { setErro(mensagem(error)); } finally { setOferta(null); setOcupado(false); }
  }
  async function abrir(ciclo: Ciclo, consultarPerfil = false) {
    setOcupado(true);
    try { selecionar(await ciclosApi.obter(token, ciclo.id), consultarPerfil); }
    catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  const cicloAnterior = lista.find(c => c.id === origemPrevia);
  if (previa) return <>{!somenteLeitura && (!comTalhoes || erro || (cicloAnterior && cicloEditavel(cicloAnterior))) && <section className="mt-cycle-preview-actions" aria-label="Ações dos Ciclos">
    {erro && <p role="alert">{erro}</p>}<div className="mt-actions">
      {cicloAnterior && cicloEditavel(cicloAnterior) && <>
        <button disabled={ocupado || carregando} onClick={() => void abrir(cicloAnterior)}>Editar Ciclo {cicloAnterior.numero}</button>
        {comTalhoes && !cicloAnterior.documento.safra && <button disabled={ocupado || carregando} onClick={() => void abrir(cicloAnterior, true)}>Revisar distribuição territorial</button>}
      </>}
      {!comTalhoes && <button className="mt-primary" disabled={ocupado || carregando || !!erro} onClick={() => void iniciar()}>Adicionar outro Ciclo</button>}
      {erro && <button onClick={() => void carregar()}>Recarregar Ciclos</button>}</div></section>}
    <PreviaCiclos token={token} voltarAosTalhoes={comTalhoes} revisaoId={inventario.revisao.id}
      cicloInicialId={origemPrevia} onCorrigirCiclo={onCorrigirCiclo}
      finalizada={inventario.revisao.estado === "FINALIZADA"} oficial={inventario.revisao.id === inventario.revisaoOficialId} podeExportar={podeExportar} somenteLeitura={somenteLeitura} guardarSaida={guardarSaida} onVoltar={() => setPrevia(false)} /></>;
  if (rota.cicloId && ativo?.id === rota.cicloId) return <EditorCiclo key={ativo.id} token={token} inicial={ativo} inventario={inventario} somenteLeitura={somenteLeitura}
    correcao={!somenteLeitura && cicloEditavel(ativo) && correcao?.cicloId === ativo.id ? correcao : undefined}
    guardarSaida={guardarSaida} inicioConsulta={rota.secao} onContexto={onContexto} onVoltar={() => setPrevia(false)} onResultados={() => setPrevia(true)} />;
  if (rota.cicloId) return <section className="mt-section">{erroAbertura ? <div role="alert" className="mt-error"><p>{erroAbertura}</p><button onClick={() => setTentativaAbertura(v => v + 1)}>Tentar abrir Ciclo novamente</button></div> : <p role="status">Abrindo Ciclo…</p>}<button onClick={() => setPrevia(false)}>Voltar aos Ciclos</button></section>;
  return <section className="mt-section mt-cycle-list" aria-label="Ciclos produtivos"><div className="mt-section-head"><div><h2>Ciclos produtivos</h2><p>{comTalhoes ? "Acompanhe os ciclos de verão e inverno de cada Talhão." : somenteLeitura ? "Consulte os Ciclos por cultura e período de produção." : "Registre um Ciclo para cada cultura e período de produção."}</p></div>
    {!comTalhoes && !somenteLeitura && <button className="mt-primary mt-inventory-inline-action" disabled={ocupado || carregando || !!erro} onClick={() => void iniciar()}><IconeInventario nome="plus" />Iniciar Ciclo</button>}</div>
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>Recarregar Ciclos</button></div>}
    {comTalhoes && !carregando && !erro && <section aria-label="Talhões do Inventário">
      {talhoes.length ? <div className="mt-plot-cards">{talhoes.map(talhao => <article className="mt-plot-card" key={talhao.id} aria-label={talhao.nome}><div className="mt-plot-card-content">
        <header><h3>{talhao.nome}</h3><span>{formatarDecimal(talhao.area)} ha</span></header>
        <div className="mt-plot-seasons">{(["VERAO", "INVERNO"] as const).map(estacao => {
          const ciclo = lista.find(c => c.documento.talhaoIds[0] === talhao.id && c.documento.safra?.estacao === estacao);
          const nome = `ciclo de ${estacoesCiclo[estacao]}`;
          const produtividade = ciclo?.documento.safra?.produtividade;
          const codigo = ciclo?.documento.culturaCodigo;
          const cultura = codigo && rotuloCultura(codigo, inventario.revisao.contexto.catalogos.culturas.dados.find(c => c.codigo === codigo)?.nome ?? codigo);
          const retomar = !somenteLeitura && ciclo && cicloEditavel(ciclo);
          return <div className="mt-plot-season" key={estacao}>
            {ciclo ? <>
              <div className="mt-plot-season-info"><strong>{ciclo.documento.nome}</strong>
                <span>{cultura || "Cultura a informar"}{produtividade?.valor && ` · ${formatarDecimal(produtividade.valor)} ${produtividade.unidade}`}</span>
                <small data-preenchido={ciclo.estado === "CONCLUIDO"}>{estadosCiclo[ciclo.estado]}</small></div>
              <div className="mt-plot-season-actions"><button disabled={ocupado} aria-label={`${retomar ? "Retomar" : "Consultar"} ${ciclo.documento.nome}`} onClick={() => void abrir(ciclo)}>{retomar ? "Retomar" : "Consultar"}<IconeInventario nome="arrow" /></button>
                {!somenteLeitura && <CorrecaoCiclo token={token} ciclo={ciclo} onSalvo={() => void carregar()} />}
              </div>
            </> : somenteLeitura ? <p>{`Ciclo de ${estacoesCiclo[estacao]} ainda não iniciado`}</p>
              : <button className="mt-plot-season-start" disabled={ocupado} onClick={() => iniciarSafra(talhao, estacao)}><IconeInventario nome="plus" />Iniciar {nome}</button>}
          </div>;
        })}</div>
      </div></article>)}</div> : <p>Nenhum Talhão cadastrado nesta Revisão.</p>}
    </section>}
    {oferta && !somenteLeitura && <DialogoReutilizarSafra origem={oferta.origem.documento} destino={oferta.destino}
      estacao={oferta.safra.estacao} ocupado={ocupado} onFechar={() => setOferta(null)}
      onEscolher={reutilizar => void iniciar({ ...oferta.safra, escolhaSafra: { cicloId: oferta.origem.id, reutilizar } })} />}
    {comTalhoes && ciclosAvulsos.length > 0 && !carregando && !erro && <h3 className="mt-previous-cycles">Ciclos sem estação definida</h3>}
    {carregando ? <p role="status">Carregando Ciclos…</p> : !comTalhoes && !lista.length && !erro ? <div className="mt-inventory-empty-table">
      <div className="mt-inventory-table-labels" aria-hidden="true"><span>Cultura e Ciclo</span><span>Período</span><span>Situação</span></div>
      <div className="mt-inventory-empty"><span className="mt-inventory-cycle-mark"><IconeInventario nome="field" /></span><h3>A primeira cultura começa aqui.</h3><p>{somenteLeitura ? "Nenhum Ciclo cadastrado nesta Revisão." : "Use “Iniciar Ciclo” para registrar a produção desta Fazenda. Você pode completar os dados em várias sessões."}</p></div>
    </div> : !erro && ciclosAvulsos.length > 0 && <div className="mt-inventory-list mt-inventory-cycles">{ciclosAvulsos.map(ciclo => {
      const retomar = !somenteLeitura && cicloEditavel(ciclo);
      return <article key={ciclo.id}>
      <span className="mt-inventory-cycle-mark"><IconeInventario nome="field" /></span>
      <div><h3>{ciclo.documento.nome || `Ciclo ${ciclo.numero}`}</h3>{ciclo.documento.culturaCodigo && <p>{rotuloCultura(ciclo.documento.culturaCodigo, inventario.revisao.contexto.catalogos.culturas.dados.find(c => c.codigo === ciclo.documento.culturaCodigo)?.nome ?? ciclo.documento.culturaCodigo)}</p>}
        <p>{ciclo.documento.dataInicial && ciclo.documento.dataFinal ? `${dataCivil(ciclo.documento.dataInicial)} a ${dataCivil(ciclo.documento.dataFinal)}` : "Período a preencher"}</p>
        <small>{ciclo.documento.nome && `Ciclo ${ciclo.numero} · `}{estadosCiclo[ciclo.estado]}</small>
        {retomar && ciclo.estado === "RASCUNHO" && <p className="mt-inventory-resume">Retomar em {percurso.find(p => p.id === grupoSecao(ciclo.pontoRetomada.subsecao, comTalhoes))?.nome ?? "Perfil produtivo"}</p>}
        <details className="mt-inventory-cycle-pending"><summary>{ciclo.pendencias.length === 0 ? "Nenhuma pendência de preenchimento" : `${ciclo.pendencias.length} ${ciclo.pendencias.length === 1 ? "pendência" : "pendências"} de preenchimento`}</summary>
          <PendenciasPreenchimento ciclo={ciclo} onCorrigir={retomar ? p => onAbrirCiclo(ciclo.id, p) : undefined} />
          <small>Esta verificação não confirma os requisitos nem os resultados dos cálculos.</small></details>
      </div>
      <div className="mt-actions mt-cycle-row-actions"><button className="mt-cycle-row-open" disabled={ocupado} aria-label={`${retomar ? "Retomar preenchimento do Ciclo" : "Consultar Ciclo"} ${ciclo.numero}`} onClick={() => void abrir(ciclo)}><span>{retomar ? "Retomar" : "Consultar Ciclo"}</span><IconeInventario nome="arrow" /></button>
      {!somenteLeitura && <CorrecaoCiclo token={token} ciclo={ciclo} onSalvo={() => void carregar()} />}</div></article>;
    })}</div>}
    {!carregando && !erro && lista.some(c => c.estado !== "DESCARTADO") && <div className="mt-cycle-preview-action">
      <button className="mt-text mt-inventory-inline-action" onClick={() => setPrevia(true)}>{inventario.revisao.estado === "FINALIZADA" ? "Consultar resultado finalizado" : "Ver prévia"}<IconeInventario nome="arrow" /></button>
    </div>}
  </section>;
}

function DialogoReutilizarSafra({ origem, destino, estacao, ocupado, onFechar, onEscolher }: {
  origem: DocumentoAgricola; destino: string; estacao: EstacaoCiclo; ocupado: boolean; onFechar: () => void; onEscolher: (reutilizar: boolean) => void;
}) {
  const produtividade = origem.safra?.produtividade;
  const resumo = [
    origem.culturaCodigo && rotuloCultura(origem.culturaCodigo, origem.culturaCodigo),
    produtividade?.valor && `${formatarDecimal(produtividade.valor)} ${produtividade.unidade}`,
    origem.dataInicial && origem.dataFinal && `${dataCivil(origem.dataInicial)} a ${dataCivil(origem.dataFinal)}`,
  ].filter(Boolean).join(" · ");
  return <Dialogo titulo={`Reutilizar dados do ciclo de ${estacoesCiclo[estacao]}?`} ocupado={ocupado} onFechar={onFechar}>
    <div className="mt-season-source"><strong>{origem.nome}</strong>{resumo && <span>{resumo}</span>}</div>
    <p>Quer copiar o perfil produtivo, os insumos e os parâmetros desse ciclo para o talhão <strong>{destino}</strong>?</p>
    <p>A escolha vale também para os próximos ciclos de {estacoesCiclo[estacao]} desta revisão. Cada talhão mantém sua área e pode ser editado separadamente.</p>
    <div className="mt-actions">
      <button disabled={ocupado} onClick={() => onEscolher(false)}>Começar em branco</button>
      <button className="mt-primary" disabled={ocupado} onClick={() => onEscolher(true)}>Reutilizar dados</button>
    </div>
  </Dialogo>;
}

function secaoDoDestino(destino: DestinoRequisito) {
  return destino.secao === "PARAMETROS" ? secaoAmbiental(grupoAmbientalDoCampo(destino.campo)) : destino.secao;
}

function EditorCiclo({ token, inicial, inventario, somenteLeitura: leituraInicial, guardarSaida, inicioConsulta, onVoltar, onResultados, onContexto, correcao }: {
  correcao?: CorrecaoSolicitada;
  token: string; inicial: Ciclo; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida; inicioConsulta?: string; onContexto?: (cicloId: string, destino: DestinoRequisito) => void; onVoltar: () => void; onResultados: () => void;
}) {
  const { rota, atualizar: atualizarRota } = useNavegacaoTrabalho();
  const comTalhoes = inventario.revisao.modoTerritorial === "COM_TALHOES";
  // A lista pode ter mudado desde a visão geral. Localize o campo no documento recém-carregado.
  const [destinoInicial] = useState(() => {
    if (!correcao) return null;
    const pedido = correcao.pendencia;
    const pendencia = pedido ? inicial.pendencias.find(p => p.campo === pedido.campo && p.mensagem === pedido.mensagem) : inicial.pendencias[0];
    return pendencia ? localizarPendencia(pendencia, inicial).destino : null;
  });
  const primeiraSecao = inicioConsulta ?? (destinoInicial ? secaoDoDestino(destinoInicial) : correcao ? "CONCLUSAO" : inicial.pontoRetomada.subsecao);
  const fluxo = usePercursoCiclo({ token, inicial, somenteLeitura: leituraInicial, inicioConsulta: primeiraSecao,
    onSecao: secao => atualizarRota({ secao, consulta: undefined }),
    comTalhoes });
  const { documento, confirmado, documentoConfirmado, somenteLeitura, alterar, rascunho, secao, navegar, erroRetomada } = fluxo;
  const [tipoEtapa, setTipoEtapa] = useState<TipoEtapaDisponivel>("CORRECAO_SOLO");
  const etapasAtivas = documento.etapas.filter(etapaAtiva);
  const [criandoEtapa, setCriandoEtapa] = useState(!documento.safra && !etapasAtivas.length);
  const [abertas, setAbertas] = useState<Record<string, boolean>>({});
  const [etapaId, setEtapaId] = useState(primeiraSecao.startsWith("ETAPA:") ? primeiraSecao.slice(6) : etapasAtivas[0]?.id);
  const etapa = etapasAtivas.find(e => e.id === etapaId) ?? etapasAtivas[0];
  const agua = documentoConfirmado ? confirmado.irrigacaoInsumos : irrigacaoAtual(documento, confirmado);
  const irrigacao = documento.etapas.find(e => e.tipo === "IRRIGACAO" && e.declaracao === "INFORMADO")
    ?? documento.etapas.find(e => e.tipo === "IRRIGACAO" && e.declaracao === "NAO_OCORREU");
  const quantidadeEntradas = etapa ? etapa.entradas.length + (etapa.recortes?.reduce((total, recorte) => total + recorte.entradas.length, 0) ?? 0) : 0;
  const contexto = inventario.revisao.contexto;
  const safra = documento.safra;
  const talhaoDoCiclo = safra && contexto.talhoes.find(t => t.id === documento.talhaoIds[0]);
  const grupo = grupoSecao(secao, comTalhoes);
  const passo = Math.max(0, percurso.findIndex(p => p.id === grupo));
  const consultaAberta = !!rota.consulta;
  function setConsultaAberta(consulta: boolean) { atualizarRota({ consulta: consulta || undefined }); }
  const [retornoConsulta, setRetornoConsulta] = useState(false);
  useEffect(() => { if (rota.secao !== secao) atualizarRota({ secao }, true); }, [secao, atualizarRota]);
  useEffect(() => { if (secao.startsWith("ETAPA:")) setEtapaId(secao.slice(6)); }, [secao]);
  useEffect(() => {
    if (secao.startsWith("ETAPA:") && !documento.etapas.some(e => etapaAtiva(e) && e.id === secao.slice(6))) {
      atualizarRota({ secao: "ETAPAS" }, true); void navegar("ETAPAS");
    }
  }, [secao, documento.etapas, atualizarRota]);
  const consultaRequisitos = useRequisitosCalculo(token, confirmado, contexto, documentoConfirmado, consultaAberta || grupo === "PARAMETROS" || secao === "CONCLUSAO");
  const [foco, setFoco] = useState<DestinoRequisito | null>(destinoInicial);
  const [retornoRevisao, setRetornoRevisao] = useState<string | null>(null), [focoRevisao, setFocoRevisao] = useState<string | null>(null);
  const ambiental = grupoAmbientalDaSecao(secao);
  const ultimoGrupoAmbiental = useRef(ambiental === "QUEIMA" && !comTalhoes ? "PRODUCAO" : ambiental);
  useEffect(() => { if (grupo === "PARAMETROS") ultimoGrupoAmbiental.current = ambiental; }, [grupo, ambiental]);
  const gruposVisiveis = gruposAmbientais.filter(g => comTalhoes || g.id !== "QUEIMA");
  const indiceAmbiental = Math.max(0, gruposVisiveis.findIndex(g => g.id === ambiental));
  const editor = useRef<HTMLElement>(null), botaoConsulta = useRef<HTMLButtonElement>(null);
  const menuEtapas = useMenuHorizontal(secao, etapa?.id);
  const tituloSecao = useRef<HTMLHeadingElement>(null);
  const avisoSalvamento = useRef<HTMLDivElement>(null), avisoRetomada = useRef<HTMLDivElement>(null);
  const adicionarEtapaRef = useRef<HTMLElement>(null), focoEtapa = useRef<"titulo" | "ordem" | "produto" | null>(null);
  useLayoutEffect(() => {
    if (!focoEtapa.current) return;
    const seletor = focoEtapa.current === "produto" ? ".mt-entry-fields [data-catalogo-inicial]"
      : focoEtapa.current === "titulo" ? ".mt-stage-detail h3" : ".mt-stage-settings > summary";
    const alvo = editor.current?.querySelector<HTMLElement>(seletor);
    alvo?.focus(); alvo?.scrollIntoView({ block: "center" }); focoEtapa.current = null;
  });
  function mostrarControle(destino: HTMLElement | null | undefined) {
    destino?.focus({ preventScroll: true });
    destino?.scrollIntoView({ block: "center" });
  }
  async function sairDoEditor(destino: () => void) {
    if (await fluxo.guardarSaida()) destino();
    else requestAnimationFrame(() => mostrarControle(avisoSalvamento.current ?? avisoRetomada.current));
  }
  useEffect(() => {
    if (!foco || consultaAberta) return;
    const nomeCampo = foco.campo.replace(/^contexto(?:Ambiental|Carbono)\./, "").replace(/^metais\./, "").replace(/^erosao(?:\.consolidada|\/talhao:[^/]+)?[./]/, "");
    const seletor = [...new Set([foco.campo, nomeCampo, nomeCampo.replace(/\.valor$/, "")])].map(campo => `[data-requisito-campo="${CSS.escape(campo)}"]`).join(",");
    const escopo = foco.etapaId ? editor.current?.querySelector(`[data-etapa-id="${CSS.escape(foco.etapaId)}"]`) : editor.current;
    const container = foco.entradaId ? escopo?.querySelector(`[data-entrada-id="${CSS.escape(foco.entradaId)}"]`)
      : foco.talhaoId ? [...(escopo?.querySelectorAll(`[data-talhao-id="${CSS.escape(foco.talhaoId)}"]`) ?? [])].find(p => !foco.campo || p.querySelector(seletor))
        : escopo;
    const campo = container?.querySelector<HTMLElement>(seletor)
      // No modo automático, os teores ausentes são preenchidos só após a escolha manual.
      // Revelar o grupo orienta essa escolha sem alterar os dados durante a navegação.
      ?? (foco.entradaId && foco.campo.startsWith("metais.teores.") ? container?.querySelector<HTMLElement>('[data-requisito-campo="metais.teores"]') : null)
      ?? ((foco.secao === "PARAMETROS" || foco.campo === "ph" || foco.campo === "solo.fonte") ? editor.current?.querySelector<HTMLElement>(seletor) : null);
    const destino = (campo?.matches(":disabled") ? editor.current?.querySelector<HTMLElement>(".mt-parameter-editor h4") : campo)
      ?? (foco.etapaId ? container?.querySelector<HTMLElement>('[aria-invalid="true"]:not(:disabled)')
        ?? container?.querySelector<HTMLElement>("[data-catalogo-inicial],input:not(:disabled),select:not(:disabled)") ?? container?.querySelector<HTMLElement>("summary") : null)
      ?? (grupo === "PARAMETROS" ? editor.current?.querySelector<HTMLElement>(".mt-environment-active h3") : null) ?? tituloSecao.current;
    for (let pai = destino?.parentElement; pai; pai = pai.parentElement) if (pai instanceof HTMLDetailsElement) pai.open = true;
    destino?.focus(); destino?.scrollIntoView({ block: "center" }); setFoco(null);
  }, [foco, consultaAberta, secao, etapa?.id]);
  async function irAoRequisito(destino: DestinoRequisito, retornarAosCalculos = true) {
    if (!await fluxo.guardarSaida()) return;
    if (destino.secao === "CONTEXTO") { onContexto?.(inicial.id, destino); return; }
    if (destino.etapaId) setEtapaId(destino.etapaId);
    await navegar(secaoDoDestino(destino)); setConsultaAberta(false); setRetornoConsulta(retornarAosCalculos); setFoco(destino);
  }
  async function editarRevisao(destino: DestinoRequisito, chave: string) {
    setRetornoRevisao(chave); await irAoRequisito(destino, false);
  }
  function completarRequisito(destino: DestinoRequisito) {
    setRetornoRevisao("requisitos"); void irAoRequisito(destino, false);
  }
  // Só conduzir a primeira abertura, nunca uma edição iniciada durante a consulta.
  const correcaoInicial = useRef(!destinoInicial && !!correcao);
  useEffect(() => {
    if (!correcaoInicial.current) return;
    if (secao !== "CONCLUSAO" || consultaAberta || !documentoConfirmado || somenteLeitura) {
      correcaoInicial.current = false;
      return;
    }
    const dados = consultaRequisitos.dados;
    if (!dados || dados.somenteLeitura) return;
    correcaoInicial.current = false;
    const motor = correcao?.motor;
    const calculos = motor ? dados.calculos.filter(c => c.motor === motor) : dados.calculos;
    const [primeiro] = correcoesPorCampo(calculos);
    if (primeiro) completarRequisito(primeiro.requisito.destino);
    else if (motor) {
      const resumo = editor.current?.querySelector<HTMLElement>(`[data-resumo-calculo="${CSS.escape(motor)}"]`);
      const detalhes = resumo?.querySelector("details");
      if (detalhes) detalhes.open = true;
      mostrarControle(resumo);
    }
  }, [secao, consultaAberta, documentoConfirmado, somenteLeitura, consultaRequisitos.dados, correcao]);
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
    if (!foco && !consultaAberta && !document.activeElement?.matches("[data-catalogo-inicial]")) {
      const titulo = grupo === "PARAMETROS" ? editor.current?.querySelector<HTMLElement>(".mt-environment-active h3") : tituloSecao.current;
      titulo?.focus();
      if (window.matchMedia("(max-width: 600px)").matches) {
        const topo = grupo === "CULTURA" && window.innerHeight >= 740 ? editor.current : titulo;
        topo?.scrollIntoView({ block: "start" });
      }
    }
  }, [secao]);
  useEffect(() => { guardarSaida(fluxo.guardarSaida); return () => guardarSaida(null); }, [guardarSaida, fluxo.guardarSaida]);
  function atualizarEtapa(proxima: EtapaAgricola) { alterar({ ...documento, etapas: documento.etapas.map(e => e.id === proxima.id ? proxima : e) }); }
  function adicionarEtapa(tipo: TipoEtapaDisponivel) {
    const entradas = safra ? [novaAplicacao(tipo)] : [];
    const talhaoId = safra ? documento.talhaoIds[0] : undefined;
    const nova: EtapaAgricola = { id: crypto.randomUUID(), tipo, nome: etapasDisponiveis[tipo], declaracao: "INFORMADO",
      fonte: talhaoId ? { modo: "DISTRIBUIDA", talhaoIds: [talhaoId] } : { modo: "CONSOLIDADA", talhaoIds: [] },
      entradas: talhaoId ? [] : entradas, recortes: talhaoId ? [{ talhaoId, declaracao: "INFORMADO", entradas }] : undefined };
    focoEtapa.current = safra ? "produto" : "titulo"; setCriandoEtapa(false);
    alterar({ ...documento, etapas: [...documento.etapas, nova] }); setEtapaId(nova.id); void navegar("ETAPA:" + nova.id);
  }
  function alternarInsumo(id: string, aberta: boolean) { setAbertas(atuais => atuais[id] === aberta ? atuais : { ...atuais, [id]: aberta }); }
  return <ContextoLeituraAgricola.Provider value={somenteLeitura}><ExpansaoInsumos.Provider value={{ abertas, alternar: alternarInsumo }}><section ref={editor} className="mt-cycle-editor" aria-label={`Preenchimento do Ciclo ${inicial.numero}`}>
    <header className="mt-cycle-head"><div className="mt-cycle-identity"><h2>{documento.nome || (somenteLeitura ? "Ciclo sem nome" : "Novo Ciclo produtivo")}</h2><div className="mt-cycle-meta"><small>Ciclo {inicial.numero} · {documentoConfirmado ? estadosCiclo[confirmado.estado] : "Alterações ainda não confirmadas"}</small></div></div>
      <div className="mt-actions"><button ref={botaoConsulta} onClick={() => setConsultaAberta(true)}>{retornoConsulta && !consultaAberta ? "Voltar a Cálculos deste Ciclo" : "Cálculos deste Ciclo"}</button>
        <button onClick={() => void sairDoEditor(onVoltar)}>Voltar aos Ciclos</button></div></header>
    <div className="mt-cycle-savebar" aria-label="Salvamento e navegação do Ciclo" role="region">
      <p role="status" aria-atomic="true" data-situacao={somenteLeitura ? "consulta" : rascunho.erro ? "erro" : documentoConfirmado ? "salvo" : "aguardando"}>{somenteLeitura ? "Somente leitura" : rascunho.estado}</p>
      {!somenteLeitura && documentoConfirmado && confirmado.pendencias.length > 0 && <button className="mt-cycle-correct"
        onClick={() => void irAoRequisito(localizarPendencia(confirmado.pendencias[0], confirmado).destino, false)}>
        Corrigir {confirmado.pendencias.length} {confirmado.pendencias.length === 1 ? "pendência" : "pendências"}
      </button>}
      {(rascunho.erro || erroRetomada) && <button className="mt-cycle-save-issue" onClick={() => mostrarControle(rascunho.erro ? avisoSalvamento.current : avisoRetomada.current)}>{rascunho.erro ? "Ver falha no salvamento" : "Ver falha na retomada"}</button>}
      <button className="mt-text" onClick={() => mostrarControle(editor.current?.querySelector<HTMLButtonElement>('.mt-cycle-guide button[aria-current]'))}>Ir ao percurso</button>
      {!somenteLeitura && <button className="mt-primary" onClick={() => void sairDoEditor(onResultados)}>Ver resultados</button>}
    </div>
    {rascunho.erro && <div ref={avisoSalvamento} tabIndex={-1} className="mt-error" role="alert"><p>{rascunho.erro}</p>{rascunho.conflito
      ? <button onClick={() => void rascunho.comparar()}>Comparar com o servidor</button>
      : <button onClick={() => void rascunho.tentarSalvar()}>Tentar salvar novamente</button>}</div>}
    {rascunho.servidor && <section className="mt-form-panel"><h3>Escolha os dados para continuar</h3>
      {cicloEditavel(rascunho.servidor)
        ? <p>Confira as duas versões. Se você escolher os campos desta tela, eles substituirão os dados salvos mostrados abaixo.</p>
        : <p>A versão do Ciclo no servidor agora só permite consulta. Seus campos continuam nesta tela. Copie o que quiser preservar antes de descartá-los.</p>}
      <div className="mt-cycle-comparison"><ResumoDocumento nivel={4} titulo="Nesta tela" agua={agua} documento={documento} inventario={inventario} /><ResumoDocumento nivel={4} titulo="No servidor" agua={rascunho.servidor.irrigacaoInsumos} documento={rascunho.servidor.documento} inventario={inventario} /></div>
      <div className="mt-actions"><button onClick={() => void rascunho.reconciliar(false)}>{cicloEditavel(rascunho.servidor) ? "Usar dados do servidor" : "Descartar meus campos e consultar os dados do servidor"}</button>
        {cicloEditavel(rascunho.servidor) && <button onClick={() => void rascunho.reconciliar(true)}>Usar meus campos após comparação</button>}</div></section>}
    {erroRetomada && <div ref={avisoRetomada} tabIndex={-1} role="alert" className="mt-error"><p>{erroRetomada}</p><button onClick={() => void fluxo.confirmarSecao()}>Confirmar seção atual</button></div>}
    {somenteLeitura && <section className="mt-form-panel"><ResumoDocumento titulo="Documento consultado" documento={documento} agua={agua} inventario={inventario} /></section>}
    <CalculosDoCiclo ciclo={confirmado} consulta={consultaRequisitos} contexto={contexto} aberto={consultaAberta} somenteLeitura={somenteLeitura}
      confirmado={documentoConfirmado}
      onDestino={irAoRequisito} onFechar={fecharConsulta} />
    <div className="mt-cycle-layout"><div className="mt-cycle-guide">
      <nav aria-label="Preenchimento do Ciclo"><div className="mt-factor-heading"><p>Percurso do Ciclo</p></div>{percurso.map((p, i) => <button key={p.id} aria-current={grupo === p.id ? "step" : undefined} onClick={() => void navegar(p.id === "PARAMETROS" ? secaoAmbiental(ultimoGrupoAmbiental.current) : p.id)}><span aria-hidden="true">{String(i + 1).padStart(2, "0")}</span><strong>{p.nome}</strong></button>)}</nav>
      <details className="mt-cycle-scope"><summary>Contexto do Ciclo</summary><h3>{contexto.fazenda.nome}</h3><p>{inventario.nome} · Revisão {inventario.revisao.numero}</p>
        <p>{talhaoDoCiclo ? talhaoDoCiclo.nome : inventario.revisao.modoTerritorial === "COM_TALHOES" ? `${documento.talhaoIds.length} ${documento.talhaoIds.length === 1 ? "Talhão" : "Talhões"} no Ciclo` : "Sem Talhões"}</p>
        <p>{contexto.fazenda.regiao.nome}</p>
        {documentoConfirmado && confirmado.distribuicaoTerritorial.situacao === "NAO_APLICAVEL" && <p className="mt-cycle-territory">Distribuição por Talhão: Não aplicável. {confirmado.distribuicaoTerritorial.motivo}</p>}
        </details>
    </div><div className="mt-cycle-content">
    <div className="mt-cycle-screen-head"><div><div className="mt-factor-heading"><h2 ref={tituloSecao} tabIndex={-1}>{percurso[passo].titulo}</h2>{grupo === "CULTURA" && <AjudaContextual sobre="Perfil produtivo">O Perfil produtivo identifica o que foi cultivado, quando, em qual área e quanto foi colhido. Cada Ciclo reúne uma cultura e seu período de produção dentro do Inventário. Para registrar outra cultura, crie outro Ciclo.</AjudaContextual>}</div></div><span>{passo + 1} de {percurso.length}</span></div>
    {secao === "CONCLUSAO" && <ResumoRequisitosCiclo ciclo={confirmado} contexto={contexto} consulta={consultaRequisitos} confirmado={documentoConfirmado}
      somenteLeitura={somenteLeitura} onDestino={completarRequisito} onConsulta={() => setConsultaAberta(true)} />}
    {grupo === "ETAPAS" && !comTalhoes && <nav className="mt-cycle-manejo" aria-label="Manejo do Ciclo">{manejos.map(([id, nome]) => <button key={id} aria-current={secao.startsWith(id === "ETAPAS" ? "ETAPA" : id) ? "page" : undefined} onClick={() => void navegar(id)}>{nome}</button>)}</nav>}
    {!safra && secao.startsWith("ETAPA") && etapa && <section className="mt-cycle-context" aria-label="pH utilizado nos insumos">
      {etapa.fonte.modo === "DISTRIBUIDA" ? contexto.talhoes.filter(t => documento.talhaoIds.includes(t.id)).map(t => <p key={t.id}>{t.nome}: <PhResumo contexto={contexto} soloTalhao={t.solo} /></p>) : <p><PhResumo contexto={contexto} /></p>}
    </section>}
    {somenteLeitura && (secao.startsWith("ETAPA") || secao === "CONCLUSAO") && <AjudaConsultaPestLci entradas={etapasAtivas.flatMap(e => [...e.entradas, ...(e.recortes?.flatMap(r => r.entradas) ?? [])])} />}
    <fieldset className="mt-form-panel mt-cycle-fields" disabled={somenteLeitura && !["PARAMETROS", "ETAPAS", "CULTURA"].includes(grupo)}>
      {grupo === "CULTURA" && <><legend>Perfil produtivo</legend><section className="mt-profile-part" aria-label={safra ? "Cultura, produtividade e período" : "Cultura e período"}>
        {!safra && <h3>1. Cultura e período</h3>}<div className="mt-form-grid">
        {!safra && <label>Nome do Ciclo<InputAgricola maxLength={160} value={documento.nome} onChange={e => alterar({ ...documento, nome: e.target.value })} /></label>}
        <Selecao campo="culturaCodigo" rotulo="Cultura" valor={documento.culturaCodigo} onChange={valor => alterar({ ...documento, culturaCodigo: valor })} opcoes={{ "": "Selecione quando souber", ...Object.fromEntries(ordenarCulturas(contexto.catalogos.culturas.dados).map(c => [c.codigo, rotuloCultura(c.codigo, c.nome)])) }} />
        {safra && <CampoMedida positivo campo="producao" rotulo="Produtividade do Talhão" medida={safra.produtividade} unidadesPermitidas={["t/ha", "kg/ha"]} unidadeCompacta areaSafraHa={documento.area.valor}
          onChange={produtividade => alterar({ ...documento, safra: { ...safra, produtividade } })} />}
        <label>Início do Ciclo<InputAgricola data-requisito-campo="periodo" type="date" value={documento.dataInicial} onChange={e => alterar({ ...documento, dataInicial: e.target.value })} /></label>
        <label>Fim do Ciclo<InputAgricola type="date" value={documento.dataFinal} onChange={e => alterar({ ...documento, dataFinal: e.target.value })} /></label>
      </div></section>{!safra && <section className="mt-profile-part" aria-label="Área e produção"><h3>2. Área e produção</h3>
        <div className="mt-form-grid"><CampoMedida positivo campo="area" rotulo="Área do Ciclo" medida={documento.area} onChange={area => alterar({ ...documento, area })} /></div>
        {comTalhoes && <AreasTerritoriais documento={documento} contexto={contexto} alterar={alterar} />}
        <Producao documento={documento} inventario={inventario} alterar={alterar} confirmado={documentoConfirmado} totalConfirmado={documentoConfirmado ? confirmado.producaoTotal : undefined} />
        <OcupacaoCiclo token={token} cicloId={inicial.id} documento={documento} inventario={inventario} alterar={alterar} /></section>}</>}
      {grupo === "PARAMETROS" && <><legend>Parâmetros ambientais</legend>
        <details className="mt-environment-navigation"><summary>Grupos ambientais <span>{indiceAmbiental + 1} de {gruposVisiveis.length} · {gruposVisiveis[indiceAmbiental].nome}</span></summary>
        <nav className="mt-environment-index" aria-label="Grupos ambientais">{gruposVisiveis.map((g, i) => {
          const pendencias = documentoConfirmado ? confirmado.pendencias.filter(p => grupoSecao(localizarPendencia(p, confirmado).destino.secao, comTalhoes) === "PARAMETROS" && grupoAmbientalDoCampo(p.campo) === g.id).length : 0;
          return <button key={g.id} aria-label={g.nome} aria-current={ambiental === g.id ? "step" : undefined} onClick={() => void fluxo.avancar(secaoAmbiental(g.id))}>
            <strong>{i + 1}. {g.nome}</strong><span>{resumoGrupoAmbiental(documento, g.id, agua)}</span>
            {!documentoConfirmado ? <small>Aguardando confirmação das pendências</small> : pendencias > 0 && <small>{pendencias} {pendencias === 1 ? "pendência no último salvamento" : "pendências no último salvamento"}</small>}</button>;
        })}</nav></details>
        <details className="mt-environment-reference"><summary>Referências da Revisão e dos Talhões</summary><p>Chuva, argila e carbono orgânico do solo usam as referências salvas em Escopo e contexto. Os dados destes grupos complementam essa referência para o Ciclo.</p>
          {onContexto && <button onClick={() => void irAoRequisito({ secao: "CONTEXTO", campo: "", etapaId: null, entradaId: null, talhaoId: null }, false)}>Consultar Escopo e contexto</button>}</details>
        <ContextoEditorParametros.Provider value={{ destino: foco, somenteLeitura,
          orientacao: orientacaoAmbiental(confirmado, consultaRequisitos.dados, documentoConfirmado, ambiental), onDestino: d => void irAoRequisito(d, false) }}>
        {!documentoConfirmado && <p role="status">As sugestões dos cálculos aguardam o salvamento. Confira os campos; resolva eventuais falhas ou conflitos antes de consultar a versão atual.</p>}
        {documentoConfirmado && consultaRequisitos.carregando && <p role="status">Consultando requisitos do documento salvo…</p>}
        {documentoConfirmado && consultaRequisitos.erro && <div role="alert"><p>Orientação indisponível. {consultaRequisitos.erro}</p><button onClick={consultaRequisitos.atualizar}>Tentar consultar requisitos novamente</button></div>}
        <div className="mt-environment-active" key={ambiental}>
          <h3 tabIndex={-1}>{gruposVisiveis[indiceAmbiental].nome}</h3>
          {!["EROSAO", "METAIS", "LUC", "QUEIMA"].includes(ambiental) && <ContextoAmbientalCicloForm grupo={ambiental} contexto={documento.contextoAmbiental ?? {}} alterar={contextoAmbiental => alterar({ ...documento, contextoAmbiental })}
            agua={agua} abrirIrrigacao={irrigacao && (() => void navegar("ETAPA:" + irrigacao.id))}
            contextoReferencia={contexto} culturaCodigo={documento.culturaCodigo} contextoCarbono={documento.contextoCarbono ?? {}} alterarCarbono={contextoCarbono => alterar({ ...documento, contextoCarbono })} />}
          {ambiental === "LUC" && <ContextoCarbonoCicloForm grupo="LUC" contexto={documento.contextoCarbono ?? {}} alterar={contextoCarbono => alterar({ ...documento, contextoCarbono })} />}
          {ambiental === "EROSAO" && <ErosaoCiclo documento={documento} inventario={inventario} alterar={alterar} />}
          {ambiental === "METAIS" && <MetaisCiclo documento={documento} contextoAmbiental={documento.contextoAmbiental} contextoReferencia={contexto} culturaCodigo={documento.culturaCodigo} alterar={metais => alterar({ ...documento, metais })} />}
          {ambiental === "QUEIMA" && <QueimaCicloForm documento={documento} inventario={inventario} alterar={alterar} />}
        </div></ContextoEditorParametros.Provider></>}
      {secao === "CONCLUSAO" && <><legend>Revisão do Ciclo</legend><RevisaoResumida documento={documento} agua={agua} inventario={inventario} onEditar={somenteLeitura ? undefined : editarRevisao} />
        {safra && (!!documento.ocupacoes?.length || confirmado.pendencias.some(p => p.campo === "ocupacao")) &&
          <div tabIndex={-1} data-requisito-campo="ocupacao"><OcupacaoCiclo token={token} cicloId={inicial.id} documento={documento} inventario={inventario} alterar={alterar} /></div>}
        {talhaoDoCiclo && confirmado.pendencias.some(p => ["area", "areasTalhoes"].includes(p.campo)) &&
          <div className="mt-actions"><BotaoAgricola data-requisito-campo="areasTalhoes" onClick={() => {
            const area = { ...documento.area, valor: talhaoDoCiclo.area };
            alterar({ ...documento, area, areasTalhoes: [{ talhaoId: talhaoDoCiclo.id, area }] });
          }}>Usar a área atual do Talhão ({formatarDecimal(talhaoDoCiclo.area)} ha)</BotaoAgricola></div>}
      </>}
      {secao === "QUEIMA" && !comTalhoes && <><legend>Queima de biomassa</legend><QueimaCicloForm documento={documento} inventario={inventario} alterar={alterar} /></>}
      {secao.startsWith("ETAPA") && <><legend>Etapas agrícolas</legend>{!somenteLeitura && <details className="mt-stage-create" open={criandoEtapa} onToggle={e => setCriandoEtapa(e.currentTarget.open)}>
        <summary ref={adicionarEtapaRef}><IconeInventario nome="plus" />Adicionar etapa<IconeInventario nome="chevron" /></summary>
        <div className="mt-actions mt-stage-add">{safra
          ? <Selecao campo="etapas" rotulo="Etapa a adicionar" valor="" opcoes={{ "": "Selecione a etapa", ...etapasDisponiveis }} onChange={v => { if (v) adicionarEtapa(v as TipoEtapaDisponivel); }} />
          : <><Selecao campo="etapas" rotulo="Etapa a adicionar" valor={tipoEtapa} opcoes={etapasDisponiveis} onChange={v => setTipoEtapa(v as TipoEtapaDisponivel)} /><BotaoAgricola onClick={() => adicionarEtapa(tipoEtapa)}>Adicionar etapa</BotaoAgricola></>}</div></details>}
        {!etapasAtivas.length ? <p>{somenteLeitura ? "Nenhuma etapa informada." : "Adicione as etapas realizadas neste Ciclo."}</p> : <div className="mt-stages-layout"><nav ref={menuEtapas} aria-label="Etapas selecionadas">{etapasAtivas.map((e, posicao) => {
          const quantidade = contarAplicacoes(e);
          return <div className="mt-stage-nav" key={e.id}>
          <button aria-label={`${posicao + 1}. ${e.nome || etapasAgricolas[e.tipo]}`} aria-current={etapa?.id === e.id ? "step" : undefined} onClick={() => { setEtapaId(e.id); void navegar("ETAPA:" + e.id); }}><span className="mt-stage-number" aria-hidden="true">{posicao + 1}</span><span><strong>{e.nome || etapasAgricolas[e.tipo]}</strong><small>{quantidade} {quantidade === 1 ? "aplicação" : "aplicações"}</small></span></button>
          </div>;
        })}</nav>
          {etapa && <section className="mt-stage-detail" data-etapa-id={etapa.id}><div className="mt-section-head"><h3 tabIndex={-1}>{etapa.nome || etapasAgricolas[etapa.tipo]}</h3><ConfirmarRemocao rotulo="Remover etapa" confirmacao="Confirmar remoção da etapa" focoAposRemover={adicionarEtapaRef}
            descricao={`A etapa “${etapa.nome || etapasAgricolas[etapa.tipo]}” será retirada deste rascunho com ${quantidadeEntradas} ${quantidadeEntradas === 1 ? "entrada" : "entradas"}, incluindo os dados por Talhão. A remoção será salva automaticamente.`}
            onRemover={() => { alterar({ ...documento, etapas: documento.etapas.filter(e => e.id !== etapa.id) }); void navegar("ETAPAS"); }} /></div>
            {etapa.tipo === "IRRIGACAO" && <p className="mt-review-meta">{agua
              ? <>Irrigação anual do Ciclo · <strong>{laminaAnual(agua)}</strong></>
              : "A água informada aqui preenche a irrigação anual nos parâmetros ambientais."}</p>}
            {safra && <EntradasDaEtapa key={etapa.id} etapa={etapa} documento={documento} inventario={inventario} alterar={atualizarEtapa} />}
            {!safra && <div className="mt-stage-description"><p>{etapa.nome && etapa.nome !== etapasAgricolas[etapa.tipo] && `${etapasAgricolas[etapa.tipo]} · `}{declaracoes[etapa.declaracao]} · {etapa.fonte.modo === "DISTRIBUIDA" ? "Aplicações distribuídas nos Talhões" : "Aplicações consolidadas do Ciclo"}</p></div>}
            <DetalheInsumo id={`etapa:${etapa.id}`} titulo="Ajustar nome, situação e ordem da etapa" classe="mt-stage-settings">
              <div className="mt-form-grid"><label>Nome da etapa<InputAgricola maxLength={160} value={etapa.nome} onChange={e => atualizarEtapa({ ...etapa, nome: e.target.value })} /></label><Selecao campo="declaracao" rotulo="Situação da etapa" valor={etapa.declaracao} opcoes={declaracoes} onChange={v => {
                const declaracao = v as Declaracao;
                const recortes = safra && etapa.recortes?.length === 1 && etapa.recortes[0].talhaoId === documento.talhaoIds[0]
                  ? [{ ...etapa.recortes[0], declaracao }] : etapa.recortes;
                atualizarEtapa({ ...etapa, declaracao, recortes });
              }} /></div>
              <div className="mt-stage-order" role="group" aria-label="Ordem da etapa"><span>Posição {etapasAtivas.indexOf(etapa) + 1} de {etapasAtivas.length}</span>
                {([-1, 1] as const).map(direcao => <BotaoAgricola key={direcao} aria-label={`Mover etapa ${etapasAtivas.indexOf(etapa) + 1} para ${direcao === -1 ? "cima" : "baixo"}`} disabled={etapasAtivas.indexOf(etapa) === (direcao === -1 ? 0 : etapasAtivas.length - 1)} onClick={() => { focoEtapa.current = "ordem"; alterar({ ...documento, etapas: mover(documento.etapas, etapasAtivas, etapa.id, direcao) }); }}><IconeInventario nome={direcao === -1 ? "up" : "down"} />{direcao === -1 ? "Subir" : "Descer"}</BotaoAgricola>)}
              </div>
            </DetalheInsumo>
            {!safra && <EntradasDaEtapa key={etapa.id} etapa={etapa} documento={documento} inventario={inventario} alterar={atualizarEtapa} />}
            <ResumoEtapa etapa={etapa} contexto={contexto} resumo={documentoConfirmado ? confirmado.overviewEtapas?.find(r => r.etapaId === etapa.id) : undefined} />
          </section>}</div>}</>}
    </fieldset>
    {retornoRevisao && secao !== "CONCLUSAO" && <div className="mt-actions mt-review-return"><button onClick={() => void voltarRevisao()}>Salvar e voltar à revisão</button></div>}
    <div className="mt-cycle-navigation">{grupo === "PARAMETROS" ? <>
      <span>Grupo {indiceAmbiental + 1} de {gruposVisiveis.length}</span>
      <button className="mt-text" onClick={() => void fluxo.avancar(indiceAmbiental > 0 ? secaoAmbiental(gruposVisiveis[indiceAmbiental - 1].id) : "ETAPAS")}>Anterior</button>
      <button className="mt-primary" onClick={() => void fluxo.avancar(indiceAmbiental < gruposVisiveis.length - 1 ? secaoAmbiental(gruposVisiveis[indiceAmbiental + 1].id) : "CONCLUSAO")}>{indiceAmbiental < gruposVisiveis.length - 1 ? "Salvar e continuar" : "Salvar e revisar Ciclo"}</button>
    </> : <>{passo > 0 && <button className="mt-text" onClick={() => void navegar(percurso[passo - 1].id)}>Voltar</button>}{passo < percurso.length - 1 && <button className="mt-primary" onClick={() => void fluxo.avancar(percurso[passo + 1].id)}>Salvar e continuar</button>}</>}</div>
    <section className="mt-cycle-pending" data-pendente={!documentoConfirmado || confirmado.pendencias.length > 0} aria-label="Verificação do preenchimento">
      <details><summary>Pendências de preenchimento{documentoConfirmado ? ` (${confirmado.pendencias.length})` : " · Aguardando confirmação"}</summary>
        {documentoConfirmado && <>
        <p>A verificação considera o último salvamento. Os cálculos são atualizados automaticamente assim que os dados necessários estão preenchidos.</p>
        {confirmado.pendencias.length ? <PendenciasPreenchimento ciclo={confirmado} onCorrigir={somenteLeitura ? undefined
          : p => void irAoRequisito(localizarPendencia(p, confirmado).destino, false)} />
          : <p>Nenhuma pendência de preenchimento no documento salvo.</p>}</>}
      </details>
      {!documentoConfirmado && <p role="status">Aguardando confirmação do salvamento para atualizar as pendências de preenchimento.</p>}
      <p>Esta contagem não inclui todos os requisitos dos cálculos. Mesmo sem pendências de preenchimento, alguns resultados podem continuar pendentes.</p>
      <button onClick={() => setConsultaAberta(true)}>Consultar requisitos dos cálculos</button>
    </section>
    </div></div>
  </section></ExpansaoInsumos.Provider></ContextoLeituraAgricola.Provider>;
}

function Selecao({ rotulo, valor, opcoes, onChange, rotuloVisivel, campo, ajuda }: { campo?: string; rotulo: string; valor: string; opcoes: Record<string, string>; onChange: (v: string) => void; rotuloVisivel?: string; ajuda?: ReactNode }) {
  const id = useRef(crypto.randomUUID());
  if (ajuda) return <div className="mt-select-field"><div className="mt-factor-heading"><label id={id.current} htmlFor={`${id.current}-select`}>{rotuloVisivel ?? rotulo}</label>{ajuda}</div><SelectAgricola id={`${id.current}-select`} data-requisito-campo={campo} aria-label={rotuloVisivel ? rotulo : undefined} aria-labelledby={rotuloVisivel ? undefined : id.current} value={valor} onChange={e => onChange(e.target.value)}>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}</SelectAgricola></div>;
  return <label><span id={id.current}>{rotuloVisivel ?? rotulo}</span><SelectAgricola data-requisito-campo={campo} aria-label={rotuloVisivel ? rotulo : undefined} aria-labelledby={rotuloVisivel ? undefined : id.current} value={valor} onChange={e => onChange(e.target.value)}>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}</SelectAgricola></label>;
}
function medidaResumida(medida?: Medida, unidadePadrao = "") {
  const valor = formatarDecimal(medida?.valor);
  if (!valor) return "não informado";
  const unidade = unidadeHumana(medida?.unidade || unidadePadrao);
  return unidade === "%" ? `${valor}%` : `${valor} ${unidade}`.trim();
}

function CampoMedida({ rotulo, medida, onChange, unidadesPermitidas, unidadeCompacta, campo, positivo = false, maximo, pendente, descricaoId, areaSafraHa }: { campo?: string; rotulo: string; medida: Medida; onChange: (v: Medida) => void; unidadesPermitidas?: string[]; unidadeCompacta?: boolean; positivo?: boolean; maximo?: number; pendente?: boolean; descricaoId?: string; areaSafraHa?: string }) {
  return <div className="mt-measure"><CampoDecimal nome={rotulo} campo={campo} valor={medida.valor} escala={medida.escala}
    positivo={positivo} maximo={maximo} pendente={pendente} descricaoId={descricaoId} unidade={unidadeHumana(medida.unidade)} alterar={valor => onChange({ ...medida, valor })} />
    {unidadesPermitidas ? <SeletorUnidade campo={campo ? `${campo.replace(/\.valor$/, "")}.unidade` : undefined}
      rotulo={`Unidade de ${rotulo.toLocaleLowerCase()}`} compacto={unidadeCompacta} medida={medida} opcoes={unidadesPermitidas}
      areaSafraHa={areaSafraHa} onChange={onChange} /> : <span>{unidadeHumana(medida.unidade)}</span>}
    </div>;
}
type CampoMedidaContexto = "irrigacaoMmAno" | "profundidadeRaizM" | "nitrogenioAbsorvidoCulturaKgNHa"
  | "fracaoMateriaSecaManual"
  | "fracaoResiduosRemovida" | "areaQueimadaHa" | "fracaoAreaRenovadaAnualmente" | "perdaCarbonoSoloTC"
  | "relacaoCnMateriaOrganicaSolo";
type DefinicaoMedidaContexto = { campo: CampoMedidaContexto; rotulo: string; unidade: string; unidades: string[]; ajuda: string };
const definicoesMedidaContexto: DefinicaoMedidaContexto[] = [
  { campo: "irrigacaoMmAno", rotulo: "Irrigação anual", unidade: "mm/ano", unidades: ["mm/ano"], ajuda: "A água registrada em Insumos agrícolas → Irrigação preenche este valor automaticamente. Se você não lançou a água nos insumos, informe a lâmina anual aqui, sem incluir a chuva. Use zero quando souber que não houve irrigação." },
  { campo: "profundidadeRaizM", rotulo: "Profundidade efetiva de raiz", unidade: "m", unidades: ["m", "cm"], ajuda: "É a profundidade do solo explorada pelas raízes da cultura para absorver água e nutrientes. Informe o valor que representa a cultura e o solo avaliados, na unidade escolhida: 0,6 m equivale a 60 cm. O dado é usado para estimar a lixiviação de nitrato, a perda de nitrogênio pela água que atravessa o solo." },
  { campo: "nitrogenioAbsorvidoCulturaKgNHa", rotulo: "Nitrogênio absorvido pela cultura", unidade: "kg N/ha", unidades: ["kg N/ha"], ajuda: "É a quantidade de nitrogênio incorporada pela cultura por hectare, em kg de N/ha. Representa a absorção pelas plantas, não a dose de fertilizante aplicada. Use um dado técnico da cultura avaliada; o cálculo de lixiviação de nitrato considera esse valor no balanço de nitrogênio." },
  { campo: "fracaoMateriaSecaManual", rotulo: "Fração manual de matéria seca", unidade: "fracao", unidades: ["fracao", "%"], ajuda: "É a proporção da produção colhida que permanece após retirar a água. Informe conforme a análise da cultura: 0,3 na unidade fração equivale a 30% de matéria seca. O sistema usa essa proporção para converter produção fresca em seca. Zero retoma a referência quando ela existe; sem referência válida, informe um valor maior que zero." },
  { campo: "fracaoResiduosRemovida", rotulo: "Fração de resíduos removida", unidade: "fracao", unidades: ["fracao", "%"], ajuda: "É a parte dos resíduos da cultura retirada da área, em vez de permanecer no solo. Por exemplo, 0,25 ou 25% indica a remoção de um quarto dos resíduos. Use de 0 a 1 na unidade fração ou de 0 a 100 em %. Zero declara que nenhum resíduo foi removido; vazio significa dado não informado." },
  { campo: "areaQueimadaHa", rotulo: "Área efetivamente queimada", unidade: "ha", unidades: ["ha"], ajuda: "É a superfície atingida pela queima de biomassa, em hectares. Ela deve corresponder à área realmente queimada, que pode ser menor que a área cultivada. Use o registro de ocorrência de queima para informar os dados ou declarar Não ocorreu." },
  { campo: "fracaoAreaRenovadaAnualmente", rotulo: "Fração da área renovada por ano", unidade: "fracao", unidades: ["fracao", "%"], ajuda: "É a proporção da área da cultura renovada em um ano. O valor 1 ou 100% representa toda a área; 0,25 ou 25% representa um quarto. O padrão do método é 1. Zero declara ausência de renovação anual e participa dos cálculos de nitrogênio dos resíduos." },
  { campo: "perdaCarbonoSoloTC", rotulo: "Perda de carbono do solo", unidade: "t C", unidades: ["t C", "t C/ha", "kg C", "kg C/ha"], ajuda: "É a quantidade de carbono orgânico perdida pelo solo no período avaliado, usada para estimar o nitrogênio liberado da matéria orgânica. Selecione a unidade do dado: t C e kg C são totais da área; t C/ha e kg C/ha são valores por hectare. Informe carbono, não massa de CO₂. Zero declara perda nula; vazio mantém o dado ausente." },
  { campo: "relacaoCnMateriaOrganicaSolo", rotulo: "Relação C/N da matéria orgânica", unidade: "C/N", unidades: ["C/N", "razao"], ajuda: "É a razão entre as quantidades de carbono e nitrogênio da matéria orgânica do solo. Por exemplo, C/N igual a 10 representa 10 partes de carbono para 1 de nitrogênio. Informe a razão numérica, sem unidade de massa nem porcentagem. Ela permite estimar o nitrogênio liberado a partir da perda de carbono do solo." },
];
const medidaVazia = (unidade: string): Medida => ({ valor: "", unidade, escala: 6 });

function CampoContextoMedida({ contexto, definicao, alterar }: { contexto: ContextoAmbientalCiclo; definicao: DefinicaoMedidaContexto; alterar: (proximo: ContextoAmbientalCiclo) => void }) {
  const medida = contexto[definicao.campo] ?? medidaVazia(definicao.unidade);
  function alterarMedida(proximo: Medida) { alterar({ ...contexto, [definicao.campo]: proximo }); }
  return <div className="mt-cycle-context-field">
    <div className="mt-factor-heading"><strong>{definicao.rotulo}</strong><AjudaContextual sobre={definicao.rotulo}>{definicao.ajuda}</AjudaContextual></div>
    <CampoMedida campo={definicao.campo} rotulo={`${definicao.rotulo} (${unidadeHumana(medida.unidade)})`} medida={medida} unidadeCompacta unidadesPermitidas={definicao.unidades.length > 1 ? definicao.unidades : undefined}
      pendente={!!contexto[definicao.campo]} maximo={medida.unidade === "%" ? 100 : medida.unidade === "fracao" ? 1 : undefined} onChange={alterarMedida} />
  </div>;
}

const tiposResiduoQueimado: Record<string, string> = { "": "Não informar resíduo", WHEAT_RESIDUES: "Resíduos de trigo", MAIZE_RESIDUES: "Resíduos de milho", RICE_RESIDUES: "Resíduos de arroz", SUGARCANE: "Cana-de-açúcar", OTHER_CROPS: "Outras culturas" };

/** Formulário dos dados que pertencem ao Ciclo; chuva, argila e Corg seguem a Revisão/Talhão. */
export function ContextoAmbientalCicloForm({ agua, abrirIrrigacao, contexto, alterar, contextoCarbono, alterarCarbono, grupo, contextoReferencia, culturaCodigo }: { agua?: Irrigacao; abrirIrrigacao?: () => void; contextoReferencia?: Inventario["revisao"]["contexto"]; culturaCodigo?: string; grupo?: GrupoAmbiental; contexto: ContextoAmbientalCiclo; alterar: (proximo: ContextoAmbientalCiclo) => void;
  contextoCarbono?: ContextoCarbonoCiclo; alterarCarbono?: (proximo: ContextoCarbonoCiclo) => void }) {
  if (grupo === "PRODUCAO") return <ProducaoFatores ambiente={contexto} carbono={contextoCarbono} contexto={contextoReferencia} culturaCodigo={culturaCodigo} alterar={alterar} alterarCarbono={alterarCarbono} />;
  if (grupo) {
    const parametros: Parametro[] = definicoesMedidaContexto.filter(d => d.campo !== "areaQueimadaHa" && grupoAmbientalDoCampo(d.campo) === grupo).map(d => {
      if (d.campo === "irrigacaoMmAno" && agua) return parametroIrrigacao(agua, contexto.irrigacaoMmAno?.valor, abrirIrrigacao);
      const renovacao = d.campo === "fracaoAreaRenovadaAnualmente" ? renovacaoEfetiva(contexto) : undefined;
      return {
        id: d.campo, rotulo: d.rotulo,
        valor: renovacao ? `${formatarDecimal(renovacao.valor) || "Pendente"} ${unidadeHumana(renovacao.unidade)}` : valorParametro(contexto[d.campo], unidadeHumana(d.unidade)),
        fonte: renovacao ? renovacao.origem : "Dado agrícola do Ciclo",
        erro: renovacao ? renovacao.erro : erroMedidaParametro(contexto[d.campo], "", false, contexto[d.campo]?.unidade === "%" ? 100 : d.unidade === "fracao" ? 1 : undefined),
        editor: renovacao ? <RenovacaoFatores contexto={contexto} alterar={alterar}/> : <CampoContextoMedida contexto={contexto} definicao={d} alterar={alterar} />,
      };
    });
    return <EditorParametros parametros={parametros} ajuda="Escolha um dado para conferir valor e unidade. Campos vazios continuam pendentes quando exigidos pelo cálculo." />;
  }
  return <section className="mt-cycle-context" aria-label="Dados ambientais do Ciclo">
    <div className="mt-factor-heading"><h3>Dados ambientais do Ciclo</h3><AjudaContextual sobre="Dados ambientais do Ciclo">São informações sobre água, solo, resíduos e produção que os cálculos ambientais podem exigir. Informe cada dado com a unidade e a área de referência indicadas. Um campo vazio continua sem informação; use zero apenas quando esse valor for conhecido e permitido pelo campo.</AjudaContextual></div>
    <ProducaoFatores ambiente={contexto} carbono={contextoCarbono} contexto={contextoReferencia} culturaCodigo={culturaCodigo} alterar={alterar} alterarCarbono={alterarCarbono} />
    <div className="mt-form-grid">
      {definicoesMedidaContexto.filter(d => d.campo !== "areaQueimadaHa" && d.campo !== "fracaoMateriaSecaManual" && (!grupo || grupoAmbientalDoCampo(d.campo) === grupo)).map(definicao => definicao.campo === "fracaoAreaRenovadaAnualmente" ? <RenovacaoFatores key={definicao.campo} contexto={contexto} alterar={alterar}/> : <CampoContextoMedida key={definicao.campo} contexto={contexto} definicao={definicao} alterar={alterar} />)}
    </div>

  </section>;
}

/** Dados de Carbono que pertencem ao Ciclo e não ao contexto congelado da Revisão/Talhão. */
export function ContextoCarbonoCicloForm({ contexto, alterar, grupo }: { grupo?: GrupoAmbiental; contexto: ContextoCarbonoCiclo; alterar: (proximo: ContextoCarbonoCiclo) => void }) {
  const { somenteLeitura } = useContext(ContextoEditorParametros);
  const taxa = contexto.lucBrluc?.taxa ?? medidaVazia("tCO2/ha/ano");
  return <section className="mt-cycle-carbon" aria-label="Dados de Carbono do Ciclo">
    {grupo !== "LUC" && <><div className="mt-factor-heading"><h3>Carbono da matéria seca</h3><AjudaContextual sobre="Fração de carbono da matéria seca">É a proporção de carbono presente na massa da cultura após retirar a água. O padrão é 47,50% de carbono na matéria seca. Informe zero para usar esse padrão. A produção colhida e sua fração de matéria seca são informadas em Produção e carbono.</AjudaContextual></div><CampoDecimal nome="Fração de carbono da matéria seca" campo="fracaoCarbonoMateriaSeca" valor={contexto.fracaoCarbonoMateriaSeca?.valor} unidade={contexto.fracaoCarbonoMateriaSeca?.unidade || "fracao"} maximo={contexto.fracaoCarbonoMateriaSeca?.unidade === "%" ? 100 : 1} pendente={!!contexto.fracaoCarbonoMateriaSeca} alterar={valor => alterar({ ...contexto, fracaoCarbonoMateriaSeca: { ...(contexto.fracaoCarbonoMateriaSeca ?? medidaVazia("fracao")), valor } })} /></>}
    {grupo !== "PRODUCAO" && <section aria-label="Mudança de uso da terra"><div className="mt-factor-heading"><h4>Mudança de uso da terra · BRLUC</h4><AjudaContextual sobre="Taxa externa de mudança de uso da terra">É a emissão anual de CO₂ por hectare atribuída à mudança de uso da terra, obtida em uma referência externa, como BRLUC. Informe a taxa em tCO₂/ha/ano. Use zero para declarar uma taxa nula. Se deixar em branco, o cálculo ficará pendente. O sistema usa a taxa anual integral, sem dividir pelos dias do Ciclo.</AjudaContextual></div>
      <p>Base anual integral · sem rateio pela duração do Ciclo.</p>
      <fieldset disabled={somenteLeitura}><legend className="mt-sr-only">Dados da taxa externa de mudança de uso da terra</legend>
      <div className="mt-form-grid">
        <CampoDecimal campo="lucBrluc.taxa" nome="Taxa anual de LUC (tCO₂/ha/ano)" valor={taxa.valor} escala={taxa.escala} unidade="tCO₂/ha/ano" pendente obrigatorio recolherInstrucao mensagemAusente="Informe a taxa externa anual; ausência não equivale a zero." alterar={valor => alterar({ ...contexto, lucBrluc: { ...contexto.lucBrluc, taxa: { ...taxa, valor } } })} />
      </div></fieldset>
    </section>}
  </section>;
}
function Producao({ documento, inventario, alterar, confirmado, totalConfirmado }: { documento: DocumentoAgricola; inventario: Inventario; alterar: (d: DocumentoAgricola) => void; confirmado: boolean; totalConfirmado?: Medida }) {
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
  return <><div className="mt-factor-heading"><h4>{modo === "CONSOLIDADA" ? "Produção total colhida no Ciclo" : "Produção total colhida por Talhão"}</h4><AjudaContextual sobre="produção total colhida">É a massa fresca total colhida neste Ciclo ou em cada Talhão, em kg ou t. Produtividade é a quantidade por hectare: por exemplo, 3 t/ha em 2 ha correspondem a 6 t de produção total. Na fonte distribuída, informe o que foi colhido em cada Talhão, sem repetir o total do Ciclo.</AjudaContextual></div><span className="mt-sr-only" id={ajudaId}>Produção total colhida em kg ou t.</span>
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
        <p role="status">{!confirmado ? "Aguardando confirmação do salvamento para atualizar a produção total." : totalConfirmado?.valor ? `Produção total: ${formatarDecimal(totalConfirmado.valor)} ${totalConfirmado.unidade}` : "Produção total aguardando preenchimento e salvamento das parcelas."}</p>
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
  return <section data-requisito-campo="areasTalhoes" tabIndex={-1} className="mt-area-distribution"><div className="mt-factor-heading"><h3>Talhões participantes</h3><AjudaContextual sobre="áreas dos Talhões">São os Talhões usados por esta cultura e a área efetivamente ocupada em cada um, em hectares. Um Ciclo pode usar apenas parte de um Talhão. Distribua a área manualmente: a soma das parcelas deve ser igual à área total informada para o Ciclo.</AjudaContextual></div>
    <div className="mt-form-grid">{talhoes.map(t => <div data-talhao-id={t.id} key={t.id} className="mt-area-parcel">
      <div className="mt-territory-options"><label><InputAgricola type="checkbox" disabled={!contexto.talhoes.some(atual => atual.id === t.id)} checked={documento.talhaoIds.includes(t.id)} onChange={e => selecionar(t.id, e.target.checked)} />{t.nome}</label></div>
      {t.area && <small>Área disponível: {formatarDecimal(t.area)} ha</small>}
      {!documento.talhaoIds.includes(t.id) && idsComDados.includes(t.id) && <><p>Fora dos participantes. Os dados permanecem salvos até sua remoção explícita.</p><BotaoAgricola onClick={() => setRemover(t.id)}>Remover dados de {t.nome}</BotaoAgricola></>}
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
  const selecaoDireta = !!documento.safra;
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
  const talhao = documento.safra && contexto.talhoes.find(t => t.id === documento.talhaoIds[0]);
  if (talhao && ids.length === 1) {
    const recorte = etapa.fonte.modo === "DISTRIBUIDA" ? etapa.recortes?.[0] ?? vazio(talhao.id) : undefined;
    return <div className="mt-stage-source" data-talhao-id={talhao.id}>
      {etapa.declaracao === "INFORMADO" || (recorte?.entradas.length ?? etapa.entradas.length) > 0
        ? <ListaEntradas selecaoDireta tipoEtapa={etapa.tipo} escopo={talhao.nome} entradas={recorte?.entradas ?? etapa.entradas} contexto={contexto}
          alterar={entradas => recorte ? atualizar({ ...recorte, declaracao: "INFORMADO", entradas }) : alterar({ ...etapa, entradas })} />
        : <p>{declaracoes[etapa.declaracao]}</p>}
      <DetalheInsumo id={`solo:${etapa.id}`} titulo="Consultar referência de pH">
        <PhResumo contexto={contexto} soloTalhao={recorte && talhao.solo} />
      </DetalheInsumo>
    </div>;
  }
  return <div className="mt-stage-source">
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <Selecao campo="fonte.modo" rotulo="Fonte territorial" valor={etapa.fonte.modo} opcoes={{ CONSOLIDADA: "Valor consolidado do Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} onChange={v => { if (v !== etapa.fonte.modo) setTroca(v as ModoFonte); }} />}
    {etapa.fonte.modo === "CONSOLIDADA" ? <ListaEntradas selecaoDireta={selecaoDireta} tipoEtapa={etapa.tipo} escopo={`${etapa.nome || etapasAgricolas[etapa.tipo]} · Ciclo consolidado`} entradas={etapa.entradas} contexto={contexto} alterar={entradas => alterar({ ...etapa, entradas })} />
      : <><p>Preencha as aplicações de cada Talhão ou declare Não ocorreu.</p>{!documento.talhaoIds.length && <p>Selecione os Talhões no Perfil produtivo.</p>}
        {ids.map(id => {
          const nome = contexto.talhoes.find(t => t.id === id)?.nome ?? "Talhão fora do contexto";
          const recorte = etapa.recortes?.find(r => r.talhaoId === id) ?? vazio(id);
          return <section data-talhao-id={id} className="mt-stage-parcel" aria-label={`Recorte ${nome}`} key={id}><h3>{nome}</h3>
            {!documento.talhaoIds.includes(id) && <p>Fora dos participantes. Reselecione o Talhão ou remova seus dados no Perfil produtivo.</p>}
            <Selecao campo="declaracao" rotulo="Situação do recorte" valor={recorte.declaracao} opcoes={declaracoes} onChange={v => atualizar({ ...recorte, declaracao: v as Declaracao })} />
            {(recorte.declaracao === "INFORMADO" || recorte.entradas.length > 0) && <ListaEntradas selecaoDireta={selecaoDireta} tipoEtapa={etapa.tipo} escopo={`${etapa.nome || etapasAgricolas[etapa.tipo]} · Talhão ${nome}`} entradas={recorte.entradas} contexto={contexto} alterar={entradas => atualizar({ ...recorte, entradas })} />}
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
const tipoEntradaInicial: Record<TipoEtapa, TipoInsumo> = {
  CORRECAO_SOLO: "CORRETIVO", PLANTIO: "SEMENTE", FERTILIZACAO_BASE: "FERTILIZANTE_MINERAL", FERTILIZACAO_COBERTURA: "FERTILIZANTE_MINERAL",
  IRRIGACAO: "AGUA", DEFENSIVOS: "DEFENSIVO", COLHEITA: "MATERIAL", TRANSPORTE_INTERNO: "MATERIAL",
};
const tiposFertilizacao = ["FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "FERTILIZANTE_FOLIAR", "NUTRIENTE", "VINHACA", "CINZAS_CANA", "TORTA_FILTRO"] as const;
const tiposPorEtapa: Partial<Record<TipoEtapa, readonly TipoInsumo[]>> = {
  CORRECAO_SOLO: ["CORRETIVO", "CINZAS_CANA"], PLANTIO: ["SEMENTE", "MATERIAL"],
  FERTILIZACAO_BASE: tiposFertilizacao, FERTILIZACAO_COBERTURA: tiposFertilizacao,
  IRRIGACAO: ["AGUA"], DEFENSIVOS: ["DEFENSIVO", "ADJUVANTE"],
};
function novaAplicacao(etapa: TipoEtapa): EntradaAgricola {
  return { id: crypto.randomUUID(), produto: "", tipo: tipoEntradaInicial[etapa], quantidade: { valor: "", unidade: etapa === "IRRIGACAO" ? "m3/ha" : "kg/ha", escala: 6 }, declaracao: "INFORMADO" };
}
function ListaEntradas({ entradas, contexto, alterar, escopo, tipoEtapa, selecaoDireta }: { entradas: EntradaAgricola[]; contexto: Inventario["revisao"]["contexto"]; alterar: (entradas: EntradaAgricola[]) => void; escopo: string; tipoEtapa: TipoEtapa; selecaoDireta: boolean }) {
  const adicionarRef = useRef<HTMLButtonElement>(null);
  const listaRef = useRef<HTMLDivElement>(null), novaEntradaId = useRef<string | null>(null);
  useLayoutEffect(() => {
    if (!novaEntradaId.current) return;
    const entrada = listaRef.current?.querySelector<HTMLElement>(`[data-entrada-id="${novaEntradaId.current}"]`);
    const campo = entrada?.querySelector<HTMLElement>('[data-catalogo-inicial], input[data-requisito-campo="produto"], input[data-requisito-campo="produtoCatalogo"]');
    campo?.focus(); campo?.scrollIntoView({ block: "center" }); novaEntradaId.current = null;
  });
  function adicionar() {
    const nova = novaAplicacao(tipoEtapa);
    novaEntradaId.current = nova.id; alterar([...entradas, nova]);
  }
  const ativas = entradas.filter(insumoAtivo);
  return <div ref={listaRef} className="mt-entry-list">{ativas.map((entrada, posicao) => <Entrada key={entrada.id} item={entrada} contexto={contexto} escopo={escopo} posicao={posicao} total={ativas.length}
    tiposSugeridos={selecaoDireta ? tiposPorEtapa[tipoEtapa] ?? [tipoEntradaInicial[tipoEtapa]] : undefined}
    onChange={item => alterar(entradas.map(e => e.id === item.id ? item : e))} onRemover={() => alterar(entradas.filter(e => e.id !== entrada.id))} onMover={direcao => alterar(mover(entradas, ativas, entrada.id, direcao))} focoAposRemover={adicionarRef} />)}
    <div className="mt-entry-add"><BotaoAgricola className={selecaoDireta ? undefined : "mt-primary"} ref={adicionarRef} onClick={adicionar}><IconeInventario nome="plus" />{selecaoDireta ? ativas.length ? "Adicionar outro insumo" : "Adicionar insumo" : "Adicionar entrada"}</BotaoAgricola></div>
  </div>;
}
function ResumoEtapa({ resumo, contexto, etapa }: { resumo?: OverviewEtapa; contexto: Inventario["revisao"]["contexto"]; etapa: EtapaAgricola }) {
  const entradas = [...etapa.entradas, ...(etapa.recortes?.flatMap(r => r.entradas) ?? [])];
  function produto(nome: string) {
    const entrada = entradas.find(e => e.produto === nome);
    return entrada ? rotuloProdutoEntrada(entrada) : nome;
  }
  const regras = { PONDERACAO_POR_MASSA: "Ponderação pela massa aplicada", PONDERACAO_POR_VOLUME: "Ponderação pelo volume aplicado", PRESERVADO_POR_ENTRADA: "Valores preservados por entrada; cada recorte usa seu próprio fator" };
  return <section className="mt-stage-overview" aria-label="Resumo derivado da etapa"><details><summary>Resumo da etapa · produtos, totais e fontes</summary>
    {!resumo ? <p>Aguardando a confirmação do salvamento dos campos atuais.</p> : resumo.situacao === "PENDENTE" ? <p>Confira as pendências da etapa e das áreas para consultar o resumo.</p> : <>
      <p>{resumo.produtos.situacao === "VARIA_POR_TALHAO" ? "Varia por Talhão" : resumo.produtos.situacao === "NAO_OCORREU" ? "Não ocorreu" : resumo.produtos.situacao === "NAO_INFORMADO" ? "Produto comercial não informado" : "Produtos informados"}{resumo.produtos.valores.length > 0 ? ` · ${[...new Set(resumo.produtos.valores.map(produto))].join(", ")}` : ""}</p>
      <dl>{resumo.quantidades.map((q, i) => <div key={`${q.tipo}-${q.medida.unidade}-${i}`}><dt>{tiposEntrada[q.tipo]}</dt><dd>{formatarDecimal(q.medida.valor)} {unidadeHumana(q.medida.unidade)}</dd>
        <dd><small>{q.regra === "PONDERACAO_POR_AREA" ? "Ponderação pela área do Ciclo" : "Soma das quantidades informadas"}</small></dd></div>)}</dl>
      {!!resumo.campos?.length && <dl>{resumo.campos.map(c => <div key={c.codigo}><dt>{c.rotulo}</dt>
        <dd>{c.situacao === "PENDENTE" ? "Confira os dados de composição para completar este resumo." : c.situacao === "SEM_BASE" ? "Sem quantidade aplicada para ponderar." : c.situacao === "VARIA_POR_TALHAO" ? "Varia por Talhão" : c.valor !== null ? `${formatarDecimal(c.valor)} ${unidadeHumana(c.unidade)}` : "Valores informados por entrada"}</dd>
        <dd><small>{regras[c.regra]}</small><details><summary>Valores e fontes considerados</summary><ul>{c.origens.map(o => <li key={o.entradaId}>
          {o.talhaoId ? contexto.talhoes.find(t => t.id === o.talhaoId)?.nome ?? "Talhão fora do contexto" : "Ciclo consolidado"} · {produto(o.produto)}: {o.valor === null ? "Ainda não informado" : c.codigo === "GRUPO_ANIMAL" ? nomesGruposAnimais[o.valor] ?? o.valor : `${formatarDecimal(o.valor)} ${unidadeHumana(c.unidade)}`} · {o.fonte || "Dado manual"}
        </li>)}</ul></details></dd>
      </div>)}</dl>}
      <p>Os resumos descrevem o preenchimento. O cálculo utiliza as aplicações e os fatores próprios de cada recorte.</p>
    </>}
  </details></section>;
}
function ResumoComposicaoAplicacao({ item, contexto }: { item: EntradaAgricola; contexto: Inventario["revisao"]["contexto"] }) {
  if (item.tipo === "VINHACA") return <ResumoVinhaca vinhaca={item.vinhaca} />;
  if (item.tipo === "FERTILIZANTE_ORGANICO") return <>{nomesGruposAnimais[item.esterco?.grupoAnimal ?? ""] || "Grupo animal a informar"} · {tiposEsterco[item.esterco?.grupoAnimal ?? ""]?.[item.esterco?.tipo ?? ""] || "Tipo de esterco a informar"}</>;
  if (item.tipo === "CINZAS_CANA" || item.tipo === "TORTA_FILTRO") return <>{teoresResiduo(item.composicaoResiduo) || "Teores a informar"}</>;
  const conhecida = encontrarComposicaoCatalogada(contexto.catalogos.fertilizantes?.dados ?? [], item.produto);
  const manual = item.mineral?.composicaoManual;
  return <>{conhecida ? `N ${formatarDecimal(conhecida.fracaoNitrogenio * 100)}% · P₂O₅ ${formatarDecimal(conhecida.fracaoP2o5 * 100)}% · K₂O ${formatarDecimal(conhecida.fracaoK2o * 100)}% · catálogo da Revisão`
    : `Composição manual · N ${formatarDecimal(manual?.percentualN) || "a informar"} · P₂O₅ ${formatarDecimal(manual?.percentualP2o5) || "a informar"} · K₂O ${formatarDecimal(manual?.percentualK2o) || "a informar"}`}</>;
}
function teoresResiduo(composicao: EntradaAgricola["composicaoResiduo"]) {
  const teores = [["N", composicao?.percentualN], ["P₂O₅", composicao?.percentualP2o5], ["K₂O", composicao?.percentualK2o]];
  return teores.flatMap(([nome, valor]) => valor ? [`${nome} ${formatarDecimal(valor)}%`] : []).join(" · ");
}
function tipoEntradaVisivel(item: EntradaAgricola) {
  if (item.tipo === "SEMENTE") return materiaisPlantio[item.materialPlantio ?? "SEMENTE"];
  if (item.tipo === "DEFENSIVO" && item.classeDefensivo) return classesDefensivo[item.classeDefensivo];
  return tiposEntrada[item.tipo];
}
function Entrada({ item, contexto, posicao, total, onChange, onRemover, onMover, focoAposRemover, escopo, tiposSugeridos }: { item: EntradaAgricola; contexto: Inventario["revisao"]["contexto"]; posicao: number; total: number; onChange: (item: EntradaAgricola) => void; onRemover: () => void; onMover: (d: number) => void; focoAposRemover: React.RefObject<HTMLElement>; escopo: string; tiposSugeridos?: readonly TipoInsumo[] }) {
  const { abertas, alternar } = useContext(ExpansaoInsumos);
  const aberta = abertas[item.id] ?? (!item.produto || item.quantidade.valor === "" || item.declaracao === "AUSENTE");
  const quantidadeAusente = item.quantidade.valor === "";
  const quantidadeInvalida = !quantidadeAusente && !!erroDecimal(item.quantidade.valor, { escala: item.quantidade.escala });
  const unidades = unidadesAplicacao(item.tipo, item.materialPlantio, item.referenciaIcv);
  const unidadeForaDaReferencia = !!item.referenciaIcv && !unidades.includes(item.quantidade.unidade);
  const campos = useRef<HTMLDivElement>(null);
  const resumoRef = useRef<HTMLElement>(null), movendo = useRef(false);
  useLayoutEffect(() => {
    if (movendo.current) { resumoRef.current?.focus(); resumoRef.current?.scrollIntoView({ block: "center" }); movendo.current = false; }
  });
  function atualizar(proxima: EntradaAgricola) { onChange({ ...proxima, declaracao: "INFORMADO" }); }
  function moverEntrada(direcao: number) { movendo.current = true; onMover(direcao); }
  return <section data-entrada-id={item.id} className="mt-entry" aria-label={`Entrada ${posicao + 1}`}><details open={aberta} onToggle={e => alternar(item.id, e.currentTarget.open)}>
    <summary ref={resumoRef}><span className="mt-entry-number" aria-hidden="true">{posicao + 1}</span><div className="mt-entry-title"><strong>{rotuloProdutoEntrada(item) || "Escolher produto"}</strong><small>{tipoEntradaVisivel(item)} · {quantidadeAusente ? "Quantidade a informar" : `${formatarDecimal(item.quantidade.valor)} ${unidadeHumana(item.quantidade.unidade)}${quantidadeInvalida ? " · Quantidade inválida" : ""}`} · {declaracoes[item.declaracao]}</small></div>
      <span className="mt-entry-status">{quantidadeAusente ? "Sem quantidade" : quantidadeInvalida ? "Conferir quantidade" : "Dose informada"}</span><IconeInventario nome="chevron" /></summary>
    <div className="mt-entry-fields" ref={campos}><ProdutoDaEntrada item={item} contexto={contexto} alterar={atualizar} tiposSugeridos={tiposSugeridos}
      focoQuantidade={() => campos.current?.querySelector<HTMLInputElement>('[data-requisito-campo="quantidade.valor"]') ?? null} />
    <div className="mt-form-grid mt-entry-quantity">
      <CampoMedida campo="quantidade.valor" rotulo="Quantidade" medida={item.quantidade} unidadeCompacta unidadesPermitidas={[...new Set([item.quantidade.unidade, ...unidades])]} onChange={quantidade => atualizar({ ...item, quantidade })} />
      {unidadeForaDaReferencia && <small className="mt-field-error">Escolha uma unidade compatível com o produto selecionado.</small>}
    </div>
    {["FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "VINHACA", "CINZAS_CANA", "TORTA_FILTRO"].includes(item.tipo) &&
      <DetalheInsumo key={item.tipo} id={`${item.id}:composicao${tiposSugeridos ? ":" + item.tipo : ""}`} titulo="Composição do produto"
        inicialAberto={!!tiposSugeridos && item.tipo !== "FERTILIZANTE_MINERAL"} resumo={<ResumoComposicaoAplicacao item={item} contexto={contexto} />}>
        <AplicacaoAgricola produtoSelecionado nomearEstercoPeloTipo={!!tiposSugeridos} item={item} contexto={contexto} alterar={atualizar} />
      </DetalheInsumo>}
    {["FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "CORRETIVO"].includes(item.tipo) && <DetalheInsumo id={`${item.id}:metais`} titulo="Teores de metais" resumo={<ResumoTeoresMetaisAplicacao item={item} />}>
      <TeoresMetaisAplicacao item={item} escopo={`Entrada ${posicao + 1} · ${escopo}`} alterar={atualizar} />
    </DetalheInsumo>}
    {(item.tipo === "DEFENSIVO" || !!item.pestLci?.length) && <DetalheInsumo id={`${item.id}:pestlci`} titulo="Resultados externos PestLCI" resumo={item.pestLci?.length ? `${item.pestLci.length} ${item.pestLci.length === 1 ? "substância registrada" : "substâncias registradas"}` : "Substâncias e resultados a informar"}>
      <PestLciEntrada item={item} alterar={atualizar} />
    </DetalheInsumo>}
    <div className="mt-entry-actions">
      {total > 1 && <div className="mt-entry-order" role="group" aria-label={`Ordem da entrada ${posicao + 1}`}><span>Posição {posicao + 1} de {total}</span><div>
        <BotaoAgricola aria-label={`Subir entrada ${posicao + 1}`} disabled={posicao === 0} onClick={() => moverEntrada(-1)}><IconeInventario nome="up" />Subir</BotaoAgricola>
        <BotaoAgricola aria-label={`Descer entrada ${posicao + 1}`} disabled={posicao === total - 1} onClick={() => moverEntrada(1)}><IconeInventario nome="down" />Descer</BotaoAgricola>
      </div></div>}
      <div className="mt-entry-remove"><ConfirmarRemocao rotulo="Remover entrada" confirmacao="Confirmar remoção da entrada" focoAposRemover={focoAposRemover} descricao={`A entrada ${posicao + 1} “${rotuloProdutoEntrada(item) || "Produto não informado"}” e seus dados serão retirados deste rascunho. A remoção será salva automaticamente.`} onRemover={onRemover} /></div>
    </div>
    </div></details></section>;
}
function mover<T extends { id: string }>(itens: T[], visiveis: T[], id: string, direcao: number) {
  const posicao = visiveis.findIndex(i => i.id === id);
  const vizinho = visiveis[posicao + direcao];
  if (posicao < 0 || !vizinho) return itens;
  const origem = itens.indexOf(visiveis[posicao]), destino = itens.indexOf(vizinho);
  const copia = [...itens]; [copia[origem], copia[destino]] = [copia[destino], copia[origem]]; return copia;
}
function resumoContextoAmbiental(contexto?: ContextoAmbientalCiclo, carbono?: ContextoCarbonoCiclo, referencia?: Inventario["revisao"]["contexto"], culturaCodigo?: string, agua?: Irrigacao, grupo?: GrupoAmbiental) {
  if (!contexto) contexto = {};
  const medidas = definicoesMedidaContexto.filter(d => d.campo !== "fracaoMateriaSecaManual").flatMap(definicao => {
    if (definicao.campo === "irrigacaoMmAno" && agua) return [`Irrigação anual: ${laminaAnual(agua)} · ${textoReferencia(agua.fonte)}`];
    if (definicao.campo === "fracaoAreaRenovadaAnualmente") {
      if (grupo && grupo !== "SOLO") return [];
      const d = renovacaoEfetiva(contexto!);
      return [`${definicao.rotulo}: ${d.erro ? "pendente" : `${formatarDecimal(d.valor)} ${unidadeHumana(d.unidade)}`} · ${d.origem}`];
    }
    const medida = contexto[definicao.campo];
    const fonte = contexto.origens?.[definicao.campo];
    return medida ? [`${definicao.rotulo}: ${medidaResumida(medida, definicao.unidade)}${fonte ? ` · ${textoReferencia(fonte)}` : ""}`] : [];
  });
  const textos = (["tipoResiduoQueimado"] as const).flatMap(campo => {
    const valor = contexto[campo], fonte = contexto.origens?.[campo];
    const nome = "Tipo de resíduo queimado";
    const rotulo = tiposResiduoQueimado[valor || ""];
    return valor || fonte ? [`${nome}: ${rotulo || "Opção não reconhecida"} · ${textoReferencia(fonte) || "Dado agrícola do Ciclo"}`] : [];
  });
  const baseProducao = !grupo || grupo === "PRODUCAO" ? ["Base da produção: massa fresca colhida"] : [];
  const seco = fracaoEfetivaProducao("fracaoMateriaSecaManual", contexto, carbono ?? {}, referenciaMateriaSeca(referencia, culturaCodigo));
  const fracaoC = fracaoEfetivaProducao("fracaoCarbonoMateriaSeca", contexto, carbono ?? {}, "0.475");
  const carbonoResumo = referencia || contexto.fracaoMateriaSecaManual || carbono?.fracaoCarbonoMateriaSeca ? [
    `Matéria seca efetiva: ${seco.erro ? "pendente" : `${formatarDecimal(seco.valor)} fração`} · ${seco.origem}${seco.erro ? ` · ${seco.erro}` : ""}`,
    `Carbono efetivo: ${fracaoC.erro ? "pendente" : `${formatarDecimal(fracaoC.valor)} fração`} · ${fracaoC.origem}${fracaoC.erro ? ` · ${fracaoC.erro}` : ""}`,
  ] : [];
  const luc = carbono?.lucBrluc;
  const lucResumo = luc
    ? [`Taxa anual de LUC: ${medidaResumida(luc.taxa, "tCO2/ha/ano")}`] : [];
  return [...baseProducao, ...medidas, ...textos, ...carbonoResumo, ...lucResumo];
}
function RevisaoResumida({ documento, agua, inventario, onEditar }: { documento: DocumentoAgricola; agua?: Irrigacao; inventario: Inventario; onEditar?: (destino: DestinoRequisito, chave: string) => void }) {
  function editar(chave: string, rotulo: string, secao: string, campo = "", etapaId: string | null = null, entradaId: string | null = null, talhaoId: string | null = null) {
    return onEditar && <button type="button" className="mt-review-edit" data-revisao-editar={chave} onClick={() => onEditar({ secao, campo, etapaId, entradaId, talhaoId }, chave)}>{rotulo}<IconeInventario nome="arrow" /></button>;
  }
  const cultura = inventario.revisao.contexto.catalogos.culturas.dados.find(c => c.codigo === documento.culturaCodigo);
  const nomeTalhao = (id: string) => inventario.revisao.contexto.talhoes.find(t => t.id === id)?.nome || "Talhão fora do contexto";
  const produtividade = documento.safra?.produtividade;
  const comTalhoes = inventario.revisao.modoTerritorial === "COM_TALHOES";
  return <section className="mt-review-summary" aria-label="Dados deste Ciclo">
    <section aria-label="Perfil produtivo na revisão"><div className="mt-review-row mt-review-section-head"><h3>Perfil produtivo</h3>{editar("producao", produtividade ? "Editar produtividade" : "Editar produção", "CULTURA", "producao")}</div>
      <dl className="mt-review-facts mt-review-profile">
        <div><dt>Cultura</dt><dd>{rotuloCultura(documento.culturaCodigo, cultura?.nome || documento.culturaCodigo) || "Cultura pendente"}</dd></div>
        <div><dt>Período</dt><dd>{documento.dataInicial ? dataCivil(documento.dataInicial) : "Início pendente"} a {documento.dataFinal ? dataCivil(documento.dataFinal) : "Fim pendente"}</dd></div>
        <div><dt>Área do Ciclo</dt><dd>{documento.area.valor === "" ? "Área a informar" : `${formatarDecimal(documento.area.valor)} ${unidadeHumana(documento.area.unidade)}`}</dd></div>
        {produtividade
          ? <div><dt>Produtividade do Talhão</dt><dd>{produtividade.valor ? `${formatarDecimal(produtividade.valor)} ${produtividade.unidade}` : "Produtividade a informar"}</dd></div>
          : <div><dt>Produção colhida</dt><dd>{documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Distribuída nos Talhões" : documento.producao.valor === "" ? "Produção a informar" : `${formatarDecimal(documento.producao.valor)} ${unidadeHumana(documento.producao.unidade)}`}</dd></div>}
      </dl>
    </section>
    <section aria-label="Etapas e aplicações na revisão"><div className="mt-review-row mt-review-section-head"><h3>Etapas e aplicações</h3>{editar("etapas", "Editar etapas", "ETAPAS", "etapas")}</div>
      {!documento.etapas.some(etapaAtiva) && <p>Nenhuma etapa informada.</p>}
      <div className="mt-review-stages">{documento.etapas.filter(etapaAtiva).map(etapa => {
        const quantidade = contarAplicacoes(etapa);
        return <section key={etapa.id} className="mt-review-stage" aria-label={`Revisão da etapa ${etapa.nome || etapasAgricolas[etapa.tipo]}`}>
          <div className="mt-review-row"><div><h4>{etapa.nome || etapasAgricolas[etapa.tipo]}</h4><p className="mt-review-meta">{declaracoes[etapa.declaracao]} · {quantidade} {quantidade === 1 ? "aplicação" : "aplicações"} · {etapa.fonte.modo === "DISTRIBUIDA" ? "Por Talhão" : "Ciclo consolidado"}</p></div>{editar(etapa.id, "Editar esta etapa", `ETAPA:${etapa.id}`, "declaracao", etapa.id)}</div>
          {!!etapa.recortes?.length && <ul className="mt-review-parcels" aria-label="Declarações por Talhão">{etapa.recortes.map(recorte => <li key={recorte.talhaoId}><strong>{nomeTalhao(recorte.talhaoId)}</strong><span>{declaracoes[recorte.declaracao]}</span></li>)}</ul>}
          <div className="mt-review-applications">{[{ talhaoId: null, entradas: etapa.entradas }, ...(etapa.recortes ?? [])].flatMap(recorte => recorte.entradas.filter(insumoAtivo).map(entrada => <article className="mt-review-application" key={entrada.id} aria-label={`Revisão da aplicação ${rotuloProdutoEntrada(entrada) || "Produto pendente"}`}>
            <div className="mt-review-row"><strong className="mt-review-product">{rotuloProdutoEntrada(entrada) || "Produto pendente"}</strong>{editar(entrada.id, "Editar esta aplicação", `ETAPA:${etapa.id}`, "quantidade.valor", etapa.id, entrada.id, recorte.talhaoId)}</div>
            <dl className="mt-review-facts mt-review-application-facts">
              <div><dt>Quantidade</dt><dd className={entrada.quantidade.valor === "" ? "mt-review-missing" : undefined}>{entrada.quantidade.valor === "" ? "Quantidade a informar" : `${formatarDecimal(entrada.quantidade.valor)} ${unidadeHumana(entrada.quantidade.unidade)}`}</dd></div>
              <div><dt>Situação</dt><dd>{declaracoes[entrada.declaracao]}</dd></div>
              <div><dt>Origem</dt><dd>{recorte.talhaoId ? nomeTalhao(recorte.talhaoId) : "Ciclo consolidado"}</dd></div>
            </dl>
            <details className="mt-review-details"><summary>Composição e fontes da aplicação</summary><ResumoEntradas entradas={[entrada]} apenasDetalhes /></details>
          </article>))}</div>
        </section>;
      })}</div>
    </section>
    {!comTalhoes && ([
      ["QUEIMA", "Queima de biomassa", "Editar queima", documento.queima?.modo === "DISTRIBUIDA" ? `${documento.queima.recortes.length} ${documento.queima.recortes.length === 1 ? "declaração" : "declarações"} por Talhão` : declaracoes[documento.queima?.consolidada?.declaracao ?? "AUSENTE"], !!documento.queima, <ResumoQueima documento={documento} inventario={inventario} />],
    ] as const).map(([secao, titulo, acao, estado, temDados, resumo]) => <section key={secao}><div className="mt-review-row"><div><h3>{titulo}</h3><p className="mt-review-meta">{estado}</p></div>{editar(secao, acao, secao)}</div>{temDados && <details className="mt-review-details"><summary>Ver declaração e dados</summary>{resumo}</details>}</section>)}
    <section aria-label="Parâmetros ambientais na revisão"><h3>Parâmetros ambientais</h3><div className="mt-review-parameters">{gruposAmbientais.filter(g => comTalhoes || g.id !== "QUEIMA").map(g => {
      if (g.id === "QUEIMA") return <section key={g.id} className="mt-review-parameter">
        <div className="mt-review-row"><div><h4>{g.nome}</h4><p className="mt-review-meta">{resumoGrupoAmbiental(documento, g.id)}</p></div>{editar(g.id, "Editar queima", secaoAmbiental(g.id))}</div>
        {documento.queima && <details className="mt-review-details"><summary>Ver declaração e dados</summary><ResumoQueima documento={documento} inventario={inventario} /></details>}
      </section>;
      const linhas = resumoContextoAmbiental(contextoDoGrupo(documento, g.id), g.id === "PRODUCAO" ? { fracaoCarbonoMateriaSeca: documento.contextoCarbono?.fracaoCarbonoMateriaSeca, fonteFracaoCarbono: documento.contextoCarbono?.fonteFracaoCarbono } : g.id === "LUC" ? { lucBrluc: documento.contextoCarbono?.lucBrluc } : undefined, g.id === "PRODUCAO" ? inventario.revisao.contexto : undefined, documento.culturaCodigo, g.id === "AGUA" ? agua : undefined, g.id);
      return <section key={g.id} className="mt-review-parameter"><div className="mt-review-row"><div><h4>{g.nome}</h4><p className="mt-review-meta">{resumoGrupoAmbiental(documento, g.id, agua)}</p></div>{editar(g.id, `Editar ${g.id === "EROSAO" ? "erosão" : g.nome.toLocaleLowerCase()}`, secaoAmbiental(g.id))}</div>
        {(g.id === "EROSAO" ? !!documento.erosao : g.id === "METAIS" ? !!documento.metais : linhas.length > 0) && <details className="mt-review-details"><summary>Ver dados e fontes de {g.nome.toLocaleLowerCase()}</summary>{g.id === "EROSAO" ? <ResumoErosaoCiclo documento={documento} inventario={inventario} /> : g.id === "METAIS" ? <ResumoMetaisCiclo metais={documento.metais} contextoAmbiental={documento.contextoAmbiental} /> : <ul>{linhas.map(linha => <li key={linha}>{linha}</li>)}</ul>}</details>}
      </section>;
    })}</div></section>
  </section>;
}

function ResumoDocumento({ titulo, documento, agua, inventario, nivel = 3 }: { titulo: string; documento: DocumentoAgricola; agua?: Irrigacao; inventario: Inventario; nivel?: 3 | 4 }) {
  const Titulo = nivel === 3 ? "h3" : "h4", Subtitulo = nivel === 3 ? "h4" : "h5";
  const contexto = inventario.revisao.contexto;
  const talhoes = (ids: string[]) => ids.map(id => contexto.talhoes.find(t => t.id === id)?.nome || `Talhão fora do contexto (${id})`).join(", ") || "nenhum";
  const culturaOriginal = contexto.catalogos.culturas.dados.find(c => c.codigo === documento.culturaCodigo)?.nome || documento.culturaCodigo;
  const cultura = rotuloCultura(documento.culturaCodigo, culturaOriginal) || "Cultura pendente";
  const contextoResumo = resumoContextoAmbiental(documento.contextoAmbiental, documento.contextoCarbono, inventario.revisao.contexto, documento.culturaCodigo, agua);
  return <section className="mt-document-summary" aria-label={titulo}><Titulo>{titulo}</Titulo><p>{documento.nome || "Sem nome"} · {cultura}</p><p>{documento.dataInicial ? dataCivil(documento.dataInicial) : "Início pendente"} a {documento.dataFinal ? dataCivil(documento.dataFinal) : "Fim pendente"}</p>
    <p>Área: {medidaResumida(documento.area)} · {documento.safra
      ? `Produtividade: ${medidaResumida(documento.safra.produtividade)}`
      : documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Produção total: soma dos Talhões"
        : `Produção total: ${medidaResumida(documento.producao)}`}</p>
    <p>{documento.safra ? "Talhão" : "Talhões participantes"}: {talhoes(documento.talhaoIds)}</p>
    {!documento.safra && !!documento.areasTalhoes?.length && <ul>{documento.areasTalhoes.map(p => <li key={p.talhaoId}>Área em {talhoes([p.talhaoId])}: {medidaResumida(p.area)}</li>)}</ul>}
    {!!documento.producaoTerritorial?.parcelas.length && <ul>{documento.producaoTerritorial.parcelas.map(p => <li key={p.talhaoId}>Produção total em {talhoes([p.talhaoId])}: {medidaResumida(p.quantidade)} · {declaracoes[p.declaracao]}</li>)}</ul>}
    {!!documento.ocupacoes?.length && <ul>{documento.ocupacoes.map(o => <li key={`${o.cicloId}/${o.talhaoId}`}>{tiposOcupacao[o.tipo]} · {o.talhaoId ? talhoes([o.talhaoId]) : "Fazenda"}<small> · Ciclo relacionado: {o.cicloId}</small></li>)}</ul>}
    {contextoResumo.length ? <section aria-label="Resumo dos dados ambientais do Ciclo"><Subtitulo className="mt-summary-subtitle">Dados ambientais do Ciclo</Subtitulo><ul>{contextoResumo.map(item => <li key={item}>{item}</li>)}</ul></section>
      : <p>Dados ambientais do Ciclo: nenhum ajuste informado; chuva, argila e Corg usam o contexto da Revisão ou do Talhão.</p>}
    <section aria-label="Resumo de erosão e fósforo"><Subtitulo className="mt-summary-subtitle">Erosão e fósforo para água superficial</Subtitulo><ResumoErosaoCiclo documento={documento} inventario={inventario} /></section>
    <section aria-label="Resumo de metais pesados"><Subtitulo className="mt-summary-subtitle">Metais pesados</Subtitulo><ResumoMetaisCiclo metais={documento.metais} contextoAmbiental={documento.contextoAmbiental} /></section>
    <section aria-label="Resumo da queima"><Subtitulo className="mt-summary-subtitle">Queima de biomassa</Subtitulo><ResumoQueima documento={documento} inventario={inventario} /></section>
    {documento.etapas.filter(etapaAtiva).map(e => <div key={e.id}><strong>{e.nome || etapasAgricolas[e.tipo]} · {declaracoes[e.declaracao]}</strong><p>{e.nome && e.nome !== etapasAgricolas[e.tipo] && `${etapasAgricolas[e.tipo]} · `}{e.fonte.modo === "CONSOLIDADA" ? "Ciclo consolidado" : `Distribuição por Talhão · ${talhoes(e.fonte.talhaoIds)}`}</p>
      {e.fonte.modo === "CONSOLIDADA" ? <p><PhResumo contexto={contexto} /></p> : e.recortes?.map(r => <p key={`ph-${r.talhaoId}`}>{talhoes([r.talhaoId])}: <PhResumo contexto={contexto} soloTalhao={contexto.talhoes.find(t => t.id === r.talhaoId)?.solo} /></p>)}
      <ResumoEntradas entradas={e.entradas} />
      {e.recortes?.map(r => <section key={r.talhaoId}><Subtitulo className="mt-summary-subtitle">{talhoes([r.talhaoId])} · {declaracoes[r.declaracao]}</Subtitulo><ResumoEntradas entradas={r.entradas} /></section>)}
    </div>)}
  </section>;
}
export function ResumoEntradas({ entradas: todas, apenasDetalhes = false }: { entradas: EntradaAgricola[]; apenasDetalhes?: boolean }) {
  const entradas = todas.filter(insumoAtivo);
  if (!entradas.length) return null;
  return <ul>{entradas.map(i => {
    const referencia = produtoIcv(i.referenciaIcv);
    return <li key={i.id}><p>{apenasDetalhes ? tipoEntradaVisivel(i) : `${rotuloProdutoEntrada(i) || "Produto pendente"} · ${medidaResumida(i.quantidade)} · ${tipoEntradaVisivel(i)} · ${declaracoes[i.declaracao]}`}</p>
    {referencia && rotuloProdutoEntrada(i) !== rotuloIcv(referencia) && <p>{rotuloIcv(referencia)}</p>}
    {i.mineral && <><p>Grupo mineral: {grupos[i.mineral.grupo as keyof typeof grupos] || i.mineral.grupo || "ausente"}{i.mineral.densidadeKgM3 ? ` · Densidade: ${formatarDecimal(i.mineral.densidadeKgM3)} kg/m³` : ""}</p>
      {i.mineral.composicaoManual && <p>Composição manual guardada: N {percentualAgricola(i.mineral.composicaoManual.percentualN)}, P₂O₅ {percentualAgricola(i.mineral.composicaoManual.percentualP2o5)}, K₂O {percentualAgricola(i.mineral.composicaoManual.percentualK2o)}{i.mineral.composicaoManual.fonte && ` · Registro histórico: ${textoReferencia(i.mineral.composicaoManual.fonte)}`}</p>}</>}
    {i.esterco && <p>Esterco: {nomesGruposAnimais[i.esterco.grupoAnimal || ""] || i.esterco.grupoAnimal || "Grupo pendente"} · {tiposEsterco[i.esterco.grupoAnimal || ""]?.[i.esterco.tipo || ""] || i.esterco.tipo || "Tipo pendente"}{i.esterco.tipo !== "CATTLE_SLURRY" && ` · Fator sazonal: ${percentualAgricola(i.esterco.fatorSazonalPercentual)}`}{i.esterco.densidadeKgM3 ? ` · Densidade: ${formatarDecimal(i.esterco.densidadeKgM3)} kg/m³` : ""}{i.esterco.percentualN ? ` · N total: ${formatarDecimal(i.esterco.percentualN)}% · ${i.esterco.fonte ? `Registro histórico: ${textoReferencia(i.esterco.fonte)}` : "Dado manual"}` : " · N total não informado"}</p>}
    {i.tipo === "VINHACA" && <ResumoVinhaca vinhaca={i.vinhaca} />}
    {i.composicaoResiduo && <p>{teoresResiduo(i.composicaoResiduo) || "Teores a informar"}</p>}
    <ResumoTeoresMetaisAplicacao item={i} />
    <ResumoPestLci registros={i.pestLci} />
  </li>; })}</ul>;
}

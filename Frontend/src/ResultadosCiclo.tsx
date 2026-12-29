import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal, formatarResultado as numero } from "./formatacaoTrabalho";
import { modoProducao } from "./ProducaoFatores";
import { motivoNaoAplicavel, rotuloFertilizante, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { AjudaContextual } from "./AjudaContextual";
import { useEffect, useRef, useState } from "react";
import { ResumoPrevia, nomeProduto } from "./ResumoPrevia";
import { periodoContribuicao, rotuloPeriodoMetais } from "./periodoMetais";
import { revisoesApi, type ResultadoFinalizado } from "./revisoesApi";
import type { GuardarSaida } from "./Ciclos";
import { ResultadoPestLci } from "./PestLciCiclo";
import type { PestLciResultadoCiclo } from "./ciclosApi";
import {
  ciclosApi,
  estadosCiclo,
  type AmoniaResultadoCiclo,
  type BiomassaQueimadaResultadoCiclo as BiomassaQueimadaResultado,
  type ComposicoesLegadasSnapshot,
  type ReconciliacaoComposicao,
  type ContribuicaoCiclo,
  type DependenciaMotor,
  type Medida,
  type MetaisComposicao,
  type MotorCiclo,
  type AplicacaoNormalizada,
  type OrigemAmbientalSnapshot,
  type OrigemBiomassaSnapshot,
  type OrigemDependenciaSnapshot,
  type OrigemSnapshot,
  type MotorPrevia,
  type PreviaRevisao,
  type ResultadoMotorCiclo,
  type SnapshotCiclo,
} from "./ciclosApi";
import type { CarbonUptakeResultado, Co2FossilResultado, FosforoAguaResultado, LucBrlucResultado, MetaisPesadosResultado } from "./types";
import { ResultadoFosforoAgua, ResultadoMetaisPesados } from "./ErosaoResultados";
import { OrigemOperacoes, ResultadoOperacoes } from "./OperacoesResultados";
import type { OperacoesAgricolasResultado } from "./types";

const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não foi possível consultar os resultados. Verifique a conexão e tente novamente.";
const valorNumerico = (valor: number | Medida | null | undefined) => {
  if (typeof valor === "number" && Number.isFinite(valor)) return valor;
  if (valor && typeof valor === "object" && typeof valor.valor === "string" && valor.valor.trim()) {
    const numerico = Number(valor.valor.replace(",", "."));
    return Number.isFinite(numerico) ? numerico : undefined;
  }
  return undefined;
};
const unidadeMedida = (valor: number | Medida | null | undefined, padrao: string) =>
  valor && typeof valor === "object" && valor.unidade ? normalizarUnidade(valor.unidade) : padrao;
const origemPh = (valor?: string) => (textoReferencia(valor) || "não informada").replace("AJUSTE_BLOCO:", "Ajuste da etapa:").replace("AJUSTE_TALHAO:", "Ajuste do Talhão:").replace("AJUSTE_REVISAO:", "Ajuste da Revisão:").replace("REGIONAL:", "Referência regional:").replace("DADO_NECESSARIO_BLOCO:", "Dado necessário da etapa:").replace("DADO_NECESSARIO_TALHAO:", "Dado necessário do Talhão:").replace("DADO_NECESSARIO_REVISAO:", "Dado necessário da Revisão:");
const climaRotulo: Record<string, string> = { WARM: "Quente", COOL: "Frio", TEMPERATE: "Temperado" };
const nomesMotor: Record<MotorCiclo, string> = { AMONIA: "Amônia", NITRATE_LEACHING: "Lixiviação de nitrato", NO2: "NO₂", N2O_AR: "N₂O",
  BIOMASSA_QUEIMADA: "Queima de biomassa", OPERACOES_AGRICOLAS: "Operações agrícolas", PESTICIDAS_PESTLCI: "PestLCI",
  CARBON_UPTAKE: "Remoção pela produção", CO2_FOSSIL: "CO₂ fóssil", LUC_BRLUC: "Mudança de uso da terra", FOSFORO_AGUA: "Fósforo para água superficial", METAIS_PESADOS: "Metais pesados" };
const rotulosBloqueio: Record<string, string> = {
  CONTRIBUICOES_NAO_VALIDADAS: "Alguns resultados ainda precisam ter seus dados e destinos conferidos. Revise os itens indicados antes de finalizar.",
  MOTORES_DESATUALIZADOS: "Há resultados calculados com dados anteriores, separados dos totais.",
  MAPEAMENTO_PESTLCI_PENDENTE: "O mapeamento de solo e água do PestLCI é incompatível com a referência. Confira os destinos antes de finalizar o Inventário.",
  MAPEAMENTO_DIESEL_BX_PENDENTE: "O resultado anterior de Diesel (BX) precisa ser atualizado para apresentar a quantidade em kg. Confira os dados do Ciclo.",
  CAPACIDADES_NAO_INTEGRADAS: "Alguns cálculos ainda não estão disponíveis neste fluxo. Confira quais itens ficaram de fora antes de usar os resultados.",
  CICLOS_EM_RASCUNHO: "Há Ciclos com dados de preenchimento pendentes.",
  MOTORES_PENDENTES: "Alguns cálculos ainda precisam de dados ou de resultados de outros cálculos. Confira as pendências indicadas.",
  SEM_CONTRIBUICOES_NUMERICAS: "Nenhuma contribuição numérica atual está disponível.",
  MOTOR_COM_ERRO: "Um cálculo não pôde ser concluído com os dados informados. Confira a orientação do resultado e corrija os dados do Ciclo.",
};
const medidasAplicacao: Record<string, string> = { doseKgHa: "Dose (kg produto/ha)", quantidadeKgHa: "Massa (kg/ha)", fracaoNitrogenio: "Teor de N (kg N/kg produto)",
  fracaoP2o5: "Teor de P₂O₅ (kg/kg produto)", fracaoK2o: "Teor de K₂O (kg/kg produto)", kgNHa: "Nitrogênio (kg N/ha)", fatorGNh3PorKgN: "Fator (g NH₃/kg N)",
  tanKgNHa: "Nitrogênio amoniacal total (kg N/ha)", er: "Taxa de emissão (fração)", cApp: "Correção da aplicação (fração)", cx: "Fator combinado (fração)",
  volumeM3Ha: "Volume (m³/ha)", nitrogenioTotalKgNM3: "Teor de N (kg N/m³)", emissaoNh3NKgNHa: "NH₃-N emitido (kg N/ha)",
  percentualN: "Teor de N (%)", nitrogenioTotalKgNHa: "Nitrogênio total normalizado (kg N/ha)",
  quantidadeKg: "Massa do produto aplicada (kg)", nitrogenioKgHa: "Nitrogênio normalizado (kg N/ha)" };

export function situacaoMotor(situacao: string) {
  const rotulos: Record<string, string> = { ATUAL: "Atual", PENDENTE: "Pendente", DESATUALIZADO: "Desatualizado", COM_ERRO: "Com erro", NAO_APLICAVEL: "Não aplicável",
    BLOQUEADO: "Bloqueado", NAO_CALCULADO: "Ainda não calculado" };
  return rotulos[situacao] || "Situação indisponível";
}

export function textoBloqueio(codigo: string) {
  return rotulosBloqueio[codigo] || "Ainda há um impedimento para finalizar os resultados. Confira os itens indicados e resolva as pendências.";
}

const semFiltros = { cicloId: "", motor: "", produto: "" };

function opcoesPrevia(dados: PreviaRevisao) {
  const codigos = new Set(dados.contribuicoes.map(c => c.produtoReferencia).filter((p): p is string => !!p));
  const motores = new Set(dados.motores.map(m => m.motor));
  return {
    ciclos: dados.resumoCiclos.filter(c => c.estado !== "DESCARTADO"),
    motores: Object.entries(nomesMotor).filter(([codigo]) => motores.has(codigo as MotorCiclo)),
    produtos: [...codigos].map(codigo => ({ codigo, nome: nomeProduto(dados, codigo) })),
  };
}

/** A API mantém os diagnósticos na lista completa. Só os IDs dos subtotais foram validados. */
function contribuicoesValidadas(dados: PreviaRevisao) {
  if (!dados.subtotalValidado) return dados.contribuicoes.filter(c => !ehProjecao(c) && c.mapeamento === "VALIDADO");
  const ids = new Set(dados.subtotalValidado.flatMap(total => total.contribuicaoIds));
  return dados.contribuicoes.filter(c => ids.has(c.id));
}

type PropsPrevia = {
  token: string;
  revisaoId: string;
  onVoltar: () => void;
  voltarAosTalhoes?: boolean;
  somenteLeitura?: boolean;
  guardarSaida?: GuardarSaida;
  finalizada?: boolean;
  oficial?: boolean;
  podeExportar?: boolean;
  cicloInicialId?: string;
  apenasPendenciasInicial?: boolean;
  onCorrigirCiclo?: (cicloId: string, motor?: string) => void;
};

export function PreviaCiclos(props: PropsPrevia) {
  const { revisaoId, cicloInicialId, apenasPendenciasInicial, finalizada } = props;
  return <ConsultaPrevia key={`${revisaoId}/${cicloInicialId}/${apenasPendenciasInicial}/${finalizada}`} {...props} />;
}

function ConsultaPrevia({ token, revisaoId, onVoltar, voltarAosTalhoes = false, finalizada = false, oficial = false, podeExportar = false,
  cicloInicialId, apenasPendenciasInicial, somenteLeitura, onCorrigirCiclo }: PropsPrevia) {
  const [dados, setDados] = useState<PreviaRevisao | null>(null), [erro, setErro] = useState("");
  const [registro, setRegistro] = useState<ResultadoFinalizado | null>(null);
  const titulo = finalizada ? (oficial ? "Resultado oficial" : "Resultado finalizado") : "Prévia da Revisão";
  const cabecalho = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    if (!cabecalho.current || !window.matchMedia("(max-width: 600px)").matches) return;
    cabecalho.current.focus({ preventScroll: true });
    cabecalho.current.scrollIntoView({ block: "start" });
  }, []);
  const [filtros, setFiltros] = useState(() => !finalizada && cicloInicialId ? { ...semFiltros, cicloId: cicloInicialId } : semFiltros);
  const [apenasPendencias, setApenasPendencias] = useState(!finalizada && !!apenasPendenciasInicial);
  const [opcoes, setOpcoes] = useState<ReturnType<typeof opcoesPrevia> | null>(null);
  const filtrada = !finalizada && Object.values(filtros).some(Boolean);
  const corrigir = !finalizada && !somenteLeitura ? onCorrigirCiclo : undefined;
  const sequencia = useRef(0);
  async function carregar() {
    const pedido = ++sequencia.current;
    setErro("");
    setDados(null);
    setRegistro(null);
    try {
      const preservado = finalizada ? await revisoesApi.resultado(token, revisaoId) : null;
      // A prévia filtrada traz somente as origens e culturas selecionadas.
      // A consulta completa serve apenas aos seletores, nunca aos totais do recorte.
      const [resposta, completa] = preservado ? [preservado.resultados, null] : await Promise.all([
        ciclosApi.previa(token, revisaoId, filtros),
        filtrada && !opcoes ? ciclosApi.previa(token, revisaoId) : null,
      ]);
      if (pedido !== sequencia.current) return;
      setRegistro(preservado);
      setDados(resposta);
      if (!filtrada && !finalizada) setOpcoes(opcoesPrevia(resposta));
      else if (completa) setOpcoes(opcoesPrevia(completa));
    } catch (e) { if (pedido === sequencia.current) setErro(mensagem(e)); }
  }
  useEffect(() => { void carregar(); return () => { sequencia.current++; }; }, [token, revisaoId, filtros, finalizada]);
  return <section className="mt-preview" aria-label={titulo}><div className="mt-section-head"><div><div className="mt-factor-heading"><h2 ref={cabecalho} tabIndex={-1}>{titulo}</h2><AjudaContextual sobre="resultados da Revisão">{finalizada ? "Estes resultados preservam os dados e as referências da data de finalização desta Revisão." : "A prévia reúne os resultados atuais dos Ciclos desta Revisão. Ao salvar dados válidos, o sistema atualiza os cálculos automaticamente. Confira as quantidades, unidades e pendências antes de finalizar."}</AjudaContextual></div></div><button onClick={onVoltar}>{voltarAosTalhoes ? "Voltar aos Talhões" : "Voltar aos Ciclos"}</button></div>
    {registro && <div className="mt-official-summary"><p>Revisão {registro.revisao.numero} · Finalizada em {new Date(registro.finalizadaEm).toLocaleString("pt-BR")} · {registro.autorNome}</p>
      {!oficial ? <p>Esta é uma Revisão anterior. Somente a Revisão oficial atual permite gerar novas exportações.</p> : podeExportar && <p>Gere PDF e ICV na área Exportações.</p>}</div>}
    {!finalizada && opcoes && opcoes.ciclos.length > 0 && <div className="mt-preview-filters">
      <label>Filtrar por Ciclo<select value={filtros.cicloId} onChange={e => setFiltros(f => ({ ...f, cicloId: e.target.value }))}><option value="">Todos os Ciclos</option>{opcoes.ciclos.map(c => <option key={c.id} value={c.id}>Ciclo {c.numero}{c.nome && ` · ${c.nome}`}</option>)}</select></label>
      <label>Filtrar por origem<select value={filtros.motor} onChange={e => setFiltros(f => ({ ...f, motor: e.target.value }))}><option value="">Todas as origens</option>{opcoes.motores.map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label>
      <label>Filtrar por cultura<select value={filtros.produto} onChange={e => setFiltros(f => ({ ...f, produto: e.target.value }))}><option value="">Todas as culturas</option>{opcoes.produtos.map(p => <option key={p.codigo} value={p.codigo}>{p.nome}</option>)}</select></label>
    </div>}
    {!finalizada && (opcoes || filtrada || apenasPendencias) && <div className="mt-preview-tools">
      <label><input type="checkbox" checked={apenasPendencias} onChange={e => setApenasPendencias(e.target.checked)} />Mostrar apenas pendências</label>
      {(filtrada || apenasPendencias) && <button type="button" className="mt-text" onClick={() => {
        if (filtrada) setFiltros(semFiltros);
        setApenasPendencias(false);
      }}>Ver inventário inteiro</button>}
    </div>}
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>{finalizada ? "Recarregar resultados" : "Recarregar prévia"}</button></div>}
    {!dados && !erro && <p role="status">{finalizada ? "Carregando resultados…" : "Carregando prévia…"}</p>}
    {dados && <ResultadosPrevia dados={dados} filtrada={filtrada} apenasPendencias={apenasPendencias} corrigir={corrigir} />}
  </section>;
}

function AvisosPrevia({ dados, filtrada }: { dados: PreviaRevisao; filtrada: boolean }) {
  const motivos = [...new Set(dados.bloqueiosPublicacao.map(textoBloqueio))];
  if (!motivos.length && !dados.capacidadesNaoIntegradas.length) return null;
  return <div className="mt-preview-warnings">
    {!!dados.capacidadesNaoIntegradas.length && <section className="mt-cycle-pending"><h3>Cálculos ainda não disponíveis</h3><ul>{dados.capacidadesNaoIntegradas.map(c => <li key={c}>{c}</li>)}</ul></section>}
    {!!motivos.length && <section className="mt-cycle-pending" aria-label="Bloqueios da publicação">
      <details>
        <summary>Pendências para finalizar o Inventário{filtrada && " · Toda a Revisão"}</summary>
        {filtrada && <p>As pendências abrangem toda a Revisão, inclusive os Ciclos e cálculos fora dos filtros.</p>}
        <ul>{motivos.map(motivo => <li key={motivo}>{motivo}</li>)}</ul>
      </details>
    </section>}
  </div>;
}

function pendente(motor: MotorPrevia) {
  return motor.situacao !== "ATUAL" && motor.situacao !== "NAO_APLICAVEL";
}

// Um único dado ausente no rascunho pode impedir todos os cálculos.
// Não juntar resultados com versões, erros ou dependências próprias.
function agruparPendencias(motores: MotorPrevia[]) {
  const grupos = new Map<string, MotorPrevia[]>();
  for (const m of motores) {
    const agrupavel = m.situacao === "PENDENTE" && m.motivo && !m.snapshotAtual && !m.dependencias?.length;
    const chave = agrupavel ? JSON.stringify([m.cicloId, m.motivo, m.orientacao]) : `${m.cicloId}-${m.motor}`;
    const grupo = grupos.get(chave);
    if (grupo) grupo.push(m);
    else grupos.set(chave, [m]);
  }
  return [...grupos.values()];
}

function ResultadosPrevia({ dados, filtrada, apenasPendencias, corrigir }: {
  dados: PreviaRevisao; filtrada: boolean; apenasPendencias: boolean; corrigir?: PropsPrevia["onCorrigirCiclo"];
}) {
  const validadas = contribuicoesValidadas(dados);
  const excluidas = [...(dados.contribuicoesExcluidas ?? []), ...(dados.estimativaProvisoria ?? [])];
  const comPendencia = new Set(excluidas.map(c => c.snapshotId).filter(Boolean));
  const basesPendentes = new Set(dados.subtotalValidado?.filter(t => t.normalizacoes.some(n => n.pendencia)).flatMap(t => t.contribuicaoIds));
  for (const c of validadas) if (c.snapshotId && basesPendentes.has(c.id)) comPendencia.add(c.snapshotId);
  const exigeConferencia = (m: MotorPrevia) => pendente(m) || (!!m.snapshotAtual && comPendencia.has(m.snapshotAtual.id));
  const grupos = agruparPendencias(apenasPendencias ? dados.motores.filter(exigeConferencia) : dados.motores);
  return <>
    <ResumoPrevia dados={dados} nomesMotor={nomesMotor} apenasPendencias={apenasPendencias}
      avisos={<AvisosPrevia dados={dados} filtrada={filtrada} />} />
    {!apenasPendencias && !validadas.length && <p>{filtrada && !dados.motores.length
      ? "Nenhuma contribuição validada corresponde aos filtros selecionados. Ajuste ou limpe os filtros."
      : "Ainda não há resultados atuais para incluir nos totais. Confira as pendências abaixo."}</p>}
    {!filtrada && !apenasPendencias && !!dados.resumoCiclos.length && <details className="mt-preview-cycles">
      <summary>Ciclos desta Revisão</summary>
      <ul>{dados.resumoCiclos.map(c => <li key={c.id}>Ciclo {c.numero}{c.nome ? ` · ${c.nome}` : ""} · {estadosCiclo[c.estado]}</li>)}</ul>
    </details>}
    {apenasPendencias && !grupos.length && <p role="status">{filtrada ? "Nenhum cálculo pendente nos filtros selecionados." : "Não há cálculos pendentes nesta Revisão."}</p>}
    {grupos.map(([motor, ...outros]) =>
      <MotorPreviaCard key={`${motor.cicloId}-${motor.motor}`} motor={motor} outros={outros} contribuicoes={validadas}
        corrigir={exigeConferencia(motor) ? corrigir : undefined} />)}
  </>;
}

export function MotorPreviaCard({ motor, outros = [], contribuicoes, corrigir }: {
  motor: MotorPrevia; outros?: MotorPrevia[]; contribuicoes: ContribuicaoCiclo[]; corrigir?: PropsPrevia["onCorrigirCiclo"];
}) {
  const snapshot = motor.snapshotAtual;
  const resultado = snapshot?.resultado;
  const contribuicoesMotor = snapshot ? contribuicoes.filter(c => c.snapshotId === snapshot.id) : [];
  const titulo = outros.length ? `Ciclo ${motor.cicloNumero} · ${outros.length + 1} cálculos pendentes`
    : `${nomesMotor[motor.motor]} · Ciclo ${motor.cicloNumero} · ${situacaoMotor(motor.situacao)}`;
  const explicacao = motor.situacao === "NAO_APLICAVEL" ? motivoNaoAplicavel(motor.motor, motor.motivo)
    : [...new Set([motor.motivo, motor.orientacao].filter(texto => texto && texto !== snapshot?.erro?.mensagem &&
        texto !== "Confira os dados e as fontes indicados para este cálculo." && texto !== "Cálculo concluído com as entradas e dependências desta versão do Ciclo."))].join(" ");
  return <article className="mt-preview-calculation" id={snapshot ? `resultado-${snapshot.id}` : undefined} tabIndex={-1} aria-label={titulo}>
    <div className="mt-preview-calculation-head">
      <div><h3>{titulo}</h3>{motor.cicloNome && <span>{motor.cicloNome}</span>}</div>
      {corrigir && <button type="button" aria-label={outros.length ? `Corrigir Ciclo ${motor.cicloNumero}` : `Corrigir ${nomesMotor[motor.motor]} do Ciclo ${motor.cicloNumero}`}
        onClick={() => outros.length ? corrigir(motor.cicloId) : corrigir(motor.cicloId, motor.motor)}>Corrigir</button>}
    </div>
    {explicacao && <p>{textoReferencia(explicacao)}</p>}
    {!!outros.length && <details><summary>Cálculos afetados</summary>
      <ul>{[motor, ...outros].map(m => <li key={m.motor}>{nomesMotor[m.motor]}</li>)}</ul>
    </details>}
    {!!motor.dependencias?.length && (pendente(motor) ? <Dependencias dependencias={motor.dependencias} />
      : <details><summary>Dependências do cálculo</summary><Dependencias dependencias={motor.dependencias} semTitulo /></details>)}
    {snapshot?.erro && <p role="alert" className="mt-error">{textoReferencia(snapshot.erro.mensagem)} Este cálculo ficou fora dos totais.</p>}
    {resultado && <ResultadoMotor compacto motor={motor.motor} resultado={resultado} contribuicoes={contribuicoesMotor} composicoesLegadas={motor.composicoesLegadas ?? snapshot?.adaptacao?.composicoesLegadas} />}
    {snapshot && <ResultadosPorRecorte snapshot={snapshot} />}
    {snapshot && <OrigemResultado snapshot={snapshot} />}
    {snapshot && motor.motor === "OPERACOES_AGRICOLAS" && <OrigemOperacoes snapshot={snapshot} />}
  </article>;
}

function Dependencias({ dependencias, semTitulo }: { dependencias: DependenciaMotor[]; semTitulo?: boolean }) {
  return <div className="mt-result-dependencies">{!semTitulo && <h4>Dependências do cálculo</h4>}<ul>{dependencias.map((dependencia, i) => <li key={`${dependencia.motor}-${i}`}>
    <strong>{nomesMotor[dependencia.motor]}</strong> · {situacaoMotor(dependencia.situacao)}{dependencia.versaoMotor ? ` · ${textoReferencia(dependencia.versaoMotor)}` : ""}{dependencia.motivo ? ` · ${textoReferencia(dependencia.motivo)}` : ""}
  </li>)}</ul></div>;
}

export function ResultadoMotor({ motor, resultado: original, contribuicao, contribuicoes, composicoesLegadas, compacto = false }: {
  motor: MotorCiclo; resultado: ResultadoMotorCiclo; contribuicao?: ContribuicaoCiclo; contribuicoes?: ContribuicaoCiclo[];
  composicoesLegadas?: ComposicoesLegadasSnapshot; compacto?: boolean;
}) {
  const linhas = (contribuicoes?.length ? contribuicoes : contribuicao ? [contribuicao] : []).filter(c => !ehProjecao(c));
  const mostrarTotal = !linhas.length;
  const individual = motor === "OPERACOES_AGRICOLAS" || motor === "PESTICIDAS_PESTLCI";
  // O fechamento dos parâmetros nunca deve esconder uma ressalva do cálculo.
  const recolher = compacto && !individual;
  const avisos = recolher && "alertas" in original ? original.alertas ?? [] : [];
  const resultado = avisos.length ? { ...original, alertas: [] } : original;
  const detalhes = <>
    {motor === "OPERACOES_AGRICOLAS" && <ResultadoOperacoes resultado={resultado as OperacoesAgricolasResultado} contribuicoes={linhas} />}
    {motor === "PESTICIDAS_PESTLCI" && <ResultadoPestLci resultado={resultado as PestLciResultadoCiclo} />}
    {motor === "AMONIA" && <ComponentesAmonia resultado={resultado as AmoniaResultadoCiclo} />}
    {motor === "NITRATE_LEACHING" && <ResumoNitrate resultado={resultado} />}
    {motor === "NO2" && <ResumoNo2 resultado={resultado} mostrarTotal={mostrarTotal} />}
    {motor === "N2O_AR" && <ResumoN2O resultado={resultado} mostrarTotal={mostrarTotal} />}
    {motor === "BIOMASSA_QUEIMADA" && isBiomassa(resultado) && <ResumoBiomassa resultado={resultado} composicoesLegadas={composicoesLegadas} temContribuicoesCanonicas={!!linhas.length} />}
    {motor === "CARBON_UPTAKE" && isCarbon(resultado) && <ResumoCarbon resultado={resultado} mostrarTotal={mostrarTotal} />}
    {motor === "CO2_FOSSIL" && isCo2Fossil(resultado) && <ResumoCo2Fossil resultado={resultado} mostrarTotal={mostrarTotal} />}
    {motor === "LUC_BRLUC" && isLucBrluc(resultado) && <ResumoLucBrluc resultado={resultado} mostrarTotal={mostrarTotal} />}
    {motor === "FOSFORO_AGUA" && isFosforo(resultado) && <ResultadoFosforoAgua resultado={resultado} mostrarTotal={mostrarTotal} />}
    {motor === "METAIS_PESADOS" && isMetais(resultado) && <ResultadoMetaisPesados resultado={resultado} />}
  </>;
  return <section className="mt-result-body" aria-label={`Resultado de ${nomesMotor[motor]}`}>
    {!individual && (linhas.length ? <ContribuicoesResultado motor={motor} contribuicoes={linhas} />
      : <p className="mt-result-pending">Os valores abaixo servem para conferência e estão fora dos totais.</p>)}
    {motor === "AMONIA" && "totalKgNh3Ha" in resultado && <p>{numero(resultado.totalKgNh3Ha)} kg NH₃/ha{resultado.porToneladaKgNh3 != null && ` · ${numero(resultado.porToneladaKgNh3)} kg NH₃/t de produto`}</p>}
    {avisos.map((aviso, i) => <p key={i}>{motor === "BIOMASSA_QUEIMADA" ? textoAlertaBiomassa(aviso)
      : motor === "LUC_BRLUC" && isLucBrluc(resultado) && resultado.emissaoLucTco2HaAno === 0 && /sem taxa informada.*zero/i.test(aviso)
        ? "Taxa zero informada explicitamente." : textoReferencia(aviso).replace("fatores de erosao", "fatores de erosão")}</p>)}
    {recolher ? <details className="mt-preview-tech"><summary>Detalhes técnicos</summary>{detalhes}</details> : detalhes}
  </section>;
}

function ContribuicoesResultado({ motor, contribuicoes }: { motor: MotorCiclo; contribuicoes: ContribuicaoCiclo[] }) {
  const umaContribuicao = contribuicoes.length === 1 && !["METAIS_PESADOS", "BIOMASSA_QUEIMADA"].includes(motor) ? contribuicoes[0] : null;
  if (umaContribuicao) {
    return <div className="mt-preview-amount"><p className="mt-result-number">{numero(umaContribuicao.quantidadeAbsoluta)} {unidadeContribuicao(motor, umaContribuicao.unidade)}</p>
      <p>{rotuloContribuicao(motor)}</p>
      <p className="mt-result-basis">{rotuloDirecao(umaContribuicao.direcao, umaContribuicao.compartimento, umaContribuicao.subcompartimento)} · {rotuloBaseTemporal(umaContribuicao.baseTemporal)}{periodoContribuicao(umaContribuicao.anoReferencia)}.</p></div>;
  }
  const lista = <dl className="mt-result-components">{contribuicoes.map((item, index) => <LinhaContribuicao key={item.id || `${item.codigoFluxo}-${index}`} contribuicao={item} />)}</dl>;
  return <section aria-label="Contribuições por substância e compartimento">
    {motor === "METAIS_PESADOS" ? <details><summary>Contribuições de metais incluídas nos totais</summary>{lista}</details>
      : <><h4>Contribuições por substância e compartimento</h4>{lista}</>}
  </section>;
}

function LinhaContribuicao({ contribuicao }: { contribuicao: ContribuicaoCiclo }) {
  const substanciaRotulo = rotuloSubstancia(contribuicao.substancia, contribuicao.codigoFluxo);
  const compartimentoRotulo = rotuloCompartimento(contribuicao.compartimento);
  const base = rotuloBaseTemporal(contribuicao.baseTemporal);
  return <div>
    <dt>{substanciaRotulo} · {compartimentoRotulo}</dt>
    <dd>{numero(contribuicao.quantidadeAbsoluta)} {unidadeContribuicaoFluxo(contribuicao)} · {base}{periodoContribuicao(contribuicao.anoReferencia)}
    </dd>
  </div>;
}

function ehProjecao(contribuicao: ContribuicaoCiclo) {
  return contribuicao.papel?.toUpperCase() === "PROJECAO";
}

function unidadeContribuicaoFluxo(contribuicao: ContribuicaoCiclo) {
  const unidade = normalizarUnidade(contribuicao.unidade || "kg");
  const substanciaRotulo = rotuloSubstancia(contribuicao.substancia, contribuicao.codigoFluxo);
  return unidade.includes(substanciaRotulo) || unidade.includes(contribuicao.substancia || "")
    ? unidade : `${unidade} ${substanciaRotulo}`;
}

function rotuloSubstancia(substancia?: string, codigoFluxo?: string) {
  const valor = (substancia || codigoFluxo || "fluxo ambiental").toUpperCase();
  if (valor === "CO2" || valor.includes("CO2")) return "CO₂";
  if (valor === "CO") return "CO";
  if (valor === "CH4" || valor.includes("CH4")) return "CH₄";
  if (valor === "N2O" || valor.includes("N2O")) return "N₂O";
  if (valor === "NOX" || valor.includes("NOX")) return "NOx";
  if (valor === "NO2" || valor.includes("NO2")) return "NO₂";
  if (valor === "NH3" || valor.includes("NH3")) return "NH₃";
  if (valor === "NO3" || valor.includes("NO3")) return "NO₃";
  return humanizarCodigo(substancia || codigoFluxo || "fluxo ambiental");
}

function rotuloCompartimento(compartimento?: string) {
  const valor = (compartimento || "").toUpperCase();
  if (valor === "AR") return "ar";
  if (valor === "AGUA" || valor === "ÁGUA") return "água";
  if (valor === "SOLO") return "solo";
  if (valor === "PLANTA") return "planta";
  return valor ? humanizarCodigo(compartimento || "") : "compartimento não informado";
}

function humanizarCodigo(valor: string) {
  return valor.toLowerCase().replace(/[_-]+/g, " ").replace(/\b\w/g, letra => letra.toUpperCase());
}

function ComponentesAmonia({ resultado }: { resultado: AmoniaResultadoCiclo }) {
  return <><h4>Componentes de diagnóstico</h4><dl className="mt-result-components">
      <div><dt>Fertilizantes minerais</dt><dd>{numero(resultado.componentes.fertilizantesMineraisKgNh3Ha)} kg NH₃/ha</dd></div>
      <div><dt>Esterco</dt><dd>{numero(resultado.componentes.manureKgNh3Ha)} kg NH₃/ha</dd></div>
      <div><dt>Vinhaça</dt><dd>{numero(resultado.componentes.vinhacaKgNh3Ha)} kg NH₃/ha</dd></div>
    </dl>{resultado.alertas.map((alerta, i) => <p key={i}>{textoReferencia(alerta)}</p>)}</>;
}

function ResumoCarbon({ resultado, mostrarTotal }: { resultado: CarbonUptakeResultado; mostrarTotal: boolean }) {
  return <><p>O valor positivo indica a quantidade de CO₂ removida pela produção colhida.</p><dl className="mt-result-components">
    <div><dt>Rendimento fresco</dt><dd>{numero(resultado.rendimentoFrescoKgHa)} kg/ha</dd></div>
    <div><dt>Fração de matéria seca</dt><dd>{numero(resultado.fracaoMateriaSeca)} · {rotuloOrigemCarbono(resultado.fracaoMateriaSecaOrigem)}</dd></div>
    <div><dt>Rendimento de matéria seca</dt><dd>{numero(resultado.rendimentoMateriaSecaKgHa)} kg/ha</dd></div>
    <div><dt>Fração de carbono</dt><dd>{numero(resultado.fracaoCarbonoMateriaSeca)} · {rotuloOrigemCarbono(resultado.fracaoCarbonoOrigem)}</dd></div>
    <div><dt>Remoção por área</dt><dd>{numero(resultado.co2CapturadoKgHa)} kg CO₂/ha</dd></div>
    {mostrarTotal && <div><dt>Remoção do Ciclo</dt><dd>{numero(resultado.co2CapturadoKgTalhao)} kg CO₂</dd></div>}
    <div><dt>Remoção por tonelada</dt><dd>{numero(resultado.porToneladaKgCo2)} kg CO₂/t</dd></div>
  </dl><DetalhesCarbono detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function ResumoCo2Fossil({ resultado, mostrarTotal }: { resultado: Co2FossilResultado; mostrarTotal: boolean }) {
  // Nos registros antigos, os campos de massa do produto não são emissões de CO₂.
  const fontes = [
    ["calcario_nao_dolomitico", resultado.componentes?.calcarioNaoDolomiticoKgCo2],
    ["calcario_dolomitico", resultado.componentes?.calcarioDolomiticoKgCo2],
    ["ureia", resultado.componentes?.ureiaKgCo2], ["uan", resultado.componentes?.uanKgCo2], ["uas", resultado.componentes?.uasKgCo2],
  ] as const;
  return <>{mostrarTotal && <p>Emissão de CO₂ fóssil das aplicações agrícolas classificadas.</p>}<dl className="mt-result-components">
    {fontes.map(([componente, valor]) => {
      const emissao = valor ?? resultado.detalhes?.find(d => d.componente === componente)?.emissaoKgCo2;
      return <div key={componente}><dt>{rotuloComponenteCarbono(componente)}</dt><dd>{emissao == null ? "Não disponível" : `${numero(emissao)} kg CO₂`}</dd></div>;
    })}
    {mostrarTotal && <div><dt>Emissão total</dt><dd>{numero(resultado.co2FossilKg)} kg CO₂</dd></div>}
    <div><dt>Emissão por área</dt><dd>{numero(resultado.co2FossilKgHa)} kg CO₂/ha</dd></div>
    <div><dt>Emissão por tonelada</dt><dd>{numero(resultado.porToneladaKgCo2)} kg CO₂/t</dd></div>
  </dl><DetalhesCo2Fossil detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function ResumoLucBrluc({ resultado, mostrarTotal }: { resultado: LucBrlucResultado; mostrarTotal: boolean }) {
  const taxaZero = resultado.emissaoLucTco2HaAno === 0;
  return <><p>A taxa anual de mudança de uso da terra é informada diretamente e se aplica por inteiro, independentemente da duração do Ciclo.</p><dl className="mt-result-components">
    <div><dt>Taxa externa BRLUC</dt><dd>{numero(resultado.emissaoLucTco2HaAno)} tCO₂/ha/ano</dd></div>
    <div><dt>Emissão por área e ano</dt><dd>{numero(resultado.co2LucKgHaAno)} kg CO₂/ha/ano</dd></div>
    {mostrarTotal && <div><dt>Emissão anual do Ciclo</dt><dd>{numero(resultado.co2LucKgTalhaoAno)} kg CO₂/ano</dd></div>}
    <div><dt>Emissão anual por tonelada</dt><dd>{numero(resultado.porToneladaKgCo2)} kg CO₂/t/ano</dd></div>
  </dl><DetalhesLucBrluc detalhes={resultado.detalhes} alertas={resultado.alertas} taxaZero={taxaZero} /></>;
}

function DetalhesCarbono({ detalhes, alertas }: { detalhes?: CarbonUptakeResultado["detalhes"]; alertas?: string[] }) {
  return <>{!!detalhes?.length && <><h4>Parcelas diagnósticas</h4><p>As parcelas abaixo explicam a remoção e não são somadas novamente como contribuições.</p><dl className="mt-result-details">{detalhes.map((detalhe, i) => <div key={`${detalhe.componente}-${i}`}><dt>{rotuloComponenteCarbono(detalhe.componente)}</dt><dd>{numero(detalhe.capturaKgCo2Ha)} kg CO₂/ha<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([chave, valor]) => <li key={chave}>{rotuloCampo(chave)}: {numero(valor)}{unidadeCampo(chave)}</li>)}</ul></details></dd></div>)}</dl></>}{(alertas ?? []).map((alerta, i) => <p key={`carbon-alerta-${i}`}>{textoReferencia(alerta)}</p>)}</>;
}

function DetalhesCo2Fossil({ detalhes, alertas }: { detalhes?: Co2FossilResultado["detalhes"]; alertas?: string[] }) {
  return <>{!!detalhes?.length && <><h4>Parcelas diagnósticas</h4><p>As parcelas abaixo explicam a emissão e não são somadas novamente como contribuições.</p><dl className="mt-result-details">{detalhes.map((detalhe, i) => <div key={`${detalhe.componente}-${i}`}><dt>{rotuloComponenteCarbono(detalhe.componente)}</dt><dd>{numero(detalhe.emissaoKgCo2)} kg CO₂<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([chave, valor]) => <li key={chave}>{rotuloCampo(chave)}: {numero(valor)}{unidadeCampo(chave)}</li>)}</ul></details></dd></div>)}</dl></>}{(alertas ?? []).map((alerta, i) => <p key={`fossil-alerta-${i}`}>{textoReferencia(alerta)}</p>)}</>;
}

function DetalhesLucBrluc({ detalhes, alertas, taxaZero }: { detalhes?: LucBrlucResultado["detalhes"]; alertas?: string[]; taxaZero?: boolean }) {
  return <>{!!detalhes?.length && <><h4>Parcelas diagnósticas</h4><p>A taxa anual externa permanece separada das aplicações do Ciclo.</p><dl className="mt-result-details">{detalhes.map((detalhe, i) => <div key={`${detalhe.item}-${i}`}><dt>{rotuloCampo(detalhe.item)}</dt><dd>{numero(detalhe.emissaoKgCo2HaAno)} kg CO₂/ha/ano<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([chave, valor]) => <li key={chave}>{rotuloCampo(chave)}: {numero(valor)}{unidadeCampo(chave)}</li>)}</ul></details></dd></div>)}</dl></>}{(alertas ?? []).map((alerta, i) => <p key={`luc-alerta-${i}`}>{taxaZero && /sem taxa informada.*zero/i.test(alerta) ? "Taxa zero informada explicitamente." : textoReferencia(alerta)}</p>)}</>;
}

function rotuloComponenteCarbono(componente?: string) {
  const chave = (componente || "").toLowerCase();
  if (chave === "captura_plantas") return "Remoção pela produção";
  if (chave.includes("calcario_nao_dolomitico")) return "Calcário não dolomítico";
  if (chave.includes("calcario_dolomitico")) return "Calcário dolomítico";
  if (chave === "ureia") return "Ureia";
  if (chave === "uan") return "UAN";
  if (chave === "uas") return "UAS";
  return chave ? "Parcela de Carbono" : "Aplicação agrícola";
}

function nomeOrigemAmbiental(origem?: string, fonte: string | null | undefined = "") {
  const referencia = fonte ?? "";
  const nomes: Record<string, string> = { MANUAL: "Dado agrícola informado", AJUSTE_REVISAO: "Ajuste da Revisão", AJUSTE_TALHAO: "Ajuste do Talhão", AJUSTE_CICLO: "Ajuste do Ciclo", DADO_REVISAO: "Dado necessário da Revisão", DADO_TALHAO: "Dado necessário do Talhão", REGIONAL_CONGELADO: "Referência regional preservada", CATALOGO_CONGELADO: "Catálogo preservado", PADRAO_MODELO: "Padrão do método", DERIVADA: "Dado derivado",
    DADO_NECESSARIO: "Dado necessário", AJUSTE_BLOCO: "Ajuste da etapa", AJUSTE_APLICACAO: "Ajuste da aplicação", REGRA_SISTEMA: "Regra do sistema" };
  return nomes[origem ?? ""] ?? (referencia.startsWith("REGIONAL_FATOR_CONGELADO:") ? nomes.REGIONAL_CONGELADO : referencia.startsWith("CATALOGO_CONGELADO:") ? nomes.CATALOGO_CONGELADO : referencia.startsWith("PADRAO_MODELO:") ? nomes.PADRAO_MODELO : referencia.startsWith("DERIVADO") ? nomes.DERIVADA : referencia ? "Fonte registrada" : "Origem não informada");
}

function ResumoNitrate({ resultado }: { resultado: ResultadoMotorCiclo }) {
  if (!isNitrate(resultado)) return null;
  return <><p>O Inventário considera a lixiviação direta. O total técnico também inclui a parcela dos resíduos do solo e é usado no cálculo de N₂O. Ambos têm base anual, sem rateio pela duração do Ciclo.</p><dl className="mt-result-components">
    <div><dt>Nitrato LCI direto</dt><dd>{numero(resultado.nitratoLciKgNo3HaAno)} kg NO₃/ha/ano</dd></div>
    <div><dt>Nitrato total técnico</dt><dd>{numero(resultado.nitratoTotalTecnicoKgNo3HaAno)} kg NO₃/ha/ano</dd></div>
    <div><dt>Total técnico do Ciclo</dt><dd>{numero(resultado.nitratoTotalTecnicoKgNo3TalhaoAno)} kg NO₃/ano</dd></div>
    <div><dt>Total técnico anual por tonelada</dt><dd>{numero(resultado.nitratoTotalTecnicoPorToneladaKgNo3)} kg NO₃/t/ano</dd></div>
    <div><dt>Água anual</dt><dd>{numero(resultado.aguaAnualMmAno)} mm/ano</dd></div>
    <div><dt>Precipitação</dt><dd>{numero(resultado.precipitacaoMmAno)} mm/ano</dd></div>
    <div><dt>Irrigação</dt><dd>{numero(resultado.irrigacaoMmAno)} mm/ano</dd></div>
    <div><dt>Argila</dt><dd>{numero(resultado.teorArgilaPercentual)} %</dd></div>
    <div><dt>Profundidade de raiz</dt><dd>{numero(resultado.profundidadeRaizM)} m</dd></div>
    <div><dt>C orgânico do solo (0–30 cm)</dt><dd>{numero(resultado.carbonoOrganicoSolo)} t C/ha</dd></div>
    <div><dt>C orgânico convertido</dt><dd>{numero(resultado.carbonoOrganicoPercentual)} %</dd></div>
  </dl><DetalhesResultado motor="NITRATE_LEACHING" detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function ResumoNo2({ resultado, mostrarTotal }: { resultado: ResultadoMotorCiclo; mostrarTotal: boolean }) {
  if (!isNo2(resultado)) return null;
  return <><p>NO₂ de fertilização derivado dos componentes atuais de Amônia. NOx de biomassa permanece uma espécie separada.</p><dl className="mt-result-components">
    <div><dt>Emissão de NO₂</dt><dd>{numero(resultado.emissaoNo2KgHa)} kg NO₂/ha</dd></div>
    {mostrarTotal && <div><dt>Total do Ciclo</dt><dd>{numero(resultado.emissaoNo2KgTalhao)} kg NO₂</dd></div>}
    <div><dt>Por tonelada</dt><dd>{numero(resultado.emissaoNo2PorToneladaKg)} kg NO₂/t</dd></div>
    <div><dt>Amônia considerada no cálculo</dt><dd>{numero(resultado.amoniaTotalKgNh3Ha)} kg NH₃/ha</dd></div>
    <div><dt>N aplicado</dt><dd>{numero(resultado.nitrogenioAplicadoTotalKgNHa)} kg N/ha</dd></div>
    <div><dt>Base de N para NO₂</dt><dd>{numero(resultado.nitrogenioBaseNo2KgNHa)} kg N/ha</dd></div>
    <div><dt>NOx-N antes da conversão</dt><dd>{numero(resultado.emissaoNoxNKgNHa)} kg N/ha</dd></div>
    <div><dt>Conversão NOx-N → NO₂</dt><dd>{numero(resultado.conversaoNoxNParaNo2)}</dd></div>
  </dl><DetalhesResultado motor="NO2" detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function ResumoN2O({ resultado, mostrarTotal }: { resultado: ResultadoMotorCiclo; mostrarTotal: boolean }) {
  if (!isN2O(resultado)) return null;
  return <><p>O total anual de N₂O soma as emissões diretas e indiretas. As indiretas usam os resultados de amônia e de lixiviação de nitrato.</p><dl className="mt-result-components">
    {mostrarTotal && <div><dt>N₂O total anual</dt><dd>{numero(resultado.n2oTotalKg)} kg N₂O/ano</dd></div>}
    <div><dt>N₂O total anual por área</dt><dd>{numero(resultado.n2oTotalKgHa)} kg N₂O/ha/ano</dd></div>
    <div><dt>N₂O anual por tonelada</dt><dd>{numero(resultado.n2oPorToneladaKg)} kg N₂O/t/ano</dd></div>
    <div><dt>N₂O direto anual</dt><dd>{numero(resultado.n2oDiretoKg)} kg N₂O/ano</dd></div>
    <div><dt>N₂O indireto anual</dt><dd>{numero(resultado.n2oIndiretoKg)} kg N₂O/ano</dd></div>
    <div><dt>N₂O-N de insumos</dt><dd>{numero(resultado.n2oNInsumosKg)} kg N/ano (N₂O-N)</dd></div>
    {resultado.n2oNSolosOrganicosKg != null && <div><dt>N₂O-N de solos orgânicos</dt><dd>{numero(resultado.n2oNSolosOrganicosKg)} kg N/ano (N₂O-N)</dd></div>}
    {resultado.n2oNPastejoKg != null && <div><dt>N₂O-N de pastejo</dt><dd>{numero(resultado.n2oNPastejoKg)} kg N/ano (N₂O-N)</dd></div>}
    <div><dt>N₂O-N por lixiviação/escoamento</dt><dd>{numero(resultado.n2oNLixiviacaoEscoamentoKg)} kg N/ano (N₂O-N)</dd></div>
    <div><dt>N₂O-N por deposição atmosférica</dt><dd>{numero(resultado.n2oNDeposicaoAtmosfericaKg)} kg N/ano (N₂O-N)</dd></div>
  </dl><DetalhesResultado motor="N2O_AR" detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function ResumoBiomassa({ resultado, composicoesLegadas, temContribuicoesCanonicas }: { resultado: BiomassaQueimadaResultado; composicoesLegadas?: ComposicoesLegadasSnapshot; temContribuicoesCanonicas: boolean }) {
  const emissoes = resultado.emissoes;
  return <><p>Emissões da queima de biomassa no ar. Para resíduos agrícolas, o CO₂ biogênico é zero. CO, CH₄, N₂O e NOx são fluxos separados.</p>
    <dl className="mt-result-components">
      <div><dt>Área queimada</dt><dd>{numero(resultado.areaQueimadaHa)} ha</dd></div>
      <div><dt>Massa disponível por área</dt><dd>{resultado.massaCombustivelKgHa == null ? "Varia por Talhão; consulte os recortes" : `${numero(resultado.massaCombustivelKgHa)} kg/ha`}</dd></div>
      <div><dt>Massa efetivamente queimada</dt><dd>{numero(resultado.massaQueimadaKg)} kg</dd></div>
      <div><dt>Tipo de biomassa</dt><dd>{rotuloBiomassa(resultado.nomeTipoResiduo, resultado.tipoResiduo)}</dd></div>
      <div><dt>Categoria dos fatores</dt><dd>{rotuloBiomassa(resultado.nomeCategoriaFatorEmissao, resultado.categoriaFatorEmissao)}</dd></div>
      <div><dt>Fração de combustão</dt><dd>{resultado.fatorCombustao == null ? "Varia por Talhão; consulte os recortes" : numero(resultado.fatorCombustao)}</dd></div>
    </dl>
    {!temContribuicoesCanonicas && <p className="mt-result-pending">Os valores por substância ainda não estão disponíveis nos totais. Consulte os valores calculados nos detalhes abaixo.</p>}
    <DetalhesBiomassa detalhes={resultado.detalhes} alertas={resultado.alertas} mostrarEmissoes={!temContribuicoesCanonicas} emissoes={emissoes} />
    <ComposicoesLegadasBiomassa composicoes={composicoesLegadas} />
  </>;
}

function ComposicoesLegadasBiomassa({ composicoes }: { composicoes?: ComposicoesLegadasSnapshot }) {
  if (!composicoes) return null;
  const itens = [
    { dados: composicoes.D798, nome: "Composição legada de óxidos de nitrogênio", regra: "NO₂ + NOx" },
    { dados: composicoes.D797, nome: "Composição legada de N₂O", regra: "N₂O + biomassa" },
  ].filter((item): item is { dados: NonNullable<typeof item.dados>; nome: string; regra: string } => !!item.dados);
  if (!itens.length) return null;
  return <section aria-label="Composições legadas rastreáveis" className="mt-result-projections">
    <h4>Composições legadas rastreáveis</h4>
    <p>Estas saídas preservam a leitura legada e apontam para cada contribuição de origem. Não entram novamente no total da queima.</p>
    {itens.map(item => <section key={item.nome} aria-label={item.nome}>
      <h5>{item.nome}</h5>
      {item.dados.reconciliacao && <ReconciliacaoLegada dados={item.dados.reconciliacao} />}
      <p>Regra preservada: {item.regra} · {situacaoComposicao(item.dados.situacao)}.</p>
      {item.dados.situacao === "PENDENTE" && <p className="mt-result-pending">Ainda faltam resultados necessários para apresentar esta composição. Confira os cálculos de origem.</p>}
      {item.dados.alerta && <p className="mt-result-pending">{textoReferencia(item.dados.alerta)}</p>}
      {item.dados.somaNumericaLegada != null && <p>Soma numérica da fórmula legada: {numero(item.dados.somaNumericaLegada)}. Valor diagnóstico, sem unidade ambiental comum; não entra nos totais.</p>}
      {!!item.dados.componentes.length && <dl className="mt-result-details">{item.dados.componentes.map((componente, index) => <div key={`${componente.snapshotId || componente.codigoFluxo || componente.motor || "origem"}-${index}`}>
        <dt>{rotuloSubstancia(componente.substancia, componente.codigoFluxo)} · {rotuloMotorComposicao(componente.motor)}</dt>
        <dd>{numero(componente.quantidadeFonte)} {normalizarUnidade(componente.unidade)} · {rotuloBaseTemporal(componente.baseTemporal)}{componente.origem ? ` · origem: ${rotuloOrigemComposicao(componente.origem)}` : ""}</dd>
      </div>)}</dl>}
    </section>)}
  </section>;
}

function situacaoComposicao(situacao: "ATUAL" | "PENDENTE") {
  return situacao === "ATUAL" ? "Atual" : "Pendente";
}

function ReconciliacaoLegada({ dados }: { dados: ReconciliacaoComposicao }) {
  const compativel = dados.validacao === "COMPATIVEL" && dados.quantidadeComposta != null;
  const base = dados.baseMassa === "NOX_COMO_NO2" ? "NOx expresso como NO₂" : "N₂O";
  const data = (valor: string) => valor.split("-").reverse().join("/");
  return <div>
    <p><strong>{compativel ? `Composição em base comum: ${numero(dados.quantidadeComposta)} kg de ${base}` : "Composição em base comum indisponível"}</strong></p>
    <p className={compativel ? undefined : "mt-result-pending"}>{dados.explicacao}</p>
    <p>Área de referência: {numero(dados.areaAtividadeHa)} ha · período declarado: {data(dados.dataInicial)} a {data(dados.dataFinal)} · {dados.ocorrencias.length} {dados.ocorrencias.length === 1 ? "ocorrência de queima" : "ocorrências de queima"}.</p>
    {compativel && <p>Projeção para conferência. As contribuições de origem permanecem separadas e esta composição não entra novamente nos totais.</p>}
    {!!dados.parcelas?.length && <details><summary>Como as parcelas foram reconciliadas</summary>
      <dl className="mt-result-details">{dados.parcelas.map(parcela => <div key={parcela.codigoFluxo}>
        <dt>{rotuloSubstancia(parcela.substancia, parcela.codigoFluxo)} · {parcela.codigoFluxo.includes("BIOMASSA") ? "Queima" : "Solo e insumos"}</dt>
        <dd>{numero(parcela.quantidadeAbsolutaFonte)} kg{parcela.baseMassaFonte === "NOX_COMO_NO" ? " de NOx como NO" : ""}
          {parcela.fatorNumerador !== parcela.fatorDenominador && ` × ${parcela.fatorNumerador}/${parcela.fatorDenominador}`}
          {` = ${numero(parcela.quantidadeNaBaseComum)} kg de ${base}`}</dd>
      </div>)}</dl>
    </details>}
  </div>;
}

function rotuloMotorComposicao(motor?: string) {
  if (!motor) return "Motor de origem não informado";
  const chave = motor.toUpperCase() as MotorCiclo;
  return nomesMotor[chave] || humanizarCodigo(motor);
}

function rotuloOrigemComposicao(origem: string) {
  const chave = origem.toUpperCase() as MotorCiclo;
  if (nomesMotor[chave]) return nomesMotor[chave];
  return rotuloSubstancia(origem);
}

function DetalhesBiomassa({ detalhes, alertas, mostrarEmissoes, emissoes }: { detalhes?: BiomassaQueimadaResultado["detalhes"]; alertas?: string[]; mostrarEmissoes: boolean; emissoes: BiomassaQueimadaResultado["emissoes"] }) {
  return <>{(detalhes?.length || mostrarEmissoes) ? <details className="mt-result-details"><summary>Detalhes diagnósticos da queima</summary>
    <p>As parcelas abaixo explicam os fluxos e não são somadas novamente aos totais.</p>
    {mostrarEmissoes && <dl className="mt-result-components">
      <div><dt>CO₂ biogênico</dt><dd>{numero(emissoes.co2BiogenicoKg)} kg CO₂</dd></div>
      <div><dt>CO</dt><dd>{numero(emissoes.coKg)} kg CO</dd></div>
      <div><dt>CH₄</dt><dd>{numero(emissoes.ch4Kg)} kg CH₄</dd></div>
      <div><dt>N₂O</dt><dd>{numero(emissoes.n2oKg)} kg N₂O</dd></div>
      <div><dt>NOx</dt><dd>{numero(emissoes.noxKg)} kg NOx</dd></div>
    </dl>}
    {!!detalhes?.length && <dl className="mt-result-details">{detalhes.map((detalhe, index) => <div key={`${detalhe.gas}-${index}`}>
      <dt>{rotuloSubstancia(detalhe.gas)}</dt><dd>{numero(detalhe.emissaoKg)} kg {rotuloSubstancia(detalhe.gas)}<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([chave, valor]) => <li key={chave}>{rotuloCampo(chave)}: {numero(valor)}{unidadeCampoBiomassa(chave)}</li>)}</ul></details></dd>
    </div>)}</dl>}
  </details> : null}{(alertas ?? []).map((alerta, index) => <p key={`biomassa-alerta-${index}`}>{textoAlertaBiomassa(alerta)}</p>)}</>;
}

function rotuloBiomassa(nome: string | undefined, codigo: string | null | undefined) {
  const rotulos: Record<string, string> = {
    WHEAT_RESIDUES: "Resíduo de trigo",
    MAIZE_RESIDUES: "Resíduo de milho",
    RICE_RESIDUES: "Resíduo de arroz",
    SUGARCANE: "Cana-de-açúcar",
    OTHER_CROPS: "Outras culturas",
    AGRICULTURAL_RESIDUES: "Resíduos agrícolas",
    BIOFUEL_BURNING: "Queima de biocombustível",
    VARIA_POR_TALHAO: "Varia por Talhão",
    EXTRA_TROPICAL_FOREST: "Floresta extratropical",
    SAVANNA_AND_GRASSLAND: "Savana e pastagem",
    SAVANNA_GRASSLAND: "Savana e pastagem",
    TROPICAL_FOREST: "Floresta tropical",
  };
  const valor = (codigo || nome || "").toUpperCase();
  if (rotulos[valor]) return rotulos[valor];
  const nomesLegados: Record<string, string> = {
    "WHEAT RESIDUES": "Resíduo de trigo",
    "MAIZE RESIDUES": "Resíduo de milho",
    "RICE RESIDUES": "Resíduo de arroz",
    "SUGARCANE": "Cana-de-açúcar",
    "OTHER CROPS": "Outras culturas",
    "AGRICULTURAL RESIDUES": "Resíduos agrícolas",
    "BIOFUEL BURNING": "Queima de biocombustível",
    "EXTRA TROPICAL FOREST": "Floresta extratropical",
    "SAVANNA AND GRASSLAND": "Savana e pastagem",
    "SAVANNA GRASSLAND": "Savana e pastagem",
    "TROPICAL FOREST": "Floresta tropical",
  };
  return nomesLegados[valor] || (codigo ? humanizarCodigo(codigo) : nome || "Dado não informado");
}

function unidadeCampoBiomassa(chave: string) {
  const unidades: Record<string, string> = { areaQueimadaHa: " ha", massaCombustivelKgHa: " kg/ha", massaQueimadaKg: " kg", fatorCombustao: "", co2GKg: " g/kg", coGKg: " g/kg", ch4GKg: " g/kg", n2oGKg: " g/kg", noxGKg: " g/kg", fatorEmissaoGKg: " g/kg", conversaoGParaKg: " kg/g" };
  return unidades[chave] || "";
}

function textoAlertaBiomassa(alerta: string) {
  if (/CO2 biogenico zerado para residuos agricolas/i.test(alerta))
    return "CO₂ biogênico preservado como zero para resíduos agrícolas.";
  if (/NOx preservado como saida do bloco|A queima calcula NOx/i.test(alerta))
    return "A queima calcula NOx. Considere a diferença entre NOx e NO₂ ao interpretar o total.";
  if (/\bG\d+\b/i.test(alerta))
    return textoReferencia(alerta).replace(/\bG\d+\b/gi, "o método de cálculo").replace(/\bNO2\b/g, "NO₂").replace(/\bCO2\b/g, "CO₂");
  return textoReferencia(alerta).replace(/\bNO2\b/g, "NO₂").replace(/\bNOx\b/g, "NOx");
}

function DetalhesResultado({ motor, detalhes, alertas }: { motor: MotorCiclo; detalhes: { item: string; resultado?: number; resultadoKgNo3HaAno?: number; emissaoKgNh3Ha?: number; valores: Record<string, number> }[]; alertas: string[] }) {
  const itens = detalhes ?? [], avisos = alertas ?? [];
  return <>{!!itens.length && <><h4>Parcelas diagnósticas</h4><p>As parcelas abaixo explicam o resultado e não são somadas novamente como contribuições.</p><dl className="mt-result-details">{itens.map((detalhe, i) => <div key={`${detalhe.item}-${i}`}><dt>{rotuloCampo(detalhe.item)}</dt><dd>{numero(detalhe.resultadoKgNo3HaAno ?? detalhe.emissaoKgNh3Ha ?? detalhe.resultado)}{unidadeDetalhe(motor, detalhe)}<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([chave, valor]) => <li key={chave}>{rotuloCampo(chave)}: {numero(valor)}{unidadeCampo(chave)}</li>)}</ul></details></dd></div>)}</dl></>}{avisos.map((alerta, i) => <p key={`alerta-${i}`}>{textoReferencia(alerta)}</p>)}</>;
}

export function OrigemResultado({ snapshot }: { snapshot: SnapshotCiclo }) {
  const adaptacao = snapshot.adaptacao;
  const contexto = adaptacao?.entrada?.contexto;
  const origens = coletarOrigens(snapshot);
  const aplicacoes = origens.filter(isAplicacaoNormalizada);
  const ambientais = origens.filter(isOrigemAmbiental);
  const biomassas = origens.filter(isOrigemBiomassa);
  const dependencias = origens.filter(isOrigemDependencia);
  const fontesCarbono = fontesCarbonoDocumento(snapshot.documento, snapshot.motor);
  const talhoes = snapshot.contextoRevisao?.talhoes ?? [];
  return <details className="mt-result-origin"><summary>Origem e aplicações do resultado</summary>
    {adaptacao && <p>Área usada no cálculo: {adaptacao.areaHa == null ? "não informada" : `${numero(adaptacao.areaHa)} ha`} · produção: {adaptacao.producaoTon == null ? "não informada" : `${numero(adaptacao.producaoTon)} t`}.</p>}
    {adaptacao?.phOrigem === "POR_RECORTE" && <p>Consulte o pH e sua fonte nos resultados por Talhão.</p>}
    {contexto && adaptacao?.phOrigem !== "POR_RECORTE" && <p>pH utilizado: {numero(contexto.phSolo)} · condição climática: {climaRotulo[contexto.condicaoClimatica] || "não informada"} · fonte do pH: {origemPh(adaptacao?.phOrigem)}.</p>}
    {adaptacao?.catalogoFertilizantesVersao && <p>Catálogo de fertilizantes: {adaptacao.catalogoFertilizantesVersao}.</p>}
    <p>Referência do cálculo: {snapshot.id}. Executado em {new Date(snapshot.instante).toLocaleString("pt-BR")}.</p>
    <p>Versão do cálculo: {textoReferencia(snapshot.versaoMotor)}.{adaptacao?.versaoAdaptador && ` Versão da preparação dos dados: ${textoReferencia(adaptacao.versaoAdaptador)}.`}</p>
    {snapshot.motor === "METAIS_PESADOS" && adaptacao && <section aria-label="Análises dos metais e período anual">
      <h4>Análises dos metais e período anual</h4>
      <p>{adaptacao.anoReferencia ? rotuloPeriodoMetais(adaptacao.anoReferencia) + " · base anual confirmada." : "Ano de referência não informado."}</p>
      {adaptacao.fontePeriodo && <p>Registro histórico do período: {textoReferencia(adaptacao.fontePeriodo)}.</p>}
      {adaptacao.fonteTeorColheita && <p>Registro histórico dos teores da colheita: {textoReferencia(adaptacao.fonteTeorColheita)}.</p>}
      <p>Referência dos teores do solo: {textoReferencia(adaptacao.fonteTeorSolo) || "não informada"}.</p>
    </section>}
    {!!fontesCarbono.length && <section aria-label="Fontes de Carbono consideradas"><h4>Fontes de Carbono consideradas</h4><ul>{fontesCarbono.map((fonte, i) => <li key={`${fonte}-${i}`}>{fonte}</li>)}</ul></section>}
    {!!ambientais.length && <section aria-label="Dados ambientais considerados"><h4>Dados ambientais considerados</h4><ul>{ambientais.map((origem, i) => {
      const talhaoId = talhaoDaOrigem(origem);
      const talhao = talhoes.find(t => t.id === talhaoId);
      return <li key={`${origem.campo}-${i}`}>{talhaoId && `${talhao ? talhao.nome : "Talhão fora do contexto"} · `}{rotuloCampo(origem.campo)}: {numero(origem.valor)} {unidadeOrigem(origem.unidade)} · {nomeOrigemAmbiental(origem.origem, origem.fonte)}
        {origem.fonte && <details><summary>Referência preservada</summary><p>{textoReferencia(origem.fonte)}</p></details>}</li>;
    })}</ul></section>}
    {!!biomassas.length && <OrigemQueimaDetalhe origens={biomassas} talhoes={talhoes} />}
    {!!dependencias.length && <section aria-label="Dependências consideradas"><h4>Dependências consideradas</h4><ul>{dependencias.map((origem, i) => <li key={`${origem.motor}-${i}`}><strong>{nomesMotor[origem.motor]}</strong>{origem.campo ? ` · ${rotuloCampo(origem.campo)}` : ""}{origem.unidade ? ` · ${unidadeOrigem(origem.unidade)}` : ""}</li>)}</ul></section>}
    {!!aplicacoes.length && <>{aplicacoes.map(a => {
      const talhao = a.talhaoId ? talhoes.find(t => t.id === a.talhaoId)?.nome ?? a.talhaoId : null;
      const tipo = rotuloTipoAplicacao(a);
      const metais = detalhesMetaisAplicacao(a);
      return <section key={`${a.entradaId}-${a.talhaoId || "ciclo"}`} aria-label={talhao ? `Aplicação normalizada em ${talhao}` : "Aplicação consolidada normalizada"}><h4>{tipo}{talhao ? ` · ${talhao}` : ""}</h4>
        {a.areaAtividadeHa != null && <p>Área da aplicação: {numero(a.areaAtividadeHa)} ha</p>}
        {"classificacao" in a && a.fonteClassificacao && <p>Referência da classificação: {textoReferencia(a.fonteClassificacao)}.</p>}
        {fonteAplicacao(a) && <p>Registro da aplicação: {fonteAplicacao(a)}</p>}
        {unidadeTeorAplicacao(a) && <p>Unidade do teor de N: {unidadeTeorAplicacao(a)}</p>}
        {"tipo" in a && a.conversao && <p>{a.conversao}</p>}
        {quantidadeOriginal(a) && <p>Quantidade original: {quantidadeOriginal(a)}</p>}
        {metais.quantidadeNaBaseTeor != null && <p>Quantidade na base do teor: {numero(metais.quantidadeNaBaseTeor)} {unidadeBaseTeor(metais.unidadeTeor)} · unidade do teor: {metais.unidadeTeor || "não informada"}.</p>}
        {metais.unidadeTeor === "mg/kg MS" && metais.composicaoMetais?.fracaoMateriaSeca && <p>Matéria seca da aplicação: {formatarDecimal(metais.composicaoMetais.fracaoMateriaSeca.valor)} {unidadeOrigem(metais.composicaoMetais.fracaoMateriaSeca.unidade)}{metais.composicaoMetais.fonteMateriaSeca ? ` · registro histórico: ${textoReferencia(metais.composicaoMetais.fonteMateriaSeca)}` : ""}.</p>}
        {metais.fonteComposicaoNpk && <p>Fonte da composição NPK original: {textoReferencia(metais.fonteComposicaoNpk)}.</p>}
        {metais.massaMetaisMgAno && <section aria-label="Massa de metais da aplicação"><h5>Massa de metais da aplicação</h5><ul>{Object.entries(metais.massaMetaisMgAno).map(([metal, valor]) => <li key={metal}>{metal.charAt(0).toUpperCase() + metal.slice(1).toLowerCase()}: {valor == null ? "Não disponível" : `${numero(valor)} mg/ano`}</li>)}</ul></section>}
        <dl>{Object.entries(valoresAplicacao(a)).map(([chave, valor]) => <div key={chave}><dt>{medidasAplicacao[chave] || rotuloCampo(chave)}</dt><dd>{numero(valor)}{!medidasAplicacao[chave] && unidadeCampo(chave)}</dd></div>)}</dl>
      </section>;
    })}</>}
  </details>;
}

function OrigemQueimaDetalhe({ origens, talhoes }: { origens: OrigemBiomassaSnapshot[]; talhoes: SnapshotCiclo["contextoRevisao"]["talhoes"] }) {
  return <section aria-label="Origem da queima"><h4>Origem da queima</h4><p>Uma ocorrência de queima alimenta os resultados relacionados. A área e a massa abaixo são a origem congelada do cálculo.</p>
    {origens.map((origem, index) => {
      const talhao = origem.talhaoId ? talhoes.find(item => item.id === origem.talhaoId)?.nome ?? "Talhão fora do contexto" : "Ciclo consolidado";
      return <dl className="mt-result-details" key={`${origem.id}-${origem.talhaoId || "ciclo"}-${index}`}>
        <div><dt>Talhão</dt><dd>{talhao}</dd></div>
        {origem.declaracao === "NAO_OCORREU" ? <div><dt>Situação da queima</dt><dd>Não ocorreu</dd></div> : <>
        <div><dt>Área queimada</dt><dd>{numero(valorNumerico(origem.areaQueimadaHa))} {unidadeMedida(origem.areaQueimadaHa, "ha")}</dd></div>
        <div><dt>Massa disponível</dt><dd>{numero(valorNumerico(origem.massaCombustivelKgHa))} {unidadeMedida(origem.massaCombustivelKgHa, "kg/ha")}</dd></div>
        {origem.massaQueimadaKg != null && <div><dt>Massa efetivamente queimada</dt><dd>{numero(origem.massaQueimadaKg)} kg</dd></div>}
        <div><dt>Tipo de biomassa</dt><dd>{rotuloBiomassa(origem.nomeTipoResiduo, origem.tipoResiduo)}</dd></div>
        <div><dt>Categoria dos fatores</dt><dd>{rotuloBiomassa(origem.nomeCategoriaFatorEmissao, origem.categoriaFatorEmissao)}</dd></div>
        </>}
        {origem.fonte && <div><dt>Fonte dos dados da queima</dt><dd>{textoReferencia(origem.fonte)}</dd></div>}
      </dl>;
    })}
  </section>;
}

function fontesCarbonoDocumento(documento: SnapshotCiclo["documento"], motor: MotorCiclo) {
  const fontes: string[] = [];
  const carbono = documento.contextoCarbono;
  if (motor === "CARBON_UPTAKE" && carbono?.fracaoCarbonoMateriaSeca?.valor) {
    const modo = modoProducao(documento.contextoAmbiental, carbono);
    const emUso = modo.ativo && modo.campos.includes("fracaoCarbonoMateriaSeca");
    fontes.push(`Fração de carbono ${emUso ? "personalizada" : "guardada sem efeito neste resultado"}: ${formatarDecimal(carbono.fracaoCarbonoMateriaSeca.valor)} ${normalizarUnidade(carbono.fracaoCarbonoMateriaSeca.unidade)}${carbono.fonteFracaoCarbono ? ` · Registro histórico: ${textoReferencia(carbono.fonteFracaoCarbono)}` : ""}${emUso && Number(carbono.fracaoCarbonoMateriaSeca.valor) === 0 ? " · Zero utiliza a fração padrão" : ""}`);
  }
  const luc = carbono?.lucBrluc;
  if (motor === "LUC_BRLUC" && luc?.taxa?.valor) {
    fontes.push(`Taxa anual de LUC: ${formatarDecimal(luc.taxa.valor)} ${normalizarUnidade(luc.taxa.unidade)}`);
  }
  const entradas = documento.etapas.flatMap(etapa => [...etapa.entradas, ...(etapa.recortes?.flatMap(recorte => recorte.entradas) ?? [])]);
  entradas.forEach(entrada => {
    if (motor === "CO2_FOSSIL" && entrada.co2Fossil && entrada.declaracao === "INFORMADO" && entrada.co2Fossil.tipo !== "NAO_FONTE_CO2_FOSSIL") {
      const produto = rotuloProdutoEntrada(entrada);
      const tipo = rotuloCo2Fossil(entrada.co2Fossil.tipo);
      fontes.push(`${produto && produto !== tipo ? `${produto} · ` : ""}${tipo}${entrada.co2Fossil.fonte ? ` · Registro histórico: ${textoReferencia(entrada.co2Fossil.fonte)}` : ""}`);
    }
  });
  return fontes;
}

function rotuloCo2Fossil(tipo: string) {
  return ({
    CALCARIO_NAO_DOLOMITICO: "Calcário não dolomítico",
    CALCARIO_DOLOMITICO: "Calcário dolomítico",
    UREIA: "Ureia",
    UAN: "UAN",
    UAS: "UAS",
  } as Record<string, string>)[tipo] || "Classificação de CO₂ fóssil";
}

function coletarOrigens(snapshot: SnapshotCiclo): OrigemSnapshot[] {
  const adaptacao = snapshot.adaptacao;
  const candidatas = [
    ...listaOrigens(snapshot.aplicacoesNormalizadas),
    ...listaOrigens(snapshot.origens),
    ...listaOrigens(snapshot.origensAmbientais),
    ...listaOrigens(snapshot.dependencias),
    ...listaOrigens(adaptacao?.origensAplicacoes),
    ...listaOrigens(adaptacao?.origensAmbientais),
    ...listaOrigens(adaptacao?.origensQueima),
  ];
  const vistas = new Set<string>();
  return candidatas.filter(origem => {
    const chave = chaveOrigem(origem);
    if (vistas.has(chave)) return false;
    vistas.add(chave);
    return true;
  });
}

function listaOrigens(valor?: OrigemSnapshot[] | null): OrigemSnapshot[] {
  return Array.isArray(valor) ? valor.filter(isOrigemSnapshot) : [];
}

function chaveOrigem(origem: OrigemSnapshot) {
  if (isOrigemBiomassa(origem)) return `biomassa:${origem.id}:${origem.talhaoId || ""}`;
  if (isAplicacaoNormalizada(origem)) return `aplicacao:${origem.entradaId}:${origem.etapaId || ""}:${origem.talhaoId || ""}:${"tipo" in origem ? origem.tipo : origem.tipoEntrada}`;
  if (isOrigemAmbiental(origem)) return `ambiental:${talhaoDaOrigem(origem)}:${origem.campo}:${origem.valor}:${origem.unidade}:${origem.fonte}`;
  return `dependencia:${origem.motor}:${origem.campo || ""}:${origem.snapshotId || ""}`;
}

type ObjetoSnapshot = { [chave: string]: unknown };
function isObjetoSnapshot(valor: unknown): valor is ObjetoSnapshot { return typeof valor === "object" && valor !== null; }

function isOrigemSnapshot(origem: unknown): origem is OrigemSnapshot {
  return isOrigemBiomassa(origem) || isAplicacaoNormalizada(origem) || isOrigemAmbiental(origem) || isOrigemDependencia(origem);
}

function isAplicacaoNormalizada(origem: unknown): origem is AplicacaoNormalizada {
  return isObjetoSnapshot(origem) && !isOrigemBiomassa(origem) && typeof origem.entradaId === "string";
}

function talhaoDaOrigem(origem: OrigemAmbientalSnapshot) {
  return "talhaoId" in origem && typeof origem.talhaoId === "string" ? origem.talhaoId : "";
}

function isOrigemAmbiental(origem: unknown): origem is OrigemAmbientalSnapshot {
  return isObjetoSnapshot(origem) && origem.tipo === "AMBIENTAL" && typeof origem.campo === "string" && typeof origem.valor === "number";
}

function isOrigemDependencia(origem: unknown): origem is OrigemDependenciaSnapshot {
  return isObjetoSnapshot(origem) && typeof origem.motor === "string" && !isAplicacaoNormalizada(origem) && !isOrigemAmbiental(origem);
}

function isOrigemBiomassa(origem: unknown): origem is OrigemBiomassaSnapshot {
  return isObjetoSnapshot(origem) && origem.tipo === "QUEIMA" && typeof origem.id === "string";
}

function unidadeOrigem(unidade?: string) {
  if (!unidade) return "unidade não informada";
  return normalizarUnidade(unidade);
}

function normalizarUnidade(unidade: string) {
  return unidade.replace(/NO3/g, "NO₃").replace(/NO2/g, "NO₂").replace(/NH3/g, "NH₃").replace(/N2O/g, "N₂O").replace(/CO2/g, "CO₂")
    .replace(/P2O5/g, "P₂O₅").replace(/K2O/g, "K₂O").replace(/fracao/g, "fração")
    .replace(/\*year/gi, "/ano").replace(/\*ano/gi, "/ano").replace(/m3/g, "m³");
}

function rotuloTipoAplicacao(aplicacao: AplicacaoNormalizada) {
  if ("classificacao" in aplicacao) {
    const fonte = rotuloCo2Fossil(aplicacao.classificacao);
    const produto = aplicacao.produto && rotuloFertilizante(aplicacao.produto);
    return produto && produto !== fonte ? `${fonte} · ${produto}` : fonte;
  }
  const tipos: Record<string, string> = {
    MINERAL: "Fertilizante mineral", ESTERCO: "Esterco", VINHACA: "Vinhaça",
    FERTILIZANTE_MINERAL: "Fertilizante mineral", FERTILIZANTE_ORGANICO: "Fertilizante orgânico",
    TORTA_FILTRO: "Torta de filtro", N_TOTAL_SEM_FATOR_NH3: "Aplicação de nitrogênio total",
  };
  return tipos["tipo" in aplicacao ? aplicacao.tipo : aplicacao.tipoEntrada] || "Aplicação agrícola";
}

function fonteAplicacao(aplicacao: AplicacaoNormalizada) {
  return "tipo" in aplicacao
    ? textoReferencia(aplicacao.fonte)
    : textoReferencia(aplicacao.fonteN || aplicacao.fonteComposicao);
}

function unidadeTeorAplicacao(aplicacao: AplicacaoNormalizada) {
  return "tipo" in aplicacao ? aplicacao.unidadeTeorN : aplicacao.unidadeN;
}

function quantidadeOriginal(aplicacao: AplicacaoNormalizada) {
  if (!aplicacao.quantidadeOriginal) return "";
  return `${formatarDecimal(aplicacao.quantidadeOriginal.valor)} ${unidadeOrigem(aplicacao.quantidadeOriginal.unidade)}`;
}

type DetalhesMetaisAplicacao = {
  quantidadeNaBaseTeor?: number;
  unidadeTeor?: string;
  massaMetaisMgAno?: Record<string, number | null>;
  fonteComposicaoNpk?: string;
  composicaoMetais?: MetaisComposicao;
};

function unidadeBaseTeor(unidade?: string) {
  return ({
    "mg/kg produto": "kg produto",
    "mg/kg MS": "kg MS",
    "mg/L": "L",
    "mg/kg N": "kg N",
    "mg/kg P2O5": "kg P₂O₅",
    "mg/kg K2O": "kg K₂O",
  } as Record<string, string>)[unidade || ""] || "unidade da base";
}

function detalhesMetaisAplicacao(aplicacao: AplicacaoNormalizada): DetalhesMetaisAplicacao {
  return aplicacao as AplicacaoNormalizada & DetalhesMetaisAplicacao;
}

function valoresAplicacao(aplicacao: AplicacaoNormalizada): Record<string, number> {
  if ("tipo" in aplicacao) return aplicacao.valores ?? {};
  return {
    ...("classificacao" in aplicacao ? { quantidadeKg: aplicacao.quantidadeKg,
      ...(aplicacao.nitrogenioKgHa != null ? { nitrogenioKgHa: aplicacao.nitrogenioKgHa } : {}) } : {}),
    ...(aplicacao.doseKgHa != null ? { doseKgHa: aplicacao.doseKgHa } : {}),
    ...(aplicacao.volumeM3Ha != null ? { volumeM3Ha: aplicacao.volumeM3Ha } : {}),
    ...(aplicacao.percentualN != null ? { percentualN: aplicacao.percentualN } : {}),
    ...(aplicacao.nitrogenioTotalKgNHa != null ? { nitrogenioTotalKgNHa: aplicacao.nitrogenioTotalKgNHa } : {}),
  };
}

function ResultadosPorRecorte({ snapshot }: { snapshot: SnapshotCiclo }) {
  const recortes = snapshot.subexecucoes ?? [];
  const talhoes = snapshot.contextoRevisao?.talhoes ?? [];
  const etapas = snapshot.documento?.etapas ?? [];
  if (!recortes.some(r => r.talhaoId) && recortes.length < 2) return null;
  return <details className="mt-result-origin"><summary>Resultados por recorte</summary>
    <p>{snapshot.situacao === "COM_ERRO" ? "Este cálculo não foi concluído. Os valores abaixo ficam apenas no histórico e não entram nos totais da prévia. Confira o motivo e os dados do Ciclo." : "Estas parcelas compõem o total do Ciclo. A consolidação soma as massas e recalcula as intensidades."}</p>
    {recortes.map((recorte, i) => {
      const talhao = talhoes.find(t => t.id === recorte.talhaoId);
      const etapa = etapas.find(e => e.id === recorte.etapaId);
      const titulo = recorte.talhaoId ? `Resultado do Talhão ${talhao?.nome ?? recorte.talhaoId}` : `Resultado do bloco consolidado ${i + 1}`;
      const adaptacao = recorte.adaptacao;
      return <section className="mt-stage-parcel" key={`${recorte.etapaId}-${recorte.talhaoId}-${i}`} aria-label={titulo}>
        <h4>{titulo}</h4>{etapa && <p>{etapa.nome}</p>}
        {adaptacao && <p>Área de atividade: {numero(adaptacao.areaHa)} ha.</p>}
        {adaptacao?.entrada?.contexto && <p>pH {numero(adaptacao.entrada.contexto.phSolo)} · {origemPh(adaptacao.phOrigem)}</p>}
        {snapshot.motor === "BIOMASSA_QUEIMADA" && recorte.situacao === "NAO_APLICAVEL" && <p>Foi declarado que não houve queima neste Talhão.</p>}
        {recorte.resultado && adaptacao && <ResumoRecorte motor={snapshot.motor} resultado={recorte.resultado} adaptacao={adaptacao} />}
        {recorte.situacao === "AGREGADO_NO_CICLO" && <p>As massas aplicadas neste recorte compõem o cálculo de CO₂ fóssil do Ciclo. Consulte as quantidades em Origem e aplicações do resultado.</p>}
        {adaptacao?.producaoTon == null && recorte.talhaoId && <p>{snapshot.documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Indicador por produto indisponível neste recorte." : "Produção sem distribuição territorial. O indicador por produto é calculado apenas para o Ciclo."}</p>}
        {recorte.erro && <p role="alert" className="mt-error">{textoReferencia(recorte.erro)}</p>}
      </section>;
    })}
  </details>;
}

function ResumoRecorte({ motor, resultado, adaptacao }: { motor: MotorCiclo; resultado: ResultadoMotorCiclo; adaptacao: { producaoTon: number | null } }) {
  if (motor === "AMONIA") { const r = resultado as AmoniaResultadoCiclo; return <p>{numero(r.totalKgNh3Talhao)} kg NH₃ · {numero(r.totalKgNh3Ha)} kg NH₃/ha{r.porToneladaKgNh3 != null ? ` · produção ${numero(adaptacao.producaoTon)} t · ${numero(r.porToneladaKgNh3)} kg NH₃/t` : ""}.</p>; }
  if (motor === "NITRATE_LEACHING" && isNitrate(resultado)) return <p>{numero(resultado.nitratoLciKgNo3HaAno)} kg NO₃/ha/ano LCI · {numero(resultado.nitratoTotalTecnicoKgNo3HaAno)} kg NO₃/ha/ano total técnico.</p>;
  if (motor === "NO2" && isNo2(resultado)) return <p>{numero(resultado.emissaoNo2KgTalhao)} kg NO₂ · {numero(resultado.emissaoNo2KgHa)} kg NO₂/ha.</p>;
  if (motor === "N2O_AR" && isN2O(resultado)) return <p>{numero(resultado.n2oTotalKg)} kg N₂O/ano · {numero(resultado.n2oTotalKgHa)} kg N₂O/ha/ano.</p>;
  if (motor === "BIOMASSA_QUEIMADA" && isBiomassa(resultado)) return <p>{numero(resultado.areaQueimadaHa)} ha queimados · {numero(resultado.massaQueimadaKg)} kg de biomassa efetivamente queimada · {rotuloBiomassa(resultado.nomeTipoResiduo, resultado.tipoResiduo)}.</p>;
  if (motor === "CARBON_UPTAKE" && isCarbon(resultado)) return <p>{numero(resultado.co2CapturadoKgTalhao)} kg CO₂ · {numero(resultado.co2CapturadoKgHa)} kg CO₂/ha · remoção positiva pela produção.</p>;
  if (motor === "CO2_FOSSIL" && isCo2Fossil(resultado)) return <p>{numero(resultado.co2FossilKg)} kg CO₂ · {numero(resultado.co2FossilKgHa)} kg CO₂/ha · emissão fóssil das aplicações.</p>;
  if (motor === "LUC_BRLUC" && isLucBrluc(resultado)) return <p>{numero(resultado.co2LucKgTalhaoAno)} kg CO₂/ano · {numero(resultado.co2LucKgHaAno)} kg CO₂/ha/ano · taxa anual externa.</p>;
  if (motor === "FOSFORO_AGUA" && isFosforo(resultado)) return <ResultadoFosforoAgua resultado={resultado} />;
  if (motor === "METAIS_PESADOS" && isMetais(resultado)) return <ResultadoMetaisPesados resultado={resultado} />;
  return null;
}

function isNitrate(resultado: ResultadoMotorCiclo): resultado is Extract<ResultadoMotorCiclo, { nitratoLciKgNo3HaAno: number }> {
  return "nitratoLciKgNo3HaAno" in resultado;
}
function isNo2(resultado: ResultadoMotorCiclo): resultado is Extract<ResultadoMotorCiclo, { emissaoNo2KgHa: number }> {
  return "emissaoNo2KgHa" in resultado;
}
function isN2O(resultado: ResultadoMotorCiclo): resultado is Extract<ResultadoMotorCiclo, { n2oTotalKgHa: number }> {
  return "n2oTotalKgHa" in resultado;
}
function isCarbon(resultado: ResultadoMotorCiclo): resultado is CarbonUptakeResultado {
  return "co2CapturadoKgHa" in resultado;
}
function isCo2Fossil(resultado: ResultadoMotorCiclo): resultado is Co2FossilResultado {
  return "co2FossilKg" in resultado;
}
function isLucBrluc(resultado: ResultadoMotorCiclo): resultado is LucBrlucResultado {
  return "co2LucKgHaAno" in resultado;
}
function isBiomassa(resultado: ResultadoMotorCiclo): resultado is BiomassaQueimadaResultado {
  return "emissoes" in resultado && typeof resultado.emissoes === "object" && resultado.emissoes !== null && "noxKg" in resultado.emissoes;
}
function isFosforo(resultado: ResultadoMotorCiclo): resultado is FosforoAguaResultado {
  return "fosforoAguaKgPHaAno" in resultado;
}
function isMetais(resultado: ResultadoMotorCiclo): resultado is MetaisPesadosResultado {
  return "erosaoAguaSuperficialKgHaAno" in resultado && "soloAgricolaKgHaAno" in resultado;
}

function substancia(motor: MotorCiclo) {
  return motor === "AMONIA" ? "NH₃" : motor === "NITRATE_LEACHING" ? "NO₃" : motor === "NO2" ? "NO₂" : motor === "N2O_AR" ? "N₂O" : motor === "FOSFORO_AGUA" ? "P" : motor === "METAIS_PESADOS" ? "metais" : "CO₂";
}

function unidadeContribuicao(motor: MotorCiclo, unidade: string) {
  const base = normalizarUnidade(unidade.trim());
  if (motor === "BIOMASSA_QUEIMADA") return base || "kg";
  const simbolo = substancia(motor);
  if (motor === "METAIS_PESADOS") return base || "kg";
  if (motor === "N2O_AR" || motor === "NITRATE_LEACHING" || motor === "LUC_BRLUC" || motor === "FOSFORO_AGUA") {
    if (base.includes(simbolo)) return base.includes("/ano") ? base : `${base}/ano`;
    return base.endsWith("/ano") ? `${base.slice(0, -4)} ${simbolo}/ano` : `${base || "kg"} ${simbolo}/ano`;
  }
  return base.includes(simbolo) ? base : `${base || "kg"} ${simbolo}`;
}

function rotuloDirecao(direcao?: string, compartimento?: string, subcompartimento?: string) {
  if (direcao === "REMOCAO_DO_AR" || direcao === "REMOCAO") return "Direção: remoção do ar";
  if (direcao === "SAIDA" || direcao === "EMISSAO") {
    if (compartimento === "AGUA") return `Direção: saída para água${subcompartimento === "SUPERFICIAL" ? " superficial" : ""}`;
    if (compartimento === "SOLO") return "Direção: saída para o solo";
    return "Direção: saída para o ar";
  }
  return "Direção registrada";
}

function rotuloOrigemCarbono(origem?: string) {
  if (origem === "FCR_DATA") return "FCR da cultura";
  if (origem === "PADRAO_WFLDB_2019") return "Padrão de carbono WFLDB 2019";
  if (origem === "MANUAL") return "Valor manual do Ciclo";
  return origem ? "Fonte registrada" : "Origem não informada";
}

function rotuloBaseTemporal(base?: string) {
  if (base === "ANUAL" || base === "ANUALMENTE" || base === "POR_ANO") return "Base anual explícita";
  if (base === "CICLO" || base === "POR_CICLO") return "Base do Ciclo";
  if (base === "EVENTO" || base === "POR_EVENTO") return "Por evento de queima";
  return base ? "Base temporal registrada" : "Base temporal pendente";
}

function unidadeDetalhe(motor: MotorCiclo, detalhe: { item: string; resultado?: number; resultadoKgNo3HaAno?: number; emissaoKgNh3Ha?: number }) {
  if (detalhe.resultadoKgNo3HaAno != null || motor === "NITRATE_LEACHING") return " kg NO₃/ha/ano";
  if (detalhe.emissaoKgNh3Ha != null) return " kg NH₃/ha";
  if (motor === "NO2") return detalhe.item === "emissaoNo2KgHa" ? " kg NO₂/ha" : " kg N/ha";
  if (motor === "N2O_AR") return " kg N₂O/ano";
  return "";
}

function rotuloContribuicao(motor: MotorCiclo) {
  return motor === "AMONIA" ? "Emissão de Amônia para o ar."
    : motor === "NITRATE_LEACHING" ? "Lixiviação de nitrato."
        : motor === "NO2" ? "Emissão de NO₂ da fertilização para o ar."
          : motor === "N2O_AR" ? "Emissão de N₂O para o ar."
            : motor === "CARBON_UPTAKE" ? "Remoção de CO₂ da atmosfera pela produção."
              : motor === "CO2_FOSSIL" ? "Emissão de CO₂ fóssil das aplicações."
                : motor === "BIOMASSA_QUEIMADA" ? "Emissões separadas da queima de biomassa para o ar."
                  : motor === "FOSFORO_AGUA" ? "Emissão anual de fósforo para água superficial pela erosão."
                    : motor === "METAIS_PESADOS" ? "Emissões anuais de metais pesados para água e solo."
                      : "Emissão anual externa por mudança de uso da terra.";
}

const rotulosCampo: Record<string, string> = {
  areaQueimadaHa: "Área queimada",
  massaCombustivelKgHa: "Massa seca disponível por área",
  massaQueimadaKg: "Massa queimada",
  fatorCombustao: "Fração de combustão",
  fatorEmissaoGKg: "Fator de emissão",
  conversaoGParaKg: "Conversão de gramas em quilogramas",
  conversaoToneladaParaKg: "Conversão de toneladas em quilogramas",
  kErodibilidade: "Erodibilidade do solo (K)",
  lsDeclividade: "Declividade (LS)",
  c1FatorCultura: "Fator de cultura (C1)",
  c2FatorPreparoSolo: "Fator de preparo do solo (C2)",
  rErosividade: "Erosividade da chuva (R)",
  fatorPraticaConservacionista: "Fator de prática conservacionista",
  teorFosforoTopsoilKgPKgSolo: "Teor de fósforo na camada superficial do solo",
  fatorEnriquecimentoFosforo: "Fator de enriquecimento de fósforo",
  fracaoSoloErodidoChegaRio: "Fração do solo erodido que chega ao rio",
  massaKg: "Massa do produto aplicado",
  fatorKgCPorKg: "Fator de emissão de carbono",
  carbonoKgC: "Carbono emitido",
  fatorConversaoCParaCo2: "Conversão de carbono em CO₂",
  carbonoMateriaSecaKgHa: "Carbono da matéria seca",
  suprimentoNitrogenioKgNHa: "Suprimento de nitrogênio",
  nitrogenioOrganicoSoloKgNHa: "Nitrogênio orgânico do solo",
  nitrogenioAbsorvidoCulturaKgNHa: "Nitrogênio absorvido pela cultura",
  fracLeach: "Fração de nitrogênio lixiviado",
  fracaoResiduosRemovida: "Fração dos resíduos removida",
  fracaoAreaRenovadaAnualmente: "Fração da área renovada por ano",
  perdaCarbonoSoloTC: "Perda de carbono do solo",
  relacaoCnMateriaOrganicaSolo: "Relação C/N da matéria orgânica do solo",
  amoniaMineralKgNh3Ha: "Amônia de fertilizantes minerais",
  amoniaManureKgNh3Ha: "Amônia do esterco",
  amoniaVinhacaKgNh3Ha: "Amônia da vinhaça",
  emissaoNo2KgHa: "Emissão de NO₂",
  soloErodidoMedidoKgHaAno: "Solo erodido medido",
  fatorAcumulacaoMetais: "Fator de acumulação de metais",
  fatorErosaoMetais: "Fator de erosão até a água",
  fracaoMateriaSecaNecessaria: "Matéria seca necessária da colheita",
  fracaoMateriaSecaManual: "Matéria seca personalizada da colheita",
  fracaoMateriaSecaColheita: "Fração de matéria seca da colheita",
  rendimentoFrescoKgHa: "Rendimento fresco",
  fracaoMateriaSeca: "Fração de matéria seca",
  rendimentoMateriaSecaKgHa: "Rendimento de matéria seca",
  fracaoCarbonoMateriaSeca: "Fração de carbono da matéria seca",
  co2CapturadoKgHa: "CO₂ removido por área",
  co2CapturadoKgTalhao: "CO₂ removido no Ciclo",
  porToneladaKgCo2: "CO₂ por tonelada",
  calcarioNaoDolomiticoKg: "Calcário não dolomítico",
  calcarioDolomiticoKg: "Calcário dolomítico",
  ureiaKg: "Ureia",
  uanKg: "UAN",
  uasKg: "UAS",
  co2FossilKg: "CO₂ fóssil total",
  co2FossilKgHa: "CO₂ fóssil por área",
  emissaoLucTco2HaAno: "Taxa LUC externa",
  co2LucKgHaAno: "CO₂ LUC por área e ano",
  co2LucKgTalhaoAno: "CO₂ LUC anual do Ciclo",
  emissaoKgCo2HaAno: "Emissão LUC por área e ano",
  nitratoLixiviadoDiretoKgNo3HaAno: "Nitrato lixiviado direto",
  nitratoResiduosSoloKgNo3HaAno: "Nitrato dos resíduos no solo",
  aguaAnualMmAno: "Água anual",
  precipitacaoMmAno: "Precipitação",
  irrigacaoMmAno: "Irrigação",
  teorArgilaPercentual: "Teor de argila",
  profundidadeRaizM: "Profundidade de raiz",
  carbonoOrganicoSolo: "C orgânico do solo",
  carbonoOrganicoPercentual: "C orgânico convertido",
  nitrogenioAplicadoTotalKgNHa: "Nitrogênio aplicado total",
  nitrogenioMineralKgNHa: "Nitrogênio mineral",
  nitrogenioOrganicoKgNHa: "Nitrogênio orgânico",
  nitrogenioVinhacaKgNHa: "Nitrogênio da vinhaça",
  nitrogenioVolatilizadoComoNh3NKgNHa: "Nitrogênio volatilizado como NH₃",
  nitrogenioResiduosCulturaKgNHa: "Nitrogênio dos resíduos da cultura",
  nitrogenioPastejoKgNHa: "Nitrogênio do pastejo",
  nitrogenioMineralizadoSoloKgNHa: "Nitrogênio mineralizado no solo",
  amoniaTotalKgNh3Ha: "Amônia total",
  nitrogenioBaseNo2KgNHa: "Base de N para NO₂",
  emissaoNoxNKgNHa: "NOx-N antes da conversão",
  conversaoNoxNParaNo2: "Conversão de NOx-N para NO₂",
  nitratoLciKgNo3HaAno: "Nitrato LCI",
  nitratoTotalTecnicoKgNo3HaAno: "Nitrato total técnico",
  nitratoTotalTecnicoKgNo3TalhaoAno: "Nitrato total técnico do Ciclo",
  fatorEmissaoNoxN: "Fator de emissão de NOx-N",
  nitrogenioNoxN: "Nitrogênio NOx",
  conversaoNh3ParaN: "Conversão de NH₃ para N",
  nitrogenioNoxNKgNHa: "Nitrogênio NOx-N",
  n2oTotalKg: "N₂O total",
  n2oTotalKgHa: "N₂O total por área",
  n2oDiretoKg: "N₂O direto",
  n2oIndiretoKg: "N₂O indireto",
  n2oNInsumosKg: "N₂O-N de insumos",
  n2oNSolosOrganicosKg: "N₂O-N de solos orgânicos",
  n2oNPastejoKg: "N₂O-N de pastejo",
  n2oNDeposicaoAtmosfericaKg: "N₂O-N de deposição atmosférica",
  n2oNLixiviacaoEscoamentoKg: "N₂O-N de lixiviação/escoamento",
  conversaoN2ONParaN2O: "Conversão de N₂O-N para N₂O",
  fracGasf: "Fração de gases de fertilizantes",
  fracGasm: "Fração de gases de fontes orgânicas",
  nitrogenioVolatilizadoMineralKgN: "N volatilizado de fertilizantes minerais",
  nitrogenioVolatilizadoOrganicoKgN: "N volatilizado de fontes orgânicas",
  nitrogenioVolatilizadoPastejoKgN: "N volatilizado do pastejo",
  fatorNoxN: "Fator de emissão de NOx-N",
  fracaoVolatilizacaoPastejo: "Fração de volatilização do pastejo",
  fatorLixiviacaoEf5: "Fator de lixiviação (EF5)",
  hectaresTalhao: "Área do recorte",
  produtividadeTonHa: "Produtividade",
};
const unidadesCampo: Record<string, string> = {
  massaKg: " kg", fatorKgCPorKg: " kg C/kg de produto", carbonoKgC: " kg C", fatorConversaoCParaCo2: " kg CO₂/kg C",
  carbonoMateriaSecaKgHa: " kg C/ha", conversaoToneladaParaKg: " kg/t",
  suprimentoNitrogenioKgNHa: " kg N/ha", nitrogenioOrganicoSoloKgNHa: " kg N/ha", nitrogenioAbsorvidoCulturaKgNHa: " kg N/ha",
  amoniaMineralKgNh3Ha: " kg NH₃/ha", amoniaManureKgNh3Ha: " kg NH₃/ha", amoniaVinhacaKgNh3Ha: " kg NH₃/ha",
  conversaoNoxNParaNo2: " kg NO₂/kg N",
  nitrogenioVolatilizadoMineralKgN: " kg N", nitrogenioVolatilizadoOrganicoKgN: " kg N", nitrogenioVolatilizadoPastejoKgN: " kg N",
  fatorNoxN: " kg NOx-N/kg N", fracaoVolatilizacaoPastejo: "", fatorLixiviacaoEf5: " kg N₂O-N/kg N",
  doseKgHa: " kg produto/ha", volumeM3Ha: " m³/ha", percentualN: " %", nitrogenioTotalKgNHa: " kg N/ha", quantidadeKg: " kg produto", nitrogenioKgHa: " kg N/ha",
  aguaAnualMmAno: " mm/ano", precipitacaoMmAno: " mm/ano", irrigacaoMmAno: " mm/ano", teorArgilaPercentual: " %", profundidadeRaizM: " m",
  carbonoOrganicoSolo: " t C/ha", carbonoOrganicoPercentual: " %", nitrogenioAplicadoTotalKgNHa: " kg N/ha", amoniaTotalKgNh3Ha: " kg NH₃/ha",
  nitrogenioBaseNo2KgNHa: " kg N/ha", emissaoNoxNKgNHa: " kg N/ha", nitratoLciKgNo3HaAno: " kg NO₃/ha/ano",
  nitratoLixiviadoDiretoKgNo3HaAno: " kg NO₃/ha/ano", nitratoResiduosSoloKgNo3HaAno: " kg NO₃/ha/ano", nitratoTotalTecnicoKgNo3HaAno: " kg NO₃/ha/ano", nitratoTotalTecnicoKgNo3TalhaoAno: " kg NO₃/ano",
  nitrogenioMineralKgNHa: " kg N/ha", nitrogenioOrganicoKgNHa: " kg N/ha", nitrogenioVinhacaKgNHa: " kg N/ha", nitrogenioVolatilizadoComoNh3NKgNHa: " kg N/ha",
  nitrogenioResiduosCulturaKgNHa: " kg N/ha", nitrogenioPastejoKgNHa: " kg N/ha", nitrogenioMineralizadoSoloKgNHa: " kg N/ha",
  n2oTotalKg: " kg N₂O/ano", n2oTotalKgHa: " kg N₂O/ha/ano", n2oPorToneladaKg: " kg N₂O/t/ano", n2oDiretoKg: " kg N₂O/ano", n2oIndiretoKg: " kg N₂O/ano",
  n2oNInsumosKg: " kg N/ano (N₂O-N)", n2oNSolosOrganicosKg: " kg N/ano (N₂O-N)", n2oNPastejoKg: " kg N/ano (N₂O-N)", n2oNDeposicaoAtmosfericaKg: " kg N/ano (N₂O-N)", n2oNLixiviacaoEscoamentoKg: " kg N/ano (N₂O-N)",
  rendimentoFrescoKgHa: " kg/ha", rendimentoMateriaSecaKgHa: " kg/ha", co2CapturadoKgHa: " kg CO₂/ha", co2CapturadoKgTalhao: " kg CO₂",
  porToneladaKgCo2: " kg CO₂/t", calcarioNaoDolomiticoKg: " kg", calcarioDolomiticoKg: " kg", ureiaKg: " kg", uanKg: " kg", uasKg: " kg",
  co2FossilKg: " kg CO₂", co2FossilKgHa: " kg CO₂/ha", emissaoLucTco2HaAno: " tCO₂/ha/ano", co2LucKgHaAno: " kg CO₂/ha/ano", co2LucKgTalhaoAno: " kg CO₂/ano", emissaoKgCo2HaAno: " kg CO₂/ha/ano",
  fatorEmissaoNoxN: " kg NOx-N/kg N", conversaoNh3ParaN: " kg N/kg NH₃", conversaoN2ONParaN2O: " kg N₂O/kg N", fracGasf: "", fracGasm: "", hectaresTalhao: " ha", produtividadeTonHa: " t/ha",
};
function rotuloCampo(chave: string) { return rotulosCampo[chave] || chave.replace(/([A-Z])/g, " $1").replace(/^./, c => c.toUpperCase()); }
function unidadeCampo(chave: string) { return unidadesCampo[chave] || ""; }

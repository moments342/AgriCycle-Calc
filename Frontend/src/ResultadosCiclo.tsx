import { useEffect, useState } from "react";
import {
  ciclosApi,
  estadosCiclo,
  type AmoniaResultadoCiclo,
  type Ciclo,
  type ContribuicaoCiclo,
  type DependenciaMotor,
  type MotorCiclo,
  type AplicacaoNormalizada,
  type OrigemAmbientalSnapshot,
  type OrigemDependenciaSnapshot,
  type OrigemSnapshot,
  type MotorPrevia,
  type PreviaRevisao,
  type ResultadoMotorCiclo,
  type SnapshotCiclo,
} from "./ciclosApi";
import { ErroTrabalho } from "./trabalhoApi";
import { Dialogo } from "./Organizacao";

const mensagem = (e: unknown) => e instanceof Error ? e.message : "A confirmação não chegou. Repita para confirmar o mesmo comando.";
const numero = (valor: number | null | undefined) => typeof valor === "number" && Number.isFinite(valor)
  ? valor.toLocaleString("pt-BR", { minimumFractionDigits: 6, maximumFractionDigits: 6 }) : "não disponível";
const inteiro = (valor: number | null | undefined) => typeof valor === "number" && Number.isFinite(valor)
  ? valor.toLocaleString("pt-BR", { maximumFractionDigits: 6 }) : "não disponível";
const origemPh = (valor?: string) => (valor || "").replace("AJUSTE_BLOCO:", "Ajuste da etapa:").replace("AJUSTE_TALHAO:", "Ajuste do Talhão:").replace("AJUSTE_REVISAO:", "Ajuste da Revisão:").replace("REGIONAL:", "Referência regional:");
const climaRotulo: Record<string, string> = { WARM: "Quente", COOL: "Frio", TEMPERATE: "Temperado" };
const nomesMotor: Record<MotorCiclo, string> = { AMONIA: "Amônia", NITRATE_LEACHING: "Lixiviação de nitrato", NO2: "NO₂", N2O_AR: "N₂O" };
const rotulosBloqueio: Record<string, string> = {
  CAPACIDADES_NAO_INTEGRADAS: "Há capacidades de cálculo ainda não integradas.",
  CICLOS_EM_RASCUNHO: "Há Ciclos em rascunho.",
  MOTORES_PENDENTES: "Há motores aguardando dados ou resultado.",
  SEM_CONTRIBUICOES_NUMERICAS: "Nenhuma contribuição numérica atual está disponível.",
  MOTOR_COM_ERRO: "Um motor terminou com erro determinístico.",
};
const medidasAplicacao: Record<string, string> = { doseKgHa: "Dose (kg produto/ha)", quantidadeKgHa: "Massa (kg/ha)", fracaoNitrogenio: "Teor de N (kg N/kg produto)",
  fracaoP2o5: "Teor de P₂O₅ (kg/kg produto)", fracaoK2o: "Teor de K₂O (kg/kg produto)", kgNHa: "Nitrogênio (kg N/ha)", fatorGNh3PorKgN: "Fator (g NH₃/kg N)",
  tanKgNHa: "Nitrogênio amoniacal total (kg N/ha)", er: "Taxa de emissão (fração)", cApp: "Correção da aplicação (fração)", cx: "Fator combinado (fração)",
  volumeM3Ha: "Volume (m³/ha)", nitrogenioTotalKgNM3: "Teor de N (kg N/m³)", emissaoNh3NKgNHa: "NH₃-N emitido (kg N/ha)",
  percentualN: "Teor de N (%)", nitrogenioTotalKgNHa: "Nitrogênio total normalizado (kg N/ha)" };

export function situacaoMotor(situacao: string) {
  const rotulos: Record<string, string> = { ATUAL: "Atual", PENDENTE: "Pendente", DESATUALIZADO: "Desatualizado", COM_ERRO: "Com erro", NAO_APLICAVEL: "Não aplicável" };
  return rotulos[situacao] || "Situação indisponível";
}

function situacaoDependencia(situacao: string) {
  return situacao === "BLOQUEADO" ? "Bloqueado" : situacaoMotor(situacao);
}

export function textoBloqueio(codigo: string) {
  return rotulosBloqueio[codigo] || "Há um bloqueio de publicação que precisa de revisão.";
}

export function ConclusaoCiclo({ token, salvar, obterConfirmado, onConcluido, aoAguardarConfirmacao }: {
  token: string; salvar: () => Promise<boolean>; obterConfirmado: () => Ciclo; onConcluido: () => void; aoAguardarConfirmacao: (pendente: boolean) => void;
}) {
  const [aberto, setAberto] = useState(false), [ocupado, setOcupado] = useState(false), [erro, setErro] = useState("");
  const [conflito, setConflito] = useState(false), [incerta, setIncerta] = useState(false);
  const [preparado, setPreparado] = useState<{ ciclo: Ciclo; comando: Parameters<typeof ciclosApi.concluir>[2] } | null>(null);
  async function preparar() {
    if (incerta && preparado) { setAberto(true); return; }
    setOcupado(true); setErro("");
    try {
      if (!await salvar()) return;
      const ciclo = obterConfirmado(), revisao = await ciclosApi.listar(token, ciclo.revisaoId);
      const servidor = revisao.ciclos.find(c => c.id === ciclo.id);
      if (!servidor || servidor.versao !== ciclo.versao || servidor.estado !== "RASCUNHO") throw new Error("O Ciclo mudou. Volte aos Ciclos e reabra para conferir antes de concluir.");
      setPreparado({ ciclo, comando: { versaoEsperada: ciclo.versao, revisaoVersaoEsperada: revisao.revisaoVersao, chaveIdempotente: crypto.randomUUID() } });
      setConflito(false); setAberto(true);
    } catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  async function concluir() {
    if (!preparado || conflito || ocupado) return;
    setOcupado(true); setErro(""); aoAguardarConfirmacao(true);
    try {
      await ciclosApi.concluir(token, preparado.ciclo.id, preparado.comando);
      setIncerta(false); setAberto(false); onConcluido();
    } catch (error) {
      setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409);
      const respostaIncerta = !(error instanceof ErroTrabalho) || error.status >= 500;
      setIncerta(respostaIncerta); aoAguardarConfirmacao(respostaIncerta);
    } finally { setOcupado(false); }
  }
  return <div className="mt-conclusion"><button className="mt-primary" disabled={ocupado} onClick={() => void preparar()}>Concluir Ciclo</button>
    <p>Concluir valida o preenchimento e calcula as aplicações agrícolas e os motores de nitrogênio aplicáveis. O salvamento de rascunho mantém apenas os dados.</p>
    {erro && !aberto && <p role="alert" className="mt-error">{erro}</p>}
    {aberto && preparado && <Dialogo titulo="Concluir Ciclo" ocupado={ocupado} onFechar={() => setAberto(false)}>
      <p>{preparado.ciclo.documento.nome || `Ciclo ${preparado.ciclo.numero}`} · {preparado.ciclo.documento.area.valor} ha · {(preparado.ciclo.producaoTotal ?? preparado.ciclo.documento.producao).valor} {(preparado.ciclo.producaoTotal ?? preparado.ciclo.documento.producao).unidade} colhidas.</p>
      <p>Confira as aplicações. O Documento ficará somente leitura após a conclusão. Os cálculos aplicáveis usam as aplicações e os contextos salvos. NO₂ usa o resultado atual de Amônia; N₂O usa Amônia e nitrato. Resultados independentes permanecem disponíveis quando uma dependência está bloqueada.</p>
      {erro && <div role="alert" className="mt-error">{erro}{conflito && <p>Feche esta janela, volte aos Ciclos e reabra para conferir as versões atuais.</p>}</div>}
      <div className="mt-actions"><button disabled={ocupado} onClick={() => setAberto(false)}>Voltar ao preenchimento</button><button className="mt-primary" disabled={ocupado || conflito} onClick={() => void concluir()}>{ocupado ? "Concluindo…" : "Confirmar conclusão"}</button></div>
    </Dialogo>}
  </div>;
}

export function PreviaCiclos({ token, revisaoId, onVoltar }: { token: string; revisaoId: string; onVoltar: () => void }) {
  const [dados, setDados] = useState<PreviaRevisao | null>(null), [erro, setErro] = useState("");
  async function carregar() { try { setDados(await ciclosApi.previa(token, revisaoId)); setErro(""); } catch (e) { setErro(mensagem(e)); } }
  useEffect(() => { void carregar(); }, [token, revisaoId]);
  return <section className="mt-preview" aria-label="Prévia da Revisão"><div className="mt-section-head"><div><h2>Prévia da Revisão</h2><p>Resultados atuais dos Ciclos concluídos. Esta prévia ainda não é um resultado oficial.</p></div><button onClick={onVoltar}>Voltar aos Ciclos</button></div>
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>Recarregar prévia</button></div>}
    {!dados && !erro && <p role="status">Carregando prévia…</p>}
    {dados && <>{!dados.contribuicoes.length && <p>Ainda não há contribuições numéricas atuais.</p>}
      {!!dados.resumoCiclos.length && <section className="mt-form-panel"><h3>Ciclos desta Revisão</h3><ul>{dados.resumoCiclos.map(c => <li key={c.id}>Ciclo {c.numero}{c.nome ? ` · ${c.nome}` : ""} · {estadosCiclo[c.estado]}</li>)}</ul></section>}
      {dados.motores.map(motor => <MotorPreviaCard key={`${motor.cicloId}-${motor.motor}`} motor={motor} contribuicoes={dados.contribuicoes} />)}
      <section className="mt-cycle-pending"><h3>Capacidades ainda não integradas</h3>{dados.capacidadesNaoIntegradas.length
        ? <><p>As capacidades abaixo continuam pendentes e impedem tratar esta Revisão como completa.</p><ul>{dados.capacidadesNaoIntegradas.map(c => <li key={c}>{c}</li>)}</ul></>
        : <p>Nenhuma capacidade adicional está pendente no grafo atual.</p>}</section>
      {!!dados.bloqueiosPublicacao.length && <section className="mt-cycle-pending" aria-label="Bloqueios da publicação"><h3>Bloqueios da publicação</h3><ul>{dados.bloqueiosPublicacao.map(b => <li key={b}>{textoBloqueio(b)}</li>)}</ul></section>}
    </>}
  </section>;
}

function MotorPreviaCard({ motor, contribuicoes }: { motor: MotorPrevia; contribuicoes: ContribuicaoCiclo[] }) {
  const snapshot = motor.snapshotAtual;
  const resultado = snapshot?.resultado;
  const contribuicao = snapshot ? contribuicoes.find(c => c.snapshotId === snapshot.id) : undefined;
  const titulo = `${nomesMotor[motor.motor]} · Ciclo ${motor.cicloNumero} · ${situacaoMotor(motor.situacao)}`;
  return <article className="mt-form-panel" aria-label={titulo}><h3>{titulo}</h3>
    {motor.cicloNome && <p>{motor.cicloNome}</p>}
    {motor.motivo && <p>{motor.motivo} {motor.orientacao}</p>}
    {motor.dependencias?.length ? <Dependencias dependencias={motor.dependencias} /> : null}
    {snapshot?.erro && <p role="alert" className="mt-error">{snapshot.erro.mensagem} O erro foi registrado; este Ciclo não contribui com {nomesMotor[motor.motor]} na prévia.</p>}
    {resultado && <ResultadoMotor motor={motor.motor} resultado={resultado} contribuicao={contribuicao} />}
    {snapshot && <ResultadosPorRecorte snapshot={snapshot} />}
    {snapshot && <OrigemResultado snapshot={snapshot} />}
  </article>;
}

function Dependencias({ dependencias }: { dependencias: DependenciaMotor[] }) {
  return <section className="mt-result-dependencies" aria-label="Dependências do motor"><h4>Dependências do cálculo</h4><ul>{dependencias.map((dependencia, i) => <li key={`${dependencia.motor}-${i}`}>
    <strong>{nomesMotor[dependencia.motor]}</strong> · {situacaoDependencia(dependencia.situacao)}{dependencia.versaoMotor ? ` · ${dependencia.versaoMotor}` : ""}{dependencia.motivo ? ` · ${dependencia.motivo}` : ""}
  </li>)}</ul></section>;
}

function ResultadoMotor({ motor, resultado, contribuicao }: { motor: MotorCiclo; resultado: ResultadoMotorCiclo; contribuicao?: ContribuicaoCiclo }) {
  return <section className="mt-result-body" aria-label={`Resultado de ${nomesMotor[motor]}`}>
    {contribuicao ? <><p className="mt-result-number">{numero(contribuicao.quantidadeAbsoluta)} {unidadeContribuicao(motor, contribuicao.unidade)}</p><p>{rotuloContribuicao(motor)} A massa acima é a contribuição canônica atual.</p></> : <p className="mt-result-pending">Resultado calculado sem contribuição numérica atual. Confira o bloqueio e a origem antes de publicar.</p>}
    {motor === "AMONIA" && <ResumoAmonia resultado={resultado as AmoniaResultadoCiclo} />}
    {motor === "NITRATE_LEACHING" && <ResumoNitrate resultado={resultado} />}
    {motor === "NO2" && <ResumoNo2 resultado={resultado} />}
    {motor === "N2O_AR" && <ResumoN2O resultado={resultado} />}
  </section>;
}

function ResumoAmonia({ resultado }: { resultado: AmoniaResultadoCiclo }) {
  return <><p>Emissão de amônia para o ar. As parcelas abaixo já compõem o total canônico.</p><p>{numero(resultado.totalKgNh3Ha)} kg NH₃/ha · {numero(resultado.porToneladaKgNh3)} kg NH₃/t de produto</p>
    <h4>Componentes de diagnóstico</h4><dl className="mt-result-components">
      <div><dt>Fertilizantes minerais</dt><dd>{numero(resultado.componentes.fertilizantesMineraisKgNh3Ha)} kg NH₃/ha</dd></div>
      <div><dt>Esterco</dt><dd>{numero(resultado.componentes.manureKgNh3Ha)} kg NH₃/ha</dd></div>
      <div><dt>Vinhaça</dt><dd>{numero(resultado.componentes.vinhacaKgNh3Ha)} kg NH₃/ha</dd></div>
    </dl>{resultado.alertas.map((alerta, i) => <p key={i}>{alerta}</p>)}</>;
}

function ResumoNitrate({ resultado }: { resultado: ResultadoMotorCiclo }) {
  if (!isNitrate(resultado)) return null;
  return <><p>Saída LCI e total técnico permanecem separados. A base anual não é rateada pela duração do Ciclo.</p><dl className="mt-result-components">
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

function ResumoNo2({ resultado }: { resultado: ResultadoMotorCiclo }) {
  if (!isNo2(resultado)) return null;
  return <><p>NO₂ de fertilização derivado dos componentes atuais de Amônia. NOx de biomassa permanece uma espécie separada.</p><dl className="mt-result-components">
    <div><dt>Emissão de NO₂</dt><dd>{numero(resultado.emissaoNo2KgHa)} kg NO₂/ha</dd></div>
    <div><dt>Total do Ciclo</dt><dd>{numero(resultado.emissaoNo2KgTalhao)} kg NO₂</dd></div>
    <div><dt>Por tonelada</dt><dd>{numero(resultado.emissaoNo2PorToneladaKg)} kg NO₂/t</dd></div>
    <div><dt>Amônia total consumida</dt><dd>{numero(resultado.amoniaTotalKgNh3Ha)} kg NH₃/ha</dd></div>
    <div><dt>N aplicado</dt><dd>{numero(resultado.nitrogenioAplicadoTotalKgNHa)} kg N/ha</dd></div>
    <div><dt>Base de N para NO₂</dt><dd>{numero(resultado.nitrogenioBaseNo2KgNHa)} kg N/ha</dd></div>
    <div><dt>NOx-N antes da conversão</dt><dd>{numero(resultado.emissaoNoxNKgNHa)} kg N/ha</dd></div>
    <div><dt>Conversão NOx-N → NO₂</dt><dd>{numero(resultado.conversaoNoxNParaNo2)}</dd></div>
  </dl><DetalhesResultado motor="NO2" detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function ResumoN2O({ resultado }: { resultado: ResultadoMotorCiclo }) {
  if (!isN2O(resultado)) return null;
  return <><p>N₂O direto e indireto preservados separadamente. O ramo indireto consome as parcelas atuais de Amônia e Nitrate Leaching; NO₂ não é dependência.</p><dl className="mt-result-components">
    <div><dt>N₂O total anual</dt><dd>{numero(resultado.n2oTotalKg)} kg N₂O/ano</dd></div>
    <div><dt>N₂O total anual por área</dt><dd>{numero(resultado.n2oTotalKgHa)} kg N₂O/ha/ano</dd></div>
    <div><dt>N₂O anual por tonelada</dt><dd>{numero(resultado.n2oPorToneladaKg)} kg N₂O/t/ano</dd></div>
    <div><dt>N₂O direto anual</dt><dd>{numero(resultado.n2oDiretoKg)} kg N₂O/ano</dd></div>
    <div><dt>N₂O indireto anual</dt><dd>{numero(resultado.n2oIndiretoKg)} kg N₂O/ano</dd></div>
    <div><dt>N₂O-N de insumos</dt><dd>{numero(resultado.n2oNInsumosKg)} kg N/ano (N₂O-N)</dd></div>
    <div><dt>N₂O-N por lixiviação/escoamento</dt><dd>{numero(resultado.n2oNLixiviacaoEscoamentoKg)} kg N/ano (N₂O-N)</dd></div>
    <div><dt>N₂O-N por deposição atmosférica</dt><dd>{numero(resultado.n2oNDeposicaoAtmosfericaKg)} kg N/ano (N₂O-N)</dd></div>
  </dl><DetalhesResultado motor="N2O_AR" detalhes={resultado.detalhes} alertas={resultado.alertas} /></>;
}

function DetalhesResultado({ motor, detalhes, alertas }: { motor: MotorCiclo; detalhes: { item: string; resultado?: number; resultadoKgNo3HaAno?: number; emissaoKgNh3Ha?: number; valores: Record<string, number> }[]; alertas: string[] }) {
  const itens = detalhes ?? [], avisos = alertas ?? [];
  return <>{!!itens.length && <><h4>Parcelas diagnósticas</h4><p>As parcelas abaixo explicam o resultado e não são somadas novamente como contribuições.</p><dl className="mt-result-details">{itens.map((detalhe, i) => <div key={`${detalhe.item}-${i}`}><dt>{rotuloCampo(detalhe.item)}</dt><dd>{numero(detalhe.resultadoKgNo3HaAno ?? detalhe.emissaoKgNh3Ha ?? detalhe.resultado)}{unidadeDetalhe(motor, detalhe)}<details><summary>Valores considerados</summary><ul>{Object.entries(detalhe.valores ?? {}).map(([chave, valor]) => <li key={chave}>{rotuloCampo(chave)}: {numero(valor)}{unidadeCampo(chave)}</li>)}</ul></details></dd></div>)}</dl></>}{avisos.map((alerta, i) => <p key={`alerta-${i}`}>{alerta}</p>)}</>;
}

export function OrigemResultado({ snapshot }: { snapshot: SnapshotCiclo }) {
  const adaptacao = snapshot.adaptacao;
  const contexto = adaptacao?.entrada?.contexto;
  const origens = coletarOrigens(snapshot);
  const aplicacoes = origens.filter(isAplicacaoNormalizada);
  const ambientais = origens.filter(isOrigemAmbiental);
  const dependencias = origens.filter(isOrigemDependencia);
  const talhoes = snapshot.contextoRevisao?.talhoes ?? [];
  return <details className="mt-result-origin"><summary>Origem e aplicações do resultado</summary>
    <p>Área preservada: {inteiro(adaptacao?.areaHa)} ha · produção: {inteiro(adaptacao?.producaoTon)} t. Cálculo: {snapshot.versaoMotor}. Adaptação: {adaptacao?.versaoAdaptador || "não informada"}.</p>
    {adaptacao?.phOrigem === "POR_RECORTE" && <p>Consulte o pH e sua fonte nos resultados por Talhão.</p>}
    {contexto && adaptacao?.phOrigem !== "POR_RECORTE" && <p>pH utilizado: {numero(contexto.phSolo)} · condição climática: {climaRotulo[contexto.condicaoClimatica] || "não informada"} · fonte do pH: {origemPh(adaptacao?.phOrigem)}.</p>}
    {!contexto && adaptacao?.phOrigem !== "POR_RECORTE" && <p>pH e clima não participam destas aplicações.</p>}
    {adaptacao?.catalogoFertilizantesVersao && <p>Catálogo de fertilizantes: {adaptacao.catalogoFertilizantesVersao}.</p>}
    <p>Snapshot: {snapshot.id}. Executado em {new Date(snapshot.instante).toLocaleString("pt-BR")}.</p>
    {!!ambientais.length && <section aria-label="Dados ambientais considerados"><h4>Dados ambientais considerados</h4><ul>{ambientais.map((origem, i) => <li key={`${origem.campo}-${i}`}>{rotuloCampo(origem.campo)}: {numero(origem.valor)} {unidadeOrigem(origem.unidade)} · {origem.fonte || "Fonte pendente"}</li>)}</ul></section>}
    {!!dependencias.length && <section aria-label="Dependências consideradas"><h4>Dependências consideradas</h4><ul>{dependencias.map((origem, i) => <li key={`${origem.motor}-${i}`}><strong>{nomesMotor[origem.motor]}</strong>{origem.campo ? ` · ${rotuloCampo(origem.campo)}` : ""}{origem.unidade ? ` · ${unidadeOrigem(origem.unidade)}` : ""}</li>)}</ul></section>}
    {!!aplicacoes.length && <>{aplicacoes.map(a => {
      const talhao = a.talhaoId ? talhoes.find(t => t.id === a.talhaoId)?.nome ?? a.talhaoId : null;
      const tipo = rotuloTipoAplicacao(a);
      return <section key={`${a.entradaId}-${a.talhaoId || "ciclo"}`} aria-label={talhao ? `Aplicação normalizada em ${talhao}` : "Aplicação consolidada normalizada"}><h4>{tipo}{talhao ? ` · ${talhao}` : ""}</h4>
        {a.areaAtividadeHa != null && <p>Área da aplicação: {inteiro(a.areaAtividadeHa)} ha</p>}
        <p>Aplicação registrada · fonte: {fonteAplicacao(a)}{unidadeTeorAplicacao(a) ? ` · teor em ${unidadeTeorAplicacao(a)}` : ""}.</p>{textoConversaoAplicacao(a) && <p>{textoConversaoAplicacao(a)}</p>}
        {quantidadeOriginal(a) && <p>Quantidade original: {quantidadeOriginal(a)}</p>}
        <dl>{Object.entries(valoresAplicacao(a)).map(([chave, valor]) => <div key={chave}><dt>{medidasAplicacao[chave] || rotuloCampo(chave)}</dt><dd>{numero(valor)}{unidadeCampo(chave)}</dd></div>)}</dl>
      </section>;
    })}</>}
    {!aplicacoes.length && <p>Nenhuma aplicação normalizada foi publicada neste snapshot.</p>}
  </details>;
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
  if (isAplicacaoNormalizada(origem)) return `aplicacao:${origem.entradaId}:${origem.etapaId || ""}:${origem.talhaoId || ""}:${"tipo" in origem ? origem.tipo : origem.tipoEntrada}`;
  if (isOrigemAmbiental(origem)) return `ambiental:${origem.campo}:${origem.valor}:${origem.unidade}:${origem.fonte}`;
  return `dependencia:${origem.motor}:${origem.campo || ""}:${origem.snapshotId || ""}`;
}

type ObjetoSnapshot = { [chave: string]: unknown };
function isObjetoSnapshot(valor: unknown): valor is ObjetoSnapshot { return typeof valor === "object" && valor !== null; }

function isOrigemSnapshot(origem: unknown): origem is OrigemSnapshot {
  return isAplicacaoNormalizada(origem) || isOrigemAmbiental(origem) || isOrigemDependencia(origem);
}

function isAplicacaoNormalizada(origem: unknown): origem is AplicacaoNormalizada {
  return isObjetoSnapshot(origem) && typeof origem.entradaId === "string";
}

function isOrigemAmbiental(origem: unknown): origem is OrigemAmbientalSnapshot {
  return isObjetoSnapshot(origem) && origem.tipo === "AMBIENTAL" && typeof origem.campo === "string" && typeof origem.valor === "number";
}

function isOrigemDependencia(origem: unknown): origem is OrigemDependenciaSnapshot {
  return isObjetoSnapshot(origem) && typeof origem.motor === "string" && !isAplicacaoNormalizada(origem) && !isOrigemAmbiental(origem);
}

function unidadeOrigem(unidade?: string) {
  if (!unidade) return "unidade não informada";
  return normalizarUnidade(unidade);
}

function normalizarUnidade(unidade: string) {
  return unidade.replace(/NO3/g, "NO₃").replace(/NH3/g, "NH₃").replace(/N2O/g, "N₂O")
    .replace(/\*year/gi, "/ano").replace(/\*ano/gi, "/ano").replace(/m3/g, "m³");
}

function rotuloTipoAplicacao(aplicacao: AplicacaoNormalizada) {
  const tipos: Record<string, string> = {
    MINERAL: "Fertilizante mineral", ESTERCO: "Esterco", VINHACA: "Vinhaça",
    FERTILIZANTE_MINERAL: "Fertilizante mineral", FERTILIZANTE_ORGANICO: "Fertilizante orgânico",
  };
  return tipos["tipo" in aplicacao ? aplicacao.tipo : aplicacao.tipoEntrada] || "Aplicação agrícola";
}

function fonteAplicacao(aplicacao: AplicacaoNormalizada) {
  return "tipo" in aplicacao
    ? aplicacao.fonte || aplicacao.origemComposicao || aplicacao.origemTeorN || "Fonte pendente"
    : aplicacao.fonteN || aplicacao.fonteComposicao || "Fonte pendente";
}

function unidadeTeorAplicacao(aplicacao: AplicacaoNormalizada) {
  return "tipo" in aplicacao ? aplicacao.unidadeTeorN : aplicacao.unidadeN;
}

function textoConversaoAplicacao(aplicacao: AplicacaoNormalizada) {
  if ("tipo" in aplicacao) return aplicacao.conversao || "";
  return aplicacao.nitrogenioTotalKgNHa == null ? "" : `Nitrogênio total normalizado: ${numero(aplicacao.nitrogenioTotalKgNHa)} kg N/ha.`;
}

function quantidadeOriginal(aplicacao: AplicacaoNormalizada) {
  if (!aplicacao.quantidadeOriginal) return "";
  return `${typeof aplicacao.quantidadeOriginal.valor === "number" ? numero(aplicacao.quantidadeOriginal.valor) : aplicacao.quantidadeOriginal.valor} ${aplicacao.quantidadeOriginal.unidade}`;
}

function valoresAplicacao(aplicacao: AplicacaoNormalizada): Record<string, number> {
  if ("tipo" in aplicacao) return aplicacao.valores ?? {};
  return {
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
    <p>{snapshot.situacao === "COM_ERRO" ? "Esta tentativa falhou. Os resultados locais abaixo são históricos e não formam contribuição na prévia." : "Estas parcelas compõem o total do Ciclo. A consolidação soma as massas e recalcula as intensidades."}</p>
    {recortes.map((recorte, i) => {
      const talhao = talhoes.find(t => t.id === recorte.talhaoId);
      const etapa = etapas.find(e => e.id === recorte.etapaId);
      const titulo = recorte.talhaoId ? `Resultado do Talhão ${talhao?.nome ?? recorte.talhaoId}` : `Resultado do bloco consolidado ${i + 1}`;
      const adaptacao = recorte.adaptacao;
      return <section className="mt-stage-parcel" key={`${recorte.etapaId}-${recorte.talhaoId}-${i}`} aria-label={titulo}>
        <h4>{titulo}</h4>{etapa && <p>{etapa.nome}</p>}
        {adaptacao && <p>Área de atividade: {inteiro(adaptacao.areaHa)} ha.</p>}
        {adaptacao?.entrada?.contexto && <p>pH {numero(adaptacao.entrada.contexto.phSolo)} · {origemPh(adaptacao.phOrigem)}</p>}
        {recorte.resultado && adaptacao && <ResumoRecorte motor={snapshot.motor} resultado={recorte.resultado} adaptacao={adaptacao} />}
        {adaptacao?.producaoTon == null && <p>{snapshot.documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Não ocorreu colheita neste Talhão; indicador por produto indisponível." : "Produção sem distribuição territorial; indicador por produto disponível apenas no Ciclo."}</p>}
        {recorte.erro && <p role="alert" className="mt-error">{recorte.erro}</p>}
      </section>;
    })}
  </details>;
}

function ResumoRecorte({ motor, resultado, adaptacao }: { motor: MotorCiclo; resultado: ResultadoMotorCiclo; adaptacao: { producaoTon: number | null } }) {
  if (motor === "AMONIA") { const r = resultado as AmoniaResultadoCiclo; return <p>{numero(r.totalKgNh3Talhao)} kg NH₃ · {numero(r.totalKgNh3Ha)} kg NH₃/ha{r.porToneladaKgNh3 != null ? ` · produção ${inteiro(adaptacao.producaoTon)} t · ${numero(r.porToneladaKgNh3)} kg NH₃/t` : ""}.</p>; }
  if (motor === "NITRATE_LEACHING" && isNitrate(resultado)) return <p>{numero(resultado.nitratoLciKgNo3HaAno)} kg NO₃/ha/ano LCI · {numero(resultado.nitratoTotalTecnicoKgNo3HaAno)} kg NO₃/ha/ano total técnico.</p>;
  if (motor === "NO2" && isNo2(resultado)) return <p>{numero(resultado.emissaoNo2KgTalhao)} kg NO₂ · {numero(resultado.emissaoNo2KgHa)} kg NO₂/ha.</p>;
  if (motor === "N2O_AR" && isN2O(resultado)) return <p>{numero(resultado.n2oTotalKg)} kg N₂O/ano · {numero(resultado.n2oTotalKgHa)} kg N₂O/ha/ano.</p>;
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

function substancia(motor: MotorCiclo) {
  return motor === "AMONIA" ? "NH₃" : motor === "NITRATE_LEACHING" ? "NO₃" : motor === "NO2" ? "NO₂" : "N₂O";
}

function unidadeContribuicao(motor: MotorCiclo, unidade: string) {
  const base = normalizarUnidade(unidade.trim());
  const simbolo = substancia(motor);
  if (motor === "N2O_AR" || motor === "NITRATE_LEACHING") {
    if (base.includes(simbolo)) return base.includes("/ano") ? base : `${base}/ano`;
    return base.endsWith("/ano") ? `${base.slice(0, -4)} ${simbolo}/ano` : `${base || "kg"} ${simbolo}/ano`;
  }
  return base.includes(simbolo) ? base : `${base || "kg"} ${simbolo}`;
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
        : "Emissão de N₂O para o ar.";
}

const rotulosCampo: Record<string, string> = {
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
  hectaresTalhao: "Área do recorte",
  produtividadeTonHa: "Produtividade",
};
const unidadesCampo: Record<string, string> = {
  doseKgHa: " kg produto/ha", volumeM3Ha: " m³/ha", percentualN: " %", nitrogenioTotalKgNHa: " kg N/ha",
  aguaAnualMmAno: " mm/ano", precipitacaoMmAno: " mm/ano", irrigacaoMmAno: " mm/ano", teorArgilaPercentual: " %", profundidadeRaizM: " m",
  carbonoOrganicoSolo: " t C/ha", carbonoOrganicoPercentual: " %", nitrogenioAplicadoTotalKgNHa: " kg N/ha", amoniaTotalKgNh3Ha: " kg NH₃/ha",
  nitrogenioBaseNo2KgNHa: " kg N/ha", emissaoNoxNKgNHa: " kg N/ha", nitratoLciKgNo3HaAno: " kg NO₃/ha/ano",
  nitratoLixiviadoDiretoKgNo3HaAno: " kg NO₃/ha/ano", nitratoResiduosSoloKgNo3HaAno: " kg NO₃/ha/ano", nitratoTotalTecnicoKgNo3HaAno: " kg NO₃/ha/ano", nitratoTotalTecnicoKgNo3TalhaoAno: " kg NO₃/ano",
  nitrogenioMineralKgNHa: " kg N/ha", nitrogenioOrganicoKgNHa: " kg N/ha", nitrogenioVinhacaKgNHa: " kg N/ha", nitrogenioVolatilizadoComoNh3NKgNHa: " kg N/ha",
  nitrogenioResiduosCulturaKgNHa: " kg N/ha", nitrogenioPastejoKgNHa: " kg N/ha", nitrogenioMineralizadoSoloKgNHa: " kg N/ha",
  n2oTotalKg: " kg N₂O/ano", n2oTotalKgHa: " kg N₂O/ha/ano", n2oPorToneladaKg: " kg N₂O/t/ano", n2oDiretoKg: " kg N₂O/ano", n2oIndiretoKg: " kg N₂O/ano",
  n2oNInsumosKg: " kg N/ano (N₂O-N)", n2oNSolosOrganicosKg: " kg N/ano (N₂O-N)", n2oNPastejoKg: " kg N/ano (N₂O-N)", n2oNDeposicaoAtmosfericaKg: " kg N/ano (N₂O-N)", n2oNLixiviacaoEscoamentoKg: " kg N/ano (N₂O-N)",
  fatorEmissaoNoxN: "", conversaoNh3ParaN: "", conversaoN2ONParaN2O: "", fracGasf: "", fracGasm: "", hectaresTalhao: " ha", produtividadeTonHa: " t/ha",
};
function rotuloCampo(chave: string) { return rotulosCampo[chave] || chave.replace(/([A-Z])/g, " $1").replace(/^./, c => c.toUpperCase()); }
function unidadeCampo(chave: string) { return unidadesCampo[chave] || ""; }

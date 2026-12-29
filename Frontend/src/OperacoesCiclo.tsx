import { textoReferencia } from "./textoReferencia";
import { dataCivil, formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { InputAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { useRef, useState } from "react";
import { AjudaContextual } from "./AjudaContextual";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { DecimalAgricola, EscolhaAgricola } from "./AplicacoesAgricolas";
import { Dialogo } from "./Organizacao";
import type { DocumentoAgricola, Medida } from "./ciclosApi";

export type ModoAlocacaoCiclo = "SIMPLES" | "MANUAL" | "AVANCADA";
export type ResumoCombustivel = { id: string; consumo: Medida; fracaoBiodiesel: string; fonte?: string };
export type OperacaoCiclo = ResumoCombustivel & { nomeOperacao: string; tier: "TIER_2" | "TIER_3";
  rendimento?: Medida; fatorAlocacao?: string; alvoAlocacao?: string; anosOperacao?: string; equipamento?: string };
export type LinhaAlocacaoCiclo = { id: string; nomeCultura: string; fracaoArea: string; diasInformados?: string; diasPadrao?: string;
  personalizacao?: { ativo: boolean; campos: string[]; camposConvertidos?: string[] };
  tratamento: "DONATE_LOADS" | "NEUTRAL" | "RECEIVE_LOADS" };
export type SistemaAlocacaoCiclo = { anosSistema?: string; dataPlantioPrimeiraCultura?: string; dataColheitaUltimaCultura?: string; culturas: LinhaAlocacaoCiclo[] };
export type OperacoesCiclo = { modo: "RESUMIDO" | "DETALHADO"; modoAlocacao: ModoAlocacaoCiclo;
  resumo?: ResumoCombustivel; operacoes: OperacaoCiclo[]; alocacao?: SistemaAlocacaoCiclo };
export const tratamentosCarga = { DONATE_LOADS: "Doar carga (Donate)", NEUTRAL: "Manter carga (Neutral)", RECEIVE_LOADS: "Receber carga (Receive)" };
export const nomesTier: Record<string, string> = { RESUMIDO: "Consumo resumido", TIER_2: "Tier 2", TIER_3: "Tier 3" };
const referenciaDias = "Carga é a parcela do consumo atribuída a uma cultura. Doar transfere essa parcela para as culturas receptoras; Manter conserva a própria; Receber inclui a própria e as parcelas doadas. A divisão considera a participação na área e os dias atribuídos a cada cultura. Sem dias personalizados, usa 125 dias para culturas ou 240 dias por ano para pastagem e pousio.";
export const camposDias = ["diasInformados", "diasPadrao"] as const;
const modoDias = (c: LinhaAlocacaoCiclo) => c.personalizacao ?? { ativo: camposDias.some(campo => c[campo] !== undefined), campos: camposDias.filter(campo => c[campo] !== undefined), camposConvertidos: [...camposDias] };
const diasEfetivos = (c: LinhaAlocacaoCiclo) => { const modo = modoDias(c); return modo.ativo ? camposDias.find(campo => modo.campos.includes(campo)) : undefined; };
const padraoDias = (nome: string) => ["pasture", "pastagem", "fallow", "pousio"].includes((nome ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").trim().toLowerCase()) ? "240 × duração do sistema em anos" : "125 dias";
const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });
const novoResumo = (): ResumoCombustivel => ({ id: crypto.randomUUID(), consumo: medida("", "L/ha"), fracaoBiodiesel: "" });
const novaOperacao = (): OperacaoCiclo => ({ ...novoResumo(), nomeOperacao: "", tier: "TIER_2" });
const novaCultura = (): LinhaAlocacaoCiclo => ({ id: crypto.randomUUID(), nomeCultura: "", fracaoArea: "", tratamento: "NEUTRAL", personalizacao: { ativo: false, campos: [], camposConvertidos: [...camposDias] } });

export function OperacoesCicloForm({ documento, alterar }: { documento: DocumentoAgricola; alterar: (d: DocumentoAgricola) => void }) {
  const [inicial] = useState<OperacoesCiclo>(() => ({ modo: "RESUMIDO", modoAlocacao: "SIMPLES", resumo: novoResumo(), operacoes: [] }));
  const [troca, setTroca] = useState<OperacoesCiclo["modo"] | null>(null);
  const [trocaAlocacao, setTrocaAlocacao] = useState<ModoAlocacaoCiclo | null>(null);
  const [remover, setRemover] = useState(false);
  const adicionarRef = useRef<HTMLButtonElement>(null);
  const recebido = documento.operacoes ?? inicial;
  const bloco = { ...recebido, operacoes: recebido.operacoes ?? [] };
  const resumoOriginal = bloco.resumo ?? inicial.resumo!;
  const resumo = { ...resumoOriginal, consumo: resumoOriginal.consumo ?? medida("", "L/ha") };
  const atualizar = (operacoes: OperacoesCiclo) => alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, 11), operacoes });
  const aplicarAlocacao = (modoAlocacao: ModoAlocacaoCiclo) => atualizar({ ...bloco, modoAlocacao,
    alocacao: modoAlocacao === "AVANCADA" ? bloco.alocacao ?? { culturas: [novaCultura()] } : undefined,
    operacoes: bloco.operacoes.map(({ fatorAlocacao: _f, alvoAlocacao: _a, anosOperacao: _n, ...operacao }) => operacao) });
  return <section data-requisito-campo="operacoes" tabIndex={-1} className="mt-operation-form" aria-label="Registro de operações e combustíveis">


    <EscolhaAgricola campo="modo" nome="Modo de operações" valor={bloco.modo} opcoes={{ RESUMIDO: "Consumo resumido", DETALHADO: "Operações detalhadas" }} alterar={modo => {
      if (modo && modo !== bloco.modo) setTroca(modo as OperacoesCiclo["modo"]);
    }} ajuda={<AjudaContextual sobre="origem e alocação do consumo">O consumo é a quantidade de combustível usada no manejo agrícola. No modo resumido, informe o total por hectare deste Ciclo. No detalhado, registre operações como preparo do solo ou colheita. Para repartir consumo entre culturas, detalhe as operações e escolha a alocação.</AjudaContextual>} />
    {bloco.modo === "RESUMIDO" && <>
      <div className="mt-form-grid" data-entrada-id={resumo.id}>
        <DecimalAgricola campo="consumo.valor" positivo nome="Consumo resumido (L/ha)" escala={resumo.consumo.escala} valor={resumo.consumo.valor} alterar={valor => atualizar({ ...bloco, resumo: { ...resumo, consumo: { ...resumo.consumo, valor } } })} />
        <DecimalAgricola campo="fracaoBiodiesel" maximo={1} nome="Fração de biodiesel (0 a 1)" valor={resumo.fracaoBiodiesel ?? ""} alterar={fracaoBiodiesel => atualizar({ ...bloco, resumo: { ...resumo, fracaoBiodiesel } })} ajuda={<AjudaContextual sobre="fração de biodiesel do resumo">É a participação do biodiesel no volume total da mistura consumida. Informe uma fração de 0 a 1: 0 significa sem biodiesel, 0,1 equivale a 10% e 1 significa somente biodiesel. O consumo resumido continua sendo o total da mistura, em L/ha.</AjudaContextual>} />
      </div></>}
    {bloco.modo === "DETALHADO" && <>
      <EscolhaAgricola campo="modoAlocacao" nome="Alocação das operações" valor={bloco.modoAlocacao} opcoes={{ SIMPLES: "Simples", MANUAL: "Manual", AVANCADA: "Avançada" }} alterar={valor => {
        if (!valor) return;
        const modoAlocacao = valor as ModoAlocacaoCiclo;
        if (modoAlocacao === bloco.modoAlocacao) return;
        if (bloco.alocacao || bloco.operacoes.some(o => o.fatorAlocacao || o.alvoAlocacao || o.anosOperacao)) setTrocaAlocacao(modoAlocacao);
        else aplicarAlocacao(modoAlocacao);
      }} ajuda={<AjudaContextual sobre="alocação das operações">Alocação é a divisão do consumo de uma operação entre culturas. {bloco.modoAlocacao === "SIMPLES" ? "Na opção Simples, todo o consumo pertence a este Ciclo." : bloco.modoAlocacao === "MANUAL" ? "Na opção Manual, o consumo de cada operação é multiplicado pelo fator informado. Use 0 para nenhuma participação, 0,5 para metade e 1 para o consumo integral." : "Na opção Avançada, o consumo é repartido usando as culturas, a participação na área, os dias e o período de cada operação."}</AjudaContextual>} />

      {bloco.modoAlocacao === "AVANCADA" && <AlocacaoForm sistema={bloco.alocacao ?? { culturas: [] }} alterar={alocacao => atualizar({ ...bloco, alocacao })} />}
      {bloco.operacoes.map((operacao, index) => <section className="mt-operation" aria-label={`Operação ${index + 1}`} data-entrada-id={operacao.id} key={operacao.id}>
        <div className="mt-section-head"><h4>Operação {index + 1}</h4><ConfirmarRemocao rotulo={`Remover operação ${index + 1}`} confirmacao="Confirmar remoção da operação" focoAposRemover={adicionarRef}
          descricao={`A operação “${operacao.nomeOperacao || `Operação ${index + 1}`}” e seu consumo serão retirados deste rascunho. A remoção será salva automaticamente.`}
          onRemover={() => atualizar({ ...bloco, operacoes: bloco.operacoes.filter(o => o.id !== operacao.id) })} /></div>
        <OperacaoForm operacao={operacao} bloco={bloco} alterar={proxima => atualizar({ ...bloco, operacoes: bloco.operacoes.map(o => o.id === operacao.id ? proxima : o) })} />
      </section>)}
    </>}
    {(bloco.modo === "DETALHADO" || documento.operacoes) && <div className="mt-actions mt-content-actions">
      {bloco.modo === "DETALHADO" && <BotaoAgricola data-requisito-campo="operacoes" ref={adicionarRef} onClick={() => atualizar({ ...bloco, operacoes: [...bloco.operacoes, novaOperacao()] })}>Adicionar operação</BotaoAgricola>}
      {documento.operacoes && <BotaoAgricola onClick={() => setRemover(true)}>Remover registro de operações</BotaoAgricola>}
    </div>}
    {remover && <Dialogo titulo="Remover registro de operações" ocupado={false} onFechar={() => setRemover(false)}>
      <p>O resumo, as operações e os dados de alocação serão removidos deste rascunho. As versões já salvas continuam no histórico.</p>
      <div className="mt-actions"><BotaoAgricola onClick={() => setRemover(false)}>Manter registro</BotaoAgricola><BotaoAgricola onClick={() => {
        alterar({ ...documento, operacoes: undefined }); setRemover(false);
      }}>Confirmar remoção do registro</BotaoAgricola></div>
    </Dialogo>}
    {trocaAlocacao && <Dialogo titulo="Trocar alocação das operações" ocupado={false} onFechar={() => setTrocaAlocacao(null)}>
      <p>A troca remove os fatores manuais e os dados de alocação anteriores, incluindo culturas e períodos. As operações mantêm seus nomes, equipamentos, consumos, unidades, rendimentos, frações de biodiesel e fontes. As versões salvas continuam no histórico.</p>
      <div className="mt-actions"><BotaoAgricola onClick={() => setTrocaAlocacao(null)}>Manter alocação atual</BotaoAgricola><BotaoAgricola onClick={() => { aplicarAlocacao(trocaAlocacao); setTrocaAlocacao(null); }}>Confirmar troca de alocação</BotaoAgricola></div>
    </Dialogo>}
    {troca && <Dialogo titulo="Trocar modo de operações" ocupado={false} onFechar={() => setTroca(null)}>
      <p>Ao confirmar, os lançamentos e a alocação do modo anterior serão retirados do rascunho atual. O novo modo começa vazio. O consumo não será convertido nem repartido automaticamente. As versões já salvas continuam no histórico.</p>
      <div className="mt-actions"><BotaoAgricola onClick={() => setTroca(null)}>Manter modo atual</BotaoAgricola><BotaoAgricola onClick={() => {
        atualizar(troca === "RESUMIDO" ? { modo: troca, modoAlocacao: "SIMPLES", resumo: novoResumo(), operacoes: [] }
          : { modo: troca, modoAlocacao: "SIMPLES", operacoes: [] }); setTroca(null);
      }}>Confirmar troca de modo</BotaoAgricola></div>
    </Dialogo>}
  </section>;
}

function OperacaoForm({ operacao: original, bloco, alterar }: { operacao: OperacaoCiclo; bloco: OperacoesCiclo; alterar: (o: OperacaoCiclo) => void }) {
  const [trocaUnidade, setTrocaUnidade] = useState<string | null>(null);
  const operacao = { ...original, consumo: original.consumo ?? medida("", "L/ha") };
  const aplicarUnidade = (unidade: string) => alterar({ ...operacao, consumo: { ...operacao.consumo, unidade }, rendimento: unidade === "L/h" ? operacao.rendimento ?? medida("", "ha/h") : undefined });
  return <div className="mt-form-grid">
    {trocaUnidade && <Dialogo titulo="Trocar unidade do consumo" ocupado={false} onFechar={() => setTrocaUnidade(null)}>
      <p>O rendimento operacional será retirado porque só é usado com L/h. Confira o consumo em {trocaUnidade}. O número digitado será mantido sem conversão. As versões salvas continuam no histórico.</p>
      <div className="mt-actions"><BotaoAgricola onClick={() => setTrocaUnidade(null)}>Manter unidade atual</BotaoAgricola><BotaoAgricola onClick={() => { aplicarUnidade(trocaUnidade); setTrocaUnidade(null); }}>Confirmar troca de unidade</BotaoAgricola></div>
    </Dialogo>}
    <label>Nome da operação<InputAgricola data-requisito-campo="nomeOperacao" maxLength={240} value={operacao.nomeOperacao ?? ""} onChange={e => alterar({ ...operacao, nomeOperacao: e.target.value })} /></label>
    <EscolhaAgricola campo="tier" nome="Modelagem da operação" valor={operacao.tier} opcoes={{ TIER_2: "Tier 2", TIER_3: "Tier 3" }} alterar={tier => { if (tier) alterar({ ...operacao, tier: tier as OperacaoCiclo["tier"] }); }} ajuda={<AjudaContextual sobre="Tier da operação">Tier é o nível de detalhamento escolhido para o cálculo de emissões do combustível. {operacao.tier === "TIER_2" ? "Tier 2 reúne as emissões por combustível." : "Tier 3 mostra as emissões de cada operação separadamente."} Os fatores de emissão são automáticos.</AjudaContextual>} />

    <DecimalAgricola campo="consumo.valor" positivo nome="Consumo de combustível" escala={operacao.consumo.escala} valor={operacao.consumo.valor} alterar={valor => alterar({ ...operacao, consumo: { ...operacao.consumo, valor } })} />
    <EscolhaAgricola campo="consumo.unidade" nome="Unidade do consumo" valor={operacao.consumo.unidade} opcoes={{ "L/ha": "L/ha", "kg/ha": "kg/ha", "L/h": "L/h" }} alterar={unidade => { if (!unidade || unidade === operacao.consumo.unidade) return; if (unidade !== "L/h" && operacao.rendimento?.valor) setTrocaUnidade(unidade); else aplicarUnidade(unidade); }} />
    {operacao.consumo.unidade === "L/h" && <><DecimalAgricola positivo campo="rendimento.valor" nome="Rendimento operacional" escala={operacao.rendimento?.escala} valor={operacao.rendimento?.valor} alterar={valor => alterar({ ...operacao, rendimento: { ...(operacao.rendimento ?? medida("", "ha/h")), valor } })} />
      <EscolhaAgricola campo="rendimento.unidade" nome="Unidade do rendimento" valor={operacao.rendimento?.unidade ?? "ha/h"} opcoes={{ "ha/h": "ha/h", "t/h": "t/h" }} alterar={unidade => { if (unidade) alterar({ ...operacao, rendimento: { ...(operacao.rendimento ?? medida("", "ha/h")), unidade } }); }} /></>}
    <DecimalAgricola campo="fracaoBiodiesel" maximo={1} nome="Fração de biodiesel (0 a 1)" valor={operacao.fracaoBiodiesel} alterar={fracaoBiodiesel => alterar({ ...operacao, fracaoBiodiesel })} ajuda={<AjudaContextual sobre="base da fração de biodiesel">É a participação do biodiesel na mistura de combustível consumida, medida em {operacao.consumo.unidade === "kg/ha" ? "massa" : "volume"} conforme a unidade do consumo. Informe de 0 a 1: 0 é sem biodiesel, 0,1 é 10% e 1 é somente biodiesel. O consumo informado representa a mistura inteira.</AjudaContextual>} />

    {bloco.modoAlocacao === "MANUAL" && <DecimalAgricola campo="fatorAlocacao" nome="Fator de alocação" valor={operacao.fatorAlocacao} alterar={fatorAlocacao => alterar({ ...operacao, fatorAlocacao })} />}
    {bloco.modoAlocacao === "AVANCADA" && <><EscolhaAgricola campo="alvoAlocacao" nome="Cultura que recebe esta operação" valor={operacao.alvoAlocacao} opcoes={Object.fromEntries((bloco.alocacao?.culturas ?? []).filter(c => c.nomeCultura?.trim()).map(c => [c.nomeCultura, c.nomeCultura]))} alterar={alvoAlocacao => alterar({ ...operacao, alvoAlocacao })} />
      <DecimalAgricola positivo campo="anosOperacao" nome="Período da operação (anos)" valor={operacao.anosOperacao} alterar={anosOperacao => alterar({ ...operacao, anosOperacao })} /></>}
    <label>Equipamento<InputAgricola data-requisito-campo="equipamento" maxLength={240} value={operacao.equipamento ?? ""} onChange={e => alterar({ ...operacao, equipamento: e.target.value })} /></label>
  </div>;
}

function AlocacaoForm({ sistema, alterar }: { sistema: SistemaAlocacaoCiclo; alterar: (a: SistemaAlocacaoCiclo) => void }) {
  const adicionarRef = useRef<HTMLButtonElement>(null);
  return <section data-requisito-campo="alocacao" tabIndex={-1} aria-label="Alocação entre culturas"><h4>Cargas das culturas <AjudaContextual sobre="período e dias da alocação">A alocação distribui o consumo entre as culturas do sistema. Informe a participação de cada cultura na área e vincule cada operação à cultura que a recebe. Informe a duração do sistema em anos ou preencha as duas datas. Um valor positivo em anos prevalece sobre as datas. Se informar zero, o cálculo usa as datas quando disponíveis. Sem datas, o zero é mantido.</AjudaContextual></h4>
    <div className="mt-form-grid"><DecimalAgricola campo="anosSistema" nome="Anos do sistema" valor={sistema.anosSistema} alterar={anosSistema => alterar({ ...sistema, anosSistema })} />
      <label>Primeiro plantio<InputAgricola data-requisito-campo="dataPlantioPrimeiraCultura" type="date" value={sistema.dataPlantioPrimeiraCultura ?? ""} onChange={e => alterar({ ...sistema, dataPlantioPrimeiraCultura: e.target.value })} /></label>
      <label>Última colheita<InputAgricola data-requisito-campo="dataColheitaUltimaCultura" type="date" value={sistema.dataColheitaUltimaCultura ?? ""} onChange={e => alterar({ ...sistema, dataColheitaUltimaCultura: e.target.value })} /></label></div>
    {sistema.culturas.map((cultura, index) => {
      const modo = modoDias(cultura);
      const mudarModo = (mudanca: Partial<typeof modo>) => atualizar({ personalizacao: { ...modo, ...mudanca, camposConvertidos: [...camposDias] } });
      const atualizar = (mudanca: Partial<LinhaAlocacaoCiclo>) => alterar({ ...sistema, culturas: sistema.culturas.map(c => c.id === cultura.id ? { ...c, ...mudanca } : c) });
      return <section className="mt-operation" aria-label={`Cultura da alocação ${index + 1}`} data-entrada-id={cultura.id} key={cultura.id}><h5>Cultura {index + 1}</h5><div className="mt-form-grid">
        <label>Nome da cultura na alocação<InputAgricola data-requisito-campo="nomeCultura" maxLength={160} value={cultura.nomeCultura ?? ""} onChange={e => atualizar({ nomeCultura: e.target.value })} /></label>
        <DecimalAgricola maximo={1} campo="fracaoArea" nome="Fração da área (0 a 1)" valor={cultura.fracaoArea} alterar={fracaoArea => atualizar({ fracaoArea })} />
        <div className="mt-wide">
          <div className="mt-factor-heading"><label className="mt-check"><InputAgricola type="checkbox" checked={modo.ativo} onChange={e => mudarModo({ ativo: e.target.checked })} />Usar fatores personalizados</label><AjudaContextual sobre="dias personalizados">São os dias de ocupação atribuídos à cultura para calcular sua participação na divisão do consumo. Se os dois ajustes estiverem ativos, “Dias informados” tem prioridade sobre “Dias padrão”. Zero é válido. Sem ajuste ativo, o sistema usa {padraoDias(cultura.nomeCultura)}. Desligar a personalização guarda os valores e retoma o padrão.</AjudaContextual></div>
          {modo.ativo && camposDias.map(campo => <div key={campo}>
            <label className="mt-check"><InputAgricola type="checkbox" checked={modo.campos.includes(campo)} onChange={e => mudarModo({ campos: e.target.checked ? [...modo.campos, campo] : modo.campos.filter(c => c !== campo) })} />Personalizar {campo === "diasInformados" ? "dias informados" : "dias padrão"}</label>
            {modo.campos.includes(campo) && <><DecimalAgricola campo={campo} nome={campo === "diasInformados" ? "Dias informados" : "Dias padrão"} valor={cultura[campo]} alterar={valor => atualizar({ [campo]: valor, personalizacao: { ...modo, camposConvertidos: [...camposDias] } })} /><BotaoAgricola type="button" onClick={() => mudarModo({ campos: modo.campos.filter(c => c !== campo) })}>Voltar ao valor default — {campo === "diasInformados" ? "dias informados" : "dias padrão"}</BotaoAgricola></>}
          </div>)}
          {!diasEfetivos(cultura) && <p>Dias automáticos: {padraoDias(cultura.nomeCultura)}.</p>}
        </div>
        <EscolhaAgricola campo="tratamento" nome="Tratamento da carga" valor={cultura.tratamento} opcoes={tratamentosCarga} alterar={tratamento => { if (tratamento) atualizar({ tratamento: tratamento as LinhaAlocacaoCiclo["tratamento"] }); }} />
      </div><ConfirmarRemocao rotulo={`Remover cultura ${index + 1}`} confirmacao="Confirmar remoção da cultura" focoAposRemover={adicionarRef}
        descricao={`A cultura “${cultura.nomeCultura || `Cultura ${index + 1}`}” será retirada da alocação. Confira as operações que destinam carga a ela. A remoção será salva automaticamente.`}
        onRemover={() => alterar({ ...sistema, culturas: sistema.culturas.filter(c => c.id !== cultura.id) })} /></section>;
    })}
    <div className="mt-actions mt-content-actions"><BotaoAgricola data-requisito-campo="culturas" ref={adicionarRef} onClick={() => alterar({ ...sistema, culturas: [...sistema.culturas, novaCultura()] })}>Adicionar cultura à alocação</BotaoAgricola></div>
    <span className="mt-factor-heading"><span>Distribuição da carga</span><AjudaContextual sobre="distribuição da carga">{referenciaDias}</AjudaContextual></span>
  </section>;
}

function duracaoSistema(sistema: SistemaAlocacaoCiclo) {
  const { anosSistema, dataPlantioPrimeiraCultura: inicio, dataColheitaUltimaCultura: fim } = sistema;
  if (anosSistema && Number(anosSistema) > 0) return formatarDecimal(anosSistema);
  if (inicio && fim && inicio <= fim) return "Calculados pelas datas";
  return !inicio && !fim && anosSistema && Number(anosSistema) === 0 ? formatarDecimal(anosSistema) : "Pendente";
}
const medidaResumo = (medida?: Medida) => medida?.valor ? `${formatarDecimal(medida.valor)} ${medida.unidade}` : "pendente";

export function ResumoOperacoes({ operacoes }: { operacoes?: OperacoesCiclo }) {
  if (!operacoes) return <p>Operações e combustíveis ainda não informados.</p>;
  return <><span className="mt-factor-heading"><span>Consumo e alocação</span><AjudaContextual sobre="consulta de operações e combustíveis">O consumo registra a mistura de diesel e biodiesel usada nas operações; a alocação define a parcela atribuída a cada cultura. A alocação é aplicada uma única vez. Tier 2 agrupa as emissões por combustível e Tier 3 as separa por operação. Os fatores de emissão são automáticos.</AjudaContextual></span><p>{operacoes.modo === "RESUMIDO" ? "Consumo resumido" : "Operações detalhadas"} · Alocação {({ SIMPLES: "simples", MANUAL: "manual", AVANCADA: "avançada" })[operacoes.modoAlocacao]}</p>
    {operacoes.resumo && <p>Consumo: {medidaResumo(operacoes.resumo.consumo)} · fração de biodiesel {formatarDecimal(operacoes.resumo.fracaoBiodiesel) || "pendente"} </p>}
    {(operacoes.operacoes ?? []).map(o => <div key={o.id}><p>{o.nomeOperacao || "Operação sem nome"} · {nomesTier[o.tier]} · Consumo: {medidaResumo(o.consumo)} </p>
      <p>Fração de biodiesel: {formatarDecimal(o.fracaoBiodiesel) || "pendente"}{o.equipamento ? ` · Equipamento: ${o.equipamento}` : ""}{o.rendimento ? ` · Rendimento: ${medidaResumo(o.rendimento)}` : ""}
        {operacoes.modoAlocacao === "MANUAL" ? ` · Fator manual: ${formatarDecimal(o.fatorAlocacao) || "pendente"}` : ""}
        {operacoes.modoAlocacao === "AVANCADA" ? ` · Cultura: ${o.alvoAlocacao || "pendente"} · Período da operação: ${o.anosOperacao ? `${formatarDecimal(o.anosOperacao)} anos` : "pendente"}` : ""}</p>
    </div>)}
    {operacoes.alocacao && <><p>Anos do sistema: {duracaoSistema(operacoes.alocacao)} · Primeiro plantio: {operacoes.alocacao.dataPlantioPrimeiraCultura ? dataCivil(operacoes.alocacao.dataPlantioPrimeiraCultura) : "Não informado"} · Última colheita: {operacoes.alocacao.dataColheitaUltimaCultura ? dataCivil(operacoes.alocacao.dataColheitaUltimaCultura) : "Não informada"}</p>
      {operacoes.alocacao.culturas.map(c => { const campo = diasEfetivos(c); return <p key={c.id}>{c.nomeCultura || "Cultura pendente"} · fração da área {formatarDecimal(c.fracaoArea) || "pendente"} · {campo ? `Dias personalizados: ${formatarDecimal(c[campo]) || "pendente"}` : `Dias automáticos: ${padraoDias(c.nomeCultura)}`} · {tratamentosCarga[c.tratamento]}</p>; })}</>}
    {(operacoes.resumo?.fonte || operacoes.operacoes?.some(o => o.fonte)) && <details><summary>Fontes históricas das operações</summary>{operacoes.resumo?.fonte && <p>{textoReferencia(operacoes.resumo.fonte)}</p>}{operacoes.operacoes?.filter(o => o.fonte).map(o => <p key={o.id}>{o.nomeOperacao}: {textoReferencia(o.fonte)}</p>)}</details>}
  </>;
}

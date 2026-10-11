import { useRef, useState } from "react";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { DecimalAgricola, EscolhaAgricola } from "./AplicacoesAgricolas";
import { Dialogo } from "./Organizacao";
import type { DocumentoAgricola, Medida } from "./ciclosApi";

export type ModoAlocacaoCiclo = "SIMPLES" | "MANUAL" | "AVANCADA";
export type ResumoCombustivel = { id: string; consumo: Medida; fracaoBiodiesel: string; fonte: string };
export type OperacaoCiclo = ResumoCombustivel & { nomeOperacao: string; tier: "TIER_2" | "TIER_3";
  rendimento?: Medida; fatorAlocacao?: string; alvoAlocacao?: string; anosOperacao?: string; equipamento?: string };
export type LinhaAlocacaoCiclo = { id: string; nomeCultura: string; fracaoArea: string; diasInformados?: string; diasPadrao?: string;
  tratamento: "DONATE_LOADS" | "NEUTRAL" | "RECEIVE_LOADS" };
export type SistemaAlocacaoCiclo = { anosSistema?: string; dataPlantioPrimeiraCultura?: string; dataColheitaUltimaCultura?: string; culturas: LinhaAlocacaoCiclo[] };
export type OperacoesCiclo = { modo: "RESUMIDO" | "DETALHADO"; modoAlocacao: ModoAlocacaoCiclo;
  resumo?: ResumoCombustivel; operacoes: OperacaoCiclo[]; alocacao?: SistemaAlocacaoCiclo };
export const tratamentosCarga = { DONATE_LOADS: "Doar carga (Donate)", NEUTRAL: "Manter carga (Neutral)", RECEIVE_LOADS: "Receber carga (Receive)" };
export const nomesTier: Record<string, string> = { RESUMIDO: "Consumo resumido", TIER_2: "Tier 2", TIER_3: "Tier 3" };
const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });
const novoResumo = (): ResumoCombustivel => ({ id: crypto.randomUUID(), consumo: medida("", "L/ha"), fracaoBiodiesel: "", fonte: "" });
const novaOperacao = (): OperacaoCiclo => ({ ...novoResumo(), nomeOperacao: "", tier: "TIER_2" });
const novaCultura = (): LinhaAlocacaoCiclo => ({ id: crypto.randomUUID(), nomeCultura: "", fracaoArea: "", tratamento: "NEUTRAL" });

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
  const atualizar = (operacoes: OperacoesCiclo) => alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, 8), operacoes });
  const aplicarAlocacao = (modoAlocacao: ModoAlocacaoCiclo) => atualizar({ ...bloco, modoAlocacao,
    alocacao: modoAlocacao === "AVANCADA" ? bloco.alocacao ?? { culturas: [novaCultura()] } : undefined,
    operacoes: bloco.operacoes.map(({ fatorAlocacao: _f, alvoAlocacao: _a, anosOperacao: _n, ...operacao }) => operacao) });
  return <section data-requisito-campo="operacoes" tabIndex={-1} className="mt-operation-form" aria-label="Registro de operações e combustíveis">
    <p>Diesel e biodiesel são os combustíveis deste cálculo. Tier 2 e Tier 3 usam o consumo informado; não exigem potência nem horas de trabalho separadas. A produtividade vem da área e da produção do perfil.</p>
    <p>Informe o consumo destinado a este Ciclo ou detalhe cada operação. A alocação reparte a carga entre culturas; a área ocupada nos Talhões continua sendo informada em Cultura e período.</p>
    <EscolhaAgricola campo="modo" nome="Modo de operações" valor={bloco.modo} opcoes={{ RESUMIDO: "Consumo resumido", DETALHADO: "Operações detalhadas" }} alterar={modo => {
      if (modo && modo !== bloco.modo) setTroca(modo as OperacoesCiclo["modo"]);
    }} />
    {bloco.modo === "RESUMIDO" && <><p>Alocação simples: informe somente o consumo deste Ciclo, com fator 1. Para repartir um consumo compartilhado, use Operações detalhadas.</p>
      <div className="mt-form-grid" data-entrada-id={resumo.id}>
        <DecimalAgricola campo="consumo.valor" positivo nome="Consumo resumido (L/ha)" escala={resumo.consumo.escala} valor={resumo.consumo.valor} alterar={valor => atualizar({ ...bloco, resumo: { ...resumo, consumo: { ...resumo.consumo, valor } } })} />
        <DecimalAgricola campo="fracaoBiodiesel" maximo={1} nome="Fração de biodiesel (0 a 1)" valor={resumo.fracaoBiodiesel ?? ""} alterar={fracaoBiodiesel => atualizar({ ...bloco, resumo: { ...resumo, fracaoBiodiesel } })} />
        <label className="mt-wide">Fonte do consumo<input data-requisito-campo="fonte" maxLength={1200} value={resumo.fonte ?? ""} onChange={e => atualizar({ ...bloco, resumo: { ...resumo, fonte: e.target.value } })} /></label>
      </div><p>A fração de biodiesel é informada em volume: 0,1 corresponde a 10% dos litros da mistura.</p></>}
    {bloco.modo === "DETALHADO" && <>
      <EscolhaAgricola campo="modoAlocacao" nome="Alocação das operações" valor={bloco.modoAlocacao} opcoes={{ SIMPLES: "Simples", MANUAL: "Manual", AVANCADA: "Avançada" }} alterar={valor => {
        if (!valor) return;
        const modoAlocacao = valor as ModoAlocacaoCiclo;
        if (modoAlocacao === bloco.modoAlocacao) return;
        if (bloco.alocacao || bloco.operacoes.some(o => o.fatorAlocacao || o.alvoAlocacao || o.anosOperacao)) setTrocaAlocacao(modoAlocacao);
        else aplicarAlocacao(modoAlocacao);
      }} />
      <p>{bloco.modoAlocacao === "SIMPLES" ? "O consumo informado pertence integralmente a este Ciclo: fator 1." : bloco.modoAlocacao === "MANUAL" ? "Informe em cada operação o fator que destina o consumo a este Ciclo." : "A carga é calculada por cultura e ajustada pelo período de cada operação."}</p>
      {bloco.modoAlocacao === "AVANCADA" && <AlocacaoForm sistema={bloco.alocacao ?? { culturas: [] }} alterar={alocacao => atualizar({ ...bloco, alocacao })} />}
      {bloco.operacoes.map((operacao, index) => <section className="mt-operation" aria-label={`Operação ${index + 1}`} data-entrada-id={operacao.id} key={operacao.id}>
        <div className="mt-section-head"><h4>Operação {index + 1}</h4><ConfirmarRemocao rotulo={`Remover operação ${index + 1}`} confirmacao="Confirmar remoção da operação" focoAposRemover={adicionarRef}
          descricao={`A operação “${operacao.nomeOperacao || `Operação ${index + 1}`}” e seu consumo serão retirados deste rascunho. A remoção será salva automaticamente.`}
          onRemover={() => atualizar({ ...bloco, operacoes: bloco.operacoes.filter(o => o.id !== operacao.id) })} /></div>
        <OperacaoForm operacao={operacao} bloco={bloco} alterar={proxima => atualizar({ ...bloco, operacoes: bloco.operacoes.map(o => o.id === operacao.id ? proxima : o) })} />
      </section>)}
      <button data-requisito-campo="operacoes" ref={adicionarRef} onClick={() => atualizar({ ...bloco, operacoes: [...bloco.operacoes, novaOperacao()] })}>Adicionar operação</button>
    </>}
    {documento.operacoes && <p><button onClick={() => setRemover(true)}>Remover registro de operações</button></p>}
    {remover && <Dialogo titulo="Remover registro de operações" ocupado={false} onFechar={() => setRemover(false)}>
      <p>O resumo, as operações e os dados de alocação serão removidos deste rascunho. As versões já salvas continuam no histórico.</p>
      <div className="mt-actions"><button onClick={() => setRemover(false)}>Manter registro</button><button onClick={() => {
        alterar({ ...documento, operacoes: undefined }); setRemover(false);
      }}>Confirmar remoção do registro</button></div>
    </Dialogo>}
    {trocaAlocacao && <Dialogo titulo="Trocar alocação das operações" ocupado={false} onFechar={() => setTrocaAlocacao(null)}>
      <p>A troca remove do rascunho os fatores manuais, as culturas alvo, os períodos das operações e o sistema de culturas do modo anterior. Os nomes, consumos, unidades, rendimentos, frações e fontes das operações permanecem. As versões salvas continuam no histórico.</p>
      <div className="mt-actions"><button onClick={() => setTrocaAlocacao(null)}>Manter alocação atual</button><button onClick={() => { aplicarAlocacao(trocaAlocacao); setTrocaAlocacao(null); }}>Confirmar troca de alocação</button></div>
    </Dialogo>}
    {troca && <Dialogo titulo="Trocar modo de operações" ocupado={false} onFechar={() => setTroca(null)}>
      <p>Ao confirmar, os lançamentos e a alocação do modo anterior serão retirados do rascunho atual. O novo modo começa vazio. O consumo não será convertido nem repartido automaticamente. As versões já salvas continuam no histórico.</p>
      <div className="mt-actions"><button onClick={() => setTroca(null)}>Manter modo atual</button><button onClick={() => {
        atualizar(troca === "RESUMIDO" ? { modo: troca, modoAlocacao: "SIMPLES", resumo: novoResumo(), operacoes: [] }
          : { modo: troca, modoAlocacao: "SIMPLES", operacoes: [] }); setTroca(null);
      }}>Confirmar troca de modo</button></div>
    </Dialogo>}
  </section>;
}

function OperacaoForm({ operacao: original, bloco, alterar }: { operacao: OperacaoCiclo; bloco: OperacoesCiclo; alterar: (o: OperacaoCiclo) => void }) {
  const [trocaUnidade, setTrocaUnidade] = useState<string | null>(null);
  const operacao = { ...original, consumo: original.consumo ?? medida("", "L/ha") };
  const aplicarUnidade = (unidade: string) => alterar({ ...operacao, consumo: { ...operacao.consumo, unidade }, rendimento: unidade === "L/h" ? operacao.rendimento ?? medida("", "ha/h") : undefined });
  return <div className="mt-form-grid">
    {trocaUnidade && <Dialogo titulo="Trocar unidade do consumo" ocupado={false} onFechar={() => setTrocaUnidade(null)}>
      <p>O rendimento operacional será retirado do rascunho porque só é usado com L/h. O valor do consumo será mantido sem conversão: confira-o na nova unidade. As versões salvas continuam no histórico.</p>
      <button onClick={() => setTrocaUnidade(null)}>Manter unidade atual</button><button onClick={() => { aplicarUnidade(trocaUnidade); setTrocaUnidade(null); }}>Confirmar troca de unidade</button>
    </Dialogo>}
    <label>Nome da operação<input data-requisito-campo="nomeOperacao" maxLength={240} value={operacao.nomeOperacao ?? ""} onChange={e => alterar({ ...operacao, nomeOperacao: e.target.value })} /></label>
    <EscolhaAgricola campo="tier" nome="Modelagem da operação" valor={operacao.tier} opcoes={{ TIER_2: "Tier 2", TIER_3: "Tier 3" }} alterar={tier => { if (tier) alterar({ ...operacao, tier: tier as OperacaoCiclo["tier"] }); }} />
    <p className="mt-wide">{operacao.tier === "TIER_2" ? "Tier 2 agrupa as emissões por combustível e preserva a origem de cada consumo." : "Tier 3 mantém as emissões desta operação separadas."}</p>
    <DecimalAgricola campo="consumo.valor" positivo nome="Consumo de combustível" escala={operacao.consumo.escala} valor={operacao.consumo.valor} alterar={valor => alterar({ ...operacao, consumo: { ...operacao.consumo, valor } })} />
    <EscolhaAgricola campo="consumo.unidade" nome="Unidade do consumo" valor={operacao.consumo.unidade} opcoes={{ "L/ha": "L/ha", "kg/ha": "kg/ha", "L/h": "L/h" }} alterar={unidade => { if (!unidade || unidade === operacao.consumo.unidade) return; if (unidade !== "L/h" && operacao.rendimento?.valor) setTrocaUnidade(unidade); else aplicarUnidade(unidade); }} />
    {operacao.consumo.unidade === "L/h" && <><DecimalAgricola positivo campo="rendimento.valor" nome="Rendimento operacional" escala={operacao.rendimento?.escala} valor={operacao.rendimento?.valor} alterar={valor => alterar({ ...operacao, rendimento: { ...(operacao.rendimento ?? medida("", "ha/h")), valor } })} />
      <EscolhaAgricola campo="rendimento.unidade" nome="Unidade do rendimento" valor={operacao.rendimento?.unidade ?? "ha/h"} opcoes={{ "ha/h": "ha/h", "t/h": "t/h" }} alterar={unidade => { if (unidade) alterar({ ...operacao, rendimento: { ...(operacao.rendimento ?? medida("", "ha/h")), unidade } }); }} /></>}
    <DecimalAgricola campo="fracaoBiodiesel" maximo={1} nome="Fração de biodiesel (0 a 1)" valor={operacao.fracaoBiodiesel} alterar={fracaoBiodiesel => alterar({ ...operacao, fracaoBiodiesel })} />
    <p>Informe a fração de biodiesel em {operacao.consumo.unidade === "kg/ha" ? "massa" : "volume"}, conforme a unidade do consumo.</p>
    {bloco.modoAlocacao === "MANUAL" && <DecimalAgricola campo="fatorAlocacao" nome="Fator de alocação" valor={operacao.fatorAlocacao} alterar={fatorAlocacao => alterar({ ...operacao, fatorAlocacao })} />}
    {bloco.modoAlocacao === "AVANCADA" && <><EscolhaAgricola campo="alvoAlocacao" nome="Cultura que recebe esta operação" valor={operacao.alvoAlocacao} opcoes={Object.fromEntries((bloco.alocacao?.culturas ?? []).filter(c => c.nomeCultura?.trim()).map(c => [c.nomeCultura, c.nomeCultura]))} alterar={alvoAlocacao => alterar({ ...operacao, alvoAlocacao })} />
      <DecimalAgricola positivo campo="anosOperacao" nome="Período da operação (anos)" valor={operacao.anosOperacao} alterar={anosOperacao => alterar({ ...operacao, anosOperacao })} /></>}
    <label>Equipamento<input data-requisito-campo="equipamento" maxLength={240} value={operacao.equipamento ?? ""} onChange={e => alterar({ ...operacao, equipamento: e.target.value })} /></label>
    <label className="mt-wide">Fonte do consumo<input data-requisito-campo="fonte" maxLength={1200} value={operacao.fonte ?? ""} onChange={e => alterar({ ...operacao, fonte: e.target.value })} /></label>
    {operacao.consumo.unidade === "kg/ha" && <p className="mt-wide">A quantidade já é massa. A fração de biodiesel reparte essa massa; a densidade não é aplicada novamente.</p>}
  </div>;
}

function AlocacaoForm({ sistema, alterar }: { sistema: SistemaAlocacaoCiclo; alterar: (a: SistemaAlocacaoCiclo) => void }) {
  const adicionarRef = useRef<HTMLButtonElement>(null);
  return <section data-requisito-campo="alocacao" tabIndex={-1} aria-label="Alocação entre culturas"><h4>Cargas das culturas</h4><p>Informe as culturas do sistema e selecione em cada operação a cultura deste Ciclo. Anos do sistema, quando diferentes de zero, prevalecem sobre as datas. Dias informados prevalecem sobre dias padrão.</p>
    <div className="mt-form-grid"><DecimalAgricola campo="anosSistema" nome="Anos do sistema" valor={sistema.anosSistema} alterar={anosSistema => alterar({ ...sistema, anosSistema })} />
      <label>Primeiro plantio<input data-requisito-campo="dataPlantioPrimeiraCultura" type="date" value={sistema.dataPlantioPrimeiraCultura ?? ""} onChange={e => alterar({ ...sistema, dataPlantioPrimeiraCultura: e.target.value })} /></label>
      <label>Última colheita<input data-requisito-campo="dataColheitaUltimaCultura" type="date" value={sistema.dataColheitaUltimaCultura ?? ""} onChange={e => alterar({ ...sistema, dataColheitaUltimaCultura: e.target.value })} /></label></div>
    {sistema.culturas.map((cultura, index) => {
      const atualizar = (mudanca: Partial<LinhaAlocacaoCiclo>) => alterar({ ...sistema, culturas: sistema.culturas.map(c => c.id === cultura.id ? { ...c, ...mudanca } : c) });
      return <section className="mt-operation" aria-label={`Cultura da alocação ${index + 1}`} data-entrada-id={cultura.id} key={cultura.id}><h5>Cultura {index + 1}</h5><div className="mt-form-grid">
        <label>Nome da cultura na alocação<input data-requisito-campo="nomeCultura" maxLength={160} value={cultura.nomeCultura ?? ""} onChange={e => atualizar({ nomeCultura: e.target.value })} /></label>
        <DecimalAgricola maximo={1} campo="fracaoArea" nome="Fração da área (0 a 1)" valor={cultura.fracaoArea} alterar={fracaoArea => atualizar({ fracaoArea })} />
        <DecimalAgricola campo="diasInformados" nome="Dias informados" valor={cultura.diasInformados} alterar={diasInformados => atualizar({ diasInformados })} />
        <DecimalAgricola campo="diasPadrao" nome="Dias padrão" valor={cultura.diasPadrao} alterar={diasPadrao => atualizar({ diasPadrao })} />
        <EscolhaAgricola campo="tratamento" nome="Tratamento da carga" valor={cultura.tratamento} opcoes={tratamentosCarga} alterar={tratamento => { if (tratamento) atualizar({ tratamento: tratamento as LinhaAlocacaoCiclo["tratamento"] }); }} />
      </div><ConfirmarRemocao rotulo={`Remover cultura ${index + 1}`} confirmacao="Confirmar remoção da cultura" focoAposRemover={adicionarRef}
        descricao={`A cultura “${cultura.nomeCultura || `Cultura ${index + 1}`}” será retirada da alocação. Confira as operações que destinam carga a ela. A remoção será salva automaticamente.`}
        onRemover={() => alterar({ ...sistema, culturas: sistema.culturas.filter(c => c.id !== cultura.id) })} /></section>;
    })}
    <button data-requisito-campo="culturas" ref={adicionarRef} onClick={() => alterar({ ...sistema, culturas: [...sistema.culturas, novaCultura()] })}>Adicionar cultura à alocação</button>
    <p>Sem dias informados ou padrão, o cálculo usa 125 dias para culturas e 240 × anos do sistema para pastagem ou pousio. Donate doa a carga; Neutral mantém a própria; Receive recebe proporcionalmente o período entre culturas e as cargas doadas. O ajuste temporal usa anos do sistema ÷ anos da operação.</p>
  </section>;
}

export function ResumoOperacoes({ operacoes }: { operacoes?: OperacoesCiclo }) {
  if (!operacoes) return <p>Operações e combustíveis ainda não informados.</p>;
  return <><p>{operacoes.modo === "RESUMIDO" ? "Consumo resumido" : "Operações detalhadas"} · Alocação {({ SIMPLES: "simples", MANUAL: "manual", AVANCADA: "avançada" })[operacoes.modoAlocacao]}</p>
    {operacoes.resumo && <p>{operacoes.resumo.consumo?.valor || "Consumo pendente"} {operacoes.resumo.consumo?.unidade} · fração de biodiesel {operacoes.resumo.fracaoBiodiesel || "pendente"} · {operacoes.resumo.fonte || "Fonte pendente"}</p>}
    {(operacoes.operacoes ?? []).map(o => <div key={o.id}><p>{o.nomeOperacao || "Operação sem nome"} · {nomesTier[o.tier]} · {o.consumo?.valor || "Consumo pendente"} {o.consumo?.unidade} · {o.fonte || "Fonte pendente"}</p>
      <p>Fração de biodiesel: {o.fracaoBiodiesel || "pendente"}{o.equipamento ? ` · Equipamento: ${o.equipamento}` : ""}{o.rendimento ? ` · Rendimento: ${o.rendimento.valor || "pendente"} ${o.rendimento.unidade}` : ""}
        {operacoes.modoAlocacao === "MANUAL" ? ` · Fator manual: ${o.fatorAlocacao || "pendente"}` : ""}
        {operacoes.modoAlocacao === "AVANCADA" ? ` · Cultura: ${o.alvoAlocacao || "pendente"} · Período da operação: ${o.anosOperacao || "pendente"} anos` : ""}</p>
    </div>)}
    {operacoes.alocacao && <><p>Anos do sistema: {operacoes.alocacao.anosSistema || "Derivados das datas"} · Primeiro plantio: {operacoes.alocacao.dataPlantioPrimeiraCultura || "Não informado"} · Última colheita: {operacoes.alocacao.dataColheitaUltimaCultura || "Não informada"}</p>
      {operacoes.alocacao.culturas.map(c => <p key={c.id}>{c.nomeCultura || "Cultura pendente"} · fração da área {c.fracaoArea || "pendente"} · dias informados {c.diasInformados || "ausentes"} · dias padrão {c.diasPadrao || "não informados"} · {tratamentosCarga[c.tratamento]}</p>)}</>}
  </>;
}

import {
  adicionarLinhaAlocacao as adicionarLinhaAoSistema,
  atualizarLinhaAlocacao as atualizarLinhaDoSistema,
  criarSistemaAlocacaoInicial,
  fromSistemaAlocacaoCulturasRequest,
  removerLinhaAlocacao as removerLinhaDoSistema,
  toSistemaAlocacaoCulturasRequest,
  type LinhaAlocacaoCulturaIntake,
  type SistemaAlocacaoCulturasIntake,
  type SistemaAlocacaoCulturasRequest,
} from "./alocacaoIntake";

export type {
  LinhaAlocacaoCulturaIntake,
  LinhaAlocacaoCulturaRequest,
  SistemaAlocacaoCulturasIntake,
  SistemaAlocacaoCulturasRequest,
  TratamentoCargaAlocacao,
} from "./alocacaoIntake";

export type ModoEntradaOperacoesAgricolas = "RESUMIDO" | "DETALHADO";
export type ModoAlocacaoOperacoes = "SIMPLES" | "MANUAL" | "AVANCADA";
export type TierOperacaoAgricola = "TIER_2" | "TIER_3";
export type UnidadeConsumoCombustivel = "L_HA" | "L_H" | "KG_HA";
export type UnidadeRendimentoOperacional = "HA_H" | "T_H";
export type OperacaoAgricolaIntake = {
  clientId: string;
  nomeOperacao: string;
  tier: TierOperacaoAgricola;
  consumoCombustivel: number | null;
  unidadeConsumo: UnidadeConsumoCombustivel;
  rendimentoOperacional: number | null;
  unidadeRendimento: UnidadeRendimentoOperacional;
  fracaoBiodieselPercentual: number | null;
  fatorAlocacao: number | null;
  alvoAlocacao: string;
  anosOperacao: number | null;
  equipamento: string;
};

export type OperacoesAgricolasIntake = {
  modo: ModoEntradaOperacoesAgricolas;
  combustivelTotalLHa: number | null;
  fracaoBiodieselPercentual: number | null;
  operacoes: OperacaoAgricolaIntake[];
  modoAlocacao: ModoAlocacaoOperacoes;
  alocacao: SistemaAlocacaoCulturasIntake;
};

export type OperacaoAgricolaRequest = {
  nomeOperacao: string;
  tier: TierOperacaoAgricola;
  consumoCombustivel: number | null;
  unidadeConsumo: UnidadeConsumoCombustivel;
  rendimentoOperacional: number | null;
  unidadeRendimento: UnidadeRendimentoOperacional | null;
  fracaoBiodiesel: number | null;
  fatorAlocacao: number | null;
  alvoAlocacao: string | null;
  anosOperacao: number | null;
  equipamento: string | null;
};

export type EntradaOperacoesAgricolasRequest = {
  combustivelTotalLHa: number | null;
  fracaoBiodiesel: number | null;
  operacoes: OperacaoAgricolaRequest[];
  alocacao: SistemaAlocacaoCulturasRequest | null;
};

let nextOperacaoClientId = 1;

function criarOperacaoClientId(): string {
  const clientId = `operacao-agricola-${nextOperacaoClientId}`;
  nextOperacaoClientId += 1;
  return clientId;
}

export function criarOperacaoAgricolaInicial(): OperacaoAgricolaIntake {
  return {
    clientId: criarOperacaoClientId(),
    nomeOperacao: "",
    tier: "TIER_2",
    consumoCombustivel: null,
    unidadeConsumo: "L_HA",
    rendimentoOperacional: null,
    unidadeRendimento: "HA_H",
    fracaoBiodieselPercentual: null,
    fatorAlocacao: null,
    alvoAlocacao: "",
    anosOperacao: null,
    equipamento: "",
  };
}

export function criarOperacoesAgricolasIntakeInicial(): OperacoesAgricolasIntake {
  return {
    modo: "RESUMIDO",
    combustivelTotalLHa: null,
    fracaoBiodieselPercentual: null,
    operacoes: [],
    modoAlocacao: "SIMPLES",
    alocacao: criarSistemaAlocacaoInicial(),
  };
}

export function adicionarOperacaoAgricola(intake: OperacoesAgricolasIntake): OperacoesAgricolasIntake {
  return { ...intake, operacoes: [...intake.operacoes, criarOperacaoAgricolaInicial()] };
}

export function removerOperacaoAgricola(
  intake: OperacoesAgricolasIntake,
  clientId: string,
): OperacoesAgricolasIntake {
  return { ...intake, operacoes: intake.operacoes.filter((operacao) => operacao.clientId !== clientId) };
}

export function atualizarOperacaoAgricola(
  intake: OperacoesAgricolasIntake,
  clientId: string,
  update: Partial<OperacaoAgricolaIntake>,
): OperacoesAgricolasIntake {
  return {
    ...intake,
    operacoes: intake.operacoes.map((operacao) => (
      operacao.clientId === clientId ? { ...operacao, ...update, clientId: operacao.clientId } : operacao
    )),
  };
}

export function adicionarLinhaAlocacao(intake: OperacoesAgricolasIntake): OperacoesAgricolasIntake {
  return { ...intake, alocacao: adicionarLinhaAoSistema(intake.alocacao) };
}

export function removerLinhaAlocacao(
  intake: OperacoesAgricolasIntake,
  clientId: string,
): OperacoesAgricolasIntake {
  return { ...intake, alocacao: removerLinhaDoSistema(intake.alocacao, clientId) };
}

export function atualizarLinhaAlocacao(
  intake: OperacoesAgricolasIntake,
  clientId: string,
  update: Partial<LinhaAlocacaoCulturaIntake>,
): OperacoesAgricolasIntake {
  return { ...intake, alocacao: atualizarLinhaDoSistema(intake.alocacao, clientId, update) };
}

export function toEntradaOperacoesAgricolasRequest(
  intake: OperacoesAgricolasIntake,
): EntradaOperacoesAgricolasRequest {
  if (intake.modo === "RESUMIDO") {
    return {
      combustivelTotalLHa: intake.combustivelTotalLHa,
      fracaoBiodiesel: percentualParaFracao(intake.fracaoBiodieselPercentual),
      operacoes: [],
      alocacao: null,
    };
  }
  return {
    combustivelTotalLHa: null,
    fracaoBiodiesel: null,
    operacoes: intake.operacoes.map(({ clientId: _clientId, fracaoBiodieselPercentual, equipamento, alvoAlocacao, ...operacao }) => ({
      ...operacao,
      unidadeRendimento: operacao.unidadeConsumo === "L_H" ? operacao.unidadeRendimento : null,
      fracaoBiodiesel: percentualParaFracao(fracaoBiodieselPercentual),
      fatorAlocacao: intake.modoAlocacao === "SIMPLES" ? 1 : operacao.fatorAlocacao,
      alvoAlocacao: intake.modoAlocacao === "AVANCADA" ? textoOuNulo(alvoAlocacao) : null,
      anosOperacao: intake.modoAlocacao === "AVANCADA" ? operacao.anosOperacao : null,
      equipamento: textoOuNulo(equipamento),
    })),
    alocacao: intake.modoAlocacao === "AVANCADA" ? toSistemaAlocacaoCulturasRequest(intake.alocacao) : null,
  };
}

export function fromEntradaOperacoesAgricolasRequest(
  entrada: EntradaOperacoesAgricolasRequest,
): OperacoesAgricolasIntake {
  const detalhado = entrada.operacoes.length > 0;
  return {
    modo: detalhado ? "DETALHADO" : "RESUMIDO",
    combustivelTotalLHa: entrada.combustivelTotalLHa,
    fracaoBiodieselPercentual: entrada.fracaoBiodiesel === null ? null : entrada.fracaoBiodiesel * 100,
    operacoes: entrada.operacoes.map((operacao) => ({
      clientId: criarOperacaoClientId(),
      nomeOperacao: operacao.nomeOperacao,
      tier: operacao.tier,
      consumoCombustivel: operacao.consumoCombustivel,
      unidadeConsumo: operacao.unidadeConsumo,
      rendimentoOperacional: operacao.rendimentoOperacional,
      unidadeRendimento: operacao.unidadeRendimento ?? "HA_H",
      fracaoBiodieselPercentual: operacao.fracaoBiodiesel === null ? null : operacao.fracaoBiodiesel * 100,
      fatorAlocacao: operacao.fatorAlocacao,
      alvoAlocacao: operacao.alvoAlocacao ?? "",
      anosOperacao: operacao.anosOperacao,
      equipamento: operacao.equipamento ?? "",
    })),
    modoAlocacao: entrada.alocacao !== null
      ? "AVANCADA"
      : entrada.operacoes.some((operacao) => operacao.fatorAlocacao !== null && operacao.fatorAlocacao !== 1)
        ? "MANUAL"
        : "SIMPLES",
    alocacao: entrada.alocacao
      ? fromSistemaAlocacaoCulturasRequest(entrada.alocacao)
      : criarSistemaAlocacaoInicial(),
  };
}

function percentualParaFracao(percentual: number | null): number | null {
  return percentual === null ? null : percentual / 100;
}

function textoOuNulo(valor: string): string | null {
  const texto = valor.trim();
  return texto || null;
}

export type ModoEntradaOperacoesAgricolas = "RESUMIDO" | "DETALHADO";
export type TierOperacaoAgricola = "TIER_2" | "TIER_3";
export type UnidadeConsumoCombustivel = "L_HA" | "L_H" | "KG_HA";
export type UnidadeRendimentoOperacional = "HA_H" | "T_H";
export type TratamentoCargaAlocacao = "DONATE_LOADS" | "NEUTRAL" | "RECEIVE_LOADS";

export type LinhaAlocacaoCulturaIntake = {
  clientId: string;
  nomeCultura: string;
  fracaoAreaPercentual: number;
  diasInformados: number | null;
  diasPadrao: number | null;
  tratamento: TratamentoCargaAlocacao;
};

export type SistemaAlocacaoCulturasIntake = {
  anosSistema: number | null;
  dataPlantioPrimeiraCultura: string;
  dataColheitaUltimaCultura: string;
  culturas: LinhaAlocacaoCulturaIntake[];
};

export type OperacaoAgricolaIntake = {
  clientId: string;
  nomeOperacao: string;
  tier: TierOperacaoAgricola;
  consumoCombustivel: number | null;
  unidadeConsumo: UnidadeConsumoCombustivel;
  rendimentoOperacional: number | null;
  unidadeRendimento: UnidadeRendimentoOperacional;
  fracaoBiodieselPercentual: number;
  fatorAlocacao: number;
  alvoAlocacao: string;
  anosOperacao: number | null;
  equipamento: string;
};

export type OperacoesAgricolasIntake = {
  modo: ModoEntradaOperacoesAgricolas;
  combustivelTotalLHa: number | null;
  fracaoBiodieselPercentual: number;
  operacoes: OperacaoAgricolaIntake[];
  usarAlocacaoAvancada: boolean;
  alocacao: SistemaAlocacaoCulturasIntake;
};

export type OperacaoAgricolaRequest = {
  nomeOperacao: string;
  tier: TierOperacaoAgricola;
  consumoCombustivel: number | null;
  unidadeConsumo: UnidadeConsumoCombustivel;
  rendimentoOperacional: number | null;
  unidadeRendimento: UnidadeRendimentoOperacional | null;
  fracaoBiodiesel: number;
  fatorAlocacao: number | null;
  alvoAlocacao: string | null;
  anosOperacao: number | null;
  equipamento: string | null;
};

export type LinhaAlocacaoCulturaRequest = {
  nomeCultura: string;
  fracaoArea: number;
  diasInformados: number | null;
  diasPadrao: number | null;
  tratamento: TratamentoCargaAlocacao;
};

export type SistemaAlocacaoCulturasRequest = {
  anosSistema: number | null;
  dataPlantioPrimeiraCultura: string | null;
  dataColheitaUltimaCultura: string | null;
  culturas: LinhaAlocacaoCulturaRequest[];
};

export type EntradaOperacoesAgricolasRequest = {
  combustivelTotalLHa: number | null;
  fracaoBiodiesel: number | null;
  operacoes: OperacaoAgricolaRequest[];
  alocacao: SistemaAlocacaoCulturasRequest | null;
};

let nextOperacaoClientId = 1;
let nextAlocacaoClientId = 1;

function criarOperacaoClientId(): string {
  const clientId = `operacao-agricola-${nextOperacaoClientId}`;
  nextOperacaoClientId += 1;
  return clientId;
}

function criarAlocacaoClientId(): string {
  const clientId = `alocacao-cultura-${nextAlocacaoClientId}`;
  nextAlocacaoClientId += 1;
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
    fracaoBiodieselPercentual: 0,
    fatorAlocacao: 1,
    alvoAlocacao: "",
    anosOperacao: null,
    equipamento: "",
  };
}

export function criarOperacoesAgricolasIntakeInicial(): OperacoesAgricolasIntake {
  return {
    modo: "RESUMIDO",
    combustivelTotalLHa: null,
    fracaoBiodieselPercentual: 0,
    operacoes: [],
    usarAlocacaoAvancada: false,
    alocacao: criarSistemaAlocacaoInicial(),
  };
}

export function criarLinhaAlocacaoCulturaInicial(): LinhaAlocacaoCulturaIntake {
  return {
    clientId: criarAlocacaoClientId(),
    nomeCultura: "",
    fracaoAreaPercentual: 100,
    diasInformados: null,
    diasPadrao: 125,
    tratamento: "NEUTRAL",
  };
}

export function criarSistemaAlocacaoInicial(): SistemaAlocacaoCulturasIntake {
  return {
    anosSistema: 1,
    dataPlantioPrimeiraCultura: "",
    dataColheitaUltimaCultura: "",
    culturas: [criarLinhaAlocacaoCulturaInicial()],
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
  return {
    ...intake,
    alocacao: {
      ...intake.alocacao,
      culturas: [...intake.alocacao.culturas, criarLinhaAlocacaoCulturaInicial()],
    },
  };
}

export function removerLinhaAlocacao(
  intake: OperacoesAgricolasIntake,
  clientId: string,
): OperacoesAgricolasIntake {
  return {
    ...intake,
    alocacao: {
      ...intake.alocacao,
      culturas: intake.alocacao.culturas.filter((cultura) => cultura.clientId !== clientId),
    },
  };
}

export function atualizarLinhaAlocacao(
  intake: OperacoesAgricolasIntake,
  clientId: string,
  update: Partial<LinhaAlocacaoCulturaIntake>,
): OperacoesAgricolasIntake {
  return {
    ...intake,
    alocacao: {
      ...intake.alocacao,
      culturas: intake.alocacao.culturas.map((cultura) => (
        cultura.clientId === clientId ? { ...cultura, ...update, clientId: cultura.clientId } : cultura
      )),
    },
  };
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
      alvoAlocacao: textoOuNulo(alvoAlocacao),
      equipamento: textoOuNulo(equipamento),
    })),
    alocacao: intake.usarAlocacaoAvancada ? {
      anosSistema: intake.alocacao.anosSistema,
      dataPlantioPrimeiraCultura: textoOuNulo(intake.alocacao.dataPlantioPrimeiraCultura),
      dataColheitaUltimaCultura: textoOuNulo(intake.alocacao.dataColheitaUltimaCultura),
      culturas: intake.alocacao.culturas.map(({ clientId: _clientId, fracaoAreaPercentual, ...cultura }) => ({
        ...cultura,
        nomeCultura: cultura.nomeCultura.trim(),
        fracaoArea: percentualParaFracao(fracaoAreaPercentual),
      })),
    } : null,
  };
}

export function fromEntradaOperacoesAgricolasRequest(
  entrada: EntradaOperacoesAgricolasRequest,
): OperacoesAgricolasIntake {
  const detalhado = entrada.operacoes.length > 0;
  return {
    modo: detalhado ? "DETALHADO" : "RESUMIDO",
    combustivelTotalLHa: entrada.combustivelTotalLHa,
    fracaoBiodieselPercentual: (entrada.fracaoBiodiesel ?? 0) * 100,
    operacoes: entrada.operacoes.map((operacao) => ({
      clientId: criarOperacaoClientId(),
      nomeOperacao: operacao.nomeOperacao,
      tier: operacao.tier,
      consumoCombustivel: operacao.consumoCombustivel,
      unidadeConsumo: operacao.unidadeConsumo,
      rendimentoOperacional: operacao.rendimentoOperacional,
      unidadeRendimento: operacao.unidadeRendimento ?? "HA_H",
      fracaoBiodieselPercentual: operacao.fracaoBiodiesel * 100,
      fatorAlocacao: operacao.fatorAlocacao ?? 1,
      alvoAlocacao: operacao.alvoAlocacao ?? "",
      anosOperacao: operacao.anosOperacao,
      equipamento: operacao.equipamento ?? "",
    })),
    usarAlocacaoAvancada: entrada.alocacao !== null,
    alocacao: entrada.alocacao ? {
      anosSistema: entrada.alocacao.anosSistema,
      dataPlantioPrimeiraCultura: entrada.alocacao.dataPlantioPrimeiraCultura ?? "",
      dataColheitaUltimaCultura: entrada.alocacao.dataColheitaUltimaCultura ?? "",
      culturas: entrada.alocacao.culturas.map((cultura) => ({
        clientId: criarAlocacaoClientId(),
        nomeCultura: cultura.nomeCultura,
        fracaoAreaPercentual: cultura.fracaoArea * 100,
        diasInformados: cultura.diasInformados,
        diasPadrao: cultura.diasPadrao,
        tratamento: cultura.tratamento,
      })),
    } : criarSistemaAlocacaoInicial(),
  };
}

function percentualParaFracao(percentual: number): number {
  return percentual / 100;
}

function textoOuNulo(valor: string): string | null {
  const texto = valor.trim();
  return texto || null;
}

export type TipoCatalogoPesticidaPestLci = "INVENTORIED" | "NON_INVENTORIED" | "OTHER";

export const TIPOS_CATALOGO_PESTICIDA_PESTLCI: Array<{ value: TipoCatalogoPesticidaPestLci; label: string }> = [
  { value: "INVENTORIED", label: "Inventariado" },
  { value: "NON_INVENTORIED", label: "Nao inventariado" },
  { value: "OTHER", label: "Outro" },
];

export type PestLciDistribuicaoInicialIntake = {
  airKgHa: number | null;
  fieldSoilSurfaceKgHa: number | null;
  leafSurfaceKgHa: number | null;
  offFieldSurfaceKgHa: number | null;
};

export type PestLciEmissoesSecundariasIntake = {
  airKgHa: number | null;
  fieldSoilKgHa: number | null;
  fieldCropLeafSurfacesKgHa: number | null;
  leafUptakeKgHa: number | null;
  groundwaterKgHa: number | null;
  offFieldSurfacesKgHa: number | null;
  fieldSoilAndCropDegradationKgHa: number | null;
};

export type PesticidaPestLciAplicacaoIntake = {
  clientId: string;
  produto: string;
  substancia: string;
  tipoCatalogo: TipoCatalogoPesticidaPestLci;
  quantidadeAplicada: number | null;
  unidadeQuantidade: string;
  fonteValoresPestLci: string;
  distribuicaoInicial: PestLciDistribuicaoInicialIntake;
  emissoesSecundarias: PestLciEmissoesSecundariasIntake;
};

export type PesticidasPestLciIntake = {
  unidadeTerritorialRegional: string;
  aplicacoes: PesticidaPestLciAplicacaoIntake[];
};

export type EntradaPesticidasPestLciRequest = {
  unidadeTerritorialRegional: string | null;
  aplicacoes: Array<Omit<PesticidaPestLciAplicacaoIntake, "clientId" | "produto" | "substancia" | "unidadeQuantidade" | "fonteValoresPestLci"> & {
    produto: string | null;
    substancia: string | null;
    unidadeQuantidade: string | null;
    fonteValoresPestLci: string | null;
  }>;
};

export function criarDistribuicaoInicialPestLci(): PestLciDistribuicaoInicialIntake {
  return {
    airKgHa: null,
    fieldSoilSurfaceKgHa: null,
    leafSurfaceKgHa: null,
    offFieldSurfaceKgHa: null,
  };
}

export function criarEmissoesSecundariasPestLci(): PestLciEmissoesSecundariasIntake {
  return {
    airKgHa: null,
    fieldSoilKgHa: null,
    fieldCropLeafSurfacesKgHa: null,
    leafUptakeKgHa: null,
    groundwaterKgHa: null,
    offFieldSurfacesKgHa: null,
    fieldSoilAndCropDegradationKgHa: null,
  };
}

let nextPestLciClientId = 1;

function criarPestLciClientId(): string {
  const clientId = `pestlci-${nextPestLciClientId}`;
  nextPestLciClientId += 1;
  return clientId;
}

export function criarAplicacaoPestLciInicial(): PesticidaPestLciAplicacaoIntake {
  return {
    clientId: criarPestLciClientId(),
    produto: "",
    substancia: "",
    tipoCatalogo: "INVENTORIED",
    quantidadeAplicada: null,
    unidadeQuantidade: "kg/ha",
    fonteValoresPestLci: "",
    distribuicaoInicial: criarDistribuicaoInicialPestLci(),
    emissoesSecundarias: criarEmissoesSecundariasPestLci(),
  };
}

export function criarPesticidasPestLciIntakeInicial(): PesticidasPestLciIntake {
  return {
    unidadeTerritorialRegional: "",
    aplicacoes: [criarAplicacaoPestLciInicial()],
  };
}

export function adicionarAplicacaoPestLci(intake: PesticidasPestLciIntake): PesticidasPestLciIntake {
  return {
    ...intake,
    aplicacoes: [...intake.aplicacoes, criarAplicacaoPestLciInicial()],
  };
}

export function removerAplicacaoPestLci(intake: PesticidasPestLciIntake, clientId: string): PesticidasPestLciIntake {
  if (intake.aplicacoes.length <= 1 || !intake.aplicacoes.some((aplicacao) => aplicacao.clientId === clientId)) {
    return intake;
  }
  return {
    ...intake,
    aplicacoes: intake.aplicacoes.filter((aplicacao) => aplicacao.clientId !== clientId),
  };
}

export function atualizarAplicacaoPestLci(
  intake: PesticidasPestLciIntake,
  clientId: string,
  update: Partial<PesticidaPestLciAplicacaoIntake>,
): PesticidasPestLciIntake {
  return {
    ...intake,
    aplicacoes: intake.aplicacoes.map((aplicacao) => (
      aplicacao.clientId === clientId ? { ...aplicacao, ...update, clientId: aplicacao.clientId } : aplicacao
    )),
  };
}

export function atualizarDistribuicaoInicialPestLci(
  intake: PesticidasPestLciIntake,
  clientId: string,
  key: keyof PestLciDistribuicaoInicialIntake,
  value: number | null,
): PesticidasPestLciIntake {
  const aplicacao = intake.aplicacoes.find((item) => item.clientId === clientId);
  if (!aplicacao) return intake;
  return atualizarAplicacaoPestLci(intake, clientId, {
    distribuicaoInicial: {
      ...aplicacao.distribuicaoInicial,
      [key]: value,
    },
  });
}

export function atualizarEmissoesSecundariasPestLci(
  intake: PesticidasPestLciIntake,
  clientId: string,
  key: keyof PestLciEmissoesSecundariasIntake,
  value: number | null,
): PesticidasPestLciIntake {
  const aplicacao = intake.aplicacoes.find((item) => item.clientId === clientId);
  if (!aplicacao) return intake;
  return atualizarAplicacaoPestLci(intake, clientId, {
    emissoesSecundarias: {
      ...aplicacao.emissoesSecundarias,
      [key]: value,
    },
  });
}

export function toEntradaPesticidasPestLciRequest(intake: PesticidasPestLciIntake): EntradaPesticidasPestLciRequest {
  return {
    unidadeTerritorialRegional: textoOuNulo(intake.unidadeTerritorialRegional),
    aplicacoes: intake.aplicacoes.map((aplicacao) => ({
      produto: textoOuNulo(aplicacao.produto),
      substancia: textoOuNulo(aplicacao.substancia),
      tipoCatalogo: aplicacao.tipoCatalogo,
      quantidadeAplicada: aplicacao.quantidadeAplicada,
      unidadeQuantidade: textoOuNulo(aplicacao.unidadeQuantidade),
      fonteValoresPestLci: textoOuNulo(aplicacao.fonteValoresPestLci),
      distribuicaoInicial: { ...aplicacao.distribuicaoInicial },
      emissoesSecundarias: { ...aplicacao.emissoesSecundarias },
    })),
  };
}

export function somaValoresPestLci(entrada: EntradaPesticidasPestLciRequest): number {
  return entrada.aplicacoes.reduce((total, aplicacao) => {
    return total
      + somaObjetoNumerico(aplicacao.distribuicaoInicial)
      + somaObjetoNumerico(aplicacao.emissoesSecundarias);
  }, 0);
}

export function temValoresPestLciInformados(entrada: EntradaPesticidasPestLciRequest): boolean {
  return entrada.aplicacoes.some((aplicacao) => {
    return temValorInformado(aplicacao.distribuicaoInicial)
      || temValorInformado(aplicacao.emissoesSecundarias);
  });
}

function somaObjetoNumerico(valores: Record<string, number | null>): number {
  return Object.values(valores).reduce<number>((total, valor) => total + (valor ?? 0), 0);
}

function temValorInformado(valores: Record<string, number | null>): boolean {
  return Object.values(valores).some((valor) => valor !== null);
}

function textoOuNulo(valor: string): string | null {
  const normalizado = valor.trim();
  return normalizado === "" ? null : normalizado;
}

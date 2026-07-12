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

let nextAlocacaoClientId = 1;

function criarAlocacaoClientId(): string {
  const clientId = `alocacao-cultura-${nextAlocacaoClientId}`;
  nextAlocacaoClientId += 1;
  return clientId;
}

export function criarLinhaAlocacaoCulturaInicial(): LinhaAlocacaoCulturaIntake {
  return {
    clientId: criarAlocacaoClientId(),
    nomeCultura: "",
    fracaoAreaPercentual: 100,
    diasInformados: null,
    diasPadrao: null,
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

export function adicionarLinhaAlocacao(
  sistema: SistemaAlocacaoCulturasIntake,
): SistemaAlocacaoCulturasIntake {
  return { ...sistema, culturas: [...sistema.culturas, criarLinhaAlocacaoCulturaInicial()] };
}

export function removerLinhaAlocacao(
  sistema: SistemaAlocacaoCulturasIntake,
  clientId: string,
): SistemaAlocacaoCulturasIntake {
  return { ...sistema, culturas: sistema.culturas.filter((cultura) => cultura.clientId !== clientId) };
}

export function atualizarLinhaAlocacao(
  sistema: SistemaAlocacaoCulturasIntake,
  clientId: string,
  update: Partial<LinhaAlocacaoCulturaIntake>,
): SistemaAlocacaoCulturasIntake {
  return {
    ...sistema,
    culturas: sistema.culturas.map((cultura) => (
      cultura.clientId === clientId ? { ...cultura, ...update, clientId: cultura.clientId } : cultura
    )),
  };
}

export function toSistemaAlocacaoCulturasRequest(
  sistema: SistemaAlocacaoCulturasIntake,
): SistemaAlocacaoCulturasRequest {
  return {
    anosSistema: sistema.anosSistema,
    dataPlantioPrimeiraCultura: textoOuNulo(sistema.dataPlantioPrimeiraCultura),
    dataColheitaUltimaCultura: textoOuNulo(sistema.dataColheitaUltimaCultura),
    culturas: sistema.culturas.map(({ clientId: _clientId, fracaoAreaPercentual, ...cultura }) => ({
      ...cultura,
      nomeCultura: cultura.nomeCultura.trim(),
      fracaoArea: fracaoAreaPercentual / 100,
    })),
  };
}

export function fromSistemaAlocacaoCulturasRequest(
  sistema: SistemaAlocacaoCulturasRequest,
): SistemaAlocacaoCulturasIntake {
  return {
    anosSistema: sistema.anosSistema,
    dataPlantioPrimeiraCultura: sistema.dataPlantioPrimeiraCultura ?? "",
    dataColheitaUltimaCultura: sistema.dataColheitaUltimaCultura ?? "",
    culturas: sistema.culturas.map((cultura) => ({
      clientId: criarAlocacaoClientId(),
      nomeCultura: cultura.nomeCultura,
      fracaoAreaPercentual: cultura.fracaoArea * 100,
      diasInformados: cultura.diasInformados,
      diasPadrao: cultura.diasPadrao,
      tratamento: cultura.tratamento,
    })),
  };
}

function textoOuNulo(valor: string): string | null {
  const texto = valor.trim();
  return texto || null;
}

export type ResiduosSolidosIntake = {
  tipoResiduo: string;
  quantidadeKgHa: number;
  tratamentoOuDestino: string;
  observacoes: string;
};

export const AVISO_RESIDUOS_SOLIDOS = "Este dado está registrado no inventário, mas não gera uma emissão calculada nesta versão. Ele não deve ser interpretado como emissão zero.";

export type EntradaResiduosSolidosRequest = {
  tipoResiduo: string;
  quantidadeKgHa: number;
  tratamentoOuDestino: string;
  observacoes: string | null;
};

export function criarResiduosSolidosIntakeInicial(): ResiduosSolidosIntake {
  return {
    tipoResiduo: "",
    quantidadeKgHa: 0,
    tratamentoOuDestino: "",
    observacoes: "",
  };
}

export function toEntradaResiduosSolidosRequest(intake: ResiduosSolidosIntake): EntradaResiduosSolidosRequest {
  const observacoes = intake.observacoes.trim();
  return {
    tipoResiduo: intake.tipoResiduo.trim(),
    quantidadeKgHa: intake.quantidadeKgHa,
    tratamentoOuDestino: intake.tratamentoOuDestino.trim(),
    observacoes: observacoes || null,
  };
}

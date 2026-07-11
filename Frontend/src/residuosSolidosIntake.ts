export type ResiduosSolidosIntake = {
  tipoResiduo: string;
  quantidadeKgHa: number;
  tratamentoOuDestino: string;
  observacoes: string;
};

export const AVISO_RESIDUOS_SOLIDOS = "Este dado esta registrado para inventario, mas ainda nao gera emissao calculada.";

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

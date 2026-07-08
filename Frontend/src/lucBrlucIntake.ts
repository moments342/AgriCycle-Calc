export type LucBrlucIntake = {
  emissaoLucTco2HaAno: number | null;
  fonteLuc: string;
  periodoBrluc: string;
  produtoAgricola: string;
  geografiaBrluc: string;
};

export type EntradaLucBrlucRequest = {
  emissaoLucTco2HaAno: number | null;
  fonteLuc: string | null;
  periodoBrluc: string | null;
  produtoAgricola: string | null;
  geografiaBrluc: string | null;
};

export function criarLucBrlucIntakeInicial(): LucBrlucIntake {
  return {
    emissaoLucTco2HaAno: null,
    fonteLuc: "",
    periodoBrluc: "",
    produtoAgricola: "",
    geografiaBrluc: "",
  };
}

export function toEntradaLucBrlucRequest(intake: LucBrlucIntake): EntradaLucBrlucRequest {
  return {
    emissaoLucTco2HaAno: intake.emissaoLucTco2HaAno,
    fonteLuc: textoOuNulo(intake.fonteLuc),
    periodoBrluc: textoOuNulo(intake.periodoBrluc),
    produtoAgricola: textoOuNulo(intake.produtoAgricola),
    geografiaBrluc: textoOuNulo(intake.geografiaBrluc),
  };
}

function textoOuNulo(valor: string): string | null {
  const normalizado = valor.trim();
  return normalizado === "" ? null : normalizado;
}

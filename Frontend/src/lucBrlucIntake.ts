export type LucBrlucIntake = {
  emissaoLucTco2HaAno: number | null;
};

export type EntradaLucBrlucRequest = LucBrlucIntake;

export function criarLucBrlucIntakeInicial(): LucBrlucIntake {
  return { emissaoLucTco2HaAno: null };
}

export function toEntradaLucBrlucRequest({ emissaoLucTco2HaAno }: LucBrlucIntake): EntradaLucBrlucRequest {
  return { emissaoLucTco2HaAno };
}

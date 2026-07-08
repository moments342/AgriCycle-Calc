export type Co2FossilIntake = {
  calcarioNaoDolomiticoKg: number;
  calcarioDolomiticoKg: number;
  ureiaKg: number;
  uanKg: number;
  uasKg: number;
};

export type EntradaCo2FossilRequest = Co2FossilIntake;

export function criarCo2FossilIntakeInicial(): Co2FossilIntake {
  return {
    calcarioNaoDolomiticoKg: 0,
    calcarioDolomiticoKg: 0,
    ureiaKg: 0,
    uanKg: 0,
    uasKg: 0,
  };
}

export function toEntradaCo2FossilRequest(intake: Co2FossilIntake): EntradaCo2FossilRequest {
  return {
    calcarioNaoDolomiticoKg: intake.calcarioNaoDolomiticoKg,
    calcarioDolomiticoKg: intake.calcarioDolomiticoKg,
    ureiaKg: intake.ureiaKg,
    uanKg: intake.uanKg,
    uasKg: intake.uasKg,
  };
}

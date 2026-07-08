import { describe, expect, it } from "vitest";
import { toEntradaCo2FossilRequest, type Co2FossilIntake } from "./co2FossilIntake";

describe("co2 fossil intake mapper", () => {
  it("mantem as aplicacoes de calcario e fertilizantes no payload do backend", () => {
    const intake: Co2FossilIntake = {
      calcarioNaoDolomiticoKg: 1000,
      calcarioDolomiticoKg: 100,
      ureiaKg: 50,
      uanKg: 138.08,
      uasKg: 192.2,
    };

    expect(toEntradaCo2FossilRequest(intake)).toEqual({
      calcarioNaoDolomiticoKg: 1000,
      calcarioDolomiticoKg: 100,
      ureiaKg: 50,
      uanKg: 138.08,
      uasKg: 192.2,
    });
  });

  it("mantem campos ausentes como zero para o motor aplicar a soma por componente", () => {
    const intake: Co2FossilIntake = {
      calcarioNaoDolomiticoKg: 0,
      calcarioDolomiticoKg: 0,
      ureiaKg: 30,
      uanKg: 0,
      uasKg: 0,
    };

    expect(toEntradaCo2FossilRequest(intake)).toEqual({
      calcarioNaoDolomiticoKg: 0,
      calcarioDolomiticoKg: 0,
      ureiaKg: 30,
      uanKg: 0,
      uasKg: 0,
    });
  });
});

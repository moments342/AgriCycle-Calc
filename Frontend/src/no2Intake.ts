export type No2Intake = {
  nitrogenioMineralKgNHa: number | null;
  cattleLiquidManureKgNHa: number | null;
  cattleSlurryKgNHa: number | null;
  cattleStapleManureKgNHa: number | null;
  cattleLooseHousingManureKgNHa: number | null;
  layingHenLitterKgNHa: number | null;
  broilerLitterKgNHa: number | null;
  layingHenManureKgNHa: number | null;
  pigLiquidManureKgNHa: number | null;
  pigSolidManureKgNHa: number | null;
  pulletLitterKgNHa: number | null;
  filterCakeKgNHa: number | null;
  nitrogenioVinhacaKgNHa: number | null;
  volumeVinhacaM3Ha: number | null;
  nitrogenioTotalVinhacaKgNM3: number | null;
  amoniaMineralKgNh3Ha: number | null;
  amoniaManureKgNh3Ha: number | null;
  amoniaVinhacaKgNh3Ha: number | null;
};

export type EntradaNo2Request = No2Intake;

export function criarNo2IntakeInicial(): No2Intake {
  return {
    nitrogenioMineralKgNHa: null,
    cattleLiquidManureKgNHa: null,
    cattleSlurryKgNHa: null,
    cattleStapleManureKgNHa: null,
    cattleLooseHousingManureKgNHa: null,
    layingHenLitterKgNHa: null,
    broilerLitterKgNHa: null,
    layingHenManureKgNHa: null,
    pigLiquidManureKgNHa: null,
    pigSolidManureKgNHa: null,
    pulletLitterKgNHa: null,
    filterCakeKgNHa: null,
    nitrogenioVinhacaKgNHa: null,
    volumeVinhacaM3Ha: null,
    nitrogenioTotalVinhacaKgNM3: null,
    amoniaMineralKgNh3Ha: null,
    amoniaManureKgNh3Ha: null,
    amoniaVinhacaKgNh3Ha: null,
  };
}

export function toEntradaNo2Request(intake: No2Intake): EntradaNo2Request {
  return { ...intake };
}

export function somaCamposNumericosNo2(intake: EntradaNo2Request): number {
  return Object.values(intake).reduce<number>((total, valor) => {
    return total + (typeof valor === "number" ? valor : 0);
  }, 0);
}

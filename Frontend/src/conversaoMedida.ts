import type { Medida } from "./ciclosApi";
import { erroDecimal } from "./CampoDecimal";

// Cada grupo compartilha a mesma base. Não deduzir área, densidade ou composição.
const equivalencias: Record<string, number>[] = [
  { kg: 0, t: 3 }, { "kg/ha": 0, "t/ha": 3 },
  { "kg C": 0, "t C": 3 }, { "kg C/ha": 0, "t C/ha": 3 },
  { L: 0, m3: 3 }, { "L/ha": 0, "m3/ha": 3, mm: 4 },
  { cm: 0, m: 2 }, { "%": 0, fracao: 2 }, { "C/N": 0, razao: 0 },
];

/** Reposiciona a vírgula sem passar por ponto flutuante ou arredondar o valor. */
function decimal(digitos: string, casas: number) {
  if (casas <= 0) return BigInt(digitos + "0".repeat(-casas)).toString();
  const texto = digitos.padStart(casas + 1, "0");
  const inteiro = BigInt(texto.slice(0, -casas)).toString();
  const fracao = texto.slice(-casas).replace(/0+$/, "");
  return fracao ? `${inteiro}.${fracao}` : inteiro;
}

export function converterMedida(medida: Medida, destino: string): { valor: string } | { aviso: string } {
  const origem = medida.unidade;
  const grupo = equivalencias.find(g => Number.isInteger(g[origem]) && Number.isInteger(g[destino]));
  if (!grupo) return { aviso: "Estas unidades não têm conversão direta. Confira o número na nova unidade antes de confirmar." };
  const valor = medida.valor.replace(",", ".");
  if (!valor || erroDecimal(valor, { escala: medida.escala })) return { aviso: "Confira o valor informado antes de converter." };
  const [inteiro, fracao = ""] = valor.split(".");
  const convertido = decimal(inteiro + fracao, fracao.length + grupo[destino] - grupo[origem]);
  if (erroDecimal(convertido, { escala: medida.escala })) {
    const limite = convertido.split(".")[0].length > 18 ? "18 dígitos antes da vírgula" : `${medida.escala} casas decimais`;
    const unidade = destino === "fracao" ? "fração" : destino;
    return { aviso: `A conversão exata daria ${convertido.replace(".", ",")} ${unidade}. O campo aceita até ${limite}. Cancele para preservar a medida original.` };
  }
  return { valor: convertido };
}

/** Prévia local das duas escolhas para uma safra. O total oficial permanece a cargo da API. */
export function producaoEmToneladas(areaHa: string, produtividade: Medida) {
  const { valor, unidade, escala } = produtividade;
  if (!areaHa || !valor || !["t/ha", "kg/ha"].includes(unidade)
    || erroDecimal(areaHa, { positivo: true }) || erroDecimal(valor, { escala, positivo: true })) return null;
  const [area, fracaoArea = ""] = areaHa.split(".");
  const [massa, fracaoMassa = ""] = valor.split(".");
  const produto = BigInt(area + fracaoArea) * BigInt(massa + fracaoMassa);
  return decimal(produto.toString(), fracaoArea.length + fracaoMassa.length + (unidade === "kg/ha" ? 3 : 0));
}

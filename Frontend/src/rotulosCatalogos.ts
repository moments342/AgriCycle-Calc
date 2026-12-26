import type { EntradaAgricola, MotorCiclo } from "./ciclosApi";
import { produtoIcv, rotuloIcv } from "./catalogoInsumosIcv";

// Somente apresentação: códigos, nomes persistidos e referências da Revisão permanecem intactos.
const culturas: Record<string, string> = {
  "cana-de-acucar": "Cana-de-açúcar", alfafa: "Alfafa", barley: "Cevada",
  "beans-and-pulses": "Feijões e outras leguminosas de grão", "generic-grains": "Grãos (referência genérica)",
  "generic-value": "Valor genérico", "grass-clover-mixtures": "Misturas de gramíneas e trevo",
  maize: "Milho", millet: "Milheto", "n-fixing-forages": "Forrageiras fixadoras de nitrogênio",
  "non-legume-hay": "Feno de plantas não leguminosas", "non-n-fixing-gorages": "Forrageiras não fixadoras de nitrogênio",
  oats: "Aveia", peanuts: "Amendoim", "perennial-grasses": "Gramíneas perenes",
  "potatoes-and-tubers": "Batatas e outros tubérculos", rice: "Arroz", rye: "Centeio",
  sorghum: "Sorgo", soybeans: "Soja", "spring-wheat": "Trigo de primavera", "winter-wheat": "Trigo de inverno",
};
const fertilizantes: Record<string, string> = {
  "Ammonium nitrate (AN)": "Nitrato de amônio (AN)", "Ammonium sulphate (AS)": "Sulfato de amônio (AS)",
  "Calcium ammonium nitrate (CAN)": "Nitrato de cálcio e amônio (CAN)", "Calcium Nitrate": "Nitrato de cálcio",
  "Di-Ammonium Phosphate (DAP)": "Fosfato diamônico (DAP)", Hyperphosphate: "Hiperfosfato",
  "Magnesium ammonium nitrate": "Nitrato de magnésio e amônio", "Mono-ammonium phosphate (MAP)": "Fosfato monoamônico (MAP)",
  "Potassium chloride (KCl)": "Cloreto de potássio (KCl)", "Potassium nitrate": "Nitrato de potássio",
  "Potassium sulphate": "Sulfato de potássio", "Raw potassium": "Potássio bruto",
  "Single Superphosphate (SSP)": "Superfosfato simples (SSP)", "Thomas meal": "Escória Thomas",
  "Triple superphosphate (TSP)": "Superfosfato triplo (TSP)", Urea: "Ureia",
  "Urea Ammonium Nitrate (UAN)": "Ureia e nitrato de amônio (UAN)", "Urea Ammonium Sulphate (UAS)": "Ureia e sulfato de amônio (UAS)",
};

export const rotuloCultura = (codigo: string, nomeOriginal: string) => culturas[codigo] ?? nomeOriginal;
export function ordenarCulturas<T extends { codigo: string; nome: string }>(itens: readonly T[]): T[] {
  const primeiras = ["soybeans", "maize", "sorghum"];
  const prioridade = (codigo: string) => primeiras.includes(codigo) ? primeiras.indexOf(codigo) : primeiras.length;
  return [...itens].sort((a, b) => prioridade(a.codigo) - prioridade(b.codigo)
    || rotuloCultura(a.codigo, a.nome).localeCompare(rotuloCultura(b.codigo, b.nome), "pt-BR", { sensitivity: "base" }));
}
export const rotuloFertilizante = (nomeOriginal: string) => fertilizantes[nomeOriginal] ?? nomeOriginal;
const motivosNaoAplicaveis: Partial<Record<MotorCiclo, string>> = {
  AMONIA: "Não há aplicações declaradas que gerem emissões de amônia neste Ciclo.",
  BIOMASSA_QUEIMADA: "Foi declarado que não houve queima de biomassa neste Ciclo.",
  CO2_FOSSIL: "Não há aplicações declaradas de insumos que emitam CO₂ fóssil neste Ciclo.",
  CARBON_UPTAKE: "A produção declarada neste Ciclo não se aplica ao cálculo de remoção de carbono.",
  PESTICIDAS_PESTLCI: "Não há aplicações de defensivos declaradas neste Ciclo.",
};
export const motivoNaoAplicavel = (motor: MotorCiclo, motivo?: string) => motivosNaoAplicaveis[motor] ?? motivo;

export function rotuloProdutoEntrada(entrada: EntradaAgricola) {
  const referencia = produtoIcv(entrada.referenciaIcv);
  if (referencia && [referencia.nome, referencia.produto].includes(entrada.produto)) return rotuloIcv(referencia);
  return entrada.tipo === "FERTILIZANTE_MINERAL" ? rotuloFertilizante(entrada.produto) : entrada.produto;
}

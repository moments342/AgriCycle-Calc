import regras from "../../Backend/src/main/resources/referencias-tecnicas.json";

// A tela e os arquivos de entrega usam as mesmas regras para as revisões antigas.
const origemTecnica = new RegExp(regras.marcas.join("|"), "i");
const nomeDeAba = new RegExp(regras.aba, "i");
const coordenada = new RegExp(regras.coordenada);
export const camposInternos = new Set(regras.camposInternos);
const campoOrigem = new RegExp(regras.campoOrigem, "i");

export function referenciaHistorica(texto: string, campo: string): string {
  // Siglas como LUC também são nomes legítimos de cálculos.
  return textoReferencia(texto, campoOrigem.test(campo));
}

export function textoReferencia(texto?: string | null, fonte = true): string {
  if (!texto) return "";
  if (!origemTecnica.test(texto) && !(fonte && (nomeDeAba.test(texto) || coordenada.test(texto)))) return texto;
  if (/wfldb[ _-]+2019/i.test(texto)) return "WFLDB 2019";
  if (/agricultural_soil_factor/i.test(texto)) return "Fator regional de solo agrícola";
  if (/N2O_AR_E133/i.test(texto)) return "Renovação anual padrão";
  if (/DTU OLCA-Pest/i.test(texto)) return "DTU OLCA-Pest DefaultEmissions V1.0";
  if (/CO2 biogenico zerado para residuos agricolas/i.test(texto)) return "CO₂ biogênico zerado para resíduos agrícolas.";
  if (/torta de filtro.*chorume bovino/i.test(texto))
    return "O cálculo de amônia não inclui torta de filtro nem chorume bovino.";
  if (/edição manual/i.test(texto)) return "Valores de referência editados manualmente";
  if (/média fixa SP/i.test(texto)) return "Média fixa de SP (35%) e MG (65%), sem regionalização";
  if (/regional|fatores-regionais/i.test(texto)) return "Referência regional";
  if (/residuos-manual/i.test(texto)) return "Declaração manual de resíduos";
  if (/unidade compatível/i.test(texto)) return "Escolha uma unidade compatível com o produto selecionado.";
  if (/WFLDB/i.test(texto)) return "WFLDB";
  return "Referência do método";
}

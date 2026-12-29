import { camposInternos, referenciaHistorica } from "./textoReferencia";
import { dataCivil, formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { nomesGruposAnimais, tiposEsterco } from "./AplicacoesAgricolas";
import { tiposAnteriores } from "./calculosAnterioresApi";
import type { DadosHistoricos } from "./calculosAnterioresApi";
const rotulos: Record<string, string> = {
  areaHa: "Área (ha)", producaoTon: "Produção (t)", produtividadeTonHa: "Produtividade (t/ha)", phSolo: "pH do solo",
  condicaoClimatica: "Condição climática", fonte: "Fonte", dataInicial: "Início do período", dataFinal: "Fim do período",
  fertilizantesMinerais: "Fertilizantes minerais", manures: "Dejetos animais", vinhacas: "Vinhaça",
  calcarioNaoDolomiticoKg: "Calcário não dolomítico (kg)", calcarioDolomiticoKg: "Calcário dolomítico (kg)", ureiaKg: "Ureia (kg)", uanKg: "UAN (kg)", uasKg: "UAS (kg)",
  co2FossilKg: "CO₂ fóssil total (kg)", co2FossilKgHa: "CO₂ fóssil (kg/ha)", porToneladaKgCo2: "CO₂ por tonelada de produto (kg CO₂/t)",
  totalKgNh3Ha: "Amônia (kg NH₃/ha)", totalKgNh3Talhao: "Amônia total (kg NH₃)", porToneladaKgNh3: "Amônia por tonelada de produto (kg NH₃/t)",
  fertilizantesMineraisKgNh3Ha: "Fertilizantes minerais (kg NH₃/ha)", vinhacaKgNh3Ha: "Vinhaça (kg NH₃/ha)", manureKgNh3Ha: "Dejetos animais (kg NH₃/ha)", talhao: "Talhão",
  quantidadeKgHa: "Quantidade (kg/ha)", densidadeKgM3: "Densidade (kg/m³)", nitrogenioTotalKgNM3: "Nitrogênio total (kg N/m³)",
  percentualN: "Nitrogênio (%)", percentualP2o5: "P₂O₅ (%)", percentualK2o: "K₂O (%)", fatorSazonalPercentual: "Fator sazonal (%)",
  quantidade: "Quantidade na unidade informada", volume: "Volume na unidade informada", versaoMotor: "Versão do cálculo", detalhes: "Memória do cálculo", tipoResiduo: "Tipo de resíduo",
  grupoCalculo: "Grupo de cálculo", grupoAnimal: "Grupo animal", tipo: "Tipo", unidade: "Unidade", doseKgHa: "Dose (kg/ha)",
  fracaoNitrogenio: "Fração de nitrogênio", fracaoP2o5: "Fração de P₂O₅", fracaoK2o: "Fração de K₂O",
  volumeM3Ha: "Volume (m³/ha)", emissaoKgNh3Ha: "Emissão (kg NH₃/ha)", tanKgNHa: "Nitrogênio amoniacal total (kg N/ha)",
  emissaoNh3NKgNHa: "Nitrogênio emitido como amônia (kg N/ha)", fatorGNh3PorKgN: "Fator de emissão (g NH₃/kg N)", kgNHa: "Nitrogênio aplicado (kg N/ha)",
  emissaoLucTco2HaAno: "Taxa de mudança de uso da terra (t CO₂/ha/ano)", co2LucKgHaAno: "CO₂ por área (kg CO₂/ha/ano)", co2LucKgTalhaoAno: "CO₂ total (kg CO₂/ano)",
  emissaoKgCo2HaAno: "Emissão anual (kg CO₂/ha/ano)", fonteLuc: "Fonte da taxa", periodoBrluc: "Período BRLUC", geografiaBrluc: "Localidade BRLUC",
  co2CapturadoKgHa: "CO₂ removido por área (kg CO₂/ha)", co2CapturadoKgTalhao: "CO₂ removido no Talhão (kg CO₂)", rendimentoFrescoKgHa: "Rendimento fresco (kg/ha)",
  fracaoMateriaSeca: "Fração de matéria seca", rendimentoMateriaSecaKgHa: "Rendimento de matéria seca (kg/ha)", fracaoCarbonoMateriaSeca: "Fração de carbono na matéria seca",
  hectaresTalhao: "Área do Talhão (ha)", produtividadeKgHa: "Produtividade (kg/ha)", areaQueimadaHa: "Área queimada (ha)", massaQueimadaKg: "Massa queimada (kg)",
  irrigacaoMmAno: "Irrigação (mm/ano)", precipitacaoMmAno: "Precipitação (mm/ano)", aguaAnualMmAno: "Água anual (mm/ano)",
  nitratoLciKgNo3HaAno: "Nitrato LCI direto (kg NO₃/ha/ano)", nitratoTotalTecnicoKgNo3HaAno: "Nitrato total técnico (kg NO₃/ha/ano)",
  nitratoTotalTecnicoKgNo3TalhaoAno: "Nitrato total técnico no Talhão (kg NO₃/ano)", nitratoTotalTecnicoPorToneladaKgNo3: "Nitrato total técnico por tonelada (kg NO₃/t/ano)",
  emissaoNo2KgHa: "Emissão de NO₂ (kg NO₂/ha)", emissaoNo2KgTalhao: "Emissão no Talhão (kg NO₂)", emissaoNo2PorToneladaKg: "Emissão por tonelada (kg NO₂/t)",
  n2oTotalKg: "N₂O total (kg N₂O/ano)", n2oTotalKgHa: "N₂O por área (kg N₂O/ha/ano)", n2oPorToneladaKg: "N₂O por tonelada (kg N₂O/t/ano)",
  soloErodidoKgHaAno: "Solo erodido (kg/ha/ano)", fosforoAguaKgPHaAno: "Fósforo na água (kg P/ha/ano)", fosforoAguaKgPTalhaoAno: "Fósforo na água no Talhão (kg P/ano)", porToneladaKgP: "Fósforo por tonelada (kg P/t)",
  fonteValoresPestLci: "Fonte dos valores PestLCI", totalKgHa: "Total por área (kg/ha)", totalKgTalhao: "Total no Talhão (kg)", totalKgPorKgProduto: "Total por kg de produto (kg/kg)",
  calcarioNaoDolomiticoKgCo2: "Calcário não dolomítico (kg CO₂)", calcarioDolomiticoKgCo2: "Calcário dolomítico (kg CO₂)", ureiaKgCo2: "Ureia (kg CO₂)", uanKgCo2: "UAN (kg CO₂)", uasKgCo2: "UAS (kg CO₂)", carbonoEmitidoKgC: "Carbono emitido (kg C)",
  emissaoKgCo2: "Emissão (kg CO₂)", massaKg: "Massa (kg)", fatorKgCPorKg: "Fator (kg C/kg)", carbonoKgC: "Carbono (kg C)", fatorConversaoCParaCo2: "Conversão de C para CO₂",
  personalizacao: "Fatores personalizados", ativo: "Uso ativo", campos: "Ajustes selecionados",
};
const valores: Record<string, string> = { WARM: "Quente", TEMPERATE: "Temperado", COOL: "Frio", KG_HA: "kg/ha", TON_HA: "t/ha", M3_HA: "m³/ha", L_HA: "L/ha", MM_LAMINA: "mm de lâmina", UREA: "Ureia", ...nomesGruposAnimais, ...tiposAnteriores };
Object.assign(valores, {
  AMMONIUM_NITRATE_AN: "Nitrato de amônio", AMMONIUM_PHOSPHATE_AP: "Fosfato de amônio", AMMONIUM_SULPHATE_AS: "Sulfato de amônio",
  CALCIUM_AMMONIUM_NITRATE_CAN: "Nitrato de cálcio e amônio", NPK_FERTILIZER: "Fertilizante NPK", NP_FERTILIZER: "Fertilizante NP", NK_FERTILIZER: "Fertilizante NK",
  N_SOLUTIONS: "Soluções nitrogenadas", ANHYDROUS_AMMONIA: "Amônia anidra", OTHER_STRAIGHT_COMPOUNDS: "Outros compostos nitrogenados",
  ...tiposEsterco.CATTLE, ...tiposEsterco.PIGS, ...tiposEsterco.POULTRY,
  fertilizante_mineral: "Fertilizante mineral", manure: "Dejetos animais", vinhaca: "Vinhaça", Vinasse: "Vinhaça",
  calcario_nao_dolomitico: "Calcário não dolomítico", calcario_dolomitico: "Calcário dolomítico", ureia: "Ureia", uan: "UAN", uas: "UAS",
  AIR: "Ar", AGRICULTURAL_SOIL: "Solo agrícola", NATURAL_SOIL: "Solo natural", SURFACE_WATER: "Água superficial", GROUNDWATER: "Água subterrânea",
  INVENTORIED: "Substância inventariada", NON_INVENTORIED: "Substância não inventariada", ATIVO: "Ativo", ARQUIVADO: "Arquivado", RASCUNHO: "Rascunho", CALCULADO: "Resultado salvo",
  WHEAT_RESIDUES: "Resíduos de trigo", MAIZE_RESIDUES: "Resíduos de milho", RICE_RESIDUES: "Resíduos de arroz", SUGARCANE: "Cana-de-açúcar", OTHER_CROPS: "Outras culturas",
  AGRICULTURAL_RESIDUES: "Resíduos agrícolas", BIOFUEL_BURNING: "Queima de biocombustível", EXTRA_TROPICAL_FOREST: "Floresta extratropical", SAVANNA_AND_GRASSLAND: "Savana e pastagem", TROPICAL_FOREST: "Floresta tropical",
  ALFAFA: "Alfafa", BARLEY: "Cevada", BEANS_AND_PULSES: "Feijões e leguminosas", GENERIC_GRAINS: "Grãos genéricos", GENERIC_VALUE: "Valor genérico", GRASS_CLOVER_MIXTURES: "Mistura de gramíneas e trevo",
  MAIZE: "Milho", MILLET: "Milheto", N_FIXING_FORAGES: "Forrageiras fixadoras de nitrogênio", NON_LEGUME_HAY: "Feno não leguminoso", NON_N_FIXING_GORAGES: "Forrageiras não fixadoras de nitrogênio",
  OATS: "Aveia", PEANUTS: "Amendoim", PERENNIAL_GRASSES: "Gramíneas perenes", POTATOES_AND_TUBERS: "Batatas e tubérculos", RICE: "Arroz", RYE: "Centeio", SORGHUM: "Sorgo", SOYBEANS: "Soja", SPRING_WHEAT: "Trigo de primavera", WINTER_WHEAT: "Trigo de inverno",
  PEATLANDS_MANAGED_FOR_EXTRACTION: "Turfeiras manejadas para extração", CROPLAND: "Área de cultivo", GRASSLAND: "Pastagem", FOREST_LAND: "Área florestal",
  TIER_2: "Nível 2", TIER_3: "Nível 3", L_H: "L/h", HA_H: "ha/h", H_HA: "h/ha", KG_H: "kg/h", DONATE: "Doa carga", NEUTRAL: "Neutro", RECEIVE: "Recebe carga",
  T_H: "t/h", SELECT: "Sem solo orgânico", RESUMIDO: "Resumido", DETALHADO: "Detalhado", SIMPLES: "Simples", MANUAL: "Manual", AVANCADA: "Avançada", DIESEL: "Diesel", BIODIESEL: "Biodiesel",
  FIELD_SOIL_SURFACE: "Superfície do solo do campo", LEAF_SURFACE: "Superfície foliar", OFF_FIELD_SURFACE: "Superfície fora do campo", LEAF_UPTAKE: "Absorção foliar", FIELD_SOIL_AND_CROP_DEGRADATION: "Degradação no solo e na cultura",
  CARBON_DIOXIDE_FOSSIL: "Dióxido de carbono fóssil", CARBON_DIOXIDE_BIOGENIC: "Dióxido de carbono biogênico", METHANE_FOSSIL: "Metano fóssil", METHANE_BIOGENIC: "Metano biogênico", DINITROGEN_MONOXIDE: "Óxido nitroso", AMMONIA: "Amônia",
  SULFUR_DIOXIDE: "Dióxido de enxofre", BENZENE: "Benzeno", CADMIUM: "Cádmio", CHROMIUM: "Cromo", COPPER: "Cobre", NICKEL: "Níquel", SELENIUM: "Selênio", ZINC: "Zinco", BENZO_A_PYRENE: "Benzo(a)pireno",
  POLYCYCLIC_AROMATIC_HYDROCARBONS: "Hidrocarbonetos aromáticos policíclicos", HYDROCARBONS_UNSPECIFIED: "Hidrocarbonetos não especificados", CARBON_MONOXIDE_FOSSIL: "Monóxido de carbono fóssil", NITROGEN_OXIDES: "Óxidos de nitrogênio", PARTICULATES_LT_2_5_UM: "Material particulado menor que 2,5 µm",
});
export function valorHistorico(valor: string) { return valores[valor] || rotulos[valor] || valor; }
export function rotuloHistorico(campo: string) {
  if (campo === "D798") return "Óxidos de nitrogênio";
  if (campo === "D797") return "Óxido nitroso";
  return rotulos[campo] || valores[campo] || campo.replace(/([a-zà-ú])([A-Z])/g, "$1 $2").replace(/_/g, " ").replace(/^./, c => c.toUpperCase());
}
export function resultadoParaConsulta(resultado: DadosHistoricos | null, entrada: DadosHistoricos | null) {
  if (!Array.isArray(resultado?.alertas)) return resultado;
  // O motor anterior gera o mesmo aviso para taxa LUC omitida e para zero explícito.
  const zeroDeclarado = /^[+-]?0+(?:\.0+)?$/.test(String(entrada?.emissaoLucTco2HaAno));
  const alertas = resultado.alertas.map(a => zeroDeclarado && typeof a === "string" && /sem taxa informada.*zero/i.test(a)
    ? "A taxa de mudança de uso da terra foi informada como zero." : a);
  return { ...resultado, alertas: [...new Set(alertas)] };
}
export function DadosCalculoAnterior({ valor, campo = "" }: { valor: unknown; campo?: string }) {
  if (valor == null || valor === "") return <span>Não informado</span>;
  if (Array.isArray(valor)) return valor.length ? <ol className="ca-data-list">{valor.map((v, i) => <li key={i}><DadosCalculoAnterior valor={v} campo={campo} /></li>)}</ol> : <span>Nenhum item registrado</span>;
  if (typeof valor === "object") {
    const campos = Object.entries(valor).filter(([k]) => !camposInternos.has(k) && !["camposConvertidos", "versaoPersonalizacao"].includes(k));
    if (!campos.length) return <span>Nenhum dado registrado</span>;
    return <dl className="ca-data">{campos.map(([k, v]) => {
      const rotulo = k === "porToneladaKgCo2" && "co2LucKgHaAno" in valor ? "CO₂ por tonelada de produto (kg CO₂/t/ano)" : rotuloHistorico(k);
      const resumo = k === "detalhes" ? "Ver detalhes" : /^fonte(?:[A-Z]|$)/.test(k) ? "Referência histórica" : null;
      const conteudo = <DadosCalculoAnterior valor={v} campo={k} />;
      return <div key={k}><dt>{rotulo}</dt><dd>{resumo && v != null && v !== "" ? <details><summary>{resumo}</summary>{conteudo}</details> : conteudo}</dd></div>;
    })}</dl>;
  }
  if (typeof valor === "string") {
    const exibido = referenciaHistorica(valor, campo);
    if (exibido !== valor) return <span>{exibido}</span>;
    if (/^data(Inicial|Final|Referencia)$/.test(campo) && /^\d{4}-\d{2}-\d{2}$/.test(valor)) return <span>{dataCivil(valor)}</span>;
    if (/^fonte(?:[A-Z]|$)/.test(campo) || ["fazenda", "talhao", "cultura", "produto", "fertilizante", "versaoMotor", "periodoBrluc"].includes(campo)) return <span>{valor}</span>;
    if (campo === "item" && /^(CATTLE|PIGS|POULTRY) [A-Z_]+$/.test(valor)) return <span>{valor.split(" ").map(valorHistorico).join(" · ")}</span>;
  }
  return <span>{typeof valor === "boolean" ? valor ? "Sim" : "Não" : /^[+-]?\d+(\.\d+)?$/.test(String(valor)) ? formatarDecimal(typeof valor === "number" ? valor : String(valor)) : valorHistorico(String(valor))}</span>;
}

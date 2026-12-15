import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
const rotulos: Record<string, string> = {
  areaHa: "Área (ha)", producaoTon: "Produção (t)", produtividadeTonHa: "Produtividade (t/ha)", phSolo: "pH do solo",
  condicaoClimatica: "Condição climática", fonte: "Fonte", dataInicial: "Início do período", dataFinal: "Fim do período",
  fertilizantesMinerais: "Fertilizantes minerais", manures: "Dejetos animais", vinhacas: "Vinhaça",
  calcarioNaoDolomiticoKg: "Calcário não dolomítico (kg)", calcarioDolomiticoKg: "Calcário dolomítico (kg)", ureiaKg: "Ureia (kg)", uanKg: "UAN (kg)", uasKg: "UAS (kg)",
  co2FossilKg: "CO₂ fóssil total (kg)", co2FossilKgHa: "CO₂ fóssil (kg/ha)", porToneladaKgCo2: "CO₂ por produção (kg/t)",
  totalKgNh3Ha: "Amônia (kg NH₃/ha)", totalKgNh3Talhao: "Amônia total (kg NH₃)", porToneladaKgNh3: "Amônia por produção (kg NH₃/t)",
  fertilizantesMineraisKgNh3Ha: "Fertilizantes minerais (kg NH₃/ha)", vinhacaKgNh3Ha: "Vinhaça (kg NH₃/ha)", manureKgNh3Ha: "Dejetos animais (kg NH₃/ha)", talhao: "Talhão",
  quantidadeKgHa: "Quantidade (kg/ha)", densidadeKgM3: "Densidade (kg/m³)", nitrogenioTotalKgNM3: "Nitrogênio total (kg N/m³)",
  percentualN: "Nitrogênio (%)", percentualP2o5: "P₂O₅ (%)", percentualK2o: "K₂O (%)", fatorSazonalPercentual: "Fator sazonal (%)",
  quantidade: "Quantidade na unidade informada", volume: "Volume na unidade informada", versaoMotor: "Versão do motor", detalhes: "Memória do cálculo", tipoResiduo: "Nome do resíduo",
  calcarioNaoDolomiticoKgCo2: "Calcário não dolomítico (kg CO₂)", calcarioDolomiticoKgCo2: "Calcário dolomítico (kg CO₂)", ureiaKgCo2: "Ureia (kg CO₂)", uanKgCo2: "UAN (kg CO₂)", uasKgCo2: "UAS (kg CO₂)", carbonoEmitidoKgC: "Carbono emitido (kg C)",
  emissaoKgCo2: "Emissão (kg CO₂)", massaKg: "Massa (kg)", fatorKgCPorKg: "Fator (kg C/kg)", carbonoKgC: "Carbono (kg C)", fatorConversaoCParaCo2: "Conversão de C para CO₂",
  personalizacao: "Fatores personalizados", ativo: "Uso ativo", campos: "Ajustes selecionados",
};
const valores: Record<string, string> = { WARM: "Quente", TEMPERATE: "Temperado", COOL: "Frio", KG_HA: "kg/ha", TON_HA: "t/ha", M3_HA: "m³/ha", L_HA: "L/ha", MM_LAMINA: "mm de lâmina", UREA: "Ureia", CATTLE: "Bovinos", PIGS: "Suínos", POULTRY: "Aves" };
Object.assign(valores, {
  AMMONIUM_NITRATE_AN: "Nitrato de amônio", AMMONIUM_PHOSPHATE_AP: "Fosfato de amônio", AMMONIUM_SULPHATE_AS: "Sulfato de amônio",
  CALCIUM_AMMONIUM_NITRATE_CAN: "Nitrato de cálcio e amônio", NPK_FERTILIZER: "Fertilizante NPK", NP_FERTILIZER: "Fertilizante NP", NK_FERTILIZER: "Fertilizante NK",
  N_SOLUTIONS: "Soluções nitrogenadas", ANHYDROUS_AMMONIA: "Amônia anidra", OTHER_STRAIGHT_COMPOUNDS: "Outros compostos nitrogenados",
  LIQUID_MANURE: "Dejeto líquido", LOW_EXCREMENT_LIQUID_MANURE: "Dejeto líquido com baixo teor de excrementos", STAPLE_MANURE: "Esterco empilhado",
  SOLID_MANURE_FORM_LOOSE_HOUSING: "Esterco sólido de alojamento livre", SOLID_MANURE: "Esterco sólido", BROILER_MANURE: "Cama de frango", LAYING_HEN_MANURE: "Dejeto de poedeiras",
  LAYING_HEN_LITTER: "Cama de poedeiras", DRIED_POULTRY_LITTER: "Cama de aves seca", CATTLE_SLURRY: "Dejeto líquido bovino",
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
  AMONIA_BR: "Amônia", CARBON_UPTAKE: "Absorção de carbono", CO2_FOSSIL: "CO₂ fóssil", BIOMASSA_QUEIMADA: "Biomassa queimada", FOSFORO_AGUA: "Fósforo na água", LUC_BRLUC: "Mudança de uso da terra (LUC/BRLUC)", METAIS_PESADOS: "Metais pesados", N2O_AR: "N₂O no ar", NITRATE_LEACHING: "Lixiviação de nitrato", NO2: "NO₂", OPERACOES_AGRICOLAS: "Operações agrícolas", PESTICIDAS_PESTLCI: "Pesticidas (PestLCI)", RESIDUOS_SOLIDOS: "Resíduos sólidos",
});
export function valorHistorico(valor: string) { return valores[valor] || rotulos[valor] || valor; }
export function rotuloHistorico(campo: string) {
  return rotulos[campo] || valores[campo] || campo.replace(/([a-zà-ú])([A-Z])/g, "$1 $2").replace(/_/g, " ").replace(/^./, c => c.toUpperCase());
}
export function DadosCalculoAnterior({ valor }: { valor: unknown }) {
  if (valor == null || valor === "") return <span>Não informado</span>;
  if (Array.isArray(valor)) return valor.length ? <ol className="ca-data-list">{valor.map((v, i) => <li key={i}><DadosCalculoAnterior valor={v} /></li>)}</ol> : <span>Nenhum item registrado</span>;
  if (typeof valor === "object") return <dl className="ca-data">{Object.entries(valor).filter(([k]) => !["camposConvertidos", "versaoPersonalizacao"].includes(k)).map(([k, v]) => <div key={k}><dt>{rotuloHistorico(k)}</dt><dd>{k === "detalhes" ? <details><summary>Ver memória do cálculo</summary><DadosCalculoAnterior valor={v} /></details> : k === "fonte" || /^fonte[A-Z]/.test(k) ? <details><summary>Referência histórica</summary><DadosCalculoAnterior valor={v} /></details> : <DadosCalculoAnterior valor={v} />}</dd></div>)}</dl>;
  return <span>{typeof valor === "boolean" ? valor ? "Sim" : "Não" : /^[+-]?\d+(\.\d+)?$/.test(String(valor)) ? formatarDecimal(typeof valor === "number" ? valor : String(valor)) : valorHistorico(String(valor))}</span>;
}

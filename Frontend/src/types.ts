import type { EntradaAmoniaRequest } from "./amoniaIntake";
import type { CulturaFcrCarbonUptake, EntradaCarbonUptakeRequest } from "./carbonUptakeIntake";
import type { EntradaCo2FossilRequest } from "./co2FossilIntake";

export type PapelUsuario = "ADMINISTRADOR" | "USUARIO";
export type StatusUsuario = "ATIVO" | "INATIVO";
export type TipoCalculoEmissao = "AMONIA_BR" | "CARBON_UPTAKE" | "CO2_FOSSIL";

export type Usuario = {
  id: string;
  nome: string;
  email: string;
  papel: PapelUsuario;
  status: StatusUsuario;
  senhaTemporaria: boolean;
};

export type EntradaResponse = {
  token: string;
  expiraEm: string;
  usuario: Usuario;
  exigeTrocaSenha: boolean;
};

export type Cultura = {
  id: string;
  codigo: string;
  nome: string;
};

export type Fazenda = {
  id: string;
  nome: string;
  hectaresTotais: number;
  hectaresProdutivos: number;
  produtividadeTonHa: number;
  localizacao: string;
  status: string;
};

export type Talhao = {
  id: string;
  fazendaId: string;
  nome: string;
  hectares: number;
  culturaId: string;
  culturaNome: string;
  status: string;
};

export type AmoniaComponentes = {
  fertilizantesMineraisKgNh3Ha: number;
  vinhacaKgNh3Ha: number;
  manureKgNh3Ha: number;
};

export type DetalheCalculoAmonia = {
  componente: string;
  item: string;
  emissaoKgNh3Ha: number;
  valores: Record<string, number>;
};

export type DetalheCalculoCarbonUptake = {
  componente: string;
  capturaKgCo2Ha: number;
  valores: Record<string, number>;
};

export type CarbonUptakeResultado = {
  versaoMotor: string;
  culturaFcr?: CulturaFcrCarbonUptake | null;
  nomeCulturaFcr?: string | null;
  rendimentoFrescoKgHa: number;
  fracaoMateriaSeca: number;
  fracaoMateriaSecaOrigem: string;
  rendimentoMateriaSecaKgHa: number;
  fracaoCarbonoMateriaSeca: number;
  fracaoCarbonoOrigem: string;
  carbonoMateriaSecaKgHa: number;
  co2CapturadoKgHa: number;
  co2CapturadoKgTalhao: number;
  porToneladaKgCo2: number;
  detalhes: DetalheCalculoCarbonUptake[];
  alertas: string[];
};

export type Co2FossilComponentes = {
  calcarioNaoDolomiticoKgCo2: number;
  calcarioDolomiticoKgCo2: number;
  ureiaKgCo2: number;
  uanKgCo2: number;
  uasKgCo2: number;
};

export type DetalheCalculoCo2Fossil = {
  componente: string;
  emissaoKgCo2: number;
  valores: Record<string, number>;
};

export type Co2FossilResultado = {
  versaoMotor: string;
  calcarioNaoDolomiticoKg: number;
  calcarioDolomiticoKg: number;
  ureiaKg: number;
  uanKg: number;
  uasKg: number;
  componentes: Co2FossilComponentes;
  carbonoEmitidoKgC: number;
  co2FossilKg: number;
  co2FossilKgHa: number;
  porToneladaKgCo2: number;
  detalhes: DetalheCalculoCo2Fossil[];
  alertas: string[];
};

export type Resultado = {
  id: string;
  tipoCalculo: TipoCalculoEmissao;
  versaoMotor: string;
  componentes?: AmoniaComponentes | null;
  totalKgNh3Ha?: number | null;
  totalKgNh3Talhao?: number | null;
  porToneladaKgNh3?: number | null;
  carbonUptake?: CarbonUptakeResultado | null;
  co2CapturadoKgHa?: number | null;
  co2CapturadoKgTalhao?: number | null;
  porToneladaKgCo2?: number | null;
  co2Fossil?: Co2FossilResultado | null;
  co2FossilKg?: number | null;
  co2FossilKgHa?: number | null;
  co2FossilPorToneladaKg?: number | null;
  statusCalculo: string;
  detalhes: DetalheCalculoAmonia[];
  detalhesCarbonUptake?: DetalheCalculoCarbonUptake[];
  detalhesCo2Fossil?: DetalheCalculoCo2Fossil[];
  alertas: string[];
};

export type CadastroEmissao = {
  id: string;
  fazendaId: string;
  fazendaNome: string;
  talhaoId: string;
  talhaoNome: string;
  dataReferencia: string;
  tipoCalculo: TipoCalculoEmissao;
  estado: string;
  status: string;
  entradaAmonia?: EntradaAmoniaRequest | null;
  entradaCarbonUptake?: EntradaCarbonUptakeRequest | null;
  entradaCo2Fossil?: EntradaCo2FossilRequest | null;
  resultado?: Resultado | null;
};

export type IndicadorPeriodo = {
  rotulo: string;
  ano: number;
  semestre?: number | null;
  totalKgNh3Talhao: number;
  totalKgNh3Ha: number;
  porToneladaKgNh3: number;
  cadastros: number;
};

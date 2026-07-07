import type { EntradaAmoniaRequest } from "./amoniaIntake";

export type PapelUsuario = "ADMINISTRADOR" | "USUARIO";
export type StatusUsuario = "ATIVO" | "INATIVO";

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

export type Resultado = {
  id: string;
  versaoMotor: string;
  componentes: AmoniaComponentes;
  totalKgNh3Ha: number;
  totalKgNh3Talhao: number;
  porToneladaKgNh3: number;
  statusCalculo: string;
  detalhes: DetalheCalculoAmonia[];
  alertas: string[];
};

export type CadastroEmissao = {
  id: string;
  fazendaId: string;
  fazendaNome: string;
  talhaoId: string;
  talhaoNome: string;
  dataReferencia: string;
  estado: string;
  status: string;
  entradaAmonia?: EntradaAmoniaRequest | null;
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

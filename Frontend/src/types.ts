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

export type Pergunta = {
  chave: string;
  rotulo: string;
  unidade: string;
  obrigatoria: boolean;
  valorPadrao?: number | null;
  ajuda: string;
};

export type Questionario = {
  versaoMotor: string;
  perguntas: Pergunta[];
};

export type Resultado = {
  id: string;
  versaoMotor: string;
  emissaoTotalKgCo2e: number;
  emissaoPorHectareKgCo2e: number;
  emissaoPorToneladaKgCo2e: number;
  statusCalculo: string;
  alertas?: string;
  valoresPadrao?: string;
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
  respostas: Record<string, number>;
  resultado?: Resultado | null;
};

export type IndicadorPeriodo = {
  rotulo: string;
  ano: number;
  semestre?: number | null;
  emissaoTotalKgCo2e: number;
  emissaoPorHectareKgCo2e: number;
  emissaoPorToneladaKgCo2e: number;
  cadastros: number;
};

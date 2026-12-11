import dados from "../../Backend/src/main/resources/catalogo-insumos-icv-v1.json";
import type { EntradaAgricola, classesDefensivo } from "./ciclosApi";

export type ProdutoIcv = {
  codigo: string;
  tipo: EntradaAgricola["tipo"];
  nome: string;
  unidade: "kg" | "m3" | "MJ" | "kWh";
  celula: string;
  rotulo?: string;
  produto?: string;
  grupo?: string;
  grupoMineral?: string;
  co2?: string;
  classe?: keyof typeof classesDefensivo;
  substancia?: boolean;
  cas?: string;
};

const produtos = dados.produtos as ProdutoIcv[];
const porCodigo = new Map(produtos.map(p => [p.codigo, p]));
export const produtosIcv = (tipo: EntradaAgricola["tipo"]) => produtos.filter(p => p.tipo === tipo);
export const produtoIcv = (codigo?: string) => codigo ? porCodigo.get(codigo) : undefined;
export const rotuloIcv = (item: ProdutoIcv) => item.rotulo ?? item.nome;
export const fonteIcv = (item: ProdutoIcv) => `${dados.versao} · ${item.celula}`;
export const unidadesIcv = (item: ProdutoIcv) => item.tipo === "FERTILIZANTE_MINERAL" ? ["kg/ha", "L/ha"] : {
  kg: ["kg/ha", "kg", "t/ha", "t"], m3: ["m3/ha", "m3", "L/ha", "L"],
  MJ: ["MJ/ha", "MJ"], kWh: ["kWh/ha", "kWh"],
}[item.unidade];

import catalogo from "../../Backend/src/main/resources/metais-produtos-icv-v1.json";
import type { EntradaAgricola, MetaisValores, TeoresMetais, UnidadeTeoresMetais } from "./ciclosApi";

export const referenciasMetais = catalogo.produtos;
export const versaoReferenciaMetais = catalogo.versao;
export type ReferenciaMetais = typeof referenciasMetais[number];
const chave = (texto: string) => texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toUpperCase().replace(/[^A-Z0-9]/g, "");

export function referenciaMetaisProduto(item: EntradaAgricola): ReferenciaMetais | undefined {
  const produtos = referenciasMetais.filter(p => p.tipoEntrada === item.tipo);
  if (item.metais?.produtoReferencia) return produtos.find(p => p.id === item.metais?.produtoReferencia);
  const nome = item.tipo === "CORRETIVO" && ["CALCARIO_DOLOMITICO", "CALCARIO_NAO_DOLOMITICO"].includes(item.co2Fossil?.tipo ?? "") ? "Limestone" : item.produto;
  return produtos.find(p => [p.nome, p.rotulo, ...p.aliases].some(alias => chave(alias) === chave(nome)));
}

export function teoresDaReferencia(referencia?: ReferenciaMetais): TeoresMetais | undefined {
  if (!referencia) return undefined;
  const valores: MetaisValores = {};
  for (const [metal, valor] of Object.entries(referencia.valores)) if (valor !== null) valores[metal as keyof MetaisValores] = valor;
  return { unidade: referencia.unidade as UnidadeTeoresMetais, fonte: "Catálogo de teores de metais", valores };
}

export const usaTeoresManuais = (item: EntradaAgricola) => !!item.metais?.teores && item.metais.usarReferencia !== true;

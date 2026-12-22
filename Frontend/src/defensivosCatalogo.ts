import catalogo from "./defensivos-icv-v1.json";
import type { classesDefensivo } from "./ciclosApi";

type Classe = keyof typeof classesDefensivo;
type ProdutoDefensivo = {
  nome: string;
  principiosAtivos: { substancia: string; cas: string; classe: Classe }[];
};

export const defensivos = catalogo.produtos as ProdutoDefensivo[];
const chave = (texto: string) => texto.trim().normalize("NFC").toLocaleLowerCase("pt-BR");
const produtosPorNome = new Map(defensivos.map(produto => [chave(produto.nome), produto]));

export function defensivoPorNome(nome: string) {
  return produtosPorNome.get(chave(nome));
}

export function classeDoDefensivo(nome: string) {
  const ativos = defensivoPorNome(nome)?.principiosAtivos;
  const classe = ativos?.[0]?.classe;
  return ativos?.every(ativo => ativo.classe === classe) ? classe : undefined;
}

// Para referências de substâncias, só inferimos uma classe se o catálogo for unânime.
const classesPorSubstancia = new Map<string, Set<Classe>>();
for (const produto of defensivos) for (const ativo of produto.principiosAtivos) {
  const nome = chave(ativo.substancia);
  const classes = classesPorSubstancia.get(nome) ?? new Set<Classe>();
  classes.add(ativo.classe);
  classesPorSubstancia.set(nome, classes);
}

export function classeDaSubstancia(nome: string): Classe | undefined {
  const classes = classesPorSubstancia.get(chave(nome));
  return classes?.size === 1 ? classes.values().next().value : undefined;
}

export function casValido(cas: string) {
  if (!/^\d{2,7}-\d{2}-\d$/.test(cas)) return false;
  const [prefixo, meio, digito] = cas.split("-");
  const corpo = prefixo + meio;
  const soma = [...corpo].reverse().reduce((total, numero, indice) => total + Number(numero) * (indice + 1), 0);
  return soma % 10 === Number(digito);
}

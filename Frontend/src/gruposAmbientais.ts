import { estadoFonteErosao } from "./ErosaoCiclo";
import type { ContextoAmbientalCiclo, DocumentoAgricola } from "./ciclosApi";

export const gruposAmbientais = [
  { id: "PRODUCAO", nome: "Produção e carbono", campos: ["personalizacaoProducao", "baseProducao", "fracaoMateriaSecaManual", "fracaoMateriaSecaNecessaria", "fracaoCarbonoMateriaSeca", "fonteFracaoCarbono"] },
  { id: "AGUA", nome: "Água, raízes e nitrogênio", campos: ["irrigacaoMmAno", "profundidadeRaizM", "nitrogenioAbsorvidoCulturaKgNHa"] },
  { id: "PASTEJO", nome: "Pastejo", campos: ["nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN"] },
  { id: "SOLO", nome: "Resíduos e solo", campos: ["personalizacaoNitrogenio", "fracaoResiduosRemovida", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC", "relacaoCnMateriaOrganicaSolo", "areaSoloOrganicoHa", "tipoSoloOrganico"] },
  { id: "EROSAO", nome: "Erosão e fósforo", campos: ["erosao"] },
  { id: "METAIS", nome: "Metais", campos: ["metais"] },
  { id: "LUC", nome: "Mudança de uso da terra", campos: ["lucBrluc"] },
] as const;
export type GrupoAmbiental = typeof gruposAmbientais[number]["id"];
export const secaoAmbiental = (id: GrupoAmbiental) => `PARAMETROS:${id}`;
export function grupoAmbientalDaSecao(secao: string): GrupoAmbiental {
  return gruposAmbientais.find(g => secao === secaoAmbiental(g.id))?.id ?? "PRODUCAO";
}
export function grupoAmbientalDoCampo(campo: string): GrupoAmbiental {
  const partes = campo.split(/[./:[\]]/);
  return gruposAmbientais.find(g => g.campos.some(c => partes.includes(c)))?.id ?? "PRODUCAO";
}
export function contextoDoGrupo(documento: DocumentoAgricola, id: GrupoAmbiental): ContextoAmbientalCiclo {
  const campos: readonly string[] = gruposAmbientais.find(g => g.id === id)!.campos;
  const contexto = documento.contextoAmbiental ?? {};
  return { ...Object.fromEntries(Object.entries(contexto).filter(([campo]) => campos.includes(campo))),
    origens: Object.fromEntries(Object.entries(contexto.origens ?? {}).filter(([campo]) => campos.includes(campo))) };
}
/** Descreve registros, nunca suficiência para cálculo ou confirmação implícita. */
export function resumoGrupoAmbiental(documento: DocumentoAgricola, id: GrupoAmbiental) {
  if (id === "EROSAO") {
    const erosao = documento.erosao;
    if (!erosao) return "Fatores regionais ainda não confirmados";
    if (erosao.modo === "DISTRIBUIDA") return `${erosao.recortes.length} recortes · conferir cada Talhão`;
    return estadoFonteErosao(erosao.consolidada);
  }
  if (id === "METAIS") return documento.metais ? `Ano ${documento.metais.anoReferencia || "pendente"} · base anual ${documento.metais.baseAnualConfirmada ? "confirmada" : "pendente"}` : "Nenhum dado informado";
  if (id === "LUC") {
    const luc = documento.contextoCarbono?.lucBrluc;
    return luc?.taxa?.valor ? `${luc.taxa.valor.replace(".", ",")} tCO₂/ha/ano` : luc ? "Taxa pendente · referência em preenchimento" : "Taxa ainda não informada";
  }
  const contexto = contextoDoGrupo(documento, id);
  const medidas = Object.entries(contexto).filter(([campo]) => campo !== "origens");
  const preenchidos = medidas.filter(([, valor]) => typeof valor === "string" ? valor : valor && "valor" in valor && valor.valor !== "").length;
  const iniciado = medidas.length > 0 || Object.values(contexto.origens ?? {}).some(Boolean)
    || (id === "PRODUCAO" && (documento.contextoCarbono?.fracaoCarbonoMateriaSeca || documento.contextoCarbono?.fonteFracaoCarbono));
  if (id === "PRODUCAO" && contexto.baseProducao === "MASSA_FRESCA") return "Massa fresca colhida · conferir frações efetivas";
  return preenchidos ? `${preenchidos} ${preenchidos === 1 ? "dado informado" : "dados informados"} · conferir unidades` : iniciado ? "Em preenchimento" : "Nenhum dado informado";
}

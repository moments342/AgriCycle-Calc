import { estadoFonteErosao } from "./ErosaoCiclo";
import { rotuloPeriodoMetais } from "./periodoMetais";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import type { ContextoAmbientalCiclo, DocumentoAgricola } from "./ciclosApi";
import { laminaAnual, type Irrigacao } from "./IrrigacaoInsumos";

export const gruposAmbientais = [
  { id: "PRODUCAO", nome: "Produção e carbono", campos: ["personalizacaoProducao", "baseProducao", "fracaoMateriaSecaManual", "fracaoMateriaSecaNecessaria", "fracaoCarbonoMateriaSeca", "fonteFracaoCarbono"] },
  { id: "AGUA", nome: "Água, raízes e nitrogênio", campos: ["irrigacaoMmAno", "profundidadeRaizM", "nitrogenioAbsorvidoCulturaKgNHa"] },
  { id: "SOLO", nome: "Resíduos e solo", campos: ["personalizacaoNitrogenio", "fracaoResiduosRemovida", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC", "relacaoCnMateriaOrganicaSolo"] },
  { id: "EROSAO", nome: "Erosão e fósforo", campos: ["erosao"] },
  { id: "METAIS", nome: "Metais", campos: ["metais"] },
  { id: "LUC", nome: "Mudança de uso da terra", campos: ["lucBrluc"] },
  { id: "QUEIMA", nome: "Queima de biomassa", campos: ["queima", "areaQueimadaHa", "tipoResiduoQueimado"] },
] as const;
export type GrupoAmbiental = typeof gruposAmbientais[number]["id"];
export const secaoAmbiental = (id: GrupoAmbiental) => id === "QUEIMA" ? "QUEIMA" : `PARAMETROS:${id}`;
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
export function resumoGrupoAmbiental(documento: DocumentoAgricola, id: GrupoAmbiental, agua?: Irrigacao) {
  if (id === "AGUA" && agua) return `Irrigação anual · ${laminaAnual(agua)}`;
  if (id === "QUEIMA") {
    const registro = documento.queima;
    if (registro?.modo === "DISTRIBUIDA") return "Declarações por Talhão";
    if (registro?.consolidada?.declaracao === "NAO_OCORREU") return "Não ocorreu";
    return registro?.consolidada?.declaracao === "INFORMADO" ? "Ocorrência informada" : "Aguardando declaração";
  }
  if (id === "EROSAO") {
    const erosao = documento.erosao;
    if (!erosao) return "Referências automáticas da Revisão";
    if (erosao.modo === "DISTRIBUIDA") return `${erosao.recortes.length} recortes · conferir cada Talhão`;
    return estadoFonteErosao(erosao.consolidada);
  }
  if (id === "METAIS") return documento.metais ? `${rotuloPeriodoMetais(documento.metais.anoReferencia, true)} · base anual ${documento.metais.baseAnualConfirmada ? "confirmada" : "pendente"}` : "Nenhum dado informado";
  if (id === "LUC") {
    const luc = documento.contextoCarbono?.lucBrluc;
    return luc?.taxa?.valor ? `${formatarDecimal(luc.taxa.valor)} tCO₂/ha/ano` : luc ? "Taxa pendente · referência em preenchimento" : "Taxa ainda não informada";
  }
  const contexto = contextoDoGrupo(documento, id);
  const medidas = Object.entries(contexto).filter(([campo]) => campo !== "origens");
  const preenchidos = medidas.filter(([, valor]) => typeof valor === "string" ? valor : valor && "valor" in valor && valor.valor !== "").length;
  const iniciado = medidas.length > 0 || Object.values(contexto.origens ?? {}).some(Boolean)
    || (id === "PRODUCAO" && (documento.contextoCarbono?.fracaoCarbonoMateriaSeca || documento.contextoCarbono?.fonteFracaoCarbono));
  if (id === "PRODUCAO") return "Massa fresca colhida · conferir frações efetivas";
  return preenchidos ? `${preenchidos} ${preenchidos === 1 ? "dado informado" : "dados informados"} · conferir unidades` : iniciado ? "Em preenchimento" : "Nenhum dado informado";
}

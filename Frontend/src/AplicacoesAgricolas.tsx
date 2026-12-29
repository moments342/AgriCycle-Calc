import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { SelectAgricola } from "./ControlesAgricolas";
import { AjudaContextual } from "./AjudaContextual";
import { VinhacaFatores } from "./VinhacaFatores";
import { useId, type ReactNode } from "react";
import type { EntradaAgricola } from "./ciclosApi";
import { produtoIcv, unidadesIcv } from "./catalogoInsumosIcv";
import type { ContextoInventario } from "./trabalhoApi";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { CampoDecimal } from "./CampoDecimal";
import { rotuloFertilizante } from "./rotulosCatalogos";

export function EscolhaAgricola({ nome, valor, opcoes, alterar, campo, ajuda }: { campo?: string; nome: string; valor?: string; opcoes: Record<string, string>; alterar: (v: string) => void; ajuda?: ReactNode }) {
  const id = useId();
  return <div className="mt-select-field"><div className="mt-factor-heading"><label id={id} htmlFor={`${id}-select`}>{nome}</label>{ajuda}</div><SelectAgricola id={`${id}-select`} data-requisito-campo={campo} aria-labelledby={id} value={valor || ""} onChange={e => alterar(e.target.value)}>
    <option value="">Selecione</option>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}
  </SelectAgricola></div>;
}
export const DecimalAgricola = CampoDecimal;
export function percentualAgricola(valor?: string | number | null, ausente = "não informado") {
  const numero = formatarDecimal(valor);
  return numero ? `${numero}%` : ausente;
}
export const grupos = { UREA: "Ureia e soluções UAN/UAS", AMMONIUM_NITRATE_AN: "Nitrato de amônio", AMMONIUM_SULPHATE_AS: "Sulfato de amônio",
  CALCIUM_AMMONIUM_NITRATE_CAN: "Nitrato de cálcio e amônio", AMMONIUM_PHOSPHATE_AP: "Fosfatos de amônio (MAP/DAP)",
  ANHYDROUS_AMMONIA: "Amônia anidra ou aquosa", N_SOLUTIONS: "Soluções nitrogenadas", NK_FERTILIZER: "Fertilizante NK",
  NP_FERTILIZER: "Fertilizante NP", NPK_FERTILIZER: "Fertilizante NPK", OTHER_STRAIGHT_COMPOUNDS: "Outros compostos nitrogenados" };
const tiposCo2Fossil = {
  CALCARIO_NAO_DOLOMITICO: "Calcário não dolomítico",
  CALCARIO_DOLOMITICO: "Calcário dolomítico",
  UREIA: "Ureia",
  UAN: "UAN",
  UAS: "UAS",
  NAO_FONTE_CO2_FOSSIL: "Não é fonte de CO₂ fóssil",
};
export const tiposEsterco: Record<string, Record<string, string>> = {
  CATTLE: { LIQUID_MANURE: "Esterco líquido", LOW_EXCREMENT_LIQUID_MANURE: "Líquido com baixo excremento", CATTLE_SLURRY: "Chorume bovino", STAPLE_MANURE: "Esterco sólido", SOLID_MANURE_FORM_LOOSE_HOUSING: "Sólido de alojamento solto" },
  PIGS: { LIQUID_MANURE: "Esterco líquido", SOLID_MANURE: "Esterco sólido" },
  POULTRY: { BROILER_MANURE: "Cama de frangos", PULLET_LITTER: "Cama de frangas", LAYING_HEN_MANURE: "Esterco de poedeiras", LAYING_HEN_LITTER: "Cama de poedeiras", DRIED_POULTRY_LITTER: "Cama seca de aves" },
};
export const nomesGruposAnimais: Record<string, string> = { CATTLE: "Bovinos", PIGS: "Suínos", POULTRY: "Aves" };
export function unidadesAplicacao(tipo: EntradaAgricola["tipo"], materialPlantio?: EntradaAgricola["materialPlantio"], referenciaIcv?: string) {
  const referencia = produtoIcv(referenciaIcv);
  if (referencia?.tipo === tipo) return unidadesIcv(referencia);
  if (tipo === "FERTILIZANTE_MINERAL") return ["kg/ha", "L/ha"];
  if (tipo === "FERTILIZANTE_ORGANICO") return ["kg/ha", "t/ha", "L/ha", "m3/ha"];
  if (tipo === "VINHACA") return ["m3/ha", "L/ha", "mm"];
  if (tipo === "CORRETIVO") return ["kg/ha", "t/ha", "kg", "t"];
  if (tipo === "TORTA_FILTRO" || tipo === "CINZAS_CANA") return ["kg/ha", "t/ha"];
  if (["FERTILIZANTE_FOLIAR", "NUTRIENTE", "ADJUVANTE"].includes(tipo)) return ["kg/ha", "t/ha", "kg", "t"];
  if (tipo === "AGUA") return ["m3/ha", "mm", "L/ha", "m3", "L", "kg/ha", "t/ha", "kg", "t"];
  if (tipo === "SEMENTE" && materialPlantio === "MUDA") return ["kg/ha", "t/ha", "kg", "t", "un/ha", "un"];
  return ["kg/ha", "t/ha", "L/ha", "m3/ha", "mm", "kg", "t", "L", "m3"];
}

function ClassificacaoCo2Fossil({ item, alterar }: { item: EntradaAgricola; alterar: (v: EntradaAgricola) => void }) {
  const classificacao = item.co2Fossil;
  const opcoes = Object.fromEntries(Object.entries(tiposCo2Fossil).filter(([tipo]) =>
    tipo === "NAO_FONTE_CO2_FOSSIL" || (item.tipo === "CORRETIVO" ? tipo.startsWith("CALCARIO_") : !tipo.startsWith("CALCARIO_"))));
  function mudarTipo(tipo: string) {
    if (!tipo) {
      alterar({ ...item, co2Fossil: { ...classificacao, tipo: "" } }); return;
    }
    alterar({ ...item, co2Fossil: { tipo, fonte: classificacao?.fonte || "" } });
  }
  return <section className="mt-co2-classification" aria-label="Classificação de CO₂ fóssil">
    <div className="mt-factor-heading"><h4>Classificação de CO₂ fóssil</h4><AjudaContextual sobre="Classificação de CO₂ fóssil">Identifica o tipo de produto usado no cálculo de CO₂ fóssil, como calcário ou ureia. Quando não houver classificação automática, selecione a opção correspondente à composição do produto. Use “Não é fonte de CO₂ fóssil” apenas quando isso for confirmado. Registre cada aplicação uma única vez.</AjudaContextual></div>
    <div className="mt-form-grid">
      <EscolhaAgricola campo="co2Fossil.tipo" nome="Fonte de CO₂ fóssil da aplicação" valor={classificacao?.tipo} opcoes={opcoes} alterar={mudarTipo} />
    </div>
  </section>;
}

export function AplicacaoAgricola({ item, contexto, alterar, produtoSelecionado = false, nomearEstercoPeloTipo = false }: { item: EntradaAgricola; contexto: ContextoInventario; alterar: (v: EntradaAgricola) => void; produtoSelecionado?: boolean; nomearEstercoPeloTipo?: boolean }) {
  if (item.tipo === "FERTILIZANTE_MINERAL") {
    const mineral = item.mineral || {}, catalogo = contexto.catalogos.fertilizantes?.dados || [];
    const conhecida = encontrarComposicaoCatalogada(catalogo, item.produto);
    const manual = mineral.composicaoManual || { percentualN: "", percentualP2o5: "", percentualK2o: "", fonte: "" };
    return <div className="mt-application"><div className="mt-factor-heading"><h4>Composição do fertilizante</h4><AjudaContextual sobre="Composição do fertilizante">A composição indica a porcentagem em massa de nitrogênio (N), fósforo expresso como P₂O₅ e potássio expresso como K₂O no produto. Por exemplo, N de 10% significa 10 kg de N em 100 kg de fertilizante. Se a composição não estiver no catálogo desta Revisão, consulte o rótulo ou o laudo. Informe zero apenas para nutrientes cuja ausência esteja confirmada. O grupo identifica a família do fertilizante. A densidade, em kg/m³, converte o volume aplicado em massa.</AjudaContextual></div><div className="mt-form-grid">
      {!produtoSelecionado && <EscolhaAgricola campo="produtoCatalogo" nome="Produto do catálogo" valor={conhecida?.nome || (item.produto ? "MANUAL" : "")} opcoes={{ ...Object.fromEntries(catalogo.map(c => [c.nome, rotuloFertilizante(c.nome)])), MANUAL: "Outro produto · composição manual" }} alterar={nome => alterar({ ...item, produto: nome === "MANUAL" ? "Produto manual" : nome })} />}
      <EscolhaAgricola campo="mineral.grupo" nome="Grupo do fertilizante" valor={mineral.grupo} opcoes={grupos} alterar={grupo => alterar({ ...item, mineral: { ...mineral, grupo } })} />
      {(item.quantidade.unidade === "L/ha" || !!mineral.densidadeKgM3) && <DecimalAgricola pendente recolherInstrucao positivo campo="mineral.densidadeKgM3" nome="Densidade do fertilizante (kg/m³)" valor={mineral.densidadeKgM3} alterar={densidadeKgM3 => alterar({ ...item, mineral: { ...mineral, densidadeKgM3 } })} />}
      {!conhecida && <>{([['percentualN', 'N (%)'], ['percentualP2o5', 'P₂O₅ (%)'], ['percentualK2o', 'K₂O (%)']] as const).map(([chave, nome]) => <DecimalAgricola pendente recolherInstrucao maximo={100} key={chave} campo={`mineral.composicaoManual.${chave}`} nome={nome} valor={manual[chave]} alterar={v => alterar({ ...item, mineral: { ...mineral, composicaoManual: { ...manual, [chave]: v } } })} />)}
        </>}
    </div>{conhecida && <details><summary>Composição do catálogo congelado</summary><p>N {percentualAgricola(conhecida.fracaoNitrogenio * 100)} · P₂O₅ {percentualAgricola(conhecida.fracaoP2o5 * 100)} · K₂O {percentualAgricola(conhecida.fracaoK2o * 100)}{conhecida.fonte && ` · ${textoReferencia(conhecida.fonte)}`}</p></details>}
    {conhecida && !item.co2Fossil ? <details className="mt-co2-classification"><summary>Classificação de CO₂ fóssil · referência do catálogo</summary>
      <p>Ureia, UAN e UAS reconhecidos pelo catálogo já entram pelo registro desta aplicação. Para os demais produtos do catálogo, a classificação manual só é necessária se houver outra fonte de CO₂ fóssil a declarar.</p>
      <ClassificacaoCo2Fossil item={item} alterar={alterar} /></details> : <ClassificacaoCo2Fossil item={item} alterar={alterar} />}
    {mineral.composicaoManual && (conhecida || manual.fonte) && <details><summary>{conhecida ? "Composição manual guardada" : "Origem da composição manual"}</summary>
      {conhecida && <p>O cálculo usa a composição do catálogo. Valores manuais guardados nesta Revisão: N {percentualAgricola(manual.percentualN)} · P₂O₅ {percentualAgricola(manual.percentualP2o5)} · K₂O {percentualAgricola(manual.percentualK2o)}.</p>}{manual.fonte && <p>Registro histórico: {textoReferencia(manual.fonte)}</p>}</details>}</div>;
  }
  if (item.tipo === "FERTILIZANTE_ORGANICO") {
    const esterco = item.esterco || {};
    const tipos = tiposEsterco[esterco.grupoAnimal || ""] || {};
    const produtoDoTipo = nomearEstercoPeloTipo && (!item.produto || item.produto === tipos[esterco.tipo || ""]);
    return <div className="mt-application"><div className="mt-factor-heading"><h4>Origem do esterco</h4><AjudaContextual sobre="Origem do esterco">O grupo animal e o tipo identificam a origem e a forma do esterco usadas nas referências de amônia. O fator sazonal ajusta essa emissão à época da aplicação. Informe de 0 a 100%, exceto para chorume bovino. A densidade indica a massa de um metro cúbico de esterco. N total inclui todas as formas de nitrogênio. O cálculo de amônia usa apenas o nitrogênio amoniacal (TAN).</AjudaContextual></div><div className="mt-form-grid">
      <EscolhaAgricola campo="esterco.grupoAnimal" nome="Grupo animal" valor={esterco.grupoAnimal} opcoes={nomesGruposAnimais} alterar={grupoAnimal => alterar({ ...item, produto: produtoDoTipo ? "" : item.produto, esterco: { ...esterco, grupoAnimal, tipo: "" } })} />
      <EscolhaAgricola campo="esterco.tipo" nome="Tipo de esterco" valor={esterco.tipo} opcoes={tipos} alterar={tipo => alterar({ ...item, produto: produtoDoTipo ? tipos[tipo] ?? "" : item.produto, esterco: { ...esterco, tipo } })} />
      {(item.quantidade.unidade === "L/ha" || item.quantidade.unidade === "m3/ha" || ["LIQUID_MANURE", "LOW_EXCREMENT_LIQUID_MANURE"].includes(esterco.tipo || "") || !!esterco.densidadeKgM3) && <DecimalAgricola pendente recolherInstrucao positivo campo="esterco.densidadeKgM3" nome="Densidade do esterco (kg/m³)" valor={esterco.densidadeKgM3} alterar={densidadeKgM3 => alterar({ ...item, esterco: { ...esterco, densidadeKgM3 } })} />}
      {esterco.tipo !== "CATTLE_SLURRY" && <DecimalAgricola pendente recolherInstrucao maximo={100} campo="esterco.fatorSazonalPercentual" nome="Fator sazonal (%)" valor={esterco.fatorSazonalPercentual} alterar={fatorSazonalPercentual => alterar({ ...item, esterco: { ...esterco, fatorSazonalPercentual } })} />}
      <DecimalAgricola pendente recolherInstrucao maximo={100} campo="esterco.percentualN" nome="N total do esterco (%)" valor={esterco.percentualN} alterar={percentualN => alterar({ ...item, esterco: { ...esterco, percentualN } })} />
    </div>{esterco.tipo === "CATTLE_SLURRY" && <p>O chorume bovino entra no cálculo de nitrogênio total. A estimativa de amônia exclui essa aplicação.</p>}
    {esterco.fonte && <details><summary>Origem registrada do N total</summary><p>{textoReferencia(esterco.fonte)}</p></details>}</div>;

  }
  if (item.tipo === "VINHACA") {
    return <div className="mt-application"><VinhacaFatores vinhaca={item.vinhaca} alterar={vinhaca => alterar({ ...item, vinhaca })} /></div>;
  }
  if (item.tipo === "CINZAS_CANA" || item.tipo === "TORTA_FILTRO") {
    const composicao = item.composicaoResiduo ?? {};
    return <div className="mt-application mt-form-grid">
      {item.tipo === "TORTA_FILTRO" && <DecimalAgricola maximo={100} campo="composicaoResiduo.percentualN" nome="N total (%)" valor={composicao.percentualN}
        alterar={percentualN => alterar({ ...item, composicaoResiduo: { ...composicao, percentualN } })} />}
      <DecimalAgricola maximo={100} campo="composicaoResiduo.percentualP2o5" nome="P₂O₅ (%)" valor={composicao.percentualP2o5}
        alterar={percentualP2o5 => alterar({ ...item, composicaoResiduo: { ...composicao, percentualP2o5 } })} />
      <DecimalAgricola maximo={100} campo="composicaoResiduo.percentualK2o" nome="K₂O (%)" valor={composicao.percentualK2o}
        alterar={percentualK2o => alterar({ ...item, composicaoResiduo: { ...composicao, percentualK2o } })} />
    </div>;
  }
  return null;
}

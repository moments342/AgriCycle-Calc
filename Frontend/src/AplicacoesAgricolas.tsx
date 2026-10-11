import { useId } from "react";
import type { EntradaAgricola } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { CampoDecimal } from "./CampoDecimal";
import { rotuloFertilizante } from "./rotulosCatalogos";

export function EscolhaAgricola({ nome, valor, opcoes, alterar, campo }: { campo?: string; nome: string; valor?: string; opcoes: Record<string, string>; alterar: (v: string) => void }) {
  const id = useId();
  return <label><span id={id}>{nome}</span><select data-requisito-campo={campo} aria-labelledby={id} value={valor || ""} onChange={e => alterar(e.target.value)}>
    <option value="">Selecione</option>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}
  </select></label>;
}
export const DecimalAgricola = CampoDecimal;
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
};
export const tiposEsterco: Record<string, Record<string, string>> = {
  CATTLE: { LIQUID_MANURE: "Esterco líquido", LOW_EXCREMENT_LIQUID_MANURE: "Líquido com baixo excremento", STAPLE_MANURE: "Esterco sólido", SOLID_MANURE_FORM_LOOSE_HOUSING: "Sólido de alojamento solto" },
  PIGS: { LIQUID_MANURE: "Esterco líquido", SOLID_MANURE: "Esterco sólido" },
  POULTRY: { BROILER_MANURE: "Cama de frangos", LAYING_HEN_MANURE: "Esterco de poedeiras", LAYING_HEN_LITTER: "Cama de poedeiras", DRIED_POULTRY_LITTER: "Cama seca de aves" },
};
export const nomesGruposAnimais: Record<string, string> = { CATTLE: "Bovinos", PIGS: "Suínos", POULTRY: "Aves" };
export function unidadesAplicacao(tipo: EntradaAgricola["tipo"]) {
  if (tipo === "FERTILIZANTE_MINERAL") return ["kg/ha", "L/ha"];
  if (tipo === "FERTILIZANTE_ORGANICO") return ["kg/ha", "t/ha", "L/ha", "m3/ha"];
  if (tipo === "VINHACA") return ["m3/ha", "L/ha", "mm"];
  if (tipo === "CORRETIVO") return ["kg/ha", "t/ha", "kg", "t"];
  return ["kg/ha", "t/ha", "L/ha", "m3/ha", "mm", "kg", "t", "L", "m3", "h", "km", "kWh"];
}

function ClassificacaoCo2Fossil({ item, alterar }: { item: EntradaAgricola; alterar: (v: EntradaAgricola) => void }) {
  const classificacao = item.co2Fossil;
  const opcoes = Object.fromEntries(Object.entries(tiposCo2Fossil).filter(([tipo]) =>
    item.tipo === "CORRETIVO" ? tipo.startsWith("CALCARIO_") : !tipo.startsWith("CALCARIO_")));
  function mudarTipo(tipo: string) {
    if (!tipo) {
      const proximo = { ...item }; delete proximo.co2Fossil; alterar(proximo); return;
    }
    alterar({ ...item, co2Fossil: { tipo, fonte: classificacao?.fonte || "" } });
  }
  return <section className="mt-co2-classification" aria-label="Classificação de CO₂ fóssil">
    <h4>Classificação de CO₂ fóssil</h4>
    <p>Classifique a aplicação adicional uma única vez. Ureia, UAN e UAS reconhecidos pelo catálogo já entram pelo registro desta mesma aplicação; não adicione outra entrada para o mesmo produto.</p>
    <div className="mt-form-grid">
      <EscolhaAgricola campo="co2Fossil.tipo" nome="Fonte de CO₂ fóssil da aplicação" valor={classificacao?.tipo} opcoes={opcoes} alterar={mudarTipo} />
      {classificacao?.tipo && <label>Fonte da classificação de CO₂ fóssil<input data-requisito-campo="co2Fossil.fonte" maxLength={400} required value={classificacao.fonte || ""}
        onChange={e => alterar({ ...item, co2Fossil: { ...classificacao, fonte: e.target.value } })} /></label>}
    </div>
  </section>;
}

export function AplicacaoAgricola({ item, contexto, alterar, produtoSelecionado = false }: { item: EntradaAgricola; contexto: ContextoInventario; alterar: (v: EntradaAgricola) => void; produtoSelecionado?: boolean }) {
  if (item.tipo === "FERTILIZANTE_MINERAL") {
    const mineral = item.mineral || {}, catalogo = contexto.catalogos.fertilizantes?.dados || [];
    const conhecida = encontrarComposicaoCatalogada(catalogo, item.produto);
    const manual = mineral.composicaoManual || { percentualN: "", percentualP2o5: "", percentualK2o: "", fonte: "" };
    return <div className="mt-application"><h4>Composição do fertilizante</h4><div className="mt-form-grid">
      {!produtoSelecionado && <EscolhaAgricola campo="produtoCatalogo" nome="Produto do catálogo" valor={conhecida?.nome || (item.produto ? "MANUAL" : "")} opcoes={{ ...Object.fromEntries(catalogo.map(c => [c.nome, rotuloFertilizante(c.nome)])), MANUAL: "Outro produto · composição manual" }} alterar={nome => alterar({ ...item, produto: nome === "MANUAL" ? "Produto manual" : nome })} />}
      <EscolhaAgricola campo="mineral.grupo" nome="Grupo do fertilizante" valor={mineral.grupo} opcoes={grupos} alterar={grupo => alterar({ ...item, mineral: { ...mineral, grupo } })} />
      {(item.quantidade.unidade === "L/ha" || !!mineral.densidadeKgM3) && <DecimalAgricola positivo campo="mineral.densidadeKgM3" nome="Densidade do fertilizante (kg/m³)" valor={mineral.densidadeKgM3} alterar={densidadeKgM3 => alterar({ ...item, mineral: { ...mineral, densidadeKgM3 } })} />}
      {(!conhecida || !!mineral.composicaoManual) && <>{conhecida && <p>A composição do catálogo prevalece. Estes valores manuais permanecem salvos e precisam estar legíveis.</p>}{([['percentualN', 'N (%)'], ['percentualP2o5', 'P₂O₅ (%)'], ['percentualK2o', 'K₂O (%)']] as const).map(([chave, nome]) => <DecimalAgricola maximo={100} key={chave} campo={`mineral.composicaoManual.${chave}`} nome={nome} valor={manual[chave]} alterar={v => alterar({ ...item, mineral: { ...mineral, composicaoManual: { ...manual, [chave]: v } } })} />)}
        <label>Fonte da composição<input data-requisito-campo="mineral.composicaoManual.fonte" maxLength={240} value={manual.fonte} onChange={e => alterar({ ...item, mineral: { ...mineral, composicaoManual: { ...manual, fonte: e.target.value } } })} /></label></>}
    </div>{conhecida && <p>Composição preservada nesta Revisão: N {(conhecida.fracaoNitrogenio * 100).toLocaleString("pt-BR")}% · P₂O₅ {(conhecida.fracaoP2o5 * 100).toLocaleString("pt-BR")}% · K₂O {(conhecida.fracaoK2o * 100).toLocaleString("pt-BR")}% · Fonte: {conhecida.fonte}.</p>}
    {conhecida && !item.co2Fossil ? <details className="mt-co2-classification"><summary>Classificação de CO₂ fóssil · referência do catálogo</summary>
      <p>Ureia, UAN e UAS reconhecidos pelo catálogo já entram pelo registro desta aplicação. Para os demais produtos do catálogo, a classificação manual só é necessária se houver outra fonte de CO₂ fóssil a declarar.</p>
      <ClassificacaoCo2Fossil item={item} alterar={alterar} /></details> : <ClassificacaoCo2Fossil item={item} alterar={alterar} />}
    <small>O grupo metodológico exige sua escolha. Para nitrato de potássio, escolha solução nitrogenada ou NK.</small></div>;
  }
  if (item.tipo === "FERTILIZANTE_ORGANICO") {
    const esterco = item.esterco || {};
    return <div className="mt-application"><h4>Origem do esterco</h4><div className="mt-form-grid">
      <EscolhaAgricola campo="esterco.grupoAnimal" nome="Grupo animal" valor={esterco.grupoAnimal} opcoes={nomesGruposAnimais} alterar={grupoAnimal => alterar({ ...item, esterco: { ...esterco, grupoAnimal, tipo: "" } })} />
      <EscolhaAgricola campo="esterco.tipo" nome="Tipo de esterco" valor={esterco.tipo} opcoes={tiposEsterco[esterco.grupoAnimal || ""] || {}} alterar={tipo => alterar({ ...item, esterco: { ...esterco, tipo } })} />
      <DecimalAgricola positivo campo="esterco.densidadeKgM3" nome="Densidade do esterco (kg/m³)" valor={esterco.densidadeKgM3} alterar={densidadeKgM3 => alterar({ ...item, esterco: { ...esterco, densidadeKgM3 } })} />
      <DecimalAgricola maximo={100} campo="esterco.fatorSazonalPercentual" nome="Fator sazonal (%)" valor={esterco.fatorSazonalPercentual} alterar={fatorSazonalPercentual => alterar({ ...item, esterco: { ...esterco, fatorSazonalPercentual } })} />
      <DecimalAgricola maximo={100} campo="esterco.percentualN" nome="N total do esterco (%)" valor={esterco.percentualN} alterar={percentualN => alterar({ ...item, esterco: { ...esterco, percentualN } })} />
      <label>Fonte do N total<input data-requisito-campo="esterco.fonte" maxLength={240} value={esterco.fonte || ""} onChange={e => alterar({ ...item, esterco: { ...esterco, fonte: e.target.value } })} /></label>
    </div><p>Densidade obrigatória para esterco líquido e unidades de volume. Informe o fator sazonal de 0 a 100%; as datas não o determinam automaticamente. O teor de TAN vem da referência AGRAMMON por grupo e tipo. O N total é uma informação independente: preencha-o somente com uma fonte rastreável; ele não é inferido do TAN.</p></div>;
  }
  if (item.tipo === "VINHACA") {
    const vinhaca = item.vinhaca || {};
    return <div className="mt-application"><h4>Nitrogênio da vinhaça</h4><div className="mt-form-grid">
      <EscolhaAgricola campo="vinhaca.origemTeorN" nome="Origem do teor de N" valor={vinhaca.origemTeorN} opcoes={{ PADRAO_BR: "Padrão brasileiro · 0,38 kg N/m³", MANUAL: "Teor informado com fonte" }} alterar={origemTeorN => alterar({ ...item, vinhaca: { ...vinhaca, origemTeorN } })} />
      {(vinhaca.origemTeorN === "MANUAL" || !!vinhaca.nitrogenioTotalKgNM3 || !!vinhaca.fonte) && <><DecimalAgricola campo="vinhaca.nitrogenioTotalKgNM3" nome="Teor de N da vinhaça (kg N/m³)" valor={vinhaca.nitrogenioTotalKgNM3} alterar={nitrogenioTotalKgNM3 => alterar({ ...item, vinhaca: { ...vinhaca, nitrogenioTotalKgNM3 } })} />
        <label>Fonte do teor de N<input data-requisito-campo="vinhaca.fonte" maxLength={240} value={vinhaca.fonte || ""} onChange={e => alterar({ ...item, vinhaca: { ...vinhaca, fonte: e.target.value } })} /></label></>}
    </div>{vinhaca.origemTeorN === "PADRAO_BR" && <p>Será usada a referência brasileira documentada: 0,38 kg N/m³.</p>}</div>;
  }
  if (item.tipo === "CORRETIVO") return <div className="mt-application"><ClassificacaoCo2Fossil item={item} alterar={alterar} /></div>;
  return null;
}

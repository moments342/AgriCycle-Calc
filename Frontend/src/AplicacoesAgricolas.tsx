import { SelectAgricola } from "./ControlesAgricolas";
import { AjudaContextual } from "./AjudaContextual";
import { VinhacaFatores } from "./VinhacaFatores";
import { useId } from "react";
import type { EntradaAgricola } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import { encontrarComposicaoCatalogada } from "./fertilizantesCatalog";
import { CampoDecimal } from "./CampoDecimal";
import { rotuloFertilizante } from "./rotulosCatalogos";

export function EscolhaAgricola({ nome, valor, opcoes, alterar, campo }: { campo?: string; nome: string; valor?: string; opcoes: Record<string, string>; alterar: (v: string) => void }) {
  const id = useId();
  return <label><span id={id}>{nome}</span><SelectAgricola data-requisito-campo={campo} aria-labelledby={id} value={valor || ""} onChange={e => alterar(e.target.value)}>
    <option value="">Selecione</option>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}
  </SelectAgricola></label>;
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
  NAO_FONTE_CO2_FOSSIL: "Não é fonte de CO₂ fóssil",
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
    tipo === "NAO_FONTE_CO2_FOSSIL" || (item.tipo === "CORRETIVO" ? tipo.startsWith("CALCARIO_") : !tipo.startsWith("CALCARIO_"))));
  function mudarTipo(tipo: string) {
    if (!tipo) {
      alterar({ ...item, co2Fossil: { ...classificacao, tipo: "" } }); return;
    }
    alterar({ ...item, co2Fossil: { tipo, fonte: classificacao?.fonte || "" } });
  }
  return <section className="mt-co2-classification" aria-label="Classificação de CO₂ fóssil">
    <div className="mt-factor-heading"><h4>Classificação de CO₂ fóssil</h4><AjudaContextual sobre="Classificação de CO₂ fóssil"><span>Classifique a aplicação uma única vez. Ureia, UAN e UAS reconhecidos pelo catálogo entram pelo mesmo registro; não adicione outra entrada para o mesmo produto.</span><span>Fonte de CO₂ é a classificação agrícola do insumo. Produtos sem classificação de referência precisam dessa escolha.</span></AjudaContextual></div>
    <div className="mt-form-grid">
      <EscolhaAgricola campo="co2Fossil.tipo" nome="Fonte de CO₂ fóssil da aplicação" valor={classificacao?.tipo} opcoes={opcoes} alterar={mudarTipo} />

    </div>
    {classificacao?.fonte && <details><summary>Origem registrada</summary><p>{classificacao.fonte}</p></details>}
  </section>;
}

export function AplicacaoAgricola({ item, contexto, alterar, produtoSelecionado = false }: { item: EntradaAgricola; contexto: ContextoInventario; alterar: (v: EntradaAgricola) => void; produtoSelecionado?: boolean }) {
  if (item.tipo === "FERTILIZANTE_MINERAL") {
    const mineral = item.mineral || {}, catalogo = contexto.catalogos.fertilizantes?.dados || [];
    const conhecida = encontrarComposicaoCatalogada(catalogo, item.produto);
    const manual = mineral.composicaoManual || { percentualN: "", percentualP2o5: "", percentualK2o: "", fonte: "" };
    return <div className="mt-application"><div className="mt-factor-heading"><h4>Composição do fertilizante</h4><AjudaContextual sobre="Composição do fertilizante"><span>O catálogo congelado prevalece quando o produto é reconhecido. Para outro produto, informe N, P₂O₅ e K₂O; zero é permitido. O grupo metodológico continua obrigatório e determina a volatilização.</span><span>Densidade é necessária para converter volume em massa. Para nitrato de potássio, escolha solução nitrogenada ou NK.</span></AjudaContextual></div><div className="mt-form-grid">
      {!produtoSelecionado && <EscolhaAgricola campo="produtoCatalogo" nome="Produto do catálogo" valor={conhecida?.nome || (item.produto ? "MANUAL" : "")} opcoes={{ ...Object.fromEntries(catalogo.map(c => [c.nome, rotuloFertilizante(c.nome)])), MANUAL: "Outro produto · composição manual" }} alterar={nome => alterar({ ...item, produto: nome === "MANUAL" ? "Produto manual" : nome })} />}
      <EscolhaAgricola campo="mineral.grupo" nome="Grupo do fertilizante" valor={mineral.grupo} opcoes={grupos} alterar={grupo => alterar({ ...item, mineral: { ...mineral, grupo } })} />
      {(item.quantidade.unidade === "L/ha" || !!mineral.densidadeKgM3) && <DecimalAgricola pendente recolherInstrucao positivo campo="mineral.densidadeKgM3" nome="Densidade do fertilizante (kg/m³)" valor={mineral.densidadeKgM3} alterar={densidadeKgM3 => alterar({ ...item, mineral: { ...mineral, densidadeKgM3 } })} />}
      {!conhecida && <>{([['percentualN', 'N (%)'], ['percentualP2o5', 'P₂O₅ (%)'], ['percentualK2o', 'K₂O (%)']] as const).map(([chave, nome]) => <DecimalAgricola pendente recolherInstrucao maximo={100} key={chave} campo={`mineral.composicaoManual.${chave}`} nome={nome} valor={manual[chave]} alterar={v => alterar({ ...item, mineral: { ...mineral, composicaoManual: { ...manual, [chave]: v } } })} />)}
        </>}
    </div>{conhecida && <details><summary>Composição do catálogo congelado</summary><p>Composição preservada nesta Revisão: N {(conhecida.fracaoNitrogenio * 100).toLocaleString("pt-BR")}% · P₂O₅ {(conhecida.fracaoP2o5 * 100).toLocaleString("pt-BR")}% · K₂O {(conhecida.fracaoK2o * 100).toLocaleString("pt-BR")}% · {conhecida.fonte}.</p></details>}
    {conhecida && !item.co2Fossil ? <details className="mt-co2-classification"><summary>Classificação de CO₂ fóssil · referência do catálogo</summary>
      <p>Ureia, UAN e UAS reconhecidos pelo catálogo já entram pelo registro desta aplicação. Para os demais produtos do catálogo, a classificação manual só é necessária se houver outra fonte de CO₂ fóssil a declarar.</p>
      <ClassificacaoCo2Fossil item={item} alterar={alterar} /></details> : <ClassificacaoCo2Fossil item={item} alterar={alterar} />}
    {mineral.composicaoManual && <details><summary>Composição guardada e origem</summary><p>N {manual.percentualN || "não informado"}% · P₂O₅ {manual.percentualP2o5 || "não informado"}% · K₂O {manual.percentualK2o || "não informado"}%.</p>{manual.fonte && <p>Registro histórico: {manual.fonte}</p>}</details>}</div>;
  }
  if (item.tipo === "FERTILIZANTE_ORGANICO") {
    const esterco = item.esterco || {};
    return <div className="mt-application"><div className="mt-factor-heading"><h4>Origem do esterco</h4><AjudaContextual sobre="Origem do esterco"><span>A densidade é obrigatória para esterco líquido e unidades de volume. Informe fator sazonal de 0 a 100%; datas não o determinam.</span><span>O TAN vem da referência AGRAMMON por grupo e tipo. N total é um dado independente e não é inferido do TAN.</span></AjudaContextual></div><div className="mt-form-grid">
      <EscolhaAgricola campo="esterco.grupoAnimal" nome="Grupo animal" valor={esterco.grupoAnimal} opcoes={nomesGruposAnimais} alterar={grupoAnimal => alterar({ ...item, esterco: { ...esterco, grupoAnimal, tipo: "" } })} />
      <EscolhaAgricola campo="esterco.tipo" nome="Tipo de esterco" valor={esterco.tipo} opcoes={tiposEsterco[esterco.grupoAnimal || ""] || {}} alterar={tipo => alterar({ ...item, esterco: { ...esterco, tipo } })} />
      {(item.quantidade.unidade === "L/ha" || item.quantidade.unidade === "m3/ha" || ["LIQUID_MANURE", "LOW_EXCREMENT_LIQUID_MANURE"].includes(esterco.tipo || "") || !!esterco.densidadeKgM3) && <DecimalAgricola pendente recolherInstrucao positivo campo="esterco.densidadeKgM3" nome="Densidade do esterco (kg/m³)" valor={esterco.densidadeKgM3} alterar={densidadeKgM3 => alterar({ ...item, esterco: { ...esterco, densidadeKgM3 } })} />}
      <DecimalAgricola pendente recolherInstrucao maximo={100} campo="esterco.fatorSazonalPercentual" nome="Fator sazonal (%)" valor={esterco.fatorSazonalPercentual} alterar={fatorSazonalPercentual => alterar({ ...item, esterco: { ...esterco, fatorSazonalPercentual } })} />
      <DecimalAgricola pendente recolherInstrucao maximo={100} campo="esterco.percentualN" nome="N total do esterco (%)" valor={esterco.percentualN} alterar={percentualN => alterar({ ...item, esterco: { ...esterco, percentualN } })} />
    </div>{esterco.fonte && <details><summary>Origem registrada do N total</summary><p>{esterco.fonte}</p></details>}</div>;

  }
  if (item.tipo === "VINHACA") {
    return <div className="mt-application"><VinhacaFatores vinhaca={item.vinhaca} alterar={vinhaca => alterar({ ...item, vinhaca })} /></div>;
  }
  if (item.tipo === "CORRETIVO") return <div className="mt-application"><ClassificacaoCo2Fossil item={item} alterar={alterar} /></div>;
  return null;
}

import { InputAgricola, SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { ResumoFracoesProducao } from "./ProducaoFatores";
import type { ContextoInventario } from "./trabalhoApi";
import { EditorParametros } from "./EditorParametros";
import type { EntradaAgricola, Medida, MetaisCiclo as MetaisCicloDocumento, TeoresMetais, UnidadeTeoresMetais, ContextoAmbientalCiclo } from "./ciclosApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";

const METAIS = [["cd", "Cd"], ["cu", "Cu"], ["pb", "Pb"], ["cr", "Cr"], ["hg", "Hg"], ["as", "As"]] as const;
const unidadesBase: UnidadeTeoresMetais[] = ["mg/kg produto", "mg/kg MS", "mg/L"];
const unidadesMineral: UnidadeTeoresMetais[] = [...unidadesBase, "mg/kg N", "mg/kg P2O5", "mg/kg K2O"];
const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });
const textoUnidade = (unidade: string) => unidade.replace("produto", "de produto").replace("P2O5", "P₂O₅").replace("K2O", "K₂O");

function AjudaTeor({ nome, material, fonte }: { nome: string; material: string; fonte?: string }) {
  return <div className="mt-factor-heading"><span>Teor de {nome}</span><AjudaContextual sobre={`teor de ${nome} ${material}`}>
    <span>Informe a concentração analisada deste elemento na base indicada. Não há referência automática de teores por nome do produto. Ausência ou “na” não equivale a zero; zero explícito é válido.</span>
    <span>Use vírgula ou ponto, sem separador de milhares, até seis casas decimais. Dados suficientes não certificam equivalência analítica entre materiais.</span>
    {fonte && <span>Registro histórico preservado: {fonte}</span>}
  </AjudaContextual></div>;
}

export function MetaisCiclo({ documento, contextoAmbiental, contextoReferencia, culturaCodigo, alterar }: {
  documento: { metais?: MetaisCicloDocumento; schemaVersao: number }; contextoAmbiental?: ContextoAmbientalCiclo; contextoReferencia?: ContextoInventario; culturaCodigo?: string; alterar: (proximo: MetaisCicloDocumento | undefined) => void;
}) {
  const metais = documento.metais ?? {}, teores = metais.teoresColheita;
  const erroAno = !metais.anoReferencia ? "Informe o ano de referência." : !/^[1-9][0-9]{3}$/.test(metais.anoReferencia) ? "Informe um ano válido com quatro dígitos." : !metais.baseAnualConfirmada ? "Confirme a base anual das aplicações e da colheita." : "";
  return <section className="mt-cycle-metais" aria-label="Metais pesados do Ciclo">
    <div className="mt-factor-heading"><h3>Metais pesados do Ciclo</h3><AjudaContextual sobre="análises de metais do Ciclo">
      <span>Registre o ano e os seis teores da colheita. A quantidade produzida e a matéria seca são reutilizadas da produção. Os teores fixos do solo vêm do método, sem regionalização pela Fazenda.</span>
      <span>As análises não têm catálogo universal. Informe os dados necessários mesmo com os fatores de produção e erosão no modo automático.</span>
    </AjudaContextual></div>
    <EditorParametros nome="Parâmetros de metais" recolherOrientacao parametros={[
      { id: "anoReferencia", rotulo: "Período anual", valor: metais.anoReferencia || "Ano não informado", fonte: metais.baseAnualConfirmada ? "Base anual confirmada" : "Base anual pendente", erro: erroAno,
        editor: <><div className="mt-factor-heading"><span>Base anual</span><AjudaContextual sobre="período anual dos metais"><span>Aplicações e colheita representam os totais do mesmo ano das datas do Ciclo. A confirmação não divide nem extrapola quantidades pelo número de dias.</span>{metais.fontePeriodo && <span>Registro histórico preservado: {metais.fontePeriodo}</span>}</AjudaContextual></div>
          <div className="mt-form-grid">
            <label>Ano de referência dos metais<InputAgricola data-requisito-campo="anoReferencia" inputMode="numeric" maxLength={4} pattern="[1-9][0-9]{3}" required value={metais.anoReferencia ?? ""} aria-invalid={!/^[1-9][0-9]{3}$/.test(metais.anoReferencia ?? "") || undefined} onChange={e => alterar({ ...metais, anoReferencia: e.target.value.replace(/\D/g, "").slice(0, 4) })} /></label>
            <label className="mt-check"><InputAgricola data-requisito-campo="baseAnualConfirmada" type="checkbox" checked={metais.baseAnualConfirmada === true} onChange={e => alterar({ ...metais, baseAnualConfirmada: e.target.checked })} />Confirmo que os totais informados representam o ano de referência</label>
          </div>{erroAno && <p role="status">{erroAno}</p>}</> },
      ...METAIS.map(([campo, nome]) => ({ id: `teoresColheita.valores.${campo}`, rotulo: `Teor de ${nome}`, valor: `${teores?.valores?.[campo]?.replace(".", ",") || "Não informado"} mg/kg MS`, fonte: "Análise da colheita · entrada necessária", erro: erroDecimal(teores?.valores?.[campo] ?? "", { pendente: true }),
        editor: <><AjudaTeor nome={nome} material="na colheita" fonte={teores?.fonte} /><CampoDecimal campo={`teoresColheita.valores.${campo}`} nome={`Teor de ${nome} (mg/kg MS)`} obrigatorio pendente recolherInstrucao mensagemAusente={`Informe o teor de ${nome}; ausência não equivale a zero.`} valor={teores?.valores?.[campo]}
          alterar={valor => { const valores = { ...(teores?.valores ?? {}) }; if (valor.trim()) valores[campo] = valor; else delete valores[campo]; alterar({ ...metais, teoresColheita: { ...teores, unidade: "mg/kg MS", valores } }); }} /></> })),
    ]} />
    <section className="mt-metais-base" aria-label="Base de matéria seca dos metais"><h4>Base de matéria seca</h4>
      {contextoAmbiental?.baseProducao === "MASSA_FRESCA" ? <ResumoFracoesProducao somenteMateriaSeca ambiente={contextoAmbiental} contexto={contextoReferencia} culturaCodigo={culturaCodigo} /> : <p role="status">Declare a massa fresca da produção em Produção e carbono.</p>}
    </section>
  </section>;
}

export function ResumoMetaisCiclo({ metais, contextoAmbiental }: { metais?: MetaisCicloDocumento; contextoAmbiental?: ContextoAmbientalCiclo }) {
  if (!metais) return <p>Metais pesados ainda não informados.</p>;
  const teores = metais.teoresColheita;
  return <section aria-label="Resumo dos metais pesados"><p>Ano de referência: {metais.anoReferencia || "pendente"} · {metais.baseAnualConfirmada ? "Base anual confirmada" : "Base anual pendente"}</p>
    {contextoAmbiental?.baseProducao === "MASSA_FRESCA" && <p>Matéria seca: reutilizada do contexto da produção fresca.</p>}
    <ul>{METAIS.map(([chave, nome]) => <li key={chave}>{nome}: {teores?.valores?.[chave]?.replace(".", ",") || "pendente"} mg/kg MS</li>)}</ul>
    {(metais.fontePeriodo || teores?.fonte) && <details><summary>Registros históricos das análises</summary>{metais.fontePeriodo && <p>Período: {metais.fontePeriodo}</p>}{teores?.fonte && <p>Colheita: {teores.fonte}</p>}</details>}
  </section>;
}

export function TeoresMetaisAplicacao({ item, alterar, escopo }: { item: EntradaAgricola; alterar: (item: EntradaAgricola) => void; escopo?: string }) {
  if (!["FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "CORRETIVO"].includes(item.tipo)) return null;
  const metais = item.metais;
  if (!metais) return <section className="mt-metais-entry" aria-label="Metais pesados da entrada"><BotaoAgricola data-requisito-campo="metais.teores" type="button" onClick={() => alterar({ ...item, metais: { teores: { unidade: "mg/kg produto", valores: {} } } })}>Informar teores de metais</BotaoAgricola></section>;
  const base = metais.teores?.unidade ?? "mg/kg produto";
  const material = `${item.produto || "esta entrada"}${escopo ? ` · ${escopo}` : ""}`;
  const densidadeExistente = item.mineral?.densidadeKgM3 || item.esterco?.densidadeKgM3;
  const precisaDensidade = (base === "mg/L") !== ["L", "L/ha", "m3", "m3/ha"].includes(item.quantidade.unidade);
  const valores = metais.teores?.valores ?? {};
  const alterarTeores = (teores: TeoresMetais) => alterar({ ...item, metais: { ...metais, teores } });
  return <section className="mt-metais-entry" aria-label="Teores de metais da entrada" data-requisito-campo="metais.teores" tabIndex={-1}>
    <div className="mt-factor-heading"><h4>Teores de metais desta entrada</h4><AjudaContextual sobre={`base analítica de ${material}`}><span>Selecione a base do laudo: produto fresco, matéria seca, volume ou nutriente. A dose original será convertida uma única vez. Matéria seca deste produto é distinta da matéria seca da colheita.</span><span>Densidade só é necessária na conversão entre massa e volume. Dados fora da base escolhida ficam guardados e não participam deste cálculo.</span></AjudaContextual></div>
    <div className="mt-form-grid">
      {METAIS.map(([campo, nome]) => <div key={campo}><AjudaTeor nome={nome} material={`em ${material}`} fonte={metais.teores?.fonte} />
        <CampoDecimal campo={`metais.teores.valores.${campo}`} nome={`Teor de ${nome} (${textoUnidade(base)})`} obrigatorio pendente recolherInstrucao mensagemAusente={`Informe o teor de ${nome}; ausência não equivale a zero.`} valor={valores[campo]}
          alterar={valor => { const novos = { ...valores }; if (valor.trim()) novos[campo] = valor; else delete novos[campo]; alterarTeores({ ...metais.teores, unidade: base, valores: novos }); }} /></div>)}
      <label>Unidade dos teores<SelectAgricola data-requisito-campo="metais.teores.unidade" value={base} onChange={e => alterarTeores({ ...metais.teores, unidade: e.target.value as UnidadeTeoresMetais, valores })}>{(item.tipo === "FERTILIZANTE_MINERAL" ? unidadesMineral : unidadesBase).map(opcao => <option key={opcao} value={opcao}>{textoUnidade(opcao)}</option>)}</SelectAgricola></label>
    </div>
    <div className="mt-form-grid">
      {base === "mg/kg MS" && <div className="mt-metais-measure"><div className="mt-factor-heading"><span>Matéria seca do produto</span><AjudaContextual sobre={`matéria seca de ${material}`}><span>Informe a fração maior que zero e até um, ou o percentual maior que zero e até cem. A fração da cultura não substitui esta análise do produto aplicado.</span>{metais.fonteMateriaSeca && <span>Registro histórico preservado: {metais.fonteMateriaSeca}</span>}</AjudaContextual></div>
        <CampoDecimal campo="metais.fracaoMateriaSeca" nome="Fração de matéria seca da entrada" obrigatorio pendente positivo recolherInstrucao valor={metais.fracaoMateriaSeca?.valor} escala={metais.fracaoMateriaSeca?.escala} maximo={metais.fracaoMateriaSeca?.unidade === "%" ? 100 : 1} alterar={valor => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais.fracaoMateriaSeca ?? medida("", "fracao")), valor } } })} />
        <label>Unidade da fração<SelectAgricola data-requisito-campo="metais.fracaoMateriaSeca.unidade" value={metais.fracaoMateriaSeca?.unidade === "%" ? "%" : "fracao"} onChange={e => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais.fracaoMateriaSeca ?? medida("", "fracao")), unidade: e.target.value } } })}><option value="fracao">fração</option><option value="%">%</option></SelectAgricola></label>
      </div>}
      {precisaDensidade && (densidadeExistente ? <div><p>Densidade reutilizada da aplicação: {densidadeExistente} kg/m³.</p>{!!metais.densidadeKgM3?.valor?.trim() && <><p role="alert">Retire a densidade duplicada da análise de metais; preserve a densidade original da aplicação.</p><BotaoAgricola type="button" onClick={() => { const proximo = { ...metais }; delete proximo.densidadeKgM3; alterar({ ...item, metais: proximo }); }}>Retirar densidade duplicada</BotaoAgricola></>}</div> : <div className="mt-metais-measure"><div className="mt-factor-heading"><span>Densidade do produto</span><AjudaContextual sobre={`densidade de ${material}`}><span>Informe kg/m³ maior que zero para converter a quantidade aplicada entre massa e volume. Não há densidade presumida pelo nome do produto.</span>{metais.fonteDensidade && <span>Registro histórico preservado: {metais.fonteDensidade}</span>}</AjudaContextual></div>
        <CampoDecimal campo="metais.densidadeKgM3" nome="Densidade usada pelos metais (kg/m³)" obrigatorio valor={metais.densidadeKgM3?.valor} escala={metais.densidadeKgM3?.escala} positivo pendente recolherInstrucao alterar={valor => alterar({ ...item, metais: { ...metais, densidadeKgM3: { ...(metais.densidadeKgM3 ?? medida("", "kg/m3")), valor } } })} /></div>)}
    </div>
    <BotaoAgricola type="button" onClick={() => { const proximo = { ...item }; delete proximo.metais; alterar(proximo); }}>Remover teores de metais</BotaoAgricola>
  </section>;
}

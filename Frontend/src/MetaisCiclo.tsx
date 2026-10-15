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
  return <AjudaContextual sobre={`teor de ${nome} ${material}`}><span>Informe o teor do laudo na unidade indicada. Não há teor automático. Digite zero somente quando confirmado; vazio ou “na” não equivale a zero.</span>{fonte && <span>Referência: {fonte}</span>}</AjudaContextual>;
}

export function MetaisCiclo({ documento, contextoAmbiental, contextoReferencia, culturaCodigo, alterar }: {
  documento: { metais?: MetaisCicloDocumento; schemaVersao: number }; contextoAmbiental?: ContextoAmbientalCiclo; contextoReferencia?: ContextoInventario; culturaCodigo?: string; alterar: (proximo: MetaisCicloDocumento | undefined) => void;
}) {
  const metais = documento.metais ?? {}, teores = metais.teoresColheita;
  const erroAno = !metais.anoReferencia ? "Informe o ano de referência." : !/^[1-9][0-9]{3}$/.test(metais.anoReferencia) ? "Informe um ano válido com quatro dígitos." : !metais.baseAnualConfirmada ? "Confirme a base anual das aplicações e da colheita." : "";
  return <section className="mt-cycle-metais" aria-label="Metais pesados do Ciclo">
    <div className="mt-factor-heading"><h3>Metais pesados do Ciclo</h3></div>
    <EditorParametros nome="Parâmetros de metais" recolherOrientacao parametros={[
      { id: "anoReferencia", rotulo: "Período anual", valor: metais.anoReferencia || "Ano não informado", fonte: metais.baseAnualConfirmada ? "Base anual confirmada" : "Base anual pendente", erro: erroAno,
        editor: <><div className="mt-factor-heading"><span>Base anual</span><AjudaContextual sobre="período anual dos metais"><span>Confirme que aplicações e colheita são os totais do ano informado. As quantidades não são ajustadas pelos dias do Ciclo.</span>{metais.fontePeriodo && <span>Referência: {metais.fontePeriodo}</span>}</AjudaContextual></div>
          <div className="mt-form-grid">
            <label>Ano de referência dos metais<InputAgricola data-requisito-campo="anoReferencia" inputMode="numeric" maxLength={4} pattern="[1-9][0-9]{3}" required value={metais.anoReferencia ?? ""} aria-invalid={!/^[1-9][0-9]{3}$/.test(metais.anoReferencia ?? "") || undefined} onChange={e => alterar({ ...metais, anoReferencia: e.target.value.replace(/\D/g, "").slice(0, 4) })} /></label>
            <label className="mt-check"><InputAgricola data-requisito-campo="baseAnualConfirmada" type="checkbox" checked={metais.baseAnualConfirmada === true} onChange={e => alterar({ ...metais, baseAnualConfirmada: e.target.checked })} />Confirmo que os totais informados representam o ano de referência</label>
          </div>{erroAno && <p role="status">{erroAno}</p>}</> },
      ...METAIS.map(([campo, nome]) => ({ id: `teoresColheita.valores.${campo}`, rotulo: `Teor de ${nome}`, valor: `${teores?.valores?.[campo]?.replace(".", ",") || "Não informado"} mg/kg MS`, fonte: "Análise da colheita · entrada necessária", erro: erroDecimal(teores?.valores?.[campo] ?? "", { pendente: true }),
        editor: <CampoDecimal campo={`teoresColheita.valores.${campo}`} nome={`Teor de ${nome} (mg/kg MS)`} ajuda={<AjudaTeor nome={nome} material="na colheita" fonte={teores?.fonte} />} obrigatorio pendente recolherInstrucao mensagemAusente={`Informe o teor de ${nome}; ausência não equivale a zero.`} valor={teores?.valores?.[campo]}
          alterar={valor => { const valores = { ...(teores?.valores ?? {}) }; if (valor.trim()) valores[campo] = valor; else delete valores[campo]; alterar({ ...metais, teoresColheita: { ...teores, unidade: "mg/kg MS", valores } }); }} /> })),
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
    <div className="mt-factor-heading"><h4>Teores de metais desta entrada</h4><AjudaContextual sobre={`base analítica de ${material}`}>Selecione a unidade usada no laudo. A densidade é necessária para converter massa e volume. Matéria seca do produto e da colheita são dados distintos.</AjudaContextual></div>
    <div className="mt-form-grid">
      {METAIS.map(([campo, nome]) => <CampoDecimal key={campo} campo={`metais.teores.valores.${campo}`} nome={`Teor de ${nome} (${textoUnidade(base)})`} ajuda={<AjudaTeor nome={nome} material={`em ${material}`} fonte={metais.teores?.fonte} />} obrigatorio pendente recolherInstrucao mensagemAusente={`Informe o teor de ${nome}; ausência não equivale a zero.`} valor={valores[campo]}
          alterar={valor => { const novos = { ...valores }; if (valor.trim()) novos[campo] = valor; else delete novos[campo]; alterarTeores({ ...metais.teores, unidade: base, valores: novos }); }} />)}
      <label>Unidade dos teores<SelectAgricola data-requisito-campo="metais.teores.unidade" value={base} onChange={e => alterarTeores({ ...metais.teores, unidade: e.target.value as UnidadeTeoresMetais, valores })}>{(item.tipo === "FERTILIZANTE_MINERAL" ? unidadesMineral : unidadesBase).map(opcao => <option key={opcao} value={opcao}>{textoUnidade(opcao)}</option>)}</SelectAgricola></label>
    </div>
    <div className="mt-form-grid">
      {base === "mg/kg MS" && <div className="mt-metais-measure">
        <CampoDecimal campo="metais.fracaoMateriaSeca" nome="Fração de matéria seca da entrada" ajuda={<AjudaContextual sobre={`matéria seca de ${material}`}><span>Informe a matéria seca do produto aplicado: maior que 0 e até 1, ou até 100%. A fração da cultura não substitui esta análise.</span>{metais.fonteMateriaSeca && <span>Referência: {metais.fonteMateriaSeca}</span>}</AjudaContextual>} obrigatorio pendente positivo recolherInstrucao valor={metais.fracaoMateriaSeca?.valor} escala={metais.fracaoMateriaSeca?.escala} maximo={metais.fracaoMateriaSeca?.unidade === "%" ? 100 : 1} alterar={valor => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais.fracaoMateriaSeca ?? medida("", "fracao")), valor } } })} />
        <label>Unidade da fração<SelectAgricola data-requisito-campo="metais.fracaoMateriaSeca.unidade" value={metais.fracaoMateriaSeca?.unidade === "%" ? "%" : "fracao"} onChange={e => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais.fracaoMateriaSeca ?? medida("", "fracao")), unidade: e.target.value } } })}><option value="fracao">fração</option><option value="%">%</option></SelectAgricola></label>
      </div>}
      {precisaDensidade && (densidadeExistente ? <div><p>Densidade reutilizada da aplicação: {densidadeExistente} kg/m³.</p>{!!metais.densidadeKgM3?.valor?.trim() && <><p role="alert">Retire a densidade duplicada da análise de metais; preserve a densidade original da aplicação.</p><BotaoAgricola type="button" onClick={() => { const proximo = { ...metais }; delete proximo.densidadeKgM3; alterar({ ...item, metais: proximo }); }}>Retirar densidade duplicada</BotaoAgricola></>}</div> : <div className="mt-metais-measure">
        <CampoDecimal campo="metais.densidadeKgM3" nome="Densidade usada pelos metais (kg/m³)" ajuda={<AjudaContextual sobre={`densidade de ${material}`}><span>Informe a densidade do produto em kg/m³, maior que zero, para converter massa e volume.</span>{metais.fonteDensidade && <span>Referência: {metais.fonteDensidade}</span>}</AjudaContextual>} obrigatorio valor={metais.densidadeKgM3?.valor} escala={metais.densidadeKgM3?.escala} positivo pendente recolherInstrucao alterar={valor => alterar({ ...item, metais: { ...metais, densidadeKgM3: { ...(metais.densidadeKgM3 ?? medida("", "kg/m3")), valor } } })} /></div>)}
    </div>
    <BotaoAgricola type="button" onClick={() => { const proximo = { ...item }; delete proximo.metais; alterar(proximo); }}>Remover teores de metais</BotaoAgricola>
  </section>;
}

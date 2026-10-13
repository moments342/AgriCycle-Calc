import { ResumoFracoesProducao } from "./ProducaoFatores";
import type { ContextoInventario } from "./trabalhoApi";
import { EditorParametros, erroMedidaParametro } from "./EditorParametros";
import type { EntradaAgricola, Medida, MetaisCiclo as MetaisCicloDocumento, MetaisValores, TeoresMetais, UnidadeTeoresMetais } from "./ciclosApi";
import type { ContextoAmbientalCiclo } from "./ciclosApi";
import { CampoDecimal } from "./CampoDecimal";

const METAIS = [
  ["cd", "Cd"], ["cu", "Cu"], ["pb", "Pb"], ["cr", "Cr"], ["hg", "Hg"], ["as", "As"],
] as const;
type Metal = typeof METAIS[number][0];
const unidadesBase: UnidadeTeoresMetais[] = ["mg/kg produto", "mg/kg MS", "mg/L"];
const unidadesMineral: UnidadeTeoresMetais[] = [...unidadesBase, "mg/kg N", "mg/kg P2O5", "mg/kg K2O"];
const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });

function temValor(valor?: string) { return !!valor?.trim(); }
function temValores(valores?: MetaisValores) { return METAIS.some(([chave]) => temValor(valores?.[chave])); }
function textoUnidade(unidade: string) { return unidade.replace("produto", "de produto").replace("P2O5", "P₂O₅").replace("K2O", "K₂O"); }
function unidadesParaEntrada(tipo: EntradaAgricola["tipo"]): UnidadeTeoresMetais[] {
  return tipo === "FERTILIZANTE_MINERAL" ? unidadesMineral : unidadesBase;
}

export function MetaisCiclo({ documento, contextoAmbiental, contextoReferencia, culturaCodigo, alterar }: {
  documento: { metais?: MetaisCicloDocumento; schemaVersao: number }; contextoAmbiental?: ContextoAmbientalCiclo; contextoReferencia?: ContextoInventario; culturaCodigo?: string; alterar: (proximo: MetaisCicloDocumento | undefined) => void;
}) {
  const metais = documento.metais ?? {};
  const teores = metais.teoresColheita;
  const ativo = documento.metais !== undefined;
  const baseFresca = contextoAmbiental?.baseProducao === "MASSA_FRESCA";
  function atualizar(proximo: MetaisCicloDocumento) { alterar(proximo); }
  function alterarTeoresColheita(proximo: TeoresMetais | undefined) { atualizar({ ...metais, teoresColheita: proximo }); }
  return <section className="mt-cycle-metais" aria-label="Metais pesados do Ciclo">
    <h3>Metais pesados do Ciclo</h3>
    <p>Registre o período anual e os teores de colheita. A quantidade produzida e a matéria seca vêm do Ciclo e do contexto ambiental já preenchidos.</p>
    <p>Cd, Cu, Pb, Cr, Hg e As precisam de teores e fonte explícitos. Vazio e “na” não são zero. Os teores fixos do solo são parâmetros herdados do modelo, sem regionalização pela Fazenda; dados suficientes não certificam equivalência analítica entre as fontes.</p>
    <EditorParametros nome="Parâmetros de metais" parametros={[
      { id: "anoReferencia", rotulo: "Período anual", valor: metais.anoReferencia || "Ano não informado", fonte: `${metais.baseAnualConfirmada ? "Base anual confirmada" : "Base anual não confirmada"} · ${metais.fontePeriodo || "Fonte não informada"}`,
        erro: metais.anoReferencia && !metais.fontePeriodo?.trim() ? "Informe a fonte do período anual." : "", editor: <>    <div className="mt-form-grid">
      <label>Ano de referência dos metais<input data-requisito-campo="anoReferencia" inputMode="numeric" maxLength={4} pattern="[0-9]{4}" value={metais.anoReferencia ?? ""} onChange={event => atualizar({ ...metais, anoReferencia: event.target.value.replace(/\D/g, "").slice(0, 4) })} /></label>
      <label className="mt-check"><input data-requisito-campo="baseAnualConfirmada" type="checkbox" checked={metais.baseAnualConfirmada === true} onChange={event => atualizar({ ...metais, baseAnualConfirmada: event.target.checked })} />Confirmo que os totais informados representam o ano de referência</label>
      <label>Fonte do período anual<input data-requisito-campo="fontePeriodo" maxLength={400} required={!!metais.anoReferencia} value={metais.fontePeriodo ?? ""} onChange={event => atualizar({ ...metais, fontePeriodo: event.target.value })} /></label>
    </div>
</> },
      ...METAIS.map(([campo, nome]) => ({ id: `teoresColheita.valores.${campo}`, rotulo: `Teor de ${nome}`, valor: `${teores?.valores?.[campo]?.replace(".", ",") || "Não informado"} mg/kg MS`, fonte: teores?.fonte || "Fonte comum dos seis elementos não informada",
        erro: erroMedidaParametro(teores?.valores?.[campo] === undefined ? undefined : medida(teores.valores[campo]!, "mg/kg MS"), "", false) || (teores?.valores?.[campo] && !teores.fonte?.trim() ? "Informe a fonte comum dos teores." : ""),
        editor: <><CampoDecimal campo={`teoresColheita.valores.${campo}`} nome={`Teor de ${nome} (mg/kg MS)`} obrigatorio={ativo} valor={teores?.valores?.[campo]}
          alterar={valor => { const valores = { ...(teores?.valores ?? {}) }; if (valor.trim()) valores[campo] = valor; else delete valores[campo]; alterarTeoresColheita({ unidade: "mg/kg MS", fonte: teores?.fonte ?? "", valores }); }} />
          <label>Fonte dos teores de metais da colheita<input data-requisito-campo="teoresColheita.fonte" maxLength={1200} required={ativo || temValores(teores?.valores)} value={teores?.fonte ?? ""}
            onChange={event => alterarTeoresColheita({ unidade: "mg/kg MS", fonte: event.target.value, valores: teores?.valores ?? {} })} /></label>
          <small>Esta fonte é compartilhada pelos seis elementos. Zero informado permanece zero.</small></>,
      })),
      { id: "teoresColheita.fonte", rotulo: "Fonte dos teores da colheita", valor: teores?.fonte || "Fonte não informada", fonte: "Fonte comum dos seis elementos",
        editor: <label>Fonte dos teores de metais da colheita<input data-requisito-campo="teoresColheita.fonte" maxLength={1200} value={teores?.fonte ?? ""}
          onChange={event => alterarTeoresColheita({ unidade: "mg/kg MS", fonte: event.target.value, valores: teores?.valores ?? {} })} /></label> },
    ]} />
    <section className="mt-metais-base" aria-label="Base de matéria seca dos metais">
      <h4>Base de matéria seca</h4>
      {baseFresca ? <ResumoFracoesProducao somenteMateriaSeca ambiente={contextoAmbiental} contexto={contextoReferencia} culturaCodigo={culturaCodigo} /> : <p>Declare a massa fresca da produção em Produção e carbono. A produção original será reutilizada; não a informe novamente.</p>}
    </section>

  </section>;
}

export function ResumoMetaisCiclo({ metais, contextoAmbiental }: { metais?: MetaisCicloDocumento; contextoAmbiental?: ContextoAmbientalCiclo }) {
  if (!metais) return <p>Metais pesados ainda não informados.</p>;
  const teores = metais.teoresColheita;
  const itens = METAIS.filter(([chave]) => temValor(teores?.valores?.[chave])).map(([chave, nome]) => `${nome}: ${teores?.valores?.[chave]} mg/kg MS`);
  return <section aria-label="Resumo dos metais pesados"><p>Ano de referência: {metais.anoReferencia || "pendente"} · {metais.baseAnualConfirmada ? "Base anual confirmada" : "Base anual pendente"} · {metais.fontePeriodo || "Fonte pendente"}</p>
    {contextoAmbiental?.baseProducao === "MASSA_FRESCA" && <p>Matéria seca: reutilizada do contexto da produção fresca.</p>}
    {itens.length ? <ul>{itens.map(item => <li key={item}>{item} · {teores?.fonte || "Fonte pendente"}</li>)}</ul> : <p>Teores de colheita pendentes.</p>}
  </section>;
}

export function TeoresMetaisAplicacao({ item, alterar }: { item: EntradaAgricola; alterar: (item: EntradaAgricola) => void }) {
  if (!(item.tipo === "FERTILIZANTE_MINERAL" || item.tipo === "FERTILIZANTE_ORGANICO" || item.tipo === "CORRETIVO")) return null;
  const metais = item.metais;
  if (!metais) return <section className="mt-metais-entry" aria-label="Metais pesados da entrada"><button data-requisito-campo="metais.teores" type="button" onClick={() => alterar({ ...item, metais: { teores: { unidade: "mg/kg produto", fonte: "", valores: {} } } })}>Informar teores de metais</button></section>;
  const densidadeExistente = item.mineral?.densidadeKgM3 || item.esterco?.densidadeKgM3;
  const densidade = metais.densidadeKgM3;
  return <section className="mt-metais-entry" aria-label="Teores de metais da entrada" data-requisito-campo="metais.teores" tabIndex={-1}>
    <h4>Teores de metais desta entrada</h4>
    <TeoresMetaisCampos teores={metais.teores} unidades={unidadesParaEntrada(item.tipo)} rotuloFonte="Fonte dos teores de metais" onChange={teores => alterar({ ...item, metais: { ...metais, teores } })} obrigarValores />
    <div className="mt-form-grid">
      <div className="mt-metais-measure"><CampoDecimal campo="metais.fracaoMateriaSeca" nome="Fração de matéria seca da entrada" obrigatorio={metais.teores?.unidade === "mg/kg MS"}
        valor={metais.fracaoMateriaSeca?.valor} escala={metais.fracaoMateriaSeca?.escala} pendente={!!metais.fracaoMateriaSeca} maximo={metais.fracaoMateriaSeca?.unidade === "%" ? 100 : 1}
        alterar={valor => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais.fracaoMateriaSeca ?? medida("", "fracao")), valor } } })} />
        <label>Unidade da fração<select data-requisito-campo="metais.fracaoMateriaSeca.unidade" value={metais.fracaoMateriaSeca?.unidade === "%" ? "%" : "fracao"} onChange={event => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais.fracaoMateriaSeca ?? medida("", "fracao")), unidade: event.target.value } } })}><option value="fracao">fração</option><option value="%">%</option></select></label>
        <label>Fonte da fração de matéria seca<input data-requisito-campo="metais.fonteMateriaSeca" maxLength={400} required={!!metais.fracaoMateriaSeca?.valor || (metais.teores?.unidade === "mg/kg MS")} value={metais.fonteMateriaSeca ?? ""} onChange={event => alterar({ ...item, metais: { ...metais, fonteMateriaSeca: event.target.value } })} /></label>
      </div>
      {metais.teores?.unidade === "mg/L" && unidadeVolume(item.quantidade.unidade)
        ? <p>Teores em mg/L usam diretamente o volume original da entrada; densidade não é necessária.</p>
        : densidadeExistente && !densidade ? <p>Densidade reutilizada da aplicação: {densidadeExistente} kg/m³.</p> : <div className="mt-metais-measure"><CampoDecimal campo="metais.densidadeKgM3" nome="Densidade usada pelos metais (kg/m³)" valor={densidade?.valor} escala={densidade?.escala} positivo pendente={!!densidade}
          alterar={valor => alterar({ ...item, metais: { ...metais, densidadeKgM3: { ...(densidade ?? medida("", "kg/m3")), valor } } })} />
          <label>Fonte da densidade<input data-requisito-campo="metais.fonteDensidade" maxLength={400} required={!!densidade?.valor} value={metais.fonteDensidade ?? ""} onChange={event => alterar({ ...item, metais: { ...metais, fonteDensidade: event.target.value } })} /></label></div>}
    </div>
    <button type="button" onClick={() => { const proximo = { ...item }; delete proximo.metais; alterar(proximo); }}>Remover teores de metais</button>
  </section>;
}

function TeoresMetaisCampos({ teores, onChange, unidadeFixa, unidades = unidadesBase, rotuloFonte, obrigarValores = false }: { teores?: TeoresMetais; onChange: (teores: TeoresMetais | undefined) => void; unidadeFixa?: TeoresMetais["unidade"]; unidades?: UnidadeTeoresMetais[]; rotuloFonte: string; obrigarValores?: boolean }) {
  const unidade = unidadeFixa ?? teores?.unidade ?? "mg/kg produto";
  const valores = teores?.valores ?? {};
  function alterarValor(campo: Metal, valor: string) {
    const novos = { ...valores };
    if (valor.trim()) novos[campo] = valor.replace(",", "."); else delete novos[campo];
    onChange({ unidade, fonte: teores?.fonte ?? "", valores: novos });
  }
  return <>
    <div className="mt-form-grid">
      {METAIS.map(([campo, nome]) => <CampoDecimal key={campo} campo={`metais.teores.valores.${campo}`} nome={`Teor de ${nome} (${textoUnidade(unidade)})`} obrigatorio={obrigarValores} valor={valores[campo]} alterar={valor => alterarValor(campo, valor)} />)}
      {!unidadeFixa && <label>Unidade dos teores<select data-requisito-campo="metais.teores.unidade" value={unidade} onChange={event => onChange({ unidade: event.target.value as TeoresMetais["unidade"], fonte: teores?.fonte ?? "", valores })}>{unidades.map(opcao => <option key={opcao} value={opcao}>{textoUnidade(opcao)}</option>)}</select></label>}
      <label>{rotuloFonte}<input data-requisito-campo="metais.teores.fonte" maxLength={1200} required={obrigarValores || temValores(valores)} value={teores?.fonte ?? ""} onChange={event => onChange({ unidade, fonte: event.target.value, valores })} /></label>
    </div>
    <small>Os seis elementos têm fonte própria comum registrada aqui; zero informado continua sendo um valor válido.</small>
  </>;
}

function unidadeVolume(unidade: string) {
  const normalizada = unidade.toLocaleLowerCase();
  return normalizada === "l/ha" || normalizada === "l" || normalizada === "m3/ha" || normalizada === "m³/ha" || normalizada === "m3" || normalizada === "m³";
}

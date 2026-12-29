import { textoReferencia } from "./textoReferencia";
import { useId, useState } from "react";
import { Dialogo } from "./Organizacao";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { InputAgricola, SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { ResumoFracoesProducao } from "./ProducaoFatores";
import type { ContextoInventario } from "./trabalhoApi";
import { EditorParametros } from "./EditorParametros";
import type { EntradaAgricola, Medida, MetaisCiclo as MetaisCicloDocumento, TeoresMetais, UnidadeTeoresMetais, ContextoAmbientalCiclo } from "./ciclosApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { SeletorUnidade } from "./SeletorUnidade";
import { AjudaContextual } from "./AjudaContextual";
import { formatarAnoMetais, periodoMetais, rotuloPeriodoMetais } from "./periodoMetais";
import { referenciasMetais, referenciaMetaisProduto, teoresDaReferencia, usaTeoresManuais } from "./metaisReferencia";

const METAIS = [["cd", "Cd"], ["cu", "Cu"], ["pb", "Pb"], ["cr", "Cr"], ["hg", "Hg"], ["as", "As"]] as const;
const unidadesBase: UnidadeTeoresMetais[] = ["mg/kg produto", "mg/kg MS", "mg/L"];
const unidadesMineral: UnidadeTeoresMetais[] = [...unidadesBase, "mg/kg N", "mg/kg P2O5", "mg/kg K2O"];
const nomesMetais: Record<string, string> = { Cd: "cádmio", Cu: "cobre", Pb: "chumbo", Cr: "cromo", Hg: "mercúrio", As: "arsênio" };
const ajudasUnidades: Record<UnidadeTeoresMetais, string> = {
  "mg/kg produto": "A unidade mg/kg de produto indica miligramas do elemento por quilograma do insumo aplicado.",
  "mg/kg MS": "MS significa matéria seca: mg/kg MS indica miligramas do elemento por quilograma de material sem água.",
  "mg/L": "A unidade mg/L indica miligramas do elemento por litro do produto.",
  "mg/kg N": "A unidade mg/kg N indica miligramas do elemento por quilograma de nitrogênio do fertilizante.",
  "mg/kg P2O5": "A unidade mg/kg P₂O₅ indica miligramas do elemento por quilograma de fósforo expresso como P₂O₅ no fertilizante.",
  "mg/kg K2O": "A unidade mg/kg K₂O indica miligramas do elemento por quilograma de potássio expresso como K₂O no fertilizante.",
};
const teorColheita = (valor?: string) => valor?.trim() ? `${formatarDecimal(valor)} mg/kg MS` : "Não informado";
const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });
const textoUnidade = (unidade: string) => unidade.replace("produto", "de produto").replace("P2O5", "P₂O₅").replace("K2O", "K₂O");

function AjudaTeor({ nome, material, fonte, unidade = "mg/kg MS" }: { nome: string; material: string; fonte?: string; unidade?: UnidadeTeoresMetais }) {
  return <AjudaContextual sobre={`teor de ${nome} ${material}`}><span>O teor de {nomesMetais[nome] ?? nome} ({nome}) é a concentração desse elemento no material analisado. {ajudasUnidades[unidade]} Ao informar manualmente, use o valor do laudo. Digite zero somente quando confirmado; vazio ou “na” não equivale a zero.</span>{fonte && <span>Referência: {textoReferencia(fonte)}</span>}</AjudaContextual>;
}

export function MetaisCiclo({ documento, contextoAmbiental, contextoReferencia, culturaCodigo, alterar }: {
  documento: { metais?: MetaisCicloDocumento; schemaVersao: number; dataInicial?: string; dataFinal?: string }; contextoAmbiental?: ContextoAmbientalCiclo; contextoReferencia?: ContextoInventario; culturaCodigo?: string; alterar: (proximo: MetaisCicloDocumento | undefined) => void;
}) {
  const metais = documento.metais ?? {}, teores = metais.teoresColheita;
  const id = useId();
  const { sugestao, erro } = periodoMetais(documento.dataInicial, documento.dataFinal, metais.anoReferencia);
  const alterarAno = (anoReferencia: string) => alterar({ ...metais, anoReferencia, baseAnualConfirmada: false });
  const erroAno = erro || (metais.baseAnualConfirmada ? "" : "Confirme a base anual deste Ciclo.");
  return <section className="mt-cycle-metais" aria-label="Metais pesados do Ciclo">
    <div className="mt-factor-heading"><h3>Metais pesados do Ciclo</h3></div>
    <EditorParametros nome="Parâmetros de metais" recolherOrientacao parametros={[
      { id: "anoReferencia", rotulo: "Período anual", valor: metais.anoReferencia || "Ano não informado", fonte: erroAno ? "Base anual pendente" : "Base anual confirmada", erro: erroAno,
        editor: <><div className="mt-factor-heading"><span>Base anual</span><AjudaContextual sobre="período anual dos metais"><span>Se o Ciclo atravessa a virada do ano, use os dois anos da safra. Uma safrinha que começa e termina no mesmo ano também pode fazer parte dessa safra. O cálculo não ajusta as quantidades aos dias do Ciclo.</span>{metais.fontePeriodo && <span>Referência: {textoReferencia(metais.fontePeriodo)}</span>}</AjudaContextual></div>
          <div className="mt-form-grid">
            <label>Ano de referência dos metais<InputAgricola data-requisito-campo="anoReferencia" inputMode="numeric" maxLength={9} pattern="[1-9][0-9]{3}(/[1-9][0-9]{3})?" required value={metais.anoReferencia ?? ""} aria-invalid={!!erro || undefined} aria-describedby={id + "-formato " + id + "-estado"} onChange={e => alterarAno(formatarAnoMetais(e.target.value))} /></label>
            <small id={id + "-formato"}>Digite 4 dígitos para o ano civil (AAAA) ou 8 para a safra (AAAA/AAAA). A barra aparece automaticamente.</small>
            {sugestao && erro && <BotaoAgricola type="button" className="mt-text" onClick={() => alterarAno(sugestao)}>Usar {sugestao.includes("/") ? "safra" : "ano"} {sugestao}</BotaoAgricola>}
            <p id={id + "-escopo"}>Informe apenas as aplicações, a colheita e a parcela de erosão deste Ciclo. Se houver outra cultura na mesma área, não repita os totais dela.</p>
            <label className="mt-check"><InputAgricola data-requisito-campo="baseAnualConfirmada" type="checkbox" disabled={!!erro} checked={!erro && metais.baseAnualConfirmada === true} aria-describedby={id + "-escopo"} onChange={e => alterar({ ...metais, baseAnualConfirmada: e.target.checked })} />Confirmo que os totais informados representam o ano de referência</label>
          </div><p id={id + "-estado"} role="status">{erroAno}</p></> },
      ...METAIS.map(([campo, nome]) => ({ id: `teoresColheita.valores.${campo}`, rotulo: `Teor de ${nome}`, valor: teorColheita(teores?.valores?.[campo]), fonte: "Análise da colheita", erro: erroDecimal(teores?.valores?.[campo] ?? "", { pendente: true }),
        editor: <CampoDecimal campo={`teoresColheita.valores.${campo}`} nome={`Teor de ${nome} (mg/kg MS)`} ajuda={<AjudaTeor nome={nome} material="na colheita" fonte={teores?.fonte} />} obrigatorio pendente recolherInstrucao mensagemAusente={`Informe o teor de ${nome}; ausência não equivale a zero.`} valor={teores?.valores?.[campo]}
          alterar={valor => { const valores = { ...(teores?.valores ?? {}) }; if (valor.trim()) valores[campo] = valor; else delete valores[campo]; alterar({ ...metais, teoresColheita: { ...teores, unidade: "mg/kg MS", valores } }); }} /> })),
    ]} />
    <section className="mt-metais-base" aria-label="Base de matéria seca dos metais"><h4>Base de matéria seca</h4>
      <ResumoFracoesProducao somenteMateriaSeca ambiente={contextoAmbiental} contexto={contextoReferencia} culturaCodigo={culturaCodigo} />
    </section>
  </section>;
}

export function ResumoMetaisCiclo({ metais }: { metais?: MetaisCicloDocumento; contextoAmbiental?: ContextoAmbientalCiclo }) {
  if (!metais) return <p>Metais pesados ainda não informados.</p>;
  const teores = metais.teoresColheita;
  return <section aria-label="Resumo dos metais pesados"><p>{rotuloPeriodoMetais(metais.anoReferencia)} · {metais.baseAnualConfirmada ? "Base anual confirmada" : "Base anual pendente"}</p>
    <p>O cálculo usa a fração de matéria seca indicada em Produção e carbono.</p>
    <ul>{METAIS.map(([chave, nome]) => <li key={chave}>{nome}: {teorColheita(teores?.valores?.[chave])}</li>)}</ul>
    {(metais.fontePeriodo || teores?.fonte) && <details><summary>Registros históricos das análises</summary>{metais.fontePeriodo && <p>Período: {textoReferencia(metais.fontePeriodo)}</p>}{teores?.fonte && <p>Colheita: {textoReferencia(teores.fonte)}</p>}</details>}
  </section>;
}

export function TeoresMetaisAplicacao({ item, alterar, escopo }: { item: EntradaAgricola; alterar: (item: EntradaAgricola) => void; escopo?: string }) {
  const [novaBase, setNovaBase] = useState<UnidadeTeoresMetais | null>(null);
  if (!["FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "CORRETIVO"].includes(item.tipo)) return null;
  const metais = item.metais;
  const manual = usaTeoresManuais(item);
  const referencia = referenciaMetaisProduto(item), teoresReferencia = teoresDaReferencia(referencia);
  const referenciaAutomatica = referenciaMetaisProduto({ ...item, metais: { ...metais, produtoReferencia: undefined } });
  const teoresEfetivos = manual ? metais?.teores : teoresReferencia;
  const base = teoresEfetivos?.unidade ?? "mg/kg produto";
  const material = `${item.produto || "esta entrada"}${escopo ? ` · ${escopo}` : ""}`;
  const densidadeExistente = item.mineral?.densidadeKgM3 || item.esterco?.densidadeKgM3;
  const precisaDensidade = (base === "mg/L") !== ["L", "L/ha", "m3", "m3/ha"].includes(item.quantidade.unidade);
  const valores = teoresEfetivos?.valores ?? {};
  const ausentes = METAIS.filter(([campo]) => valores[campo] === undefined);
  const usarManual = () => alterar({ ...item, metais: { ...metais, usarReferencia: false,
    teores: metais?.teores ?? { ...teoresReferencia, unidade: base, valores: { ...valores }, fonte: referencia ? "Valores de referência editados manualmente" : undefined } } });
  const alterarTeores = (teores: TeoresMetais) => alterar({ ...item, metais: { ...metais, teores } });
  function trocarBase(unidade: UnidadeTeoresMetais) {
    alterarTeores({ ...metais?.teores, unidade, valores });
    setNovaBase(null);
  }
  return <section className="mt-metais-entry" aria-label="Teores de metais da entrada" data-requisito-campo="metais.teores" tabIndex={-1}>
    <div className="mt-factor-heading"><h4>Teores de metais desta entrada</h4><AjudaContextual sobre={`base analítica de ${material}`}>A base analítica indica a que quantidade de material o teor do laudo se refere: produto, matéria seca (MS), volume ou nutriente. Selecione a mesma unidade da análise. A densidade permite converter massa e volume quando necessário. A matéria seca do insumo aplicado e a da colheita são dados distintos.</AjudaContextual></div>
    <div className="mt-metais-mode">
      <p><strong>{manual ? "Teores informados manualmente" : referencia ? "Usando a referência do produto" : "Selecione a referência do produto"}</strong></p>
      <BotaoAgricola onClick={manual ? () => alterar({ ...item, metais: { ...metais, usarReferencia: true } }) : usarManual}>{manual ? "Usar teores de referência" : "Informar teores manualmente"}</BotaoAgricola>
    </div>
    {!manual && <>
      <label>Produto de referência dos metais<SelectAgricola data-requisito-campo="metais.produtoReferencia" value={metais?.produtoReferencia ?? ""} onChange={e => alterar({ ...item, metais: { ...metais, produtoReferencia: e.target.value || undefined } })}>
        <option value="">{referenciaAutomatica ? `Automático: ${referenciaAutomatica.rotulo}` : "Detectar pelo produto"}</option>
        {referenciasMetais.filter(p => p.tipoEntrada === item.tipo).map(p => <option key={p.id} value={p.id}>{p.rotulo}</option>)}
      </SelectAgricola></label>
      {referencia ? <><p className="mt-metais-source">Unidade dos teores: {textoUnidade(base)}</p>
        <dl className="mt-metais-reference">{METAIS.map(([campo, nome]) => <div key={campo}><dt>{nome}</dt><dd>{valores[campo] == null ? "Sem referência" : formatarDecimal(valores[campo])}</dd></div>)}</dl>
        {ausentes.length > 0 && <p role="status">Sem referência para {ausentes.map(([, nome]) => nome).join(", ")}. Informe esses teores manualmente para concluir o cálculo de metais. {metais?.teores ? "Ao voltar ao modo manual, você recupera os valores que já informou." : "Os teores disponíveis serão preenchidos como ponto de partida."}</p>}</>
        : <p role="status">Não há referência identificada para este produto. Selecione o produto correspondente na lista ou informe os teores manualmente.</p>}
    </>}
    {manual && <div className="mt-form-grid">
      {METAIS.map(([campo, nome]) => <CampoDecimal key={campo} campo={`metais.teores.valores.${campo}`} nome={`Teor de ${nome} (${textoUnidade(base)})`} ajuda={<AjudaTeor nome={nome} material={`em ${material}`} fonte={metais?.teores?.fonte} unidade={base} />} obrigatorio pendente recolherInstrucao mensagemAusente={`Informe o teor de ${nome}; ausência não equivale a zero.`} valor={valores[campo]}
          alterar={valor => { const novos = { ...valores }; if (valor.trim()) novos[campo] = valor; else delete novos[campo]; alterarTeores({ ...metais?.teores, unidade: base, valores: novos }); }} />)}
      <label>Unidade dos teores<SelectAgricola data-requisito-campo="metais.teores.unidade" value={base} onChange={e => {
        const unidade = e.target.value as UnidadeTeoresMetais;
        if (unidade === base) return;
        if (Object.values(valores).some(Boolean)) setNovaBase(unidade);
        else trocarBase(unidade);
      }}>{(item.tipo === "FERTILIZANTE_MINERAL" ? unidadesMineral : unidadesBase).map(opcao => <option key={opcao} value={opcao}>{textoUnidade(opcao)}</option>)}</SelectAgricola></label>
      {novaBase && <Dialogo titulo="Trocar unidade dos teores" ocupado={false} onFechar={() => setNovaBase(null)}>
        <p>A mudança de {textoUnidade(base)} para {textoUnidade(novaBase)} mantém todos os números digitados, sem conversão. Confira se os teores correspondem à nova base do laudo.</p>
        <div className="mt-actions">
          <button type="button" onClick={() => setNovaBase(null)}>Cancelar</button>
          <button type="button" onClick={() => trocarBase(novaBase)}>Manter teores em {textoUnidade(novaBase)}</button>
        </div>
      </Dialogo>}
    </div>}
    <div className="mt-form-grid">
      {base === "mg/kg MS" && <div className="mt-metais-measure">
        <CampoDecimal campo="metais.fracaoMateriaSeca" nome="Fração de matéria seca da entrada" ajuda={<AjudaContextual sobre={`matéria seca de ${material}`}><span>É a parte da massa do produto aplicado que permanece após retirar a água. Informe um valor maior que 0 e até 1, ou até 100% na unidade percentual: 0,4 equivale a 40% de matéria seca. A fração da cultura não substitui esta análise.</span>{metais?.fonteMateriaSeca && <span>Referência: {textoReferencia(metais.fonteMateriaSeca)}</span>}</AjudaContextual>} obrigatorio pendente positivo recolherInstrucao valor={metais?.fracaoMateriaSeca?.valor} escala={metais?.fracaoMateriaSeca?.escala} maximo={metais?.fracaoMateriaSeca?.unidade === "%" ? 100 : 1} alterar={valor => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca: { ...(metais?.fracaoMateriaSeca ?? medida("", "fracao")), valor } } })} />
        <SeletorUnidade rotulo="Unidade da fração" campo="metais.fracaoMateriaSeca.unidade" medida={metais?.fracaoMateriaSeca ?? medida("", "fracao")}
          onChange={fracaoMateriaSeca => alterar({ ...item, metais: { ...metais, fracaoMateriaSeca } })} />
      </div>}
      {precisaDensidade && (densidadeExistente ? <div><p>Densidade reutilizada da aplicação: {formatarDecimal(densidadeExistente)} kg/m³.</p>{!!metais?.densidadeKgM3?.valor?.trim() && <><p role="alert">Retire a densidade duplicada da análise de metais; preserve a densidade original da aplicação.</p><BotaoAgricola type="button" onClick={() => { const proximo = { ...metais }; delete proximo.densidadeKgM3; alterar({ ...item, metais: proximo }); }}>Retirar densidade duplicada</BotaoAgricola></>}</div> : <div className="mt-metais-measure">
        <CampoDecimal campo="metais.densidadeKgM3" nome="Densidade usada pelos metais (kg/m³)" ajuda={<AjudaContextual sobre={`densidade de ${material}`}><span>É a massa de um metro cúbico do produto aplicado, em kg/m³. Esse dado, maior que zero, permite relacionar a dose aplicada ao teor de metais quando um está em massa e o outro em volume.</span>{metais?.fonteDensidade && <span>Referência: {textoReferencia(metais.fonteDensidade)}</span>}</AjudaContextual>} obrigatorio valor={metais?.densidadeKgM3?.valor} escala={metais?.densidadeKgM3?.escala} positivo pendente recolherInstrucao alterar={valor => alterar({ ...item, metais: { ...metais, densidadeKgM3: { ...(metais?.densidadeKgM3 ?? medida("", "kg/m3")), valor } } })} /></div>)}
    </div>
  </section>;
}

export function ResumoTeoresMetaisAplicacao({ item }: { item: EntradaAgricola }) {
  if (!["FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "CORRETIVO"].includes(item.tipo)) return null;
  const manual = usaTeoresManuais(item), referencia = referenciaMetaisProduto(item);
  const teores = manual ? item.metais?.teores : teoresDaReferencia(referencia);
  const pendentes = METAIS.filter(([campo]) => erroDecimal(teores?.valores?.[campo] ?? "", { pendente: true })).length;
  return <p>Metais: {manual ? "teores manuais" : referencia ? `referência de ${referencia.rotulo}` : "referência não identificada"}
    {teores && <> · {textoUnidade(teores.unidade)} · {pendentes === 1 ? "1 teor pendente" : pendentes ? `${pendentes} teores pendentes` : "teores completos"}</>}
    {manual && teores?.fonte ? ` · registro histórico: ${textoReferencia(teores.fonte)}` : ""}</p>;
}

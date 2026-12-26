import { useEffect, useRef } from "react";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { type Ciclo, type RequisitoCalculo, type DestinoRequisito } from "./ciclosApi";
import type { ConsultaRequisitosCalculo } from "./useRequisitosCalculo";
import type { ContextoInventario } from "./trabalhoApi";
import { grupos, nomesGruposAnimais, tiposEsterco } from "./AplicacoesAgricolas";
import { tiposResiduoQueima } from "./QueimaCiclo";
import { motivoNaoAplicavel, rotuloProdutoEntrada } from "./rotulosCatalogos";
import { AjudaContextual } from "./AjudaContextual";
import "./calculosDoCiclo.css";

const pendente = (r: RequisitoCalculo) => ["AUSENTE", "INVALIDO", "FORNECEDOR_PENDENTE"].includes(r.situacao);
export function rotuloRequisito(r: RequisitoCalculo, ciclo: Ciclo) {
  if (r.codigo === "VALIDADE_AGRICOLA") return "Dados agrícolas";
  if (r.codigo === "PRODUCAO") return ciclo.documento.safra ? "Produtividade do Talhão" : "Produção total colhida";
  return r.rotulo;
}
const origens: Record<string, string> = { MANUAL: "Informado", DECLARADA: "Declarado", DERIVADA: "Derivado dos dados salvos", CATALOGO_CONGELADO: "Catálogo preservado",
  CONTEXTO_REVISAO: "Contexto da Revisão", AJUSTE_BLOCO: "Ajuste da etapa", AJUSTE_TALHAO: "Ajuste do Talhão", AJUSTE_REVISAO: "Ajuste da Revisão",
  DADO_NECESSARIO_BLOCO: "Dado necessário da etapa", DADO_NECESSARIO_TALHAO: "Dado necessário do Talhão", DADO_NECESSARIO_REVISAO: "Dado necessário da Revisão",
  AJUSTE_CICLO: "Ajuste do Ciclo", AJUSTE_APLICACAO: "Ajuste da aplicação", DADO_NECESSARIO: "Dado necessário",
  DADO_TALHAO: "Dado necessário do Talhão", DADO_REVISAO: "Dado necessário da Revisão", NAO_SELECIONADO: "Sem ajuste selecionado",
  REGIONAL_CONGELADO: "Referência regional preservada", PADRAO_MODELO: "Padrão previsto pelo método", REFERENCIA_MODELO: "Referência do método", REGRA_SISTEMA: "Regra do sistema" };
const origensInformadas = new Set(["MANUAL", "DECLARADA", "AJUSTE_BLOCO", "AJUSTE_TALHAO", "AJUSTE_REVISAO", "AJUSTE_CICLO", "AJUSTE_APLICACAO",
  "DADO_NECESSARIO_BLOCO", "DADO_NECESSARIO_TALHAO", "DADO_NECESSARIO_REVISAO", "DADO_NECESSARIO", "DADO_TALHAO", "DADO_REVISAO"]);
const rotuloOrigem = (tipo: string) => origens[tipo] || "Origem registrada";
export const resultados: Record<string, string> = { NAO_CALCULADO: "ainda não calculado", ATUAL: "calculado e atual", PENDENTE: "pendente de cálculo",
  COM_ERRO: "a última tentativa teve erro", DESATUALIZADO: "desatualizado", NAO_APLICAVEL: "não aplicável na avaliação registrada", BLOQUEADO: "aguarda dependência" };
const valoresOrigem: Record<string, string> = { ...grupos, ...nomesGruposAnimais, ...Object.assign({}, ...Object.values(tiposEsterco)), ...tiposResiduoQueima,
  MASSA_FRESCA: "Massa fresca", SELECT: "Sem solo orgânico selecionado", GRASSLAND: "Pastagem", PEATLANDS_MANAGED_FOR_EXTRACTION: "Turfeira manejada para extração",
  PADRAO_BR: "Padrão brasileiro", MANUAL: "Informado manualmente", CONSOLIDADA: "Consolidada no Ciclo", DISTRIBUIDA: "Distribuída nos Talhões",
  UREIA: "Ureia", UAN: "UAN", UAS: "UAS", CALCARIO_NAO_DOLOMITICO: "Calcário não dolomítico", CALCARIO_DOLOMITICO: "Calcário dolomítico",
  AUSENTE: "Não informado", INFORMADO: "Informado", NAO_OCORREU: "Não ocorreu",
  NAO_FONTE_CO2_FOSSIL: "Não é fonte de CO₂ fóssil",
  COOL: "Frio", TEMPERATE: "Temperado", WARM: "Quente" };
const camposCategoricos = new Set(["ETAPA_CO2", "RECORTE_CO2", "APLICACAO_CO2", "BASE_PRODUCAO_METAIS", "CLASSIFICACAO_CO2", "BASE_PRODUCAO", "GRUPO_MINERAL", "GRUPO_ANIMAL", "TIPO_ESTERCO", "TIPO_SOLO_ORGANICO", "TIPO_RESIDUO_QUEIMADO", "ORIGEM_N_VINHACA", "CLIMA", "COMPATIBILIDADE_ESCOPO", "CATEGORIA_N_TOTAL"]);
function fonteLegivel(fonte: string) {
  const regionais: Record<string, string> = { precipitationFactor: "precipitação", clayContent: "argila", corg: "carbono orgânico do solo" };
  if (fonte.startsWith("REGIONAL_FATOR_CONGELADO:")) return `Referência regional preservada de ${regionais[fonte.split(":")[1]] || "solo e clima"}`;
  if (fonte.startsWith("CATALOGO_CONGELADO:")) return `Catálogo preservado: ${fonte.slice("CATALOGO_CONGELADO:".length)}`;
  if (fonte.startsWith("PADRAO_MODELO:")) return `Padrão do método: ${fonte.slice("PADRAO_MODELO:".length)}`;
  return fonte === "DOCUMENTO_SCHEMA6" ? "Declaração de queima do Ciclo" : fonte;
}

/** Só lê depois do recibo do autosave; não coordena nem inicia salvamentos. */
export function CalculosDoCiclo({ ciclo, consulta, confirmado, contexto, aberto, somenteLeitura, onDestino, onFechar }: {
  ciclo: Ciclo; consulta: ConsultaRequisitosCalculo; confirmado: boolean; contexto: ContextoInventario; aberto: boolean; somenteLeitura: boolean;
  onDestino: (destino: DestinoRequisito) => Promise<void>; onFechar: () => void;
}) {
  const { dados, erro, carregando, atualizar } = consulta;
  const titulo = useRef<HTMLHeadingElement>(null);
  useEffect(() => { if (aberto) titulo.current?.focus(); }, [aberto]);

  if (!aberto) return null;
  const atual = confirmado && dados?.cicloId === ciclo.id && dados.cicloVersao === ciclo.versao;
  const nomes = Object.fromEntries((dados?.calculos ?? []).map(c => [c.motor, c.nome]));
  const podeNavegar = !somenteLeitura && !dados?.somenteLeitura;
  function conferir(r: RequisitoCalculo) {
    if (r.destino.secao.startsWith("CALCULOS:")) {
      const alvo = document.querySelector<HTMLElement>(`[data-calculo="${CSS.escape(r.destino.secao.slice(9))}"] h3`);
      alvo?.focus(); alvo?.scrollIntoView({ block: "start" });
    } else void onDestino(r.destino);
  }
  function requisito(r: RequisitoCalculo) {
    const etapa = ciclo.documento.etapas.find(e => e.id === r.destino.etapaId);
    const entrada = etapa && [...etapa.entradas, ...(etapa.recortes?.flatMap(p => p.entradas) ?? [])].find(e => e.id === r.destino.entradaId);
    const talhao = contexto.talhoes.find(t => t.id === r.destino.talhaoId);
    const valor = r.codigo === "PRODUTO" && entrada ? rotuloProdutoEntrada(entrada)
      : r.codigo === "RESULTADO_DERIVADO" ? resultados[r.origem.valor] || r.origem.valor
      : r.codigo === "CONFIRMACAO_REGIONAL" ? r.origem.valor === "true" ? "Confirmado" : "Não confirmado"
      : r.codigo === "BASE_ANUAL_METAIS" ? r.origem.valor === "true" ? "Confirmada" : "Não confirmada"
      : camposCategoricos.has(r.codigo) ? valoresOrigem[r.origem.valor] || r.origem.valor : r.origem.valor;
    const acao = r.codigo === "RESULTADO_DERIVADO" ? (r.destino.secao.startsWith("CALCULOS:") ? "Conferir cálculo de origem" : "Corrigir dados de origem")
      : r.codigo === "VALIDADE_AGRICOLA" ? "Corrigir" : pendente(r) ? "Preencher" : "Conferir referência";
    const produtividade = ciclo.documento.safra?.produtividade;
    const producao = r.codigo === "PRODUCAO";
    const rotulo = rotuloRequisito(r, ciclo);
    const unidade = producao && produtividade ? produtividade.unidade : r.unidade;
    const valorExibido = r.codigo === "ANO_METAIS" || r.codigo === "PRODUTO" || r.codigo.startsWith("FONTE_") ? valor : formatarDecimal(producao && produtividade ? produtividade.valor : valor);
    const fonte = fonteLegivel(r.origem.fonte);
    const externo = r.codigo.startsWith("PEST_") || r.codigo.startsWith("RESIDUO_");
    const local = [etapa?.nome, talhao?.nome, entrada && rotuloProdutoEntrada(entrada)].filter(v => v && v !== valorExibido);
    const motivo = !externo || pendente(r) ? r.motivo : "";
    const condicao = r.condicao !== motivo ? r.condicao : "";
    const finalidade = ![motivo, condicao].includes(r.finalidade) ? r.finalidade : "";
    const mostrarValor = !pendente(r) && !!valorExibido;
    const origem = rotuloOrigem(r.origem.tipo);
    const referencia = fonte && ![origem, valorExibido].includes(fonte) ? fonte : "";
    const referenciaVisivel = mostrarValor && !externo && r.destino.secao !== "QUEIMA";
    return <li key={r.id} data-requisito-id={r.id}>
      <div><div className="mt-factor-heading"><strong>{rotulo}{unidade ? ` (${unidade})` : ""}</strong></div>
        {!!local.length && <p className="mt-requirement-location">{local.join(" · ")}</p>}
        {motivo && <p>{motivo}</p>}{!externo && condicao && <p>Condição: {condicao}</p>}
        {mostrarValor && <p>{origem}: <b>{valorExibido}</b>{referenciaVisivel && referencia && ` · ${referencia}`}</p>}
        <details><summary>Finalidade e referência</summary>{finalidade && <p>{finalidade}</p>}{externo && condicao && <p>Condição: {condicao}</p>}<p>Base: {r.baseTerritorial} · Período: {r.baseTemporal.toLocaleLowerCase("pt-BR")}.</p>
          {!mostrarValor ? <p>Origem: {origem}{referencia && ` · ${referencia}`}.</p> : !referenciaVisivel && referencia && <p>Referência: {referencia}</p>}
          {!!r.consumidores.length && <p>Usado em {r.consumidores.map(c => nomes[c] || c).join(", ")}.</p>}</details>
      </div>
      {podeNavegar && r.situacao !== "DISPENSADO" && <button className="mt-text" onClick={() => conferir(r)}
        aria-label={`${acao} ${r.codigo === "VALIDADE_AGRICOLA" ? "dados agrícolas" : rotulo}`}>{acao}</button>}
    </li>;
  }
  return <section className="mt-calculation-guidance" aria-label="Cálculos deste Ciclo">
    <header><div><div className="mt-factor-heading"><h2 ref={titulo} tabIndex={-1}>Cálculos deste Ciclo</h2></div></div><button className="mt-text" onClick={onFechar}>Fechar consulta</button></header>
    {!confirmado && <p role="status">Avaliação pendente: há alterações sem confirmação. Aguarde o salvamento ou resolva o conflito do rascunho.</p>}
    {confirmado && carregando && <p role="status">Consultando os dados salvos…</p>}
    {confirmado && erro && <div role="alert"><p>{erro}</p><button onClick={atualizar}>Atualizar consulta</button></div>}
    {atual && <>{dados.somenteLeitura && <p>Somente leitura. {dados.aviso}</p>}
      {dados.calculos.filter(c => c.cobertura === "DISPONIVEL").map(calculo => <article key={calculo.motor} data-calculo={calculo.motor} aria-label={calculo.nome}>
        <div className="mt-factor-heading"><h3 tabIndex={-1}>{calculo.nome}</h3>{calculo.motor === "PESTICIDAS_PESTLCI" && <AjudaContextual sobre="orientação PestLCI">O PestLCI estima a distribuição de uma substância do defensivo entre o ar, o solo e outros destinos. Informe os resultados externos em kg de substância por hectare. Os valores iniciais de Solo do campo e Fora do campo têm prioridade, inclusive quando são zero. Use os dois valores do mesmo par, sem combinar valores iniciais e secundários. Alterar dose ou produto não recalcula esses resultados.</AjudaContextual>}</div>
        {!["BIOMASSA_QUEIMADA", "PESTICIDAS_PESTLCI"].includes(calculo.motor) && calculo.finalidade && <p>{calculo.finalidade}</p>}
        <p><strong>{calculo.aplicabilidade === "NAO_APLICAVEL" ? motivoNaoAplicavel(calculo.motor, calculo.motivo) : calculo.situacaoDados !== "SUFICIENTES" ? "Requisitos pendentes para este cálculo" : calculo.requisitos.some(r => r.situacao === "FORNECEDOR_SEM_ESCOPO") ? "Dados informados. Falta um resultado de origem para esta área." : "Requisitos de dados atendidos nesta consulta."}</strong></p>
        {calculo.aplicabilidade !== "NAO_APLICAVEL" && calculo.situacaoDados === "SUFICIENTES" && <p>Dados suficientes não garantem um resultado. Confira a situação abaixo{podeNavegar ? "; ao concluir o Ciclo, o sistema tentará executar os cálculos aplicáveis." : "."}</p>}
        <p>Resultado: {resultados[calculo.situacaoResultado] || "consulte a prévia"}.</p>
        {calculo.aplicabilidade !== "NAO_APLICAVEL" && <>
          {["BIOMASSA_QUEIMADA", "PESTICIDAS_PESTLCI"].includes(calculo.motor) ? <details><summary>Detalhes do cálculo</summary><p>{calculo.finalidade}</p><p>{calculo.motivo}</p></details> : calculo.motivo && calculo.motivo !== calculo.finalidade && <p>{calculo.motivo}</p>}
          {!!calculo.consumidores.length && <p>O resultado de {calculo.nome} alimenta {calculo.consumidores.map(c => nomes[c] || c).join(" e ")} na conclusão.</p>}
        </>}
        <ul className="mt-requirement-list">{calculo.requisitos.filter(r => pendente(r) && r.codigo !== "RESULTADO_DERIVADO").map(requisito)}</ul>
        {calculo.requisitos.some(r => r.codigo === "RESULTADO_DERIVADO") && <section aria-label={`Dependências de ${calculo.nome}`}>
          <h4>Resultados necessários de outros cálculos</h4><ul className="mt-requirement-list">{calculo.requisitos.filter(r => r.codigo === "RESULTADO_DERIVADO").map(requisito)}</ul>
        </section>}
        {calculo.requisitos.some(r => !pendente(r) && r.codigo !== "RESULTADO_DERIVADO") && <details className="mt-requirements-available"><summary>Dados disponíveis e condições ({calculo.requisitos.filter(r => !pendente(r) && r.codigo !== "RESULTADO_DERIVADO").length})</summary>
          {([['MANUAL', 'Dados informados'], ['REFERENCIA', 'Referências preservadas'], ['DERIVADA', 'Dados derivados']] as const).map(([grupo, nome]) => {
            const itens = calculo.requisitos.filter(r => !pendente(r) && r.codigo !== "RESULTADO_DERIVADO"
              && (grupo === "MANUAL" ? origensInformadas.has(r.origem.tipo) : grupo === "DERIVADA" ? r.origem.tipo === "DERIVADA" : !origensInformadas.has(r.origem.tipo) && r.origem.tipo !== "DERIVADA"));
            return itens.length ? <section key={grupo}><h4>{nome}</h4><ul className="mt-requirement-list">{itens.map(requisito)}</ul></section> : null;
          })}</details>}
      </article>)}
      {!!dados.declaracoes.length && <section aria-label="Orientação das declarações de resíduos" className="mt-declaration-guidance">
        <h3>Declarações de resíduos sólidos</h3>
        {dados.declaracoes.map(d => <article key={d.tipo} data-declaracao={d.tipo} aria-label={d.nome}>
          <div className="mt-factor-heading"><h4>{d.nome}</h4></div><details><summary>Detalhes das declarações</summary><p>{d.motivo}</p></details>
          {d.cobertura === "DISPONIVEL" && <>
            <p><strong>{d.situacaoDados === "SUFICIENTES" ? "Requisitos das declarações atendidos nesta consulta." : "Requisitos pendentes nas declarações"}</strong></p>
            <p>Forma de projeção: {d.formaProjecao === "DIRETA_DECLARADA" ? "quantidades aplicadas ao solo são declaradas diretamente; demais destinos ficam separados" : "sem projeção ambiental; nenhuma contribuição zero é criada"}.</p>
            <ul className="mt-requirement-list">{d.requisitos.filter(pendente).map(requisito)}</ul>
            <details className="mt-requirements-available"><summary>Dados declarados e condições ({d.requisitos.filter(r => !pendente(r)).length})</summary>
              <ul className="mt-requirement-list">{d.requisitos.filter(r => !pendente(r)).map(requisito)}</ul>
            </details>
          </>}
        </article>)}
      </section>}
      {dados.calculos.some(c => c.cobertura !== "DISPONIVEL") ? <details className="mt-other-calculations" open={dados.calculos.every(c => c.cobertura !== "DISPONIVEL")}><summary>Demais cálculos e cobertura da orientação</summary>
        {dados.calculos.some(c => c.cobertura === "NAO_DISPONIVEL") && <p>A orientação detalhada dos demais cálculos ainda não está disponível. Ao concluir o Ciclo, o sistema verifica os dados e tenta executar os cálculos aplicáveis. Confira na prévia os resultados e as pendências encontrados.</p>}
        <dl>{dados.calculos.filter(c => c.cobertura !== "DISPONIVEL").map(c => <div key={c.motor}><dt>{c.nome}</dt><dd>{c.cobertura !== "NAO_DISPONIVEL" && c.motivo} Resultado: {resultados[c.situacaoResultado] || "consulte a prévia"}.</dd></div>)}</dl>
      </details> : !!dados.calculos.length && <p>{dados.calculos.length === 1 ? "O cálculo tem" : `Os ${dados.calculos.length} cálculos têm`} orientação para o documento salvo.</p>}
      <p className="mt-guidance-footnote">A consulta não calcula emissões. A conclusão confere novamente os dados e preserva as verificações de cada cálculo.</p>
    </>}
  </section>;
}

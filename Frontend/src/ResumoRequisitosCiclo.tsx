import type { Ciclo, DestinoRequisito, RequisitoCalculo } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import type { ConsultaRequisitosCalculo } from "./useRequisitosCalculo";
import { resultados, rotuloRequisito } from "./CalculosDoCiclo";
import { rotuloProdutoEntrada } from "./rotulosCatalogos";
import { AjudaContextual } from "./AjudaContextual";
import { correcoesPorCampo, precisaAtencao } from "./pendenciasCiclo";

export function ResumoRequisitosCiclo({ ciclo, contexto, consulta, confirmado, somenteLeitura, onDestino, onConsulta }: {
  ciclo: Ciclo; contexto: ContextoInventario; consulta: ConsultaRequisitosCalculo; confirmado: boolean; somenteLeitura: boolean;
  onDestino: (destino: DestinoRequisito) => void; onConsulta: () => void;
}) {
  const { dados, erro, carregando, atualizar } = consulta;
  const atual = confirmado && dados?.cicloId === ciclo.id && dados.cicloVersao === ciclo.versao;
  const orientados = atual ? dados.calculos.filter(c => c.cobertura === "DISPONIVEL") : [];
  const semOrientacao = atual ? dados.calculos.filter(c => c.cobertura !== "DISPONIVEL") : [];
  const podeEditar = !somenteLeitura && !dados?.somenteLeitura;
  const compartilhados = podeEditar ? correcoesPorCampo(orientados).filter(item => item.calculos.length > 1) : [];
  function local(r: RequisitoCalculo) {
    const etapa = ciclo.documento.etapas.find(e => e.id === r.destino.etapaId);
    const entrada = etapa && [...etapa.entradas, ...(etapa.recortes?.flatMap(p => p.entradas) ?? [])].find(e => e.id === r.destino.entradaId);
    return [etapa?.nome, contexto.talhoes.find(t => t.id === r.destino.talhaoId)?.nome, entrada && rotuloProdutoEntrada(entrada)].filter(Boolean).join(" · ");
  }
  return <section className="mt-requirements-summary" aria-label="Requisitos conhecidos dos cálculos">
    <div className="mt-factor-heading"><h3 tabIndex={-1}>Requisitos conhecidos dos cálculos</h3><AjudaContextual sobre="requisitos conhecidos dos cálculos">O resumo indica os dados necessários para cada cálculo. Ao salvar um Ciclo com dados válidos, o sistema atualiza os cálculos automaticamente. Confira a situação de cada cálculo, pois alguns resultados ainda podem ficar pendentes ou apresentar erro.</AjudaContextual></div>
    {!confirmado && <p role="status">Aguarde o salvamento das alterações para consultar os requisitos atualizados. Se houver falha ou conflito, resolva o aviso de salvamento.</p>}
    {confirmado && carregando && <p role="status">Consultando requisitos do documento salvo…</p>}
    {confirmado && erro && <div role="alert"><p>Não foi possível conferir os requisitos dos cálculos. {erro}</p><button onClick={atualizar}>Tentar consultar requisitos novamente</button></div>}
    {atual && <>
      <p className="mt-requirements-document">Documento considerado: Ciclo {ciclo.numero} · {ciclo.documento.nome || "Sem nome"} · versão salva {dados.cicloVersao}. Referências da Revisão na versão {dados.revisaoVersao}.</p>
      {dados.somenteLeitura && <p>{dados.aviso}</p>}
      {compartilhados.length > 0 && <details className="mt-shared-pending">
        <summary>Dados pendentes que afetam mais de um cálculo ({compartilhados.length})</summary>
        <ul className="mt-validation-list">{compartilhados.map(({ requisito, calculos }) => {
          const rotulo = [rotuloRequisito(requisito, ciclo), local(requisito)].filter(Boolean).join(" · ");
          return <li key={requisito.id}><div><strong>{rotulo}</strong><p>{calculos.join(" · ")}</p></div>
            <button aria-label={`Corrigir ${rotulo} para ${calculos.length} cálculos`} onClick={() => onDestino(requisito.destino)}>Corrigir</button></li>;
        })}</ul>
      </details>}
      <ul className="mt-requirements-calculations">{orientados.map(c => {
        const faltantes = c.requisitos.filter(precisaAtencao);
        const semEscopo = c.requisitos.some(r => r.situacao === "FORNECEDOR_SEM_ESCOPO");
        return <li key={c.motor} data-resumo-calculo={c.motor} tabIndex={-1}>
          <h4>{c.nome}</h4>
          <p><strong>Dados:</strong> {c.aplicabilidade === "NAO_APLICAVEL" ? "não aplicável ao documento salvo." : c.situacaoDados === "SUFICIENTES" ? "requisitos de dados atendidos." : "requisitos pendentes."} <strong>Resultado:</strong> {resultados[c.situacaoResultado] || "situação indisponível"}.</p>
          {semEscopo && <p>Falta um resultado de origem para esta área. O cálculo exige esse resultado e não presume valor zero.</p>}
          {!!faltantes.length && <details><summary>Pendências de {c.nome} ({faltantes.length})</summary>
            <ul className="mt-requirement-list">{faltantes.map(r => {
              const acao = r.destino.secao.startsWith("CALCULOS:") ? "Conferir cálculo de origem" : r.codigo === "RESULTADO_DERIVADO" ? "Corrigir dados de origem" : "Preencher dado";
              const rotulo = rotuloRequisito(r, ciclo);
              const localizacao = local(r);
              return <li key={r.id} data-requisito-id={r.id}>
              <div><strong>{rotulo}</strong>{localizacao && <p className="mt-requirement-location">{localizacao}</p>}<p>{r.motivo}</p></div>
              {podeEditar && <button onClick={() => r.destino.secao.startsWith("CALCULOS:") ? onConsulta() : onDestino(r.destino)}
                aria-label={`${acao}: ${rotulo} para ${c.nome}`}>{acao}</button>}
            </li>;
            })}</ul>
          </details>}
        </li>;
      })}</ul>
      {!!semOrientacao.length && <div className="mt-requirements-coverage"><h4>Cálculos sem orientação disponível neste documento</h4>
        <p>Consulte a situação registrada de cada cálculo para saber se há resultados disponíveis.</p>
        <details><summary>Situação dos resultados sem orientação</summary><ul>{semOrientacao.map(c => <li key={c.motor}>{c.nome}: {resultados[c.situacaoResultado] || "situação indisponível"}.</li>)}</ul></details>
      </div>}
      <button onClick={onConsulta}>Ver requisitos e referências dos cálculos</button>
    </>}
    {podeEditar && <p>Confira os resultados e as pendências na prévia antes de finalizar o Inventário.</p>}
  </section>;
}

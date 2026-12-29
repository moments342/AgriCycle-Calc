import { textoReferencia } from "./textoReferencia";
import { BotaoAgricola } from "./ControlesAgricolas";
import { formatarDuasCasas as decimal } from "./formatacaoTrabalho";
import { useState } from "react";
import { DecimalAgricola, EscolhaAgricola } from "./AplicacoesAgricolas";
import { Dialogo } from "./Organizacao";
import { AjudaContextual } from "./AjudaContextual";
import type { Declaracao, DocumentoAgricola, Medida, ModoFonte, OcorrenciaQueima, QueimaAgricola } from "./ciclosApi";
import type { Inventario } from "./trabalhoApi";

export const tiposResiduoQueima: Record<string, string> = {
  WHEAT_RESIDUES: "Resíduos de trigo", MAIZE_RESIDUES: "Resíduos de milho", RICE_RESIDUES: "Resíduos de arroz",
  SUGARCANE: "Cana-de-açúcar", OTHER_CROPS: "Outras culturas",
};
export const categoriasQueima: Record<string, string> = {
  AGRICULTURAL_RESIDUES: "Resíduos agrícolas", BIOFUEL_BURNING: "Queima de biocombustível",
  EXTRA_TROPICAL_FOREST: "Floresta extratropical", SAVANNA_AND_GRASSLAND: "Savana e pastagem", TROPICAL_FOREST: "Floresta tropical",
};
const declaracoes: Record<Declaracao, string> = { AUSENTE: "Ainda não informado", INFORMADO: "Informado", NAO_OCORREU: "Não ocorreu" };
const novaOcorrencia = (): OcorrenciaQueima => ({ id: crypto.randomUUID(), declaracao: "AUSENTE" });
const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });

function CamposOcorrencia({ ocorrencia, alterar }: { ocorrencia: OcorrenciaQueima; alterar: (proximo: OcorrenciaQueima) => void }) {
  const informada = ocorrencia.declaracao === "INFORMADO";
  const temDados = !!(ocorrencia.areaQueimadaHa || ocorrencia.massaCombustivelKgHa || ocorrencia.tipoResiduo || ocorrencia.categoriaFatorEmissao);
  return <div className="mt-form-grid" data-entrada-id={ocorrencia.id}>
    <EscolhaAgricola campo="declaracao" nome="Situação da queima" valor={ocorrencia.declaracao} opcoes={declaracoes}
      alterar={declaracao => { if (declaracao) alterar({ ...ocorrencia, declaracao: declaracao as Declaracao }); }} />
    {(informada || temDados) && <>
      <DecimalAgricola campo="areaQueimadaHa" nome="Área efetivamente queimada (ha)" recolherInstrucao obrigatorio={informada} pendente={informada} positivo={informada} mensagemAusente="Informe a área atingida. Se não houve queima, selecione “Não ocorreu”." valor={ocorrencia.areaQueimadaHa?.valor} escala={ocorrencia.areaQueimadaHa?.escala}
        ajuda={<AjudaContextual sobre="área efetivamente queimada">É a superfície em que houve queima de biomassa, em hectares, e pode ser menor que a área cultivada. Informe um valor maior que zero que caiba na área do Ciclo ou do Talhão correspondente. Quando não houve queima, selecione Não ocorreu.</AjudaContextual>}
        alterar={valor => alterar({ ...ocorrencia, areaQueimadaHa: { ...(ocorrencia.areaQueimadaHa ?? medida("", "ha")), valor } })} />
      <DecimalAgricola campo="massaCombustivelKgHa" nome="Massa seca disponível (kg/ha)" recolherInstrucao obrigatorio={informada} pendente={informada} positivo={informada} mensagemAusente="Informe a massa seca disponível antes da queima." valor={ocorrencia.massaCombustivelKgHa?.valor} escala={ocorrencia.massaCombustivelKgHa?.escala}
        ajuda={<AjudaContextual sobre="massa seca disponível">É a quantidade de biomassa sem água disponível como combustível em cada hectare antes da queima. Informe em kg de matéria seca por hectare, com valor maior que zero. Por exemplo, 2.000 kg/ha em 3 ha representam 6.000 kg de massa seca disponível no total.</AjudaContextual>}
        alterar={valor => alterar({ ...ocorrencia, massaCombustivelKgHa: { ...(ocorrencia.massaCombustivelKgHa ?? medida("", "kg/ha")), valor } })} />
      <EscolhaAgricola campo="tipoResiduo" nome="Tipo de resíduo queimado" valor={ocorrencia.tipoResiduo} opcoes={tiposResiduoQueima}
        alterar={tipoResiduo => alterar({ ...ocorrencia, tipoResiduo: tipoResiduo || undefined })} />
      <EscolhaAgricola campo="categoriaFatorEmissao" nome="Categoria dos fatores de emissão" valor={ocorrencia.categoriaFatorEmissao} opcoes={categoriasQueima}
        ajuda={<AjudaContextual sobre="fatores de referência da queima">O tipo identifica a biomassa queimada, como palha de milho ou cana. A categoria seleciona o conjunto de fatores que relaciona a massa queimada às emissões de cada substância. Escolha as opções correspondentes à ocorrência. Os fatores são automáticos e podem ser consultados no resultado.</AjudaContextual>}
        alterar={categoriaFatorEmissao => alterar({ ...ocorrencia, categoriaFatorEmissao: categoriaFatorEmissao || undefined })} />
    </>}
    {ocorrencia.fonte && <div className="mt-wide"><details className="mt-reference-details"><summary>Ver referência da queima</summary><p>{textoReferencia(ocorrencia.fonte)}</p></details></div>}
    {ocorrencia.declaracao === "NAO_OCORREU" && temDados && <div className="mt-wide">
      <p>Ainda há dados de queima nesta declaração. Retire-os para manter “Não ocorreu” ou selecione “Informado” para registrar a queima.</p>
      <BotaoAgricola onClick={() => alterar({ id: ocorrencia.id, declaracao: "NAO_OCORREU", fonte: ocorrencia.fonte })}>Retirar dados da ocorrência</BotaoAgricola>
    </div>}
  </div>;
}

export function QueimaCicloForm({ documento, inventario, alterar }: {
  documento: DocumentoAgricola; inventario: Inventario; alterar: (proximo: DocumentoAgricola) => void;
}) {
  const [troca, setTroca] = useState<ModoFonte | null>(null);
  const [vazia] = useState(novaOcorrencia);
  const queima = documento.queima;
  const modo = queima?.modo ?? "CONSOLIDADA";
  const legado = !queima && !!(documento.contextoAmbiental?.areaQueimadaHa || documento.contextoAmbiental?.tipoResiduoQueimado);
  const ids = [...new Set([...documento.talhaoIds, ...(queima?.recortes.map(r => r.talhaoId) ?? [])])];
  const atualizar = (proximo: QueimaAgricola) => alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, 6), queima: proximo });

  function migrar() {
    const contexto = { ...documento.contextoAmbiental }, origens = { ...contexto.origens };
    const fonte = [...new Set([origens.areaQueimadaHa, origens.tipoResiduoQueimado].filter(Boolean))].join("; ");
    const ausencia = !!contexto.areaQueimadaHa?.valor.trim() && Number(contexto.areaQueimadaHa.valor) === 0 && !!fonte;
    const ocorrencia: OcorrenciaQueima = { id: crypto.randomUUID(), declaracao: ausencia ? "NAO_OCORREU" : "INFORMADO", fonte };
    if (!ausencia) {
      ocorrencia.areaQueimadaHa = contexto.areaQueimadaHa;
      ocorrencia.tipoResiduo = contexto.tipoResiduoQueimado && tiposResiduoQueima[contexto.tipoResiduoQueimado] ? contexto.tipoResiduoQueimado : undefined;
    }
    delete contexto.areaQueimadaHa; delete contexto.tipoResiduoQueimado;
    delete origens.areaQueimadaHa; delete origens.tipoResiduoQueimado;
    alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, 6), contextoAmbiental: { ...contexto, origens }, queima: { modo: "CONSOLIDADA", consolidada: ocorrencia, recortes: [] } });
  }
  function confirmarTroca() {
    if (!troca) return;
    atualizar(troca === "CONSOLIDADA" ? { modo: troca, consolidada: novaOcorrencia(), recortes: [] }
      : { modo: troca, recortes: documento.talhaoIds.map(talhaoId => ({ talhaoId, ...novaOcorrencia() })) });
    setTroca(null);
  }
  return <section aria-label="Registro de queima">
    <div className="mt-factor-heading"><h3>Ocorrência de queima</h3><AjudaContextual sobre="registro de queima">É a ocorrência de queima de resíduos ou outra biomassa na área avaliada. Informe a área atingida, a massa seca por hectare, o resíduo e a categoria uma única vez. Esses dados alimentam o cálculo de queima e os de nitrogênio que dependem dessa ocorrência. Se não houve queima, selecione Não ocorreu; deixar vazio significa que ainda falta informar.</AjudaContextual></div>
    {legado ? <div className="mt-cycle-pending"><p>Este documento tem um registro anterior de queima. A migração mantém as fontes e recupera a área e o tipo de resíduo reconhecido. Uma área zero com origem registrada indica “Não ocorreu”. Se houve queima, confira os dados e complete a massa e a categoria.</p>
      <ResumoQueima documento={documento} inventario={inventario} /><BotaoAgricola data-requisito-campo="migrarQueima" onClick={migrar}>Migrar registro de queima</BotaoAgricola></div>
      : <>
        {inventario.revisao.modoTerritorial === "COM_TALHOES" && <EscolhaAgricola nome="Fonte territorial da queima" valor={modo}
          opcoes={{ CONSOLIDADA: "Consolidada no Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} alterar={valor => { if (valor && valor !== modo) setTroca(valor as ModoFonte); }} />}
        {modo === "CONSOLIDADA" ? <CamposOcorrencia ocorrencia={queima?.consolidada ?? vazia} alterar={consolidada => atualizar({ modo, consolidada, recortes: [] })} />
          : <>{!ids.length && <p>Selecione os Talhões participantes no Perfil produtivo.</p>}{ids.map(talhaoId => {
            const nome = inventario.revisao.contexto.talhoes.find(t => t.id === talhaoId)?.nome ?? "Talhão fora do contexto";
            const recorte = queima?.recortes.find(r => r.talhaoId === talhaoId);
            return <section className="mt-stage-parcel" aria-label={`Queima em ${nome}`} data-talhao-id={talhaoId} key={talhaoId}><h3>{nome}</h3>
              {!documento.talhaoIds.includes(talhaoId) && <p>Este Talhão está fora dos participantes. Confira a seleção no Perfil produtivo.</p>}
              <CamposOcorrencia ocorrencia={recorte ?? vazia} alterar={ocorrencia => atualizar({ modo, recortes: [...(queima?.recortes.filter(r => r.talhaoId !== talhaoId) ?? []), { ...ocorrencia, id: recorte?.id ?? crypto.randomUUID(), talhaoId }] })} />
            </section>;
          })}</>}
      </>}
    {troca && <Dialogo titulo="Trocar fonte da queima" ocupado={false} onFechar={() => setTroca(null)}><p>A troca remove os dados de queima desta edição. As versões salvas ficam no histórico. Preencha os dados novamente para a fonte escolhida.</p>
      <BotaoAgricola onClick={confirmarTroca}>Confirmar troca de fonte</BotaoAgricola></Dialogo>}
  </section>;
}

export function ResumoQueima({ documento, inventario }: { documento: DocumentoAgricola; inventario: Inventario }) {
  if (!documento.queima) {
    const legado = documento.contextoAmbiental;
    return legado?.areaQueimadaHa || legado?.tipoResiduoQueimado ? <p>Registro anterior: {legado.areaQueimadaHa?.valor ? `${decimal(legado.areaQueimadaHa.valor)} ha` : "Área pendente"} · {tiposResiduoQueima[legado.tipoResiduoQueimado ?? ""] || "Resíduo pendente"}</p> : <p>Queima ainda não informada.</p>;
  }
  const registros = documento.queima.modo === "CONSOLIDADA" ? [{ ...documento.queima.consolidada, talhaoId: undefined }] : documento.queima.recortes;
  return <><span className="mt-factor-heading"><span>Dados da queima</span><AjudaContextual sobre="consulta da queima">Este resumo mostra a situação da queima, a área atingida e a massa seca por hectare disponível antes de queimar. O mesmo registro fornece dados aos cálculos de biomassa queimada, nitrato e óxido nitroso (N₂O). Não ocorreu confirma a ausência de queima; um registro vazio continua sem informação. Os fatores usados ficam no resultado.</AjudaContextual></span><ul>{registros.map((r, i) => <li key={r.id ?? i}>
    {r.talhaoId ? inventario.revisao.contexto.talhoes.find(t => t.id === r.talhaoId)?.nome ?? "Talhão fora do contexto" : "Ciclo consolidado"}: {declaracoes[r.declaracao ?? "AUSENTE"]}
    {r.declaracao === "INFORMADO" && <> · {r.areaQueimadaHa?.valor ? `${decimal(r.areaQueimadaHa.valor)} ha` : "Área pendente"} · {r.massaCombustivelKgHa?.valor ? `${decimal(r.massaCombustivelKgHa.valor)} kg/ha` : "Massa pendente"} · {tiposResiduoQueima[r.tipoResiduo ?? ""] || "Resíduo pendente"} · {categoriasQueima[r.categoriaFatorEmissao ?? ""] || "Categoria pendente"}</>}
    {r.fonte && <details className="mt-reference-details"><summary>Ver referência da queima {i + 1}</summary><p>{textoReferencia(r.fonte)}</p></details>}
  </li>)}</ul></>;
}

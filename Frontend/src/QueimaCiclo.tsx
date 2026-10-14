import { BotaoAgricola } from "./ControlesAgricolas";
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
  return <div className="mt-form-grid" data-entrada-id={ocorrencia.id}>
    <EscolhaAgricola campo="declaracao" nome="Situação da queima" valor={ocorrencia.declaracao} opcoes={declaracoes}
      alterar={declaracao => { if (declaracao) alterar({ ...ocorrencia, declaracao: declaracao as Declaracao }); }} />
    {(ocorrencia.declaracao === "INFORMADO" || ocorrencia.areaQueimadaHa || ocorrencia.massaCombustivelKgHa || ocorrencia.tipoResiduo || ocorrencia.categoriaFatorEmissao) && <>
      <div><div className="mt-factor-heading"><span>Área queimada</span><AjudaContextual sobre="área efetivamente queimada">Informe a área realmente queimada, maior que zero e limitada à área ocupada pelo Ciclo ou pelo recorte. Zero numérico não declara Não ocorreu.</AjudaContextual></div>
        <DecimalAgricola campo="areaQueimadaHa" nome="Área efetivamente queimada (ha)" recolherInstrucao obrigatorio pendente positivo mensagemAusente="Informe a área efetivamente queimada; ausência não equivale a Não ocorreu." valor={ocorrencia.areaQueimadaHa?.valor} escala={ocorrencia.areaQueimadaHa?.escala}
          alterar={valor => alterar({ ...ocorrencia, areaQueimadaHa: { ...(ocorrencia.areaQueimadaHa ?? medida("", "ha")), valor } })} /></div>
      <div><div className="mt-factor-heading"><span>Massa seca</span><AjudaContextual sobre="massa seca disponível">Matéria seca por hectare antes da combustão, maior que zero. Não é a massa total nem massa fresca; não há massa presumida pela cultura.</AjudaContextual></div>
        <DecimalAgricola campo="massaCombustivelKgHa" nome="Massa seca disponível (kg/ha)" recolherInstrucao obrigatorio pendente positivo mensagemAusente="Informe a massa seca disponível; não há massa presumida." valor={ocorrencia.massaCombustivelKgHa?.valor} escala={ocorrencia.massaCombustivelKgHa?.escala}
          alterar={valor => alterar({ ...ocorrencia, massaCombustivelKgHa: { ...(ocorrencia.massaCombustivelKgHa ?? medida("", "kg/ha")), valor } })} /></div>
      <EscolhaAgricola campo="tipoResiduo" nome="Tipo de resíduo queimado" valor={ocorrencia.tipoResiduo} opcoes={tiposResiduoQueima}
        alterar={tipoResiduo => alterar({ ...ocorrencia, tipoResiduo: tipoResiduo || undefined })} />
      <div><div className="mt-factor-heading"><span>Referências da queima</span><AjudaContextual sobre="fatores de referência da queima">O tipo de resíduo fornece o fator de combustão previsto; a categoria válida fornece automaticamente os fatores de emissão existentes. Os fatores utilizados ficam disponíveis na consulta do resultado. Não há fatores editáveis neste bloco.</AjudaContextual></div>
        <EscolhaAgricola campo="categoriaFatorEmissao" nome="Categoria dos fatores de emissão" valor={ocorrencia.categoriaFatorEmissao} opcoes={categoriasQueima}
          alterar={categoriaFatorEmissao => alterar({ ...ocorrencia, categoriaFatorEmissao: categoriaFatorEmissao || undefined })} /></div>
    </>}
    {ocorrencia.fonte && <div className="mt-wide"><AjudaContextual sobre="registro histórico da queima">Registro histórico preservado: {ocorrencia.fonte}</AjudaContextual></div>}
    {ocorrencia.declaracao === "NAO_OCORREU" && (ocorrencia.areaQueimadaHa || ocorrencia.massaCombustivelKgHa || ocorrencia.tipoResiduo || ocorrencia.categoriaFatorEmissao) && <div className="mt-wide">
      <p>Há dados preenchidos junto da declaração de ausência. Confira antes de retirá-los.</p>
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
    <div className="mt-factor-heading"><h3>Ocorrência de queima</h3><AjudaContextual sobre="registro de queima"><span>Registre a queima uma única vez. A área e o resíduo também serão usados no cálculo do nitrogênio dos resíduos da cultura. Ausência de declaração não significa Não ocorreu.</span><span>A emissão de NOx tem base em NO, convertida para NO₂ somente na composição. Para reconciliar o N₂O desta ocorrência com o resultado anual, o Ciclo deve ir de 1º de janeiro a 31 de dezembro do mesmo ano e território.</span></AjudaContextual></div>
    {legado ? <div className="mt-cycle-pending"><p>Este documento tem um registro anterior de queima. Ao atualizar o registro, a área, o resíduo e as fontes serão preservados. Confira os dados e complete a massa e a categoria quando houve queima.</p>
      <ResumoQueima documento={documento} inventario={inventario} /><BotaoAgricola data-requisito-campo="migrarQueima" onClick={migrar}>Migrar registro de queima</BotaoAgricola></div>
      : <>
        {inventario.revisao.modoTerritorial === "COM_TALHOES" && <EscolhaAgricola nome="Fonte territorial da queima" valor={modo}
          opcoes={{ CONSOLIDADA: "Consolidada no Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} alterar={valor => { if (valor && valor !== modo) setTroca(valor as ModoFonte); }} />}
        {modo === "CONSOLIDADA" ? <CamposOcorrencia ocorrencia={queima?.consolidada ?? vazia} alterar={consolidada => atualizar({ modo, consolidada, recortes: [] })} />
          : <>{!ids.length && <p>Selecione os Talhões participantes em Cultura e período.</p>}{ids.map(talhaoId => {
            const nome = inventario.revisao.contexto.talhoes.find(t => t.id === talhaoId)?.nome ?? "Talhão fora do contexto";
            const recorte = queima?.recortes.find(r => r.talhaoId === talhaoId);
            return <section className="mt-stage-parcel" aria-label={`Queima em ${nome}`} data-talhao-id={talhaoId} key={talhaoId}><h3>{nome}</h3>
              {!documento.talhaoIds.includes(talhaoId) && <p>Este Talhão está fora dos participantes. Confira sua seleção em Cultura e período.</p>}
              <CamposOcorrencia ocorrencia={recorte ?? vazia} alterar={ocorrencia => atualizar({ modo, recortes: [...(queima?.recortes.filter(r => r.talhaoId !== talhaoId) ?? []), { ...ocorrencia, id: recorte?.id ?? crypto.randomUUID(), talhaoId }] })} />
            </section>;
          })}</>}
      </>}
    {troca && <Dialogo titulo="Trocar fonte da queima" ocupado={false} onFechar={() => setTroca(null)}><p>A fonte anterior ficará no histórico. Preencha novamente os dados de queima para a fonte escolhida; os valores não serão repartidos automaticamente.</p>
      <BotaoAgricola onClick={confirmarTroca}>Confirmar troca de fonte</BotaoAgricola></Dialogo>}
  </section>;
}

export function ResumoQueima({ documento, inventario }: { documento: DocumentoAgricola; inventario: Inventario }) {
  if (!documento.queima) {
    const legado = documento.contextoAmbiental;
    return legado?.areaQueimadaHa || legado?.tipoResiduoQueimado ? <p>Registro anterior: {legado.areaQueimadaHa?.valor || "Área pendente"} ha · {tiposResiduoQueima[legado.tipoResiduoQueimado ?? ""] || "Resíduo pendente"}</p> : <p>Queima ainda não informada.</p>;
  }
  const registros = documento.queima.modo === "CONSOLIDADA" ? [{ ...documento.queima.consolidada, talhaoId: undefined }] : documento.queima.recortes;
  return <><AjudaContextual sobre="consulta da queima"><span>Uma única ocorrência alimenta biomassa, nitrato e N₂O. Massa seca e categoria são consumidas pela biomassa; área e tipo de resíduo são compartilhados. Consulte os fatores no resultado calculado.</span><span>Não ocorreu é uma declaração explícita. Um recorte ausente ou inválido impede publicar subtotal da queima. A consulta conserva as identidades e não altera dados.</span></AjudaContextual><ul>{registros.map((r, i) => <li key={r.id ?? i}>
    {r.talhaoId ? inventario.revisao.contexto.talhoes.find(t => t.id === r.talhaoId)?.nome ?? "Talhão fora do contexto" : "Ciclo consolidado"}: {declaracoes[r.declaracao ?? "AUSENTE"]}
    {r.declaracao === "INFORMADO" && <> · {r.areaQueimadaHa?.valor || "Área pendente"} ha · {r.massaCombustivelKgHa?.valor || "Massa pendente"} kg/ha · {tiposResiduoQueima[r.tipoResiduo ?? ""] || "Resíduo pendente"} · {categoriasQueima[r.categoriaFatorEmissao ?? ""] || "Categoria pendente"}</>}
    {r.fonte && <AjudaContextual sobre={`registro histórico da queima ${i + 1}`}>Registro histórico preservado: {r.fonte}</AjudaContextual>}
  </li>)}</ul></>;
}

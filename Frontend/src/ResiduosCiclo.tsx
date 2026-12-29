import { textoReferencia } from "./textoReferencia";
import { formatarResultado as numero, formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { InputAgricola, SelectAgricola, TextareaAgricola, BotaoAgricola } from "./ControlesAgricolas";
import type { DocumentoAgricola, PreviaRevisao, ResiduoSolido } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import { DecimalAgricola } from "./AplicacoesAgricolas";
import { useRef } from "react";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { AjudaContextual } from "./AjudaContextual";

const naturezas = { APLICADO_AO_SOLO: "Aplicado ao solo", GERADO_PARA_DESTINO: "Gerado para outro destino" };

export function AjudaConsultaResiduos({ residuos }: { residuos?: ResiduoSolido[] }) {
  return <><span className="mt-factor-heading"><span>Resíduos sólidos</span><AjudaContextual sobre="consulta das declarações de resíduos sólidos">As declarações identificam o material residual, sua quantidade e o destino. A natureza Aplicado ao solo inclui a quantidade diretamente nos totais de solo agrícola. Gerado para outro destino mantém o resíduo registrado fora desses totais. O texto do nome ou destino não altera a natureza selecionada.</AjudaContextual></span>
    {!!residuos?.length && <details className="mt-reference-details"><summary>Referências dos resíduos</summary><ul>{residuos.map((r, i) => <li key={r.id}>Resíduo {i + 1}: {textoReferencia(r.versaoReferencia)}.</li>)}</ul></details>}</>;
}

export function ResiduosCicloForm({ documento, contexto, alterar }: {
  documento: DocumentoAgricola; contexto: ContextoInventario; alterar: (documento: DocumentoAgricola) => void;
}) {
  const residuos = documento.residuosSolidos ?? [];
  const adicionarRef = useRef<HTMLButtonElement>(null);
  const atualizar = (residuosSolidos: ResiduoSolido[]) => alterar({ ...documento, schemaVersao: Math.max(10, documento.schemaVersao), residuosSolidos });
  const editar = (id: string, mudanca: Partial<ResiduoSolido>) => atualizar(residuos.map(r => r.id === id ? { ...r, ...mudanca } : r));
  return <section className="mt-residuos" aria-label="Declarações de resíduos sólidos">
    <span className="mt-factor-heading"><span>Resíduos sólidos</span><AjudaContextual sobre="declarações de resíduos sólidos">O tipo identifica o material residual e a natureza informa se ele foi aplicado ao solo ou gerado para outro destino. Informe a quantidade maior que zero em kg por hectare da área declarada. Descreva o tratamento ou destino, como reciclagem ou disposição. Aplicado ao solo entra diretamente nos totais de solo agrícola; Gerado para outro destino fica registrado separadamente.</AjudaContextual></span>
    {!residuos.length && <p>Nenhum resíduo declarado.</p>}
    {residuos.map((r, i) => <section className="mt-form-panel" aria-label={`Resíduo ${i + 1}`} key={r.id} data-entrada-id={r.id}>
      <h3 className="mt-residue-title">Resíduo {i + 1}</h3><div className="mt-form-grid">
        <label>Tipo de resíduo<InputAgricola data-requisito-campo="tipoResiduo" maxLength={240} value={r.tipoResiduo} onChange={e => editar(r.id, { tipoResiduo: e.target.value })} /></label>
        <label>Natureza do resíduo<SelectAgricola data-requisito-campo="natureza" aria-label="Natureza do resíduo" value={r.natureza ?? ""} onChange={e => editar(r.id, { natureza: e.target.value as ResiduoSolido["natureza"] || null })}>
          <option value="">Selecione a natureza</option>{Object.entries(naturezas).map(([id, nome]) => <option value={id} key={id}>{nome}</option>)}
        </SelectAgricola></label>
        <DecimalAgricola positivo campo="quantidade.valor" nome="Quantidade (kg/ha)" escala={r.quantidade.escala} valor={r.quantidade.valor} alterar={valor => editar(r.id, { quantidade: { ...r.quantidade, valor } })} />
        <label>Tratamento ou destino<InputAgricola data-requisito-campo="destino" maxLength={500} value={r.destino} onChange={e => editar(r.id, { destino: e.target.value })} /></label>
        <label className="mt-wide">Observação<TextareaAgricola data-requisito-campo="observacao" maxLength={2000} value={r.observacao} onChange={e => editar(r.id, { observacao: e.target.value })} /></label>
      </div>
      <div data-requisito-campo="versaoReferencia" tabIndex={-1}><details className="mt-reference-details"><summary>Ver referência do resíduo {i + 1}</summary><p>Referência deste registro: {textoReferencia(r.versaoReferencia)}.</p></details></div>
      {r.natureza && <p>{r.natureza === "APLICADO_AO_SOLO" ? "A quantidade declarada será projetada em solo agrícola." : "Sem projeção ambiental: esta declaração não entra nos totais."}</p>}
      <ConfirmarRemocao rotulo={`Remover resíduo ${i + 1}`} confirmacao="Confirmar remoção do resíduo" focoAposRemover={adicionarRef}
        descricao={`O resíduo “${r.tipoResiduo || `Resíduo ${i + 1}`}”, sua quantidade e seu destino serão retirados deste rascunho. A remoção será salva automaticamente.`}
        onRemover={() => atualizar(residuos.filter(item => item.id !== r.id))} />
    </section>)}
    <BotaoAgricola ref={adicionarRef} onClick={() => atualizar([...residuos, { id: crypto.randomUUID(), tipoResiduo: "", natureza: null,
      versaoReferencia: contexto.referenciaResiduos?.versao ?? "workbook-residuos-manual-v1",
      quantidade: { valor: "", unidade: "kg/ha", escala: 6 }, destino: "", observacao: "" }])}>Adicionar resíduo</BotaoAgricola>
  </section>;
}

export function ResumoResiduos({ residuos, nivel = 4 }: { residuos?: ResiduoSolido[]; nivel?: 4 | 5 }) {
  if (!residuos?.length) return null;
  const Titulo = nivel === 4 ? "h4" : "h5";
  return <section className="mt-residuos" aria-label="Resumo dos resíduos"><Titulo className="mt-summary-subtitle">Resíduos sólidos</Titulo><ul>{residuos.map(r => <li key={r.id}>
    {r.tipoResiduo || "Tipo não informado"}: {r.quantidade.valor ? `${formatarDecimal(r.quantidade.valor)} ${r.quantidade.unidade}` : "Quantidade não informada"}
    {r.natureza ? ` · ${naturezas[r.natureza]}` : " · Natureza pendente"} · {r.destino || "Destino pendente"}
    {r.observacao && <p>{r.observacao}</p>}
  </li>)}</ul></section>;
}

export function PreviaResiduos({ dados }: { dados: PreviaRevisao }) {
  const contrib = dados.contribuicoes.filter(c => c.tipo === "RESIDUO_SOLIDO");
  const semProjecao = dados.declaracoesSemProjecao ?? [];
  const legado = dados.projecaoLegadaResiduos;
  const ciclos = new Map(dados.resumoCiclos.map(c => [c.id, `Ciclo ${c.numero}${c.nome ? " · " + c.nome : ""}`]));
  return <>
    {!!contrib.length && <section className="mt-form-panel mt-residuos" aria-label="Resíduos com projeção"><h3>Resíduos com projeção</h3>
      <p>Quantidades declaradas diretamente em solo agrícola.</p><ul>{contrib.map(c => <li key={c.id}>
        {ciclos.has(c.cicloId) && <span>{ciclos.get(c.cicloId)} · </span>}
        <strong>{c.substancia}</strong>: {c.quantidadePorHa != null && `${numero(c.quantidadePorHa)} kg/ha · `}{numero(c.quantidadeAbsoluta)} kg no Ciclo
        {c.quantidadePorKgProduto != null && <> · {numero(c.quantidadePorKgProduto)} kg/kg de produto</>}
      </li>)}</ul></section>}
    {!!semProjecao.length && <section className="mt-form-panel mt-residuos" aria-label="Resíduos sem projeção"><h3>Resíduos sem projeção ambiental</h3>
      <p>Declarações preservadas fora dos totais ambientais.</p>{semProjecao.map(d => <div key={`${d.cicloId}/${d.id}`}>
        <p>{ciclos.get(d.cicloId) ?? d.cicloNome}</p><ResumoResiduos residuos={[d.declaracao]} /></div>)}
    </section>}
    {!!legado?.bloqueios.length && <section className="mt-cycle-pending mt-residuos" aria-label="Limite do perfil legado"><h3>Limite do perfil legado</h3>
      <p>O perfil legado comporta cinco fluxos de resíduos e esta Revisão tem {legado.quantidadeFluxos}. O bloqueio afeta apenas a projeção nesse perfil. Todas as declarações permanecem disponíveis.</p>
      <ul>{legado.fluxos.map(f => <li key={f.codigoFluxo}>{f.nome}</li>)}</ul>
    </section>}
  </>;
}

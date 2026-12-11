import { useNumeroDoInventario } from "./formatacaoTrabalho";
import type { PreviaRevisao } from "./ciclosApi";
import { AjudaContextual } from "./AjudaContextual";
import "./preparacaoEntrega.css";
const rotulos: Record<string, string> = { AR: "Ar", AGUA: "Água", SOLO: "Solo", AGRICOLA: "Agrícola", SUPERFICIAL: "Superficial",
  NAO_ESPECIFICADO: "Não especificado", CICLO: "Ciclo", ANUAL: "Anual", EVENTO: "Evento", SAIDA: "Saída", ENTRADA: "Entrada", REMOCAO_DO_AR: "Remoção do ar" };
export function nomeProduto(dados: PreviaRevisao, codigo: string) {
  return dados.revisao?.contexto?.catalogos.culturas.dados.find(c => c.codigo === codigo)?.nome || "Produto não identificado";
}
export function ResumoPrevia({ dados, nomesMotor }: { dados: PreviaRevisao; nomesMotor: Record<string, string> }) {
  const numero = useNumeroDoInventario(0, 12, "Indisponível");
  return <section aria-label={dados.revisao?.estado === "FINALIZADA" ? "Consolidação finalizada" : "Consolidação da prévia"}>
    <div className="mt-factor-heading"><h3>Contribuições consolidadas</h3><AjudaContextual sobre="contribuições consolidadas">Cada contribuição é uma quantidade de substância declarada ou calculada para um Ciclo. Os totais reúnem contribuições compatíveis em substância, destino, unidade, período e direção. Quantidade absoluta é o total; por hectare relaciona o resultado à área de atividade e por kg de produto relaciona à produção colhida de cada cultura.</AjudaContextual></div>
    {dados.revisao && <p>{dados.revisao.nome} · Revisão {dados.revisao.numero} · Versão {dados.revisaoVersao}</p>}
    {dados.contagens && <p>{dados.contagens.ciclosIncluidos} Ciclos e {dados.contagens.motoresIncluidos} cálculos incluídos nos totais.
      {" "}{dados.contagens.ciclosRASCUNHO} Ciclos em rascunho; {dados.contagens.motoresPENDENTE + dados.contagens.motoresBLOQUEADO} cálculos pendentes,
      {" "}{dados.contagens.motoresCOM_ERRO} com erro, {dados.contagens.motoresDESATUALIZADO} desatualizados e {dados.contagens.motoresNAO_APLICAVEL} não aplicáveis.</p>}
    {dados.subtotalValidado?.map((total, i) => <article className="mt-preview-total" key={i} aria-label={`Total ${total.substancia}`}>
      <h4>{total.substancia} · {rotulos[total.compartimento ?? ""] || total.compartimento}</h4>
      <dl><div><dt>Quantidade absoluta</dt><dd>{numero(total.quantidadeAbsoluta)} {total.unidade}</dd></div>
        <div><dt>Base temporal e direção</dt><dd>{rotulos[total.baseTemporal] || total.baseTemporal} · {rotulos[total.direcao ?? ""] || total.direcao}</dd></div>
        <div><dt>Região</dt><dd>{total.regiao?.split(":").slice(1).join(":") || total.regiao}</dd></div>
        <div><dt>Destino ambiental</dt><dd>{rotulos[total.subcompartimento ?? ""] || total.subcompartimento}</dd></div></dl>
      {total.dataInicial && <p>Período de referência: {total.dataInicial} a {total.dataFinal}</p>}
      {total.normalizacoes.map((n, j) => <div key={j}><h5>Produto: {nomeProduto(dados, n.produtoReferencia)}</h5>{n.pendencia ? <p>Não é possível apresentar o resultado por hectare ou por produto porque as referências de área e produção são diferentes. Confira os Ciclos incluídos neste total.</p> : <p>
        {numero(n.areaAtividadeHa)} ha de atividade · {numero(n.producaoRealTon)} t produzidas<br />
        {numero(n.quantidadePorHa)} {total.unidade}/ha · {numero(n.quantidadePorKgProduto)} {total.unidade}/kg de produto
      </p>}</div>)}
      <details><summary>Rastrear {total.contribuicaoIds.length} contribuições</summary><ul>{total.contribuicaoIds.map(id => {
        const c = dados.contribuicoes.find(item => item.id === id), ciclo = dados.resumoCiclos.find(item => item.id === c?.cicloId);
        return <li key={id}>Ciclo {ciclo?.numero}: {ciclo?.nome} · {numero(c?.quantidadeAbsoluta)} {total.unidade} · {c?.natureza === "DECLARADA" ? "Declarada" : "Calculada"}
          {c?.snapshotId && <> · <a href={`#resultado-${c.snapshotId}`} onClick={e => {
            e.preventDefault(); document.getElementById(`resultado-${c.snapshotId}`)?.scrollIntoView({ block: "start" });
          }}>Ver cálculo e recortes</a></>}
          <p>{c?.dataInicial} a {c?.dataFinal} · Contribuição {id}</p></li>;
      })}</ul></details>
    </article>)}
    {!!dados.estimativaProvisoria?.length && <section><h4>Estimativas provisórias, fora dos totais</h4>{dados.estimativaProvisoria.map(c => <p key={c.id}>{c.substancia}: {numero(c.quantidadeAbsoluta)} {c.unidade}. Mapeamento provisório.</p>)}</section>}
    {!!dados.contribuicoesExcluidas?.length && <section><h4>Contribuições não validadas</h4>{dados.contribuicoesExcluidas.map(c => <p key={c.id}>{c.substancia}: mapeamento, quantidade ou base temporal não validada. Fora dos totais.</p>)}</section>}
    {!!dados.historicoResultadosExcluidos?.length && <section><h4>Últimos sucessos fora dos totais</h4>{dados.historicoResultadosExcluidos.map(h => {
      const ciclo = dados.resumoCiclos.find(c => c.id === h.cicloId);
      return <details key={h.snapshot.id}><summary>Ciclo {ciclo?.numero}: {ciclo?.nome} · {nomesMotor[h.motor] || h.motor} · {new Date(h.snapshot.instante).toLocaleString("pt-BR")}</summary><p>{h.motivo}</p><p>Referência do cálculo: {h.snapshot.id}</p></details>;
    })}</section>}
  </section>;
}

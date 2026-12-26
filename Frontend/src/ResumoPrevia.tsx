import { rotuloCultura } from "./rotulosCatalogos";
import { dataCivil, formatarResultado } from "./formatacaoTrabalho";
import type { PreviaRevisao } from "./ciclosApi";
import { AjudaContextual } from "./AjudaContextual";
import { periodoContribuicao } from "./periodoMetais";
import "./preparacaoEntrega.css";
const rotulos: Record<string, string> = { AR: "Ar", AGUA: "Água", SOLO: "Solo", AGRICOLA: "Agrícola", NATURAL: "Natural", SUPERFICIAL: "Superficial",
  NAO_ESPECIFICADO: "Não especificado", CICLO: "Ciclo", ANUAL: "Anual", EVENTO: "Evento", SAIDA: "Saída", ENTRADA: "Entrada", REMOCAO_DO_AR: "Remoção do ar" };
export function nomeProduto(dados: PreviaRevisao, codigo: string) {
  const nome = dados.revisao?.contexto?.catalogos.culturas.dados.find(c => c.codigo === codigo)?.nome;
  return rotuloCultura(codigo, nome || codigo || "Produto não identificado");
}

const formulas: Record<string, string> = { NH3: "NH₃", NO2: "NO₂", NO3: "NO₃", N2O: "N₂O", CO2: "CO₂", CH4: "CH₄", SO2: "SO₂", NOX: "NOₓ" };
const substancia = (nome?: string) => nome ? formulas[nome] || nome : "Substância não identificada";
const periodo = (inicio?: string, fim?: string) => inicio && fim ? `${dataCivil(inicio)} a ${dataCivil(fim)}` : "Período não informado";

function Contagens({ dados }: { dados: Record<string, number> }) {
  const contar = (n: number, singular: string, plural: string) => `${n} ${n === 1 ? singular : plural}`;
  const situacoes = [
    dados.ciclosRASCUNHO && contar(dados.ciclosRASCUNHO, "Ciclo em preenchimento", "Ciclos em preenchimento"),
    dados.motoresPENDENTE && contar(dados.motoresPENDENTE, "cálculo pendente", "cálculos pendentes"),
    dados.motoresBLOQUEADO && contar(dados.motoresBLOQUEADO, "cálculo bloqueado", "cálculos bloqueados"),
    dados.motoresCOM_ERRO && contar(dados.motoresCOM_ERRO, "cálculo com erro", "cálculos com erro"),
    dados.motoresDESATUALIZADO && contar(dados.motoresDESATUALIZADO, "cálculo desatualizado", "cálculos desatualizados"),
    dados.motoresNAO_APLICAVEL && contar(dados.motoresNAO_APLICAVEL, "cálculo não aplicável", "cálculos não aplicáveis"),
  ].filter(Boolean);
  return <>
    {dados.ciclosIncluidos > 0 && <p>Os totais incluem {contar(dados.ciclosIncluidos, "Ciclo", "Ciclos")} e {contar(dados.motoresIncluidos, "cálculo", "cálculos")}.</p>}
    {situacoes.length > 0 && <p>{situacoes.join(" · ")}</p>}
  </>;
}

function AvisoMetaisCompartilhados({ dados }: { dados: PreviaRevisao }) {
  const grupos = new Map<string, { talhao: string; ano: string; ciclos: Set<number> }>();
  for (const motor of dados.motores) {
    if (motor.motor !== "METAIS_PESADOS" || motor.situacao !== "ATUAL") continue;
    const snapshot = motor.snapshotAtual, ano = snapshot?.adaptacao?.anoReferencia;
    if (!ano) continue;
    for (const id of snapshot?.documento?.talhaoIds ?? []) {
      const chave = id + "/" + ano;
      if (!grupos.has(chave)) {
        const talhao = dados.revisao?.contexto?.talhoes.find(t => t.id === id)?.nome ?? "em comum";
        grupos.set(chave, { talhao, ano, ciclos: new Set() });
      }
      grupos.get(chave)!.ciclos.add(motor.cicloNumero);
    }
  }
  const compartilhados = [...grupos].filter(([, grupo]) => grupo.ciclos.size > 1);
  if (!compartilhados.length) return null;
  return <aside className="mt-preview-total" aria-label="Conferência de metais por Talhão">
    <h4>Confira os dados anuais de metais</h4>
    <ul>{compartilhados.map(([chave, grupo]) => {
      const numeros = [...grupo.ciclos].sort((a, b) => a - b);
      return <li key={chave}>Talhão {grupo.talhao}{periodoContribuicao(grupo.ano)} · Ciclos {numeros.slice(0, -1).join(", ")} e {numeros[numeros.length - 1]}</li>;
    })}</ul>
    <p>A estimativa de erosão é calculada por Ciclo. Se uma medição anual cobre mais de uma cultura, confira a parcela atribuída a cada uma. Verifique também se as aplicações e a colheita foram lançadas uma única vez.</p>
  </aside>;
}

export function ResumoPrevia({ dados, nomesMotor }: { dados: PreviaRevisao; nomesMotor: Record<string, string> }) {
  const quantidade = (valor: number | null | undefined, unidade: string) => {
    const numero = formatarResultado(valor, "");
    return numero ? `${numero} ${unidade}` : "Indisponível";
  };
  return <section aria-label={dados.revisao?.estado === "FINALIZADA" ? "Consolidação finalizada" : "Consolidação da prévia"}>
    <div className="mt-factor-heading"><h3>Contribuições consolidadas</h3><AjudaContextual sobre="contribuições consolidadas">Cada contribuição é uma quantidade de substância declarada ou calculada para um Ciclo. Os totais reúnem contribuições compatíveis em substância, destino, unidade, período e direção. A quantidade absoluta é a soma dessas contribuições. Para cada cultura, os valores por hectare usam a área de atividade e os valores por kg de produto usam a produção colhida.</AjudaContextual></div>
    {dados.contagens && <Contagens dados={dados.contagens} />}
    <AvisoMetaisCompartilhados dados={dados} />
    {dados.subtotalValidado?.map((total, i) => <article className="mt-preview-total" key={i} aria-label={`Total ${substancia(total.substancia)}${periodoContribuicao(total.anoReferencia)}`}>
      <h4>{substancia(total.substancia)} · {rotulos[total.compartimento ?? ""] || total.compartimento}{periodoContribuicao(total.anoReferencia)}</h4>
      <dl><div><dt>Quantidade absoluta</dt><dd>{quantidade(total.quantidadeAbsoluta, total.unidade)}</dd></div>
        <div><dt>Base temporal e direção</dt><dd>{rotulos[total.baseTemporal] || total.baseTemporal} · {rotulos[total.direcao ?? ""] || total.direcao}</dd></div>
        <div><dt>Região</dt><dd>{total.regiao?.split(":").slice(1).join(":") || total.regiao}</dd></div>
        {total.subcompartimento && total.subcompartimento !== "NAO_ESPECIFICADO" && <div><dt>Subcompartimento</dt><dd>{rotulos[total.subcompartimento] || total.subcompartimento}</dd></div>}</dl>
      {total.dataInicial && <p>Período de referência: {periodo(total.dataInicial, total.dataFinal)}</p>}
      {total.normalizacoes.map((n, j) => <div key={j}><h5>Produto: {nomeProduto(dados, n.produtoReferencia)}</h5>{n.pendencia ? <p>Para calcular os valores por hectare e por kg de produto, a área e a produção precisam ser positivas e consistentes em cada Ciclo. Confira os Ciclos deste total.</p> : <p>
        {quantidade(n.areaAtividadeHa, "ha de atividade")} · {quantidade(n.producaoRealTon, "t produzidas")}<br />
        {quantidade(n.quantidadePorHa, `${total.unidade}/ha`)} · {quantidade(n.quantidadePorKgProduto, `${total.unidade}/kg de produto`)}
      </p>}</div>)}
      <details><summary>Rastrear {total.contribuicaoIds.length} {total.contribuicaoIds.length === 1 ? "contribuição" : "contribuições"}</summary><ul>{total.contribuicaoIds.map(id => {
        const c = dados.contribuicoes.find(item => item.id === id), ciclo = dados.resumoCiclos.find(item => item.id === c?.cicloId);
        if (!c) return <li key={id}>Detalhes indisponíveis para a contribuição {id}.</li>;
        return <li key={id}>{ciclo ? `Ciclo ${ciclo.numero}${ciclo.nome ? ` · ${ciclo.nome}` : ""}` : "Ciclo não identificado"} · {quantidade(c.quantidadeAbsoluta, total.unidade)} · {c.origemContribuicao === "RESULTADO_EXTERNO_DECLARADO" ? "Resultado externo declarado" : c.natureza === "DECLARADA" ? "Declarada" : "Calculada"}
          {c?.snapshotId && <> · <a href={`#resultado-${c.snapshotId}`} onClick={e => {
            e.preventDefault(); document.getElementById(`resultado-${c.snapshotId}`)?.scrollIntoView({ block: "start" });
          }}>Ver cálculo e recortes</a></>}
          <p>{periodo(c.dataInicial, c.dataFinal)}{periodoContribuicao(c?.anoReferencia)} · Contribuição {id}</p></li>;
      })}</ul></details>
    </article>)}
    {!!dados.estimativaProvisoria?.length && <section><h4>Estimativas provisórias, fora dos totais</h4>{dados.estimativaProvisoria.map(c => <p key={c.id}>{substancia(c.substancia)}: {quantidade(c.quantidadeAbsoluta, c.unidade)}. Mapeamento provisório.</p>)}</section>}
    {!!dados.contribuicoesExcluidas?.length && <section><h4>Contribuições não validadas</h4>{dados.contribuicoesExcluidas.map(c => <p key={c.id}>{substancia(c.substancia)}: mapeamento, quantidade ou base temporal não validada. Fora dos totais.</p>)}</section>}
    {!!dados.historicoResultadosExcluidos?.length && <section><h4>Resultados anteriores fora dos totais</h4>{dados.historicoResultadosExcluidos.map(h => {
      const ciclo = dados.resumoCiclos.find(c => c.id === h.cicloId);
      return <details key={h.snapshot.id}><summary>{ciclo ? `Ciclo ${ciclo.numero}${ciclo.nome ? ` · ${ciclo.nome}` : ""}` : "Ciclo não identificado"} · {nomesMotor[h.motor] || h.motor} · {new Date(h.snapshot.instante).toLocaleString("pt-BR")}</summary><p>{h.motivo}</p><p>Referência do cálculo: {h.snapshot.id}</p></details>;
    })}</section>}
  </section>;
}

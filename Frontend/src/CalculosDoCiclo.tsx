import { useEffect, useRef, useState } from "react";
import { ciclosApi, type Ciclo, type RequisitosCalculo, type RequisitoCalculo, type DestinoRequisito } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import { revisoesApi } from "./revisoesApi";
import "./calculosDoCiclo.css";

const pendente = (r: RequisitoCalculo) => r.situacao === "AUSENTE" || r.situacao === "INVALIDO";
const origens: Record<string, string> = { MANUAL: "Informado", DERIVADA: "Derivado dos dados salvos", CATALOGO_CONGELADO: "Catálogo preservado",
  CONTEXTO_REVISAO: "Contexto da Revisão", AJUSTE_BLOCO: "Ajuste da etapa", AJUSTE_TALHAO: "Ajuste do Talhão", AJUSTE_REVISAO: "Ajuste da Revisão",
  REGIONAL_CONGELADO: "Referência regional preservada", PADRAO_MODELO: "Padrão previsto pelo método", REFERENCIA_MODELO: "Referência do método" };
const resultados: Record<string, string> = { NAO_CALCULADO: "ainda não calculado", ATUAL: "calculado e atual", PENDENTE: "pendente de cálculo",
  COM_ERRO: "a última tentativa teve erro", DESATUALIZADO: "desatualizado", NAO_APLICAVEL: "não aplicável na avaliação registrada", BLOQUEADO: "aguarda dependência" };

/** Só lê depois do recibo do autosave; não coordena nem inicia salvamentos. */
export function CalculosDoCiclo({ token, ciclo, confirmado, contexto, aberto, somenteLeitura, onDestino, onFechar }: {
  token: string; ciclo: Ciclo; confirmado: boolean; contexto: ContextoInventario; aberto: boolean; somenteLeitura: boolean;
  onDestino: (destino: DestinoRequisito) => Promise<void>; onFechar: () => void;
}) {
  const [dados, setDados] = useState<RequisitosCalculo | null>(null), [erro, setErro] = useState("");
  const [tentativa, setTentativa] = useState(0), [carregando, setCarregando] = useState(false);
  const titulo = useRef<HTMLHeadingElement>(null);
  useEffect(() => { if (aberto) titulo.current?.focus(); }, [aberto]);
  useEffect(() => {
    let vigente = true;
    setDados(null); setErro("");
    if (!aberto || !confirmado) return;
    setCarregando(true);
    void (async () => {
      try {
        const [base, revisao] = await Promise.all([ciclosApi.listar(token, ciclo.revisaoId), revisoesApi.obter(token, ciclo.revisaoId)]);
        if (!vigente) return;
        if (JSON.stringify(revisao.contexto) !== JSON.stringify(contexto)) throw new Error("O contexto da Revisão mudou. Reabra o Inventário para conferir as referências atuais.");
        if (base.revisaoVersao !== revisao.versao) throw new Error("A Revisão mudou durante a consulta. Atualize a consulta.");
        const salvo = base.ciclos.find(c => c.id === ciclo.id);
        if (salvo?.versao !== ciclo.versao || salvo.estado !== ciclo.estado) throw new Error("O Ciclo mudou no servidor. Reabra o preenchimento para conferir a versão atual.");
        const resposta = await ciclosApi.requisitos(token, ciclo.id);
        if (!vigente) return;
        if (resposta.cicloId !== ciclo.id || resposta.revisaoId !== ciclo.revisaoId || resposta.cicloVersao !== ciclo.versao
          || resposta.revisaoVersao !== base.revisaoVersao || resposta.schemaVersao !== ciclo.documento.schemaVersao || resposta.avaliacaoVersao !== "requisitos-calculo-v1")
          throw new Error("A avaliação recebida não corresponde às versões confirmadas. Atualize a consulta.");
        setDados(resposta);
      } catch (e) { if (vigente) setErro(e instanceof Error ? e.message : "Não foi possível consultar os requisitos."); }
      finally { if (vigente) setCarregando(false); }
    })();
    return () => { vigente = false; };
  }, [token, ciclo.id, ciclo.versao, ciclo.revisaoId, ciclo.estado, ciclo.documento.schemaVersao, contexto, aberto, confirmado, tentativa]);

  if (!aberto) return null;
  const atual = confirmado && dados?.cicloId === ciclo.id && dados.cicloVersao === ciclo.versao;
  const nomes = Object.fromEntries((dados?.calculos ?? []).map(c => [c.motor, c.nome]));
  const podeNavegar = !somenteLeitura && !dados?.somenteLeitura;
  function requisito(r: RequisitoCalculo) {
    const etapa = ciclo.documento.etapas.find(e => e.id === r.destino.etapaId);
    const entrada = etapa && [...etapa.entradas, ...(etapa.recortes?.flatMap(p => p.entradas) ?? [])].find(e => e.id === r.destino.entradaId);
    const talhao = contexto.talhoes.find(t => t.id === r.destino.talhaoId);
    return <li key={r.id} data-requisito-id={r.id}>
      <div><strong>{r.rotulo}{r.unidade ? ` (${r.unidade})` : ""}</strong>
        {(etapa || entrada || talhao) && <p className="mt-requirement-location">{[etapa?.nome, talhao?.nome, entrada?.produto].filter(Boolean).join(" · ")}</p>}
        <p>{r.motivo}</p>
        {!pendente(r) && r.origem.valor && <p>{origens[r.origem.tipo] || r.origem.tipo}: <b>{r.origem.valor}</b>{r.origem.fonte && ` · ${r.origem.fonte}`}</p>}
        <details><summary>Finalidade e referência</summary><p>{r.finalidade}</p><p>Base: {r.baseTerritorial}; período do {r.baseTemporal.toLocaleLowerCase()}.</p>
          <p>Origem: {origens[r.origem.tipo] || r.origem.tipo}{r.origem.fonte && ` · ${r.origem.fonte}`}.</p>
          <p>Consumidores: {r.consumidores.map(c => nomes[c] || c).join(", ")}.</p></details>
      </div>
      {podeNavegar && r.situacao !== "DISPENSADO" && <button className="mt-text" onClick={() => void onDestino(r.destino)}
        aria-label={`${pendente(r) ? "Preencher" : "Conferir referência de"} ${r.rotulo}`}>{pendente(r) ? "Preencher" : "Conferir referência"}</button>}
    </li>;
  }
  return <section className="mt-calculation-guidance" aria-label="Cálculos deste Ciclo">
    <header><div><h2 ref={titulo} tabIndex={-1}>Cálculos deste Ciclo</h2><p>Confira os dados necessários e vá ao campo que precisa de atenção.</p></div><button className="mt-text" onClick={onFechar}>Fechar consulta</button></header>
    {!confirmado && <p role="status">Avaliação pendente: há alterações sem confirmação. Aguarde o salvamento ou resolva o conflito do rascunho.</p>}
    {confirmado && carregando && <p role="status">Consultando os dados salvos…</p>}
    {confirmado && erro && <div role="alert"><p>{erro}</p><button onClick={() => setTentativa(v => v + 1)}>Atualizar consulta</button></div>}
    {atual && <>{dados.somenteLeitura && <p>Somente leitura. {dados.aviso}</p>}
      {dados.calculos.filter(c => c.cobertura === "DISPONIVEL").map(calculo => <article key={calculo.motor}>
        <h3>{calculo.nome}</h3><p>{calculo.finalidade}</p>
        <p><strong>{calculo.aplicabilidade === "NAO_APLICAVEL" ? "Sem aplicação informada para este cálculo." : calculo.situacaoDados === "SUFICIENTES" ? "Dados suficientes; será calculado ao concluir." : "Dados pendentes"}</strong></p>
        <p>Resultado: {resultados[calculo.situacaoResultado] || "consulte a prévia"}.</p><p>{calculo.motivo}</p>
        {!!calculo.consumidores.length && <p>O resultado de Amônia alimenta {calculo.consumidores.map(c => nomes[c] || c).join(" e ")} na conclusão.</p>}
        <ul className="mt-requirement-list">{calculo.requisitos.filter(pendente).map(requisito)}</ul>
        <details className="mt-requirements-available"><summary>Dados disponíveis e condições ({calculo.requisitos.filter(r => !pendente(r)).length})</summary>
          <ul className="mt-requirement-list">{calculo.requisitos.filter(r => !pendente(r)).map(requisito)}</ul></details>
      </article>)}
      <details className="mt-other-calculations" open={dados.calculos.every(c => c.cobertura !== "DISPONIVEL")}><summary>Demais cálculos e cobertura da orientação</summary>
        {dados.calculos.some(c => c.cobertura === "NAO_DISPONIVEL") && <p>A orientação detalhada dos demais cálculos ainda não está disponível. Eles continuam funcionando na conclusão.</p>}
        <dl>{dados.calculos.filter(c => c.cobertura !== "DISPONIVEL").map(c => <div key={c.motor}><dt>{c.nome}</dt><dd>{c.cobertura !== "NAO_DISPONIVEL" && c.motivo} Resultado: {resultados[c.situacaoResultado] || "consulte a prévia"}.</dd></div>)}</dl>
      </details>
      <p className="mt-guidance-footnote">A consulta não calcula emissões. A conclusão confere novamente os dados e preserva as verificações de cada cálculo.</p>
    </>}
  </section>;
}

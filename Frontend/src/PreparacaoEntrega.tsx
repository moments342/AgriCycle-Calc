import { useEffect, useRef, useState } from "react";
import { campoPreparacaoAtivo, preparacaoEntregaApi, type CampoEntrega, type DadosEntrega, type PreparacaoEntregaDados } from "./preparacaoEntregaApi";
import { AjudaContextual } from "./AjudaContextual";
import { useComando } from "./useComando";
import type { ContribuicaoCiclo } from "./ciclosApi";
import type { GuardarSaida } from "./Ciclos";
import { ErroTrabalho } from "./trabalhoApi";
import "./preparacaoEntrega.css";
import { revisoesApi } from "./revisoesApi";

export function PreparacaoEntrega({ token, revisaoId, somenteLeitura, guardarSaida, fluxos, rotulosFluxos = {}, finalizada = false }: {
  token: string; revisaoId: string; somenteLeitura: boolean; guardarSaida: GuardarSaida; fluxos?: ContribuicaoCiclo[]; rotulosFluxos?: Record<string, string>;
  finalizada?: boolean;
}) {
  const [dados, setDados] = useState<PreparacaoEntregaDados | null>(null), [erro, setErro] = useState("");
  const [selecionado, setSelecionado] = useState("");
  const salvarPendente = useRef<(() => Promise<boolean>) | null>(null);
  const sequencia = useRef(0);
  function guardar(salvar: (() => Promise<boolean>) | null) { salvarPendente.current = salvar; guardarSaida(salvar); }
  async function carregar() {
    const pedido = ++sequencia.current;
    try {
      const resposta = finalizada ? (await revisoesApi.resultado(token, revisaoId)).preparacaoEntrega : await preparacaoEntregaApi.obter(token, revisaoId);
      if (pedido === sequencia.current) { setDados(resposta); setErro(""); }
    } catch (e) { if (pedido === sequencia.current) setErro(e instanceof Error ? e.message : "Não foi possível carregar os dados. Confira sua conexão e use Tentar novamente."); }
  }
  useEffect(() => { void carregar(); return () => { sequencia.current++; }; }, [token, revisaoId, finalizada]);
  const fluxoId = selecionado || fluxos?.[0]?.id;
  const qualidade = dados?.qualidades.find(q => q.chave === fluxoId && q.atual);
  return <section className="mt-delivery" aria-label={fluxos ? "Qualidade dos fluxos" : "Preparação das entregas"}>
    <div className="mt-section-head"><h2>{fluxos ? "Qualidade dos fluxos" : "Preparação das entregas"}</h2>
      <AjudaContextual sobre={fluxos ? "qualidade dos fluxos" : "preparação das entregas"}>{fluxos
        ? "Avalie cada contribuição com os dados disponíveis. As notas não são preenchidas automaticamente."
        : "Registre a cobertura e o produto de referência. Você pode salvar e retomar com campos pendentes. A completude desta preparação é distinta da prontidão para finalizar."}</AjudaContextual></div>
    {!fluxos && <p>{finalizada ? "Metadados preservados na finalização. Exportação indisponível nesta versão; os campos pendentes estão indicados abaixo." : "As entregas finais dependem da finalização da Revisão. A preparação ainda não gera arquivos."}</p>}
    {erro && <p role="alert">{erro}<button onClick={() => void carregar()}>Tentar novamente</button></p>}
    {!dados && !erro && <p role="status">Carregando preparação…</p>}
    {dados && <>
      {fluxos && <label>Contribuição para avaliar<select value={fluxoId ?? ""} onChange={async e => {
        const valor = e.target.value; if (!salvarPendente.current || await salvarPendente.current()) setSelecionado(valor);
      }}><option value="" disabled>Selecione uma contribuição</option>{fluxos.map(f => <option key={f.id} value={f.id}>{rotulosFluxos[f.id] || f.substancia}</option>)}</select></label>}
      {fluxos && !fluxos.length ? <p>A qualidade ficará disponível quando houver contribuições atuais.</p> : <EditorEntrega key={fluxos ? fluxoId : "metadados"}
        dados={dados} token={token} revisaoId={revisaoId} somenteLeitura={somenteLeitura} fluxoId={fluxos ? fluxoId : undefined}
        aoSalvar={setDados} guardarSaida={guardar} aoRecarregar={carregar} />}
      {(qualidade || (!fluxos && dados.autorId)) && <p className="mt-delivery-authorship">Último salvamento: {new Date(qualidade?.atualizadoEm ?? dados.atualizadoEm!).toLocaleString("pt-BR")} · Autor: {qualidade?.autorNome ?? dados.autorNome ?? "Identificado no histórico"}</p>}
      {!!dados.qualidades.filter(q => !q.atual).length && <p>As avaliações anteriores continuam no histórico. Avalie também os novos resultados; eles não recebem automaticamente as notas anteriores.</p>}
    </>}
  </section>;
}

function EditorEntrega({ dados, token, revisaoId, somenteLeitura, fluxoId, aoSalvar, guardarSaida, aoRecarregar }: {
  dados: PreparacaoEntregaDados; token: string; revisaoId: string; somenteLeitura: boolean; fluxoId?: string;
  aoSalvar: (dados: PreparacaoEntregaDados) => void; guardarSaida: GuardarSaida; aoRecarregar: () => Promise<void>;
}) {
  const original = fluxoId ? { qualidade: dados.qualidades.find(q => q.chave === fluxoId && q.atual)?.dados ?? {} } : dados.dados;
  const [valores, setValores] = useState<DadosEntrega>(original), [confirmado, setConfirmado] = useState(JSON.stringify(original));
  const [erro, setErro] = useState(""), [ocupado, setOcupado] = useState(false), [conflito, setConflito] = useState(false);
  const emCurso = useRef<Promise<boolean> | null>(null);
  const comando = useComando();
  const alterado = JSON.stringify(valores) !== confirmado;
  const campos = dados.campos.filter(c => campoPreparacaoAtivo(c.grupo, c.codigo) && (fluxoId ? c.grupo === "qualidade" : c.grupo !== "qualidade"));
  const pendencias = dados.pendencias.filter(p => campoPreparacaoAtivo(p.grupo, p.campo) && (fluxoId ? p.contribuicaoId === fluxoId : !p.contribuicaoId));
  useEffect(() => { setValores(original); setConfirmado(JSON.stringify(original)); }, [dados, fluxoId]);
  async function salvar(): Promise<boolean> {
    if (emCurso.current) return emCurso.current;
    if (!alterado || somenteLeitura) return true;
    if (conflito) return false;
    const executar = async () => {
      setOcupado(true); setErro("");
      try {
        const ativos = Object.fromEntries(Object.entries(valores).map(([grupo, itens]) => [grupo,
          Object.fromEntries(Object.entries(itens).filter(([codigo]) => campoPreparacaoAtivo(grupo, codigo)))]));
        const resposta = fluxoId
          ? await preparacaoEntregaApi.salvarQualidade(token, revisaoId, fluxoId, comando({ versaoEsperada: dados.revisaoVersao, dados: ativos.qualidade ?? {} }))
          : await preparacaoEntregaApi.salvarMetadados(token, revisaoId, comando({ versaoEsperada: dados.revisaoVersao, dados: ativos }));
        aoSalvar(resposta); setConfirmado(JSON.stringify(valores)); return true;
      } catch (e) { setErro(e instanceof Error ? e.message : "Não recebemos a confirmação do salvamento. Mantenha esta tela aberta e tente salvar novamente."); setConflito(e instanceof ErroTrabalho && e.status === 409); return false; }
      finally { setOcupado(false); emCurso.current = null; }
    };
    emCurso.current = executar(); return emCurso.current;
  }
  useEffect(() => {
    guardarSaida(salvar);
    const prevenir = (e: BeforeUnloadEvent) => { if (alterado) { e.preventDefault(); e.returnValue = ""; } };
    window.addEventListener("beforeunload", prevenir);
    return () => { guardarSaida(null); window.removeEventListener("beforeunload", prevenir); };
  }, [valores, confirmado, dados.revisaoVersao, conflito, somenteLeitura]);
  function alterar(c: CampoEntrega, valor: string | number | null) {
    setValores(v => ({ ...v, [c.grupo]: { ...v[c.grupo], [c.codigo]: valor } }));
  }
  return <form onSubmit={e => { e.preventDefault(); void salvar(); }}>
    {fluxoId && <AjudaContextual sobre="notas de qualidade">Pedigree Matrix: notas de 1 a 5. Consulte os critérios da sua avaliação e justifique no comentário.</AjudaContextual>}
    <fieldset disabled={somenteLeitura || ocupado || conflito} className="mt-delivery-fields">
      <legend>{fluxoId ? "Avaliação da contribuição" : "Metadados do Inventário"}</legend>
      {campos.map(c => <div key={`${c.grupo}-${c.codigo}`} className="mt-delivery-field"><label htmlFor={`entrega-${c.grupo}-${c.codigo}`}>{c.rotulo}</label>
        {c.tipo === "nota" ? <select id={`entrega-${c.grupo}-${c.codigo}`} value={valores[c.grupo]?.[c.codigo] ?? ""} onChange={e => alterar(c, e.target.value ? Number(e.target.value) : null)}>
          <option value="">Ainda não avaliado</option>{[1, 2, 3, 4, 5].map(n => <option key={n} value={n}>{n}</option>)}</select>
          : <textarea id={`entrega-${c.grupo}-${c.codigo}`} rows={2} maxLength={8000} value={valores[c.grupo]?.[c.codigo] ?? ""} inputMode={c.tipo === "decimal" ? "decimal" : undefined} onChange={e => alterar(c, c.tipo === "decimal" ? e.target.value.replace(",", ".") : e.target.value)} />}
      </div>)}
    </fieldset>
    {erro && <p role="alert" className="mt-error">{erro}</p>}
    {conflito && <button type="button" onClick={async () => {
      if (window.confirm("Substituir os campos desta tela pelos dados salvos? As alterações que ainda não foram salvas serão perdidas.")) { await aoRecarregar(); setConflito(false); setErro(""); }
    }}>Recarregar dados salvos</button>}
    {!somenteLeitura && <button className="mt-primary" disabled={ocupado || conflito || !alterado}>{ocupado ? "Salvando…" : fluxoId ? "Salvar qualidade" : "Salvar metadados"}</button>}
    <p role="status">{alterado ? "Há alterações ainda não salvas." : "Dados salvos."}</p>
    {!!pendencias.length && <><p>{pendencias.length} campos pendentes para a entrega</p><ul>{pendencias.map(p => <li key={`${p.grupo}-${p.campo}`}><a href={`#entrega-${p.grupo}-${p.campo}`}>{p.mensagem}</a></li>)}</ul></>}
    {!pendencias.length && <p>Preenchimento completo nesta seção.</p>}
  </form>;
}

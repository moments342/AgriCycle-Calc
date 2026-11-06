import { useEffect, useRef, useState } from "react";
import { campoPreparacaoAtivo, preparacaoEntregaApi, type CampoEntrega, type DadosEntrega, type PreparacaoEntregaDados } from "./preparacaoEntregaApi";
import { AjudaContextual } from "./AjudaContextual";
import { useComando } from "./useComando";
import type { GuardarSaida } from "./Ciclos";
import { ErroTrabalho } from "./trabalhoApi";
import "./preparacaoEntrega.css";
import { revisoesApi } from "./revisoesApi";

export function PreparacaoEntrega({ token, revisaoId, somenteLeitura, guardarSaida, finalizada = false }: {
  token: string; revisaoId: string; somenteLeitura: boolean; guardarSaida: GuardarSaida;
  finalizada?: boolean;
}) {
  const [dados, setDados] = useState<PreparacaoEntregaDados | null>(null), [erro, setErro] = useState("");
  const sequencia = useRef(0);
  async function carregar() {
    const pedido = ++sequencia.current;
    try {
      const resposta = finalizada ? (await revisoesApi.resultado(token, revisaoId)).preparacaoEntrega : await preparacaoEntregaApi.obter(token, revisaoId);
      if (pedido === sequencia.current) { setDados(resposta); setErro(""); }
    } catch (e) { if (pedido === sequencia.current) setErro(e instanceof Error ? e.message : "Não foi possível carregar os dados. Confira sua conexão e use Tentar novamente."); }
  }
  useEffect(() => { void carregar(); return () => { sequencia.current++; }; }, [token, revisaoId, finalizada]);
  return <section className="mt-delivery" aria-label="Preparação das entregas">
    <div className="mt-section-head"><h2>Preparação das entregas</h2>
      <AjudaContextual sobre="preparação das entregas">A cobertura descreve o período, o local e as tecnologias representados pela avaliação. O produto de referência identifica a produção à qual os resultados se referem. Registre essas informações para documentar o Inventário e complete depois o que faltar. Salvar a preparação não finaliza o Inventário nem gera arquivos de entrega.</AjudaContextual></div>
    <p>{finalizada ? "Metadados preservados na finalização. Campos pendentes exigem uma Revisão corretiva antes de gerar a entrega." : "As entregas finais dependem da finalização da Revisão e da preparação completa. Salvar estes campos não gera arquivos."}</p>
    {erro && <p role="alert">{erro}<button onClick={() => void carregar()}>Tentar novamente</button></p>}
    {!dados && !erro && <p role="status">Carregando preparação…</p>}
    {dados && <>
      <EditorEntrega dados={dados} token={token} revisaoId={revisaoId} somenteLeitura={somenteLeitura}
        aoSalvar={setDados} guardarSaida={guardarSaida} aoRecarregar={carregar} />
      {dados.autorId && <p className="mt-delivery-authorship">Último salvamento: {new Date(dados.atualizadoEm!).toLocaleString("pt-BR")} · Autor: {dados.autorNome ?? "Identificado no histórico"}</p>}
    </>}
  </section>;
}

function EditorEntrega({ dados, token, revisaoId, somenteLeitura, aoSalvar, guardarSaida, aoRecarregar }: {
  dados: PreparacaoEntregaDados; token: string; revisaoId: string; somenteLeitura: boolean;
  aoSalvar: (dados: PreparacaoEntregaDados) => void; guardarSaida: GuardarSaida; aoRecarregar: () => Promise<void>;
}) {
  const original = dados.dados;
  const [valores, setValores] = useState<DadosEntrega>(original), [confirmado, setConfirmado] = useState(JSON.stringify(original));
  const [erro, setErro] = useState(""), [ocupado, setOcupado] = useState(false), [conflito, setConflito] = useState(false);
  const emCurso = useRef<Promise<boolean> | null>(null);
  const comando = useComando();
  const alterado = JSON.stringify(valores) !== confirmado;
  const campos = dados.campos.filter(c => campoPreparacaoAtivo(c.grupo, c.codigo));
  const pendencias = dados.pendencias.filter(p => campoPreparacaoAtivo(p.grupo, p.campo) && !p.contribuicaoId);
  useEffect(() => { setValores(original); setConfirmado(JSON.stringify(original)); }, [dados]);
  async function salvar(): Promise<boolean> {
    if (emCurso.current) return emCurso.current;
    if (!alterado || somenteLeitura) return true;
    if (conflito) return false;
    const executar = async () => {
      setOcupado(true); setErro("");
      try {
        const ativos = Object.fromEntries(Object.entries(valores).map(([grupo, itens]) => [grupo,
          Object.fromEntries(Object.entries(itens).filter(([codigo]) => campoPreparacaoAtivo(grupo, codigo)))]));
        const resposta = await preparacaoEntregaApi.salvarMetadados(token, revisaoId, comando({ versaoEsperada: dados.revisaoVersao, dados: ativos }));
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
  return <form className="mt-delivery-editor" onSubmit={e => { e.preventDefault(); void salvar(); }}>
    <fieldset disabled={somenteLeitura || ocupado || conflito} className="mt-delivery-fields">
      <legend>Metadados do Inventário</legend>
      {campos.map(c => <div key={`${c.grupo}-${c.codigo}`} className="mt-delivery-field"><label htmlFor={`entrega-${c.grupo}-${c.codigo}`}>{c.rotulo}</label>
        {c.tipo === "nota" ? <select id={`entrega-${c.grupo}-${c.codigo}`} value={valores[c.grupo]?.[c.codigo] ?? ""} onChange={e => alterar(c, e.target.value ? Number(e.target.value) : null)}>
          <option value="">Ainda não avaliado</option>{[1, 2, 3, 4, 5].map(n => <option key={n} value={n}>{n}</option>)}</select>
          : <textarea id={`entrega-${c.grupo}-${c.codigo}`} rows={2} maxLength={8000} value={valores[c.grupo]?.[c.codigo] ?? ""} inputMode={c.tipo === "decimal" ? "decimal" : undefined} onChange={e => alterar(c, c.tipo === "decimal" ? e.target.value.replace(",", ".") : e.target.value)} />}
      </div>)}
    </fieldset>
    {erro && <p role="alert" className="mt-error">{erro}</p>}
    {(conflito || !somenteLeitura) && <div className="mt-actions mt-content-actions">{conflito && <button type="button" onClick={async () => {
      if (window.confirm("Substituir os campos desta tela pelos dados salvos? As alterações que ainda não foram salvas serão perdidas.")) { await aoRecarregar(); setConflito(false); setErro(""); }
    }}>Recarregar dados salvos</button>}
    {!somenteLeitura && <button className="mt-primary" disabled={ocupado || conflito || !alterado}>{ocupado ? "Salvando…" : "Salvar metadados"}</button>}</div>}
    <p role="status">{alterado ? "Há alterações ainda não salvas." : "Dados salvos."}</p>
    {!!pendencias.length && <><p>{pendencias.length} campos pendentes para a entrega</p><ul>{pendencias.map(p => <li key={`${p.grupo}-${p.campo}`}><a href={`#entrega-${p.grupo}-${p.campo}`}>{p.mensagem}</a></li>)}</ul></>}
    {!pendencias.length && <p>Preenchimento completo nesta seção.</p>}
  </form>;
}

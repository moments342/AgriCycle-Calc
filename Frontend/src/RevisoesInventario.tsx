import { useEffect, useState } from "react";
import { AjudaContextual } from "./AjudaContextual";
import { Dialogo } from "./Organizacao";
import { ErroTrabalho, trabalhoApi, type Inventario, type ContextoInventario } from "./trabalhoApi";
import { estadosRevisao, revisoesApi, type Prontidao, type PreparacaoNovaRevisao, type Revisao } from "./revisoesApi";
import { useComando } from "./useComando";
import { textoBloqueio } from "./ResultadosCiclo";
import "./revisoes.css";

type Acao = "finalizar" | "descartar" | "restaurar" | "corrigir" | "novo";
const titulos: Record<Acao, string> = { finalizar: "Finalizar inventário", descartar: "Descartar rascunho", restaurar: "Restaurar rascunho", corrigir: "Corrigir inventário", novo: "Criar rascunho vazio" };
const confirmacoes: Record<Acao, string> = { finalizar: "Confirmar finalização", descartar: "Confirmar descarte", restaurar: "Confirmar restauração", corrigir: "Criar revisão corretiva", novo: "Criar novo rascunho" };
const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não recebemos a confirmação desta ação. Mantenha esta tela aberta e tente novamente.";

export function GestaoRevisoes({ token, item, bloqueado, antesDeAbrir, onSelecionar, onAtualizado }: {
  token: string; item: Inventario; bloqueado: boolean; antesDeAbrir: () => Promise<boolean>;
  onSelecionar: (item: Inventario, resultados: boolean) => void; onAtualizado: (item: Inventario, resultados: boolean) => void;
}) {
  const [acao, setAcao] = useState<{ tipo: Acao; alvo: string } | null>(null);
  const [historico, setHistorico] = useState<Revisao[] | null>(null), [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const editavel = !bloqueado && item.rascunhoAtivoId === item.revisao.id && item.revisao.estado === "RASCUNHO";
  async function abrir(tipo: Acao, alvo = item.revisao.id) { if (await antesDeAbrir()) setAcao({ tipo, alvo }); }
  async function selecionar(id: string) {
    if (!await antesDeAbrir()) return;
    setOcupado(true); setErro("");
    try {
      const [atual, revisao] = await Promise.all([trabalhoApi.inventario(token, item.id), revisoesApi.obter(token, id)]);
      onSelecionar({ ...atual, revisao }, revisao.estado === "FINALIZADA");
    } catch (e) { setErro(mensagem(e)); } finally { setOcupado(false); }
  }
  return <section className="mt-revisions" aria-label="Revisões do Inventário">
    <div className="mt-section-head"><div><h2>Revisão {item.revisao.numero} · {item.revisao.id === item.revisaoOficialId ? "Oficial" : estadosRevisao[item.revisao.estado]}</h2>
      {!item.rascunhoAtivoId && <p>Sem rascunho ativo</p>}
      {item.revisao.id === item.rascunhoAtivoId && item.revisaoOficialId && <p>Correção em andamento. O Resultado oficial permanece preservado.</p>}
      {!item.revisaoOficialId && <p>Este Inventário ainda não tem resultado oficial. Conclua os Ciclos e finalize a Revisão quando as pendências estiverem resolvidas.</p>}
    </div><div className="mt-actions">
      {editavel && <button className="mt-primary" onClick={() => void abrir("finalizar")}>Conferir finalização</button>}
      {item.revisaoOficialId && <button disabled={ocupado} onClick={() => void selecionar(item.revisaoOficialId!)}>Ver Resultado oficial</button>}
      {item.rascunhoAtivoId && item.revisao.id !== item.rascunhoAtivoId && <button disabled={ocupado} onClick={() => void selecionar(item.rascunhoAtivoId!)}>Retomar rascunho</button>}
      {!bloqueado && !item.rascunhoAtivoId && <button className="mt-primary" onClick={() => void abrir(item.revisaoOficialId ? "corrigir" : "novo")}>{item.revisaoOficialId ? "Corrigir inventário" : "Criar rascunho vazio"}</button>}
    </div></div>
    <div className="mt-actions"><button className="mt-text" aria-expanded={!!historico} disabled={ocupado} onClick={async () => {
      if (historico) { setHistorico(null); return; }
      setOcupado(true); setErro("");
      try { setHistorico(await revisoesApi.listar(token, item.id)); } catch (e) { setErro(mensagem(e)); } finally { setOcupado(false); }
    }}>Histórico de Revisões</button>
      {editavel && <button className="mt-text" onClick={() => void abrir("descartar")}>Descartar rascunho</button>}
    </div>
    {erro && <p role="alert" className="mt-error">{erro}</p>}
    {historico && <ul className="mt-revision-history">{historico.map(r => <li key={r.id}>
      <div><strong>Revisão {r.numero}</strong><p>{r.id === item.revisaoOficialId ? "Oficial" : estadosRevisao[r.estado]} · {r.dataInicial.split("-").reverse().join("/")} a {r.dataFinal.split("-").reverse().join("/")}</p></div>
      <div className="mt-actions"><button disabled={ocupado} onClick={() => void selecionar(r.id)}>Consultar Revisão {r.numero}</button>
        {!bloqueado && r.estado === "DESCARTADA" && !item.rascunhoAtivoId && <button onClick={() => void abrir("restaurar", r.id)}>Restaurar Revisão {r.numero}</button>}</div>
    </li>)}</ul>}
    {acao && <ComandoRevisao key={`${acao.tipo}:${acao.alvo}`} token={token} item={item} acao={acao.tipo} alvo={acao.alvo} onFechar={() => setAcao(null)}
      onSalvo={atual => { setAcao(null); setHistorico(null); onAtualizado(atual, acao.tipo === "finalizar"); }} />}
  </section>;
}

function ComandoRevisao({ token, item, acao, alvo, onFechar, onSalvo }: {
  token: string; item: Inventario; acao: Acao; alvo: string; onFechar: () => void; onSalvo: (item: Inventario) => void;
}) {
  const [atual, setAtual] = useState<Inventario | null>(null), [revisao, setRevisao] = useState<Revisao | null>(null);
  const [pronta, setPronta] = useState<Prontidao | null>(null), [contexto, setContexto] = useState<ContextoInventario | null>(null);
  const [preparacao, setPreparacao] = useState<PreparacaoNovaRevisao>({ dataInicial: "", dataFinal: "", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: null });
  const [ocupado, setOcupado] = useState(false), [erro, setErro] = useState(""), [conflito, setConflito] = useState(false), [incerta, setIncerta] = useState(false);
  const comando = useComando();
  async function carregar() {
    setOcupado(true); setErro(""); setAtual(null);
    try {
      const [i, r] = await Promise.all([trabalhoApi.inventario(token, item.id), revisoesApi.obter(token, alvo)]);
      if (acao === "finalizar") setPronta(await revisoesApi.prontidao(token, alvo));
      if (acao === "novo") setContexto(await trabalhoApi.contexto(token, i.fazendaId));
      setAtual(i); setRevisao(r); setConflito(false);
    } catch (e) { setErro(mensagem(e)); } finally { setOcupado(false); }
  }
  useEffect(() => { void carregar(); }, []);
  async function confirmar(e: React.FormEvent) {
    e.preventDefault(); if (!atual || !revisao || conflito) return;
    setOcupado(true); setErro("");
    try {
      let resultado: Inventario;
      if (acao === "finalizar" && pronta) {
        await revisoesApi.finalizar(token, alvo, comando({ versaoEsperada: pronta.revisaoVersao, versoesCiclos: pronta.versoesCiclos }));
        resultado = await trabalhoApi.inventario(token, item.id);
      } else if (acao === "descartar" || acao === "restaurar") {
        resultado = await revisoesApi[acao](token, alvo, comando({ versaoEsperada: revisao.versao, inventarioVersaoEsperada: atual.versao }));
      } else {
        resultado = await revisoesApi.criar(token, atual.id, comando({ versaoEsperada: atual.versao, origemRevisaoId: atual.revisaoOficialId, ...(acao === "novo" ? { preparacao } : {}) }));
      }
      setIncerta(false); onSalvo(resultado);
    } catch (e) {
      setErro(mensagem(e));
      const rejeitada = e instanceof ErroTrabalho && e.status < 500;
      setIncerta(!rejeitada); setConflito(rejeitada);
    } finally { setOcupado(false); }
  }
  return <Dialogo titulo={titulos[acao]} ocupado={ocupado || incerta} onFechar={onFechar}>
    <form onSubmit={confirmar}>
      {ocupado && <p role="status">Conferindo a Revisão…</p>}
      {acao === "finalizar" && pronta && <>
        <p>A Revisão {revisao?.numero} será preservada como Resultado oficial. Correções posteriores serão feitas em outro rascunho.</p>
        <AjudaContextual sobre="finalização do Inventário">A conferência usa os Ciclos, cálculos e contribuições atuais. Finalizar preserva o Resultado oficial e não executa motores novamente; a preparação não gera arquivos de exportação.</AjudaContextual>
        <ul className="mt-readiness">{pronta.checklist.map(c => <li key={c.codigo}><span className={c.atendido ? "mt-ready" : "mt-pending"}>{c.atendido ? "Conferido" : "Pendente"}</span><span>{c.mensagem}</span></li>)}</ul>
        {!!pronta.motivosPublicacao.length && <details><summary>Detalhar pendências</summary><ul>{pronta.motivosPublicacao.map(m => <li key={m}>{textoBloqueio(m)}</li>)}</ul></details>}
        {!pronta.preparacaoCompleta && <p className="mt-readonly">Há {pronta.pendenciasEntrega.length} campos de metadados ou qualidade pendentes. A exportação ficará indisponível; esses dados também serão congelados ao finalizar.</p>}
      </>}
      {acao === "descartar" && <p>A Revisão {revisao?.numero} sairá do trabalho corrente. Seus Ciclos e histórico serão preservados para restauração.</p>}
      {acao === "restaurar" && <p>A Revisão {revisao?.numero} voltará ao trabalho corrente com o mesmo conteúdo e número.</p>}
      {acao === "corrigir" && <><p>A nova Revisão copiará os dados da oficial mais recente com o contexto e os catálogos preservados na original. Os Ciclos começarão em rascunho e precisarão ser conferidos e concluídos novamente.</p><AjudaContextual sobre="correção do Inventário">A adoção de cadastros ou referências atuais é uma ação explícita em Escopo e contexto. Copiar conserva as personalizações e não copia resultados como atuais.</AjudaContextual></>}
      {acao === "novo" && <><p>Como ainda não há uma Revisão oficial, a nova Revisão começará vazia. Preencha os dados para prepará-la.</p>
        <fieldset disabled={ocupado || incerta} className="mt-new-revision"><label>Data inicial da nova Revisão<input type="date" required value={preparacao.dataInicial} onChange={e => setPreparacao(p => ({ ...p, dataInicial: e.target.value }))} /></label>
          <label>Data final da nova Revisão<input type="date" required min={preparacao.dataInicial} value={preparacao.dataFinal} onChange={e => setPreparacao(p => ({ ...p, dataFinal: e.target.value }))} /></label>
          <label>Organização territorial<select value={preparacao.modoTerritorial} onChange={e => setPreparacao(p => ({ ...p, modoTerritorial: e.target.value as PreparacaoNovaRevisao["modoTerritorial"], talhaoIds: [] }))}><option value="SEM_TALHOES">Sem Talhões</option><option value="COM_TALHOES">Com Talhões</option></select></label>
          {preparacao.modoTerritorial === "COM_TALHOES" && <div>{contexto?.talhoes.length ? contexto.talhoes.map(t => <label key={t.id}><input type="checkbox" checked={preparacao.talhaoIds.includes(t.id)} onChange={e => setPreparacao(p => ({ ...p, talhaoIds: e.target.checked ? [...p.talhaoIds, t.id] : p.talhaoIds.filter(id => id !== t.id) }))} />{t.nome}</label>) : <p>Cadastre Talhões na Fazenda antes de usar este modo.</p>}</div>}
          <label>Condição climática<select value={preparacao.condicaoClimatica ?? ""} onChange={e => setPreparacao(p => ({ ...p, condicaoClimatica: (e.target.value || null) as PreparacaoNovaRevisao["condicaoClimatica"] }))}><option value="">Confirmar quando necessário</option><option value="COOL">Frio (Cool)</option><option value="TEMPERATE">Temperado (Temperate)</option><option value="WARM">Quente (Warm)</option></select></label>
        </fieldset></>}
      {erro && <p role="alert" className="mt-error">{erro}</p>}
      {incerta && <p role="status">Não recebemos a confirmação. Use novamente o botão de confirmar para recuperar o resultado da mesma tentativa.</p>}
      {(conflito || (!atual && erro)) && <button type="button" disabled={ocupado} onClick={() => void carregar()}>Conferir novamente</button>}
      <div className="mt-form-footer"><button type="button" className="mt-text" disabled={ocupado || incerta} onClick={onFechar}>Voltar</button>
        <button className="mt-primary" disabled={ocupado || !atual || conflito || (acao === "finalizar" && !pronta?.pronta) || (acao === "novo" && preparacao.modoTerritorial === "COM_TALHOES" && !preparacao.talhaoIds.length)}>{confirmacoes[acao]}</button></div>
    </form>
  </Dialogo>;
}

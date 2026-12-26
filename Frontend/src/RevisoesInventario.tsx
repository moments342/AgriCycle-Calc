import { useEffect, useState, type ReactNode } from "react";
import { Dialogo } from "./Organizacao";
import { ErroTrabalho, trabalhoApi, type Inventario, type ContextoInventario } from "./trabalhoApi";
import { estadosRevisao, revisoesApi, type Prontidao, type PreparacaoNovaRevisao, type Revisao } from "./revisoesApi";
import { dataCivil } from "./formatacaoTrabalho";
import { useComando } from "./useComando";
import { textoBloqueio } from "./ResultadosCiclo";
import "./revisoes.css";
import { IconeInventario } from "./IconeInventario";

type Acao = "finalizar" | "descartar" | "restaurar" | "corrigir" | "novo";
const titulos: Record<Acao, string> = { finalizar: "Finalizar inventário", descartar: "Descartar rascunho", restaurar: "Restaurar rascunho", corrigir: "Corrigir inventário", novo: "Criar rascunho vazio" };
const confirmacoes: Record<Acao, string> = { finalizar: "Confirmar finalização", descartar: "Confirmar descarte", restaurar: "Confirmar restauração", corrigir: "Criar revisão corretiva", novo: "Criar novo rascunho" };
const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não recebemos a confirmação desta ação. Mantenha esta tela aberta e tente novamente.";

export function GestaoRevisoes({ token, item, bloqueado, antesDeAbrir, onSelecionar, onAtualizado, onVerPendencias, children }: {
  onVerPendencias?: () => void;
  token: string; item: Inventario; bloqueado: boolean; antesDeAbrir: () => Promise<boolean>;
  onSelecionar: (item: Inventario, resultados: boolean) => void; onAtualizado: (item: Inventario, resultados: boolean) => void;
  children: (controles: { acoes: ReactNode; historico: ReactNode; descarte: ReactNode; erro: ReactNode; possuiAcoes: boolean; conferirFinalizacao?: () => void }) => ReactNode;
}) {
  const [acao, setAcao] = useState<{ tipo: Acao; alvo: string } | null>(null);
  const [historico, setHistorico] = useState<Revisao[] | null>(null), [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false);
  const editavel = !bloqueado && item.rascunhoAtivoId === item.revisao.id && item.revisao.estado === "RASCUNHO";
  async function abrir(tipo: Acao, alvo = item.revisao.id) { if (await antesDeAbrir()) { setHistorico(null); setAcao({ tipo, alvo }); } }
  async function selecionar(id: string) {
    if (!await antesDeAbrir()) return;
    setOcupado(true); setErro("");
    try {
      const [atual, revisao] = await Promise.all([trabalhoApi.inventario(token, item.id), revisoesApi.obter(token, id)]);
      onSelecionar({ ...atual, revisao }, revisao.estado === "FINALIZADA");
      setHistorico(null);
    } catch (e) { setErro(mensagem(e)); } finally { setOcupado(false); }
  }
  const conferirFinalizacao = editavel ? () => void abrir("finalizar") : undefined;
  const acoes = <>
      {conferirFinalizacao && <button className="mt-primary" onClick={conferirFinalizacao}>Conferir finalização</button>}
      {item.revisaoOficialId && <button disabled={ocupado} onClick={() => void selecionar(item.revisaoOficialId!)}>Ver Resultado oficial</button>}
      {item.rascunhoAtivoId && item.revisao.id !== item.rascunhoAtivoId && <button disabled={ocupado} onClick={() => void selecionar(item.rascunhoAtivoId!)}>Retomar rascunho</button>}
      {!bloqueado && !item.rascunhoAtivoId && <button className="mt-primary" onClick={() => void abrir(item.revisaoOficialId ? "corrigir" : "novo")}>{item.revisaoOficialId ? "Corrigir inventário" : "Criar rascunho vazio"}</button>}
    </>;
  const botaoHistorico = <button className="mt-text" aria-haspopup="dialog" disabled={ocupado} onClick={async () => {
      setOcupado(true); setErro("");
      try { setHistorico(await revisoesApi.listar(token, item.id)); } catch (e) { setErro(mensagem(e)); } finally { setOcupado(false); }
    }}><IconeInventario nome="history" />Histórico de Revisões</button>;
  return <>
    {children({ acoes, conferirFinalizacao, historico: botaoHistorico, descarte: editavel && <button className="mt-text" onClick={() => void abrir("descartar")}>Descartar rascunho</button>, erro: erro && !historico && <p role="alert" className="mt-error">{erro}</p>, possuiAcoes: editavel || !!item.revisaoOficialId || !!(item.rascunhoAtivoId && item.revisao.id !== item.rascunhoAtivoId) || !bloqueado && !item.rascunhoAtivoId })}
    {historico && <Dialogo titulo="Histórico de Revisões" ocupado={ocupado} onFechar={() => setHistorico(null)}>
      {erro && <p role="alert" className="mt-error">{erro}</p>}
      <ul className="mt-revision-history">{historico.map(r => <li key={r.id}>
      <div><strong>Revisão {r.numero}</strong><p>{r.id === item.revisaoOficialId ? "Oficial" : estadosRevisao[r.estado]} · {dataCivil(r.dataInicial)} a {dataCivil(r.dataFinal)}</p></div>
      <div className="mt-actions"><button disabled={ocupado} onClick={() => void selecionar(r.id)}>Consultar Revisão {r.numero}</button>
        {!bloqueado && r.estado === "DESCARTADA" && !item.rascunhoAtivoId && <button onClick={() => void abrir("restaurar", r.id)}>Restaurar Revisão {r.numero}</button>}</div>
    </li>)}</ul></Dialogo>}
    {acao && <ComandoRevisao key={`${acao.tipo}:${acao.alvo}`} token={token} item={item} acao={acao.tipo} alvo={acao.alvo} onFechar={() => setAcao(null)}
      onVerPendencias={onVerPendencias && (() => { setAcao(null); onVerPendencias(); })}
      onSalvo={atual => { setAcao(null); setHistorico(null); onAtualizado(atual, acao.tipo === "finalizar"); }} />}
  </>;
}

function ComandoRevisao({ token, item, acao, alvo, onFechar, onSalvo, onVerPendencias }: {
  onVerPendencias?: () => void;
  token: string; item: Inventario; acao: Acao; alvo: string; onFechar: () => void; onSalvo: (item: Inventario) => void;
}) {
  const [atual, setAtual] = useState<Inventario | null>(null), [revisao, setRevisao] = useState<Revisao | null>(null);
  const [pronta, setPronta] = useState<Prontidao | null>(null), [contexto, setContexto] = useState<ContextoInventario | null>(null);
  const [preparacao, setPreparacao] = useState<PreparacaoNovaRevisao>({ dataInicial: "", dataFinal: "", modoTerritorial: "SEM_TALHOES", talhaoIds: [], condicaoClimatica: "WARM" });
  const [ocupado, setOcupado] = useState(false), [erro, setErro] = useState(""), [conflito, setConflito] = useState(false), [incerta, setIncerta] = useState(false);
  const comando = useComando();
  async function carregar() {
    setOcupado(true); setErro(""); setAtual(null); setPronta(null); setRevisao(null); setContexto(null);
    try {
      const [i, r] = await Promise.all([trabalhoApi.inventario(token, item.id), revisoesApi.obter(token, alvo)]);
      if (acao === "finalizar") setPronta(await revisoesApi.prontidao(token, alvo));
      if (acao === "novo") setContexto(await trabalhoApi.contexto(token, i.fazendaId));
      setAtual(i); setRevisao(r); setConflito(false);
    } catch (e) { setErro(mensagem(e)); } finally { setOcupado(false); }
  }
  useEffect(() => { void carregar(); }, []);
  async function confirmar(e: React.FormEvent) {
    e.preventDefault(); if (!atual || !revisao || conflito || ocupado || (acao === "finalizar" && !pronta?.pronta)) return;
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
  const detalhes = [...new Set(pronta?.motivosPublicacao.filter(m => !pronta.bloqueios.some(b => b.codigo === m)).map(textoBloqueio))];
  return <Dialogo titulo={titulos[acao]} ocupado={ocupado || incerta} onFechar={onFechar}>
    <form onSubmit={confirmar}>
      {ocupado && <p role="status">Conferindo a Revisão…</p>}
      {acao === "finalizar" && pronta && <>
        {pronta.pronta ? <>
          <p>A Revisão {revisao?.numero} será preservada como Resultado oficial. Correções posteriores serão feitas em outro rascunho.</p>
          <p>Após a finalização, acesse Exportações para gerar o PDF e o pacote ICV.</p>
        </> : <p role="status">Resolva as pendências da Revisão {revisao?.numero} antes de finalizar o Inventário.</p>}
        <ul className="mt-readiness">{pronta.checklist.map(c => <li key={c.codigo}><span className={c.atendido ? "mt-ready" : "mt-pending"}>{c.atendido ? "Conferido" : "Pendente"}</span><span>{c.mensagem}</span></li>)}</ul>
        {detalhes.length > 0 && <details><summary>Detalhar pendências</summary><ul>{detalhes.map(m => <li key={m}>{m}</li>)}</ul></details>}
        {!pronta.pronta && pronta.bloqueios.some(b => b.codigo === "MOTORES_NAO_ATUAIS") && onVerPendencias &&
          <button type="button" disabled={ocupado || incerta} onClick={onVerPendencias}>Ver cálculos pendentes</button>}
      </>}
      {acao === "descartar" && revisao && <p>A Revisão {revisao.numero} deixará de ser o rascunho ativo. Seus Ciclos e histórico serão preservados para restauração.</p>}
      {acao === "restaurar" && revisao && <p>A Revisão {revisao.numero} voltará a ser o rascunho ativo, com o mesmo conteúdo e número.</p>}
      {acao === "corrigir" && <><p>A nova Revisão copiará os dados da oficial mais recente, incluindo as personalizações, o contexto e os catálogos. O sistema verificará os Ciclos copiados e atualizará os cálculos automaticamente.</p><p>Para adotar cadastros ou referências atuais, use Escopo e contexto. A nova Revisão só se torna oficial quando você finalizar o Inventário.</p></>}
      {acao === "novo" && contexto && <><p>O novo rascunho começará sem Ciclos. Escolha o período e a organização territorial.</p>
        <fieldset disabled={ocupado || incerta} className="mt-new-revision"><label>Data inicial da nova Revisão<input type="date" required value={preparacao.dataInicial} onChange={e => setPreparacao(p => ({ ...p, dataInicial: e.target.value }))} /></label>
          <label>Data final da nova Revisão<input type="date" required min={preparacao.dataInicial} value={preparacao.dataFinal} onChange={e => setPreparacao(p => ({ ...p, dataFinal: e.target.value }))} /></label>
          <label>Organização territorial<select value={preparacao.modoTerritorial} onChange={e => setPreparacao(p => ({ ...p, modoTerritorial: e.target.value as PreparacaoNovaRevisao["modoTerritorial"], talhaoIds: [] }))}><option value="SEM_TALHOES">Sem Talhões</option><option value="COM_TALHOES">Com Talhões</option></select></label>
          {preparacao.modoTerritorial === "COM_TALHOES" && <div>{contexto?.talhoes.length ? contexto.talhoes.map(t => <label className="mt-check" key={t.id}><input type="checkbox" checked={preparacao.talhaoIds.includes(t.id)} onChange={e => setPreparacao(p => ({ ...p, talhaoIds: e.target.checked ? [...p.talhaoIds, t.id] : p.talhaoIds.filter(id => id !== t.id) }))} />{t.nome}</label>) : <p>Cadastre Talhões na Fazenda antes de usar este modo.</p>}</div>}
          <p>Condição climática: Quente.</p>
        </fieldset></>}
      {erro && <p role="alert" className="mt-error">{erro}</p>}
      {incerta && <p role="status">Não recebemos a confirmação. Use novamente o botão de confirmar para recuperar o resultado da mesma tentativa.</p>}
      {(conflito || (!atual && erro)) && <button type="button" disabled={ocupado} onClick={() => void carregar()}>Conferir novamente</button>}
      <div className="mt-form-footer"><button type="button" className="mt-text" disabled={ocupado || incerta} onClick={onFechar}>Voltar</button>
        <button className="mt-primary" disabled={ocupado || !atual || conflito || (acao === "finalizar" && !pronta?.pronta) || (acao === "novo" && preparacao.modoTerritorial === "COM_TALHOES" && !preparacao.talhaoIds.length)}>{confirmacoes[acao]}</button></div>
    </form>
  </Dialogo>;
}

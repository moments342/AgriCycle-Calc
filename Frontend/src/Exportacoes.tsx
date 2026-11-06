import { useEffect, useRef, useState } from "react";
import { exportacoesApi, type Exportacao, type GerarExportacao, type PreparacaoExportacao } from "./exportacoesApi";
import { PreparacaoEntrega } from "./PreparacaoEntrega";
import type { GuardarSaida } from "./Ciclos";
import type { Inventario } from "./trabalhoApi";
import "./exportacoes.css";

const nomes: Record<string, string> = { IDENTIFICACAO: "Identificação e período", PRODUCAO: "Produção", INSUMOS: "Insumos agrícolas",
  RESULTADOS: "Resultados ambientais", METODOLOGIA: "Metodologia e referências", RASTREABILIDADE: "Rastreabilidade" };
const escopos: Record<string, string> = { FAZENDA: "Fazenda consolidada", CULTURA: "Cultura", TALHAO: "Talhão", CICLO: "Ciclo produtivo" };

export function Exportacoes({ token, item, bloqueado, somenteLeitura, guardarSaida }: {
  token: string; item: Inventario; bloqueado: boolean; somenteLeitura: boolean; guardarSaida: GuardarSaida;
}) {
  const [prep, setPrep] = useState<PreparacaoExportacao | null>(null), [historico, setHistorico] = useState<Exportacao[]>([]);
  const [erro, setErro] = useState(""), [aviso, setAviso] = useState(""), [ocupado, setOcupado] = useState(false);
  const [escopo, setEscopo] = useState("FAZENDA"), [selecao, setSelecao] = useState("");
  const [modulos, setModulos] = useState(Object.keys(nomes));
  const tentativa = useRef<GerarExportacao | null>(null), sequencia = useRef(0), gerando = useRef(false);
  async function carregar() {
    const pedido = ++sequencia.current;
    setErro("");
    try {
      const [preparacao, lista] = await Promise.all([exportacoesApi.preparacao(token, item.revisao.id), exportacoesApi.listar(token, item.id)]);
      if (pedido === sequencia.current) { setPrep(preparacao); setHistorico(lista); }
    } catch (e) { if (pedido === sequencia.current) setErro(e instanceof Error ? e.message : "Não foi possível carregar as exportações."); }
  }
  useEffect(() => { setPrep(null); setHistorico([]); tentativa.current = null; void carregar(); return () => { sequencia.current++; }; }, [token, item.id, item.revisao.id]);
  const culturas = [...new Set(prep?.ciclos.map(c => c.documento.culturaCodigo) ?? [])];
  const historica = item.revisao.estado === "FINALIZADA" && item.revisao.id !== item.revisaoOficialId;
  const opcoes = escopo === "CULTURA" ? culturas.map(c => ({ id: c, nome: item.revisao.contexto.catalogos.culturas.dados.find(d => d.codigo === c)?.nome ?? c }))
    : escopo === "CICLO" ? (prep?.ciclos ?? []).map(c => ({ id: c.id, nome: c.documento.nome || `Ciclo ${c.numero}` }))
      : item.revisao.contexto.talhoes.map(t => ({ id: t.id, nome: t.nome }));
  async function gerar() {
    if (!prep || gerando.current) return;
    gerando.current = true; setOcupado(true); setErro(""); setAviso("");
    const dados = { revisaoId: item.revisao.id, versaoEsperada: prep.versaoEsperada, escopo, selecao: escopo === "FAZENDA" ? undefined : selecao, modulos, perfil: "CANONICO" };
    const anterior = tentativa.current;
    const chaveIdempotente = anterior && JSON.stringify({ ...anterior, chaveIdempotente: undefined }) === JSON.stringify(dados) ? anterior.chaveIdempotente : crypto.randomUUID();
    tentativa.current = { ...dados, chaveIdempotente };
    try {
      const gerada = await exportacoesApi.gerar(token, item.id, tentativa.current);
      setHistorico(lista => [gerada, ...lista.filter(e => e.id !== gerada.id)]); tentativa.current = null;
      setAviso("Exportação gerada. Os arquivos estão disponíveis no histórico abaixo.");
    } catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível gerar os arquivos. Tente novamente."); }
    finally { gerando.current = false; setOcupado(false); }
  }
  async function baixar(e: Exportacao, tipo: "ICV" | "PDF") {
    setOcupado(true); setErro("");
    try { await exportacoesApi.baixar(token, e.id, tipo); }
    catch (error) { setErro(error instanceof Error ? error.message : "Não foi possível baixar o arquivo. Tente novamente."); }
    finally { setOcupado(false); }
  }
  return <div className="mt-exports">
    <section className="mt-export-center" aria-labelledby="exportacoes-titulo">
      <h2 id="exportacoes-titulo">Centro de exportações</h2>
      <p>{bloqueado ? "Consulte as entregas preservadas e baixe seus arquivos. Cada entrega conserva o recorte e os resultados usados na geração." : "Gere os arquivos da Revisão finalizada. Cada entrega conserva o recorte escolhido e os resultados usados na geração."}</p>
      {!prep && !erro && <p role="status">Carregando exportações…</p>}
      {prep && <>
        {!!prep.pendencias.length && <div className="mt-export-pending"><p>{historica ? "Selecione a Revisão oficial atual do Inventário para gerar outra entrega. Os downloads históricos continuam disponíveis." : item.revisao.estado === "FINALIZADA" ? "Esta Revisão precisa de uma correção para completar os metadados e o fluxo de referência antes da exportação." : "Finalize a Revisão após concluir os Ciclos e preparar a entrega."}</p>
          {item.revisao.estado === "FINALIZADA" && <details><summary>Ver {prep.pendencias.length} pendências da entrega</summary><ul>{prep.pendencias.map(p => <li key={p}>{p}</li>)}</ul></details>}</div>}
        {!bloqueado && <form onSubmit={e => { e.preventDefault(); void gerar(); }}>
          <fieldset disabled={ocupado || bloqueado || historica || !prep.podeGerar}>
            <legend>Composição da entrega</legend>
            <div className="mt-export-scope"><div className="mt-export-field"><label htmlFor="exportacao-escopo">Escopo</label><select id="exportacao-escopo" value={escopo} onChange={e => { setEscopo(e.target.value); setSelecao(""); }}>
              {Object.entries(escopos).map(([id, nome]) => <option key={id} value={id}>{nome}</option>)}
            </select></div>
            {escopo !== "FAZENDA" && <div className="mt-export-field"><label htmlFor="exportacao-selecao">{escopos[escopo]} para exportar</label><select id="exportacao-selecao" required value={selecao} onChange={e => setSelecao(e.target.value)}>
              <option value="">Selecione</option>{opcoes.map(o => <option key={o.id} value={o.id}>{o.nome}</option>)}
            </select></div>}</div>
            {escopo === "TALHAO" && <p>Resultados consolidados de um Ciclo com vários Talhões exigem a exportação do Ciclo completo.</p>}
            <fieldset className="mt-export-modules"><legend>Conteúdo</legend>{Object.entries(nomes).map(([id, nome]) => <label key={id}>
              <input type="checkbox" checked={modulos.includes(id)} onChange={e => setModulos(m => e.target.checked ? [...m, id] : m.filter(v => v !== id))} />{nome}</label>)}</fieldset>
            <p className="mt-export-detail">O pacote ICV contém os CSVs de fluxos e declarações, metadados e os registros de integridade. O contexto técnico obrigatório acompanha qualquer composição.</p>
            <button className="mt-primary" disabled={!modulos.length || (escopo !== "FAZENDA" && !selecao)}>{ocupado && gerando.current ? "Gerando arquivos…" : "Gerar exportação"}</button>
          </fieldset>
        </form>}
        {bloqueado && <p>Consulta disponível. Somente o Assistente responsável com acesso de edição pode gerar outra exportação.</p>}
      </>}
      {erro && <div role="alert" className="mt-error"><p>{erro}</p><button disabled={ocupado} onClick={() => void carregar()}>Recarregar exportações</button></div>}
      {aviso && <p role="status">{aviso}</p>}
      <div className="mt-export-history"><h3>Exportações geradas</h3>
        {prep && !historico.length && <p>Nenhuma exportação gerada para este Inventário.</p>}
        <ul>{historico.map(e => <li key={e.id}><div><strong>Revisão {e.revisaoNumero} · {escopos[e.escopo] ?? e.escopo}</strong>
          {e.selecaoNome && <p>{e.selecaoNome}</p>}
          <p>{new Date(e.criadoEm).toLocaleString("pt-BR")} · {e.autorNome}</p><p>{e.modulos.map(m => nomes[m] ?? m).join(" · ")}</p>
          <details><summary>Identificação e integridade</summary><p>Exportação: {e.id}</p><p>SHA-256 dos dados: {e.snapshotSha256}</p></details></div>
          <div className="mt-export-downloads">{e.arquivos.PDF && <button disabled={ocupado} onClick={() => void baixar(e, "PDF")} aria-label={`Baixar PDF da Revisão ${e.revisaoNumero}`}>Baixar PDF</button>}
            <button disabled={ocupado} onClick={() => void baixar(e, "ICV")} aria-label={`Baixar ICV da Revisão ${e.revisaoNumero}`}>Baixar ICV (ZIP)</button></div></li>)}</ul>
      </div>
    </section>
    <PreparacaoEntrega token={token} revisaoId={item.revisao.id} finalizada={item.revisao.estado === "FINALIZADA"} somenteLeitura={somenteLeitura} guardarSaida={guardarSaida} />
  </div>;
}

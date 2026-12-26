import { useEffect, useRef, useState } from "react";
import { exportacoesApi, type Exportacao, type GerarExportacao, type PreparacaoExportacao } from "./exportacoesApi";
import type { Inventario } from "./trabalhoApi";
import { rotuloCultura } from "./rotulosCatalogos";
import "./exportacoes.css";

const nomes: Record<string, string> = { IDENTIFICACAO: "Identificação e período", PRODUCAO: "Produção", INSUMOS: "Insumos agrícolas",
  RESULTADOS: "Resultados ambientais", METODOLOGIA: "Metodologia e referências", RASTREABILIDADE: "Rastreabilidade" };
const escopos: Record<string, string> = { FAZENDA: "Fazenda consolidada", CULTURA: "Cultura", TALHAO: "Talhão", CICLO: "Ciclo produtivo" };

function orientarEntrega(estado: string, historica: boolean, bloqueado: boolean) {
  if (historica && bloqueado) return "Esta é uma Revisão anterior. Os arquivos já gerados continuam disponíveis no histórico.";
  if (historica) return "Selecione a Revisão oficial atual do Inventário para gerar outra entrega. Os downloads históricos continuam disponíveis.";
  if (estado === "FINALIZADA") return "Confira as pendências dos resultados oficiais antes da exportação.";
  if (estado === "DESCARTADA") return "Esta Revisão foi descartada. As entregas anteriores continuam disponíveis no histórico.";
  return bloqueado ? "As exportações desta Revisão estarão disponíveis após a finalização do Inventário."
    : "Finalize o Inventário para liberar as exportações desta Revisão.";
}

export function Exportacoes({ token, item, bloqueado }: {
  token: string; item: Inventario; bloqueado: boolean;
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
  // O recorte por Talhão só é válido se todos os Ciclos que o incluem forem exclusivos dele.
  const talhoes = item.revisao.contexto.talhoes.filter(t => {
    const participantes = prep?.ciclos.filter(c => c.documento.areasTalhoes?.some(a => a.talhaoId === t.id)) ?? [];
    return participantes.length > 0 && participantes.every(c => c.documento.areasTalhoes?.length === 1);
  });
  const orientacao = orientarEntrega(item.revisao.estado, historica, bloqueado);
  const pendencias = [...new Set(prep?.pendencias.filter(p => p !== orientacao).map(p =>
    p === "Resultados oficiais válidos" ? "Os resultados oficiais estão ausentes ou têm pendências de validação." : p))];
  const opcoes = escopo === "CULTURA" ? culturas.map(c => ({
    id: c, nome: rotuloCultura(c, item.revisao.contexto.catalogos.culturas.dados.find(d => d.codigo === c)?.nome ?? c),
  }))
    : escopo === "CICLO" ? (prep?.ciclos ?? []).map(c => ({ id: c.id, nome: c.documento.nome || `Ciclo ${c.numero}` }))
      : talhoes.map(t => ({ id: t.id, nome: t.nome }));
  async function gerar() {
    if (!prep?.podeGerar || bloqueado || historica || gerando.current || !modulos.length || (escopo !== "FAZENDA" && !opcoes.some(o => o.id === selecao))) return;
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
    setOcupado(true); setErro(""); setAviso("");
    try { await exportacoesApi.baixar(token, e.id, tipo); }
    catch (error) { setErro(error instanceof Error ? error.message : "Não foi possível baixar o arquivo. Tente novamente."); }
    finally { setOcupado(false); }
  }
  return <div className="mt-exports">
    <section className="mt-export-center" aria-labelledby="exportacoes-titulo">
      <h2 id="exportacoes-titulo">Centro de exportações</h2>
      <p>{bloqueado ? "Você pode baixar os arquivos do histórico. Somente o Assistente responsável com acesso de edição pode gerar outra exportação." : "Cada exportação reúne um relatório em PDF e um pacote de dados ICV do mesmo recorte."}</p>
      {!prep && !erro && <p role="status">Carregando exportações…</p>}
      {prep && <>
        {!!prep.pendencias.length && <div className="mt-export-pending"><p>{orientacao}</p>
          {item.revisao.estado === "FINALIZADA" && !historica && pendencias.length > 0 && <details><summary>{pendencias.length === 1 ? "Ver pendência da entrega" : `Ver ${pendencias.length} pendências da entrega`}</summary><ul>{pendencias.map(p => <li key={p}>{p}</li>)}</ul></details>}</div>}
        {!bloqueado && <form onSubmit={e => { e.preventDefault(); void gerar(); }}>
          <fieldset disabled={ocupado || bloqueado || historica || !prep.podeGerar}>
            <legend>Composição da entrega</legend>
            <div className="mt-export-scope"><div className="mt-export-field"><label htmlFor="exportacao-escopo">Escopo</label><select id="exportacao-escopo" value={escopo} onChange={e => { setEscopo(e.target.value); setSelecao(""); }}>
              {Object.entries(escopos).map(([id, nome]) => <option key={id} value={id} disabled={id === "TALHAO" && !talhoes.length}>{nome}</option>)}
            </select></div>
            {escopo !== "FAZENDA" && <div className="mt-export-field"><label htmlFor="exportacao-selecao">{escopos[escopo]} para exportar</label><select id="exportacao-selecao" required value={selecao} onChange={e => setSelecao(e.target.value)}>
              <option value="">Selecione</option>{opcoes.map(o => <option key={o.id} value={o.id}>{o.nome}</option>)}
            </select></div>}</div>
            {prep.podeGerar && item.revisao.modoTerritorial === "COM_TALHOES" && (!talhoes.length || escopo === "TALHAO") && <p>Somente Talhões com Ciclos exclusivos podem ser exportados separadamente. Para Ciclos com vários Talhões, escolha o Ciclo completo.</p>}
            <fieldset className="mt-export-modules"><legend>Conteúdo</legend>{Object.entries(nomes).map(([id, nome]) => <label key={id}>
              <input type="checkbox" checked={modulos.includes(id)} onChange={e => setModulos(m => e.target.checked ? [...m, id] : m.filter(v => v !== id))} />{nome}</label>)}</fieldset>
            {!modulos.length && <p role="status">Selecione pelo menos um item de conteúdo.</p>}
            <p className="mt-export-detail">O pacote ICV contém os CSVs de fluxos e declarações, metadados e os registros de integridade. O contexto técnico obrigatório acompanha qualquer composição.</p>
            <button className="mt-primary" disabled={!modulos.length || (escopo !== "FAZENDA" && !selecao)}>{ocupado && gerando.current ? "Gerando arquivos…" : "Gerar exportação"}</button>
          </fieldset>
        </form>}
      </>}
      {erro && <div role="alert" className="mt-error"><p>{erro}</p><button disabled={ocupado} onClick={() => void carregar()}>Recarregar exportações</button></div>}
      {aviso && <p role="status">{aviso}</p>}
      <div className="mt-export-history"><h3>Exportações geradas</h3>
        {prep && !historico.length && <p>Nenhuma exportação gerada para este Inventário.</p>}
        <ul>{historico.map(e => <li key={e.id}><div><strong>Revisão {e.revisaoNumero} · {escopos[e.escopo] ?? e.escopo}</strong>
          {e.selecaoNome && <p>{e.escopo === "CULTURA" && e.selecao ? rotuloCultura(e.selecao, e.selecaoNome) : e.selecaoNome}</p>}
          <p>{new Date(e.criadoEm).toLocaleString("pt-BR")} · {e.autorNome}</p><p>{e.modulos.map(m => nomes[m] ?? m).join(" · ")}</p>
          <details><summary>Identificação e integridade</summary><p>Exportação: {e.id}</p><p>SHA-256 dos dados: {e.snapshotSha256}</p></details></div>
          <div className="mt-export-downloads">{e.arquivos.PDF && <button disabled={ocupado} onClick={() => void baixar(e, "PDF")} aria-label={`Baixar PDF da Revisão ${e.revisaoNumero}`}>Baixar PDF</button>}
            {e.arquivos.ICV && <button disabled={ocupado} onClick={() => void baixar(e, "ICV")} aria-label={`Baixar ICV da Revisão ${e.revisaoNumero}`}>Baixar ICV (ZIP)</button>}{!e.arquivos.ICV && !e.arquivos.PDF && <p>Arquivos indisponíveis para esta exportação.</p>}</div></li>)}</ul>
      </div>
    </section>
  </div>;
}

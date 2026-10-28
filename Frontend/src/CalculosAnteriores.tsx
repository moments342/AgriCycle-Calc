import { useCallback, useEffect, useRef, useState } from "react";
import { calculosAnterioresApi, situacoesAnteriores, tiposAnteriores, type CalculoAnterior, type RegistroAnterior } from "./calculosAnterioresApi";
import { DadosCalculoAnterior } from "./DadosCalculoAnterior";
import { EditorCalculoAnterior } from "./EditorCalculoAnterior";
import { AjudaContextual } from "./AjudaContextual";
import "./calculosAnteriores.css";

function instante(valor: string) {
  return /(?:Z|[+-]\d{2}:\d{2})$/.test(valor) ? new Date(valor).toLocaleString("pt-BR") : `${valor.replace("T", " ").slice(0, 19)} (horário legado sem fuso)`;
}
function idNoEndereco() {
  if (!window.location.hash.startsWith("#calculos-anteriores")) return null;
  const valor = window.location.hash.split("/")[1] || "";
  try { return decodeURIComponent(valor); } catch { return valor; }
}
function atualizarEndereco(id: string) {
  window.history.replaceState(null, "", `#calculos-anteriores${id ? "/" + encodeURIComponent(id) : ""}`);
}

export function CalculosAnteriores({ token, guardarSaida, onVoltar }: { token: string; guardarSaida: (fn: (() => Promise<boolean>) | null) => void; onVoltar: () => void }) {
  const [itens, setItens] = useState<RegistroAnterior[]>([]);
  const [id, setId] = useState(() => idNoEndereco() || "");
  const [dados, setDados] = useState<CalculoAnterior | null>(null);
  const [busca, setBusca] = useState(""); const [tipo, setTipo] = useState(""); const [situacao, setSituacao] = useState("");
  const [carregando, setCarregando] = useState(true); const [erro, setErro] = useState(""); const [tentativa, setTentativa] = useState(0);
  const [editando, setEditando] = useState(false); const [pendente, setPendente] = useState(false);
  const [emExecucao, setEmExecucao] = useState(false);
  const selecionado = useRef(id);
  const titulo = useRef<HTMLHeadingElement>(null);
  const campoBusca = useRef<HTMLInputElement>(null);
  const confirmarSaida = useCallback(async () => !emExecucao && (!pendente || window.confirm("Sair sem salvar as alterações desta execução? O que ainda não foi salvo será perdido.")), [pendente, emExecucao]);
  useEffect(() => { guardarSaida(confirmarSaida); return () => guardarSaida(null); }, [guardarSaida, confirmarSaida]);
  useEffect(() => {
    const sair = (e: BeforeUnloadEvent) => { if (pendente || emExecucao) { e.preventDefault(); e.returnValue = ""; } };
    window.addEventListener("beforeunload", sair); return () => window.removeEventListener("beforeunload", sair);
  }, [pendente, emExecucao]);
  useEffect(() => {
    let ativo = true;
    setCarregando(true); setErro(""); setDados(null);
    const carregar = id ? calculosAnterioresApi.consultar(token, id).then(d => { if (ativo) setDados(d); }) : calculosAnterioresApi.listar(token).then(d => { if (ativo) setItens(d); });
    carregar.catch(e => { if (ativo) setErro(e instanceof Error ? e.message : "Não foi possível carregar os cálculos. Confira sua conexão e use Tentar novamente."); }).finally(() => { if (ativo) setCarregando(false); });
    return () => { ativo = false; };
  }, [id, token, tentativa]);
  useEffect(() => { if (!carregando && !editando) (id ? titulo.current : campoBusca.current)?.focus(); }, [carregando, id, editando]);
  const selecionar = useCallback(async (proximo: string) => {
    if (!await confirmarSaida()) return false;
    selecionado.current = proximo; setPendente(false); setEditando(false); setId(proximo);
    atualizarEndereco(proximo);
    return true;
  }, [confirmarSaida]);
  useEffect(() => {
    const navegar = async () => {
      const proximo = idNoEndereco();
      if (proximo !== null && proximo !== selecionado.current && !await selecionar(proximo)) atualizarEndereco(selecionado.current);
    };
    window.addEventListener("hashchange", navegar);
    return () => window.removeEventListener("hashchange", navegar);
  }, [selecionar]);
  const filtrados = itens.filter(i => (!tipo || i.tipoCalculo === tipo) && (!situacao || i.estado === situacao) &&
    `${i.fazendaNome} ${i.talhaoNome} ${i.dataReferencia} ${tiposAnteriores[i.tipoCalculo]} ${i.id}`.toLocaleLowerCase().includes(busca.toLocaleLowerCase()));
  return <section className="ca-workspace" aria-label="Consulta de cálculos anteriores">
    <div className="ca-toolbar">{id && <button className="mt-text" onClick={() => selecionar("")}>Voltar à lista</button>}<button className="mt-text" onClick={onVoltar}>Voltar a Meu trabalho</button></div>
    <p className="ca-origin">Estes cálculos são registros avulsos. Seus resultados não fazem parte da Revisão oficial de um Inventário.</p>
    {emExecucao && <p role="status">Salvando a execução. Aguarde a confirmação antes de sair.</p>}
    {carregando && <p role="status">Carregando {id ? "registro selecionado" : "cálculos anteriores"}…</p>}
    {erro && <div className="mt-error" role="alert"><p>{erro}</p><button onClick={() => setTentativa(v => v + 1)}>Tentar novamente</button></div>}
    {!id && !carregando && !erro && <>
      <div className="ca-filters"><label>Buscar Fazenda, Talhão ou data<input ref={campoBusca} type="search" value={busca} onChange={e => setBusca(e.target.value)} /></label>
        <label>Tipo de registro<select value={tipo} onChange={e => setTipo(e.target.value)}><option value="">Todos os tipos</option>{Object.entries(tiposAnteriores).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label>
        <label>Situação<select value={situacao} onChange={e => setSituacao(e.target.value)}><option value="">Todas as situações</option>{Object.entries(situacoesAnteriores).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label></div>
      <p role="status">{filtrados.length} {filtrados.length === 1 ? "registro encontrado" : "registros encontrados"}</p>
      {!filtrados.length && <div className="mt-empty"><h2>{itens.length ? "Nenhum registro corresponde à busca" : "Nenhum cálculo anterior"}</h2><p>{itens.length ? "Ajuste a busca ou os filtros." : "Os cadastros P0.3 acessíveis à sua conta aparecerão aqui."}</p></div>}
      <div className="ca-registers">{filtrados.map(i => <article key={i.id}><div><h2>{i.fazendaNome}</h2><p>{i.talhaoNome || "Sem Talhão"}</p><small>{i.origemIdentificacao}</small></div><div><strong>{tiposAnteriores[i.tipoCalculo] || i.tipoCalculo}</strong><p>{i.dataReferencia.split("-").reverse().join("/")}</p></div><div><strong>{situacoesAnteriores[i.estado] || i.estado}</strong><small>{i.status === "ARQUIVADO" ? "Arquivado · somente consulta" : "Registro anterior"}</small></div><button aria-label={`Consultar ${i.fazendaNome}`} onClick={() => selecionar(i.id)}>Consultar</button></article>)}</div>
    </>}
    {dados && !carregando && !erro && <>
      <header className="ca-detail-head"><h2 ref={titulo} tabIndex={-1}>{dados.registro.fazendaNome} · {dados.registro.talhaoNome}</h2><p>{tiposAnteriores[dados.registro.tipoCalculo]} · {dados.registro.dataReferencia.split("-").reverse().join("/")} · {situacoesAnteriores[dados.registro.estado]}</p><small>{dados.registro.origemIdentificacao} · Registro {dados.registro.id}</small></header>
      {editando ? <EditorCalculoAnterior key={id} token={token} dados={dados} onPendente={setPendente} onEmExecucao={setEmExecucao} onSalvo={d => { if (selecionado.current === d.registro.id) { setDados(d); setEditando(false); } }} onCancelar={async () => { if (await confirmarSaida()) { setPendente(false); setEditando(false); } }} /> : <>
        <section className="ca-guidance"><div className="mt-factor-heading"><h3>{dados.registro.podeExecutar ? "Correção ou nova execução" : "Consulta do registro"}</h3><AjudaContextual sobre="consulta de cálculos anteriores">Este registro reúne os dados de entrada e os resultados das versões de um cálculo avulso. Consulte cada versão para conferir o que foi informado e calculado. Uma nova execução cria outro resultado neste registro e permanece fora dos Ciclos e dos totais dos Inventários.</AjudaContextual></div><p>{dados.registro.orientacao}</p>
          {dados.registro.podeExecutar && <button onClick={() => setEditando(true)}>Preparar nova execução</button>}
          {!dados.registro.podeExecutar && <p>Para continuar no fluxo de Inventários, volte a Meu trabalho, selecione ou crie o Projeto e a Fazenda e abra um Inventário e um Ciclo. Use a identificação acima como referência e confirme os dados; nada será convertido automaticamente.</p>}
        </section>
        <section className="ca-saved"><h3>Entrada salva no cadastro P0.3</h3><DadosCalculoAnterior valor={dados.entradaSalva} /></section>
        <h3 className="ca-history-title">Histórico de resultados ({dados.historico.length})</h3>
        {!dados.historico.length && <p>Nenhum resultado salvo. Uma declaração ou entrada sem resultado não representa emissão zero.</p>}
        {dados.historico.map((h, i) => <article className="ca-history" key={h.id}><h3>{h.origem}</h3><p>{tiposAnteriores[h.tipoCalculo]} · {instante(h.criadoEm)}{h.numero ? ` · Execução ${h.numero}` : h.ativoNoLegado ? " · Último resultado no legado" : " · Substituído no legado"}</p>{h.identificacao && <p>Origem preservada: {h.identificacao.fazendaNome} · {h.identificacao.talhaoNome}</p>}{h.motivo && <p>Motivo: {h.motivo}</p>}
          <details open={i === dados.historico.length - 1}><summary>Contexto, entradas e resultado salvo</summary><h4>Contexto preservado</h4><DadosCalculoAnterior valor={h.contexto} /><h4>Entradas desta versão</h4><DadosCalculoAnterior valor={h.entrada} />{h.entradaEfetiva && <details><summary>Entrada usada no cálculo</summary><DadosCalculoAnterior valor={h.entradaEfetiva} /></details>}<h4>Resultado desta versão</h4><DadosCalculoAnterior valor={h.resultado} /></details>
        </article>)}
      </>}
    </>}
  </section>;
}

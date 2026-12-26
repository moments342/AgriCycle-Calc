import { useCallback, useEffect, useRef, useState } from "react";
import { calculosAnterioresApi, situacoesAnteriores, tiposAnteriores, type CalculoAnterior, type RegistroAnterior } from "./calculosAnterioresApi";
import { DadosCalculoAnterior, resultadoParaConsulta } from "./DadosCalculoAnterior";
import { EditorCalculoAnterior } from "./EditorCalculoAnterior";
import { AjudaContextual } from "./AjudaContextual";
import { useNavegacaoTrabalho } from "./useNavegacaoTrabalho";
import { dataCivil, normalizarBusca } from "./formatacaoTrabalho";
import "./calculosAnteriores.css";

function instante(valor: string) {
  if (/(?:Z|[+-]\d{2}:\d{2})$/.test(valor)) return new Date(valor).toLocaleString("pt-BR");
  const [data, hora] = valor.split("T");
  return `${dataCivil(data)} ${hora?.slice(0, 8) ?? ""} (fuso horário não informado)`;
}
function orientacaoRegistro(registro: RegistroAnterior, administrador: boolean) {
  if (administrador) return "O acesso administrativo permite consultar os dados e o histórico deste cálculo.";
  if (registro.status === "ARQUIVADO") return "Este registro está arquivado e disponível apenas para consulta.";
  return registro.orientacao;
}
export function CalculosAnteriores({ token, administrador, guardarSaida, onVoltar }: { token: string; administrador: boolean; guardarSaida: (fn: (() => Promise<boolean>) | null) => void; onVoltar: () => void }) {
  const [itens, setItens] = useState<RegistroAnterior[]>([]);
  const { rota, atualizar: atualizarRota } = useNavegacaoTrabalho();
  const id = rota.calculoAnteriorId ?? "";
  const [dados, setDados] = useState<CalculoAnterior | null>(null);
  const [busca, setBusca] = useState(""); const [tipo, setTipo] = useState(""); const [situacao, setSituacao] = useState("");
  const [carregando, setCarregando] = useState(true); const [erro, setErro] = useState(""); const [tentativa, setTentativa] = useState(0);
  const [editando, setEditando] = useState(false); const [pendente, setPendente] = useState(false);
  const [emExecucao, setEmExecucao] = useState(false);
  const selecionado = useRef(id);
  useEffect(() => { selecionado.current = id; setPendente(false); setEditando(false); }, [id]);
  const titulo = useRef<HTMLHeadingElement>(null);
  const campoBusca = useRef<HTMLInputElement>(null);
  const confirmarSaida = useCallback(async () => !emExecucao && (!pendente || window.confirm("Descartar as alterações desta execução e sair?")), [pendente, emExecucao]);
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
    selecionado.current = proximo; setPendente(false); setEditando(false);
    atualizarRota({ calculoAnteriorId: proximo || undefined });
    return true;
  }, [confirmarSaida, atualizarRota]);
  const termo = normalizarBusca(busca);
  const filtrados = itens.filter(i => (!tipo || i.tipoCalculo === tipo) && (!situacao || i.estado === situacao) &&
    normalizarBusca([i.fazendaNome, i.talhaoNome || "Sem Talhão", i.dataReferencia, dataCivil(i.dataReferencia), tiposAnteriores[i.tipoCalculo], i.id].join(" ")).includes(termo));
  return <section className="ca-workspace" aria-label="Consulta de cálculos anteriores">
    <div className="ca-toolbar">{id && <button className="mt-text" onClick={() => selecionar("")}>Voltar à lista</button>}<button className="mt-text" onClick={onVoltar}>{administrador ? "Voltar à visão geral" : "Voltar a Meus projetos"}</button></div>
    <p className="ca-origin">Aqui ficam os cálculos avulsos de cadastros anteriores. Seus resultados ficam fora dos totais dos Inventários.</p>
    {emExecucao && <p role="status">Salvando a execução. Aguarde a confirmação antes de sair.</p>}
    {carregando && <p role="status">Carregando {id ? "registro selecionado" : "cálculos anteriores"}…</p>}
    {erro && <div className="mt-error" role="alert"><p>{erro}</p><button onClick={() => setTentativa(v => v + 1)}>Tentar novamente</button></div>}
    {!id && !carregando && !erro && <>
      <div className="ca-filters"><label>Buscar Fazenda, Talhão ou data<input ref={campoBusca} type="search" value={busca} onChange={e => setBusca(e.target.value)} /></label>
        <label>Tipo de registro<select value={tipo} onChange={e => setTipo(e.target.value)}><option value="">Todos os tipos</option>{Object.entries(tiposAnteriores).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label>
        <label>Situação<select value={situacao} onChange={e => setSituacao(e.target.value)}><option value="">Todas as situações</option>{Object.entries(situacoesAnteriores).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label></div>
      <p role="status">{filtrados.length} {filtrados.length === 1 ? "registro encontrado" : "registros encontrados"}</p>
      {!filtrados.length && <div className="mt-empty"><h2>{itens.length ? "Nenhum registro corresponde à busca" : "Nenhum cálculo anterior"}</h2><p>{itens.length ? "Ajuste a busca ou os filtros." : administrador ? "Para consultar Inventários, abra um projeto da equipe na visão geral." : "Para consultar Inventários, abra uma Fazenda em Meus projetos."}</p></div>}
      <div className="ca-registers">{filtrados.map(i => <article key={i.id}><div><h2>{i.fazendaNome}</h2><p>{i.talhaoNome || "Sem Talhão"}</p><small>{i.origemIdentificacao}</small></div><div><strong>{tiposAnteriores[i.tipoCalculo] || i.tipoCalculo}</strong><p>{dataCivil(i.dataReferencia)}</p></div><div><strong>{situacoesAnteriores[i.estado] || i.estado}</strong><small>{i.status === "ARQUIVADO" ? "Arquivado · somente consulta" : i.podeExecutar ? "Permite nova execução" : "Somente consulta"}</small></div><button aria-label={`Consultar ${i.fazendaNome}`} onClick={() => selecionar(i.id)}>Consultar</button></article>)}</div>
    </>}
    {dados && !carregando && !erro && <>
      <header className="ca-detail-head"><h2 ref={titulo} tabIndex={-1}>{dados.registro.fazendaNome} · {dados.registro.talhaoNome || "Sem Talhão"}</h2><p>{tiposAnteriores[dados.registro.tipoCalculo] || dados.registro.tipoCalculo} · {dataCivil(dados.registro.dataReferencia)} · {situacoesAnteriores[dados.registro.estado] || dados.registro.estado}{dados.registro.status === "ARQUIVADO" && " · Arquivado"}</p><small>{dados.registro.origemIdentificacao} · Registro {dados.registro.id}</small></header>
      {editando ? <EditorCalculoAnterior key={id} token={token} dados={dados} onPendente={setPendente} onEmExecucao={setEmExecucao} onSalvo={d => { if (selecionado.current === d.registro.id) { setDados(d); setEditando(false); } }} onCancelar={async () => { if (await confirmarSaida()) { setPendente(false); setEditando(false); } }} /> : <>
        <section className="ca-guidance"><div className="mt-factor-heading"><h3>{dados.registro.podeExecutar ? "Correção ou nova execução" : "Consulta do registro"}</h3><AjudaContextual sobre="consulta de cálculos anteriores">No histórico, abra cada versão para conferir os dados de entrada e o resultado. Uma nova execução acrescenta uma versão ao registro e mantém os resultados anteriores.</AjudaContextual></div><p>{orientacaoRegistro(dados.registro, administrador)}</p>
          {dados.registro.podeExecutar && <button onClick={() => setEditando(true)}>Preparar nova execução</button>}
        </section>
        <section className="ca-saved"><h3>Dados do cadastro original</h3><DadosCalculoAnterior valor={dados.entradaSalva} /></section>
        <h3 className="ca-history-title">Histórico de resultados ({dados.historico.length})</h3>
        {!dados.historico.length && <p>Nenhum resultado salvo. Uma declaração ou entrada sem resultado não representa emissão zero.</p>}
        {dados.historico.map((h, i) => <article className="ca-history" key={h.id}><h3>{h.origem}</h3><p>{tiposAnteriores[h.tipoCalculo] || h.tipoCalculo} · {instante(h.criadoEm)}{h.numero ? ` · Execução ${h.numero}` : h.ativoNoLegado ? " · Ativo no cadastro original" : " · Substituído no cadastro original"}</p>{h.identificacao && <p>Origem preservada: {h.identificacao.fazendaNome} · {h.identificacao.talhaoNome || "Sem Talhão"}</p>}{h.motivo && <p>Motivo: {h.motivo}</p>}
          <details open={i === dados.historico.length - 1}><summary>Contexto, entradas e resultado salvo</summary><h4>Contexto preservado</h4><DadosCalculoAnterior valor={h.contexto} /><h4>Entradas desta versão</h4><DadosCalculoAnterior valor={h.entrada} />{h.entradaEfetiva && <details><summary>Entrada usada no cálculo</summary><DadosCalculoAnterior valor={h.entradaEfetiva} /></details>}<h4>Resultado desta versão</h4><DadosCalculoAnterior valor={resultadoParaConsulta(h.resultado, h.entrada)} /></details>
        </article>)}
      </>}
    </>}
  </section>;
}

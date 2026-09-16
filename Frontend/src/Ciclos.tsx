import { useEffect, useRef, useState } from "react";
import type { Inventario } from "./trabalhoApi";
import { ciclosApi, estadosCiclo, etapasAgricolas, tiposEntrada, type Ciclo, type DocumentoAgricola, type EtapaAgricola, type EntradaAgricola, type Declaracao, type TipoEtapa, type Medida } from "./ciclosApi";
import { useComando } from "./useComando";
import { useRascunhoCiclo } from "./useRascunhoCiclo";
import "./ciclos.css";
import { AplicacaoAgricola, unidadesAplicacao } from "./AplicacoesAgricolas";
import { ConclusaoCiclo, PreviaCiclos } from "./ResultadosCiclo";

export type GuardarSaida = (guardar: (() => Promise<boolean>) | null) => void;
const mensagem = (e: unknown) => e instanceof Error ? e.message : "Não foi possível concluir. Tente novamente.";
const declaracoes: Record<Declaracao, string> = { AUSENTE: "Ainda não informado", INFORMADO: "Informado", NAO_OCORREU: "Não ocorreu" };
const limiteTalhoes = "A conclusão com Talhões ainda não está disponível. Você pode preencher e retomar o rascunho; o cálculo será liberado quando a distribuição territorial for integrada.";

export function Ciclos({ token, inventario, somenteLeitura, guardarSaida }: {
  token: string; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida;
}) {
  const [lista, setLista] = useState<Ciclo[]>([]), [versao, setVersao] = useState(inventario.revisao.versao);
  const [ativo, setAtivo] = useState<Ciclo | null>(null), [erro, setErro] = useState("");
  const [ocupado, setOcupado] = useState(false), [carregando, setCarregando] = useState(true);
  const [previa, setPrevia] = useState(false);
  const comando = useComando();
  async function carregar() {
    setCarregando(true);
    try { const dados = await ciclosApi.listar(token, inventario.revisao.id); setLista(dados.ciclos); setVersao(dados.revisaoVersao); setErro(""); }
    catch (error) { setErro(mensagem(error)); } finally { setCarregando(false); }
  }
  useEffect(() => { void carregar(); }, [token, inventario.revisao.id]);
  async function iniciar() {
    setOcupado(true); setErro("");
    try { setAtivo(await ciclosApi.criar(token, inventario.revisao.id, comando({ versaoEsperada: versao }))); }
    catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  async function abrir(ciclo: Ciclo) {
    setOcupado(true);
    try { setAtivo(await ciclosApi.obter(token, ciclo.id)); setErro(""); }
    catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  if (previa) return <PreviaCiclos token={token} revisaoId={inventario.revisao.id} onVoltar={() => { setPrevia(false); void carregar(); }} />;
  if (ativo) return <EditorCiclo key={ativo.id} token={token} inicial={ativo} inventario={inventario} somenteLeitura={somenteLeitura || ativo.estado !== "RASCUNHO"}
    guardarSaida={guardarSaida} onVoltar={() => { setAtivo(null); void carregar(); }} onConcluido={() => { setAtivo(null); setPrevia(true); }} />;
  return <section className="mt-section" aria-label="Ciclos produtivos"><div className="mt-section-head"><div><h2>Ciclos produtivos</h2><p>Preencha cada cultura no seu período e retome de onde parou.</p></div>
    <div className="mt-actions"><button onClick={() => setPrevia(true)}>Ver prévia</button>{!somenteLeitura && <button className="mt-primary" disabled={ocupado || carregando || !!erro} onClick={() => void iniciar()}>Iniciar Ciclo</button>}</div></div>
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <p>{limiteTalhoes}</p>}
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>Recarregar Ciclos</button></div>}
    {carregando ? <p role="status">Carregando Ciclos…</p> : !lista.length ? <p>Nenhum Ciclo cadastrado.</p> : <div className="mt-inventory-list">{lista.map(ciclo => <article key={ciclo.id}>
      <div><h3>{ciclo.documento.nome || `Ciclo ${ciclo.numero}`}</h3><small>Ciclo {ciclo.numero} · {estadosCiclo[ciclo.estado]}</small><p>{ciclo.pendencias.length} pendências de preenchimento</p></div>
      <button disabled={ocupado} aria-label={`Retomar Ciclo ${ciclo.numero}`} onClick={() => void abrir(ciclo)}>Retomar preenchimento</button></article>)}</div>}
  </section>;
}

function EditorCiclo({ token, inicial, inventario, somenteLeitura, guardarSaida, onVoltar, onConcluido }: {
  token: string; inicial: Ciclo; inventario: Inventario; somenteLeitura: boolean; guardarSaida: GuardarSaida; onVoltar: () => void; onConcluido: () => void;
}) {
  const [conclusaoPendente, setConclusaoPendente] = useState(false);
  const rascunho = useRascunhoCiclo(token, inicial, somenteLeitura);
  const { documento, confirmado } = rascunho;
  const alterar = (proximo: DocumentoAgricola) => rascunho.alterar({ ...proximo, schemaVersao: 2 });
  const [secao, setSecao] = useState(inicial.pontoRetomada.subsecao);
  const [tipoEtapa, setTipoEtapa] = useState<TipoEtapa>("CORRECAO_SOLO");
  const [etapaId, setEtapaId] = useState(inicial.pontoRetomada.subsecao.startsWith("ETAPA:") ? inicial.pontoRetomada.subsecao.slice(6) : documento.etapas[0]?.id);
  const [erroRetomada, setErroRetomada] = useState("");
  const ponto = useRef(inicial.pontoRetomada), pontoExecutando = useRef<Promise<void> | null>(null);
  const [destinos, setDestinos] = useState<Ciclo[]>([]), [destinoId, setDestinoId] = useState("");
  const [mensagemCopia, setMensagemCopia] = useState(""), [copiando, setCopiando] = useState(false);
  const comandoCopia = useComando();
  const copiaPendente = useRef<{ destinoId: string; comando: Parameters<typeof ciclosApi.copiar>[2] } | null>(null);
  const etapa = documento.etapas.find(e => e.id === etapaId) ?? documento.etapas[0];
  const contexto = inventario.revisao.contexto;
  useEffect(() => { guardarSaida(async () => { if (conclusaoPendente) return false; const salvo = await rascunho.salvar(); await pontoExecutando.current; return salvo; }); return () => guardarSaida(null); }, [guardarSaida, rascunho.salvar, conclusaoPendente]);
  async function navegar(proxima: string) {
    setSecao(proxima);
    if (somenteLeitura || conclusaoPendente) return;
    const trabalho = (pontoExecutando.current ?? Promise.resolve()).then(async () => {
      if (ponto.current.subsecao === proxima) return;
      try {
        if (!await rascunho.salvar()) return;
        ponto.current = await ciclosApi.retomar(token, inicial.id, { subsecao: proxima, versaoEsperada: ponto.current.versao, chaveIdempotente: crypto.randomUUID() });
        setErroRetomada("");
      } catch (error) { setErroRetomada("A seção visitada não foi confirmada. " + mensagem(error)); }
    });
    pontoExecutando.current = trabalho;
    await trabalho;
  }
  function atualizarEtapa(proxima: EtapaAgricola) { alterar({ ...documento, etapas: documento.etapas.map(e => e.id === proxima.id ? proxima : e) }); }
  function adicionarEtapa() {
    const nova: EtapaAgricola = { id: crypto.randomUUID(), tipo: tipoEtapa, nome: etapasAgricolas[tipoEtapa], declaracao: "INFORMADO", fonte: { modo: "CONSOLIDADA", talhaoIds: [] }, entradas: [] };
    alterar({ ...documento, etapas: [...documento.etapas, nova] }); setEtapaId(nova.id); void navegar("ETAPAS");
  }
  async function prepararCopia() {
    setMensagemCopia("");
    if (!await rascunho.salvar()) return;
    try {
      const encontrados = (await ciclosApi.listar(token, inicial.revisaoId)).ciclos.filter(c => c.id !== inicial.id && c.estado === "RASCUNHO");
      setDestinos(encontrados);
      if (!encontrados.length) setMensagemCopia("Inicie outro Ciclo neste Inventário para receber a cópia.");
    }
    catch (error) { setMensagemCopia(mensagem(error)); }
  }
  async function copiar() {
    if (!etapa || !destinoId) return;
    const destino = destinos.find(c => c.id === destinoId);
    if (!destino || !await rascunho.salvar()) return;
    setCopiando(true);
    try {
      if (!copiaPendente.current) {
        const origem = rascunho.confirmadoAtual();
        copiaPendente.current = { destinoId, comando: comandoCopia({ origemCicloId: inicial.id, origemVersaoEsperada: origem.versao, etapaId: etapa.id, versaoEsperada: destino.versao }) };
      }
      await ciclosApi.copiar(token, copiaPendente.current.destinoId, copiaPendente.current.comando);
      copiaPendente.current = null;
      setMensagemCopia("Etapa copiada. As próximas edições serão independentes."); setDestinos([]); setDestinoId("");
    } catch (error) {
      setMensagemCopia(mensagem(error));
      // Um conflito não aplicou o comando. Nova conferência explícita permite refazê-lo.
      if (error instanceof Error && "status" in error && error.status === 409) {
        copiaPendente.current = null; setDestinos([]); setDestinoId("");
        setMensagemCopia("A origem ou o destino mudou. Volte aos Ciclos e reabra o preenchimento para conferir antes de copiar novamente.");
      }
    } finally { setCopiando(false); }
  }
  return <section className="mt-cycle-editor" aria-label={`Preenchimento do Ciclo ${inicial.numero}`}>
    <header className="mt-cycle-head"><div><small>Ciclo {inicial.numero} · {estadosCiclo[inicial.estado]}</small><h2>{documento.nome || "Novo Ciclo produtivo"}</h2><p role="status">{somenteLeitura ? "Somente leitura" : rascunho.estado}</p></div>
      <button disabled={conclusaoPendente} onClick={async () => { if (await rascunho.salvar()) onVoltar(); }}>Voltar aos Ciclos</button></header>
    {conclusaoPendente && <p role="status" className="mt-cycle-pending">Conclusão aguardando confirmação. Use Concluir Ciclo para confirmar o mesmo comando antes de editar ou sair.</p>}
    {rascunho.erro && <div className="mt-error" role="alert"><p>{rascunho.erro}</p>{rascunho.conflito
      ? <button onClick={() => void rascunho.comparar()}>Comparar com o servidor</button>
      : <button onClick={() => void rascunho.salvar(true)}>Tentar salvar novamente</button>}</div>}
    {rascunho.servidor && <section className="mt-form-panel"><h3>Escolha os dados para continuar</h3><p>Confira as duas versões. Usar os campos desta tela substituirá o documento do servidor mostrado abaixo.</p>
      <div className="mt-cycle-comparison"><ResumoDocumento titulo="Nesta tela" documento={documento} inventario={inventario} /><ResumoDocumento titulo="No servidor" documento={rascunho.servidor.documento} inventario={inventario} /></div>
      <div className="mt-actions"><button onClick={() => void rascunho.reconciliar(false)}>Usar dados do servidor</button><button onClick={() => void rascunho.reconciliar(true)}>Usar meus campos após comparação</button></div></section>}
    {erroRetomada && <div role="alert" className="mt-error"><p>{erroRetomada}</p><button onClick={async () => {
      try { ponto.current = (await ciclosApi.obter(token, inicial.id)).pontoRetomada; setErroRetomada(""); await navegar(secao); }
      catch (error) { setErroRetomada(mensagem(error)); }
    }}>Confirmar seção atual</button></div>}
    {somenteLeitura && <section className="mt-form-panel"><ResumoDocumento titulo="Documento consultado" documento={documento} inventario={inventario} /></section>}
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <p>{limiteTalhoes}</p>}
    {confirmado.distribuicaoTerritorial.situacao === "NAO_APLICAVEL" && <p>Distribuição por Talhão: Não aplicável. {confirmado.distribuicaoTerritorial.motivo}</p>}
    <nav className="mt-cycle-tabs" aria-label="Preenchimento do Ciclo">{[["CULTURA", "Cultura e período"], ["PRODUCAO", "Produção"], ["ETAPAS", "Etapas agrícolas"]].map(([id, nome]) => <button key={id} aria-current={secao.startsWith(id === "ETAPAS" ? "ETAPA" : id) ? "step" : undefined} onClick={() => void navegar(id)}>{nome}</button>)}</nav>
    <fieldset className="mt-form-panel mt-cycle-fields" disabled={somenteLeitura || conclusaoPendente}>
      {secao === "CULTURA" && <><legend>Cultura e período</legend><div className="mt-form-grid">
        <label className="mt-wide">Nome do Ciclo<input maxLength={160} value={documento.nome} onChange={e => alterar({ ...documento, nome: e.target.value })} /></label>
        <Selecao rotulo="Cultura" valor={documento.culturaCodigo} onChange={valor => alterar({ ...documento, culturaCodigo: valor })} opcoes={{ "": "Selecione quando souber", ...Object.fromEntries(contexto.catalogos.culturas.dados.map(c => [c.codigo, c.nome])) }} />
        <CampoMedida rotulo="Área do Ciclo" medida={documento.area} onChange={area => alterar({ ...documento, area })} />
        <label>Início do Ciclo<input type="date" value={documento.dataInicial} onChange={e => alterar({ ...documento, dataInicial: e.target.value })} /></label>
        <label>Fim do Ciclo<input type="date" value={documento.dataFinal} onChange={e => alterar({ ...documento, dataFinal: e.target.value })} /></label>
      </div>{inventario.revisao.modoTerritorial === "COM_TALHOES" && <div className="mt-territory-options"><h3>Talhões participantes</h3>{contexto.talhoes.map(t => <label key={t.id}><input type="checkbox" checked={documento.talhaoIds.includes(t.id)} onChange={e => alterar({ ...documento, talhaoIds: e.target.checked ? [...documento.talhaoIds, t.id] : documento.talhaoIds.filter(id => id !== t.id) })} />{t.nome}</label>)}</div>}</>}
      {secao === "PRODUCAO" && <><legend>Produção</legend><p>Informe a produção colhida quando estiver disponível. O rascunho pode permanecer incompleto.</p><div className="mt-form-grid"><CampoMedida rotulo="Produção colhida" medida={documento.producao} onChange={producao => alterar({ ...documento, producao })} unidadesPermitidas={["t", "kg"]} /></div></>}
      {secao.startsWith("ETAPA") && <><legend>Etapas agrícolas</legend><div className="mt-actions mt-stage-add"><Selecao rotulo="Etapa a adicionar" valor={tipoEtapa} opcoes={etapasAgricolas} onChange={v => setTipoEtapa(v as TipoEtapa)} /><button onClick={adicionarEtapa}>Adicionar etapa</button></div>
        {!documento.etapas.length ? <p>Adicione apenas as etapas que deseja preencher neste Ciclo.</p> : <div className="mt-stages-layout"><nav aria-label="Etapas selecionadas">{documento.etapas.map((e, posicao) => <div className="mt-stage-nav" key={e.id}>
          <button aria-current={etapa?.id === e.id ? "step" : undefined} onClick={() => { setEtapaId(e.id); void navegar("ETAPA:" + e.id); }}>{posicao + 1}. {e.nome || etapasAgricolas[e.tipo]}</button>
          <div><button aria-label={`Mover etapa ${posicao + 1} para cima`} disabled={posicao === 0} onClick={() => alterar({ ...documento, etapas: mover(documento.etapas, e.id, -1) })}>↑</button><button aria-label={`Mover etapa ${posicao + 1} para baixo`} disabled={posicao === documento.etapas.length - 1} onClick={() => alterar({ ...documento, etapas: mover(documento.etapas, e.id, 1) })}>↓</button></div></div>)}</nav>
          {etapa && <section className="mt-stage-detail"><div className="mt-section-head"><h3>{etapasAgricolas[etapa.tipo]}</h3><button onClick={() => { alterar({ ...documento, etapas: documento.etapas.filter(e => e.id !== etapa.id) }); void navegar("ETAPAS"); }}>Remover etapa</button></div>
            <div className="mt-form-grid"><label>Nome da etapa<input maxLength={160} value={etapa.nome} onChange={e => atualizarEtapa({ ...etapa, nome: e.target.value })} /></label><Selecao rotulo="Situação da etapa" valor={etapa.declaracao} opcoes={declaracoes} onChange={v => atualizarEtapa({ ...etapa, declaracao: v as Declaracao })} />
              <Selecao rotulo="Fonte territorial" valor={etapa.fonte.modo} opcoes={{ CONSOLIDADA: "Valor consolidado do Ciclo", DISTRIBUIDA: "Distribuída nos Talhões" }} onChange={v => atualizarEtapa({ ...etapa, fonte: { modo: v as "CONSOLIDADA" | "DISTRIBUIDA", talhaoIds: v === "CONSOLIDADA" ? [] : documento.talhaoIds } })} /></div>
            {etapa.fonte.modo === "DISTRIBUIDA" && <p>Talhões da fonte: {etapa.fonte.talhaoIds.map(id => contexto.talhoes.find(t => t.id === id)?.nome || "Talhão fora do destino").join(", ") || "nenhum selecionado"}. Confira os participantes do Ciclo.</p>}
            {etapa.entradas.map((entrada, posicao) => <Entrada key={entrada.id} item={entrada} contexto={contexto} posicao={posicao} total={etapa.entradas.length} onChange={item => atualizarEtapa({ ...etapa, entradas: etapa.entradas.map(e => e.id === item.id ? item : e) })}
              onRemover={() => atualizarEtapa({ ...etapa, entradas: etapa.entradas.filter(e => e.id !== entrada.id) })} onMover={direcao => atualizarEtapa({ ...etapa, entradas: mover(etapa.entradas, entrada.id, direcao) })} />)}
            <div className="mt-actions"><button onClick={() => atualizarEtapa({ ...etapa, entradas: [...etapa.entradas, { id: crypto.randomUUID(), produto: "", tipo: "MATERIAL", quantidade: { valor: "", unidade: "kg/ha", escala: 6 }, declaracao: "INFORMADO" }] })}>Adicionar entrada</button>
              <button onClick={() => void prepararCopia()}>Copiar para outro Ciclo</button></div>
            {!!destinos.length && <div className="mt-stage-copy"><Selecao rotulo="Ciclo de destino" valor={destinoId} opcoes={{ "": "Selecione o destino", ...Object.fromEntries(destinos.map(c => [c.id, `Ciclo ${c.numero} · ${c.documento.nome || "Sem nome"}`])) }} onChange={setDestinoId} /><button disabled={!destinoId || copiando} onClick={() => void copiar()}>Confirmar cópia</button></div>}
            {mensagemCopia && <p role="status">{mensagemCopia}</p>}
          </section>}</div>}</>}
    </fieldset>
    <details className="mt-cycle-pending"><summary>Pendências do último salvamento ({confirmado.pendencias.length})</summary><p>Você pode continuar preenchendo e sair com os dados incompletos.</p><ul>{confirmado.pendencias.map((p, i) => <li key={`${p.campo}-${i}`}>{p.mensagem}</li>)}</ul></details>
    {!somenteLeitura && inventario.revisao.modoTerritorial === "SEM_TALHOES" && <ConclusaoCiclo token={token} salvar={rascunho.salvar} obterConfirmado={rascunho.confirmadoAtual} onConcluido={onConcluido} aoAguardarConfirmacao={setConclusaoPendente} />}
  </section>;
}

function Selecao({ rotulo, valor, opcoes, onChange }: { rotulo: string; valor: string; opcoes: Record<string, string>; onChange: (v: string) => void }) {
  const id = useRef(crypto.randomUUID());
  return <label><span id={id.current}>{rotulo}</span><select aria-labelledby={id.current} value={valor} onChange={e => onChange(e.target.value)}>{Object.entries(opcoes).map(([v, texto]) => <option key={v} value={v}>{texto}</option>)}</select></label>;
}
function CampoMedida({ rotulo, medida, onChange, unidadesPermitidas }: { rotulo: string; medida: Medida; onChange: (v: Medida) => void; unidadesPermitidas?: string[] }) {
  return <div className="mt-measure"><label>{rotulo}<input inputMode="decimal" maxLength={80} value={medida.valor.replace(".", ",")} onChange={e => onChange({ ...medida, valor: e.target.value.replace(",", ".") })} /></label>
    {unidadesPermitidas ? <Selecao rotulo={`Unidade de ${rotulo.toLocaleLowerCase()}`} valor={medida.unidade} opcoes={Object.fromEntries(unidadesPermitidas.map(u => [u, u]))} onChange={unidade => onChange({ ...medida, unidade })} /> : <span>{medida.unidade}</span>}
    <small>Até {medida.escala} casas decimais. Valores incompletos ficam pendentes.</small></div>;
}
function Entrada({ item, contexto, posicao, total, onChange, onRemover, onMover }: { item: EntradaAgricola; contexto: Inventario["revisao"]["contexto"]; posicao: number; total: number; onChange: (item: EntradaAgricola) => void; onRemover: () => void; onMover: (d: number) => void }) {
  return <section className="mt-entry" aria-label={`Entrada ${posicao + 1}`}><header><h3>Entrada {posicao + 1}</h3><div className="mt-actions"><button aria-label={`Mover entrada ${posicao + 1} para cima`} disabled={posicao === 0} onClick={() => onMover(-1)}>↑</button><button aria-label={`Mover entrada ${posicao + 1} para baixo`} disabled={posicao === total - 1} onClick={() => onMover(1)}>↓</button><button onClick={onRemover}>Remover entrada</button></div></header>
    <div className="mt-form-grid"><label>Produto ou operação<input maxLength={240} value={item.produto} onChange={e => onChange({ ...item, produto: e.target.value })} /></label><Selecao rotulo="Tipo de entrada" valor={item.tipo} opcoes={tiposEntrada} onChange={tipo => onChange({ ...item, tipo: tipo as EntradaAgricola["tipo"] })} />
      <CampoMedida rotulo="Quantidade" medida={item.quantidade} unidadesPermitidas={[...new Set([item.quantidade.unidade, ...unidadesAplicacao(item.tipo)])]} onChange={quantidade => onChange({ ...item, quantidade })} /><Selecao rotulo="Situação da entrada" valor={item.declaracao} opcoes={declaracoes} onChange={declaracao => onChange({ ...item, declaracao: declaracao as Declaracao })} /></div>
    <AplicacaoAgricola item={item} contexto={contexto} alterar={onChange} /></section>;
}
function mover<T extends { id: string }>(itens: T[], id: string, direcao: number) {
  const origem = itens.findIndex(i => i.id === id), destino = origem + direcao;
  if (origem < 0 || destino < 0 || destino >= itens.length) return itens;
  const copia = [...itens]; [copia[origem], copia[destino]] = [copia[destino], copia[origem]]; return copia;
}
function ResumoDocumento({ titulo, documento, inventario }: { titulo: string; documento: DocumentoAgricola; inventario: Inventario }) {
  const contexto = inventario.revisao.contexto;
  const talhoes = (ids: string[]) => ids.map(id => contexto.talhoes.find(t => t.id === id)?.nome || `Talhão fora do contexto (${id})`).join(", ") || "nenhum";
  const cultura = contexto.catalogos.culturas.dados.find(c => c.codigo === documento.culturaCodigo)?.nome || documento.culturaCodigo || "Cultura pendente";
  return <div><h4>{titulo}</h4><p>{documento.nome || "Sem nome"} · {cultura}</p><p>{documento.dataInicial || "Início pendente"} a {documento.dataFinal || "Fim pendente"}</p><p>Área: {documento.area.valor || "ausente"} {documento.area.unidade} · Produção: {documento.producao.valor || "ausente"} {documento.producao.unidade}</p><p>Talhões participantes: {talhoes(documento.talhaoIds)}</p>
    {documento.etapas.map(e => <div key={e.id}><strong>{e.nome} · {declaracoes[e.declaracao]}</strong><p>{etapasAgricolas[e.tipo]} · {e.fonte.modo === "CONSOLIDADA" ? "Fonte consolidada" : "Fonte distribuída"} · Talhões: {talhoes(e.fonte.talhaoIds)}</p><ul>{e.entradas.map(i => <li key={i.id}>{i.produto || "Produto pendente"} ({tiposEntrada[i.tipo as keyof typeof tiposEntrada]}): {i.quantidade.valor || "ausente"} {i.quantidade.unidade} · {declaracoes[i.declaracao]}</li>)}</ul></div>)}</div>;
}

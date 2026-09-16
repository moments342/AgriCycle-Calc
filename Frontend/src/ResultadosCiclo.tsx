import { useEffect, useState } from "react";
import { ciclosApi, estadosCiclo, type Ciclo, type PreviaRevisao, type SnapshotAmonia } from "./ciclosApi";
import { ErroTrabalho } from "./trabalhoApi";
import { Dialogo } from "./Organizacao";

const mensagem = (e: unknown) => e instanceof Error ? e.message : "A confirmação não chegou. Repita para confirmar o mesmo comando.";
const numero = (valor: number) => valor.toLocaleString("pt-BR", { minimumFractionDigits: 6, maximumFractionDigits: 6 });
const origemPh = (valor: string) => valor.replace("AJUSTE_BLOCO:", "Ajuste da etapa:").replace("AJUSTE_TALHAO:", "Ajuste do Talhão:").replace("AJUSTE_REVISAO:", "Ajuste da Revisão:").replace("REGIONAL:", "Referência regional:");
const medidasAplicacao: Record<string, string> = { doseKgHa: "Dose (kg produto/ha)", quantidadeKgHa: "Massa (kg/ha)", fracaoNitrogenio: "Teor de N (kg N/kg produto)",
  fracaoP2o5: "Teor de P₂O₅ (kg/kg produto)", fracaoK2o: "Teor de K₂O (kg/kg produto)", kgNHa: "Nitrogênio (kg N/ha)", fatorGNh3PorKgN: "Fator (g NH₃/kg N)",
  tanKgNHa: "Nitrogênio amoniacal total (kg N/ha)", er: "Taxa de emissão (fração)", cApp: "Correção da aplicação (fração)", cx: "Fator combinado (fração)",
  volumeM3Ha: "Volume (m³/ha)", nitrogenioTotalKgNM3: "Teor de N (kg N/m³)", emissaoNh3NKgNHa: "NH₃-N emitido (kg N/ha)" };

export function ConclusaoCiclo({ token, salvar, obterConfirmado, onConcluido, aoAguardarConfirmacao }: {
  token: string; salvar: () => Promise<boolean>; obterConfirmado: () => Ciclo; onConcluido: () => void; aoAguardarConfirmacao: (pendente: boolean) => void;
}) {
  const [aberto, setAberto] = useState(false), [ocupado, setOcupado] = useState(false), [erro, setErro] = useState("");
  const [conflito, setConflito] = useState(false), [incerta, setIncerta] = useState(false);
  const [preparado, setPreparado] = useState<{ ciclo: Ciclo; comando: Parameters<typeof ciclosApi.concluir>[2] } | null>(null);
  async function preparar() {
    if (incerta && preparado) { setAberto(true); return; }
    setOcupado(true); setErro("");
    try {
      if (!await salvar()) return;
      const ciclo = obterConfirmado(), revisao = await ciclosApi.listar(token, ciclo.revisaoId);
      const servidor = revisao.ciclos.find(c => c.id === ciclo.id);
      if (!servidor || servidor.versao !== ciclo.versao || servidor.estado !== "RASCUNHO") throw new Error("O Ciclo mudou. Volte aos Ciclos e reabra para conferir antes de concluir.");
      setPreparado({ ciclo, comando: { versaoEsperada: ciclo.versao, revisaoVersaoEsperada: revisao.revisaoVersao, chaveIdempotente: crypto.randomUUID() } });
      setConflito(false); setAberto(true);
    } catch (error) { setErro(mensagem(error)); } finally { setOcupado(false); }
  }
  async function concluir() {
    if (!preparado || conflito || ocupado) return;
    setOcupado(true); setErro(""); aoAguardarConfirmacao(true);
    try {
      await ciclosApi.concluir(token, preparado.ciclo.id, preparado.comando);
      setIncerta(false); setAberto(false); onConcluido();
    } catch (error) {
      setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409);
      const respostaIncerta = !(error instanceof ErroTrabalho) || error.status >= 500;
      setIncerta(respostaIncerta); aoAguardarConfirmacao(respostaIncerta);
    } finally { setOcupado(false); }
  }
  return <div className="mt-conclusion"><button className="mt-primary" disabled={ocupado} onClick={() => void preparar()}>Concluir Ciclo</button>
    <p>Concluir valida o preenchimento e calcula as aplicações agrícolas. O salvamento de rascunho mantém apenas os dados.</p>
    {erro && !aberto && <p role="alert" className="mt-error">{erro}</p>}
    {aberto && preparado && <Dialogo titulo="Concluir Ciclo" ocupado={ocupado} onFechar={() => setAberto(false)}>
      <p>{preparado.ciclo.documento.nome || `Ciclo ${preparado.ciclo.numero}`} · {preparado.ciclo.documento.area.valor} ha · {(preparado.ciclo.producaoTotal ?? preparado.ciclo.documento.producao).valor} {(preparado.ciclo.producaoTotal ?? preparado.ciclo.documento.producao).unidade} colhidas.</p>
      <p>Confira as aplicações. O Documento ficará somente leitura após a conclusão. Nesta entrega, o resultado integrado é Amônia; as demais capacidades continuam pendentes.</p>
      {erro && <div role="alert" className="mt-error">{erro}{conflito && <p>Feche esta janela, volte aos Ciclos e reabra para conferir as versões atuais.</p>}</div>}
      <div className="mt-actions"><button disabled={ocupado} onClick={() => setAberto(false)}>Voltar ao preenchimento</button><button className="mt-primary" disabled={ocupado || conflito} onClick={() => void concluir()}>{ocupado ? "Concluindo…" : "Confirmar conclusão"}</button></div>
    </Dialogo>}
  </div>;
}

export function PreviaCiclos({ token, revisaoId, onVoltar }: { token: string; revisaoId: string; onVoltar: () => void }) {
  const [dados, setDados] = useState<PreviaRevisao | null>(null), [erro, setErro] = useState("");
  async function carregar() { try { setDados(await ciclosApi.previa(token, revisaoId)); setErro(""); } catch (e) { setErro(mensagem(e)); } }
  useEffect(() => { void carregar(); }, [token, revisaoId]);
  return <section className="mt-preview" aria-label="Prévia da Revisão"><div className="mt-section-head"><div><h2>Prévia da Revisão</h2><p>Resultados atuais dos Ciclos concluídos. Esta prévia ainda não é um resultado oficial.</p></div><button onClick={onVoltar}>Voltar aos Ciclos</button></div>
    {erro && <div role="alert" className="mt-error">{erro}<button onClick={() => void carregar()}>Recarregar prévia</button></div>}
    {!dados && !erro && <p role="status">Carregando prévia…</p>}
    {dados && <>{!dados.contribuicoes.length && <p>Ainda não há contribuições numéricas atuais.</p>}
      {!!dados.resumoCiclos.length && <section className="mt-form-panel"><h3>Ciclos desta Revisão</h3><ul>{dados.resumoCiclos.map(c => <li key={c.id}>Ciclo {c.numero}{c.nome ? ` · ${c.nome}` : ""} · {estadosCiclo[c.estado]}</li>)}</ul></section>}
      {dados.motores.map(motor => { const snapshot = motor.snapshotAtual, resultado = snapshot?.resultado;
        const contribuicao = dados.contribuicoes.find(c => c.snapshotId === snapshot?.id);
        return <article className="mt-form-panel" key={`${motor.cicloId}-${motor.motor}`}><h3>Amônia · Ciclo {motor.cicloNumero} · {motor.situacao === "ATUAL" ? "Atual" : motor.situacao === "PENDENTE" ? "Pendente" : "Com erro"}</h3>
          {motor.cicloNome && <p>{motor.cicloNome}</p>}
          {motor.motivo && <p>{motor.motivo} {motor.orientacao}</p>}
          {snapshot?.erro && <p role="alert" className="mt-error">{snapshot.erro.mensagem} O erro foi registrado; este Ciclo não contribui com Amônia na prévia.</p>}
          {resultado && contribuicao && <><p className="mt-result-number">{numero(contribuicao.quantidadeAbsoluta)} kg NH₃</p><p>Total canônico do Ciclo · emissão para o ar · mapeamento validado.</p>
            <p>{numero(resultado.totalKgNh3Ha)} kg NH₃/ha · {numero(resultado.porToneladaKgNh3)} kg NH₃/t de produto</p>
            <h4>Componentes de diagnóstico</h4><p>Estas parcelas já compõem o total acima.</p><dl className="mt-result-components">
              <div><dt>Fertilizantes minerais</dt><dd>{numero(resultado.componentes.fertilizantesMineraisKgNh3Ha)} kg NH₃/ha</dd></div>
              <div><dt>Esterco</dt><dd>{numero(resultado.componentes.manureKgNh3Ha)} kg NH₃/ha</dd></div>
              <div><dt>Vinhaça</dt><dd>{numero(resultado.componentes.vinhacaKgNh3Ha)} kg NH₃/ha</dd></div>
            </dl>{resultado.alertas.map((alerta, i) => <p key={i}>{alerta}</p>)}</>}
          {snapshot && <ResultadosPorRecorte snapshot={snapshot} />}
          {snapshot && <details className="mt-result-origin"><summary>Origem e aplicações do resultado</summary>
            <p>Área preservada: {snapshot.adaptacao.areaHa.toLocaleString("pt-BR")} ha · produção: {snapshot.adaptacao.producaoTon.toLocaleString("pt-BR")} t.</p>
            <p>{snapshot.adaptacao.phOrigem === "POR_RECORTE" ? "Consulte o pH e sua fonte nas execuções de cada recorte." : snapshot.adaptacao.entrada.contexto ? `pH utilizado: ${snapshot.adaptacao.entrada.contexto.phSolo.toLocaleString("pt-BR")} · fonte: ${origemPh(snapshot.adaptacao.phOrigem)}.` : "pH e clima não participam destas aplicações."} Cálculo: {snapshot.versaoMotor}. Adaptação: {snapshot.adaptacao.versaoAdaptador}.</p>
            <p>Catálogo: {snapshot.adaptacao.catalogoFertilizantesVersao}. Snapshot: {snapshot.id}. Executado em {new Date(snapshot.instante).toLocaleString("pt-BR")}.</p>
            {snapshot.aplicacoesNormalizadas.map(a => {
              const talhao = a.talhaoId ? snapshot.contextoRevisao.talhoes.find(t => t.id === a.talhaoId)?.nome ?? a.talhaoId : null;
              return <section key={a.entradaId} aria-label={talhao ? `Aplicação normalizada em ${talhao}` : "Aplicação consolidada normalizada"}><h4>{({ MINERAL: "Fertilizante mineral", ESTERCO: "Esterco", VINHACA: "Vinhaça" })[a.tipo] || a.tipo}{talhao ? ` · ${talhao}` : ""}</h4>
              {a.areaAtividadeHa != null && <p>Área da aplicação: {a.areaAtividadeHa.toLocaleString("pt-BR")} ha</p>}
              <p>Aplicação {a.entradaId} · fonte: {a.fonte} · teor em {a.unidadeTeorN}.</p><p>{a.conversao}</p>
              <dl>{Object.entries(a.valores).map(([chave, valor]) => <div key={chave}><dt>{medidasAplicacao[chave] || chave}</dt><dd>{numero(valor)}</dd></div>)}</dl>
            </section>; })}
          </details>}
        </article>;
      })}
      <section className="mt-cycle-pending"><h3>Capacidades ainda não integradas</h3><p>As capacidades abaixo continuam pendentes e impedem tratar esta Revisão como completa.</p><ul>{dados.capacidadesNaoIntegradas.map(c => <li key={c}>{c}</li>)}</ul></section>
    </>}
  </section>;
}

function ResultadosPorRecorte({ snapshot }: { snapshot: SnapshotAmonia }) {
  const recortes = snapshot.subexecucoes ?? [];
  if (!recortes.some(r => r.talhaoId) && recortes.length < 2) return null;
  return <details className="mt-result-origin"><summary>Resultados por recorte</summary>
    <p>{snapshot.situacao === "COM_ERRO" ? "Esta tentativa falhou. Os resultados locais abaixo são históricos e não formam contribuição na prévia." : "Estas parcelas compõem o total do Ciclo. A consolidação soma as massas e recalcula as intensidades."}</p>
    {recortes.map((recorte, i) => {
      const talhao = snapshot.contextoRevisao.talhoes.find(t => t.id === recorte.talhaoId);
      const etapa = snapshot.documento.etapas.find(e => e.id === recorte.etapaId);
      const titulo = recorte.talhaoId ? `Resultado do Talhão ${talhao?.nome ?? recorte.talhaoId}` : `Resultado do bloco consolidado ${i + 1}`;
      const contexto = recorte.adaptacao.entrada.contexto, resultado = recorte.resultado;
      return <section className="mt-stage-parcel" key={`${recorte.etapaId}-${recorte.talhaoId}-${i}`} aria-label={titulo}>
        <h4>{titulo}</h4>{etapa && <p>{etapa.nome}</p>}
        <p>Área de atividade: {recorte.adaptacao.areaHa.toLocaleString("pt-BR")} ha.</p>
        {contexto && <p>pH {contexto.phSolo.toLocaleString("pt-BR")} · {origemPh(recorte.adaptacao.phOrigem)}</p>}
        {resultado && <><p>{numero(resultado.totalKgNh3Talhao)} kg NH₃ · {numero(resultado.totalKgNh3Ha)} kg NH₃/ha</p>
          {resultado.porToneladaKgNh3 != null && <p>Produção: {recorte.adaptacao.producaoTon?.toLocaleString("pt-BR")} t · {numero(resultado.porToneladaKgNh3)} kg NH₃/t de produto.</p>}</>}
        {recorte.adaptacao.producaoTon == null && <p>{snapshot.documento.producaoTerritorial?.modo === "DISTRIBUIDA" ? "Não ocorreu colheita neste Talhão; indicador por produto indisponível." : "Produção sem distribuição territorial; indicador por produto disponível apenas no Ciclo."}</p>}
        {recorte.erro && <p role="alert" className="mt-error">{recorte.erro}</p>}
      </section>;
    })}
  </details>;
}

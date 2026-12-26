import { useEffect, useState } from "react";
import { ciclosApi, estadosCiclo, type Ciclo } from "./ciclosApi";
import { dataCivil, formatarDuasCasas } from "./formatacaoTrabalho";
import { IconeInventario } from "./IconeInventario";
import { revisoesApi, type Prontidao, type Revisao } from "./revisoesApi";
import { rotuloCultura } from "./rotulosCatalogos";
import { textoBloqueio } from "./ResultadosCiclo";
import "./visaoGeralInventario.css";

type Props = {
  token: string;
  revisao: Revisao;
  onCiclos: () => void;
  onResultados: () => void;
  onFinalizar?: () => void;
};

const orientacoes: Record<string, string> = {
  CICLOS_EM_RASCUNHO: "Complete os dados dos ciclos em preenchimento.",
  DADOS_AGRICOLAS_PENDENTES: "Confira os dados agrícolas e a distribuição por área em Ciclos produtivos.",
  MOTORES_NAO_ATUAIS: "Confira em Resultados os cálculos pendentes, desatualizados, bloqueados ou com erro.",
  SEM_CONTRIBUICOES_NUMERICAS: "É preciso ter pelo menos um resultado numérico válido. Um zero calculado também conta.",
  PUBLICACAO_BLOQUEADA: "Confira em Resultados o que impede a finalização.",
  CAPACIDADES_NAO_INTEGRADAS: "Consulte em Resultados quais cálculos estão indisponíveis.",
};

function Pendencias({ dados }: { dados: Prontidao }) {
  const codigos = new Set(dados.bloqueios.map(b => b.codigo));
  const motivos = dados.motivosPublicacao.filter(m => !codigos.has(m));
  const itens = [...new Set(dados.bloqueios.flatMap(b => {
    if (b.codigo === "PUBLICACAO_BLOQUEADA" && dados.motivosPublicacao.length) return motivos.map(textoBloqueio);
    if (b.codigo === "MOTORES_NAO_ATUAIS" && motivos.some(m => ["MOTORES_PENDENTES", "MOTORES_DESATUALIZADOS", "MOTOR_COM_ERRO"].includes(m))) return [];
    return [orientacoes[b.codigo] ?? b.mensagem];
  }))];
  if (!itens.length) return <p>Confira a situação desta revisão antes de finalizar.</p>;
  return <details className="vg-pendencias">
    <summary>{itens.length === 1 ? "1 pendência para finalizar" : `${itens.length} pendências para finalizar`}</summary>
    <ul>{itens.map(item => <li key={item}>{item}</li>)}</ul>
  </details>;
}

function ResumoCulturas({ revisao, ativos }: { revisao: Revisao; ativos: Ciclo[] }) {
  const { talhoes, catalogos } = revisao.contexto;
  const porTalhao = revisao.modoTerritorial === "COM_TALHOES";
  const culturas = new Map(catalogos.culturas.dados.map(c => [c.codigo, rotuloCultura(c.codigo, c.nome)]));
  const cultura = (c: Ciclo) => culturas.get(c.documento.culturaCodigo) || c.documento.culturaCodigo || "Cultura a informar";
  const safras = new Map<string, Ciclo>();
  const avulsos: Ciclo[] = [];
  for (const ciclo of ativos) {
    const { safra, talhaoIds } = ciclo.documento;
    if (porTalhao && safra && talhaoIds.length === 1 && talhoes.some(t => t.id === talhaoIds[0])) {
      safras.set(`${talhaoIds[0]}:${safra.estacao}`, ciclo);
    } else avulsos.push(ciclo);
  }
  function situacao(c: Ciclo) {
    return <small className="vg-status" data-preenchido={c.estado === "CONCLUIDO"}>{estadosCiclo[c.estado]}</small>;
  }
  function safra(c?: Ciclo) {
    return c ? <>{cultura(c)}{situacao(c)}</> : <span className="vg-ausente">Sem ciclo</span>;
  }
  return <>
    {porTalhao && <section aria-label="Talhões do Inventário">
      <h3>Talhões e culturas</h3>
      <table className="vg-tabela">
        <thead><tr><th>Talhão</th><th>Verão</th><th>Inverno</th></tr></thead>
        <tbody>{talhoes.map(t => <tr key={t.id}>
          <th scope="row">{t.nome}<small>{formatarDuasCasas(t.area)} ha</small></th>
          <td>{safra(safras.get(t.id + ":VERAO"))}</td>
          <td>{safra(safras.get(t.id + ":INVERNO"))}</td>
        </tr>)}</tbody>
      </table>
      {!talhoes.length && <p>Nenhum talhão selecionado nesta revisão.</p>}
    </section>}
    {avulsos.length > 0 && <section aria-label="Culturas do Inventário">
      <h3>{porTalhao ? "Ciclos sem estação definida" : "Culturas da fazenda"}</h3>
      <table className="vg-tabela">
        <thead><tr><th>Ciclo</th><th>Cultura</th><th className="vg-area">Área</th></tr></thead>
        <tbody>{avulsos.map(c => {
          const { nome, talhaoIds, area } = c.documento;
          const nomes = talhoes.filter(t => talhaoIds.includes(t.id)).map(t => t.nome);
          return <tr key={c.id}>
            <th scope="row">{nome || `Ciclo ${c.numero}`}{porTalhao && <small>{nomes.join(", ") || "Sem talhão definido"}</small>}</th>
            <td>{cultura(c)}{situacao(c)}</td>
            <td className="vg-area">{area.valor ? formatarDuasCasas(area.valor) + " ha" : "—"}</td>
          </tr>;
        })}</tbody>
      </table>
    </section>}
  </>;
}

export function VisaoGeralInventario({ token, revisao, onCiclos, onResultados, onFinalizar }: Props) {
  const [dados, setDados] = useState<{ ciclos: Ciclo[]; prontidao: Prontidao | null } | null>(null);
  const [erro, setErro] = useState(false);
  const [tentativa, setTentativa] = useState(0);
  const rascunho = revisao.estado === "RASCUNHO";
  const finalizada = revisao.estado === "FINALIZADA";
  useEffect(() => {
    let vigente = true;
    setErro(false);
    setDados(null);
    Promise.all([
      ciclosApi.listar(token, revisao.id),
      rascunho ? revisoesApi.prontidao(token, revisao.id).catch(() => null) : null,
    ]).then(([lista, prontidao]) => {
      if (vigente) setDados({ ciclos: lista.ciclos, prontidao: prontidao?.revisaoVersao === lista.revisaoVersao ? prontidao : null });
    }).catch(() => { if (vigente) setErro(true); });
    return () => { vigente = false; };
  }, [token, revisao.id, rascunho, tentativa]);

  const recarregar = <button onClick={() => setTentativa(t => t + 1)}>Atualizar visão geral</button>;
  if (erro) return <div role="alert" className="mt-error">Não foi possível consultar os ciclos. {recarregar}</div>;
  if (!dados) return <p role="status">Carregando visão geral…</p>;
  const { ciclos, prontidao } = dados;
  const ativos = ciclos.filter(c => c.estado !== "DESCARTADO");
  const preenchidos = ativos.filter(c => c.estado === "CONCLUIDO").length;
  const pendentes = ativos.length - preenchidos;
  const completos = ativos.length > 0 && pendentes === 0;
  const finalizar = rascunho && completos && onFinalizar;
  const irCiclos = <button className="mt-inventory-inline-action" onClick={onCiclos}>Ver ciclos produtivos<IconeInventario nome="arrow" /></button>;
  return <section className="vg-inventario" aria-label="Visão geral do Inventário">
    <header>
      <h2>Visão geral do Inventário</h2>
      <span>{dataCivil(revisao.dataInicial)} a {dataCivil(revisao.dataFinal)}</span>
    </header>
    <div className="vg-progresso">
      <div>
        <span>Ciclos com dados preenchidos</span>
        <strong>{preenchidos} <span>de {ativos.length}</span></strong>
        <progress aria-label="Ciclos ativos com dados preenchidos" max={ativos.length || 1} value={preenchidos}
          aria-valuetext={`${preenchidos} de ${ativos.length} ${ativos.length === 1 ? "ciclo ativo" : "ciclos ativos"}`} />
      </div>
      <div><span>Em preenchimento</span><strong>{pendentes}</strong></div>
      <div><span>Descartados</span><strong>{ciclos.length - ativos.length}</strong></div>
    </div>
    <div className="vg-revisao">
      <div>
        <h3>{finalizada ? "Revisão finalizada" : !rascunho ? "Revisão descartada" : !ativos.length ? "Nenhum ciclo ativo"
          : completos ? "Todos os ciclos ativos têm os dados preenchidos" : pendentes === 1 ? "1 ciclo em preenchimento" : `${pendentes} ciclos em preenchimento`}</h3>
        {!rascunho ? <p>Os dados e o histórico desta revisão estão preservados.</p>
          : !ativos.length ? <p>{onFinalizar ? "Acesse Ciclos produtivos para iniciar o preenchimento." : "Você pode consultar o histórico desta revisão."}</p>
          : !prontidao ? <div role="alert">Não foi possível conferir as pendências desta revisão. {recarregar}</div>
          : prontidao.pronta ? <p>{onFinalizar ? "Finalize o inventário para liberar as exportações em PDF e ICV." : "O inventário aguarda finalização."}</p>
          : <Pendencias dados={prontidao} />}
      </div>
      <div className="mt-actions">
        {(ativos.length > 0 || finalizada) && <button className="mt-text" onClick={onResultados}>{finalizada ? "Consultar resultado finalizado" : "Ver prévia"}</button>}
        {finalizar ? <button className="mt-primary" aria-haspopup="dialog" onClick={finalizar}>{prontidao?.pronta ? "Finalizar inventário" : "Conferir pendências"}</button> : irCiclos}
      </div>
    </div>
    <ResumoCulturas revisao={revisao} ativos={ativos} />
  </section>;
}

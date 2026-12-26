import { useMemo, useState } from "react";
import type { ProjetoEquipe, VisaoGeralAdmin } from "./types";
import { normalizarBusca } from "./formatacaoTrabalho";
import { IconeInventario } from "./IconeInventario";
import "./painelAdministrador.css";

const situacoes = {
  todos: "Todos os projetos",
  andamento: "Com inventários em andamento",
  finalizados: "Com inventários finalizados",
  semCiclos: "Com rascunhos sem ciclos",
  semInventarios: "Sem inventários",
  bloqueados: "Responsável sem edição",
  arquivados: "Arquivados",
};
type Filtros = { busca: string; responsavel: string; situacao: keyof typeof situacoes };
export const filtrosIniciais: Filtros = { busca: "", responsavel: "", situacao: "todos" };

function corresponde(projeto: ProjetoEquipe, situacao: Filtros["situacao"]) {
  if (situacao === "todos") return true;
  if (situacao === "arquivados") return projeto.arquivado;
  if (projeto.arquivado) return false;
  switch (situacao) {
    case "andamento": return projeto.emAndamento > 0;
    case "finalizados": return projeto.finalizados > 0;
    case "semCiclos": return projeto.semCiclosAtivos > 0;
    case "semInventarios": return !projeto.emAndamento && !projeto.finalizados && !projeto.semRevisao;
    case "bloqueados": return projeto.bloqueadoParaEdicao;
  }
}

const data = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });
const hora = new Intl.DateTimeFormat("pt-BR", { timeStyle: "short" });

function Indicadores({ dados }: { dados: VisaoGeralAdmin }) {
  const ativos = dados.projetos.filter(p => !p.arquivado);
  return <dl className="mt-team-summary" aria-label="Resumo da equipe">
    <div><dt>Assistentes ativos</dt><dd>{dados.assistentesAtivos}</dd></div>
    <div><dt>Projetos ativos</dt><dd>{ativos.length}</dd></div>
    <div><dt>Inventários em andamento</dt><dd>{ativos.reduce((n, p) => n + p.emAndamento, 0)}</dd></div>
    <div><dt>Inventários finalizados</dt><dd>{ativos.reduce((n, p) => n + p.finalizados, 0)}</dd></div>
  </dl>;
}

function Andamento({ projeto: p }: { projeto: ProjetoEquipe }) {
  const partes = [
    p.emAndamento && `${p.emAndamento} em andamento`,
    p.finalizados && `${p.finalizados} ${p.finalizados === 1 ? "finalizado" : "finalizados"}`,
    p.semRevisao && `${p.semRevisao} sem revisão ativa`,
  ].filter(Boolean);
  return <>
    {partes.length ? partes.join(" · ") : <span className="mt-team-muted">Sem inventários</span>}
    {!!p.semCiclosAtivos && <small className="mt-team-notice">{p.semCiclosAtivos} {p.semCiclosAtivos === 1 ? "rascunho sem ciclos" : "rascunhos sem ciclos"}</small>}
  </>;
}

type Props = {
  dados: VisaoGeralAdmin;
  filtros: Filtros;
  onFiltros: (filtros: Filtros) => void;
  onProjeto: (id: string) => void;
  onHistorico: (id: string) => void;
};

export function PainelAdministrador({ dados, filtros, onFiltros, onProjeto, onHistorico }: Props) {
  const { busca, responsavel, situacao } = filtros;
  const aplicados = Number(!!responsavel) + Number(situacao !== "todos");
  const [abertos, setAbertos] = useState(aplicados > 0);
  const { projetos, pessoas } = useMemo(() => {
    const projetos = [...dados.projetos].sort((a, b) => Number(a.arquivado) - Number(b.arquivado)
      || Date.parse(b.atualizadoEm) - Date.parse(a.atualizadoEm) || a.nome.localeCompare(b.nome, "pt-BR"));
    const unicos = new Map(projetos.map(p => [p.responsavelId, p]));
    const pessoas = [...unicos.values()].sort((a, b) => a.responsavelNome.localeCompare(b.responsavelNome, "pt-BR"));
    return { projetos, pessoas };
  }, [dados]);
  const termo = normalizarBusca(busca);
  const filtrando = !!termo || aplicados > 0;
  const lista = projetos.filter(p => (!responsavel || responsavel === p.responsavelId) && corresponde(p, situacao)
    && (!termo || normalizarBusca(`${p.nome} ${p.responsavelNome} ${p.responsavelEmail}`).includes(termo)));
  return <>
    <Indicadores dados={dados} />
    <section className="mt-team" aria-labelledby="mt-team-title">
      <div className="mt-team-head">
        <h2 id="mt-team-title">Projetos da equipe <span role="status">({filtrando && `${lista.length} de `}{projetos.length})</span></h2>
        <div className="mt-team-search">
          <label>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true"><circle cx="10" cy="10" r="6.8" /><path d="m15 15 6 6" /></svg>
            <input type="search" aria-label="Buscar projeto" placeholder="Projeto ou responsável" title="Busque por projeto, responsável ou e-mail"
              value={busca} onChange={e => onFiltros({ ...filtros, busca: e.target.value })} />
          </label>
          <button aria-expanded={abertos} aria-controls="mt-team-filters" onClick={() => setAbertos(v => !v)}>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" aria-hidden="true"><path d="M3 7h3m6 0h9M3 17h9m6 0h3"/><circle cx="9" cy="7" r="3"/><circle cx="15" cy="17" r="3"/></svg>
            Filtros{aplicados > 0 && ` (${aplicados})`}
          </button>
        </div>
      </div>
      <div className="mt-team-filters" id="mt-team-filters" hidden={!abertos}>
        <label>Responsável
          <select aria-label="Responsável" value={responsavel} onChange={e => onFiltros({ ...filtros, responsavel: e.target.value })}>
            <option value="">Todos os responsáveis</option>
            {pessoas.map(p => <option key={p.responsavelId} value={p.responsavelId}>{p.responsavelNome} · {p.responsavelEmail}</option>)}
          </select>
        </label>
        <label>Situação do projeto
          <select aria-label="Situação do projeto" value={situacao}
            onChange={e => onFiltros({ ...filtros, situacao: e.target.value as Filtros["situacao"] })}>
            {Object.entries(situacoes).map(([id, nome]) => <option key={id} value={id}>{nome}</option>)}
          </select>
        </label>
        <button className="mt-text" onClick={() => onFiltros(filtrosIniciais)}>Limpar filtros</button>
      </div>
      {!lista.length ? <div className="mt-empty">
        <h3>{filtrando ? "Nenhum projeto encontrado" : "Nenhum projeto cadastrado"}</h3>
        <p>{filtrando ? "Confira o nome do projeto, o responsável ou os filtros." : "Os projetos aparecerão aqui quando os assistentes técnicos os cadastrarem."}</p>
        {filtrando && <button onClick={() => onFiltros(filtrosIniciais)}>Limpar busca e filtros</button>}
      </div> :
        <table className="mt-team-list" aria-label="Projetos da equipe">
          <thead><tr><th scope="col">Projeto</th><th scope="col">Responsável</th><th scope="col">Fazendas</th>
            <th scope="col">Inventários</th><th scope="col">Última alteração</th><th scope="col">Ações</th></tr></thead>
          <tbody>{lista.map(p => {
            const instante = new Date(p.atualizadoEm);
            return <tr key={p.id}>
              <th scope="row"><strong>{p.nome}</strong>
                {p.arquivado ? <small>Arquivado</small> : p.bloqueadoParaEdicao && <small className="mt-team-notice">Responsável sem edição</small>}
              </th>
              <td id={`responsavel-${p.id}`}>{p.responsavelNome}<small>{p.responsavelEmail}</small></td>
              <td>{p.fazendas}<span className="mt-team-farm-label"> {p.fazendas === 1 ? "fazenda" : "fazendas"}</span></td>
              <td><Andamento projeto={p} /></td>
              <td><time dateTime={p.atualizadoEm}>{data.format(instante)} <small>{hora.format(instante)}</small></time></td>
              <td><div className="mt-team-actions">
                <button className="mt-text" aria-label={`Histórico de ${p.nome}`} aria-describedby={`responsavel-${p.id}`} title="Histórico do Projeto"
                  onClick={() => onHistorico(p.id)}><IconeInventario nome="history" /></button>
                <button aria-label={`Abrir projeto ${p.nome}`} aria-describedby={`responsavel-${p.id}`}
                  onClick={() => onProjeto(p.id)}>Abrir <IconeInventario nome="arrow" /></button>
              </div></td>
            </tr>;
          })}</tbody>
        </table>}
    </section>
  </>;
}

import { camposInternos, referenciaHistorica } from "./textoReferencia";
import { useEffect, useState } from "react";
import { trabalhoApi, type EventoAuditoria } from "./trabalhoApi";
import { dataCivil, normalizarBusca } from "./formatacaoTrabalho";
import { estadosCiclo, etapasAgricolas, tiposEntrada } from "./ciclosApi";
import { estadosRevisao } from "./revisoesApi";
import { gruposAmbientais, secaoAmbiental } from "./gruposAmbientais";
import "./auditoria.css";

const acoes: Record<string, string> = {
  CONSULTAR_PREPARACAO_ENTREGA: "Preparação da entrega consultada pelo Administrador", CONSULTAR_PRONTIDAO: "Prontidão consultada pelo Administrador", CONSULTAR_RESULTADO_FINALIZADO: "Resultado finalizado consultado pelo Administrador",
  ATUALIZAR_CONTEXTO: "Contexto da Revisão atualizado", PERSONALIZAR_CONTEXTO: "Fatores do contexto personalizados", PONTO_RETOMADA: "Ponto de retomada salvo",
  RECEBER_FAZENDA: "Fazenda recebida no Projeto", SALVAR_METADADOS_ENTREGA: "Preparação da entrega salva", SALVAR_QUALIDADE_FLUXO: "Qualidade do fluxo salva",
  CRIAR_PROJETO: "Projeto criado", RENOMEAR_PROJETO: "Projeto renomeado", ARQUIVAR_PROJETO: "Projeto arquivado", DESARQUIVAR_PROJETO: "Projeto restaurado",
  EDITAR_FAZENDA: "Fazenda alterada", CRIAR_TALHAO: "Talhão criado",
  CRIAR_FAZENDA: "Fazenda criada", ADICIONAR_FAZENDA: "Fazenda adicionada ao Projeto", REMOVER_FAZENDA: "Fazenda retirada do Projeto", MOVER_FAZENDA: "Fazenda movida",
  ARQUIVAR_FAZENDA: "Fazenda arquivada", DESARQUIVAR_FAZENDA: "Fazenda restaurada", EDITAR_TALHAO: "Talhão alterado", EXCLUIR_TALHAO: "Talhão excluído",
  CRIAR_INVENTARIO: "Inventário criado", ADICIONAR_INVENTARIO: "Inventário adicionado à Fazenda", ARQUIVAR_INVENTARIO: "Inventário arquivado", DESARQUIVAR_INVENTARIO: "Inventário restaurado",
  CRIAR_REVISAO: "Revisão criada", FINALIZAR_REVISAO: "Revisão finalizada", DESCARTAR_REVISAO: "Revisão descartada", RESTAURAR_REVISAO: "Revisão restaurada",
  CRIAR_CICLO: "Ciclo criado", SALVAR_CICLO: "Ciclo salvo automaticamente", CONCLUIR_CICLO: "Ciclo concluído", REABRIR_CICLO: "Ciclo reaberto",
  CALCULO_AUTOMATICO: "Cálculos atualizados automaticamente", ATUALIZAR_SITUACAO_CICLO: "Preenchimento do Ciclo reavaliado",
  DESCARTAR_CICLO: "Ciclo descartado", RESTAURAR_CICLO: "Ciclo restaurado", RECALCULAR_CICLO: "Ciclo recalculado", COPIAR_CICLO_REVISAO: "Ciclo copiado para outra Revisão", COPIAR_ETAPA: "Etapa copiada",
  MIGRAR_DOCUMENTO: "Formulário do Ciclo atualizado", MIGRAR_PERSONALIZACAO_CONTEXTO: "Personalização do contexto atualizada", REABRIR_POR_CONTEXTO: "Ciclo reaberto após atualização de contexto",
  GERAR_EXPORTACAO: "Exportação gerada", BAIXAR_EXPORTACAO: "Arquivo baixado pelo Administrador", CONSULTAR_EXPORTACAO: "Exportação consultada pelo Administrador",
  CONSULTAR_PROJETO: "Projeto consultado pelo Administrador", CONSULTAR_FAZENDA: "Fazenda consultada pelo Administrador", CONSULTAR_INVENTARIO: "Inventário consultado pelo Administrador",
  CONSULTAR_REVISAO: "Revisão consultada pelo Administrador", CONSULTAR_CICLO: "Ciclo consultado pelo Administrador", CONSULTAR_AUDITORIA: "Histórico consultado pelo Administrador",
  CONSULTAR_PREVIA: "Resultados consultados pelo Administrador", CONSULTAR_RESULTADOS_CICLO: "Resultados do Ciclo consultados pelo Administrador", CONSULTAR_PREPARACAO_EXPORTACAO: "Preparação da exportação consultada pelo Administrador",
};
const objeto = (valor: unknown): Record<string, unknown> => valor !== null && typeof valor === "object" && !Array.isArray(valor) ? valor as Record<string, unknown> : {};
const instanteUtc = (valor: string) => new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "medium", timeZone: "UTC" }).format(new Date(valor)) + " UTC";
const rotulos: Record<string, string> = { primeiroValor: "Primeiro valor", ultimoValor: "Último valor", documento: "Documento salvo", antes: "Antes", depois: "Depois", sessaoEdicao: "Sessão de edição", subsecao: "Seção de retomada" };
const rotulo = (campo: string) => rotulos[campo] || campo.replace(/([a-z])([A-Z])/g, "$1 $2").replace(/_/g, " ");
const valores: Record<string, string> = { ...estadosCiclo, ...estadosRevisao, ...etapasAgricolas, ...tiposEntrada,
  ATUAL: "Atual", PENDENTE: "Pendente", COM_ERRO: "Com erro", BLOQUEADO: "Bloqueado", DESATUALIZADO: "Desatualizado", DISPONIVEL: "Disponível",
  NAO_APLICAVEL: "Não aplicável", NAO_OCORREU: "Não ocorreu", APLICAVEL: "Aplicável", INFORMADO: "Informado", AUSENTE: "Não informado", NAO_INFORMADO: "Não informado",
  CONSOLIDADA: "Consolidada", DISTRIBUIDA: "Distribuída", COM_TALHOES: "Com Talhões", SEM_TALHOES: "Sem Talhões", VARIA_POR_TALHAO: "Varia por Talhão",
  PDF: "PDF", ICV: "ICV", COOL: "Fria", TEMPERATE: "Temperada", WARM: "Quente", FINAL: "Final", FAZENDA: "Fazenda", CULTURA: "Cultura", TALHAO: "Talhão", CICLO: "Ciclo",
  CANONICO: "Canônico", WORKBOOK: "Perfil legado", USUARIO: "Assistente técnico", ADMINISTRADOR: "Administrador", ATIVO: "Ativo", INATIVO: "Inativo",
  MASSA_FRESCA: "Massa fresca", MASSA_SECA: "Massa seca", AMONIA: "Amônia", NITRATO: "Lixiviação de nitrato", NITRATE_LEACHING: "Lixiviação de nitrato", N2O_AR: "N₂O",
  PESTICIDAS_PESTLCI: "PestLCI", CARBON_UPTAKE: "Remoção pela produção", CO2_FOSSIL: "CO₂ fóssil", LUC_BRLUC: "Mudança de uso da terra", FOSFORO_AGUA: "Fósforo para água superficial", NO2: "NO₂", N2O: "N₂O", BIOMASSA_QUEIMADA: "Queima de biomassa",
};
const camposComRotulos = new Set(["estado", "estadoAnterior", "estadoPosterior", "situacao", "tipo", "modo", "modoTerritorial", "papel", "status", "condicaoClimatica", "declaracao", "motor", "baseProducao", "escopo", "perfil"]);
function secaoDeRetomada(valor: string) {
  if (valor.startsWith("ETAPA:")) return "Insumos agrícolas · Etapa selecionada";
  const grupo = gruposAmbientais.find(g => secaoAmbiental(g.id) === valor);
  if (grupo) return `Parâmetros ambientais · ${grupo.nome}`;
  const secoes: Record<string, string> = { CULTURA: "Perfil produtivo", PRODUCAO: "Perfil produtivo", ETAPAS: "Insumos agrícolas", QUEIMA: "Queima de biomassa",
    OPERACOES: "Operações e combustíveis (histórico)", RESIDUOS: "Resíduos sólidos (histórico)", PARAMETROS: "Parâmetros ambientais", CONCLUSAO: "Revisão do Ciclo", "PARAMETROS:PASTEJO": "Pastejo (histórico)" };
  return secoes[valor] || "Seção preservada";
}

function cicloConcluido({ acao, dados }: EventoAuditoria) {
  return acao === "CONCLUIR_CICLO" || (acao === "ATUALIZAR_SITUACAO_CICLO"
    && dados.estadoPosterior === "CONCLUIDO" && dados.estadoAnterior !== "CONCLUIDO");
}

function tituloAcao(evento: EventoAuditoria) {
  const acao = cicloConcluido(evento) ? "CONCLUIR_CICLO" : evento.acao;
  return acoes[acao] || acao.replace(/_/g, " ").toLocaleLowerCase("pt-BR") || "Evento registrado";
}

function inicioDoGrupo(evento: EventoAuditoria) {
  const { quantidadeVersoes, primeiroInstante } = evento.dados;
  return evento.acao === "SALVAR_CICLO" && Number(quantidadeVersoes) > 1 && typeof primeiroInstante === "string" ? primeiroInstante : null;
}

function nomeDoEvento(evento: EventoAuditoria) {
  const dados = evento.dados;
  return String(objeto(dados.ultimoValor).nome || objeto(dados.documento).nome || objeto(dados.depois).nome || dados.nome || "");
}

const atividades = {
  todas: { nome: "Todas as atividades", ajuda: "Veja quem alterou ou consultou os dados do Projeto e quem baixou arquivos." },
  alteracoes: { nome: "Alterações", ajuda: "Inclui edições, Ciclos concluídos e Revisões finalizadas." },
  consultas: { nome: "Consultas", ajuda: "Acessos e downloads do Administrador." },
  conclusoes: { nome: "Conclusões", ajuda: "Ciclos concluídos e Revisões finalizadas." },
};
type Atividade = keyof typeof atividades;

function correspondeAtividade(evento: EventoAuditoria, atividade: Atividade) {
  if (atividade === "todas") return true;
  const { acao } = evento;
  if (atividade === "conclusoes") return cicloConcluido(evento) || acao === "FINALIZAR_REVISAO";
  const consulta = acao.startsWith("CONSULTAR_") || acao.startsWith("BAIXAR_");
  return atividade === "consultas" ? consulta : !consulta;
}

export function Auditoria({ token, projetoId, administrador = false }: { token: string; projetoId: string; administrador?: boolean }) {
  const [eventos, setEventos] = useState<EventoAuditoria[]>([]);
  const [atividade, setAtividade] = useState<Atividade>(administrador ? "alteracoes" : "todas");
  const [individuais, setIndividuais] = useState(false);
  const [busca, setBusca] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [tentativa, setTentativa] = useState(0);
  useEffect(() => {
    let ativo = true;
    setCarregando(true); setErro(""); setEventos([]);
    // Cada leitura administrativa gera um evento. Evite a leitura da montagem descartada pelo StrictMode.
    queueMicrotask(() => {
      if (!ativo) return;
      trabalhoApi.auditoria(token, projetoId, !individuais).then(lista => { if (ativo) setEventos([...lista].reverse()); })
        .catch(e => { if (ativo) setErro(e instanceof Error ? e.message : "Não foi possível carregar o histórico. Tente novamente."); })
        .finally(() => { if (ativo) setCarregando(false); });
    });
    return () => { ativo = false; };
  }, [token, projetoId, individuais, tentativa]);
  const filtro = normalizarBusca(busca);
  const mostraSalvamentos = atividade === "todas" || atividade === "alteracoes";
  const encontrados = eventos.filter(e => {
    if (!correspondeAtividade(e, atividade)) return false;
    if (!filtro) return true;
    const inicio = inicioDoGrupo(e);
    return normalizarBusca([tituloAcao(e), e.atorNome, nomeDoEvento(e), e.agregadoId, instanteUtc(e.instante), inicio && instanteUtc(inicio)].join(" ")).includes(filtro);
  });
  return <section className="mt-audit" aria-label="Eventos do Projeto" aria-busy={carregando}>
    <p id="mt-audit-help">{atividades[atividade].ajuda}</p>
    <div className="mt-audit-toolbar">
      <label>Tipo de atividade
        <select aria-label="Tipo de atividade" aria-describedby="mt-audit-help" value={atividade} onChange={e => setAtividade(e.target.value as Atividade)}>
          {Object.entries(atividades).map(([valor, tipo]) => <option key={valor} value={valor}>{tipo.nome}</option>)}
        </select>
      </label>
      <label className="mt-search">Buscar no histórico<input type="search" value={busca} onChange={e => setBusca(e.target.value)} placeholder="Ação, pessoa, nome ou data" /></label>
      {mostraSalvamentos && <label className="mt-audit-toggle"><input type="checkbox" checked={individuais} onChange={e => setIndividuais(e.target.checked)} />Mostrar cada salvamento</label>}
      <button onClick={() => setTentativa(v => v + 1)} disabled={carregando}>Atualizar histórico</button>
    </div>
    {carregando && <p role="status">Carregando histórico…</p>}
    {erro && <div className="mt-error" role="alert"><p>{erro}</p><button onClick={() => setTentativa(v => v + 1)}>Tentar novamente</button></div>}
    {!carregando && !erro && <>
      <p role="status">{encontrados.length} {encontrados.length === 1 ? "evento" : "eventos"}{mostraSalvamentos && (individuais ? " · Salvamentos individuais" : " · Salvamentos agrupados por sessão")} · Horários em UTC</p>
      {encontrados.length ? <ol className="mt-audit-list">{encontrados.map(evento => <li key={evento.id}><Evento evento={evento} /></li>)}</ol>
        : <p>{!eventos.length ? "Ainda não há eventos registrados neste Projeto." : filtro ? "Nenhum evento encontrado para essa busca." : "Nenhum evento deste tipo. Selecione Todas as atividades para ver o histórico completo."}</p>}
    </>}
  </section>;
}

function Evento({ evento }: { evento: EventoAuditoria }) {
  const dados = evento.dados;
  const inicio = inicioDoGrupo(evento);
  const quantidade = Number(dados.quantidadeVersoes || 0);
  const nome = nomeDoEvento(evento);
  // O agrupamento de um único salvamento traz o mesmo documento nas duas pontas.
  const detalhes = evento.acao === "SALVAR_CICLO" && quantidade > 0
    ? { sessaoEdicao: dados.sessaoEdicao, ...(quantidade === 1
        ? { documento: dados.ultimoValor }
        : { primeiroValor: dados.primeiroValor, ultimoValor: dados.ultimoValor }) }
    : dados;
  return <article className="mt-audit-event">
    <div className="mt-audit-heading"><h2>{tituloAcao(evento)}</h2>
      <span>{inicio && <><time dateTime={inicio}>{instanteUtc(inicio)}</time> a </>}<time dateTime={evento.instante}>{instanteUtc(evento.instante)}</time></span>
    </div>
    {nome && <p className="mt-audit-name">{nome}</p>}
    <p>{evento.atorNome} · Versão {evento.versaoAnterior}{evento.versaoAnterior !== evento.versaoPosterior && ` → ${evento.versaoPosterior}`}</p>
    {quantidade > 1 && <p>{quantidade} salvamentos na mesma sessão</p>}
    <details><summary>Contexto do evento</summary>
      <dl className="mt-audit-identifiers"><dt>Registro</dt><dd>{evento.id}</dd><dt>Alvo</dt><dd>{evento.agregadoId}</dd><dt>Usuário</dt><dd>{evento.atorId}</dd></dl>
      {Object.keys(detalhes).length ? <ValoresAuditoria valor={detalhes} /> : <p>O evento não possui detalhes adicionais.</p>}
    </details>
  </article>;
}

export function ValoresAuditoria({ valor, campo = "" }: { valor: unknown; campo?: string }) {
  if (valor == null) return <span>Não informado</span>;
  if (typeof valor !== "object") {
    const texto = String(valor);
    if (/^\d{4}-\d{2}-\d{2}$/.test(texto) && campo.startsWith("data")) return <span>{dataCivil(texto)}</span>;
    const exibido = campo === "subsecao" ? secaoDeRetomada(texto) : camposComRotulos.has(campo) ? valores[texto] || texto.replace(/_/g, " ").toLocaleLowerCase("pt-BR") : texto || "Não informado";
    return <span>{typeof valor === "boolean" ? valor ? "Sim" : "Não" : referenciaHistorica(exibido, campo)}</span>;
  }
  const entradas = Object.entries(valor).filter(([chave]) => !camposInternos.has(chave));
  if (!entradas.length) return <span>Sem itens</span>;
  return <dl className="mt-audit-values">{entradas.map(([chave, conteudo]) => {
    const lista = Array.isArray(valor);
    const item = <ValoresAuditoria valor={conteudo} campo={lista ? campo : chave} />;
    const nome = chave === "D798" ? "Óxidos de nitrogênio" : chave === "D797" ? "Óxido nitroso" : rotulo(chave);
    return <div key={chave}><dt>{lista ? `Item ${Number(chave) + 1}` : nome}</dt><dd>{conteudo !== null && typeof conteudo === "object"
      ? <details><summary>Consultar valores</summary>{item}</details> : item}</dd></div>;
  })}</dl>;
}

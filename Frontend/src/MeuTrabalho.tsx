import { InputNumerico } from "./CampoDecimal";
import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import agricycleLogo from "./assets/agricycle-logo.png";
import { api } from "./api";
import type { Usuario, VisaoGeralAdmin } from "./types";
import { PainelAdministrador, filtrosIniciais } from "./PainelAdministrador";
import { ErroTrabalho, trabalhoApi, localizacaoFazenda, type FazendaTrabalho, type Projeto, type Municipio, type Inventario } from "./trabalhoApi";
import { SeletorMunicipio, type EscolhaMunicipio } from "./SeletorMunicipio";
import { EdicaoFazenda } from "./EdicaoFazenda";
import { InventarioDetalhe, InventarioForm, ListaInventarios } from "./Inventarios";
import { useComando } from "./useComando";
import { formatarDuasCasas as area, normalizarBusca, somarAreas } from "./formatacaoTrabalho";
import { Arquivamento, MovimentacaoFazenda, TalhoesCadastro, TalhaoForm } from "./Organizacao";
import { CalculosAnteriores } from "./CalculosAnteriores";
import { Auditoria } from "./Auditoria";
import { revisoesApi } from "./revisoesApi";
import { ContextoNavegacaoTrabalho, useHistoricoTrabalho } from "./useNavegacaoTrabalho";
import "./meuTrabalho.css";

type RascunhoFazenda = EscolhaMunicipio & { nome: string; produtor: string; areaTotal: string; areaProdutiva: string;
  quantidade: string; talhoes: { nome: string; area: string }[] };
const novoRascunho = (): RascunhoFazenda => ({ nome: "", produtor: "", areaTotal: "", areaProdutiva: "", municipioId: "", uf: "", buscaMunicipio: "", quantidade: "0", talhoes: [] });
const iniciado = (f: RascunhoFazenda) => f.nome || f.produtor || f.areaTotal || f.areaProdutiva || f.uf || f.talhoes.length;
const mensagem = (erro: unknown) => erro instanceof Error ? erro.message : "Não foi possível confirmar esta ação. Mantenha esta tela aberta e tente novamente.";

export function MeuTrabalho({ token, usuario, onLogout, administracao }: {
  token: string; usuario: Usuario; onLogout: () => void; administracao: ReactNode;
}) {
  const antesDeSair = useRef<(() => Promise<boolean>) | null>(null);
  const guardarSaida = useCallback((guardar: (() => Promise<boolean>) | null) => { antesDeSair.current = guardar; }, []);
  const navegacao = useHistoricoTrabalho(async () => !antesDeSair.current || await antesDeSair.current());
  const { rota, ir: setRota, atualizar: atualizarRota } = navegacao;
  async function salvarAntesDeOrganizar() { return !antesDeSair.current || await antesDeSair.current(); }
  const [projetos, setProjetos] = useState<Projeto[]>([]);
  const [municipios, setMunicipios] = useState<Municipio[]>([]);
  const [projeto, setProjeto] = useState<Projeto | null>(null);
  const [fazendas, setFazendas] = useState<FazendaTrabalho[]>([]);
  const [fazenda, setFazenda] = useState<FazendaTrabalho | null>(null);
  const [inventarios, setInventarios] = useState<Inventario[]>([]);
  const [inventario, setInventario] = useState<Inventario | null>(null);
  // A troca de página não deve montar a próxima tela com os dados da anterior.
  const [paginaPronta, setPaginaPronta] = useState<typeof rota.pagina | null>(null);
  const carregando = paginaPronta !== rota.pagina;
  const [erro, setErro] = useState("");
  const [revisao, setRevisao] = useState(0);
  const [modal, setModal] = useState<"criar" | "renomear" | null>(null);
  const [rascunhos, setRascunhos] = useState<Record<string, RascunhoFazenda>>({});
  const [busca, setBusca] = useState("");
  const [painel, setPainel] = useState<VisaoGeralAdmin | null>(null);
  const [filtros, setFiltros] = useState(filtrosIniciais);
  const titulo = useRef<HTMLHeadingElement>(null);
  const administrador = usuario.papel === "ADMINISTRADOR";
  const inicioAdmin = administrador && rota.pagina === "inicio";
  const inicio = administrador ? "Início" : "Meus projetos";

  useEffect(() => {
    let ativo = true;
    setPaginaPronta(null); setErro(""); setProjeto(null); setFazenda(null); setInventario(null);
    async function carregar() {
      if (rota.pagina === "anteriores" || rota.pagina === "admin") return;
      if (inicioAdmin) {
        const dados = await api.visaoGeralAdmin(token);
        if (ativo) setPainel(dados);
        return;
      }
      const [lista, catalogo, avaliacoes] = await Promise.all([
        administrador ? [] : trabalhoApi.projetos(token),
        rota.pagina === "nova-fazenda" && !administrador ? trabalhoApi.municipios(token) : [],
        !administrador || rota.pagina === "fazenda" ? trabalhoApi.inventarios(token) : [],
      ]);
      if (!ativo) return;
      let avaliacao = rota.inventarioId ? await trabalhoApi.inventario(token, rota.inventarioId) : null;
      if (avaliacao && rota.revisaoId && rota.revisaoId !== avaliacao.revisao.id) {
        const selecionada = await revisoesApi.obter(token, rota.revisaoId);
        if (selecionada.inventarioId !== avaliacao.id) throw new Error("Esta Revisão pertence a outro Inventário. Abra o Inventário desejado por Meus projetos.");
        avaliacao = { ...avaliacao, revisao: selecionada };
      }
      const fazendaId = avaliacao?.fazendaId ?? rota.fazendaId;
      const detalhe = fazendaId ? await trabalhoApi.fazenda(token, fazendaId) : null;
      const projetoId = detalhe?.projetoId ?? rota.projetoId;
      const atual = projetoId ? await trabalhoApi.projeto(token, projetoId) : null;
      const propriedades = atual && (!administrador || rota.pagina === "projeto") ? await trabalhoApi.fazendas(token, atual.id) : [];
      if (ativo) {
        setProjetos(lista); setMunicipios(catalogo); setProjeto(atual); setFazendas(propriedades); setFazenda(detalhe); setInventarios(avaliacoes); setInventario(avaliacao);
        if (projetoId !== rota.projetoId || fazendaId !== rota.fazendaId || avaliacao && avaliacao.revisao.id !== rota.revisaoId)
          atualizarRota({ projetoId, fazendaId, ...(avaliacao ? { revisaoId: avaliacao.revisao.id } : {}) }, true);
        if (rota.pagina === "nova-fazenda" && projetoId && !administrador && !atual?.bloqueadoParaEdicao)
          setRascunhos(atuais => ({ ...atuais, [projetoId]: atuais[projetoId] ?? novoRascunho() }));
      }
    }
    carregar().catch(error => { if (ativo) setErro(mensagem(error)); }).finally(() => { if (ativo) setPaginaPronta(rota.pagina); });
    return () => { ativo = false; };
  }, [token, rota.pagina, rota.projetoId, rota.fazendaId, rota.inventarioId, rota.revisaoId, revisao, atualizarRota, administrador, inicioAdmin]);

  useEffect(() => { if (!carregando) titulo.current?.focus(); }, [rota.pagina, rota.inventarioId, carregando]);

  function abrirProjeto(id: string) { setRota({ pagina: "projeto", projetoId: id }); }
  function abrirFazenda(item: FazendaTrabalho) { setRota({ pagina: "fazenda", projetoId: item.projetoId, fazendaId: item.id }); }
  function abrirInventario(item: Inventario) { setRota({ pagina: "inventario", projetoId: item.projetoId, fazendaId: item.fazendaId, inventarioId: item.id, revisaoId: item.revisao.id }); }
  function iniciarFazenda() {
    if (!projeto) return;
    setRascunhos(atuais => ({ ...atuais, [projeto.id]: atuais[projeto.id] ?? novoRascunho() }));
    setRota({ pagina: "nova-fazenda", projetoId: projeto.id });
  }
  const termo = normalizarBusca(busca);
  const visiveis = termo ? projetos.filter(p => normalizarBusca(p.nome).includes(termo)) : projetos;
  const bloqueio = projeto?.arquivado ? "O Projeto está arquivado."
    : fazenda?.arquivado ? "A Fazenda está arquivada."
    : inventario?.arquivado ? "O Inventário está arquivado."
    : projeto?.bloqueadoParaEdicao || fazenda?.bloqueadoParaEdicao || inventario?.bloqueadoParaEdicao
      ? "A conta responsável está sem permissão de edição." : "";
  const projetoDaEquipe = administrador && projeto && painel?.projetos.find(p => p.id === projeto.id);
  const nomePagina = inicioAdmin ? "Visão geral" : rota.pagina === "inicio" ? "Meus projetos" : rota.pagina === "nova-fazenda" ? "Adicionar Fazenda"
    : rota.pagina === "auditoria" ? "Histórico do Projeto" : rota.pagina === "novo-talhao" ? "Novo Talhão" : rota.pagina === "editar-talhao" ? "Editar Talhão"
    : rota.pagina === "novo-inventario" ? "Novo inventário" : rota.pagina === "inventario" ? inventario?.nome
    : rota.pagina === "fazenda" ? fazenda?.nome : rota.pagina === "admin" ? "Contas de acesso" : rota.pagina === "anteriores" ? "Projetos cadastrados" : projeto?.nome;

  return <ContextoNavegacaoTrabalho.Provider value={navegacao}><div className="mt-app">
    <a className="mt-skip" href="#mt-conteudo" onClick={e => { e.preventDefault(); titulo.current?.focus(); }}>Ir para o conteúdo</a>
    <header className={administrador ? "mt-header mt-header-admin" : "mt-header"}><div className="mt-header-inner">
      <button className="mt-brand" aria-label={`AgriCycle, ${inicio}`} onClick={() => setRota({ pagina: "inicio" })}><img src={agricycleLogo} alt="AgriCycle" /></button>
      <nav aria-label="Navegação principal">
        <button aria-current={rota.pagina === "inicio" ? "page" : undefined} onClick={() => setRota({ pagina: "inicio" })}>{inicio}</button>
        {administrador && <button aria-current={rota.pagina === "admin" ? "page" : undefined} onClick={() => setRota({ pagina: "admin" })}>Contas de acesso</button>}
        <button title="Consultar cálculos avulsos de cadastros anteriores" aria-current={rota.pagina === "anteriores" ? "page" : undefined} onClick={() => setRota({ pagina: "anteriores" })}>Projetos cadastrados</button>
      </nav>
      <div className="mt-account"><span><strong>{usuario.nome}</strong><small>{administrador ? "Administrador" : "Assistente técnico"}</small></span><button onClick={async () => { if (!antesDeSair.current || await antesDeSair.current()) onLogout(); }}>Sair</button></div>
    </div></header>
    <main className={`mt-workspace${rota.pagina === "admin" ? " mt-access-workspace" : inicioAdmin ? " mt-admin-home" : ""}`} id="mt-conteudo">
      {rota.projetoId && <nav className="mt-crumbs" aria-label="Localização">
        <button onClick={() => setRota({ pagina: "inicio" })}>{administrador ? "Projetos da equipe" : inicio}</button>
        {projeto && <><span aria-hidden="true">/</span><button onClick={() => abrirProjeto(projeto.id)}>{projeto.nome}</button></>}
        {fazenda && <><span aria-hidden="true">/</span><button onClick={() => abrirFazenda(fazenda)}>{fazenda.nome}</button></>}
        {inventario && <><span aria-hidden="true">/</span><span>{inventario.nome}</span></>}
        {projeto && rota.pagina !== "auditoria" && <><span aria-hidden="true">·</span><button onClick={() => setRota({ pagina: "auditoria", projetoId: projeto.id })}>Histórico do Projeto</button></>}
      </nav>}
      {(rota.pagina !== "inventario" || carregando || erro) && <div className="mt-page-head"><div><h1 ref={titulo} tabIndex={-1}>{nomePagina || "Seu trabalho"}</h1>
        {rota.pagina === "inicio" && !administrador && <p>Organize seus Projetos e continue o trabalho em cada Fazenda.</p>}
        {rota.pagina === "admin" && administrador && <p>Gerencie quem pode acessar o AgriCycle.</p>}
        {rota.pagina === "projeto" && (projetoDaEquipe ? <p>Responsável · {projetoDaEquipe.responsavelNome}</p> : !!fazendas.length && <p>Fazendas acompanhadas neste Projeto.</p>)}
        {rota.pagina === "nova-fazenda" && !administrador && !bloqueio && <p>Você pode incluir os Talhões agora ou depois, no cadastro da Fazenda.</p>}
      </div><div className="mt-actions">
        {inicioAdmin && !erro && <button className="mt-admin-refresh" disabled={carregando} onClick={() => setRevisao(v => v + 1)}>
          <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round"><path d="M20 4v6h-6m6 0a8 8 0 1 0-.8 6" /></svg>
          Atualizar
        </button>}
        {rota.pagina === "fazenda" && fazenda && projeto && !administrador && !fazenda.bloqueadoParaEdicao && <button className="mt-primary" onClick={() => setRota({ pagina: "novo-inventario", projetoId: projeto.id, fazendaId: fazenda.id })}>Novo inventário</button>}
        {rota.pagina === "inicio" && !administrador && <button className="mt-primary" onClick={() => setModal("criar")}>Novo projeto</button>}
        {rota.pagina === "projeto" && projeto && !administrador && !projeto.bloqueadoParaEdicao && <>
          <button className="mt-text" onClick={() => setModal("renomear")}>Renomear projeto</button>
          <button className="mt-primary" onClick={iniciarFazenda}>Adicionar Fazenda</button>
        </>}
        {!carregando && !administrador && rota.pagina === "projeto" && projeto && <Arquivamento token={token} tipo="Projeto" item={projeto} antesDeAbrir={salvarAntesDeOrganizar} onSalvo={() => setRevisao(v => v + 1)} />}
        {!carregando && !administrador && rota.pagina === "fazenda" && fazenda && !projeto?.bloqueadoParaEdicao && <Arquivamento token={token} tipo="Fazenda" item={fazenda} antesDeAbrir={salvarAntesDeOrganizar} onSalvo={() => setRevisao(v => v + 1)} />}
        {!carregando && !administrador && rota.pagina === "fazenda" && fazenda && !fazenda.bloqueadoParaEdicao && <MovimentacaoFazenda token={token} fazenda={fazenda} projetos={projetos} onSalvo={abrirFazenda} />}
      </div></div>}
      {erro && <div className="mt-error" role="alert"><p>{erro}</p><button onClick={() => setRevisao(value => value + 1)}>Tentar carregar novamente</button></div>}
      {carregando && <p role="status" className="mt-loading">Carregando seu trabalho…</p>}
      {!carregando && !erro && <>
        {inicioAdmin && painel && <PainelAdministrador dados={painel} filtros={filtros} onFiltros={setFiltros}
          onProjeto={abrirProjeto} onHistorico={projetoId => setRota({ pagina: "auditoria", projetoId })} />}
        {administrador && !inicioAdmin && rota.pagina !== "admin" && rota.pagina !== "anteriores" && rota.pagina !== "auditoria" && !bloqueio && <p className="mt-readonly">Supervisão administrativa · somente leitura. O trabalho permanece sob responsabilidade do Assistente técnico.</p>}
        {rota.pagina === "auditoria" && projeto && <Auditoria token={token} projetoId={projeto.id} administrador={administrador} />}
        {bloqueio && <p className="mt-readonly" role="status">Somente leitura. {bloqueio}</p>}
        {rota.pagina === "inicio" && !administrador && <>
          {projetos.map(p => {
            const rascunho = rascunhos[p.id];
            if (p.bloqueadoParaEdicao || !rascunho || !iniciado(rascunho)) return null;
            return <section className="mt-resume" key={p.id}><div><h2>Continue o cadastro da Fazenda</h2><p>{rascunho.nome || "Fazenda ainda sem nome"} · {p.nome}</p><small>Os dados ficam nesta aba até você recarregar a página, fechar a aba ou sair da conta.</small></div><button onClick={() => setRota({ pagina: "nova-fazenda", projetoId: p.id })}>Retomar cadastro</button></section>;
          })}
          <div className="mt-section-head"><h2>Projetos <span>({termo && `${visiveis.length} de `}{projetos.length})</span></h2><label className="mt-search">Buscar projeto<input value={busca} onChange={e => setBusca(e.target.value)} type="search" /></label></div>
          {!projetos.length ? <section className="mt-empty"><h2>Seu primeiro Projeto começa aqui</h2><p>Use Novo projeto para organizar as Fazendas que você acompanha.</p></section>
            : !visiveis.length ? <p role="status">Nenhum Projeto encontrado para essa busca.</p>
            : <div className="mt-project-grid">{visiveis.map(item => <button className="mt-project" key={item.id} aria-label={`Abrir projeto ${item.nome}`} onClick={() => abrirProjeto(item.id)}><h3>{item.nome}</h3><span>{item.arquivado ? "Arquivado · somente leitura" : item.bloqueadoParaEdicao ? "Somente leitura" : "Abrir Fazendas"}</span><span aria-hidden="true">→</span></button>)}</div>}
        </>}
        {rota.pagina === "projeto" && <>{!fazendas.length ? <section className="mt-empty"><h2>Este Projeto ainda não tem Fazendas</h2>{!administrador && !bloqueio && <p>Use Adicionar Fazenda para cadastrar a primeira.</p>}</section>
          : <div className="mt-farm-grid">{fazendas.map(item => <article className="mt-farm" key={item.id}><h2>{item.nome}</h2><p>{item.produtor || "Produtor não informado"}</p><div className="mt-metadata">{item.arquivado && <span>Arquivada · somente leitura</span>}<span>{area(item.areaProdutiva)} ha produtivos</span><span>{item.talhoes.length} {item.talhoes.length === 1 ? "Talhão" : "Talhões"}</span><span>{localizacaoFazenda(item)}</span></div><button onClick={() => abrirFazenda(item)} aria-label={`Abrir Fazenda ${item.nome}`}>Abrir Fazenda</button>{!administrador && !item.bloqueadoParaEdicao && <button onClick={() => setRota({ pagina: "novo-inventario", projetoId: item.projetoId, fazendaId: item.id })} aria-label={`Novo inventário em ${item.nome}`}>Novo inventário</button>}</article>)}</div>}</>}
        {rota.pagina === "nova-fazenda" && projeto && !projeto.bloqueadoParaEdicao && !administrador && rascunhos[projeto.id] && <FazendaForm token={token} projeto={projeto} municipios={municipios}
          rascunho={rascunhos[projeto.id]} onChange={valor => setRascunhos(atuais => ({ ...atuais, [projeto.id]: valor }))}
          onAtualizar={async () => setProjeto(await trabalhoApi.projeto(token, projeto.id))}
          onVoltar={() => abrirProjeto(projeto.id)} onSalvo={item => { setRascunhos(atuais => { const copia = { ...atuais }; delete copia[projeto.id]; return copia; }); abrirFazenda(item); }} />}
        {rota.pagina === "fazenda" && fazenda && <>
          <section className="mt-farm-summary" aria-label="Dados da Fazenda"><div><span>Produtor</span><strong>{fazenda.produtor || "Não informado"}</strong></div><div><span>Área total</span><strong>{area(fazenda.areaTotal)} ha</strong></div><div><span>Área produtiva</span><strong>{area(fazenda.areaProdutiva)} ha</strong></div><div><span>Município</span><strong>{localizacaoFazenda(fazenda)}</strong></div></section>
          {!administrador && !fazenda.bloqueadoParaEdicao && <EdicaoFazenda key={`${fazenda.id}:${fazenda.versao}`} token={token} fazenda={fazenda} onSalvo={() => setRevisao(v => v + 1)} />}
          <ListaInventarios itens={inventarios.filter(i => i.fazendaId === fazenda.id)} onAbrir={abrirInventario} />
          <TalhoesCadastro token={token} fazenda={fazenda} somenteLeitura={administrador || fazenda.bloqueadoParaEdicao} onSalvo={() => setRevisao(v => v + 1)}
            onEditar={talhaoId => setRota({ pagina: talhaoId ? "editar-talhao" : "novo-talhao", projetoId: fazenda.projetoId, fazendaId: fazenda.id, talhaoId })} />
        </>}
        {(rota.pagina === "novo-talhao" || rota.pagina === "editar-talhao") && fazenda && !administrador && !fazenda.bloqueadoParaEdicao && <TalhaoForm key={rota.talhaoId ?? "novo"} token={token} fazenda={fazenda}
          talhao={fazenda.talhoes.find(t => t.id === rota.talhaoId)} novo={rota.pagina === "novo-talhao"} excluir={false} onFechar={() => abrirFazenda(fazenda)} onSalvo={() => abrirFazenda(fazenda)} />}
        {rota.pagina === "novo-inventario" && fazenda && !fazenda.bloqueadoParaEdicao && !administrador && <InventarioForm token={token} fazenda={fazenda} onVoltar={() => abrirFazenda(fazenda)} onAtualizar={async () => setFazenda(await trabalhoApi.fazenda(token, fazenda.id))} onSalvo={abrirInventario} />}
        {rota.pagina === "inventario" && inventario && <InventarioDetalhe item={inventario} token={token} guardarSaida={guardarSaida}
          somenteLeitura={administrador || inventario.bloqueadoParaEdicao} onAtualizado={setInventario} tituloRef={titulo} onVoltar={() => { if (fazenda) abrirFazenda(fazenda); }}
          acoesCadastro={!administrador && !fazenda?.bloqueadoParaEdicao && <Arquivamento token={token} tipo="Inventário" item={inventario} antesDeAbrir={salvarAntesDeOrganizar} onSalvo={() => setRevisao(v => v + 1)} />} />}
        {rota.pagina === "admin" && (administrador ? administracao : <p role="alert">Apenas administradores podem gerenciar contas de acesso.</p>)}
        {rota.pagina === "anteriores" && <CalculosAnteriores token={token} administrador={administrador} guardarSaida={guardarSaida} onVoltar={() => setRota({ pagina: "inicio" })} />}
      </>}
    </main>
    {modal && <ProjetoForm token={token} projeto={modal === "renomear" ? projeto : null} onFechar={() => setModal(null)} onSalvo={item => {
      setModal(null);
      if (rota.pagina === "projeto" && rota.projetoId === item.id) setRevisao(v => v + 1);
      else abrirProjeto(item.id);
    }} />}
  </div></ContextoNavegacaoTrabalho.Provider>;
}

function ProjetoForm({ token, projeto, onFechar, onSalvo }: { token: string; projeto: Projeto | null; onFechar: () => void; onSalvo: (projeto: Projeto) => void }) {
  const dialogo = useRef<HTMLDialogElement>(null);
  const [nome, setNome] = useState(projeto?.nome || "");
  const [versao, setVersao] = useState(projeto?.versao || 0);
  const [aviso, setAviso] = useState("");
  const [erro, setErro] = useState("");
  const [conflito, setConflito] = useState(false);
  const [salvando, setSalvando] = useState(false);
  const comando = useComando();
  useEffect(() => {
    const origem = document.activeElement;
    dialogo.current?.showModal();
    return () => { if (origem instanceof HTMLElement) origem.focus(); };
  }, []);
  async function salvar(e: React.FormEvent) {
    e.preventDefault(); if (conflito) return;
    setSalvando(true); setErro(""); setAviso("");
    try {
      const entrada = comando({ nome, versaoEsperada: versao });
      onSalvo(projeto ? await trabalhoApi.renomearProjeto(token, projeto.id, entrada) : await trabalhoApi.criarProjeto(token, entrada));
    } catch (error) { setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409 && !!projeto); }
    finally { setSalvando(false); }
  }
  return <dialog ref={dialogo} className="mt-dialog" aria-labelledby="mt-modal-title" onCancel={e => { e.preventDefault(); if (!salvando) onFechar(); }}>
    <div className="mt-dialog-head"><h2 id="mt-modal-title">{projeto ? "Renomear projeto" : "Novo projeto"}</h2><button type="button" aria-label="Fechar" onClick={onFechar} disabled={salvando}>×</button></div>
    <p>Use um nome diferente dos outros Projetos ativos da sua conta.</p>
    <form onSubmit={salvar}><label>Nome do projeto<input value={nome} onChange={e => setNome(e.target.value)} required maxLength={160} autoFocus /></label>
      {erro && <p className="mt-error" role="alert">{erro}</p>}
      {aviso && <p role="status">{aviso}</p>}
      {conflito && <button type="button" onClick={async () => { try { const atual = await trabalhoApi.projeto(token, projeto!.id); setVersao(atual.versao); setConflito(false); setErro(""); setAviso(`Versão atualizada. O nome salvo é “${atual.nome}”. Confira o nome digitado antes de salvar.`); } catch (error) { setErro(mensagem(error)); } }}>Recarregar versão mantendo o nome digitado</button>}
      <div className="mt-actions"><button type="button" className="mt-text" onClick={onFechar} disabled={salvando}>Cancelar</button><button className="mt-primary" disabled={salvando || conflito}>{salvando ? "Salvando…" : projeto ? "Salvar nome" : "Criar projeto"}</button></div>
    </form>
  </dialog>;
}

function FazendaForm({ token, projeto, municipios, rascunho, onChange, onVoltar, onAtualizar, onSalvo }: {
  token: string; projeto: Projeto; municipios: Municipio[]; rascunho: RascunhoFazenda; onChange: (valor: RascunhoFazenda) => void;
  onVoltar: () => void; onAtualizar: () => Promise<void>; onSalvo: (fazenda: FazendaTrabalho) => void;
}) {
  const [erro, setErro] = useState("");
  const [salvando, setSalvando] = useState(false);
  const [conflito, setConflito] = useState(false);
  const [aviso, setAviso] = useState("");
  const comando = useComando();
  const quantidade = Number(rascunho.quantidade);
  const soma = Number.isInteger(quantidade) && quantidade >= 0 && quantidade <= 1000 ? somarAreas(rascunho.talhoes.slice(0, quantidade).map(t => t.area)) : null;
  function quantidadeAlterada(valor: string) {
    const campos = [...rascunho.talhoes];
    const numero = Number(valor);
    if (Number.isInteger(numero) && numero >= 0 && numero <= 1000) while (campos.length < numero) campos.push({ nome: "", area: "" });
    onChange({ ...rascunho, quantidade: valor, talhoes: campos });
  }
  async function salvar(e: React.FormEvent) {
    e.preventDefault(); if (conflito) return;
    setErro(""); setAviso("");
    if (!Number.isInteger(quantidade) || quantidade < 0 || quantidade > 1000) { setErro("Informe de 0 a 1000 Talhões."); return; }
    setSalvando(true);
    try {
      const { nome, produtor, areaTotal, areaProdutiva, municipioId } = rascunho;
      onSalvo(await trabalhoApi.criarFazenda(token, projeto.id, comando({ nome, produtor, areaTotal, areaProdutiva, municipioId,
        talhoes: rascunho.talhoes.slice(0, quantidade), versaoEsperada: projeto.versao })));
    } catch (error) { setErro(mensagem(error)); setConflito(error instanceof ErroTrabalho && error.status === 409); }
    finally { setSalvando(false); }
  }
  return <div className="mt-form-layout"><form onSubmit={salvar}>
    <fieldset disabled={salvando} className="mt-form-panel"><legend>Dados da Fazenda</legend><div className="mt-form-grid">
      <label>Nome da Fazenda<input value={rascunho.nome} onChange={e => onChange({ ...rascunho, nome: e.target.value })} maxLength={160} required /></label>
      <label>Produtor (opcional)<input value={rascunho.produtor} onChange={e => onChange({ ...rascunho, produtor: e.target.value })} maxLength={160} /></label>
      <label>Área total (ha)<InputNumerico min="0.000001" step="0.000001" value={rascunho.areaTotal} onChange={e => onChange({ ...rascunho, areaTotal: e.target.value })} required /></label>
      <label>Área produtiva (ha)<InputNumerico min="0.000001" step="0.000001" value={rascunho.areaProdutiva} onChange={e => onChange({ ...rascunho, areaProdutiva: e.target.value })} required /></label>
      <SeletorMunicipio municipios={municipios} escolha={rascunho} onChange={escolha => onChange({ ...rascunho, ...escolha })} />
    </div></fieldset>
    <fieldset disabled={salvando} className="mt-form-panel"><legend>Talhões</legend><p>Informe a quantidade e preencha nome e área de cada Talhão. Use 0 para cadastrar sem Talhões.</p>
      <label className="mt-count">Número de Talhões<input type="number" min="0" max="1000" step="1" value={rascunho.quantidade} onChange={e => quantidadeAlterada(e.target.value)} required /></label>
      {Number.isInteger(quantidade) && quantidade >= 0 && quantidade <= 1000 && rascunho.talhoes.slice(0, quantidade).map((item, indice) => <div className="mt-plot-fields" key={indice}>
        <label>Nome do Talhão {indice + 1}<input value={item.nome} maxLength={160} required onChange={e => onChange({ ...rascunho, talhoes: rascunho.talhoes.map((t, i) => i === indice ? { ...t, nome: e.target.value } : t) })} /></label>
        <label>Área do Talhão {indice + 1} (ha)<InputNumerico min="0.000001" step="0.000001" value={item.area} required onChange={e => onChange({ ...rascunho, talhoes: rascunho.talhoes.map((t, i) => i === indice ? { ...t, area: e.target.value } : t) })} /></label>
      </div>)}
      <p role="status">Soma das áreas dos Talhões: <strong>{soma === null ? "preencha as áreas para conferir" : `${area(soma)} ha`}</strong>{rascunho.areaProdutiva && ` · Área produtiva da Fazenda: ${area(rascunho.areaProdutiva)} ha`}</p>
    </fieldset>
    {erro && <p className="mt-error" role="alert">{erro}</p>}
    {aviso && <p role="status">{aviso}</p>}
    {conflito && <button type="button" onClick={async () => { try { await onAtualizar(); setConflito(false); setErro(""); setAviso("Projeto atualizado. Confira os campos antes de cadastrar a Fazenda."); } catch (error) { setErro(mensagem(error)); } }}>Recarregar versão preservando os campos</button>}
    <div className="mt-form-footer"><button type="button" className="mt-text" onClick={onVoltar} disabled={salvando}>Voltar ao Projeto</button><button className="mt-primary" disabled={salvando || conflito}>{salvando ? "Cadastrando…" : "Cadastrar Fazenda"}</button></div>
  </form><aside className="mt-form-context"><h2>{projeto.nome}</h2><p>A soma das áreas dos Talhões não pode ultrapassar a área produtiva da Fazenda.</p><small>Para retomar, volte a Meus projetos nesta aba. Recarregar a página, fechar a aba ou sair da conta apaga os campos ainda não cadastrados.</small></aside></div>;
}

import { InputNumerico } from "./CampoDecimal";
import { useState } from "react";
import { ErroTrabalho, trabalhoApi, type FazendaTrabalho, type Municipio } from "./trabalhoApi";
import { SeletorMunicipio, type EscolhaMunicipio } from "./SeletorMunicipio";
import { useComando } from "./useComando";

export function EdicaoFazenda({ token, fazenda, onSalvo }: { token: string; fazenda: FazendaTrabalho; onSalvo: () => void }) {
  const [aberto, setAberto] = useState(false), [ocupado, setOcupado] = useState(false);
  const [atual, setAtual] = useState(fazenda), [conflito, setConflito] = useState(false), [erro, setErro] = useState("");
  const [aviso, setAviso] = useState("");
  const [municipios, setMunicipios] = useState<Municipio[]>([]);
  const [dados, setDados] = useState({ nome: fazenda.nome, produtor: fazenda.produtor ?? "", areaTotal: fazenda.areaTotal, areaProdutiva: fazenda.areaProdutiva });
  const [escolha, setEscolha] = useState<EscolhaMunicipio>({ municipioId: fazenda.municipio?.id ?? "", uf: fazenda.municipio?.uf ?? "", buscaMunicipio: "" });
  const comando = useComando();
  async function abrir() {
    setOcupado(true); setErro(""); setAviso("");
    try { setMunicipios(await trabalhoApi.municipios(token)); setAberto(true); }
    catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível carregar os Municípios. Tente novamente."); }
    finally { setOcupado(false); }
  }
  async function salvar(e: React.FormEvent) {
    e.preventDefault(); if (conflito) return;
    setOcupado(true); setErro(""); setAviso("");
    try {
      await trabalhoApi.editarFazenda(token, atual.id, comando({ ...dados, municipioId: escolha.municipioId || undefined, versaoEsperada: atual.versao }));
      setAberto(false); onSalvo();
    } catch (e) { setErro(e instanceof Error ? e.message : "Não recebemos a confirmação. Tente novamente."); setConflito(e instanceof ErroTrabalho && e.status === 409); }
    finally { setOcupado(false); }
  }
  return <section aria-label="Edição da Fazenda">
    {!aberto ? <button disabled={ocupado} onClick={() => void abrir()}>{ocupado ? "Carregando cadastro…" : "Editar Fazenda"}</button> : <form className="mt-form-panel" onSubmit={salvar}>
      <h2>Editar Fazenda</h2><p>Os Inventários já criados mantêm os dados da Fazenda usados em cada Revisão.</p>
      <fieldset disabled={ocupado} className="mt-plain-fields"><div className="mt-form-grid">
        <label>Nome da Fazenda<input required maxLength={160} value={dados.nome} onChange={e => setDados({ ...dados, nome: e.target.value })} /></label>
        <label>Produtor (opcional)<input maxLength={160} value={dados.produtor} onChange={e => setDados({ ...dados, produtor: e.target.value })} /></label>
        <label>Área total (ha)<InputNumerico required min="0.000001" step="0.000001" value={dados.areaTotal} onChange={e => setDados({ ...dados, areaTotal: e.target.value })} /></label>
        <label>Área produtiva (ha)<InputNumerico required min="0.000001" step="0.000001" value={dados.areaProdutiva} onChange={e => setDados({ ...dados, areaProdutiva: e.target.value })} /></label>
        <SeletorMunicipio municipios={municipios} escolha={escolha} onChange={setEscolha} />
      </div></fieldset>
      {conflito && <button type="button" disabled={ocupado} onClick={async () => {
        setOcupado(true);
        try { setAtual(await trabalhoApi.fazenda(token, atual.id)); setConflito(false); setErro(""); setAviso("Cadastro recarregado. Mantivemos os campos digitados. Confira os dados antes de salvar."); }
        catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível recarregar o cadastro."); }
        finally { setOcupado(false); }
      }}>Recarregar Fazenda mantendo os campos</button>}
      {aviso && <p role="status">{aviso}</p>}
      <div className="mt-actions"><button type="button" disabled={ocupado} onClick={() => {
        setDados({ nome: atual.nome, produtor: atual.produtor ?? "", areaTotal: atual.areaTotal, areaProdutiva: atual.areaProdutiva });
        setEscolha({ municipioId: atual.municipio?.id ?? "", uf: atual.municipio?.uf ?? "", buscaMunicipio: "" });
        setConflito(false); setErro(""); setAberto(false);
      }}>Cancelar edição</button><button className="mt-primary" disabled={ocupado || conflito}>{ocupado ? "Salvando…" : "Salvar Fazenda"}</button></div>
    </form>}
    {erro && <p className="mt-error" role="alert">{erro}</p>}
  </section>;
}

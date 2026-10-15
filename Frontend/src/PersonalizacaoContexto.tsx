import { useEffect, useState } from "react";
import { ErroTrabalho, trabalhoApi, type Inventario, type Solo } from "./trabalhoApi";
import { revisoesApi } from "./revisoesApi";
import { useComando } from "./useComando";
import { SoloNitrogenioFatores, PrecipitacaoFatores } from "./SoloNitrogenioFatores";
import { modoPh, PhPersonalizado, resolverPh } from "./PhFatores";

export function PersonalizacaoContexto({ token, revisao, somenteLeitura, onSalvo }: { token: string; revisao: Inventario["revisao"]; somenteLeitura: boolean; onSalvo: (revisao: Inventario["revisao"]) => void }) {
  const [solo, setSolo] = useState<Solo>(revisao.contexto.solo ?? {});
  const [chuva, setChuva] = useState(revisao.contexto);
  const [talhoes, setTalhoes] = useState<Record<string, Solo>>({});
  const [salvando, setSalvando] = useState(false), [erro, setErro] = useState(""), [conflito, setConflito] = useState(false), [salvo, setSalvo] = useState(false);
  const comando = useComando();
  useEffect(() => { setSolo(revisao.contexto.solo ?? {}); setChuva(revisao.contexto); setTalhoes(Object.fromEntries(revisao.contexto.talhoes.map(t => [t.id, t.solo ?? {}]))); }, [revisao.id, revisao.versao]);
  const dadosPh = (valor: Solo): Solo => ({ ...valor, ph: valor.ph ?? "", ...(valor.fonte !== undefined ? { fonte: valor.fonte } : {}), personalizacao: modoPh(valor) });
  async function executar(migrar = false) {
    setSalvando(true); setErro(""); setSalvo(false);
    try {
      const nova = migrar ? await trabalhoApi.migrarPersonalizacaoContexto(token, revisao.id, comando({ versaoEsperada: revisao.versao }))
        : await trabalhoApi.personalizarContexto(token, revisao.id, comando({ schemaVersao: 2, versaoEsperada: revisao.versao, precipitacao: chuva.precipitacao, personalizacaoPrecipitacao: chuva.personalizacaoPrecipitacao, precipitacaoNecessaria: chuva.precipitacaoNecessaria, solo: dadosPh(solo),
          solosTalhoes: revisao.contexto.talhoes.map(t => ({ talhaoId: t.id, solo: dadosPh(talhoes[t.id] ?? t.solo ?? {}) })) }));
      setConflito(false); setSalvo(true); onSalvo(nova);
    } catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível salvar os ajustes."); setConflito(e instanceof ErroTrabalho && e.status === 409); }
    finally { setSalvando(false); }
  }
  if (((revisao.schemaVersao ?? 1) < 2 || !revisao.contexto.personalizacaoPrecipitacao || !revisao.contexto.solo?.personalizacaoNitrogenio) && !somenteLeitura) return <section><p>Atualize os ajustes deste contexto para editar os fatores preservando o histórico.</p><button disabled={salvando} onClick={() => void executar(true)}>Atualizar ajustes do contexto</button>{erro && <p role="alert">{erro}</p>}</section>;
  return <section aria-label="Personalização do contexto"><fieldset disabled={salvando || conflito}>
    <PhPersonalizado nome="pH do solo" escopo="da Revisão" solo={solo} alterar={v => { setSolo(v); setSalvo(false); }} somenteLeitura={somenteLeitura}
      referencia={resolverPh({ ...revisao.contexto, solo: null })} />
    <PrecipitacaoFatores contexto={chuva} alterar={v => {setChuva(v);setSalvo(false);}} somenteLeitura={somenteLeitura} />
    <SoloNitrogenioFatores contexto={revisao.contexto} solo={solo} alterar={v => {setSolo(v);setSalvo(false);}} somenteLeitura={somenteLeitura} />
    {revisao.contexto.talhoes.map(t => <div key={t.id} data-talhao-id={t.id}><h3>{t.nome}</h3><PhPersonalizado nome={`pH do solo em ${t.nome}`} escopo={`do Talhão ${t.nome}`} solo={talhoes[t.id] ?? t.solo} alterar={v => { setTalhoes(atuais => ({ ...atuais, [t.id]: v })); setSalvo(false); }} somenteLeitura={somenteLeitura} referencia={resolverPh({ ...revisao.contexto, solo })} /><SoloNitrogenioFatores contexto={{...revisao.contexto,solo}} solo={talhoes[t.id]??t.solo} nome={`do Talhão ${t.nome}`} talhao alterar={v=>{setTalhoes(atuais=>({...atuais,[t.id]:v}));setSalvo(false);}} somenteLeitura={somenteLeitura}/></div>)}
    {!somenteLeitura && <div className="mt-actions mt-content-actions"><button className="mt-primary" type="button" onClick={() => void executar()}>Salvar fatores personalizados</button></div>}
  </fieldset>{salvando && <p role="status">Salvando fatores…</p>}{salvo && <p role="status">Fatores personalizados salvos</p>}
    {erro && <p role="alert" className="mt-error">{erro}</p>}{conflito && <button onClick={async () => { try { onSalvo(await revisoesApi.obter(token, revisao.id)); setConflito(false); setErro(""); } catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível recarregar."); } }}>Recarregar ajustes do contexto</button>}
  </section>;
}

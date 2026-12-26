import { useEffect, useState } from "react";
import { ErroTrabalho, trabalhoApi, type Inventario, type Solo } from "./trabalhoApi";
import { revisoesApi } from "./revisoesApi";
import { useComando } from "./useComando";
import { modoPh } from "./PhFatores";
import { FatoresContexto } from "./FatoresContexto";

export function PersonalizacaoContexto({ token, revisao, somenteLeitura, onSalvo }: { token: string; revisao: Inventario["revisao"]; somenteLeitura: boolean; onSalvo: (revisao: Inventario["revisao"]) => void }) {
  const [solo, setSolo] = useState<Solo>(revisao.contexto.solo ?? {});
  const [chuva, setChuva] = useState(revisao.contexto);
  const [talhoes, setTalhoes] = useState<Record<string, Solo>>({});
  const [salvando, setSalvando] = useState(false), [erro, setErro] = useState(""), [conflito, setConflito] = useState(false), [salvo, setSalvo] = useState<{ id: string; versao: number; mensagem: string }>();
  const comando = useComando();
  useEffect(() => { setSolo(revisao.contexto.solo ?? {}); setChuva(revisao.contexto); setTalhoes(Object.fromEntries(revisao.contexto.talhoes.map(t => [t.id, t.solo ?? {}]))); }, [revisao.id, revisao.versao]);
  const dadosPh = (valor: Solo): Solo => ({ ...valor, ph: valor.ph ?? "", ...(valor.fonte !== undefined ? { fonte: valor.fonte } : {}), personalizacao: modoPh(valor) });
  async function executar(migrar = false) {
    setSalvando(true); setErro(""); setSalvo(undefined);
    try {
      const nova = migrar ? await trabalhoApi.migrarPersonalizacaoContexto(token, revisao.id, comando({ versaoEsperada: revisao.versao }))
        : await trabalhoApi.personalizarContexto(token, revisao.id, comando({ schemaVersao: 2, versaoEsperada: revisao.versao, precipitacao: chuva.precipitacao, personalizacaoPrecipitacao: chuva.personalizacaoPrecipitacao, precipitacaoNecessaria: chuva.precipitacaoNecessaria, solo: dadosPh(solo),
          solosTalhoes: revisao.contexto.talhoes.map(t => ({ talhaoId: t.id, solo: dadosPh(talhoes[t.id] ?? t.solo ?? {}) })) }));
      setConflito(false);
      setSalvo({ id: nova.id, versao: nova.versao, mensagem: migrar ? "Ajustes do contexto atualizados" : "Fatores personalizados salvos" });
      onSalvo(nova);
    } catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível salvar os ajustes."); setConflito(e instanceof ErroTrabalho && e.status === 409); }
    finally { setSalvando(false); }
  }
  if (((revisao.schemaVersao ?? 1) < 2 || !revisao.contexto.personalizacaoPrecipitacao || !revisao.contexto.solo?.personalizacaoNitrogenio) && !somenteLeitura) return <section><p>Este contexto usa uma versão anterior do formulário. Atualize-o para editar os fatores sem perder o histórico.</p><button disabled={salvando} onClick={() => void executar(true)}>Atualizar ajustes do contexto</button>{erro && <p role="alert">{erro}</p>}</section>;
  return <section aria-label="Personalização do contexto"><fieldset disabled={salvando || conflito}>
    <FatoresContexto contexto={chuva} solo={solo} alterarSolo={v => { setSolo(v); setSalvo(undefined); }} alterarChuva={v => { setChuva(v); setSalvo(undefined); }} somenteLeitura={somenteLeitura}
      talhoes={revisao.contexto.talhoes.map(t => ({ ...t, solo: talhoes[t.id] ?? t.solo }))} alterarTalhao={(id, valor) => { setTalhoes(atuais => ({ ...atuais, [id]: valor })); setSalvo(undefined); }} />
    {!somenteLeitura && <div className="mt-actions mt-content-actions"><button className="mt-primary" type="button" onClick={() => void executar()}>Salvar fatores personalizados</button></div>}
  </fieldset>{salvando && <p role="status">Salvando fatores…</p>}{salvo?.id === revisao.id && salvo.versao === revisao.versao && <p role="status">{salvo.mensagem}</p>}
    {erro && <p role="alert" className="mt-error">{erro}</p>}{conflito && <><p>Ao recarregar, os ajustes salvos substituirão as alterações locais.</p><button onClick={async () => { try { onSalvo(await revisoesApi.obter(token, revisao.id)); setConflito(false); setErro(""); } catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível recarregar."); } }}>Recarregar ajustes do contexto</button></>}
  </section>;
}

import { useId, useState } from "react";
import { AjudaContextual } from "./AjudaContextual";
import { Dialogo } from "./Organizacao";
import { trabalhoApi, type ComparacaoContexto, type Inventario, type Clima, ErroTrabalho } from "./trabalhoApi";
import { useComando } from "./useComando";

const nomes: Record<string, string> = { fazenda: "Fazenda", nome: "Nome", produtor: "Produtor", areaTotal: "Área total (ha)", areaProdutiva: "Área produtiva (ha)",
  regiao: "Região", talhoes: "Talhões", fatoresRegionais: "Fatores regionais", versaoRegional: "Referência regional", catalogos: "Catálogos", culturas: "Culturas",
  fertilizantes: "Fertilizantes", dados: "Dados", versao: "Versão", fonte: "Fonte", referenciaResiduos: "Referência de resíduos", solo: "Solo", ph: "pH", precipitacao: "Precipitação", condicaoClimatica: "Condição climática", origemClima: "Origem do clima" };
function valor(dado: unknown): string {
  if (dado == null) return "Não informado";
  if (Array.isArray(dado)) return dado.map(valor).join("; ");
  if (typeof dado === "object") return Object.entries(dado).filter(([chave]) => !["id", "fazendaId", "projetoId"].includes(chave))
    .map(([chave, item]) => `${nomes[chave] || chave}: ${valor(item)}`).join(" · ");
  return String(dado);
}
export function AtualizacaoContexto({ token, revisaoId, climaAtual, antesDeAbrir, onAdotado }: {
  token: string; revisaoId: string; climaAtual: Clima | null; antesDeAbrir: () => Promise<boolean>; onAdotado: (revisao: Inventario["revisao"]) => void;
}) {
  const [aberto, setAberto] = useState(false), [ocupado, setOcupado] = useState(false), [erro, setErro] = useState("");
  const [comparacao, setComparacao] = useState<ComparacaoContexto | null>(null), [conflito, setConflito] = useState(false);
  const [clima, setClima] = useState<Clima | "">(climaAtual || "");
  const climaId = useId();
  const comando = useComando();
  async function comparar() {
    setOcupado(true); setErro(""); setComparacao(null);
    try { setComparacao(await trabalhoApi.compararContexto(token, revisaoId, clima || undefined)); setConflito(false); }
    catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível comparar os dados atuais com os desta Revisão. Confira sua conexão e tente novamente."); }
    finally { setOcupado(false); }
  }
  async function adotar() {
    if (!comparacao || conflito) return;
    setOcupado(true); setErro("");
    try {
      const revisao = await trabalhoApi.adotarContexto(token, revisaoId, comando({ versaoEsperada: comparacao.versaoEsperada, comparacao: comparacao.comparacao, condicaoClimatica: clima || undefined }));
      onAdotado(revisao); setAberto(false);
    } catch (e) { setErro(e instanceof Error ? e.message : "Não recebemos a confirmação. Mantenha esta tela aberta e tente novamente para conferir o resultado da mesma tentativa."); setConflito(e instanceof ErroTrabalho && e.status === 409); }
    finally { setOcupado(false); }
  }
  return <>
    <div className="mt-select-field"><div className="mt-factor-heading"><label id={climaId} htmlFor={`${climaId}-select`}>Condição climática da Revisão</label><AjudaContextual sobre="Condição climática da Revisão">É a categoria de clima das aplicações, usada para selecionar os fatores de emissão de amônia dos fertilizantes minerais: frio, temperado ou quente. Escolha a condição correspondente aos dados avaliados. A ecozona descreve o contexto ecológico e não preenche esse campo automaticamente.</AjudaContextual></div><select id={`${climaId}-select`} aria-labelledby={climaId} data-requisito-campo="condicaoClimatica" disabled={aberto} value={clima} onChange={e => { setClima(e.target.value as Clima | ""); setComparacao(null); }}>
      <option value="">Manter condição preservada</option><option value="COOL">Frio (Cool)</option><option value="TEMPERATE">Temperado (Temperate)</option><option value="WARM">Quente (Warm)</option>
    </select></div>
    <p>A seleção será adotada após comparar e confirmar a atualização.</p>
    <button onClick={async () => { if (await antesDeAbrir()) { setAberto(true); void comparar(); } }}>Comparar contexto</button>
    {aberto && <Dialogo titulo="Atualizar contexto da Revisão" ocupado={ocupado} onFechar={() => setAberto(false)}>
      <p>Confira os cadastros e as referências disponíveis. A confirmação preserva o histórico e retira da prévia apenas os resultados afetados.</p>
      {ocupado && <p role="status">Consultando…</p>}
      {erro && <p role="alert" className="mt-error">{erro}</p>}
      {comparacao && (comparacao.diferencas.length ? <>
        <div className="mt-context-diff">{comparacao.diferencas.map(d => <section key={d.campo}>
          <h3>{d.campo.split(".").map(p => nomes[p] || p).join(" · ")}</h3>
          <dl><div><dt>Preservado na Revisão</dt><dd>{valor(d.anterior)}</dd></div><div><dt>Disponível para adoção</dt><dd>{valor(d.proposto)}</dd></div></dl>
        </section>)}</div>
        {!!comparacao.ciclosReabertura.length && <p>{comparacao.ciclosReabertura.length} Ciclo(s) serão reabertos porque seus dados deixam de atender ao novo contexto. Confira as pendências após a atualização.</p>}
      </> : <p>O contexto já está atualizado. Nenhum dado foi alterado.</p>)}
      <div className="mt-actions">
        {!!comparacao?.diferencas.length && <button className="mt-primary" disabled={ocupado || conflito} onClick={() => void adotar()}>Confirmar atualização</button>}
        <button disabled={ocupado} onClick={() => void comparar()}>Comparar novamente</button>
      </div>
    </Dialogo>}
  </>;
}

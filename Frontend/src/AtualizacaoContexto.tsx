import { useState } from "react";
import { Dialogo } from "./Organizacao";
import { trabalhoApi, type ComparacaoContexto, type Inventario, type Clima, ErroTrabalho } from "./trabalhoApi";
import { useComando } from "./useComando";

const nomes: Record<string, string> = { fazenda: "Fazenda", nome: "Nome", produtor: "Produtor", areaTotal: "Área total (ha)", areaProdutiva: "Área produtiva (ha)",
  municipio: "Município", municipioId: "Código IBGE do Município", uf: "UF", estado: "Estado", codigoUf: "Código IBGE da UF", mesorregiao: "Mesorregião", codigoMesorregiao: "Código IBGE da mesorregião", microrregiao: "Microrregião", codigoMicrorregiao: "Código IBGE da microrregião", observacao: "Observação", regiaoId: "Referência regional", versaoCatalogo: "Versão do catálogo",
  regiao: "Referência regional", talhoes: "Talhões", fatoresRegionais: "Fatores regionais", versaoRegional: "Versão regional", catalogos: "Catálogos", culturas: "Culturas",
  fertilizantes: "Fertilizantes", dados: "Dados", versao: "Versão", fonte: "Fonte", referenciaResiduos: "Referência de resíduos", solo: "Solo", ph: "pH", precipitacao: "Precipitação", condicaoClimatica: "Condição climática", origemClima: "Origem do clima",
  nivel: "Nível regional", nomeCanonico: "Nome oficial", area: "Área (ha)", codigo: "Código", status: "Situação", unidade: "Unidade", valor: "Valor",
  origemFatores: "Origem dos fatores", perfil_fcr: "Perfil de resíduos da cultura", parametrosFcr: "Parâmetros dos resíduos",
  fracaoMateriaSeca: "Fração de matéria seca", nitrogenioAcimaSolo: "N acima do solo", nitrogenioAbaixoSolo: "N abaixo do solo",
  razaoResiduoAcimaSolo: "Razão de resíduos acima do solo", razaoBiomassaAbaixoSolo: "Razão de biomassa abaixo do solo",
  fracaoNitrogenio: "Fração de N", fracaoP2o5: "Fração de P₂O₅", fracaoK2o: "Fração de K₂O",
  personalizacao: "Personalização", personalizacaoNitrogenio: "Personalização do solo", personalizacaoPrecipitacao: "Personalização da chuva",
  ativo: "Ativo", campos: "Campos", camposConvertidos: "Campos convertidos", dadosNecessarios: "Dados necessários",
  phNecessario: "pH necessário", precipitacaoNecessaria: "Precipitação necessária", teorArgilaPercentual: "Teor de argila", carbonoOrganicoSolo: "Carbono orgânico do solo",
  name: "Nome", areaHa: "Área (ha)", predominantEcozone: "Ecozona predominante", carbonContentUpper30cm: "Carbono nos primeiros 30 cm",
  soilPh: "pH do solo", corg: "Carbono orgânico do solo (t C/ha)", clayContent: "Teor de argila (%)", precipitationFactor: "Precipitação (mm/ano)",
  cropFactor: "Fator de cultura", tillageFactor: "Fator de preparo do solo", slopeFactor: "Fator de declividade",
  erodibilityFactor: "Erodibilidade", erosivityFactor: "Erosividade", agriculturalSoilFactor: "Fração de solo agrícola",
  naturalVegetationFactor: "Fração de vegetação natural", waterFactor: "Fração de água" };
const opcoes: Record<string, Record<string, string>> = {
  condicaoClimatica: { WARM: "Quente", COOL: "Frio", TEMPERATE: "Temperado" },
  origemClima: { PADRAO_QUENTE: "Padrão quente", MANUAL: "Informado manualmente" },
  campos: nomes, camposConvertidos: nomes,
};
function valor(dado: unknown, caminho: string): string {
  const campo = caminho.split(".").pop()!;
  if (dado == null || dado === "") return "Não informado";
  if (typeof dado === "boolean") return dado ? "Sim" : "Não";
  if (Array.isArray(dado)) return dado.length ? dado.map(item => valor(item, campo)).join(" · ") : "Nenhum";
  if (typeof dado === "number" || (typeof dado === "string" && /^-?\d+\.\d+$/.test(dado) && (caminho.startsWith("fatoresRegionais.") || ["area", "areaTotal", "areaProdutiva", "valor", "ph", "phNecessario", "fracaoMateriaSeca", "fracaoNitrogenio", "fracaoP2o5", "fracaoK2o"].includes(campo))))
    return String(dado).replace(".", ",");
  if (typeof dado === "object") return Object.entries(dado).filter(([chave]) => !["id", "fazendaId", "projetoId"].includes(chave))
    .map(([chave, item]) => `${nomes[chave] || chave}: ${valor(item, chave)}`).join(" · ");
  return opcoes[campo]?.[String(dado)] ?? String(dado);
}
export function AtualizacaoContexto({ token, revisaoId, antesDeAbrir, onAdotado }: {
  token: string; revisaoId: string; antesDeAbrir: () => Promise<boolean>; onAdotado: (revisao: Inventario["revisao"]) => void;
}) {
  const [aberto, setAberto] = useState(false), [ocupado, setOcupado] = useState(false), [erro, setErro] = useState("");
  const [comparacao, setComparacao] = useState<ComparacaoContexto | null>(null), [conflito, setConflito] = useState(false);
  const clima: Clima = "WARM";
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
    <button onClick={async () => { if (await antesDeAbrir()) { setAberto(true); void comparar(); } }}>Comparar contexto</button>
    {aberto && <Dialogo titulo="Atualizar contexto da Revisão" ocupado={ocupado} onFechar={() => setAberto(false)}>
      {!!comparacao?.diferencas.length && <p>Confira as alterações antes de confirmar. O sistema preserva o histórico e os ajustes personalizados. Os cálculos são atualizados automaticamente quando os dados necessários estão disponíveis.</p>}
      {ocupado && <p role="status">{comparacao ? "Atualizando o contexto…" : "Comparando os dados…"}</p>}
      {erro && <p role="alert" className="mt-error">{erro}</p>}
      {comparacao && (comparacao.diferencas.length ? <>
        <div className="mt-context-diff">{comparacao.diferencas.map(d => <section key={d.campo}>
          <h3>{d.campo.split(".").map(p => nomes[p] || p).join(" · ")}</h3>
          <dl><div><dt>Na Revisão</dt><dd>{valor(d.anterior, d.campo)}</dd></div><div><dt>Após a atualização</dt><dd>{valor(d.proposto, d.campo)}</dd></div></dl>
        </section>)}</div>
        {!!comparacao.ciclosReabertura.length && <p>Com o novo contexto, {comparacao.ciclosReabertura.length === 1 ? "1 Ciclo voltará" : `${comparacao.ciclosReabertura.length} Ciclos voltarão`} à situação “Em preenchimento”. Confira as pendências em Ciclos produtivos.</p>}
      </> : <p>O contexto já está atualizado. Nenhum dado foi alterado.</p>)}
      <div className="mt-actions">
        {!!comparacao?.diferencas.length && <button className="mt-primary" disabled={ocupado || conflito} onClick={() => void adotar()}>Confirmar atualização</button>}
        <button disabled={ocupado} onClick={() => void comparar()}>Comparar novamente</button>
      </div>
    </Dialogo>}
  </>;
}

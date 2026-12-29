import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { useContext, useEffect, useState } from "react";
import { ContextoEditorParametros, EditorParametros, valorParametro } from "./EditorParametros";
import { Dialogo } from "./Organizacao";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";
import type { Inventario } from "./trabalhoApi";
import type { DocumentoAgricola, ErosaoAgricola, ErosaoDados, Medida, ModoFonte } from "./ciclosApi";
type CampoErosao = Exclude<keyof ErosaoDados, "origens" | "fatoresRegionaisConfirmados" | "personalizacao" | "camposNecessarios" | "dadosNecessarios">;
type DefinicaoCampo = { campo: CampoErosao; rotulo: string; unidade: string; grupo: "solo" | "fatores" | "fosforo" | "metais"; ajuda: string };

const definicoes: DefinicaoCampo[] = [
  { campo: "soloErodidoMedidoKgHaAno", rotulo: "Solo erodido medido", unidade: "kg solo/ha/ano", grupo: "solo", ajuda: "É a perda anual de solo obtida por medição, em kg de solo por hectare por ano. Uma medição ativa substitui a estimativa por chuva, relevo, solo e manejo. Informe a medição correspondente à área avaliada." },
  { campo: "kErodibilidade", rotulo: "K de erodibilidade", unidade: "t h/MJ/mm", grupo: "fatores", ajuda: "Representa a facilidade com que o solo se desprende e é transportado pela chuva. O fator K depende das características do solo. Use uma referência técnica da área na unidade indicada; ele não representa a quantidade de solo já perdida." },
  { campo: "lsDeclividade", rotulo: "LS da declividade", unidade: "fracao", grupo: "fatores", ajuda: "Representa o efeito combinado do comprimento e da inclinação da encosta sobre a erosão. Informe o fator LS adimensional da área, não o ângulo nem a porcentagem de declividade do terreno." },
  { campo: "c1FatorCultura", rotulo: "Fator de cultura C1", unidade: "fracao", grupo: "fatores", ajuda: "Representa como a cultura e sua cobertura do solo influenciam a perda por erosão. Use o fator adimensional correspondente à cultura avaliada. Ele é um multiplicador da estimativa, não uma porcentagem da área cultivada." },
  { campo: "c2FatorPreparoSolo", rotulo: "Fator de preparo do solo C2", unidade: "fracao", grupo: "fatores", ajuda: "Representa a influência do preparo e manejo do solo na erosão, como o sistema de cultivo adotado. Informe o fator adimensional da prática usada; ele modifica a estimativa de perda de solo." },
  { campo: "fatorPraticaConservacionista", rotulo: "Fator de prática conservacionista", unidade: "fracao", grupo: "fatores", ajuda: "Representa o efeito de práticas de conservação sobre a perda de solo. É um multiplicador da estimativa: mantendo os demais fatores, um valor de 0,5 reduz a perda estimada à metade. Use uma referência técnica da prática presente na área." },
  { campo: "rErosividade", rotulo: "R de erosividade", unidade: "MJ mm/ha/h/ano", grupo: "fatores", ajuda: "Representa a capacidade da chuva de causar erosão ao longo do ano, considerando sua energia e intensidade. Informe o fator R na unidade indicada. Ele é diferente da precipitação anual em milímetros." },
  { campo: "teorFosforoTopsoilKgPKgSolo", rotulo: "Teor de fósforo no topsoil", unidade: "kg P/kg solo", grupo: "fosforo", ajuda: "É a concentração de fósforo na camada superficial do solo, chamada topsoil. Informe kg de fósforo por kg de solo. O cálculo combina esse teor com a perda de solo para estimar o fósforo transportado pela erosão até a água." },
  { campo: "fatorEnriquecimentoFosforo", rotulo: "Fator de enriquecimento de fósforo", unidade: "fracao", grupo: "fosforo", ajuda: "Relaciona a concentração de fósforo no sedimento erodido à concentração no solo de origem. Um fator 1 mantém o mesmo teor. Com fator 1,86, o teor no sedimento é 86% maior que no solo de origem. É uma razão adimensional, não uma porcentagem." },
  { campo: "fracaoSoloErodidoChegaRio", rotulo: "Fração do solo erodido que chega ao rio", unidade: "fracao", grupo: "fosforo", ajuda: "É a parte do solo perdido por erosão que alcança o rio, usada para estimar o transporte de fósforo. Informe de 0 a 1: 0,2 equivale a 20%, zero indica que nada chega ao rio e 1 indica que todo o solo erodido chega." },
  { campo: "fatorAcumulacaoMetais", rotulo: "Fator de acumulação de metais", unidade: "fracao", grupo: "metais", ajuda: "Relaciona o teor de metais no sedimento erodido ao teor no solo de origem. O fator ajusta a concentração usada no transporte de metais pela erosão. Um valor 1 mantém o mesmo teor; valores acima de 1 indicam enriquecimento. É uma razão, não uma porcentagem." },
  { campo: "fatorErosaoMetais", rotulo: "Fator de erosão até a água", unidade: "fracao", grupo: "metais", ajuda: "É a proporção do material erodido com metais que alcança a água. Informe de 0 a 1: 0,2 corresponde a 20%. O cálculo usa esse fator para estimar a parcela dos metais transportada do solo até a água." },
];

const nomesGrupo: Record<DefinicaoCampo["grupo"], string> = {
  solo: "Solo erodido",
  fatores: "Fatores de erosão",
  fosforo: "Fósforo para água superficial",
  metais: "Fatores compartilhados com metais pesados",
};

const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });
const textoUnidade = (unidade: string) => unidade === "fracao" ? "fração" : unidade;
const referencias: Partial<Record<CampoErosao, { regional?: string; padrao?: string }>> = {
  kErodibilidade: { regional: "erodibilityFactor" }, lsDeclividade: { regional: "slopeFactor" },
  c1FatorCultura: { regional: "cropFactor" }, c2FatorPreparoSolo: { regional: "tillageFactor" },
  rErosividade: { regional: "erosivityFactor" }, fatorPraticaConservacionista: { padrao: "0.5" },
  teorFosforoTopsoilKgPKgSolo: { padrao: "0.00055" }, fatorEnriquecimentoFosforo: { padrao: "1.86" },
  fracaoSoloErodidoChegaRio: { padrao: "0.2" }, fatorAcumulacaoMetais: { padrao: "1.86" }, fatorErosaoMetais: { padrao: "0.2" },
};
const fracionario = (campo: CampoErosao) => ["teorFosforoTopsoilKgPKgSolo", "fracaoSoloErodidoChegaRio", "fatorErosaoMetais"].includes(campo);
function modoErosao(dados?: ErosaoDados | null) {
  const campos = definicoes.filter(d => dados?.[d.campo] !== undefined).map(d => d.campo);
  return dados?.personalizacao ?? { ativo: campos.length > 0, campos, camposConvertidos: definicoes.map(d => d.campo) };
}
function selecionado(dados: ErosaoDados | null | undefined, campo: CampoErosao) {
  const modo = modoErosao(dados);
  return modo.camposConvertidos && !modo.camposConvertidos.includes(campo) ? dados?.[campo] !== undefined : modo.ativo && modo.campos.includes(campo);
}
function referencia(inventario: Inventario, campo: CampoErosao) {
  const ref = referencias[campo]; return ref?.regional ? inventario.revisao.contexto.fatoresRegionais[ref.regional] : ref?.padrao;
}
function referenciaInvalida(inventario: Inventario, campo: CampoErosao) {
  return !!referencias[campo] && !!erroDecimal(referencia(inventario, campo) ?? "", { pendente: true, escala: 18, maximo: fracionario(campo) ? 1 : undefined });
}
function necessariosGuardados(dados: ErosaoDados | null | undefined): Record<string, Medida> {
  return dados?.dadosNecessarios ?? Object.fromEntries((dados?.camposNecessarios ?? []).flatMap(campo => {
    const nome = campo as CampoErosao, guardado = dados?.[nome];
    return referencias[nome]?.regional && guardado ? [[nome, guardado]] : [];
  }));
}
function efetivo(dados: ErosaoDados | null | undefined, campo: CampoErosao, inventario: Inventario) {
  const guardado = necessariosGuardados(dados)[campo], necessario = referenciaInvalida(inventario, campo) && guardado;
  const ajuste = selecionado(dados, campo), medida = ajuste ? dados?.[campo] : guardado;
  if (ajuste || necessario) return { valor: medida?.valor ?? "", origem: necessario && !ajuste ? "Dado necessário" : "Ajuste ativo", erro: erroDecimal(medida?.valor ?? "", { pendente: true, escala: medida?.escala ?? 6, maximo: fracionario(campo) ? 1 : undefined }) };
  if (campo === "soloErodidoMedidoKgHaAno") return { valor: "", origem: "Estimativa por fatores", erro: "" };
  return { valor: referencia(inventario, campo) ?? "", origem: referencias[campo]?.regional ? "Referência regional" : "Padrão metodológico", erro: referenciaInvalida(inventario, campo) ? "Referência indisponível. Informe o dado necessário." : "" };
}
export function estadoFonteErosao(dados?: ErosaoDados | null) {
  const medicao = selecionado(dados, "soloErodidoMedidoKgHaAno");
  const pendente = definicoes.some(d => !(medicao && d.grupo === "fatores") && selecionado(dados, d.campo) && erroDecimal(dados?.[d.campo]?.valor ?? "", { pendente: true, escala: dados?.[d.campo]?.escala ?? 6, maximo: fracionario(d.campo) ? 1 : undefined }));
  const estado = medicao ? dados?.soloErodidoMedidoKgHaAno?.valor?.trim() ? "Medição ativa de solo erodido" : "Medição ativa pendente" : definicoes.some(d => selecionado(dados, d.campo)) ? "Referências e ajustes selecionados" : "Referências automáticas da Revisão";
  return `${estado}${pendente && estado !== "Medição ativa pendente" ? " · ajuste ativo pendente" : ""}`;
}
function nomeTalhao(inventario: Inventario, id: string) { return inventario.revisao.contexto.talhoes.find(t => t.id === id)?.nome ?? `Talhão fora do contexto (${id})`; }

export function ErosaoCiclo({ documento, inventario, alterar }: { documento: DocumentoAgricola; inventario: Inventario; alterar: (proximo: DocumentoAgricola) => void }) {
  const { destino, somenteLeitura } = useContext(ContextoEditorParametros);
  const [talhaoSelecionado, setTalhaoSelecionado] = useState<string>();
  const [troca, setTroca] = useState<ModoFonte | null>(null);
  const erosao = documento.erosao, modo = erosao?.modo ?? "CONSOLIDADA";
  const ids = [...new Set([...(documento.talhaoIds ?? []), ...(erosao?.recortes ?? []).map(r => r.talhaoId)])];
  const talhaoAtivo = destino?.talhaoId && ids.includes(destino.talhaoId) ? destino.talhaoId : ids.includes(talhaoSelecionado ?? "") ? talhaoSelecionado : ids[0];
  useEffect(() => { if (destino?.talhaoId) setTalhaoSelecionado(destino.talhaoId); }, [destino?.talhaoId]);
  function atualizar(proximo: ErosaoAgricola) { alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, 11), erosao: proximo }); }
  function editarRecorte(talhaoId: string, dados: ErosaoDados) { atualizar({ modo: "DISTRIBUIDA", consolidada: null, recortes: documento.talhaoIds.map(id => id === talhaoId ? { talhaoId: id, dados } : erosao?.recortes.find(r => r.talhaoId === id) ?? { talhaoId: id, dados: null }) }); }
  function confirmarTroca() {
    if (!troca) return;
    atualizar(troca === "DISTRIBUIDA" ? { modo: troca, consolidada: null, recortes: documento.talhaoIds.map(talhaoId => ({ talhaoId, dados: null })) } : { modo: troca, consolidada: null, recortes: [] }); setTroca(null);
  }
  return <section className="mt-cycle-erosao" aria-label="Erosão e fósforo para água superficial">
    <div className="mt-factor-heading"><strong>Referências e personalização</strong><AjudaContextual sobre="erosão e fósforo">A erosão é a perda de solo, que pode transportar fósforo e metais até a água. O sistema usa referências de solo, relevo, chuva e manejo para estimar a perda anual. Uma medição ativa de solo erodido, inclusive zero, substitui essa estimativa. Personalize os fatores quando tiver dados adequados à área; desligar guarda seus ajustes.</AjudaContextual></div>
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <label className="mt-erosao-source">Fonte territorial da erosão<select data-requisito-campo="modo" disabled={somenteLeitura} aria-label="Fonte territorial da erosão" value={modo} onChange={e => { if (e.target.value !== modo) setTroca(e.target.value as ModoFonte); }}><option value="CONSOLIDADA">Consolidada no Ciclo</option><option value="DISTRIBUIDA">Distribuída nos Talhões</option></select></label>}
    {modo === "CONSOLIDADA" ? <DadosErosaoForm dados={erosao?.consolidada ?? null} onChange={dados => atualizar({ modo, consolidada: dados, recortes: [] })} inventario={inventario} prefixo="Ciclo consolidado" /> : <section aria-label="Erosão por Talhão">
      {!ids.length && <p>Selecione os Talhões participantes no Perfil produtivo.</p>}
      <nav className="mt-erosao-parcels" aria-label="Talhões da erosão">{ids.map(id => <button type="button" key={id} aria-current={id === talhaoAtivo ? "true" : undefined} onClick={() => setTalhaoSelecionado(id)}><strong>{nomeTalhao(inventario, id)}</strong><small>{estadoFonteErosao(erosao?.recortes.find(r => r.talhaoId === id)?.dados)}</small></button>)}</nav>
      {ids.filter(id => id === talhaoAtivo).map(id => <section className="mt-stage-parcel mt-erosao-parcel" data-talhao-id={id} aria-label={`Erosão em ${nomeTalhao(inventario, id)}`} key={id}>
        {!documento.talhaoIds.includes(id) && <p>Este Talhão está fora dos participantes. Confira a seleção no Perfil produtivo.</p>}
        <DadosErosaoForm dados={erosao?.recortes.find(r => r.talhaoId === id)?.dados ?? null} onChange={dados => editarRecorte(id, dados)} inventario={inventario} prefixo={nomeTalhao(inventario, id)} />
      </section>)}
    </section>}
    {troca && <Dialogo titulo="Trocar fonte da erosão" ocupado={false} onFechar={() => setTroca(null)}><p>{troca === "DISTRIBUIDA" ? "Os dados consolidados serão retirados. Os valores não serão repartidos automaticamente; cada Talhão começa com as referências aplicáveis." : "Os dados dos Talhões serão retirados. O Ciclo começa com as referências consolidadas."}</p><div className="mt-actions"><button onClick={() => setTroca(null)}>Manter fonte atual</button><button className="mt-primary" onClick={confirmarTroca}>Confirmar troca de fonte</button></div></Dialogo>}
  </section>;
}
export const ErosaoCicloForm = ErosaoCiclo;
function DadosErosaoForm({ dados, onChange, prefixo, inventario }: { dados: ErosaoDados | null; onChange: (dados: ErosaoDados) => void; prefixo: string; inventario: Inventario }) {
  const { somenteLeitura } = useContext(ContextoEditorParametros), modo = modoErosao(dados);
  const medido = selecionado(dados, "soloErodidoMedidoKgHaAno");
  function mudar(patch: Partial<ReturnType<typeof modoErosao>>) { onChange({ ...dados, dadosNecessarios: necessariosGuardados(dados), personalizacao: { ...modo, ...patch, camposConvertidos: definicoes.map(d => d.campo) } }); }
  function selecionar(campo: CampoErosao, usar: boolean) { mudar({ campos: usar ? [...new Set([...modo.campos, campo])] : modo.campos.filter(c => c !== campo) }); }
  function alterarMedida(d: DefinicaoCampo, valor: string, necessario: boolean) {
    const necessarios = necessariosGuardados(dados);
    const anterior = necessario ? necessarios[d.campo] : dados?.[d.campo];
    const proxima = { ...(anterior ?? medida("", d.unidade)), valor };
    onChange({ ...dados, personalizacao: { ...modo, camposConvertidos: definicoes.map(c => c.campo) }, dadosNecessarios: necessario ? { ...necessarios, [d.campo]: proxima } : necessarios,
      ...(necessario ? { camposNecessarios: [...new Set([...(dados?.camposNecessarios ?? []), d.campo])] } : { [d.campo]: proxima }) });
  }
  const historicos = definicoes.filter(d => dados?.[d.campo] || dados?.origens?.[d.campo]);
  const obrigatorios = definicoes.filter(d => referenciaInvalida(inventario, d.campo) && !(medido && d.grupo === "fatores"));
  function editor(d: DefinicaoCampo) {
    const ajuste = selecionado(dados, d.campo), necessario = referenciaInvalida(inventario, d.campo) && !(medido && d.grupo === "fatores");
    const valor = efetivo(dados, d.campo, inventario);
    const guardado = necessario && !ajuste ? necessariosGuardados(dados)[d.campo] : dados?.[d.campo];
    return <div className="mt-erosao-field">
      <div className="mt-factor-heading"><span>{valor.origem}</span><AjudaContextual sobre={d.rotulo}>
        <span>{d.ajuda}</span>
        {d.grupo === "solo" && <span>Zero declara ausência de perda medida. Sem medição ativa, o cálculo estima a perda pelos fatores.</span>}
        {ajuste && d.grupo !== "solo" && <span>Referência: {referenciaInvalida(inventario, d.campo) ? "indisponível" : `${formatarDecimal(referencia(inventario, d.campo))} ${textoUnidade(d.unidade)}`}.</span>}
        {(ajuste || necessario) && <span>Use até {guardado?.escala ?? 6} casas decimais.</span>}
      </AjudaContextual></div>
      {!somenteLeitura && modo.ativo && <label className="mt-check"><input type="checkbox" checked={modo.campos.includes(d.campo)} onChange={e => selecionar(d.campo, e.target.checked)} />Personalizar {d.rotulo}</label>}
      {necessario && !ajuste && !guardado?.valor && <p role="status">Referência indisponível. Informe {d.rotulo.toLocaleLowerCase()} como dado necessário.</p>}
      {ajuste || necessario ? <>
        <CampoDecimal nome={`${d.rotulo} (${textoUnidade(d.unidade)})`} campo={d.campo} valor={guardado?.valor} escala={guardado?.escala ?? 6} maximo={fracionario(d.campo) ? 1 : undefined} pendente={!(medido && d.grupo === "fatores")} recolherInstrucao mensagemAusente={`Informe ${d.rotulo.toLocaleLowerCase()}${necessario ? "." : " ou use Voltar ao valor default."}`} alterar={valor => alterarMedida(d, valor, necessario && !ajuste)} />
        {ajuste && !somenteLeitura && <button type="button" onClick={() => selecionar(d.campo, false)}>Voltar ao valor default</button>}
      </> : <p>{valor.erro ? "Referência indisponível" : valor.valor ? `${formatarDecimal(valor.valor)} ${textoUnidade(d.unidade)}` : "Sem medição ativa"}.</p>}
      {medido && d.grupo === "fatores" && <p>Esta medição de solo erodido substitui a estimativa. O cálculo ignora este fator enquanto a medição estiver ativa.</p>}
    </div>;
  }
  return <>
    <p className="mt-cycle-context-note">{prefixo}: {estadoFonteErosao(dados)}.</p>
    {!somenteLeitura && <label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>}
    {modo.ativo ? <EditorParametros nome="Parâmetros de erosão" recolherOrientacao parametros={definicoes.map(d => {
      const valor = efetivo(dados, d.campo, inventario);
      return { id: d.campo, rotulo: d.rotulo, bloco: nomesGrupo[d.grupo], valor: valor.valor ? `${formatarDecimal(valor.valor)} ${textoUnidade(d.unidade)}` : d.grupo === "solo" && !medido ? "Sem medição ativa" : "Não informado", fonte: medido && d.grupo === "fatores" ? "Fator fora do cálculo" : valor.origem, erro: medido && d.grupo === "fatores" ? "" : valor.erro, editor: editor(d) };
    })} /> : <>
      {obrigatorios.map(d => <section key={d.campo} aria-label={`Dado necessário: ${d.rotulo}`}><strong>{d.rotulo}</strong>{editor(d)}</section>)}
      <details className="mt-erosao-references"><summary>Consultar fatores efetivos</summary><ul>{definicoes.filter(d => d.grupo !== "solo").map(d => { const v = efetivo(dados, d.campo, inventario); return <li key={d.campo}><strong>{d.rotulo}</strong>: {v.erro || `${formatarDecimal(v.valor)} ${textoUnidade(d.unidade)} · ${v.origem}`}</li>; })}</ul></details>
    </>}
    {dados && (historicos.length > 0 || dados.fatoresRegionaisConfirmados !== undefined) && <details className="mt-erosao-references"><summary>Ajustes guardados e origem</summary><ul>{historicos.map(d => <li key={d.campo}><strong>{d.rotulo}</strong>: {valorParametro(dados[d.campo], textoUnidade(d.unidade))} · {selecionado(dados, d.campo) ? "Ajuste selecionado" : "Guardado sem prioridade local"}{dados.origens?.[d.campo] && <span> · Registro histórico: {textoReferencia(dados.origens[d.campo])}</span>}</li>)}</ul>{dados.fatoresRegionaisConfirmados !== undefined && <p>Confirmação regional histórica: {dados.fatoresRegionaisConfirmados ? "sim" : "não"}.</p>}</details>}
  </>;
}
export function ResumoErosaoCiclo({ documento, inventario }: { documento: DocumentoAgricola; inventario: Inventario }) {
  const erosao = documento.erosao;
  const recortes = !erosao || erosao.modo === "CONSOLIDADA" ? [{ nome: "Ciclo consolidado", dados: erosao?.consolidada }] : erosao.recortes.map(r => ({ nome: nomeTalhao(inventario, r.talhaoId), dados: r.dados }));
  return <ul>{recortes.map(r => <li key={r.nome}><strong>{r.nome}</strong>: {estadoFonteErosao(r.dados)}<ul>{definicoes.filter(d => d.grupo !== "fatores" || !selecionado(r.dados, "soloErodidoMedidoKgHaAno")).map(d => { const v = efetivo(r.dados, d.campo, inventario); if (!v.valor && !v.erro) return null; return <li key={d.campo}>{d.rotulo}: {v.erro || `${formatarDecimal(v.valor)} ${textoUnidade(d.unidade)}`} · {v.origem}</li>; })}</ul></li>)}</ul>;
}
export function dadosErosaoVazios(): ErosaoDados { return { dadosNecessarios: {}, personalizacao: { ativo: false, campos: [], camposConvertidos: definicoes.map(d => d.campo) } }; }

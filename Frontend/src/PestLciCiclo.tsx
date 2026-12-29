import { textoReferencia } from "./textoReferencia";
import { formatarResultado as numero, formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { InputAgricola, BotaoAgricola } from "./ControlesAgricolas";
import type { EntradaAgricola, Medida, PestLciAgricola, PestLciCampo, PestLciResultadoCiclo } from "./ciclosApi";
import { useRef } from "react";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { CampoDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";
import { casValido, defensivoPorNome } from "./defensivosCatalogo";
import { produtoIcv, rotuloIcv } from "./catalogoInsumosIcv";

const campos: Record<PestLciCampo, string> = { AIR: "Ar", FIELD_SOIL_SURFACE: "Solo do campo", LEAF_SURFACE: "Superfície foliar",
  OFF_FIELD_SURFACE: "Fora do campo", LEAF_UPTAKE: "Absorção foliar", GROUNDWATER: "Água subterrânea", DEGRADATION: "Degradação" };
const iniciais: PestLciCampo[] = ["AIR", "FIELD_SOIL_SURFACE", "LEAF_SURFACE", "OFF_FIELD_SURFACE"];
const secundarios: PestLciCampo[] = [...iniciais.slice(0, 3), "LEAF_UPTAKE", "GROUNDWATER", "OFF_FIELD_SURFACE", "DEGRADATION"];
const temValor = (m?: Medida) => !!m?.valor.trim();
const origem = (valor: string) => valor?.startsWith("INICIAL") ? "distribuição inicial" : valor?.startsWith("SECUNDARIA") ? "emissão secundária" : "não informada";
const selecaoResultados = "Para o ar, o valor inicial prevalece sobre o secundário, mesmo quando é zero. Ao preencher Solo do campo ou Fora do campo na distribuição inicial, complete o par inicial inteiro. Se ambos ficarem vazios, informe o par nas emissões secundárias. Dose e produto não recalculam os resultados.";
const limiteRegistros = 200;

export function AjudaConsultaPestLci({ entradas }: { entradas: EntradaAgricola[] }) {
  const registros = entradas.flatMap(e => e.pestLci ?? []);
  if (!registros.length) return null;
  return <><span className="mt-factor-heading"><span>Resultados externos PestLCI</span><AjudaContextual sobre="consulta dos resultados externos PestLCI">São quantidades de substância por hectare obtidas em uma execução externa do PestLCI. A distribuição inicial descreve os destinos logo após a aplicação. As emissões secundárias representam os processos posteriores. {selecaoResultados}</AjudaContextual></span>
    {registros.some(r => r.fonte) && <details className="mt-reference-details"><summary>Fontes dos resultados PestLCI</summary>{registros.filter(r => r.fonte).map(r => <p key={r.id}>{r.substancia}: {textoReferencia(r.fonte)}</p>)}</details>}</>;
}

export function PestLciEntrada({ item, alterar }: { item: EntradaAgricola; alterar: (item: EntradaAgricola) => void }) {
  const adicionarRef = useRef<HTMLButtonElement>(null);
  if (item.tipo !== "DEFENSIVO" && !item.pestLci?.length) return null;
  const registros = item.pestLci ?? [];
  const referencia = produtoIcv(item.referenciaIcv);
  const produto = referencia ? undefined : defensivoPorNome(item.produto);
  const ativos = produto?.principiosAtivos ?? (referencia?.substancia ? [{ substancia: referencia.nome, cas: referencia.cas ?? "" }] : []);
  const faltantes = ativos.filter(ativo => !registros.some(registro =>
    registro.substancia.trim().toLocaleLowerCase("pt-BR") === ativo.substancia.toLocaleLowerCase("pt-BR")
    && (!registro.cas?.trim() || !casValido(ativo.cas) || registro.cas.trim() === ativo.cas)));
  const salvar = (registro: PestLciAgricola) => alterar({ ...item, pestLci: registros.map(r => r.id === registro.id ? registro : r) });
  function adicionarDoCatalogo() {
    const novos = faltantes.slice(0, limiteRegistros - registros.length).map(({ substancia, cas }) => ({
      id: crypto.randomUUID(), substancia, cas: casValido(cas) ? cas : "", versao: "", inicial: {}, secundaria: {},
    }));
    alterar({ ...item, pestLci: [...registros, ...novos] });
  }
  return <section aria-label="Resultados externos PestLCI" className="mt-pestlci">
    <h4>Resultados PestLCI <AjudaContextual sobre="resultados externos PestLCI">Registre cada substância e os resultados externos em kg de substância por hectare. A versão do PestLCI e o identificador químico CAS são opcionais. Use zero apenas quando confirmado. {selecaoResultados}</AjudaContextual></h4>
    {ativos.length > 0 && <div className="mt-reference-details">
      <p>Substâncias do catálogo de defensivos · {ativos.map(a => a.substancia).join(", ")}.</p>
      {ativos.some(ativo => ativo.cas && !casValido(ativo.cas)) && <p>Confira os números CAS no rótulo do produto. Alguns identificadores precisam de revisão.</p>}
      {faltantes.length > 0 && registros.length < limiteRegistros && <BotaoAgricola type="button" onClick={adicionarDoCatalogo}>Adicionar ingredientes do catálogo</BotaoAgricola>}
    </div>}
    {referencia && !referencia.substancia && <p>{rotuloIcv(referencia)} é uma categoria de inventário. Informe as substâncias identificadas no resultado externo.</p>}
    {registros.map((r, i) => {
      const inicialCampo = temValor(r.inicial.FIELD_SOIL_SURFACE) || temValor(r.inicial.OFF_FIELD_SURFACE);
      const semPar = !inicialCampo && !temValor(r.secundaria.FIELD_SOIL_SURFACE) && !temValor(r.secundaria.OFF_FIELD_SURFACE);
      const par = inicialCampo ? r.inicial : r.secundaria;
      const pendentes = [!r.substancia.trim() ? "Substância" : "", !temValor(r.inicial.AIR) && !temValor(r.secundaria.AIR) ? "Ar inicial ou secundário" : "",
        semPar ? "Solo do campo e Fora do campo no mesmo grupo (inicial ou secundário)" : !temValor(par.FIELD_SOIL_SURFACE) ? `Solo do campo ${inicialCampo ? "inicial" : "secundário"}` : "",
        !semPar && !temValor(par.OFF_FIELD_SURFACE) ? `Fora do campo ${inicialCampo ? "inicial" : "secundário"}` : ""].filter(Boolean);
      return <section key={r.id} aria-label={`Resultado PestLCI ${i + 1}`}>
        <header><h5>Substância {i + 1}</h5><ConfirmarRemocao rotulo={`Remover substância ${i + 1}`} confirmacao="Confirmar remoção da substância" focoAposRemover={adicionarRef}
          descricao={`A substância “${r.substancia || `Substância ${i + 1}`}” e seus resultados PestLCI serão retirados deste rascunho. A remoção será salva automaticamente.`}
          onRemover={() => alterar({ ...item, pestLci: registros.length === 1 ? undefined : registros.filter(p => p.id !== r.id) })} /></header>
        <div className="mt-form-grid">{([['substancia', 'Substância'], ['cas', 'CAS (opcional)'], ['versao', 'Versão informada']] as const).map(([campo, rotulo]) =>
          <label key={campo}>{rotulo}<InputAgricola data-requisito-campo={`pestLci:${r.id}.${campo}`} maxLength={1200} value={r[campo] ?? ""} onChange={e => salvar({ ...r, [campo]: e.target.value })} /></label>)}</div>
        {r.fonte && <details className="mt-reference-details"><summary>Ver referência da substância {i + 1}</summary><p>{textoReferencia(r.fonte)}</p></details>}
        {([['inicial', 'Distribuição inicial', iniciais], ['secundaria', 'Emissões secundárias', secundarios]] as const).map(([grupo, titulo, lista]) =>
          <fieldset key={grupo}><legend>{titulo}</legend><div className="mt-form-grid">{lista.map(campo => {
            const medida = r[grupo][campo];
            const qualificacao = grupo === "inicial" ? "inicial" : ["AIR", "FIELD_SOIL_SURFACE", "OFF_FIELD_SURFACE"].includes(campo) ? "secundário" : "secundária";
            return <CampoDecimal key={campo} campo={`pestLci:${r.id}.${grupo}.${campo}`} nome={`${campos[campo]} ${qualificacao} (kg/ha)`} valor={medida?.valor} escala={medida?.escala ?? 12}
              alterar={valor => salvar({ ...r, [grupo]: { ...r[grupo], [campo]: { ...(medida ?? { unidade: "kg/ha", escala: 12 }), valor } } })} />;
          })}</div></fieldset>)}
        {!!pendentes.length && <p>Falta preencher: {pendentes.join(", ")}. O rascunho pode ser salvo.</p>}
      </section>;
    })}
    {registros.length >= limiteRegistros && <p role="status">Esta aplicação atingiu o limite de {limiteRegistros} substâncias.</p>}
    <BotaoAgricola disabled={registros.length >= limiteRegistros} data-requisito-campo="pestLci" ref={adicionarRef} type="button" onClick={() => alterar({ ...item, pestLci: [...registros, { id: crypto.randomUUID(), substancia: "", versao: "", cas: "", inicial: {}, secundaria: {} }] })}>Adicionar substância</BotaoAgricola>
  </section>;
}

export function ResumoPestLci({ registros, mostrarSubstancia = true }: { registros?: PestLciAgricola[]; mostrarSubstancia?: boolean }) {
  return <>{registros?.map(r => <section key={r.id}>{mostrarSubstancia && <h5>{r.substancia || "Substância pendente"}</h5>}
    <p>Versão do PestLCI: {r.versao || "não informada"}{r.cas ? ` · CAS ${r.cas}` : ""}</p>
    {r.fonte && <details className="mt-reference-details"><summary>Ver referência de {r.substancia || "substância"}</summary><p>{textoReferencia(r.fonte)}</p></details>}
    {([['inicial', 'Inicial'], ['secundaria', 'Secundária']] as const).map(([grupo, titulo]) => <p key={grupo}>{titulo}: {Object.entries(r[grupo] ?? {}).map(([campo, m]) => `${campos[campo as PestLciCampo]}: ${temValor(m) ? `${formatarDecimal(m.valor)} kg/ha` : "ausente"}`).join("; ") || "não informada"}</p>)}
  </section>)}</>;
}

function QuantidadesPestLci({ dados }: { dados: Pick<PestLciResultadoCiclo["aplicacoes"][number]["ar"], "quantidadeKgHa" | "quantidadeKg" | "quantidadeKgPorKgProduto"> }) {
  return <>
    <strong>{dados.quantidadeKgHa == null ? "Valor por hectare indisponível" : `${numero(dados.quantidadeKgHa)} kg/ha`}</strong>
    {dados.quantidadeKg != null && ` · ${numero(dados.quantidadeKg)} kg no escopo`}
    {dados.quantidadeKgPorKgProduto != null && ` · ${numero(dados.quantidadeKgPorKgProduto)} kg/kg de produto`}.
  </>;
}

export function ResultadoPestLci({ resultado }: { resultado: PestLciResultadoCiclo }) {
  const destinos: Record<string, string> = { FIELD_SOIL_SURFACE: "Solo agrícola", NATURAL_SOIL: "Solo natural", SURFACE_WATER: "Água superficial" };
  const fatores: Record<string, string> = { soilPh: "pH do solo", corg: "Carbono orgânico", agriculturalSoilFactor: "Fator de solo agropecuário" };
  const aplicacoes = [...new Set(resultado.aplicacoes.map(a => a.aplicacaoId))];
  return <section aria-label="Consulta PestLCI" className="mt-pestlci"><span className="mt-factor-heading"><span>Interpretação dos resultados</span><AjudaContextual sobre="interpretação dos resultados PestLCI"><span>Os valores por hectare expressam a quantidade de substância na área de referência; os valores em kg representam o total dessa área e os valores por kg de produto relacionam o resultado à produção colhida. Os destinos indicam para onde a substância foi distribuída.</span><p>{resultado.aviso}</p></AjudaContextual></span>{resultado.aplicacoes.map(a => {
    const origensDestinos = [...new Set(a.destinos?.map(d => origem(d.origemValor)))];
    return <section key={a.registroId}>
    <h4>{a.substancia} · Aplicação {aplicacoes.indexOf(a.aplicacaoId) + 1}{a.produto ? ` · ${a.produto}` : ""}</h4>
    <p>Área de referência: {numero(a.areaHa)} ha{a.talhaoId ? " · Recorte de Talhão" : " · Ciclo consolidado"}.</p>
    <p>Ar: <QuantidadesPestLci dados={a.ar} /></p>
    <p>Origem selecionada: {origem(a.ar.origemValor)}.</p>
    {!!a.destinos?.length && <section aria-label="Destinos ambientais validados"><details className="mt-reference-details"><summary>Fatores de distribuição de {a.substancia}</summary><p>Proporções desta Revisão para repartir o resultado fora do campo. Os fatores somam 1 antes do arredondamento exibido.</p><ul>{a.destinos.map(d => <li key={d.destinoPretendido}>{destinos[d.destinoPretendido] ?? d.destinoPretendido}: {numero(d.fator)}.</li>)}</ul></details>
      {origensDestinos.length === 1 && <p>Origem dos destinos ambientais: {origensDestinos[0]}.</p>}
      {a.destinos.map(d => <div key={d.destinoPretendido}>
      <p>{destinos[d.destinoPretendido] ?? d.destinoPretendido}: <QuantidadesPestLci dados={d} /></p>
      {origensDestinos.length > 1 && <p>Origem selecionada: {origem(d.origemValor)}.</p>}
    </div>)}</section>}
    {a.ar.quantidadeKgPorKgProduto == null && <p>O indicador por kg de produto requer a produção colhida na própria área de referência.</p>}
    <ResumoPestLci mostrarSubstancia={false} registros={[{ id: a.registroId, substancia: a.substancia, fonte: a.fonte, versao: a.versao, cas: a.cas, inicial: a.inicial, secundaria: a.secundaria }]} />
    {!a.destinos?.length && <p>Os destinos ambientais deste resultado ainda precisam ser validados antes de usar os valores nos totais.</p>}
    {!!a.projecoesLegadas.length && <details className="mt-reference-details"><summary>Projeções anteriores de {a.substancia}</summary><p>Destinos antigos incompatíveis ficam fora dos totais.</p>{a.projecoesLegadas.map(d => <p key={d.destinoPretendido}>{destinos[d.destinoPretendido] ?? d.destinoPretendido}: {d.quantidadeKgHa == null ? "valor indisponível" : `${numero(d.quantidadeKgHa)} kg/ha`}. Fator: {fatores[d.fatorIdentificado] ?? d.fatorIdentificado} ({numero(d.fator)}).</p>)}</details>}
  </section>;
  })}</section>;
}

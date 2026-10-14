import { InputAgricola, BotaoAgricola } from "./ControlesAgricolas";
import type { EntradaAgricola, Medida, PestLciAgricola, PestLciCampo, PestLciResultadoCiclo } from "./ciclosApi";
import { useRef } from "react";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { CampoDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";

const campos: Record<PestLciCampo, string> = { AIR: "Ar", FIELD_SOIL_SURFACE: "Solo do campo", LEAF_SURFACE: "Superfície foliar",
  OFF_FIELD_SURFACE: "Fora do campo", LEAF_UPTAKE: "Absorção foliar", GROUNDWATER: "Água subterrânea", DEGRADATION: "Degradação" };
const iniciais: PestLciCampo[] = ["AIR", "FIELD_SOIL_SURFACE", "LEAF_SURFACE", "OFF_FIELD_SURFACE"];
const secundarios: PestLciCampo[] = [...iniciais.slice(0, 3), "LEAF_UPTAKE", "GROUNDWATER", "OFF_FIELD_SURFACE", "DEGRADATION"];
const temValor = (m?: Medida) => !!m?.valor.trim();
const numero = (n?: number | null) => n == null ? "não disponível" : n.toLocaleString("pt-BR", { minimumFractionDigits: 6, maximumFractionDigits: 12 });
const origem = (valor: string) => valor.startsWith("INICIAL") ? "distribuição inicial" : "emissão secundária";

export function AjudaConsultaPestLci({ entradas }: { entradas: EntradaAgricola[] }) {
  const registros = entradas.flatMap(e => e.pestLci ?? []);
  if (!registros.length) return null;
  return <AjudaContextual sobre="consulta dos resultados externos PestLCI">
    <p>Resultados externos em kg/ha do recorte. Dose e produto são metadados e não multiplicam os vetores. O inicial prevalece inclusive zero; qualquer membro inicial seleciona o par inicial inteiro.</p>
    {registros.filter(r => r.fonte).map(r => <p key={r.id}>{r.substancia}: {r.fonte}</p>)}
  </AjudaContextual>;
}

export function PestLciEntrada({ item, alterar }: { item: EntradaAgricola; alterar: (item: EntradaAgricola) => void }) {
  const adicionarRef = useRef<HTMLButtonElement>(null);
  if (item.tipo !== "DEFENSIVO" && !item.pestLci?.length) return null;
  const registros = item.pestLci ?? [];
  const salvar = (registro: PestLciAgricola) => alterar({ ...item, pestLci: registros.map(r => r.id === registro.id ? registro : r) });
  return <section aria-label="Resultados externos PestLCI" className="mt-pestlci">
    <h4>Resultados PestLCI <AjudaContextual sobre="resultados externos PestLCI">
      <p>Digite os resultados obtidos externamente, em kg/ha do escopo desta aplicação. Dose e produto são opcionais e não alteram esses valores. Deixe vazio o que não foi informado; zero deve ser digitado.</p>
      <p>O resultado inicial prevalece inclusive quando é zero. Para solo do campo e fora do campo, qualquer valor inicial seleciona o par inicial inteiro. CAS e versão identificam o resultado externo.</p>
    </AjudaContextual></h4>
    {registros.map((r, i) => {
      const inicialCampo = temValor(r.inicial.FIELD_SOIL_SURFACE) || temValor(r.inicial.OFF_FIELD_SURFACE);
      const par = inicialCampo ? r.inicial : r.secundaria;
      const pendentes = [!r.substancia.trim() ? "Substância" : "", !temValor(r.inicial.AIR) && !temValor(r.secundaria.AIR) ? "Ar" : "",
        !temValor(par.FIELD_SOIL_SURFACE) ? `Solo do campo ${inicialCampo ? "inicial" : "secundário"}` : "",
        !temValor(par.OFF_FIELD_SURFACE) ? `Fora do campo ${inicialCampo ? "inicial" : "secundário"}` : ""].filter(Boolean);
      return <section key={r.id} aria-label={`Resultado PestLCI ${i + 1}`}>
        <header><h5>Substância {i + 1}</h5><ConfirmarRemocao rotulo={`Remover substância ${i + 1}`} confirmacao="Confirmar remoção da substância" focoAposRemover={adicionarRef}
          descricao={`A substância “${r.substancia || `Substância ${i + 1}`}” e seus resultados PestLCI serão retirados deste rascunho. A remoção será salva automaticamente.`}
          onRemover={() => alterar({ ...item, pestLci: registros.length === 1 ? undefined : registros.filter(p => p.id !== r.id) })} /></header>
        <div className="mt-form-grid">{([['substancia', 'Substância'], ['cas', 'CAS (opcional)'], ['versao', 'Versão informada']] as const).map(([campo, rotulo]) =>
          <label key={campo}>{rotulo}<InputAgricola data-requisito-campo={`pestLci:${r.id}.${campo}`} maxLength={1200} value={r[campo] ?? ""} onChange={e => salvar({ ...r, [campo]: e.target.value })} /></label>)}</div>
        {r.fonte && <AjudaContextual sobre={`referência preservada da substância ${i + 1}`}><p>{r.fonte}</p></AjudaContextual>}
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
    <BotaoAgricola data-requisito-campo="pestLci" ref={adicionarRef} type="button" onClick={() => alterar({ ...item, pestLci: [...registros, { id: crypto.randomUUID(), substancia: "", versao: "", cas: "", inicial: {}, secundaria: {} }] })}>Adicionar substância</BotaoAgricola>
  </section>;
}

export function ResumoPestLci({ registros }: { registros?: PestLciAgricola[] }) {
  return <>{registros?.map(r => <section key={r.id}><h5>{r.substancia || "Substância pendente"}</h5>
    <p>{r.versao || "Versão não informada"}{r.cas ? ` · CAS ${r.cas}` : ""}
      {r.fonte && <AjudaContextual sobre={`referência preservada de ${r.substancia || "substância"}`}><p>{r.fonte}</p></AjudaContextual>}</p>
    {([['inicial', 'Inicial'], ['secundaria', 'Secundária']] as const).map(([grupo, titulo]) => <p key={grupo}>{titulo}: {Object.entries(r[grupo] ?? {}).map(([campo, m]) => `${campos[campo as PestLciCampo]}: ${m.valor === "" ? "ausente" : m.valor.replace('.', ',')} kg/ha`).join("; ") || "não informada"}</p>)}
  </section>)}</>;
}

export function ResultadoPestLci({ resultado }: { resultado: PestLciResultadoCiclo }) {
  const destinos: Record<string, string> = { FIELD_SOIL_SURFACE: "Solo agrícola", NATURAL_SOIL: "Solo natural", SURFACE_WATER: "Água superficial" };
  const fatores: Record<string, string> = { soilPh: "pH do solo", corg: "Carbono orgânico", agriculturalSoilFactor: "Fator de solo agropecuário" };
  const aplicacoes = [...new Set(resultado.aplicacoes.map(a => a.aplicacaoId))];
  return <section aria-label="Consulta PestLCI" className="mt-pestlci"><AjudaContextual sobre="interpretação dos resultados PestLCI"><p>{resultado.aviso}</p></AjudaContextual>{resultado.aplicacoes.map(a => <section key={a.registroId}>
    <h4>{a.substancia} · Aplicação {aplicacoes.indexOf(a.aplicacaoId) + 1}{a.produto ? ` · ${a.produto}` : ""}</h4>
    <p>Área de referência: {numero(a.areaHa)} ha{a.talhaoId ? " · Recorte de Talhão" : " · Ciclo consolidado"}.</p>
    <p>Ar: <strong>{numero(a.ar.quantidadeKgHa)} kg/ha</strong> · {numero(a.ar.quantidadeKg)} kg no escopo · {numero(a.ar.quantidadeKgPorKgProduto)} kg/kg de produto.</p>
    <p>Origem selecionada: {origem(a.ar.origemValor)}.</p>
    {!!a.destinos?.length && <section aria-label="Destinos ambientais validados"><AjudaContextual sobre={`destinos regionais de ${a.substancia}`}>
      <p>Frações congeladas na Revisão, entre zero e um, cuja soma deve ser um com tolerância de 0,000000001.</p>
      {a.destinos.map(d => <p key={d.destinoPretendido}>{destinos[d.destinoPretendido]}: {numero(d.fator)}.</p>)}
    </AjudaContextual>{a.destinos.map(d => <div key={d.destinoPretendido}>
      <p>{destinos[d.destinoPretendido]}: <strong>{numero(d.quantidadeKgHa)} kg/ha</strong> · {numero(d.quantidadeKg)} kg no escopo · {numero(d.quantidadeKgPorKgProduto)} kg/kg de produto.</p>
      <p>Origem selecionada: {origem(d.origemValor)}.</p>
    </div>)}</section>}
    <ResumoPestLci registros={[{ id: a.registroId, substancia: a.substancia, fonte: a.fonte, versao: a.versao, cas: a.cas, inicial: a.inicial, secundaria: a.secundaria }]} />
    {!a.destinos?.length && <p>Os destinos ambientais deste resultado ainda precisam ser validados antes de usar os valores nos totais.</p>}
    <AjudaContextual sobre={`projeções da referência de ${a.substancia}`}><p>Valores da referência original com destinos ambientais incompatíveis. Estes valores não compõem os totais ambientais.</p>
      {a.projecoesLegadas.map(d => <p key={d.destinoPretendido}><strong>{destinos[d.destinoPretendido]}</strong>: {numero(d.quantidadeKgHa)} kg/ha (unidade declarada pela referência). Fator efetivamente utilizado: {fatores[d.fatorIdentificado]} ({numero(d.fator)}).</p>)}
    </AjudaContextual>
  </section>)}</section>;
}

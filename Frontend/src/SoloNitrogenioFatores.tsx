import type { ContextoInventario, DadoAmbiental, PersonalizacaoFatores, Solo } from "./trabalhoApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";
import { formatarDecimal, useDecimalDoInventario } from "./formatacaoTrabalho";
export const camposSolo = ["teorArgilaPercentual", "carbonoOrganicoSolo"] as const;
const definicoes = { teorArgilaPercentual: { nome: "Teor de argila", fator: "clayContent", unidade: "%", maximo: 100 }, carbonoOrganicoSolo: { nome: "Carbono orgânico do solo (0–30 cm)", fator: "corg", unidade: "t C/ha", maximo: undefined } };
export function modoSolo(solo?: Solo | null): PersonalizacaoFatores {
  const campos = camposSolo.filter(c => solo?.[c] !== undefined);
  return solo?.personalizacaoNitrogenio ?? { ativo: campos.length > 0, campos, camposConvertidos: [...camposSolo] };
}
export function modoChuva(c: Partial<ContextoInventario>): PersonalizacaoFatores { return c.personalizacaoPrecipitacao ?? { ativo: !!c.precipitacao, campos: c.precipitacao ? ["precipitacao"] : [], camposConvertidos: ["precipitacao"] }; }
function decisao(m: DadoAmbiental | undefined | null, nome: string, unidade: string, maximo?: number, regional = false) {
  return { valor: m?.valor ?? "", unidade, origem: nome, fonte: m?.fonte ?? "", erro: erroDecimal(m?.valor ?? "", { escala: regional ? 18 : 6, maximo, pendente: true }) || (m && m.unidade !== unidade ? `Use ${unidade}.` : "") };
}
export function resolverSolo(c: ContextoInventario, campo: typeof camposSolo[number], talhao?: Solo | null): ReturnType<typeof decisao> {
  const d = definicoes[campo];
  for (const [s, origem] of [[talhao, "Ajuste do Talhão"], [c.solo, "Ajuste da Revisão"]] as const) {
    const modo = modoSolo(s);
    if (modo.ativo && modo.campos.includes(campo)) return decisao(s?.[campo], origem, d.unidade, d.maximo);
    if (s?.dadosNecessarios?.[campo]) {
      const herdado = s === talhao ? resolverSolo(c, campo) : decisao({ valor: c.fatoresRegionais[d.fator] ?? "", unidade: d.unidade }, "Referência regional", d.unidade, d.maximo, true);
      if (herdado.erro) return decisao(s.dadosNecessarios[campo], s === talhao ? "Dado do Talhão" : "Dado da Revisão", d.unidade, d.maximo);
    }
  }
  return decisao({ valor: c.fatoresRegionais[d.fator] ?? "", unidade: d.unidade, fonte: c.origemFatores }, "Referência regional", d.unidade, d.maximo, true);
}
export function resolverChuva(c: ContextoInventario) {
  const m = modoChuva(c);
  if (m.ativo && m.campos.includes("precipitacao")) return decisao(c.precipitacao, "Ajuste da Revisão", "mm/ano");
  const r = decisao({ valor: c.fatoresRegionais.precipitationFactor ?? "", unidade: "mm/ano", fonte: c.origemFatores }, "Referência regional", "mm/ano", undefined, true);
  return r.erro && c.precipitacaoNecessaria ? decisao(c.precipitacaoNecessaria, "Dado da Revisão", "mm/ano") : r;
}
export function SoloNitrogenioResumo({ contexto, soloTalhao }: { contexto: ContextoInventario; soloTalhao?: Solo | null }) {
  const decimalContexto = useDecimalDoInventario(valor => formatarDecimal(String(valor ?? "")));
  return <>{camposSolo.map(c => { const d = resolverSolo(contexto,c,soloTalhao); return <p key={c}>{definicoes[c].nome}: {d.erro ? "pendente" : decimalContexto(d.valor)} {d.unidade} · {d.origem}{d.erro && ` · ${d.erro}`}</p>; })}</>; }
export function SoloNitrogenioFatores({ contexto, solo = {}, alterar, talhao = false, nome = "da Revisão", somenteLeitura = false, personalizacaoAberta }: { contexto: ContextoInventario; solo?: Solo | null; alterar: (s: Solo) => void; talhao?: boolean; nome?: string; somenteLeitura?: boolean; personalizacaoAberta?: boolean }) {
  const decimalContexto = useDecimalDoInventario(valor => formatarDecimal(String(valor ?? "")));
  const modo = modoSolo(solo), valores = solo ?? {};
  function mudar(p: Partial<PersonalizacaoFatores>) { alterar({ ...valores, personalizacaoNitrogenio: { ...modo, camposConvertidos: [...camposSolo], ...p } }); }
  if (personalizacaoAberta === false && !camposSolo.some(campo => !(modo.ativo && modo.campos.includes(campo)) && resolverSolo(talhao ? contexto : { ...contexto, solo: null }, campo).erro)) return null;
  return <section className="mt-factor-block mt-area-distribution" aria-label={`Teor de argila ${nome}`}>
    {!somenteLeitura && personalizacaoAberta === undefined && <label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>}
    {camposSolo.map(campo => {
      const d = definicoes[campo], selecionado = modo.ativo && modo.campos.includes(campo);
      const herdada = resolverSolo(talhao ? contexto : { ...contexto, solo: null }, campo);
      const necessario = !selecionado && !!herdada.erro;
      const efetivo = resolverSolo(talhao ? contexto : { ...contexto, solo: valores }, campo, talhao ? valores : undefined);
      if (personalizacaoAberta === false && !necessario) return null;
      return <div key={campo}>
        <div className="mt-factor-heading"><h3>{campo === "teorArgilaPercentual" ? "Teor de argila" : "Carbono orgânico do solo"}</h3><AjudaContextual sobre={`${d.nome} ${nome}`}>{campo === "teorArgilaPercentual" ? "Porcentagem de partículas de argila no solo, de 0 a 100%." : "Estoque de carbono na camada de 0–30 cm, em toneladas de C por hectare."} Dados por Talhão usam seu contexto; dados consolidados usam a Revisão. Zero é um valor declarado; vazio mantém a pendência. Desligar guarda os ajustes.</AjudaContextual></div>
        {!somenteLeitura && (personalizacaoAberta ?? modo.ativo) && <label className="mt-check"><input type="checkbox" checked={personalizacaoAberta === undefined ? modo.campos.includes(campo) : selecionado} onChange={e => mudar({ ...(personalizacaoAberta !== undefined && e.target.checked ? { ativo: true } : {}), campos: e.target.checked ? [...new Set([...(modo.ativo ? modo.campos : []),campo])] : modo.campos.filter(c => c !== campo) })} />Personalizar {d.nome.toLocaleLowerCase()}</label>}
        {!somenteLeitura && (selecionado || necessario) && <>
          {necessario && <p role="status">Não há referência válida de {d.nome.toLocaleLowerCase()}. Informe o dado necessário.</p>}
          <CampoDecimal nome={`${d.nome}${necessario ? " necessário" : ""}`} campo={campo} unidade={d.unidade} valor={(necessario ? valores.dadosNecessarios?.[campo] : valores[campo])?.valor ?? ""} maximo={d.maximo} pendente recolherInstrucao alterar={valor => {
            const medida = { ...(necessario ? valores.dadosNecessarios?.[campo] : valores[campo]), valor, unidade:d.unidade };
            alterar({ ...valores, ...(necessario ? { dadosNecessarios: { ...valores.dadosNecessarios, [campo]:medida } } : { [campo]:medida }), personalizacaoNitrogenio:{...modo, camposConvertidos:[...camposSolo]} });
          }} />
          {selecionado && <button type="button" onClick={() => mudar({ campos: modo.campos.filter(c => c !== campo) })}>Voltar ao valor default</button>}
        </>}
        {campo !== "teorArgilaPercentual" && <p>{d.nome}: {efetivo.erro ? "pendente" : decimalContexto(efetivo.valor)} {d.unidade} · {efetivo.origem}{efetivo.erro && ` · ${efetivo.erro}`}</p>}
        {campo !== "teorArgilaPercentual" && valores[campo] && <details><summary>Ajuste guardado de {d.nome.toLocaleLowerCase()}</summary><p>{valores[campo]?.valor || "Não informado"} {valores[campo]?.unidade} · {selecionado ? "Em uso" : "Sem prioridade local"}</p>{valores[campo]?.fonte && <p>Registro histórico: {valores[campo]?.fonte}</p>}</details>}
      </div>;
    })}
  </section>;
}
export function PrecipitacaoFatores({ contexto, alterar, somenteLeitura = false, personalizacaoAberta }: { contexto: ContextoInventario; alterar: (c: ContextoInventario) => void; somenteLeitura?: boolean; personalizacaoAberta?: boolean }) {
  const decimalContexto = useDecimalDoInventario(valor => formatarDecimal(String(valor ?? "")));
  const modo=modoChuva(contexto), selecionado=modo.ativo&&modo.campos.includes("precipitacao");
  const ref=resolverChuva({...contexto, precipitacao:null, precipitacaoNecessaria:undefined,personalizacaoPrecipitacao:{ativo:false,campos:[]}});
  const necessario=!selecionado&&!!ref.erro, efetivo=resolverChuva(contexto);
  function mudar(p:Partial<PersonalizacaoFatores>){alterar({...contexto,personalizacaoPrecipitacao:{...modo,camposConvertidos:["precipitacao"],...p}});}
  if (personalizacaoAberta === false && !necessario) return null;
  return <section className="mt-factor-block mt-area-distribution" aria-label="Precipitação da Revisão"><div className="mt-factor-heading"><strong>Precipitação anual</strong>{(modo.ativo || necessario) && <AjudaContextual sobre="Precipitação anual">É a quantidade de chuva acumulada em um ano, em milímetros, usada para estimar as perdas de nitrogênio pela água. Por exemplo, 1.200 mm/ano representa a chuva anual, não apenas a do período do Ciclo. A referência regional é automática; personalize com o dado da área ou preencha o campo necessário quando não houver referência. Desligar guarda seu ajuste.</AjudaContextual>}</div>
    {!somenteLeitura&&personalizacaoAberta===undefined&&<label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e=>mudar({ativo:e.target.checked})}/>Usar fatores personalizados</label>}
    {!somenteLeitura&&(personalizacaoAberta??modo.ativo)&&<label className="mt-check"><input type="checkbox" checked={personalizacaoAberta===undefined?modo.campos.includes("precipitacao"):selecionado} onChange={e=>mudar({...(personalizacaoAberta!==undefined&&e.target.checked?{ativo:true}:{}),campos:e.target.checked?["precipitacao"]:[]})}/>Personalizar precipitação</label>}
    {!somenteLeitura&&(selecionado||necessario)&&<>{necessario&&<p role="status">Sem referência válida de precipitação. Informe o dado necessário.</p>}<CampoDecimal nome={`Precipitação anual${necessario?" necessária":""}`} campo="precipitacao" valor={(necessario?contexto.precipitacaoNecessaria:contexto.precipitacao)?.valor??""} unidade="mm/ano" pendente recolherInstrucao alterar={valor=>alterar({...contexto,[necessario?"precipitacaoNecessaria":"precipitacao"]:{...(necessario?contexto.precipitacaoNecessaria:contexto.precipitacao),valor,unidade:"mm/ano"},personalizacaoPrecipitacao:{...modo,camposConvertidos:["precipitacao"]}})}/>{selecionado&&<button type="button" onClick={()=>mudar({campos:[]})}>Voltar ao valor default</button>}</>}
    <p>Precipitação efetiva: {efetivo.erro?"pendente":decimalContexto(efetivo.valor)} mm/ano · {efetivo.origem}{efetivo.erro&&` · ${efetivo.erro}`}</p>
    {contexto.precipitacao&&<details><summary>Ajuste guardado de precipitação</summary><p>{contexto.precipitacao.valor||"Não informado"} {contexto.precipitacao.unidade}</p>{contexto.precipitacao.fonte&&<p>Registro histórico: {contexto.precipitacao.fonte}</p>}</details>}
  </section>;
}

import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { useContext } from "react";
import type { ContextoAmbientalCiclo } from "./ciclosApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { SeletorUnidade } from "./SeletorUnidade";
import { AjudaContextual } from "./AjudaContextual";
import { ContextoEditorParametros } from "./EditorParametros";
export function modoNitrogenio(a:ContextoAmbientalCiclo){return a.personalizacaoNitrogenio??{ativo:a.fracaoAreaRenovadaAnualmente!==undefined,campos:a.fracaoAreaRenovadaAnualmente!==undefined?["fracaoAreaRenovadaAnualmente"]:[],camposConvertidos:["fracaoAreaRenovadaAnualmente"]};}
export function renovacaoEfetiva(a:ContextoAmbientalCiclo){const m=modoNitrogenio(a), ativo=m.ativo&&m.campos.includes("fracaoAreaRenovadaAnualmente"), medida=a.fracaoAreaRenovadaAnualmente;return {valor:ativo?medida?.valor??"":"1",unidade:ativo?medida?.unidade??"fracao":"fracao",origem:ativo?"Ajuste do Ciclo":"Padrão do método",erro:ativo?erroDecimal(medida?.valor??"",{escala:medida?.escala??6,pendente:true,maximo:medida?.unidade==="%"?100:1}):""};}
export function precisaMigrarNitrogenio(a?:ContextoAmbientalCiclo){return a?.fracaoAreaRenovadaAnualmente!==undefined&&!a.personalizacaoNitrogenio;}
export function RenovacaoFatores({contexto,alterar}:{contexto:ContextoAmbientalCiclo;alterar:(a:ContextoAmbientalCiclo)=>void}){
 const {somenteLeitura}=useContext(ContextoEditorParametros), modo=modoNitrogenio(contexto), ativo=modo.ativo&&modo.campos.includes("fracaoAreaRenovadaAnualmente"), d=renovacaoEfetiva(contexto);
 const m=contexto.fracaoAreaRenovadaAnualmente??{valor:"",unidade:"fracao",escala:6};
 function mudar(p:Partial<typeof modo>){alterar({...contexto,personalizacaoNitrogenio:{...modo,camposConvertidos:["fracaoAreaRenovadaAnualmente"],...p}});}
 return <section aria-label="Renovação anual" className="mt-factor-block"><div className="mt-factor-heading"><strong>Renovação anual</strong><AjudaContextual sobre="Renovação anual">É a proporção da área da cultura renovada a cada ano, usada nos cálculos de nitrogênio dos resíduos. O padrão 1 representa 100% da área por ano; 0,25 ou 25% representa um quarto da área. Zero declara que não há renovação anual. Personalize quando necessário; desligar guarda seu ajuste e retoma o padrão.</AjudaContextual></div>
 {!somenteLeitura&&<label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e=>mudar({ativo:e.target.checked})}/>Usar fatores personalizados</label>}
 {!somenteLeitura&&modo.ativo&&<label className="mt-check"><input type="checkbox" checked={modo.campos.includes("fracaoAreaRenovadaAnualmente")} onChange={e=>mudar({campos:e.target.checked?["fracaoAreaRenovadaAnualmente"]:[]})}/>Personalizar renovação anual</label>}
 {!somenteLeitura&&ativo&&<><CampoDecimal nome="Fração da área renovada por ano" campo="fracaoAreaRenovadaAnualmente" valor={m.valor} unidade={m.unidade === "fracao" ? "fração" : m.unidade} escala={m.escala} maximo={m.unidade==="%"?100:1} pendente recolherInstrucao alterar={valor=>alterar({...contexto,fracaoAreaRenovadaAnualmente:{...m,valor},personalizacaoNitrogenio:{...modo,camposConvertidos:["fracaoAreaRenovadaAnualmente"]}})}/>
   <SeletorUnidade rotulo="Unidade da renovação anual" campo="fracaoAreaRenovadaAnualmente.unidade" medida={m}
     onChange={proxima => alterar({...contexto,fracaoAreaRenovadaAnualmente:proxima,personalizacaoNitrogenio:{...modo,camposConvertidos:["fracaoAreaRenovadaAnualmente"]}})}/>
   <button type="button" onClick={()=>mudar({campos:[]})}>Voltar ao valor default</button></>}
 <p>Renovação efetiva: {d.erro ? "pendente" : `${formatarDecimal(d.valor)} ${d.unidade === "fracao" ? "fração" : d.unidade}`} · {d.origem}{d.erro&&` · ${d.erro}`}</p>
 {contexto.fracaoAreaRenovadaAnualmente&&<details><summary>Ajuste guardado de renovação anual</summary><p>{m.valor ? `${formatarDecimal(m.valor)} ${m.unidade === "fracao" ? "fração" : m.unidade}` : "Não informado"}</p>{contexto.origens?.fracaoAreaRenovadaAnualmente&&<p>Registro histórico: {textoReferencia(contexto.origens.fracaoAreaRenovadaAnualmente)}</p>}</details>}
 </section>;
}

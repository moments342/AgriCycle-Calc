import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { InputAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { useRef } from "react";
import type { Vinhaca } from "./ciclosApi";
import type { PersonalizacaoFatores } from "./trabalhoApi";
import { AjudaContextual } from "./AjudaContextual";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";

export const campoN = "nitrogenioTotalKgNM3";
export function modoVinhaca(v: Vinhaca = {}): PersonalizacaoFatores {
  const iniciado = v.origemTeorN === "MANUAL";
  return v.personalizacao ?? { ativo: iniciado, campos: iniciado ? [campoN] : [], camposConvertidos: [campoN] };
}
export function nVinhacaEfetivo(v: Vinhaca = {}) {
  const modo = modoVinhaca(v), manual = modo.ativo && modo.campos.includes(campoN);
  return { manual, valor: manual ? v.nitrogenioTotalKgNM3 ?? "" : "0.38", erro: manual ? erroDecimal(v.nitrogenioTotalKgNM3 ?? "", { pendente: true }) : "" };
}
export function ResumoVinhaca({ vinhaca = {}, somenteN = false }: { vinhaca?: Vinhaca; somenteN?: boolean }) {
  const n = nVinhacaEfetivo(vinhaca);
  return <p>Teor de N efetivo: {n.erro ? "pendente" : `${formatarDecimal(n.valor)} kg N/m³`} · {n.manual ? "Ajuste da aplicação" : "Padrão brasileiro"}
    {!somenteN && vinhaca.p2o5KgM3 && ` · P₂O₅ ${formatarDecimal(vinhaca.p2o5KgM3)} kg/m³`}
    {!somenteN && vinhaca.k2oKgM3 && ` · K₂O ${formatarDecimal(vinhaca.k2oKgM3)} kg/m³`}
  </p>;
}
export function VinhacaFatores({ vinhaca = {}, alterar }: { vinhaca?: Vinhaca; alterar: (v: Vinhaca) => void }) {
  const modo = modoVinhaca(vinhaca), selecao = useRef<HTMLInputElement>(null), selecionado = modo.campos.includes(campoN);
  function mudar(patch: Partial<PersonalizacaoFatores>) { alterar({ ...vinhaca, personalizacao: { ...modo, camposConvertidos: [campoN], ...patch } }); }
  return <section className="mt-factor-block" role="region" aria-label="Fatores da vinhaça">
    <div className="mt-factor-heading"><h4>Nitrogênio da vinhaça</h4><AjudaContextual sobre="Nitrogênio da vinhaça">É a quantidade de nitrogênio total contida em cada metro cúbico de vinhaça aplicada, em kg N/m³. Esse teor e o volume aplicado determinam a quantidade de N fornecida. O padrão é 0,38 kg N/m³. Personalize com uma análise da vinhaça; zero é aceito. Desligar guarda o ajuste e Voltar ao valor default retoma o padrão.</AjudaContextual></div>
    <label className="mt-check"><InputAgricola type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>
    {modo.ativo && <label className="mt-check"><InputAgricola ref={selecao} type="checkbox" checked={selecionado} data-requisito-campo="vinhaca.origemTeorN" onChange={e => mudar({ campos: e.target.checked ? [campoN] : [] })} />Personalizar teor de N</label>}
    {modo.ativo && selecionado && <><CampoDecimal campo="vinhaca.nitrogenioTotalKgNM3" nome="Teor de N da vinhaça (kg N/m³)" valor={vinhaca.nitrogenioTotalKgNM3} pendente recolherInstrucao mensagemAusente="Informe o teor de N ou use Voltar ao valor default." alterar={nitrogenioTotalKgNM3 => alterar({ ...vinhaca, nitrogenioTotalKgNM3, personalizacao: { ...modo, camposConvertidos: [campoN] } })} />
      <BotaoAgricola type="button" aria-label="Voltar ao valor default: teor de N" onClick={() => { mudar({ campos: [] }); selecao.current?.focus(); }}>Voltar ao valor default</BotaoAgricola></>}
    <ResumoVinhaca vinhaca={vinhaca} somenteN />
    <div className="mt-form-grid">
      <CampoDecimal campo="vinhaca.p2o5KgM3" nome="Teor de P₂O₅ (kg/m³)" valor={vinhaca.p2o5KgM3}
        alterar={p2o5KgM3 => alterar({ ...vinhaca, p2o5KgM3 })} />
      <CampoDecimal campo="vinhaca.k2oKgM3" nome="Teor de K₂O (kg/m³)" valor={vinhaca.k2oKgM3}
        alterar={k2oKgM3 => alterar({ ...vinhaca, k2oKgM3 })} />
    </div>
    {(vinhaca.nitrogenioTotalKgNM3 !== undefined || vinhaca.fonte) && <details><summary>Ajuste guardado e origem</summary><p>Teor guardado: {vinhaca.nitrogenioTotalKgNM3 ? `${formatarDecimal(vinhaca.nitrogenioTotalKgNM3)} kg N/m³` : "não informado"}.</p>{vinhaca.fonte && <p>Registro histórico: {textoReferencia(vinhaca.fonte)}</p>}</details>}
  </section>;
}

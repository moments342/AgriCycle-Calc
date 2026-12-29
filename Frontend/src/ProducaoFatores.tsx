import { textoReferencia } from "./textoReferencia";
import { formatarDuasCasas as formatarDecimal } from "./formatacaoTrabalho";
import { useContext, useRef } from "react";
import type { ContextoAmbientalCiclo, ContextoCarbonoCiclo, DocumentoAgricola, Medida } from "./ciclosApi";
import type { ContextoInventario, PersonalizacaoFatores } from "./trabalhoApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { SeletorUnidade } from "./SeletorUnidade";
import { AjudaContextual } from "./AjudaContextual";
import { ContextoEditorParametros, valorParametro } from "./EditorParametros";

export const camposProducao = ["fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"] as const;
type Campo = typeof camposProducao[number];
export function modoProducao(ambiente: ContextoAmbientalCiclo = {}, carbono: ContextoCarbonoCiclo = {}): PersonalizacaoFatores {
  const campos = camposProducao.filter(c => c === "fracaoMateriaSecaManual" ? ambiente[c] !== undefined : carbono[c] !== undefined);
  return ambiente.personalizacaoProducao ?? { ativo: campos.length > 0, campos, camposConvertidos: [...camposProducao] };
}
export function precisaMigrarProducao(doc: DocumentoAgricola) {
  return !doc.contextoAmbiental?.personalizacaoProducao && (doc.contextoAmbiental?.fracaoMateriaSecaManual !== undefined || doc.contextoCarbono?.fracaoCarbonoMateriaSeca !== undefined);
}
export function referenciaMateriaSeca(contexto?: ContextoInventario, culturaCodigo = "") {
  const cultura = contexto?.catalogos.culturas.dados.find(c => c.codigo === culturaCodigo);
  const valor = String(cultura?.parametrosFcr?.fracaoMateriaSeca ?? "");
  return (cultura?.perfilFcr || cultura?.perfil_fcr) && !erroDecimal(valor, { positivo: true, maximo: 1, escala: 18, pendente: true }) ? valor : "";
}
function fracaoDecimal(valor: string, percentual: boolean) {
  const [inteiro, decimal = ""] = valor.split(".");
  const casas = decimal.length + (percentual ? 2 : 0), digitos = (inteiro + decimal).padStart(casas + 1, "0");
  const parteInteira = (casas ? digitos.slice(0, -casas) : digitos).replace(/^0+(?=\d)/, "");
  const parteDecimal = casas ? digitos.slice(-casas).replace(/0+$/, "") : "";
  return parteDecimal ? `${parteInteira}.${parteDecimal}` : parteInteira;
}
export function fracaoEfetivaProducao(campo: Campo, ambiente: ContextoAmbientalCiclo, carbono: ContextoCarbonoCiclo, referencia: string) {
  const modo = modoProducao(ambiente, carbono);
  let medida = campo !== "fracaoCarbonoMateriaSeca" ? ambiente[campo] : carbono[campo];
  const selecionado = modo.ativo && modo.campos.includes(campo);
  if (!selecionado && referencia) return { valor: referencia, origem: campo === "fracaoMateriaSecaManual" ? "Catálogo da Revisão" : "Padrão do método", erro: "" };
  if (!selecionado && campo === "fracaoMateriaSecaManual" && !referencia) medida = ambiente.fracaoMateriaSecaNecessaria;
  const erro = erroDecimal(medida?.valor ?? "", { escala: medida?.escala ?? 6, maximo: medida?.unidade === "%" ? 100 : 1, pendente: true });
  if (erro) return { valor: medida?.valor ?? "", origem: selecionado ? "Ajuste do Ciclo" : "Dado necessário", erro };
  if (Number(medida?.valor) === 0) return referencia
    ? { valor: referencia, origem: "Zero usa a referência", erro: "" }
    : { valor: "", origem: "Dado necessário", erro: "Sem referência para esta cultura, informe matéria seca maior que zero." };
  return { valor: fracaoDecimal(medida?.valor ?? "", medida?.unidade === "%"), origem: selecionado ? "Ajuste do Ciclo" : "Dado necessário", erro: "" };
}
export function ResumoFracoesProducao({ ambiente = {}, carbono = {}, contexto, culturaCodigo, somenteMateriaSeca = false, semReferencia = false }: { somenteMateriaSeca?: boolean; semReferencia?: boolean; ambiente?: ContextoAmbientalCiclo; carbono?: ContextoCarbonoCiclo; contexto?: ContextoInventario; culturaCodigo?: string }) {
  const seca = fracaoEfetivaProducao("fracaoMateriaSecaManual", ambiente, carbono, semReferencia ? "" : referenciaMateriaSeca(contexto, culturaCodigo));
  const c = fracaoEfetivaProducao("fracaoCarbonoMateriaSeca", ambiente, carbono, "0.475");
  return <><p>Matéria seca efetiva: {seca.erro ? "pendente" : `${formatarDecimal(seca.valor)} fração`} · {seca.origem}{seca.erro && ` · ${seca.erro}`}</p>{!somenteMateriaSeca && <p>Carbono efetivo: {c.erro ? "pendente" : `${formatarDecimal(c.valor)} fração`} · {c.origem}{c.erro && ` · ${c.erro}`}</p>}</>;
}
export function ProducaoFatores({ ambiente, carbono = {}, contexto, culturaCodigo, alterar, alterarCarbono }: { ambiente: ContextoAmbientalCiclo; carbono?: ContextoCarbonoCiclo; contexto?: ContextoInventario; culturaCodigo?: string; alterar: (a: ContextoAmbientalCiclo) => void; alterarCarbono?: (c: ContextoCarbonoCiclo) => void }) {
  const { somenteLeitura, orientacao } = useContext(ContextoEditorParametros);
  const modo = modoProducao(ambiente, carbono), selecoes = useRef<Record<string, HTMLInputElement | null>>({});
  const secaCatalogo = referenciaMateriaSeca(contexto, culturaCodigo);
  const referenciaInvalida = orientacao?.destino.campo.includes("fracaoMateriaSecaManual") && /catálogo|referência.*incompleta|incompatível|não tem referência válida/.test(orientacao.motivo);
  const semReferencia = !secaCatalogo || !!referenciaInvalida;
  const fontes = [...new Set([ambiente.origens?.baseProducao, ambiente.origens?.fracaoMateriaSecaManual, carbono.fonteFracaoCarbono].filter(Boolean))];
  function mudar(patch: Partial<PersonalizacaoFatores>) { alterar({ ...ambiente, personalizacaoProducao: { ...modo, camposConvertidos: modo.camposConvertidos ?? [...camposProducao], ...patch } }); }
  function selecionar(campo: Campo, valor: boolean) { mudar({ campos: valor ? [...new Set([...modo.campos, campo])] : modo.campos.filter(c => c !== campo) }); }
  function medida(campo: Campo | "fracaoMateriaSecaNecessaria"): Medida { return (campo !== "fracaoCarbonoMateriaSeca" ? ambiente[campo] : carbono[campo]) ?? { valor: "", unidade: "fracao", escala: 6 }; }
  function informar(campo: Campo | "fracaoMateriaSecaNecessaria", proxima: Medida) {
    if (campo !== "fracaoCarbonoMateriaSeca") alterar({ ...ambiente, [campo]: proxima, personalizacaoProducao: { ...modo, camposConvertidos: [...camposProducao] } });
    else alterarCarbono?.({ ...carbono, [campo]: proxima });
  }
  return <section role="region" aria-label="Fatores de produção" className="mt-factor-block">
    <div className="mt-factor-heading"><strong>Produção e carbono</strong><AjudaContextual sobre="Produção e carbono">A produção é a massa fresca colhida, incluindo água. A fração de matéria seca é a parte que permanece após retirar a água: 0,3 ou 30% significa 300 kg de matéria seca em 1.000 kg colhidos. A fração de carbono indica quanto dessa matéria seca é carbono. O sistema usa referências automáticas; personalize com dados da cultura. Zero retoma a referência quando ela existe. Sem referência válida de matéria seca, informe um valor maior que zero. Desligar guarda seus ajustes.</AjudaContextual></div>
    <fieldset className="mt-production-fields" disabled={somenteLeitura}>
      <label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>
      {camposProducao.map(campo => {
        const seca = campo === "fracaoMateriaSecaManual", nome = seca ? "matéria seca" : "carbono", selecionado = modo.campos.includes(campo), campoEfetivo = seca && semReferencia && !(modo.ativo && selecionado) ? "fracaoMateriaSecaNecessaria" : campo, valor = medida(campoEfetivo), visivel = modo.ativo && selecionado || seca && semReferencia;
        return <div key={campo} className="mt-cycle-context-field">
          {modo.ativo && <label className="mt-check"><input ref={e => { selecoes.current[campo] = e; }} type="checkbox" checked={selecionado} onChange={e => selecionar(campo, e.target.checked)} />Personalizar {nome}</label>}
          {seca && semReferencia && !valor.valor && <p role="status">{culturaCodigo ? "A cultura não tem referência válida de matéria seca. Informe um valor maior que zero." : "Escolha uma cultura no Perfil produtivo para consultar a referência de matéria seca."}</p>}
          {visivel && <><CampoDecimal campo={campoEfetivo} nome={seca ? "Fração de matéria seca" : "Fração de carbono da matéria seca"} valor={valor.valor} escala={valor.escala} unidade={valor.unidade === "%" ? "%" : "fração (adimensional)"} maximo={valor.unidade === "%" ? 100 : 1} positivo={seca && semReferencia} pendente recolherInstrucao mensagemAusente={`Informe ${nome}${seca && semReferencia ? "; não há referência válida." : " ou use Voltar ao valor default."}`} alterar={v => informar(campoEfetivo, { ...valor, valor: v })} />
            <SeletorUnidade rotulo={`Unidade da fração de ${nome}`} campo={`${campoEfetivo}.unidade`} medida={valor} onChange={v => informar(campoEfetivo, v)} />
            {modo.ativo && selecionado && <button type="button" aria-label={`Voltar ao valor default: ${nome}`} onClick={() => { selecionar(campo, false); selecoes.current[campo]?.focus(); }}>Voltar ao valor default</button>}
          </>}
        </div>;
      })}
    </fieldset>
    <ResumoFracoesProducao semReferencia={semReferencia} ambiente={ambiente} carbono={carbono} contexto={contexto} culturaCodigo={culturaCodigo} />
    {(ambiente.fracaoMateriaSecaManual || carbono.fracaoCarbonoMateriaSeca || fontes.length > 0) && <details><summary>Ajustes guardados e origem</summary>
      {ambiente.fracaoMateriaSecaManual && <p>Matéria seca guardada: {valorParametro(ambiente.fracaoMateriaSecaManual, "fração")}.</p>}
      {carbono.fracaoCarbonoMateriaSeca && <p>Carbono guardado: {valorParametro(carbono.fracaoCarbonoMateriaSeca, "fração")}.</p>}
      {fontes.map(fonte => <p key={textoReferencia(fonte)}>Registro histórico: {textoReferencia(fonte)}</p>)}
    </details>}
  </section>;
}

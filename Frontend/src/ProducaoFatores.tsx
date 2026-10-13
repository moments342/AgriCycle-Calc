import { useContext, useRef } from "react";
import type { ContextoAmbientalCiclo, ContextoCarbonoCiclo, DocumentoAgricola, Medida } from "./ciclosApi";
import type { ContextoInventario, PersonalizacaoFatores } from "./trabalhoApi";
import { CampoDecimal, erroDecimal } from "./CampoDecimal";
import { AjudaContextual } from "./AjudaContextual";
import { ContextoEditorParametros } from "./EditorParametros";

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
  if (Number(medida?.valor) === 0) return { valor: referencia, origem: "Zero usa a referência", erro: referencia ? "" : "A cultura não tem referência válida; informe matéria seca maior que zero." };
  return { valor: fracaoDecimal(medida?.valor ?? "", medida?.unidade === "%"), origem: selecionado ? "Ajuste do Ciclo" : "Dado necessário", erro: "" };
}
export function ResumoFracoesProducao({ ambiente = {}, carbono = {}, contexto, culturaCodigo, somenteMateriaSeca = false }: { somenteMateriaSeca?: boolean; ambiente?: ContextoAmbientalCiclo; carbono?: ContextoCarbonoCiclo; contexto?: ContextoInventario; culturaCodigo?: string }) {
  const seca = fracaoEfetivaProducao("fracaoMateriaSecaManual", ambiente, carbono, referenciaMateriaSeca(contexto, culturaCodigo));
  const c = fracaoEfetivaProducao("fracaoCarbonoMateriaSeca", ambiente, carbono, "0.475");
  return <><p>Matéria seca efetiva: {seca.erro ? "pendente" : seca.valor.replace(".", ",")} fração · {seca.origem}{seca.erro && ` · ${seca.erro}`}</p>{!somenteMateriaSeca && <p>Carbono efetivo: {c.erro ? "pendente" : c.valor.replace(".", ",")} fração · {c.origem}{c.erro && ` · ${c.erro}`}</p>}</>;
}
export function ProducaoFatores({ ambiente, carbono = {}, contexto, culturaCodigo, alterar, alterarCarbono }: { ambiente: ContextoAmbientalCiclo; carbono?: ContextoCarbonoCiclo; contexto?: ContextoInventario; culturaCodigo?: string; alterar: (a: ContextoAmbientalCiclo) => void; alterarCarbono?: (c: ContextoCarbonoCiclo) => void }) {
  const { somenteLeitura, orientacao } = useContext(ContextoEditorParametros);
  const modo = modoProducao(ambiente, carbono), selecoes = useRef<Record<string, HTMLInputElement | null>>({});
  const secaCatalogo = referenciaMateriaSeca(contexto, culturaCodigo);
  const referenciaInvalida = orientacao?.destino.campo.includes("fracaoMateriaSecaManual") && /catálogo|referência.*incompleta|incompatível|não tem referência válida/.test(orientacao.motivo);
  const semReferencia = !secaCatalogo || !!referenciaInvalida;
  function mudar(patch: Partial<PersonalizacaoFatores>) { alterar({ ...ambiente, personalizacaoProducao: { ...modo, camposConvertidos: modo.camposConvertidos ?? [...camposProducao], ...patch } }); }
  function selecionar(campo: Campo, valor: boolean) { mudar({ campos: valor ? [...new Set([...modo.campos, campo])] : modo.campos.filter(c => c !== campo) }); }
  function medida(campo: Campo | "fracaoMateriaSecaNecessaria"): Medida { return (campo !== "fracaoCarbonoMateriaSeca" ? ambiente[campo] : carbono[campo]) ?? { valor: "", unidade: "fracao", escala: 6 }; }
  function informar(campo: Campo | "fracaoMateriaSecaNecessaria", proxima: Medida) {
    if (campo !== "fracaoCarbonoMateriaSeca") alterar({ ...ambiente, [campo]: proxima, personalizacaoProducao: { ...modo, camposConvertidos: [...camposProducao] } });
    else alterarCarbono?.({ ...carbono, [campo]: proxima });
  }
  return <section role="region" aria-label="Fatores de produção" className="mt-factor-block">
    <div className="mt-factor-heading"><strong>Produção e carbono</strong><AjudaContextual sobre="Produção e carbono"><span>Declare a massa fresca colhida. A matéria seca vem do catálogo congelado da cultura, quando disponível, e a fração de carbono do método é 0,475.</span><span>Ativar sem selecionar ajustes mantém as referências. Desativar preserva seleção, números, unidades e registros antigos. Apagar um ajuste ativo mantém a pendência até preencher ou voltar ao automático.</span><span>Zero nestas frações retorna à referência existente. Cultura sem referência precisa de matéria seca maior que zero. Fração aceita de zero a um; percentual, de zero a cem.</span></AjudaContextual></div>
    <fieldset className="mt-production-fields" disabled={somenteLeitura}>
      <label className="mt-check"><input data-requisito-campo="baseProducao" type="checkbox" checked={ambiente.baseProducao === "MASSA_FRESCA"} onChange={e => alterar({ ...ambiente, baseProducao: e.target.checked ? "MASSA_FRESCA" : undefined })} />A produção informada corresponde à massa fresca colhida</label>
      <label className="mt-check"><input type="checkbox" checked={modo.ativo} onChange={e => mudar({ ativo: e.target.checked })} />Usar fatores personalizados</label>
      {camposProducao.map(campo => {
        const seca = campo === "fracaoMateriaSecaManual", nome = seca ? "matéria seca" : "carbono", selecionado = modo.campos.includes(campo), campoEfetivo = seca && semReferencia && !(modo.ativo && selecionado) ? "fracaoMateriaSecaNecessaria" : campo, valor = medida(campoEfetivo), visivel = modo.ativo && selecionado || seca && semReferencia;
        return <div key={campo} className="mt-cycle-context-field">
          {modo.ativo && <label className="mt-check"><input ref={e => { selecoes.current[campo] = e; }} type="checkbox" checked={selecionado} onChange={e => selecionar(campo, e.target.checked)} />Personalizar {nome}</label>}
          {seca && semReferencia && <p role="status">A cultura não tem referência válida de matéria seca. Informe este dado necessário, mesmo no modo automático.</p>}
          {visivel && <><CampoDecimal campo={campoEfetivo} nome={seca ? "Fração de matéria seca" : "Fração de carbono da matéria seca"} valor={valor.valor} escala={valor.escala} unidade={valor.unidade === "%" ? "%" : "fração (adimensional)"} maximo={valor.unidade === "%" ? 100 : 1} positivo={seca && semReferencia} pendente recolherInstrucao mensagemAusente={`Informe ${nome}${seca && semReferencia ? "; não há referência válida." : " ou use Voltar ao automático."}`} alterar={v => informar(campoEfetivo, { ...valor, valor: v })} />
            <label>Unidade da fração de {nome}<select data-requisito-campo={`${campoEfetivo}.unidade`} value={valor.unidade} onChange={e => informar(campoEfetivo, { ...valor, unidade: e.target.value })}><option value="fracao">fração</option><option value="%">%</option></select></label>
            {modo.ativo && selecionado && <button type="button" aria-label={`Voltar ao automático: ${nome}`} onClick={() => { selecionar(campo, false); selecoes.current[campo]?.focus(); }}>Voltar ao automático</button>}
          </>}
        </div>;
      })}
    </fieldset>
    <ResumoFracoesProducao ambiente={ambiente} carbono={carbono} contexto={contexto} culturaCodigo={culturaCodigo} />
    {(ambiente.fracaoMateriaSecaManual || carbono.fracaoCarbonoMateriaSeca || ambiente.origens?.baseProducao) && <details><summary>Ajustes guardados e origem</summary><p>Matéria seca guardada: {ambiente.fracaoMateriaSecaManual?.valor?.replace(".", ",") || "não informada"} {ambiente.fracaoMateriaSecaManual?.unidade}. Carbono guardado: {carbono.fracaoCarbonoMateriaSeca?.valor?.replace(".", ",") || "não informado"} {carbono.fracaoCarbonoMateriaSeca?.unidade}.</p>{[ambiente.origens?.baseProducao, ambiente.origens?.fracaoMateriaSecaManual, carbono.fonteFracaoCarbono].filter(Boolean).map((fonte, i) => <p key={i}>Registro histórico: {fonte}</p>)}</details>}
  </section>;
}

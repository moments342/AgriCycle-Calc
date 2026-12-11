import { InputAgricola } from "./ControlesAgricolas";
import { useContext, useId, useState, type ReactNode } from "react";
import { flushSync } from "react-dom";
import { ContextoDuasCasas, formatarDuasCasas } from "./formatacaoTrabalho";

export type RegrasDecimal = { escala?: number; positivo?: boolean; maximo?: number; pendente?: boolean };

/** Valida o texto decimal sem arredondar nem converter ausência em zero. */
export function erroDecimal(valor: string, { escala = 6, positivo = false, maximo, pendente = false }: RegrasDecimal = {}) {
  if (valor === "") return pendente ? "Informe o número; a unidade e a fonte continuam preservadas." : "";
  if (!/^\d+(\.\d+)?$/.test(valor)) return "Informe um número sem sinal, com vírgula ou ponto decimal, sem separador de milhares.";
  const [inteiro, fracao = ""] = valor.split(".");
  if (inteiro.replace(/^0+/, "").length > 18 || fracao.length > escala)
    return `Use até 18 dígitos antes da vírgula e ${escala} casas decimais.`;
  if (positivo && !/[1-9]/.test(valor)) return "Informe um número maior que zero.";
  // Os limites do formulário são inteiros. A comparação textual preserva a precisão do decimal.
  if (maximo !== undefined && (BigInt(inteiro) > BigInt(maximo) || (BigInt(inteiro) === BigInt(maximo) && /[1-9]/.test(fracao))))
    return `Informe ${positivo ? "um número maior que zero e até" : "um número entre zero e"} ${maximo}.`;
  return "";
}

export function CampoDecimal({ nome, valor: informado, alterar, campo, escala = 6, positivo, maximo, pendente, obrigatorio, unidade, descricaoId, recolherInstrucao, mensagemAusente, somenteLeitura, ajuda }: RegrasDecimal & {
  nome: string; valor?: string | null; alterar: (valor: string) => void; campo?: string; obrigatorio?: boolean; unidade?: string; descricaoId?: string; recolherInstrucao?: boolean; mensagemAusente?: string; somenteLeitura?: boolean; ajuda?: ReactNode;
}) {
  const id = useId();
  const [editando, setEditando] = useState(false);
  const duasCasas = useContext(ContextoDuasCasas);
  const valor = informado ?? "";
  const textoOriginal = valor.replace(".", ",");
  const textoFormatado = duasCasas ? formatarDuasCasas(valor) : textoOriginal;
  const erro = valor === "" && pendente && mensagemAusente ? mensagemAusente : erroDecimal(valor, { escala, positivo, maximo, pendente });
  return <div className="mt-decimal">
    {ajuda ? <div className="mt-factor-heading"><label htmlFor={id}>{nome}</label>{ajuda}</div> : <label htmlFor={id}>{nome}</label>}
    <InputAgricola id={id} data-requisito-campo={campo} inputMode="decimal" maxLength={80} required={obrigatorio} disabled={somenteLeitura}
      value={editando || erro ? textoOriginal : textoFormatado} aria-invalid={!!erro || undefined}
      aria-describedby={`${descricaoId ? `${descricaoId} ` : ""}${id}-ajuda${erro ? ` ${id}-erro` : ""}`}
      onFocus={event => {
        if (!erro && textoOriginal !== textoFormatado) {
          flushSync(() => setEditando(true));
          event.currentTarget.select();
        } else setEditando(true);
      }} onBlur={() => setEditando(false)}
      onChange={event => alterar(event.target.value.replace(",", "."))} />
    <div className="mt-field-messages">
      <small id={`${id}-ajuda`}>{unidade && `Unidade: ${unidade}. `}{!recolherInstrucao && <>Use vírgula ou ponto, sem separador de milhares. Até {escala} casas decimais.</>}</small>
      {erro && <small className="mt-field-error" id={`${id}-erro`}>{nome}: {erro}</small>}
    </div>
  </div>;
}

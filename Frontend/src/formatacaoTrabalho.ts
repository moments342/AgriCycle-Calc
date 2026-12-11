import { createContext, useContext } from "react";

export const ContextoDuasCasas = createContext(false);

/** Formatação compacta usada fora dos inventários com Talhões. */
export const formatarDecimal = (valor: string) => valor.replace(/(\.\d*?[1-9])0+$|\.0+$/, "$1").replace(".", ",");

const formatoDecimal = new Intl.NumberFormat("pt-BR", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

/** Arredonda para exibição, preservando a precisão dos decimais recebidos como texto. */
export function formatarDuasCasas(valor?: string | number | null): string {
  if (valor == null || valor === "") return "";
  if (typeof valor === "number") return Number.isFinite(valor) ? formatoDecimal.format(valor) : "";
  const partes = /^([+-]?)(\d+)(?:[.,](\d+))?$/.exec(valor);
  if (!partes) return /^[+-]?\d+(?:\.\d+)?e[+-]?\d+$/i.test(valor) ? formatarDuasCasas(Number(valor)) : valor;
  const [, sinal, inteiro, fracao = ""] = partes;
  const centavos = BigInt(inteiro + fracao.slice(0, 2).padEnd(2, "0")) + (fracao[2] >= "5" ? 1n : 0n);
  return `${sinal === "-" && centavos > 0n ? "-" : ""}${centavos / 100n},${String(centavos % 100n).padStart(2, "0")}`;
}

type Valor = string | number | null | undefined;

export function useDecimalDoInventario(legado = (valor: Valor) => typeof valor === "number" ? valor.toLocaleString("pt-BR") : valor?.replace(".", ",") ?? "") {
  return useContext(ContextoDuasCasas) ? formatarDuasCasas : legado;
}

export function useNumeroDoInventario(minimo: number, maximo: number, ausente = "não disponível") {
  const duasCasas = useContext(ContextoDuasCasas);
  return (valor?: number | null) => typeof valor === "number" && Number.isFinite(valor)
    ? duasCasas ? formatarDuasCasas(valor) : valor.toLocaleString("pt-BR", { minimumFractionDigits: minimo, maximumFractionDigits: maximo })
    : ausente;
}

/** Apresenta uma data civil YYYY-MM-DD sem interpretá-la como instante ou aplicar fuso horário. */
export const dataCivil = (valor: string) => valor.split("-").reverse().join("/");

/** Soma hectares na precisão do cadastro sem perder casas decimais. Vazio ainda é pendência. */
export function somarAreas(valores: readonly string[]): string | null {
  if (valores.some(v => !/^\d+(\.\d{1,6})?$/.test(v))) return null;
  const total = valores.reduce((soma, valor) => {
    const [inteiro, fracao = ""] = valor.split(".");
    return soma + BigInt(inteiro) * 1000000n + BigInt(fracao.padEnd(6, "0"));
  }, 0n);
  return `${total / 1000000n}.${(total % 1000000n).toString().padStart(6, "0")}`;
}

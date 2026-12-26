const cientifico = new Intl.NumberFormat("pt-BR", { notation: "scientific", minimumFractionDigits: 2, maximumFractionDigits: 2 });
const formatoDecimal = new Intl.NumberFormat("pt-BR", { minimumFractionDigits: 2, maximumFractionDigits: 2 });

/** Arredonda para exibição, preservando a precisão dos decimais recebidos como texto. */
export function formatarDuasCasas(valor?: string | number | null): string {
  if (valor == null || valor === "") return "";
  if (typeof valor === "number") {
    if (!Number.isFinite(valor)) return "";
    // Mantém duas casas sem fazer uma emissão pequena parecer zero.
    if (valor !== 0 && Math.abs(valor) < 0.01) return cientifico.format(valor).replace("E", " × 10^");
    return formatoDecimal.format(valor);
  }
  const partes = /^([+-]?)(\d+)(?:[.,](\d+))?$/.exec(valor);
  if (!partes) return /^[+-]?\d+(?:\.\d+)?e[+-]?\d+$/i.test(valor) ? formatarDuasCasas(Number(valor)) : valor;
  const [, sinal, inteiro, fracao = ""] = partes;
  if (BigInt(inteiro) === 0n && fracao.startsWith("00") && /[1-9]/.test(fracao))
    return formatarDuasCasas(Number(valor.replace(",", ".")));
  const centavos = BigInt(inteiro + fracao.slice(0, 2).padEnd(2, "0")) + (fracao[2] >= "5" ? 1n : 0n);
  return `${sinal === "-" && centavos > 0n ? "-" : ""}${centavos / 100n},${String(centavos % 100n).padStart(2, "0")}`;
}

export function formatarResultado(valor?: number | null, ausente = "não disponível") {
  return typeof valor === "number" && Number.isFinite(valor) ? formatarDuasCasas(valor) : ausente;
}

/** Apresenta uma data civil YYYY-MM-DD sem interpretá-la como instante ou aplicar fuso horário. */
export const dataCivil = (valor: string) => valor.split("-").reverse().join("/");

export const normalizarBusca = (texto: string) => texto.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("pt-BR").trim();

/** Soma hectares na precisão do cadastro sem perder casas decimais. Vazio ainda é pendência. */
export function somarAreas(valores: readonly string[]): string | null {
  if (valores.some(v => !/^\d+(\.\d{1,6})?$/.test(v))) return null;
  const total = valores.reduce((soma, valor) => {
    const [inteiro, fracao = ""] = valor.split(".");
    return soma + BigInt(inteiro) * 1000000n + BigInt(fracao.padEnd(6, "0"));
  }, 0n);
  return `${total / 1000000n}.${(total % 1000000n).toString().padStart(6, "0")}`;
}

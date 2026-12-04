/** Preserva os dígitos informados, omitindo somente zeros decimais sem significado. */
export const formatarDecimal = (valor: string) => valor.replace(/(\.\d*?[1-9])0+$|\.0+$/, "$1").replace(".", ",");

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

/** Preserva os dígitos informados, omitindo somente zeros decimais sem significado. */
export const formatarDecimal = (valor: string) => valor.replace(/(\.\d*?[1-9])0+$|\.0+$/, "$1").replace(".", ",");

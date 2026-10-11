/** Preserva os dígitos informados, omitindo somente zeros decimais sem significado. */
export const formatarDecimal = (valor: string) => valor.replace(/(\.\d*?[1-9])0+$|\.0+$/, "$1").replace(".", ",");

/** Apresenta uma data civil YYYY-MM-DD sem interpretá-la como instante ou aplicar fuso horário. */
export const dataCivil = (valor: string) => valor.split("-").reverse().join("/");

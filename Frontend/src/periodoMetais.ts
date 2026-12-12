export function rotuloPeriodoMetais(referencia?: string, curto = false) {
  if (referencia?.includes("/")) return "Ano agrícola " + referencia;
  return (curto ? "Ano " : "Ano de referência: ") + (referencia || "pendente");
}

export function periodoContribuicao(referencia?: string) {
  return referencia ? " · " + rotuloPeriodoMetais(referencia, true) : "";
}

export function formatarAnoMetais(texto: string) {
  const digitos = texto.replace(/\D/g, "").slice(0, 8);
  if (digitos.length < 5 && !/^[0-9]{4}\/$/.test(texto)) return digitos;
  return digitos.slice(0, 4) + "/" + digitos.slice(4);
}

function dataValida(data: string) {
  const dia = new Date(data + "T00:00:00Z");
  return dia.getUTCFullYear() >= 1000 && dia.toISOString().slice(0, 10) === data;
}

export function periodoMetais(inicio = "", fim = "", referencia = "") {
  if (!dataValida(inicio) || !dataValida(fim)) {
    return { sugestao: "", erro: "Preencha as datas de início e fim do Ciclo para confirmar o período." };
  }
  if (fim < inicio) return { sugestao: "", erro: "O fim do Ciclo deve ser igual ou posterior ao início." };
  const anoInicial = inicio.slice(0, 4), anoFinal = fim.slice(0, 4);
  const viradas = Number(anoFinal) - Number(anoInicial);
  // Em datas ISO, comparar mês e dia inclui 28/02 do ano seguinte quando o início é 29/02.
  if (viradas > 1 || (viradas === 1 && fim.slice(5) >= inicio.slice(5))) {
    return { sugestao: "", erro: "O Ciclo pode durar no máximo um ano, contando os dias de início e fim." };
  }

  const sugestao = viradas === 0 ? anoInicial : anoInicial + "/" + anoFinal;
  if (referencia && !/^[1-9]\d{3}(\/[1-9]\d{3})?$/.test(referencia)) {
    return { sugestao, erro: "Use AAAA para o ano civil ou AAAA/AAAA para a safra." };
  }
  const anos = referencia ? referencia.split("/") : [];
  if (anos.length === 2 && Number(anos[1]) !== Number(anos[0]) + 1) {
    return { sugestao, erro: "Informe dois anos consecutivos em ordem crescente." };
  }
  if (!anos.includes(anoInicial) || !anos.includes(anoFinal)) {
    return { sugestao, erro: anoInicial === anoFinal
      ? "Informe " + anoInicial + " ou uma safra que inclua esse ano."
      : "Use a safra " + sugestao + " para incluir as duas datas do Ciclo." };
  }
  return { sugestao, erro: "" };
}

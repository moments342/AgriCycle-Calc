import type { Ciclo, DestinoRequisito } from "./ciclosApi";
import { etapasAgricolas } from "./ciclosApi";
import { rotuloProdutoEntrada } from "./rotulosCatalogos";

/** Usa as pendências do documento salvo; não executa nem antecipa os motores. */
export function localizarPendencia(pendencia: Ciclo["pendencias"][number], ciclo: Ciclo) {
  const destino: DestinoRequisito = { secao: "CULTURA", campo: pendencia.campo, etapaId: null, entradaId: null, talhaoId: null };
  const rotulos: Record<string, string> = { area: ciclo.documento.safra ? "Área cultivada" : "Área do Ciclo",
    producao: ciclo.documento.safra ? "Produtividade do Talhão" : "Produção total colhida", culturaCodigo: "Cultura", periodo: "Período do Ciclo",
    areasTalhoes: "Áreas nos Talhões", talhaoIds: "Talhões participantes", ocupacao: "Ocupação simultânea da área", ocupacoes: "Ocupação simultânea da área" };
  let rotulo = rotulos[pendencia.campo];
  if (ciclo.documento.safra && ["area", "areasTalhoes", "ocupacao", "ocupacoes"].includes(pendencia.campo)) destino.secao = "CONCLUSAO";
  if (!rotulo) {
    destino.etapaId = pendencia.campo.match(/^etapa:([^/]+)/)?.[1] ?? null;
    destino.entradaId = pendencia.campo.match(/(?:^|\/)entrada:([^/]+)/)?.[1] ?? null;
    destino.talhaoId = pendencia.campo.match(/\/talhao:([^/]+)/)?.[1] ?? null;
    const etapa = ciclo.documento.etapas.find(e => e.id === destino.etapaId || (destino.entradaId &&
      [...e.entradas, ...(e.recortes?.flatMap(r => r.entradas) ?? [])].some(i => i.id === destino.entradaId)));
    if (etapa) {
      destino.etapaId = etapa.id;
      if (destino.entradaId) destino.talhaoId = etapa.recortes?.find(r => r.entradas.some(i => i.id === destino.entradaId))?.talhaoId ?? null;
      const entradas = destino.talhaoId ? etapa.recortes?.find(r => r.talhaoId === destino.talhaoId)?.entradas ?? [] : etapa.entradas;
      const entrada = entradas.find(e => e.id === destino.entradaId);
      const nomeEtapa = etapa.nome || etapasAgricolas[etapa.tipo];
      rotulo = entrada ? `${nomeEtapa} · ${rotuloProdutoEntrada(entrada) || `Entrada ${entradas.indexOf(entrada) + 1}`}` : nomeEtapa;
      destino.secao = `ETAPA:${etapa.id}`;
      // A API identifica alguns erros pelo grupo, sem apontar um input específico.
      destino.campo = "";
    } else if (pendencia.campo.startsWith("operacoes")) { rotulo = "Operações e combustíveis"; destino.secao = "OPERACOES"; }
    else if (pendencia.campo.startsWith("residuo")) { rotulo = "Resíduos sólidos"; destino.secao = "RESIDUOS"; }
    else if (pendencia.campo.startsWith("queima")) { rotulo = "Queima de biomassa"; destino.secao = "QUEIMA"; }
    else if (pendencia.campo === "etapas") { rotulo = "Etapas agrícolas"; destino.secao = "ETAPAS"; }
    else if (/^(contexto|erosao|metais)/.test(pendencia.campo)) { rotulo = "Parâmetros ambientais"; destino.secao = "PARAMETROS"; }
    else { rotulo = "Revisão do Ciclo"; destino.secao = "CONCLUSAO"; }
  }
  let mensagem = pendencia.mensagem;
  // Só especifica a mensagem numérica genérica; os demais motivos continuam vindo do servidor.
  if (mensagem.startsWith("Confira o número:") && pendencia.campo === "producao")
    mensagem = ciclo.documento.safra
      ? `Informe a produtividade do Talhão em kg/ha ou t/ha, maior que zero. ${mensagem}`
      : `Informe a produção total colhida em kg ou t, maior que zero. Se o dado estiver em kg/ha, multiplique pela área do Ciclo. ${mensagem}`;
  else if (mensagem.startsWith("Confira o número:") && pendencia.campo === "area")
    mensagem = ciclo.documento.safra
      ? "Confira a área cultivada na revisão do Ciclo e use a área atual do Talhão."
      : `Informe a área ocupada por este Ciclo em hectares (ha), maior que zero. ${mensagem}`;
  return { ...pendencia, mensagem, rotulo, destino };
}

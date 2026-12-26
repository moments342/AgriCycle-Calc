import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { expect, it } from "vitest";
import { CalculosDoCiclo } from "./CalculosDoCiclo";
import { ResumoRequisitosCiclo } from "./ResumoRequisitosCiclo";
import type { Ciclo, RequisitosCalculo } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";

function dadosDaConsulta() {
  const ciclo: Ciclo = {
    id: "c", revisaoId: "r", numero: 1, versao: 2, estado: "RASCUNHO", pendencias: [],
    documento: { schemaVersao: 10, nome: "Milho", culturaCodigo: "maize", dataInicial: "2026-01-01", dataFinal: "2026-06-30", area: { valor: "1", unidade: "ha", escala: 6 }, producao: { valor: "1", unidade: "t", escala: 6 }, talhaoIds: [], etapas: [] },
    pontoRetomada: { subsecao: "CULTURA", versao: 1 }, distribuicaoTerritorial: { situacao: "NAO_APLICAVEL", motivo: "Sem Talhões" },
  };
  const contexto: ContextoInventario = {
    fazenda: { id: "f", projetoId: "p", nome: "Campo", produtor: null, areaTotal: "1", areaProdutiva: "1", arquivado: false, versao: 1, regiao: { id: "r", nome: "Mato Grosso", nivel: "UNIDADE_FEDERATIVA", nomeCanonico: "Mato Grosso", versaoCatalogo: "1" } },
    talhoes: [], fatoresRegionais: {}, condicaoClimatica: null, origemClima: "", versaoRegional: "1", origemFatores: "Referência preservada", catalogos: { culturas: { dados: [] } },
  };
  const dados: RequisitosCalculo = {
    cicloId: "c", revisaoId: "r", cicloVersao: 2, revisaoVersao: 3, schemaVersao: 10, avaliacaoVersao: "requisitos-calculo-v3", somenteLeitura: false, aviso: "", declaracoes: [],
    calculos: [{ motor: "CO2_FOSSIL", nome: "CO₂ fóssil", finalidade: "", cobertura: "DISPONIVEL", aplicabilidade: "APLICAVEL", situacaoDados: "SUFICIENTES", situacaoResultado: "NAO_CALCULADO", motivo: "", dependencias: [], consumidores: [],
      requisitos: ["ETAPA_CO2", "RECORTE_CO2", "APLICACAO_CO2", "CONFIRMACAO_REGIONAL"].map(codigo => ({
        id: codigo, codigo, rotulo: codigo === "CONFIRMACAO_REGIONAL" ? "Uso dos fatores regionais de erosão" : "Declaração de ocorrência", finalidade: "", unidade: "", baseTerritorial: "Ciclo", baseTemporal: "Ciclo", condicao: "", situacao: "DISPONIVEL", motivo: "",
        origem: { tipo: "MANUAL", valor: codigo === "CONFIRMACAO_REGIONAL" ? "true" : "NAO_OCORREU", fonte: "Documento do Ciclo" }, consumidores: [], destino: { secao: "PARAMETROS", campo: "declaracao", etapaId: null, entradaId: null, talhaoId: null },
      })),
    }],
  };
  return { ciclo, contexto, consulta: { dados, erro: "", carregando: false, atualizar: () => undefined }, confirmado: true, aberto: true, somenteLeitura: false, onDestino: async () => undefined, onFechar: () => undefined };
}

it("apresenta declarações de carbono e confirmação regional com rótulos naturais", () => {
  const html = renderToStaticMarkup(createElement(CalculosDoCiclo, dadosDaConsulta()));
  expect(html.match(/<b>Não ocorreu<\/b>/g)).toHaveLength(3);
  expect(html).toContain("<b>Confirmado</b>");
  expect(html).not.toContain("<b>NAO_OCORREU</b>");
  expect(html).not.toContain("<b>true</b>");
  expect(html).not.toContain("Declarações de resíduos sólidos");
  expect(html).not.toContain("seção própria");
});

it("apresenta uma única vez a condição compartilhada com a finalidade e preserva zero", () => {
  const props = dadosDaConsulta();
  const calculo = props.consulta.dados.calculos[0];
  const texto = "Fração efetiva para o cálculo.";
  calculo.requisitos = [{ ...calculo.requisitos[0], codigo: "CARBONO_EFETIVO", finalidade: texto, condicao: texto, motivo: texto,
    origem: { tipo: "MANUAL", valor: "0", fonte: "Dados de campo" } }];
  const html = renderToStaticMarkup(createElement(CalculosDoCiclo, props));
  expect(html.split(texto)).toHaveLength(2);
  expect(html.split("Dados de campo")).toHaveLength(2);
  expect(html).toContain("<b>0,00</b>");
});

it("separa dados preenchidos de um cálculo com erro e mostra a atualização automática", () => {
  const props = dadosDaConsulta();
  props.ciclo.estado = "CONCLUIDO";
  props.consulta.dados.calculos[0].situacaoResultado = "COM_ERRO";
  const consulta = renderToStaticMarkup(createElement(CalculosDoCiclo, props));
  const resumo = renderToStaticMarkup(createElement(ResumoRequisitosCiclo, { ...props, onConsulta: () => undefined }));
  expect(consulta).toContain("atualiza os cálculos automaticamente");
  expect(resumo).toContain("requisitos de dados atendidos");
  for (const html of [consulta, resumo]) {
    expect(html).toContain("a última tentativa teve erro");
    expect(html).not.toMatch(/conclu(ir|são)|reabrir|recalcular/i);
  }
});

it("permite corrigir um requisito pendente com dados agrícolas válidos somente na revisão editável", () => {
  const props = dadosDaConsulta();
  props.ciclo.estado = "CONCLUIDO";
  const calculo = props.consulta.dados.calculos[0];
  calculo.situacaoDados = "PENDENTES";
  calculo.situacaoResultado = "PENDENTE";
  calculo.requisitos[0].situacao = "AUSENTE";
  const resumo = () => renderToStaticMarkup(createElement(ResumoRequisitosCiclo, { ...props, onConsulta: () => undefined }));
  expect(resumo()).toContain("Preencher dado");
  props.consulta.dados.somenteLeitura = true;
  expect(resumo()).not.toContain("Preencher dado");
  expect(resumo()).not.toContain("finalizar o Inventário");
  props.confirmado = false;
  expect(resumo()).not.toContain("pendente de cálculo");
});

it.each(["2026", "2025/2026"])("preserva a referência %s dos metais com a exibição de duas casas decimais", ano => {
  const props = dadosDaConsulta();
  const motor = props.consulta.dados.calculos[0], base = motor.requisitos[0];
  motor.motor = "METAIS_PESADOS";
  motor.nome = "Metais pesados";
  motor.requisitos = [{ ...base, codigo: "ANO_METAIS", rotulo: "Ano de referência dos metais", origem: { ...base.origem, valor: ano } }];
  const html = renderToStaticMarkup(createElement(CalculosDoCiclo, props));
  expect(html).toContain("<b>" + ano + "</b>");
});

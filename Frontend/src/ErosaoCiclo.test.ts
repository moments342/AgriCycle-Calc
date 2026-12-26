import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import { ErosaoCiclo, ResumoErosaoCiclo } from "./ErosaoCiclo";
import { QueimaCicloForm } from "./QueimaCiclo";
import { MetaisCiclo, ResumoMetaisCiclo, TeoresMetaisAplicacao } from "./MetaisCiclo";
import { ResultadoFosforoAgua, ResultadoMetaisPesados } from "./ErosaoResultados";
import { ResultadoMotor } from "./ResultadosCiclo";
import { MotorPreviaCard, OrigemResultado } from "./ResultadosCiclo";
import { ResumoPrevia } from "./ResumoPrevia";
import { resumoGrupoAmbiental } from "./gruposAmbientais";
import type { DocumentoAgricola, EntradaAgricola, MetaisCiclo as MetaisCicloDocumento } from "./ciclosApi";
import type { Inventario } from "./trabalhoApi";
import type { FosforoAguaResultado, MetaisPesadosResultado } from "./types";

const inventario: Inventario = {
  id: "inventario-1", fazendaId: "fazenda-1", projetoId: "projeto-1", nome: "Revisão", arquivado: false, versao: 1,
  bloqueadoParaEdicao: false, rascunhoAtivoId: null, revisaoOficialId: "revisao-1",
  revisao: {
    id: "revisao-1", inventarioId: "inventario-1", numero: 1, estado: "RASCUNHO", nome: "Revisão", dataInicial: "2026-01-01", dataFinal: "2026-12-31", versao: 1, modoTerritorial: "COM_TALHOES",
    contexto: {
      fazenda: { id: "fazenda-1", projetoId: "projeto-1", nome: "Fazenda", produtor: null, areaTotal: "10", areaProdutiva: "10", regiao: { id: "regiao-1", nome: "Região", nivel: "ESTADO", nomeCanonico: "Região", versaoCatalogo: "1" }, arquivado: false, versao: 1 },
      talhoes: [{ id: "talhao-1", fazendaId: "fazenda-1", nome: "Norte", area: "2", versao: 1 }], fatoresRegionais: {}, condicaoClimatica: "WARM", origemClima: "Registro climático", versaoRegional: "1", origemFatores: "Base regional",
      catalogos: { culturas: { dados: [{ codigo: "MILHO", nome: "Milho" }] }, fertilizantes: { dados: [], versao: "1" } },
    },
  },
};

const documento: DocumentoAgricola = {
  schemaVersao: 7, nome: "Ciclo norte", culturaCodigo: "MILHO", dataInicial: "2026-01-01", dataFinal: "2026-12-31",
  area: { valor: "2", unidade: "ha", escala: 6 }, producao: { valor: "6", unidade: "t", escala: 6 }, talhaoIds: ["talhao-1"], etapas: [],
  erosao: { modo: "CONSOLIDADA", consolidada: {
    soloErodidoMedidoKgHaAno: { valor: "1000", unidade: "kg solo/ha/ano", escala: 6 },
    teorFosforoTopsoilKgPKgSolo: { valor: "0.00055", unidade: "kg P/kg solo", escala: 6 },
    origens: { soloErodidoMedidoKgHaAno: "Medição de campo", teorFosforoTopsoilKgPKgSolo: "Laudo de solo" },
  }, recortes: [] },
};

describe("formulários de queima, erosão e fósforo", () => {
  it("não sugere inserir dados de queima ao corrigir uma declaração de não ocorrência", () => {
    const html = renderToStaticMarkup(createElement(QueimaCicloForm, {
      documento: { ...documento, queima: { modo: "CONSOLIDADA", consolidada: {
        id: "queima", declaracao: "NAO_OCORREU", areaQueimadaHa: { valor: "0", unidade: "ha", escala: 6 },
      }, recortes: [] } },
      inventario, alterar: () => undefined,
    }));
    expect(html).toContain("Retirar dados da ocorrência");
    expect(html).not.toContain("Informe a massa seca disponível");
    expect(html).not.toContain("Informe um número maior que zero");
  });

  it("retoma a medição e mantém valor, unidade e fonte no formulário e no resumo", () => {
    const html = renderToStaticMarkup(createElement(ErosaoCiclo, { documento, inventario, alterar: () => undefined }));
    const resumo = renderToStaticMarkup(createElement(ResumoErosaoCiclo, { documento, inventario }));
    expect(html).toContain("Erosão e fósforo para água superficial");
    expect(html).toContain('value="1000,00"');
    expect(html).toContain("kg solo/ha/ano");
    expect(html).toContain("Medição de campo");
    expect(resumo).toContain("1000");
    expect(resumo).toContain("Ajuste ativo");
  });

  it("preserva a escolha distribuída e deixa cada Talhão pendente sem rateio", () => {
    const distribuido: DocumentoAgricola = { ...documento, erosao: { modo: "DISTRIBUIDA", consolidada: null, recortes: [{ talhaoId: "talhao-1", dados: null }] } };
    const html = renderToStaticMarkup(createElement(ErosaoCiclo, { documento: distribuido, inventario, alterar: () => undefined }));
    const resumo = renderToStaticMarkup(createElement(ResumoErosaoCiclo, { documento: distribuido, inventario }));
    expect(html).toContain("Distribuída nos Talhões");
    expect(html).toContain("Erosão em Norte");
    expect(resumo).toContain("Referência indisponível");
    expect(html).toContain("Referências automáticas da Revisão");
  });
});

const fosforo: FosforoAguaResultado = {
  versaoMotor: "fosforo-agua-v1", soloErodidoKgHaAno: 1000, origemSoloErodido: "Medição de campo", teorFosforoTopsoilKgPKgSolo: 0.00055, origemTeorFosforoTopsoil: "Laudo de solo",
  fatorEnriquecimentoFosforo: 1.86, origemFatorEnriquecimentoFosforo: "Metodologia regional", fracaoSoloErodidoChegaRio: 0.2, origemFracaoSoloErodidoChegaRio: "Metodologia regional",
  kErodibilidade: 0.03, lsDeclividade: 1, c1FatorCultura: 1, c2FatorPreparoSolo: 1, fatorPraticaConservacionista: 0.5, rErosividade: 100,
  fosforoAguaKgPHaAno: 0.2046, fosforoAguaKgPTalhaoAno: 0.4092, porToneladaKgP: 0.0682, detalhes: [], alertas: [],
};

describe("resultado de fósforo para água", () => {
  it("apresenta a direção da contribuição para água superficial", () => {
    const html = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "FOSFORO_AGUA", resultado: fosforo, contribuicao: {
      id: "fluxo-p", cicloId: "ciclo-1", snapshotId: "snapshot-p", codigoFluxo: "P_AGUA_SUPERFICIAL", quantidadeAbsoluta: 0.4092,
      unidade: "kg", mapeamento: "ciclo-erosao-fluxo-v1", baseTemporal: "ANUAL", direcao: "SAIDA", natureza: "EMISSAO",
      compartimento: "AGUA", subcompartimento: "SUPERFICIAL", substancia: "P",
    } }));
    expect(html).toContain("Direção: saída para água superficial");
    expect(html).not.toContain("saída para o ar");
  });
  it("publica o exemplo literal anual e suas origens", () => {
    const html = renderToStaticMarkup(createElement(ResultadoFosforoAgua, { resultado: fosforo }));
    expect(html).toContain("0,41 kg P/ano");
    expect(html).toContain("0,07 kg P/t");
    expect(html).toContain("Medição de campo");
    expect(html).toContain("Laudo de solo");
  });

  it("não inventa indicador por tonelada quando o recorte não tem produção", () => {
    const html = renderToStaticMarkup(createElement(ResultadoFosforoAgua, { resultado: { ...fosforo, porToneladaKgP: null } }));
    expect(html).not.toContain("Fósforo por tonelada");
    expect(html).not.toContain("kg P/t");
  });
});

const entrada: EntradaAgricola = {
  id: "entrada-1", produto: "NPK manual", tipo: "FERTILIZANTE_MINERAL", quantidade: { valor: "100", unidade: "kg/ha", escala: 6 }, declaracao: "INFORMADO",
  metais: { teores: { unidade: "mg/kg N", fonte: "Laboratório de metais", valores: { cd: "0", cu: "1", pb: "2", cr: "3", hg: "0", as: "5" } }, fracaoMateriaSeca: { valor: "50", unidade: "%", escala: 6 }, fonteMateriaSeca: "Laudo de matéria seca" },
};

describe("entrada e ciclo de metais", () => {
  it("mantém seis teores e unidades minerais sem inputs de citação ou medidas fora da base", () => {
    const html = renderToStaticMarkup(createElement(TeoresMetaisAplicacao, { item: entrada, alterar: () => undefined }));
    expect(html).toContain("mg/kg N");
    expect(html).toContain("mg/kg P₂O₅");
    expect(html).toContain("mg/kg K₂O");
    expect(html).toContain('value="0,00"');
    expect(html).not.toContain('value="Laboratório de metais"');
    expect(html).not.toContain('value="%"');
    expect(html).not.toContain('value="Laudo de matéria seca"');
  });

  it("retoma a base anual de metais e reutiliza a matéria seca do contexto fresco", () => {
    const metais: MetaisCicloDocumento = { anoReferencia: "2026", baseAnualConfirmada: true, fontePeriodo: "Relatório anual", teoresColheita: { unidade: "mg/kg MS", fonte: "Laudo de colheita", valores: { cd: "0", cu: "1", pb: "2", cr: "3", hg: "4", as: "5" } } };
    const html = renderToStaticMarkup(createElement(MetaisCiclo, { documento: { schemaVersao: 7, metais }, contextoAmbiental: { baseProducao: "MASSA_FRESCA", fracaoMateriaSecaManual: { valor: "0.5", unidade: "fracao", escala: 6 }, origens: { fracaoMateriaSecaManual: "Contexto da cultura" } }, alterar: () => undefined }));
    const resumo = renderToStaticMarkup(createElement(ResumoMetaisCiclo, { metais, contextoAmbiental: { baseProducao: "MASSA_FRESCA" } }));
    expect(html).toContain('value="2026"');
    expect(resumo).toContain("Base anual confirmada");
    expect(resumo).toContain("Relatório anual");
    expect(html).toContain("Matéria seca efetiva: 0,50 fração");
    expect(html).not.toContain("Fonte pendente");
    expect(resumo).toContain("Laudo de colheita");
  });
});

const valoresNegativos = { cd: -0.1, cu: 0, pb: null, cr: null, hg: null, as: null };
const metaisResultado: MetaisPesadosResultado = {
  versaoMotor: "metais-v1", soloErodidoKgHaAno: 1000, origemSoloErodido: "Medição de campo", fatorAcumulacao: 1, origemFatorAcumulacao: "Regional", fatorErosaoAteAgua: 0.2, origemFatorErosaoAteAgua: "Regional",
  fatorPraticaConservacionista: 0.5, rErosividade: 100, kErodibilidade: 0.03, lsDeclividade: 1, c1FatorCultura: 1, c2FatorPreparoSolo: 1,
  teorSoloMgKg: valoresNegativos, erosaoAguaSuperficialMgHaAno: valoresNegativos, erosaoAguaSuperficialKgHaAno: valoresNegativos, erosaoAguaSuperficialKgTalhaoAno: valoresNegativos, erosaoAguaSuperficialPorToneladaKg: valoresNegativos,
  entradaMineralMgHaAno: valoresNegativos, entradaManureMgHaAno: valoresNegativos, rendimentoMateriaSecaKgHaAno: 100, teorCropMgKgMateriaSeca: valoresNegativos, origemTeorCrop: "Laudo de colheita", retiradaColheitaMgHaAno: valoresNegativos,
  soloAgricolaMgHaAno: valoresNegativos, soloAgricolaKgHaAno: valoresNegativos, soloAgricolaKgTalhaoAno: valoresNegativos, soloAgricolaPorToneladaKg: valoresNegativos, detalhes: [], alertas: ["Resultado técnico preservado para revisão."],
};

describe("resultado técnico de metais", () => {
  it("mostra saldo negativo preservado para revisão", () => {
    const html = renderToStaticMarkup(createElement(ResultadoMetaisPesados, { resultado: metaisResultado }));
    expect(html).toContain("-0,10 kg/ano");
    expect(html).toContain("Resultado técnico preservado para revisão.");
  });

  it("mostra água, solo e retirada na seção de resultados do Talhão", () => {
    const html = renderToStaticMarkup(createElement(MotorPreviaCard, { motor: {
      cicloId: "ciclo-1", cicloNumero: 1, cicloNome: "Ciclo norte", motor: "METAIS_PESADOS", situacao: "ATUAL", snapshotAtual: {
        id: "snapshot-metais-recorte", loteId: "lote-1", motor: "METAIS_PESADOS", versaoMotor: "metais-v1", situacao: "ATUAL", instante: "2026-09-18T12:00:00Z",
        contextoRevisao: inventario.revisao.contexto, documento,
        adaptacao: { areaHa: 2, producaoTon: 6 }, resultado: metaisResultado,
        subexecucoes: [{ etapaId: null, talhaoId: "talhao-1", situacao: "ATUAL", erro: null, adaptacao: { areaHa: 2, producaoTon: 6 }, resultado: metaisResultado }],
      },
    }, contribuicoes: [] }));
    expect(html).toContain("Resultados por recorte");
    expect(html).toContain("Erosão para água superficial");
    expect(html).toContain("Saldo no solo agrícola");
    expect(html).toContain("Retirada pela colheita");
  });
});

describe("origens publicadas dos metais", () => {
  it("orienta a conferir a parcela anual só quando dois Ciclos atuais compartilham ano e Talhão", () => {
    function previa(talhao: string, ano: string, situacao = "ATUAL") {
      const motores = ["2025/2026", ano].map((anoReferencia, i) => ({
        cicloId: "ciclo-" + i, cicloNumero: i + 1, cicloNome: i ? "Milho" : "Soja",
        motor: "METAIS_PESADOS" as const, situacao: i ? situacao : "ATUAL",
        snapshotAtual: {
          id: "snapshot-" + i, loteId: "lote-" + i, motor: "METAIS_PESADOS" as const, versaoMotor: "v1", situacao: "ATUAL",
          instante: "2026-09-18T12:00:00Z", contextoRevisao: inventario.revisao.contexto,
          documento: { ...documento, talhaoIds: [i ? talhao : "talhao-1"] },
          adaptacao: { areaHa: 2, producaoTon: 6, anoReferencia },
        },
      }));
      return renderToStaticMarkup(createElement(ResumoPrevia, { nomesMotor: {}, dados: {
        revisaoId: "revisao-1", revisaoVersao: 1, revisao: inventario.revisao, resumoCiclos: [],
        motores, contribuicoes: [], capacidadesNaoIntegradas: [], bloqueiosPublicacao: [],
      } }));
    }
    const mesmoPeriodo = previa("talhao-1", "2025/2026");
    expect(mesmoPeriodo).toContain("Talhão Norte · Ano agrícola 2025/2026");
    expect(mesmoPeriodo).toContain("Ciclos 1 e 2");
    expect(mesmoPeriodo).toContain("erosão");
    expect(previa("talhao-2", "2025/2026")).not.toContain("Ciclos 1 e 2");
    expect(previa("talhao-1", "2026/2027")).not.toContain("Ciclos 1 e 2");
    expect(previa("talhao-1", "2025/2026", "DESATUALIZADO")).not.toContain("Ciclos 1 e 2");
  });

  it("preserva o ano agrícola nos resumos e no detalhe do cálculo", () => {
    const metais = { anoReferencia: "2025/2026", baseAnualConfirmada: true };
    const ciclo = { ...documento, dataInicial: "2026-01-01", dataFinal: "2026-06-30", metais };
    const resumo = renderToStaticMarkup(createElement(ResumoMetaisCiclo, { metais }));
    const origem = renderToStaticMarkup(createElement(OrigemResultado, { snapshot: {
      id: "snapshot-metais", loteId: "lote-1", motor: "METAIS_PESADOS", versaoMotor: "metais-v1", situacao: "ATUAL", instante: "2026-09-18T12:00:00Z",
      contextoRevisao: inventario.revisao.contexto, documento: ciclo, adaptacao: { areaHa: 2, producaoTon: 6, anoReferencia: metais.anoReferencia },
    } }));
    expect(resumoGrupoAmbiental(ciclo, "METAIS")).toContain("Ano agrícola 2025/2026");
    expect(resumo).toContain("Ano agrícola 2025/2026");
    expect(origem).toContain("Ano agrícola 2025/2026");
  });

  it("distingue anos agrícolas com datas idênticas nos subtotais e nas contribuições", () => {
    const contribuicoes = ["2025/2026", "2026/2027"].map((anoReferencia, i) => ({
      id: "fluxo-" + i, cicloId: "ciclo-" + i, codigoFluxo: "CD_AGUA", substancia: "Cd", quantidadeAbsoluta: 0.01,
      unidade: "kg", mapeamento: "metais", baseTemporal: "ANUAL", direcao: "SAIDA", compartimento: "AGUA",
      dataInicial: "2026-02-01", dataFinal: "2026-06-30", anoReferencia,
    }));
    const previa = renderToStaticMarkup(createElement(ResumoPrevia, { nomesMotor: {}, dados: {
      revisaoId: "revisao-1", revisaoVersao: 1, resumoCiclos: [], motores: [], contribuicoes, capacidadesNaoIntegradas: [], bloqueiosPublicacao: [],
      subtotalValidado: contribuicoes.map(c => ({ ...c, contribuicaoIds: [c.id], normalizacoes: [] })),
    } }));
    const resultado = renderToStaticMarkup(createElement(ResultadoMotor, { motor: "METAIS_PESADOS", resultado: metaisResultado, contribuicoes }));
    for (const c of contribuicoes) {
      const ano = "Ano agrícola " + c.anoReferencia;
      expect(previa).toContain("Total Cd · " + ano);
      expect(previa).toContain(ano + " · Contribuição " + c.id);
      expect(resultado).toContain(ano);
    }
  });

  it("expõe base do teor, massa anual e composição NPK na prévia", () => {
    const html = renderToStaticMarkup(createElement(OrigemResultado, { snapshot: {
      id: "snapshot-metais", loteId: "lote-1", motor: "METAIS_PESADOS", versaoMotor: "metais-v1", situacao: "ATUAL", instante: "2026-09-18T12:00:00Z",
      contextoRevisao: inventario.revisao.contexto, documento,
      adaptacao: { areaHa: 2, producaoTon: 6, anoReferencia: "2026", fontePeriodo: "Livro anual de campo", fonteTeorSolo: "Referência fixa SP 35% / MG 65%", fonteTeorColheita: "Laudo da colheita congelado", origensAplicacoes: [{ entradaId: "entrada-1", etapaId: "etapa-1", tipoEntrada: "FERTILIZANTE_MINERAL", produto: "NPK manual", quantidadeNaBaseTeor: 1000, unidadeTeor: "mg/kg N", fonteComposicao: "Laboratório de metais", fonteComposicaoNpk: "Laudo de NPK original", massaMetaisMgAno: { cd: 1.2, cu: 0, pb: null, cr: null, hg: null, as: null } }] },
    } }));
    expect(html).toContain("Livro anual de campo");
    expect(html).toContain("Laudo da colheita congelado");
    expect(html).toContain("Referência fixa SP 35% / MG 65%");
    expect(html).toContain("Ano de referência: 2026");
    expect(html).toContain("Quantidade na base do teor");
    expect(html).toContain("1.000,00 kg N · unidade do teor: mg/kg N");
    expect(html).toContain("Fonte da composição NPK original: Laudo de NPK original");
    expect(html).toContain("Massa de metais da aplicação");
    expect(html).toContain("1,20 mg/ano");
  });
});

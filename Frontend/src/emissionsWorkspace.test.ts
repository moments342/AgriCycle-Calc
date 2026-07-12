import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { act, create, type ReactTestRenderer } from "react-test-renderer";
import { describe, expect, it } from "vitest";
import { EmissoesView } from "./emissionsWorkspace";
import { AVISO_RESIDUOS_SOLIDOS } from "./residuosSolidosIntake";
import type { CadastroEmissao } from "./types";

describe("workspace de emissoes", () => {
  it("usa o catalogo compartilhado no formulario de amonia", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-amonia",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "AMONIA_BR",
      estado: "PRONTO_PARA_CALCULO",
      status: "ATIVO",
      resultado: null,
    };

    const html = renderToStaticMarkup(createElement(EmissoesView, {
      token: "token",
      fazendas: [],
      talhoes: [],
      cadastros: [cadastro],
      fertilizantes: [
        { nome: "Urea", fracaoNitrogenio: 0.45, fracaoP2o5: 0, fracaoK2o: 0, fonte: "MAPA" },
        { nome: "Di-Ammonium Phosphate (DAP)", fracaoNitrogenio: 0.17, fracaoP2o5: 0.45, fracaoK2o: 0, fonte: "MAPA" },
      ],
      onChange: async () => undefined,
    }));

    expect(html).toContain("Di-Ammonium Phosphate (DAP)");
    expect(html).toContain("Unspecified / composicao manual");
    expect(html).toContain("N (%) do catalogo");
    expect(html).toContain("P2O5 (%) do catalogo");
    expect(html).toContain("K2O (%) do catalogo");
    expect(html).toContain("readonly");
    expect(html).toContain('readonly="" value="0"');
  });

  it("renderiza o formulario declarado e o aviso de que nao ha calculo LCI", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-1",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-11",
      tipoCalculo: "RESIDUOS_SOLIDOS",
      estado: "DADO_DECLARADO",
      status: "ATIVO",
      entradaResiduosSolidos: {
        tipoResiduo: "Embalagens contaminadas",
        quantidadeKgHa: 12.5,
        tratamentoOuDestino: "Logistica reversa",
        observacoes: null,
      },
      resultado: null,
    };
    const html = renderToStaticMarkup(
      createElement(EmissoesView, {
        token: "token",
        fazendas: [],
        talhoes: [],
        cadastros: [cadastro],
        onChange: async () => undefined,
      }),
    );

    expect(html).toContain("Tipo de residuo solido");
    expect(html).toContain("Quantidade (kg/ha)");
    expect(html).toContain("Destino ou tratamento");
    expect(html).toContain("Observacao tecnica");
    expect(html).toContain("Registrar dado de residuos solidos");
    expect(html).toContain("Embalagens contaminadas");
    expect(html).toContain(AVISO_RESIDUOS_SOLIDOS);
  });

  it("renderiza formulario e inventario calculado de operacoes agricolas", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-operacoes",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "CALCULADO",
      status: "ATIVO",
      resultado: {
        id: "resultado-1",
        tipoCalculo: "OPERACOES_AGRICOLAS",
        versaoMotor: "operacoes-agricolas-br-v1",
        operacoesAgricolas: {
          versaoMotor: "operacoes-agricolas-br-v1",
          modoEntrada: "RESUMIDO",
          dieselKgHa: 68,
          biodieselKgHa: 17.6,
          dieselKgPorKgProduto: 0.0068,
          biodieselKgPorKgProduto: 0.00176,
          produtividadeKgHa: 10000,
          consumos: [],
          emissoes: [],
          detalhes: [],
          alertas: [],
        },
        statusCalculo: "CALCULADO",
        detalhes: [],
        alertas: [],
      },
    };
    const html = renderToStaticMarkup(
      createElement(EmissoesView, {
        token: "token",
        fazendas: [],
        talhoes: [],
        cadastros: [cadastro],
        onChange: async () => undefined,
      }),
    );

    expect(html).toContain("Modo de entrada");
    expect(html).toContain("Consumo total de combustivel (L/ha)");
    expect(html).toContain("Mistura de biodiesel (%)");
    expect(html).toContain("Diesel: 68 kg/ha");
    expect(html).toContain("Biodiesel: 17,6 kg/ha");
  });

  it("renderiza controles condicionais e acoes do modo detalhado", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-detalhado",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "PRONTO_PARA_CALCULO",
      status: "ATIVO",
      entradaOperacoesAgricolas: {
        combustivelTotalLHa: null,
        fracaoBiodiesel: null,
        operacoes: [
          {
            nomeOperacao: "Plantio",
            tier: "TIER_2",
            consumoCombustivel: 20,
            unidadeConsumo: "L_H",
            rendimentoOperacional: 2,
            unidadeRendimento: "HA_H",
            fracaoBiodiesel: 0.15,
            fatorAlocacao: 1,
            alvoAlocacao: null,
            anosOperacao: null,
            equipamento: null,
          },
        ],
        alocacao: null,
      },
      resultado: null,
    };
    const html = renderToStaticMarkup(
      createElement(EmissoesView, {
        token: "token",
        fazendas: [],
        talhoes: [],
        cadastros: [cadastro],
        onChange: async () => undefined,
      }),
    );

    expect(html).toContain("Detalhado por operacao");
    expect(html).toContain("Nome da operacao");
    expect(html).toContain("Rendimento operacional");
    expect(html).toContain("Unidade do rendimento");
    expect(html).toContain("Adicionar operacao");
    expect(html).toContain("Remover");
  });

  it("troca o modo e adiciona, remove e configura operacoes pela EmissoesView", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-interativo",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-12",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "RASCUNHO",
      status: "ATIVO",
      resultado: null,
    };
    let renderer!: ReactTestRenderer;
    act(() => {
      renderer = create(createElement(EmissoesView, {
        token: "token",
        fazendas: [],
        talhoes: [],
        cadastros: [cadastro],
        onChange: async () => undefined,
      }));
    });

    const modo = renderer.root.findAllByType("select").find((select) => select.props.value === "RESUMIDO");
    act(() => modo?.props.onChange({ target: { value: "DETALHADO" } }));

    const botao = (texto: string) => renderer.root.findAllByType("button")
      .find((item) => item.children.join("") === texto);
    expect(renderer.root.findAllByType("button").filter((item) => item.children.join("") === "Remover")).toHaveLength(1);

    act(() => botao("Adicionar operacao")?.props.onClick());
    expect(renderer.root.findAllByType("button").filter((item) => item.children.join("") === "Remover")).toHaveLength(2);

    act(() => botao("Remover")?.props.onClick());
    expect(renderer.root.findAllByType("button").filter((item) => item.children.join("") === "Remover")).toHaveLength(1);

    const unidadeConsumo = renderer.root.findAllByType("select").find((select) => select.props.value === "L_HA");
    act(() => unidadeConsumo?.props.onChange({ target: { value: "L_H" } }));
    expect(renderer.root.findAllByType("span").some((span) => span.children.join("") === "Rendimento operacional")).toBe(true);
  });

  it("ativa o modo avancado e gerencia culturas da alocacao", () => {
    const cadastro: CadastroEmissao = {
      id: "cadastro-alocacao",
      fazendaId: "fazenda-1",
      fazendaNome: "Fazenda",
      talhaoId: "talhao-1",
      talhaoNome: "Talhao",
      dataReferencia: "2026-07-13",
      tipoCalculo: "OPERACOES_AGRICOLAS",
      estado: "RASCUNHO",
      status: "ATIVO",
      resultado: null,
    };
    let renderer!: ReactTestRenderer;
    act(() => {
      renderer = create(createElement(EmissoesView, {
        token: "token",
        fazendas: [],
        talhoes: [],
        cadastros: [cadastro],
        onChange: async () => undefined,
      }));
    });

    const selecionar = (valorAtual: string, novoValor: string) => {
      const select = renderer.root.findAllByType("select").find((item) => item.props.value === valorAtual);
      act(() => select?.props.onChange({ target: { value: novoValor } }));
    };
    selecionar("RESUMIDO", "DETALHADO");
    selecionar("SIMPLES", "AVANCADA");

    const textos = renderer.root.findAllByType("span").map((span) => span.children.join(""));
    expect(textos).toContain("Anos do sistema");
    expect(textos).toContain("Tratamento da carga");
    expect(textos).toContain("Cultura de alocacao");

    const botoes = () => renderer.root.findAllByType("button");
    const botao = (texto: string) => botoes().find((item) => item.children.join("") === texto);
    act(() => botao("Adicionar cultura")?.props.onClick());
    expect(botoes().filter((item) => item.children.join("") === "Remover cultura")).toHaveLength(2);
    act(() => botao("Remover cultura")?.props.onClick());
    expect(botoes().filter((item) => item.children.join("") === "Remover cultura")).toHaveLength(1);
  });
});

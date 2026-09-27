import { useEffect, useState, type SetStateAction } from "react";
import { api } from "./api";
import { aplicarComposicaoCatalogada, encontrarComposicaoCatalogada, type ComposicaoFertilizante } from "./fertilizantesCatalog";
import {
  CATEGORIAS_FATOR_EMISSAO_BIOMASSA,
  TIPOS_RESIDUO_BIOMASSA,
} from "./biomassaQueimadaIntake";
import {
  CULTURAS_FCR_CARBON_UPTAKE,
} from "./carbonUptakeIntake";
import { createInitialEmissionIntakes, EMISSION_CALCULATION_MODULES, getEmissionCalculationModule, submitEmissionCalculation } from "./emissionsWorkspaceCatalog";
import type { EmissionIntakes } from "./emissionsWorkspaceCatalog";
import type { Co2FossilIntake } from "./co2FossilIntake";
import type { FosforoAguaIntake } from "./fosforoAguaIntake";
import type { LucBrlucIntake } from "./lucBrlucIntake";
import type { MetaisPesadosIntake, MetaisPesadosValoresIntake } from "./metaisPesadosIntake";
import {
  CULTURAS_FCR_N2O_AR,
  TIPOS_RESIDUO_COMBUSTAO_N2O_AR,
  TIPOS_SOLO_ORGANICO_N2O_AR,
} from "./n2oArIntake";
import {
  CULTURAS_FCR_NITRATE_LEACHING,
  TIPOS_RESIDUO_COMBUSTAO_NITRATE_LEACHING,
} from "./nitrateLeachingIntake";
import {
  adicionarAplicacaoPestLci,
  atualizarAplicacaoPestLci,
  atualizarDistribuicaoInicialPestLci,
  atualizarEmissoesSecundariasPestLci,
  removerAplicacaoPestLci,
  TIPOS_CATALOGO_PESTICIDA_PESTLCI,
} from "./pesticidasPestLciIntake";
import type {
  AmoniaIntake,
  CondicaoClimatica,
  GrupoAnimal,
  GrupoFertilizante,
  TipoManure,
  UnidadeAplicacao,
} from "./amoniaIntake";
import type { BiomassaQueimadaIntake, CategoriaFatorEmissaoBiomassa, TipoResiduoBiomassa } from "./biomassaQueimadaIntake";
import type { CarbonUptakeIntake, CulturaFcrCarbonUptake } from "./carbonUptakeIntake";
import type { CulturaFcrN2OAr, N2OArIntake, TipoResiduoCombustaoN2OAr, TipoSoloOrganicoN2OAr } from "./n2oArIntake";
import type { CulturaFcrNitrateLeaching, NitrateLeachingIntake, TipoResiduoCombustaoNitrateLeaching } from "./nitrateLeachingIntake";
import type { No2Intake } from "./no2Intake";
import {
  adicionarLinhaAlocacao,
  adicionarOperacaoAgricola,
  atualizarLinhaAlocacao,
  atualizarOperacaoAgricola,
  removerLinhaAlocacao,
  removerOperacaoAgricola,
} from "./operacoesAgricolasIntake";
import type {
  ModoEntradaOperacoesAgricolas,
  ModoAlocacaoOperacoes,
  OperacoesAgricolasIntake,
  TierOperacaoAgricola,
  TratamentoCargaAlocacao,
  UnidadeConsumoCombustivel,
  UnidadeRendimentoOperacional,
} from "./operacoesAgricolasIntake";
import type {
  PesticidasPestLciIntake,
  TipoCatalogoPesticidaPestLci,
} from "./pesticidasPestLciIntake";
import { AVISO_RESIDUOS_SOLIDOS, type ResiduosSolidosIntake } from "./residuosSolidosIntake";
import type { CadastroEmissao, Fazenda, Talhao, TipoCalculoEmissao } from "./types";

type SelectOption<T extends string> = { value: T; label: string };

const CONDICOES_CLIMATICAS: SelectOption<CondicaoClimatica>[] = [
  { value: "COOL", label: "Frio" },
  { value: "TEMPERATE", label: "Temperado" },
  { value: "WARM", label: "Quente" },
];

const GRUPOS_FERTILIZANTE: SelectOption<GrupoFertilizante>[] = [
  { value: "UREA", label: "Ureia" },
  { value: "AMMONIUM_NITRATE_AN", label: "Nitrato de amonio" },
  { value: "AMMONIUM_PHOSPHATE_AP", label: "Fosfato de amonio" },
  { value: "AMMONIUM_SULPHATE_AS", label: "Sulfato de amonio" },
  { value: "CALCIUM_AMMONIUM_NITRATE_CAN", label: "Nitrato de calcio e amonio" },
  { value: "NPK_FERTILIZER", label: "NPK" },
  { value: "NP_FERTILIZER", label: "NP" },
  { value: "NK_FERTILIZER", label: "NK" },
  { value: "N_SOLUTIONS", label: "Solucoes nitrogenadas" },
  { value: "ANHYDROUS_AMMONIA", label: "Amonia anidra" },
  { value: "OTHER_STRAIGHT_COMPOUNDS", label: "Outros compostos" },
];

const UNIDADES_FERTILIZANTE: SelectOption<UnidadeAplicacao>[] = [
  { value: "KG_HA", label: "kg/ha" },
  { value: "L_HA", label: "L/ha" },
];

const GRUPOS_ANIMAIS: SelectOption<GrupoAnimal>[] = [
  { value: "CATTLE", label: "Bovinos" },
  { value: "PIGS", label: "Suinos" },
  { value: "POULTRY", label: "Aves" },
];

const TIPOS_MANURE: Array<SelectOption<TipoManure> & { grupoAnimal: GrupoAnimal }> = [
  { grupoAnimal: "CATTLE", value: "LIQUID_MANURE", label: "Dejeto liquido" },
  { grupoAnimal: "CATTLE", value: "LOW_EXCREMENT_LIQUID_MANURE", label: "Dejeto liquido baixo excremento" },
  { grupoAnimal: "CATTLE", value: "STAPLE_MANURE", label: "Esterco empilhado" },
  { grupoAnimal: "CATTLE", value: "SOLID_MANURE_FORM_LOOSE_HOUSING", label: "Esterco solido alojamento livre" },
  { grupoAnimal: "PIGS", value: "LIQUID_MANURE", label: "Dejeto liquido" },
  { grupoAnimal: "PIGS", value: "SOLID_MANURE", label: "Esterco solido" },
  { grupoAnimal: "POULTRY", value: "BROILER_MANURE", label: "Cama de frango" },
  { grupoAnimal: "POULTRY", value: "LAYING_HEN_MANURE", label: "Dejeto de poedeiras" },
  { grupoAnimal: "POULTRY", value: "LAYING_HEN_LITTER", label: "Cama de poedeiras" },
  { grupoAnimal: "POULTRY", value: "DRIED_POULTRY_LITTER", label: "Cama de aves seca" },
];

const UNIDADES_MANURE: SelectOption<UnidadeAplicacao>[] = [
  { value: "KG_HA", label: "kg/ha" },
  { value: "TON_HA", label: "t/ha" },
  { value: "L_HA", label: "L/ha" },
  { value: "M3_HA", label: "m3/ha" },
];

const UNIDADES_VINHACA: SelectOption<UnidadeAplicacao>[] = [
  { value: "M3_HA", label: "m3/ha" },
  { value: "L_HA", label: "L/ha" },
  { value: "MM_LAMINA", label: "mm lamina" },
];

const METAIS_PESADOS_CAMPOS: Array<{ key: keyof MetaisPesadosValoresIntake; label: string }> = [
  { key: "cd", label: "Cd" },
  { key: "cu", label: "Cu" },
  { key: "pb", label: "Pb" },
  { key: "cr", label: "Cr" },
  { key: "hg", label: "Hg" },
  { key: "as", label: "As" },
];

function updateEmissionIntake<T extends TipoCalculoEmissao>(
  setIntakes: React.Dispatch<SetStateAction<EmissionIntakes>>,
  tipo: T,
) {
  return (update: SetStateAction<EmissionIntakes[T]>) => {
    setIntakes((state) => ({
      ...state,
      [tipo]: typeof update === "function"
        ? (update as (current: EmissionIntakes[T]) => EmissionIntakes[T])(state[tipo])
        : update,
    }));
  };
}

function EmissoesView({ token, fazendas, talhoes, cadastros, fertilizantes = [], onChange }: { token: string; fazendas: Fazenda[]; talhoes: Talhao[]; cadastros: CadastroEmissao[]; fertilizantes?: ComposicaoFertilizante[]; onChange: () => Promise<void> }) {
  const cadastroInicial = cadastros[0] ?? null;
  const [talhaoId, setTalhaoId] = useState("");
  const [dataReferencia, setDataReferencia] = useState(() => new Date().toISOString().slice(0, 10));
  const [tipoCalculo, setTipoCalculo] = useState<TipoCalculoEmissao>(cadastroInicial?.tipoCalculo ?? "AMONIA_BR");
  const [cadastro, setCadastro] = useState<CadastroEmissao | null>(cadastroInicial);
  const [intakes, setIntakes] = useState<EmissionIntakes>(() => createInitialEmissionIntakes(cadastroInicial));
  const [erro, setErro] = useState("");

  useEffect(() => {
    if (!talhaoId && talhoes[0]) setTalhaoId(talhoes[0].id);
  }, [talhoes]);

  async function iniciar() {
    if (!talhaoId) return;
    try {
      setErro("");
      const novoCadastro = await api.criarCadastro(token, { talhaoId, dataReferencia });
      setCadastro(novoCadastro);
      setIntakes(createInitialEmissionIntakes());
      await onChange();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Não foi possível iniciar o cadastro. Confira sua conexão e tente novamente.");
    }
  }

  async function salvarECalcular(event: React.FormEvent) {
    event.preventDefault();
    if (!cadastro) return;
    try {
      setErro("");
      const resultado = await submitEmissionCalculation(token, cadastro.id, tipoCalculo, intakes);
      if (!resultado.ok) {
        setErro(resultado.error);
        return;
      }
      setCadastro(resultado.cadastro);
      await onChange();
    } catch (error) {
      setErro(error instanceof Error ? error.message : "Não foi possível confirmar o cálculo. Confira os dados e tente novamente.");
    }
  }

  const talhoesDisponiveis = talhoes.filter((talhao) => fazendas.some((fazenda) => fazenda.id === talhao.fazendaId));
  const moduloSelecionado = getEmissionCalculationModule(tipoCalculo);
  const nomeCalculoSelecionado = moduloSelecionado.label;

  return (
    <section>
      <Header title="Calculos ambientais" subtitle="Inicie um cadastro e calcule o bloco ambiental desejado." />
      {erro && <p className="error">{erro}</p>}
      {talhoesDisponiveis.length === 0 ? (
        <div className="empty">Crie uma fazenda e pelo menos um talhao antes de iniciar emissoes.</div>
      ) : (
        <div className="panel form-grid">
          <h2>Iniciar cadastro</h2>
          <label>
            <span>Talhao</span>
            <select value={talhaoId} onChange={(event) => setTalhaoId(event.target.value)}>
              {talhoesDisponiveis.map((talhao) => <option key={talhao.id} value={talhao.id}>{talhao.nome} | {talhao.culturaNome}</option>)}
            </select>
          </label>
          <label>
            <span>Data de referencia</span>
            <input type="date" value={dataReferencia} onChange={(event) => setDataReferencia(event.target.value)} />
          </label>
          <label>
            <span>Calculo</span>
            <select value={tipoCalculo} onChange={(event) => setTipoCalculo(event.target.value as TipoCalculoEmissao)}>
              {EMISSION_CALCULATION_MODULES.map((module) => <option key={module.tipo} value={module.tipo}>{module.label}</option>)}
            </select>
          </label>
          <button className="primary-button" type="button" onClick={iniciar}>Iniciar cadastro</button>
        </div>
      )}

      {cadastro && (
        <form className="panel" onSubmit={salvarECalcular}>
          <h2>Entrada de {nomeCalculoSelecionado}</h2>
          <EmissionCalculationForm tipoCalculo={tipoCalculo} intakes={intakes} setIntakes={setIntakes} fertilizantes={fertilizantes} />
          <div className="actions">
            <button className="primary-button">{moduloSelecionado.actionLabel ?? `Salvar e calcular ${nomeCalculoSelecionado}`}</button>
          </div>
        </form>
      )}

      <div className="panel">
        <h2>Resultados</h2>
        <div className="table-list">
          {cadastros.map((item) => (
            <article key={item.id}>
              <strong>{item.fazendaNome} | {item.talhaoNome}</strong>
              <span>{item.dataReferencia} | {item.estado}</span>
              <EmissionResultSummary cadastro={item} />
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}

type EmissionCalculationFormProps = {
  tipoCalculo: TipoCalculoEmissao;
  intakes: EmissionIntakes;
  setIntakes: React.Dispatch<SetStateAction<EmissionIntakes>>;
  fertilizantes: ComposicaoFertilizante[];
};

type EmissionIntakeSetter<T extends TipoCalculoEmissao> = React.Dispatch<SetStateAction<EmissionIntakes[T]>>;

type EmissionFormModule<T extends TipoCalculoEmissao> = {
  render: (intake: EmissionIntakes[T], setIntake: EmissionIntakeSetter<T>, fertilizantes: ComposicaoFertilizante[]) => React.ReactNode;
};

const EMISSION_FORM_MODULES = {
  AMONIA_BR: { render: renderAmoniaForm },
  CARBON_UPTAKE: { render: renderCarbonUptakeForm },
  CO2_FOSSIL: { render: renderCo2FossilForm },
  BIOMASSA_QUEIMADA: { render: renderBiomassaQueimadaForm },
  FOSFORO_AGUA: { render: renderFosforoAguaForm },
  LUC_BRLUC: { render: renderLucBrlucForm },
  N2O_AR: { render: renderN2OArForm },
  NITRATE_LEACHING: { render: renderNitrateLeachingForm },
  NO2: { render: renderNo2Form },
  OPERACOES_AGRICOLAS: { render: renderOperacoesAgricolasForm },
  PESTICIDAS_PESTLCI: { render: renderPesticidasPestLciForm },
  RESIDUOS_SOLIDOS: { render: renderResiduosSolidosForm },
  METAIS_PESADOS: { render: renderMetaisPesadosForm },
} satisfies { [T in TipoCalculoEmissao]: EmissionFormModule<T> };

function EmissionCalculationForm({ tipoCalculo, intakes, setIntakes, fertilizantes }: EmissionCalculationFormProps) {
  const render = EMISSION_FORM_MODULES[tipoCalculo].render as unknown as (
    intake: never,
    setIntake: React.Dispatch<SetStateAction<never>>,
    fertilizantes: ComposicaoFertilizante[],
  ) => React.ReactNode;
  const setIntake = updateEmissionIntake(setIntakes, tipoCalculo) as unknown as React.Dispatch<SetStateAction<never>>;

  return <>{render(intakes[tipoCalculo] as never, setIntake, fertilizantes)}</>;
}

function renderAmoniaForm(intake: AmoniaIntake, setIntake: React.Dispatch<SetStateAction<AmoniaIntake>>, fertilizantes: ComposicaoFertilizante[]) {
  const fertilizante = intake.fertilizantesMinerais[0];
  const composicaoFertilizante = encontrarComposicaoCatalogada(fertilizantes, fertilizante.fertilizante);
  const dejeto = intake.dejetosAnimais[0];
  const vinhaca = intake.vinhacas[0];
  const tiposManureDisponiveis = TIPOS_MANURE.filter((option) => option.grupoAnimal === dejeto.grupoAnimal);
  return (
    <>
          <div className="question-grid">
            <label>
              <span>Condicao climatica</span>
              <select
                value={intake.contexto.condicaoClimatica}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    contexto: { ...state.contexto, condicaoClimatica: event.target.value as CondicaoClimatica },
                  }))
                }
              >
                {CONDICOES_CLIMATICAS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="pH do solo"
              value={intake.contexto.phSolo}
              onChange={(phSolo) => setIntake((state) => ({ ...state, contexto: { ...state.contexto, phSolo } }))}
            />
          </div>

          <h3>Fertilizantes minerais</h3>
          <div className="question-grid">
            {fertilizantes.length > 0 ? (
              <label>
                <span>Fertilizante aplicado</span>
                <select
                  value={composicaoFertilizante?.nome ?? "__CUSTOM__"}
                  onChange={(event) =>
                    setIntake((state) => {
                      const atual = state.fertilizantesMinerais[0];
                      const composicao = fertilizantes.find((item) => item.nome === event.target.value);
                      return {
                        ...state,
                        fertilizantesMinerais: [composicao
                          ? aplicarComposicaoCatalogada(atual, composicao)
                          : {
                              ...atual,
                              fertilizante: "Unspecified",
                              percentualN: null,
                              percentualP2o5: null,
                              percentualK2o: null,
                            }],
                      };
                    })
                  }
                >
                  {fertilizantes.map((item) => <option key={item.nome} value={item.nome}>{item.nome}</option>)}
                  <option value="__CUSTOM__">Unspecified / composicao manual</option>
                </select>
              </label>
            ) : (
              <Input
                label="Fertilizante aplicado"
                value={fertilizante.fertilizante}
                onChange={(fertilizanteAplicado) =>
                  setIntake((state) => ({
                    ...state,
                    fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], fertilizante: fertilizanteAplicado }],
                  }))
                }
              />
            )}
            <label>
              <span>Grupo de calculo</span>
              <select
                value={fertilizante.grupoCalculo}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], grupoCalculo: event.target.value as GrupoFertilizante }],
                  }))
                }
              >
                {GRUPOS_FERTILIZANTE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="Quantidade"
              value={fertilizante.quantidade}
              required={false}
              onChange={(quantidade) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], quantidade }],
                }))
              }
            />
            <label>
              <span>Unidade</span>
              <select
                value={fertilizante.unidade}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], unidade: event.target.value as UnidadeAplicacao }],
                  }))
                }
              >
                {UNIDADES_FERTILIZANTE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label={composicaoFertilizante ? "N (%) do catalogo" : "N (%) da composicao manual"}
              value={fertilizante.percentualN ?? 0}
              readOnly={Boolean(composicaoFertilizante)}
              onChange={(percentualN) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], percentualN }],
                }))
              }
            />
            <NumberInput
              label={composicaoFertilizante ? "P2O5 (%) do catalogo" : "P2O5 (%) da composicao manual"}
              value={fertilizante.percentualP2o5 ?? 0}
              readOnly={Boolean(composicaoFertilizante)}
              onChange={(percentualP2o5) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], percentualP2o5 }],
                }))
              }
            />
            <NumberInput
              label={composicaoFertilizante ? "K2O (%) do catalogo" : "K2O (%) da composicao manual"}
              value={fertilizante.percentualK2o ?? 0}
              readOnly={Boolean(composicaoFertilizante)}
              onChange={(percentualK2o) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], percentualK2o }],
                }))
              }
            />
            <OptionalNumberInput
              label="Densidade se L/ha (kg/m3)"
              value={fertilizante.densidadeKgM3}
              onChange={(densidadeKgM3) =>
                setIntake((state) => ({
                  ...state,
                  fertilizantesMinerais: [{ ...state.fertilizantesMinerais[0], densidadeKgM3 }],
                }))
              }
            />
          </div>

          <h3>Dejetos animais</h3>
          <div className="question-grid">
            <label>
              <span>Grupo animal</span>
              <select
                value={dejeto.grupoAnimal}
                onChange={(event) =>
                  setIntake((state) => {
                    const grupoAnimal = event.target.value as GrupoAnimal;
                    const tipo = TIPOS_MANURE.find((option) => option.grupoAnimal === grupoAnimal)?.value ?? state.dejetosAnimais[0].tipo;
                    return {
                      ...state,
                      dejetosAnimais: [{ ...state.dejetosAnimais[0], grupoAnimal, tipo }],
                    };
                  })
                }
              >
                {GRUPOS_ANIMAIS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <label>
              <span>Tipo</span>
              <select
                value={dejeto.tipo}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    dejetosAnimais: [{ ...state.dejetosAnimais[0], tipo: event.target.value as TipoManure }],
                  }))
                }
              >
                {tiposManureDisponiveis.map((option) => <option key={`${option.grupoAnimal}-${option.value}`} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <NumberInput
              label="Quantidade"
              value={dejeto.quantidade}
              required={false}
              onChange={(quantidade) =>
                setIntake((state) => ({
                  ...state,
                  dejetosAnimais: [{ ...state.dejetosAnimais[0], quantidade }],
                }))
              }
            />
            <label>
              <span>Unidade</span>
              <select
                value={dejeto.unidade}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    dejetosAnimais: [{ ...state.dejetosAnimais[0], unidade: event.target.value as UnidadeAplicacao }],
                  }))
                }
              >
                {UNIDADES_MANURE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <OptionalNumberInput
              label="Densidade (kg/m3)"
              value={dejeto.densidadeKgM3}
              onChange={(densidadeKgM3) =>
                setIntake((state) => ({
                  ...state,
                  dejetosAnimais: [{ ...state.dejetosAnimais[0], densidadeKgM3 }],
                }))
              }
            />
            <NumberInput
              label="Fator sazonal (%)"
              value={dejeto.fatorSazonalPercentual ?? 100}
              onChange={(fatorSazonalPercentual) =>
                setIntake((state) => ({
                  ...state,
                  dejetosAnimais: [{ ...state.dejetosAnimais[0], fatorSazonalPercentual }],
                }))
              }
            />
          </div>

          <h3>Vinhaca</h3>
          <div className="question-grid">
            <NumberInput
              label="Volume"
              value={vinhaca.volume}
              required={false}
              onChange={(volume) =>
                setIntake((state) => ({
                  ...state,
                  vinhacas: [{ ...state.vinhacas[0], volume }],
                }))
              }
            />
            <label>
              <span>Unidade</span>
              <select
                value={vinhaca.unidade}
                onChange={(event) =>
                  setIntake((state) => ({
                    ...state,
                    vinhacas: [{ ...state.vinhacas[0], unidade: event.target.value as UnidadeAplicacao }],
                  }))
                }
              >
                {UNIDADES_VINHACA.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
              </select>
            </label>
            <OptionalNumberInput
              label="N total opcional (kg N/m3)"
              value={vinhaca.nitrogenioTotalKgNM3}
              onChange={(nitrogenioTotalKgNM3) =>
                setIntake((state) => ({
                  ...state,
                  vinhacas: [{ ...state.vinhacas[0], nitrogenioTotalKgNM3 }],
                }))
              }
            />
          </div>
    </>
  );
}

function renderResiduosSolidosForm(
  intake: ResiduosSolidosIntake,
  setIntake: React.Dispatch<SetStateAction<ResiduosSolidosIntake>>,
) {
  return (
    <>
      <div className="question-grid">
        <Input
          label="Tipo de residuo solido"
          value={intake.tipoResiduo}
          onChange={(tipoResiduo) => setIntake((state) => ({ ...state, tipoResiduo }))}
        />
        <NumberInput
          label="Quantidade (kg/ha)"
          value={intake.quantidadeKgHa}
          onChange={(quantidadeKgHa) => setIntake((state) => ({ ...state, quantidadeKgHa }))}
        />
        <Input
          label="Destino ou tratamento"
          value={intake.tratamentoOuDestino}
          onChange={(tratamentoOuDestino) => setIntake((state) => ({ ...state, tratamentoOuDestino }))}
        />
        <Input
          label="Observacao tecnica"
          value={intake.observacoes}
          onChange={(observacoes) => setIntake((state) => ({ ...state, observacoes }))}
          required={false}
        />
      </div>
      <p className="empty">{AVISO_RESIDUOS_SOLIDOS}</p>
    </>
  );
}

function renderCarbonUptakeForm(carbonIntake: CarbonUptakeIntake, setCarbonIntake: React.Dispatch<SetStateAction<CarbonUptakeIntake>>) {
  return (
    <>
              <div className="question-grid">
                <label>
                  <span>Cultura FCR</span>
                  <select
                    value={carbonIntake.culturaFcr ?? ""}
                    onChange={(event) =>
                      setCarbonIntake((state) => ({
                        ...state,
                        culturaFcr: event.target.value === "" ? null : event.target.value as CulturaFcrCarbonUptake,
                      }))
                    }
                  >
                    <option value="">Usar cultura do talhao</option>
                    {CULTURAS_FCR_CARBON_UPTAKE.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <NumberInput
                  label="Rendimento fresco (kg/ha)"
                  value={carbonIntake.rendimentoFrescoKgHa}
                  onChange={(rendimentoFrescoKgHa) => setCarbonIntake((state) => ({ ...state, rendimentoFrescoKgHa }))}
                />
                <OptionalNumberInput
                  label="Fracao materia seca"
                  value={carbonIntake.fracaoMateriaSecaManual}
                  onChange={(fracaoMateriaSecaManual) => setCarbonIntake((state) => ({ ...state, fracaoMateriaSecaManual }))}
                />
                <OptionalNumberInput
                  label="Fracao carbono"
                  value={carbonIntake.fracaoCarbonoMateriaSeca}
                  onChange={(fracaoCarbonoMateriaSeca) => setCarbonIntake((state) => ({ ...state, fracaoCarbonoMateriaSeca }))}
                />
              </div>
    </>
  );
}

function renderCo2FossilForm(co2FossilIntake: Co2FossilIntake, setCo2FossilIntake: React.Dispatch<SetStateAction<Co2FossilIntake>>) {
  return (
    <>
              <div className="question-grid">
                <NumberInput
                  label="Calcario nao dolomitico (kg)"
                  value={co2FossilIntake.calcarioNaoDolomiticoKg}
                  required={false}
                  onChange={(calcarioNaoDolomiticoKg) =>
                    setCo2FossilIntake((state) => ({ ...state, calcarioNaoDolomiticoKg }))
                  }
                />
                <NumberInput
                  label="Calcario dolomitico (kg)"
                  value={co2FossilIntake.calcarioDolomiticoKg}
                  required={false}
                  onChange={(calcarioDolomiticoKg) =>
                    setCo2FossilIntake((state) => ({ ...state, calcarioDolomiticoKg }))
                  }
                />
                <NumberInput
                  label="Ureia (kg)"
                  value={co2FossilIntake.ureiaKg}
                  required={false}
                  onChange={(ureiaKg) => setCo2FossilIntake((state) => ({ ...state, ureiaKg }))}
                />
                <NumberInput
                  label="UAN (kg)"
                  value={co2FossilIntake.uanKg}
                  required={false}
                  onChange={(uanKg) => setCo2FossilIntake((state) => ({ ...state, uanKg }))}
                />
                <NumberInput
                  label="UAS (kg)"
                  value={co2FossilIntake.uasKg}
                  required={false}
                  onChange={(uasKg) => setCo2FossilIntake((state) => ({ ...state, uasKg }))}
                />
              </div>
    </>
  );
}

function renderBiomassaQueimadaForm(biomassaQueimadaIntake: BiomassaQueimadaIntake, setBiomassaQueimadaIntake: React.Dispatch<SetStateAction<BiomassaQueimadaIntake>>) {
  return (
    <>
              <div className="question-grid">
                <NumberInput
                  label="Area queimada (ha)"
                  value={biomassaQueimadaIntake.areaQueimadaHa}
                  onChange={(areaQueimadaHa) =>
                    setBiomassaQueimadaIntake((state) => ({ ...state, areaQueimadaHa }))
                  }
                />
                <NumberInput
                  label="Massa seca disponivel (kg/ha)"
                  value={biomassaQueimadaIntake.massaCombustivelKgHa}
                  onChange={(massaCombustivelKgHa) =>
                    setBiomassaQueimadaIntake((state) => ({ ...state, massaCombustivelKgHa }))
                  }
                />
                <label>
                  <span>Tipo de residuo</span>
                  <select
                    value={biomassaQueimadaIntake.tipoResiduo}
                    onChange={(event) =>
                      setBiomassaQueimadaIntake((state) => ({
                        ...state,
                        tipoResiduo: event.target.value as TipoResiduoBiomassa,
                      }))
                    }
                  >
                    {TIPOS_RESIDUO_BIOMASSA.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <label>
                  <span>Categoria de fator</span>
                  <select
                    value={biomassaQueimadaIntake.categoriaFatorEmissao}
                    onChange={(event) =>
                      setBiomassaQueimadaIntake((state) => ({
                        ...state,
                        categoriaFatorEmissao: event.target.value as CategoriaFatorEmissaoBiomassa,
                      }))
                    }
                  >
                    {CATEGORIAS_FATOR_EMISSAO_BIOMASSA.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
              </div>
    </>
  );
}

function renderFosforoAguaForm(fosforoAguaIntake: FosforoAguaIntake, setFosforoAguaIntake: React.Dispatch<SetStateAction<FosforoAguaIntake>>) {
  return (
    <>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Solo erodido medido (kg/ha*ano)"
                  value={fosforoAguaIntake.soloErodidoMedidoKgHaAno}
                  onChange={(soloErodidoMedidoKgHaAno) =>
                    setFosforoAguaIntake((state) => ({ ...state, soloErodidoMedidoKgHaAno }))
                  }
                />
                <OptionalNumberInput
                  label="Teor P topsoil (kg P/kg solo)"
                  value={fosforoAguaIntake.teorFosforoTopsoilKgPKgSolo}
                  onChange={(teorFosforoTopsoilKgPKgSolo) =>
                    setFosforoAguaIntake((state) => ({ ...state, teorFosforoTopsoilKgPKgSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Fator enriquecimento P"
                  value={fosforoAguaIntake.fatorEnriquecimentoFosforo}
                  onChange={(fatorEnriquecimentoFosforo) =>
                    setFosforoAguaIntake((state) => ({ ...state, fatorEnriquecimentoFosforo }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao chega ao rio"
                  value={fosforoAguaIntake.fracaoSoloErodidoChegaRio}
                  onChange={(fracaoSoloErodidoChegaRio) =>
                    setFosforoAguaIntake((state) => ({ ...state, fracaoSoloErodidoChegaRio }))
                  }
                />
                <label>
                  <span>Mesorregiao</span>
                  <input
                    value={fosforoAguaIntake.unidadeTerritorialRegional}
                    onChange={(event) =>
                      setFosforoAguaIntake((state) => ({ ...state, unidadeTerritorialRegional: event.target.value }))
                    }
                  />
                </label>
                <OptionalNumberInput
                  label="K erodibilidade"
                  value={fosforoAguaIntake.kErodibilidade}
                  onChange={(kErodibilidade) =>
                    setFosforoAguaIntake((state) => ({ ...state, kErodibilidade }))
                  }
                />
                <OptionalNumberInput
                  label="LS declividade"
                  value={fosforoAguaIntake.lsDeclividade}
                  onChange={(lsDeclividade) =>
                    setFosforoAguaIntake((state) => ({ ...state, lsDeclividade }))
                  }
                />
                <OptionalNumberInput
                  label="C1 cultura"
                  value={fosforoAguaIntake.c1FatorCultura}
                  onChange={(c1FatorCultura) =>
                    setFosforoAguaIntake((state) => ({ ...state, c1FatorCultura }))
                  }
                />
                <OptionalNumberInput
                  label="C2 preparo solo"
                  value={fosforoAguaIntake.c2FatorPreparoSolo}
                  onChange={(c2FatorPreparoSolo) =>
                    setFosforoAguaIntake((state) => ({ ...state, c2FatorPreparoSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Pratica conservacionista"
                  value={fosforoAguaIntake.fatorPraticaConservacionista}
                  onChange={(fatorPraticaConservacionista) =>
                    setFosforoAguaIntake((state) => ({ ...state, fatorPraticaConservacionista }))
                  }
                />
                <OptionalNumberInput
                  label="R erosividade"
                  value={fosforoAguaIntake.rErosividade}
                  onChange={(rErosividade) =>
                    setFosforoAguaIntake((state) => ({ ...state, rErosividade }))
                  }
                />
              </div>
    </>
  );
}

function renderLucBrlucForm(lucBrlucIntake: LucBrlucIntake, setLucBrlucIntake: React.Dispatch<SetStateAction<LucBrlucIntake>>) {
  return (
    <>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Taxa LUC (tCO2/ha*ano)"
                  value={lucBrlucIntake.emissaoLucTco2HaAno}
                  onChange={(emissaoLucTco2HaAno) =>
                    setLucBrlucIntake((state) => ({ ...state, emissaoLucTco2HaAno }))
                  }
                />
                <label>
                  <span>Fonte LUC</span>
                  <input
                    value={lucBrlucIntake.fonteLuc}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, fonteLuc: event.target.value }))}
                  />
                </label>
                <label>
                  <span>Periodo BRLUC</span>
                  <input
                    value={lucBrlucIntake.periodoBrluc}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, periodoBrluc: event.target.value }))}
                  />
                </label>
                <label>
                  <span>Produto agricola</span>
                  <input
                    value={lucBrlucIntake.produtoAgricola}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, produtoAgricola: event.target.value }))}
                  />
                </label>
                <label>
                  <span>Geografia BRLUC</span>
                  <input
                    value={lucBrlucIntake.geografiaBrluc}
                    onChange={(event) => setLucBrlucIntake((state) => ({ ...state, geografiaBrluc: event.target.value }))}
                  />
                </label>
              </div>
    </>
  );
}

function renderN2OArForm(n2oArIntake: N2OArIntake, setN2OArIntake: React.Dispatch<SetStateAction<N2OArIntake>>) {
  return (
    <>
              <h3>Nitrogenio aplicado e residuos</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N fertilizantes minerais (kg N)"
                  value={n2oArIntake.nitrogenioFertilizantesMineraisKgN}
                  onChange={(nitrogenioFertilizantesMineraisKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioFertilizantesMineraisKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N fontes organicas (kg N)"
                  value={n2oArIntake.nitrogenioFontesOrganicasKgN}
                  onChange={(nitrogenioFontesOrganicasKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioFontesOrganicasKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N residuos cultura direto (kg N)"
                  value={n2oArIntake.nitrogenioResiduosCulturaKgN}
                  onChange={(nitrogenioResiduosCulturaKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioResiduosCulturaKgN }))
                  }
                />
                <label>
                  <span>Cultura FCR</span>
                  <select
                    value={n2oArIntake.culturaFcr ?? ""}
                    onChange={(event) =>
                      setN2OArIntake((state) => ({
                        ...state,
                        culturaFcr: event.target.value === "" ? null : (event.target.value as CulturaFcrN2OAr),
                      }))
                    }
                  >
                    <option value="">Usar cultura do talhao</option>
                    {CULTURAS_FCR_N2O_AR.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Rendimento fresco (kg/ha)"
                  value={n2oArIntake.rendimentoFrescoKgHa}
                  onChange={(rendimentoFrescoKgHa) =>
                    setN2OArIntake((state) => ({ ...state, rendimentoFrescoKgHa }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao materia seca manual"
                  value={n2oArIntake.fracaoMateriaSecaManual}
                  onChange={(fracaoMateriaSecaManual) =>
                    setN2OArIntake((state) => ({ ...state, fracaoMateriaSecaManual }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao residuos removida"
                  value={n2oArIntake.fracaoResiduosRemovida}
                  onChange={(fracaoResiduosRemovida) =>
                    setN2OArIntake((state) => ({ ...state, fracaoResiduosRemovida }))
                  }
                />
                <OptionalNumberInput
                  label="Area queimada (ha)"
                  value={n2oArIntake.areaQueimadaHa}
                  onChange={(areaQueimadaHa) =>
                    setN2OArIntake((state) => ({ ...state, areaQueimadaHa }))
                  }
                />
                <OptionalNumberInput
                  label="Hectares produtivos"
                  value={n2oArIntake.hectaresProdutivos}
                  onChange={(hectaresProdutivos) =>
                    setN2OArIntake((state) => ({ ...state, hectaresProdutivos }))
                  }
                />
                <label>
                  <span>Residuo queimado</span>
                  <select
                    value={n2oArIntake.tipoResiduoQueimado ?? ""}
                    onChange={(event) =>
                      setN2OArIntake((state) => ({
                        ...state,
                        tipoResiduoQueimado: event.target.value === "" ? null : (event.target.value as TipoResiduoCombustaoN2OAr),
                      }))
                    }
                  >
                    <option value="">Sem queima no FCR</option>
                    {TIPOS_RESIDUO_COMBUSTAO_N2O_AR.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Fracao area renovada"
                  value={n2oArIntake.fracaoAreaRenovadaAnualmente}
                  onChange={(fracaoAreaRenovadaAnualmente) =>
                    setN2OArIntake((state) => ({ ...state, fracaoAreaRenovadaAnualmente }))
                  }
                />
              </div>

              <h3>Solo organico, FSOM e pastejo</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Perda carbono solo (t C)"
                  value={n2oArIntake.perdaCarbonoSoloTC}
                  onChange={(perdaCarbonoSoloTC) =>
                    setN2OArIntake((state) => ({ ...state, perdaCarbonoSoloTC }))
                  }
                />
                <OptionalNumberInput
                  label="Relacao C/N materia organica"
                  value={n2oArIntake.relacaoCnMateriaOrganicaSolo}
                  onChange={(relacaoCnMateriaOrganicaSolo) =>
                    setN2OArIntake((state) => ({ ...state, relacaoCnMateriaOrganicaSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Area solo organico (ha)"
                  value={n2oArIntake.areaSoloOrganicoHa}
                  onChange={(areaSoloOrganicoHa) =>
                    setN2OArIntake((state) => ({ ...state, areaSoloOrganicoHa }))
                  }
                />
                <label>
                  <span>Tipo solo organico</span>
                  <select
                    value={n2oArIntake.tipoSoloOrganico ?? "SELECT"}
                    onChange={(event) =>
                      setN2OArIntake((state) => ({ ...state, tipoSoloOrganico: event.target.value as TipoSoloOrganicoN2OAr }))
                    }
                  >
                    {TIPOS_SOLO_ORGANICO_N2O_AR.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="N pastejo CPP (kg N)"
                  value={n2oArIntake.nitrogenioUrinaEstercoCppKgN}
                  onChange={(nitrogenioUrinaEstercoCppKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioUrinaEstercoCppKgN }))
                  }
                />
                <OptionalNumberInput
                  label="N pastejo SO (kg N)"
                  value={n2oArIntake.nitrogenioUrinaEstercoSoKgN}
                  onChange={(nitrogenioUrinaEstercoSoKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioUrinaEstercoSoKgN }))
                  }
                />
              </div>

              <h3>Emissao indireta</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="NH3 mineral (kg NH3)"
                  value={n2oArIntake.emissaoNh3MineralKg}
                  onChange={(emissaoNh3MineralKg) =>
                    setN2OArIntake((state) => ({ ...state, emissaoNh3MineralKg }))
                  }
                />
                <OptionalNumberInput
                  label="NH3 organico/vinhaca (kg NH3)"
                  value={n2oArIntake.emissaoNh3OrganicoVinhacaKg}
                  onChange={(emissaoNh3OrganicoVinhacaKg) =>
                    setN2OArIntake((state) => ({ ...state, emissaoNh3OrganicoVinhacaKg }))
                  }
                />
                <OptionalNumberInput
                  label="N orgânico aplicado para volatilização (kg N, opcional)"
                  value={n2oArIntake.nitrogenioOrganicoAplicadoParaVolatilizacaoKgN}
                  onChange={(nitrogenioOrganicoAplicadoParaVolatilizacaoKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioOrganicoAplicadoParaVolatilizacaoKgN }))
                  }
                />
                <p>Se preenchido, deve repetir o total de N das fontes orgânicas. Deixe vazio para usar esse total automaticamente.</p>
                <OptionalNumberInput
                  label="N pastejo indireto (kg N)"
                  value={n2oArIntake.nitrogenioPastejoIndiretoKgN}
                  onChange={(nitrogenioPastejoIndiretoKgN) =>
                    setN2OArIntake((state) => ({ ...state, nitrogenioPastejoIndiretoKgN }))
                  }
                />
                <OptionalNumberInput
                  label="Nitrato lixiviado total (kg NO3)"
                  value={n2oArIntake.nitratoLixiviadoTotalKgNo3}
                  onChange={(nitratoLixiviadoTotalKgNo3) =>
                    setN2OArIntake((state) => ({ ...state, nitratoLixiviadoTotalKgNo3 }))
                  }
                />
              </div>
    </>
  );
}

function renderNitrateLeachingForm(nitrateLeachingIntake: NitrateLeachingIntake, setNitrateLeachingIntake: React.Dispatch<SetStateAction<NitrateLeachingIntake>>) {
  return (
    <>
              <h3>Lixiviacao direta</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Irrigacao (mm/ano)"
                  value={nitrateLeachingIntake.irrigacaoMmAno}
                  onChange={(irrigacaoMmAno) =>
                    setNitrateLeachingIntake((state) => ({ ...state, irrigacaoMmAno }))
                  }
                />
                <OptionalNumberInput
                  label="Precipitacao (mm/ano)"
                  value={nitrateLeachingIntake.precipitacaoMmAno}
                  onChange={(precipitacaoMmAno) =>
                    setNitrateLeachingIntake((state) => ({ ...state, precipitacaoMmAno }))
                  }
                />
                <label>
                  <span>Mesorregiao</span>
                  <input
                    value={nitrateLeachingIntake.unidadeTerritorialRegional}
                    onChange={(event) =>
                      setNitrateLeachingIntake((state) => ({ ...state, unidadeTerritorialRegional: event.target.value }))
                    }
                  />
                </label>
                <OptionalNumberInput
                  label="Argila (%)"
                  value={nitrateLeachingIntake.teorArgilaPercentual}
                  onChange={(teorArgilaPercentual) =>
                    setNitrateLeachingIntake((state) => ({ ...state, teorArgilaPercentual }))
                  }
                />
                <OptionalNumberInput
                  label="Profundidade raiz (m)"
                  value={nitrateLeachingIntake.profundidadeRaizM}
                  onChange={(profundidadeRaizM) =>
                    setNitrateLeachingIntake((state) => ({ ...state, profundidadeRaizM }))
                  }
                />
                <OptionalNumberInput
                  label="C organico solo"
                  value={nitrateLeachingIntake.carbonoOrganicoSolo}
                  onChange={(carbonoOrganicoSolo) =>
                    setNitrateLeachingIntake((state) => ({ ...state, carbonoOrganicoSolo }))
                  }
                />
                <OptionalNumberInput
                  label="N absorvido cultura (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioAbsorvidoCulturaKgNHa}
                  onChange={(nitrogenioAbsorvidoCulturaKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioAbsorvidoCulturaKgNHa }))
                  }
                />
              </div>

              <h3>Suprimento de nitrogenio</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="S manual (kg N/ha)"
                  value={nitrateLeachingIntake.suprimentoNitrogenioManualKgNHa}
                  onChange={(suprimentoNitrogenioManualKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, suprimentoNitrogenioManualKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="N mineral (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioMineralKgNHa}
                  onChange={(nitrogenioMineralKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioMineralKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino liquido (kg N/ha)"
                  value={nitrateLeachingIntake.cattleLiquidManureKgNHa}
                  onChange={(cattleLiquidManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino slurry (kg N/ha)"
                  value={nitrateLeachingIntake.cattleSlurryKgNHa}
                  onChange={(cattleSlurryKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleSlurryKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino empilhado (kg N/ha)"
                  value={nitrateLeachingIntake.cattleStapleManureKgNHa}
                  onChange={(cattleStapleManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleStapleManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino loose housing (kg N/ha)"
                  value={nitrateLeachingIntake.cattleLooseHousingManureKgNHa}
                  onChange={(cattleLooseHousingManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, cattleLooseHousingManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama poedeiras (kg N/ha)"
                  value={nitrateLeachingIntake.layingHenLitterKgNHa}
                  onChange={(layingHenLitterKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, layingHenLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama frango (kg N/ha)"
                  value={nitrateLeachingIntake.broilerLitterKgNHa}
                  onChange={(broilerLitterKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, broilerLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Dejeto poedeiras (kg N/ha)"
                  value={nitrateLeachingIntake.layingHenManureKgNHa}
                  onChange={(layingHenManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, layingHenManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino liquido (kg N/ha)"
                  value={nitrateLeachingIntake.pigLiquidManureKgNHa}
                  onChange={(pigLiquidManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, pigLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino solido (kg N/ha)"
                  value={nitrateLeachingIntake.pigSolidManureKgNHa}
                  onChange={(pigSolidManureKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, pigSolidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama pullets (kg N/ha)"
                  value={nitrateLeachingIntake.pulletLitterKgNHa}
                  onChange={(pulletLitterKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, pulletLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Filter cake (kg N/ha)"
                  value={nitrateLeachingIntake.filterCakeKgNHa}
                  onChange={(filterCakeKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, filterCakeKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Vinhaca (kg N/ha)"
                  value={nitrateLeachingIntake.vinhacaKgNHa}
                  onChange={(vinhacaKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, vinhacaKgNHa }))
                  }
                />
              </div>

              <h3>Residuos, pastejo e solo</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N pastejo (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioPastejoKgNHa}
                  onChange={(nitrogenioPastejoKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioPastejoKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="N residuos cultura direto (kg N/ha)"
                  value={nitrateLeachingIntake.nitrogenioResiduosCulturaKgNHa}
                  onChange={(nitrogenioResiduosCulturaKgNHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, nitrogenioResiduosCulturaKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Perda carbono solo (t C)"
                  value={nitrateLeachingIntake.perdaCarbonoSoloTC}
                  onChange={(perdaCarbonoSoloTC) =>
                    setNitrateLeachingIntake((state) => ({ ...state, perdaCarbonoSoloTC }))
                  }
                />
                <OptionalNumberInput
                  label="Relacao C/N materia organica"
                  value={nitrateLeachingIntake.relacaoCnMateriaOrganicaSolo}
                  onChange={(relacaoCnMateriaOrganicaSolo) =>
                    setNitrateLeachingIntake((state) => ({ ...state, relacaoCnMateriaOrganicaSolo }))
                  }
                />
              </div>

              <h3>Residuos de cultura calculados</h3>
              <div className="question-grid">
                <label>
                  <span>Cultura para residuos</span>
                  <select
                    value={nitrateLeachingIntake.culturaFcr ?? ""}
                    onChange={(event) =>
                      setNitrateLeachingIntake((state) => ({
                        ...state,
                        culturaFcr: event.target.value === "" ? null : (event.target.value as CulturaFcrNitrateLeaching),
                      }))
                    }
                  >
                    <option value="">Usar cultura do talhao</option>
                    {CULTURAS_FCR_NITRATE_LEACHING.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Rendimento fresco (kg/ha)"
                  value={nitrateLeachingIntake.rendimentoFrescoKgHa}
                  onChange={(rendimentoFrescoKgHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, rendimentoFrescoKgHa }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao materia seca manual"
                  value={nitrateLeachingIntake.fracaoMateriaSecaManual}
                  onChange={(fracaoMateriaSecaManual) =>
                    setNitrateLeachingIntake((state) => ({ ...state, fracaoMateriaSecaManual }))
                  }
                />
                <OptionalNumberInput
                  label="Fracao residuos removida"
                  value={nitrateLeachingIntake.fracaoResiduosRemovida}
                  onChange={(fracaoResiduosRemovida) =>
                    setNitrateLeachingIntake((state) => ({ ...state, fracaoResiduosRemovida }))
                  }
                />
                <OptionalNumberInput
                  label="Area queimada (ha)"
                  value={nitrateLeachingIntake.areaQueimadaHa}
                  onChange={(areaQueimadaHa) =>
                    setNitrateLeachingIntake((state) => ({ ...state, areaQueimadaHa }))
                  }
                />
                <OptionalNumberInput
                  label="Hectares produtivos"
                  value={nitrateLeachingIntake.hectaresProdutivos}
                  onChange={(hectaresProdutivos) =>
                    setNitrateLeachingIntake((state) => ({ ...state, hectaresProdutivos }))
                  }
                />
                <label>
                  <span>Residuo queimado</span>
                  <select
                    value={nitrateLeachingIntake.tipoResiduoQueimado ?? ""}
                    onChange={(event) =>
                      setNitrateLeachingIntake((state) => ({
                        ...state,
                        tipoResiduoQueimado: event.target.value === "" ? null : (event.target.value as TipoResiduoCombustaoNitrateLeaching),
                      }))
                    }
                  >
                    <option value="">Sem queima nos residuos</option>
                    {TIPOS_RESIDUO_COMBUSTAO_NITRATE_LEACHING.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                  </select>
                </label>
                <OptionalNumberInput
                  label="Fracao area renovada"
                  value={nitrateLeachingIntake.fracaoAreaRenovadaAnualmente}
                  onChange={(fracaoAreaRenovadaAnualmente) =>
                    setNitrateLeachingIntake((state) => ({ ...state, fracaoAreaRenovadaAnualmente }))
                  }
                />
              </div>
    </>
  );
}

function renderNo2Form(no2Intake: No2Intake, setNo2Intake: React.Dispatch<SetStateAction<No2Intake>>) {
  return (
    <>
              <h3>N aplicado no campo</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N mineral (kg N/ha)"
                  value={no2Intake.nitrogenioMineralKgNHa}
                  onChange={(nitrogenioMineralKgNHa) =>
                    setNo2Intake((state) => ({ ...state, nitrogenioMineralKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino liquido (kg N/ha)"
                  value={no2Intake.cattleLiquidManureKgNHa}
                  onChange={(cattleLiquidManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino slurry (kg N/ha)"
                  value={no2Intake.cattleSlurryKgNHa}
                  onChange={(cattleSlurryKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleSlurryKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino empilhado (kg N/ha)"
                  value={no2Intake.cattleStapleManureKgNHa}
                  onChange={(cattleStapleManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleStapleManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Bovino loose housing (kg N/ha)"
                  value={no2Intake.cattleLooseHousingManureKgNHa}
                  onChange={(cattleLooseHousingManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, cattleLooseHousingManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama poedeiras (kg N/ha)"
                  value={no2Intake.layingHenLitterKgNHa}
                  onChange={(layingHenLitterKgNHa) =>
                    setNo2Intake((state) => ({ ...state, layingHenLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama frango (kg N/ha)"
                  value={no2Intake.broilerLitterKgNHa}
                  onChange={(broilerLitterKgNHa) =>
                    setNo2Intake((state) => ({ ...state, broilerLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Dejeto poedeiras (kg N/ha)"
                  value={no2Intake.layingHenManureKgNHa}
                  onChange={(layingHenManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, layingHenManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino liquido (kg N/ha)"
                  value={no2Intake.pigLiquidManureKgNHa}
                  onChange={(pigLiquidManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, pigLiquidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Suino solido (kg N/ha)"
                  value={no2Intake.pigSolidManureKgNHa}
                  onChange={(pigSolidManureKgNHa) =>
                    setNo2Intake((state) => ({ ...state, pigSolidManureKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Cama pullets (kg N/ha)"
                  value={no2Intake.pulletLitterKgNHa}
                  onChange={(pulletLitterKgNHa) =>
                    setNo2Intake((state) => ({ ...state, pulletLitterKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Filter cake (kg N/ha)"
                  value={no2Intake.filterCakeKgNHa}
                  onChange={(filterCakeKgNHa) =>
                    setNo2Intake((state) => ({ ...state, filterCakeKgNHa }))
                  }
                />
              </div>

              <h3>Vinhaca</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="N vinhaca direto (kg N/ha)"
                  value={no2Intake.nitrogenioVinhacaKgNHa}
                  onChange={(nitrogenioVinhacaKgNHa) =>
                    setNo2Intake((state) => ({ ...state, nitrogenioVinhacaKgNHa }))
                  }
                />
                <OptionalNumberInput
                  label="Volume vinhaca (m3/ha)"
                  value={no2Intake.volumeVinhacaM3Ha}
                  onChange={(volumeVinhacaM3Ha) =>
                    setNo2Intake((state) => ({ ...state, volumeVinhacaM3Ha }))
                  }
                />
                <OptionalNumberInput
                  label="N total vinhaca (kg N/m3)"
                  value={no2Intake.nitrogenioTotalVinhacaKgNM3}
                  onChange={(nitrogenioTotalVinhacaKgNM3) =>
                    setNo2Intake((state) => ({ ...state, nitrogenioTotalVinhacaKgNM3 }))
                  }
                />
              </div>

              <h3>Amonia ja emitida</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="NH3 mineral (kg NH3/ha)"
                  value={no2Intake.amoniaMineralKgNh3Ha}
                  onChange={(amoniaMineralKgNh3Ha) =>
                    setNo2Intake((state) => ({ ...state, amoniaMineralKgNh3Ha }))
                  }
                />
                <OptionalNumberInput
                  label="NH3 dejetos (kg NH3/ha)"
                  value={no2Intake.amoniaManureKgNh3Ha}
                  onChange={(amoniaManureKgNh3Ha) =>
                    setNo2Intake((state) => ({ ...state, amoniaManureKgNh3Ha }))
                  }
                />
                <OptionalNumberInput
                  label="NH3 vinhaca (kg NH3/ha)"
                  value={no2Intake.amoniaVinhacaKgNh3Ha}
                  onChange={(amoniaVinhacaKgNh3Ha) =>
                    setNo2Intake((state) => ({ ...state, amoniaVinhacaKgNh3Ha }))
                  }
                />
              </div>
    </>
  );
}

function renderPesticidasPestLciForm(
  pestLciIntake: PesticidasPestLciIntake,
  setPestLciIntake: React.Dispatch<SetStateAction<PesticidasPestLciIntake>>,
) {
  return (
    <>
              <h3>Territorializacao</h3>
              <div className="question-grid">
                <label>
                  <span>Mesorregiao</span>
                  <input
                    value={pestLciIntake.unidadeTerritorialRegional}
                    onChange={(event) =>
                      setPestLciIntake((state) => ({ ...state, unidadeTerritorialRegional: event.target.value }))
                    }
                  />
                </label>
              </div>

              {pestLciIntake.aplicacoes.map((aplicacao, index) => (
                <section className="form-subsection" key={aplicacao.clientId}>
                  <div className="subsection-header">
                    <h3>Pesticida {index + 1}</h3>
                    <button
                      className="ghost-button"
                      type="button"
                      onClick={() => setPestLciIntake((state) => removerAplicacaoPestLci(state, aplicacao.clientId))}
                      disabled={pestLciIntake.aplicacoes.length === 1}
                    >
                      Remover
                    </button>
                  </div>
                  <div className="question-grid">
                    <label>
                      <span>Produto</span>
                      <input
                        value={aplicacao.produto}
                        onChange={(event) =>
                          setPestLciIntake((state) => atualizarAplicacaoPestLci(state, aplicacao.clientId, { produto: event.target.value }))
                        }
                      />
                    </label>
                    <label>
                      <span>Principio ativo</span>
                      <input
                        value={aplicacao.substancia}
                        onChange={(event) =>
                          setPestLciIntake((state) => atualizarAplicacaoPestLci(state, aplicacao.clientId, { substancia: event.target.value }))
                        }
                      />
                    </label>
                    <label>
                      <span>Catalogo</span>
                      <select
                        value={aplicacao.tipoCatalogo}
                        onChange={(event) =>
                          setPestLciIntake((state) =>
                            atualizarAplicacaoPestLci(state, aplicacao.clientId, { tipoCatalogo: event.target.value as TipoCatalogoPesticidaPestLci })
                          )
                        }
                      >
                        {TIPOS_CATALOGO_PESTICIDA_PESTLCI.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
                      </select>
                    </label>
                    <OptionalNumberInput
                      label="Quantidade aplicada"
                      value={aplicacao.quantidadeAplicada}
                      onChange={(quantidadeAplicada) =>
                        setPestLciIntake((state) => atualizarAplicacaoPestLci(state, aplicacao.clientId, { quantidadeAplicada }))
                      }
                    />
                    <label>
                      <span>Unidade quantidade</span>
                      <input
                        value={aplicacao.unidadeQuantidade}
                        onChange={(event) =>
                          setPestLciIntake((state) => atualizarAplicacaoPestLci(state, aplicacao.clientId, { unidadeQuantidade: event.target.value }))
                        }
                      />
                    </label>
                    <label>
                      <span>Fonte PestLCI</span>
                      <input
                        value={aplicacao.fonteValoresPestLci}
                        onChange={(event) =>
                          setPestLciIntake((state) => atualizarAplicacaoPestLci(state, aplicacao.clientId, { fonteValoresPestLci: event.target.value }))
                        }
                      />
                    </label>
                  </div>

                  <h3>Distribuicao inicial (kg/ha)</h3>
                  <div className="question-grid">
                    <OptionalNumberInput
                      label="Ar"
                      value={aplicacao.distribuicaoInicial.airKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarDistribuicaoInicialPestLci(state, aplicacao.clientId, "airKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Solo campo"
                      value={aplicacao.distribuicaoInicial.fieldSoilSurfaceKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarDistribuicaoInicialPestLci(state, aplicacao.clientId, "fieldSoilSurfaceKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Folha"
                      value={aplicacao.distribuicaoInicial.leafSurfaceKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarDistribuicaoInicialPestLci(state, aplicacao.clientId, "leafSurfaceKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Off-field"
                      value={aplicacao.distribuicaoInicial.offFieldSurfaceKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarDistribuicaoInicialPestLci(state, aplicacao.clientId, "offFieldSurfaceKgHa", value))
                      }
                    />
                  </div>

                  <h3>Emissoes secundarias (kg/ha)</h3>
                  <div className="question-grid">
                    <OptionalNumberInput
                      label="Ar"
                      value={aplicacao.emissoesSecundarias.airKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "airKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Solo campo"
                      value={aplicacao.emissoesSecundarias.fieldSoilKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "fieldSoilKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Folha crop"
                      value={aplicacao.emissoesSecundarias.fieldCropLeafSurfacesKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "fieldCropLeafSurfacesKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Leaf uptake"
                      value={aplicacao.emissoesSecundarias.leafUptakeKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "leafUptakeKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Groundwater"
                      value={aplicacao.emissoesSecundarias.groundwaterKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "groundwaterKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Off-field"
                      value={aplicacao.emissoesSecundarias.offFieldSurfacesKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "offFieldSurfacesKgHa", value))
                      }
                    />
                    <OptionalNumberInput
                      label="Degradacao solo/crop"
                      value={aplicacao.emissoesSecundarias.fieldSoilAndCropDegradationKgHa}
                      onChange={(value) =>
                        setPestLciIntake((state) => atualizarEmissoesSecundariasPestLci(state, aplicacao.clientId, "fieldSoilAndCropDegradationKgHa", value))
                      }
                    />
                  </div>
                </section>
              ))}

              <div className="actions">
                <button
                  className="ghost-button"
                  type="button"
                  onClick={() => setPestLciIntake((state) => adicionarAplicacaoPestLci(state))}
                >
                  Adicionar pesticida
                </button>
              </div>
    </>
  );
}

function renderOperacoesAgricolasForm(
  intake: OperacoesAgricolasIntake,
  setIntake: React.Dispatch<SetStateAction<OperacoesAgricolasIntake>>,
) {
  return (
    <>
      <div className="question-grid">
        <label>
          <span>Modo de entrada</span>
          <select
            value={intake.modo}
            onChange={(event) => {
              const modo = event.target.value as ModoEntradaOperacoesAgricolas;
              setIntake((state) => {
                const atualizado = modo === "DETALHADO" && state.operacoes.length === 0
                  ? adicionarOperacaoAgricola(state)
                  : state;
                return { ...atualizado, modo };
              });
            }}
          >
            <option value="RESUMIDO">Resumido por consumo total</option>
            <option value="DETALHADO">Detalhado por operacao</option>
          </select>
        </label>
      </div>

      {intake.modo === "RESUMIDO" ? (
        <div className="question-grid">
          <OptionalNumberInput
            label="Consumo total de combustivel (L/ha)"
            value={intake.combustivelTotalLHa}
            onChange={(combustivelTotalLHa) => setIntake((state) => ({ ...state, combustivelTotalLHa }))}
          />
          <NumberInput
            label="Mistura de biodiesel (%)"
            value={intake.fracaoBiodieselPercentual}
            onChange={(fracaoBiodieselPercentual) => setIntake((state) => ({ ...state, fracaoBiodieselPercentual }))}
            required={false}
          />
        </div>
      ) : (
        <>
          <div className="question-grid">
            <label>
              <span>Alocacao de culturas</span>
              <select
                value={intake.modoAlocacao}
                onChange={(event) => setIntake((state) => ({
                  ...state,
                  modoAlocacao: event.target.value as ModoAlocacaoOperacoes,
                }))}
              >
                <option value="SIMPLES">Uma cultura (fator 1)</option>
                <option value="MANUAL">Fator informado por operacao</option>
                <option value="AVANCADA">Donate / Neutral / Receive</option>
              </select>
            </label>
          </div>

          {intake.modoAlocacao === "AVANCADA" && (
            <section className="form-subsection">
              <h3>Sistema de culturas</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Anos do sistema"
                  value={intake.alocacao.anosSistema}
                  onChange={(anosSistema) => setIntake((state) => ({
                    ...state,
                    alocacao: { ...state.alocacao, anosSistema },
                  }))}
                />
                <label>
                  <span>Plantio da primeira cultura</span>
                  <input
                    type="date"
                    value={intake.alocacao.dataPlantioPrimeiraCultura}
                    onChange={(event) => setIntake((state) => ({
                      ...state,
                      alocacao: { ...state.alocacao, dataPlantioPrimeiraCultura: event.target.value },
                    }))}
                  />
                </label>
                <label>
                  <span>Colheita da ultima cultura</span>
                  <input
                    type="date"
                    value={intake.alocacao.dataColheitaUltimaCultura}
                    onChange={(event) => setIntake((state) => ({
                      ...state,
                      alocacao: { ...state.alocacao, dataColheitaUltimaCultura: event.target.value },
                    }))}
                  />
                </label>
              </div>
              {intake.alocacao.culturas.map((cultura, index) => (
                <section className="form-subsection" key={cultura.clientId}>
                  <div className="subsection-header">
                    <h3>Cultura {index + 1}</h3>
                    <button
                      className="ghost-button"
                      type="button"
                      onClick={() => setIntake((state) => removerLinhaAlocacao(state, cultura.clientId))}
                    >
                      Remover cultura
                    </button>
                  </div>
                  <div className="question-grid">
                    <label>
                      <span>Nome da cultura</span>
                      <input
                        value={cultura.nomeCultura}
                        onChange={(event) => setIntake((state) => atualizarLinhaAlocacao(
                          state,
                          cultura.clientId,
                          { nomeCultura: event.target.value },
                        ))}
                      />
                    </label>
                    <NumberInput
                      label="Area da cultura (%)"
                      value={cultura.fracaoAreaPercentual}
                      onChange={(fracaoAreaPercentual) => setIntake((state) => atualizarLinhaAlocacao(
                        state,
                        cultura.clientId,
                        { fracaoAreaPercentual },
                      ))}
                    />
                    <OptionalNumberInput
                      label="Dias informados"
                      value={cultura.diasInformados}
                      onChange={(diasInformados) => setIntake((state) => atualizarLinhaAlocacao(
                        state,
                        cultura.clientId,
                        { diasInformados },
                      ))}
                    />
                    <OptionalNumberInput
                      label="Dias padrao (automatico se vazio)"
                      value={cultura.diasPadrao}
                      onChange={(diasPadrao) => setIntake((state) => atualizarLinhaAlocacao(
                        state,
                        cultura.clientId,
                        { diasPadrao },
                      ))}
                    />
                    <label>
                      <span>Tratamento da carga</span>
                      <select
                        value={cultura.tratamento}
                        onChange={(event) => setIntake((state) => atualizarLinhaAlocacao(
                          state,
                          cultura.clientId,
                          { tratamento: event.target.value as TratamentoCargaAlocacao },
                        ))}
                      >
                        <option value="DONATE_LOADS">Donate Loads</option>
                        <option value="NEUTRAL">Neutral</option>
                        <option value="RECEIVE_LOADS">Receive Loads</option>
                      </select>
                    </label>
                  </div>
                </section>
              ))}
              <button className="ghost-button" type="button" onClick={() => setIntake(adicionarLinhaAlocacao)}>
                Adicionar cultura
              </button>
            </section>
          )}

          {intake.operacoes.map((operacao, index) => (
            <section className="form-subsection" key={operacao.clientId}>
              <div className="subsection-header">
                <h3>Operacao {index + 1}</h3>
                <button
                  className="ghost-button"
                  type="button"
                  onClick={() => setIntake((state) => removerOperacaoAgricola(state, operacao.clientId))}
                >
                  Remover
                </button>
              </div>
              <div className="question-grid">
                <label>
                  <span>Nome da operacao</span>
                  <input
                    value={operacao.nomeOperacao}
                    onChange={(event) => setIntake((state) => atualizarOperacaoAgricola(
                      state,
                      operacao.clientId,
                      { nomeOperacao: event.target.value },
                    ))}
                  />
                </label>
                <label>
                  <span>Tier de origem</span>
                  <select
                    value={operacao.tier}
                    onChange={(event) => setIntake((state) => atualizarOperacaoAgricola(
                      state,
                      operacao.clientId,
                      { tier: event.target.value as TierOperacaoAgricola },
                    ))}
                  >
                    <option value="TIER_2">Tier 2</option>
                    <option value="TIER_3">Tier 3</option>
                  </select>
                </label>
                <OptionalNumberInput
                  label="Consumo de combustivel"
                  value={operacao.consumoCombustivel}
                  onChange={(consumoCombustivel) => setIntake((state) => atualizarOperacaoAgricola(
                    state,
                    operacao.clientId,
                    { consumoCombustivel },
                  ))}
                />
                <label>
                  <span>Unidade do consumo</span>
                  <select
                    value={operacao.unidadeConsumo}
                    onChange={(event) => setIntake((state) => atualizarOperacaoAgricola(
                      state,
                      operacao.clientId,
                      { unidadeConsumo: event.target.value as UnidadeConsumoCombustivel },
                    ))}
                  >
                    <option value="L_HA">L/ha</option>
                    <option value="L_H">L/h</option>
                    <option value="KG_HA">kg/ha</option>
                  </select>
                </label>
                {operacao.unidadeConsumo === "L_H" && (
                  <>
                    <OptionalNumberInput
                      label="Rendimento operacional"
                      value={operacao.rendimentoOperacional}
                      onChange={(rendimentoOperacional) => setIntake((state) => atualizarOperacaoAgricola(
                        state,
                        operacao.clientId,
                        { rendimentoOperacional },
                      ))}
                    />
                    <label>
                      <span>Unidade do rendimento</span>
                      <select
                        value={operacao.unidadeRendimento}
                        onChange={(event) => setIntake((state) => atualizarOperacaoAgricola(
                          state,
                          operacao.clientId,
                          { unidadeRendimento: event.target.value as UnidadeRendimentoOperacional },
                        ))}
                      >
                        <option value="HA_H">ha/h</option>
                        <option value="T_H">t/h</option>
                      </select>
                    </label>
                  </>
                )}
                <NumberInput
                  label="Mistura de biodiesel (%)"
                  value={operacao.fracaoBiodieselPercentual}
                  onChange={(fracaoBiodieselPercentual) => setIntake((state) => atualizarOperacaoAgricola(
                    state,
                    operacao.clientId,
                    { fracaoBiodieselPercentual },
                  ))}
                  required={false}
                />
                {intake.modoAlocacao === "AVANCADA" ? (
                  <>
                    <label>
                      <span>Cultura de alocacao</span>
                      <input
                        value={operacao.alvoAlocacao}
                        onChange={(event) => setIntake((state) => atualizarOperacaoAgricola(
                          state,
                          operacao.clientId,
                          { alvoAlocacao: event.target.value },
                        ))}
                      />
                    </label>
                    <OptionalNumberInput
                      label="Anos da operacao"
                      value={operacao.anosOperacao}
                      onChange={(anosOperacao) => setIntake((state) => atualizarOperacaoAgricola(
                        state,
                        operacao.clientId,
                        { anosOperacao },
                      ))}
                    />
                  </>
                ) : intake.modoAlocacao === "MANUAL" ? (
                  <NumberInput
                    label="Fator de alocacao"
                    value={operacao.fatorAlocacao}
                    onChange={(fatorAlocacao) => setIntake((state) => atualizarOperacaoAgricola(
                      state,
                      operacao.clientId,
                      { fatorAlocacao },
                    ))}
                    required={false}
                  />
                ) : null}
                <label>
                  <span>Equipamento</span>
                  <input
                    value={operacao.equipamento}
                    onChange={(event) => setIntake((state) => atualizarOperacaoAgricola(
                      state,
                      operacao.clientId,
                      { equipamento: event.target.value },
                    ))}
                  />
                </label>
              </div>
            </section>
          ))}
          <button className="ghost-button" type="button" onClick={() => setIntake(adicionarOperacaoAgricola)}>
            Adicionar operacao
          </button>
        </>
      )}
    </>
  );
}

function renderMetaisPesadosForm(metaisPesadosIntake: MetaisPesadosIntake, setMetaisPesadosIntake: React.Dispatch<SetStateAction<MetaisPesadosIntake>>) {
  return (
    <>
              <h3>Erosao para agua superficial</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Solo erodido medido (kg/ha*ano)"
                  value={metaisPesadosIntake.soloErodidoMedidoKgHaAno}
                  onChange={(soloErodidoMedidoKgHaAno) =>
                    setMetaisPesadosIntake((state) => ({ ...state, soloErodidoMedidoKgHaAno }))
                  }
                />
                <OptionalNumberInput
                  label="Fator acumulacao a"
                  value={metaisPesadosIntake.fatorAcumulacao}
                  onChange={(fatorAcumulacao) =>
                    setMetaisPesadosIntake((state) => ({ ...state, fatorAcumulacao }))
                  }
                />
                <OptionalNumberInput
                  label="Fator erosao ate agua"
                  value={metaisPesadosIntake.fatorErosaoAteAgua}
                  onChange={(fatorErosaoAteAgua) =>
                    setMetaisPesadosIntake((state) => ({ ...state, fatorErosaoAteAgua }))
                  }
                />
                <label>
                  <span>Mesorregiao</span>
                  <input
                    value={metaisPesadosIntake.unidadeTerritorialRegional}
                    onChange={(event) =>
                      setMetaisPesadosIntake((state) => ({ ...state, unidadeTerritorialRegional: event.target.value }))
                    }
                  />
                </label>
                <OptionalNumberInput
                  label="K erodibilidade"
                  value={metaisPesadosIntake.kErodibilidade}
                  onChange={(kErodibilidade) =>
                    setMetaisPesadosIntake((state) => ({ ...state, kErodibilidade }))
                  }
                />
                <OptionalNumberInput
                  label="LS declividade"
                  value={metaisPesadosIntake.lsDeclividade}
                  onChange={(lsDeclividade) =>
                    setMetaisPesadosIntake((state) => ({ ...state, lsDeclividade }))
                  }
                />
                <OptionalNumberInput
                  label="C1 cultura"
                  value={metaisPesadosIntake.c1FatorCultura}
                  onChange={(c1FatorCultura) =>
                    setMetaisPesadosIntake((state) => ({ ...state, c1FatorCultura }))
                  }
                />
                <OptionalNumberInput
                  label="C2 preparo solo"
                  value={metaisPesadosIntake.c2FatorPreparoSolo}
                  onChange={(c2FatorPreparoSolo) =>
                    setMetaisPesadosIntake((state) => ({ ...state, c2FatorPreparoSolo }))
                  }
                />
                <OptionalNumberInput
                  label="Pratica conservacionista"
                  value={metaisPesadosIntake.fatorPraticaConservacionista}
                  onChange={(fatorPraticaConservacionista) =>
                    setMetaisPesadosIntake((state) => ({ ...state, fatorPraticaConservacionista }))
                  }
                />
                <OptionalNumberInput
                  label="R erosividade"
                  value={metaisPesadosIntake.rErosividade}
                  onChange={(rErosividade) =>
                    setMetaisPesadosIntake((state) => ({ ...state, rErosividade }))
                  }
                />
              </div>

              <MetaisPesadosValoresInputs
                title="Entrada mineral agregada (mg/ha*ano)"
                values={metaisPesadosIntake.entradaMineralMgHaAno}
                onChange={(entradaMineralMgHaAno) =>
                  setMetaisPesadosIntake((state) => ({ ...state, entradaMineralMgHaAno }))
                }
              />
              <MetaisPesadosValoresInputs
                title="Entrada por dejetos agregada (mg/ha*ano)"
                values={metaisPesadosIntake.entradaManureMgHaAno}
                onChange={(entradaManureMgHaAno) =>
                  setMetaisPesadosIntake((state) => ({ ...state, entradaManureMgHaAno }))
                }
              />
              <h3>Retirada pela colheita</h3>
              <div className="question-grid">
                <OptionalNumberInput
                  label="Rendimento materia seca (kg/ha*ano)"
                  value={metaisPesadosIntake.rendimentoMateriaSecaKgHaAno}
                  onChange={(rendimentoMateriaSecaKgHaAno) =>
                    setMetaisPesadosIntake((state) => ({ ...state, rendimentoMateriaSecaKgHaAno }))
                  }
                />
                <label>
                  <span>Origem teor crop</span>
                  <input
                    value={metaisPesadosIntake.origemTeorCrop}
                    onChange={(event) => setMetaisPesadosIntake((state) => ({ ...state, origemTeorCrop: event.target.value }))}
                  />
                </label>
              </div>
              <MetaisPesadosValoresInputs
                title="Teor no crop (mg/kg MS)"
                values={metaisPesadosIntake.teorCropMgKgMateriaSeca}
                onChange={(teorCropMgKgMateriaSeca) =>
                  setMetaisPesadosIntake((state) => ({ ...state, teorCropMgKgMateriaSeca }))
                }
              />
    </>
  );
}

type EmissionResult = NonNullable<CadastroEmissao["resultado"]>;
type EmissionResultRenderer = (resultado: EmissionResult) => React.ReactNode;
type EmissionRecordSummaryRenderer = (cadastro: CadastroEmissao) => React.ReactNode;

const EMISSION_RESULT_RENDERERS = {
  BIOMASSA_QUEIMADA: renderResultadoCalculado(renderBiomassaQueimadaResult),
  FOSFORO_AGUA: renderResultadoCalculado(renderFosforoAguaResult),
  METAIS_PESADOS: renderResultadoCalculado(renderMetaisPesadosResult),
  N2O_AR: renderResultadoCalculado(renderN2OArResult),
  NITRATE_LEACHING: renderResultadoCalculado(renderNitrateLeachingResult),
  NO2: renderResultadoCalculado(renderNo2Result),
  OPERACOES_AGRICOLAS: renderResultadoCalculado(renderOperacoesAgricolasResult),
  PESTICIDAS_PESTLCI: renderResultadoCalculado(renderPesticidasPestLciResult),
  LUC_BRLUC: renderResultadoCalculado(renderLucBrlucResult),
  CO2_FOSSIL: renderResultadoCalculado(renderCo2FossilResult),
  CARBON_UPTAKE: renderResultadoCalculado(renderCarbonUptakeResult),
  AMONIA_BR: renderResultadoCalculado(renderAmoniaResult),
  RESIDUOS_SOLIDOS: renderResiduosSolidosSummary,
} satisfies Record<TipoCalculoEmissao, EmissionRecordSummaryRenderer>;

function EmissionResultSummary({ cadastro }: { cadastro: CadastroEmissao }) {
  return <>{EMISSION_RESULT_RENDERERS[cadastro.tipoCalculo](cadastro)}</>;
}

function renderResultadoCalculado(renderer: EmissionResultRenderer): EmissionRecordSummaryRenderer {
  return (cadastro) => cadastro.resultado
    ? renderer(cadastro.resultado)
    : <small>Sem resultado calculado</small>;
}

function renderResiduosSolidosSummary(cadastro: CadastroEmissao) {
  const entrada = cadastro.entradaResiduosSolidos;
  if (!entrada) return <small>Os resíduos sólidos ainda não foram registrados.</small>;
  return (
    <>
      <small>
        {entrada.tipoResiduo}: {formatNumber(entrada.quantidadeKgHa)} kg/ha | destino: {entrada.tratamentoOuDestino}
      </small>
      <small>{getEmissionCalculationModule(cadastro.tipoCalculo).emptyResultLabel}</small>
    </>
  );
}

function renderBiomassaQueimadaResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Queima: {formatNumber(resultado.biomassaQueimada?.massaQueimadaKg)} kg biomassa | CO2 bio: {formatNumber(resultado.biomassaQueimadaCo2BiogenicoKg)} kg | CO: {formatNumber(resultado.biomassaQueimadaCoKg)} kg
                    </small>
                    <small>
                      CH4: {formatNumber(resultado.biomassaQueimadaCh4Kg)} kg | N2O: {formatNumber(resultado.biomassaQueimadaN2oKg)} kg | NOx: {formatNumber(resultado.biomassaQueimadaNoxKg)} kg
                    </small>
    </>
  );
}

function renderFosforoAguaResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Fosforo: {formatNumber(resultado.fosforoAguaKgPHaAno)} kg P/ha*ano | talhao: {formatNumber(resultado.fosforoAguaKgPTalhaoAno)} kg P/ano | t: {formatNumber(resultado.fosforoAguaPorToneladaKgP)} kg P/t
                    </small>
                    <small>
                      Solo erodido: {formatNumber(resultado.fosforoAgua?.soloErodidoKgHaAno)} kg/ha*ano | origem: {resultado.fosforoAgua?.origemSoloErodido ?? "-"}
                    </small>
    </>
  );
}

function renderMetaisPesadosResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Agua kg/ha*ano: {formatMetalValues(resultado.metaisPesados?.erosaoAguaSuperficialKgHaAno)}
                    </small>
                    <small>
                      Solo kg/ha*ano: {formatMetalValues(resultado.metaisPesados?.soloAgricolaKgHaAno)}
                    </small>
                    <small>
                      Solo erodido: {formatNumber(resultado.metaisPesados?.soloErodidoKgHaAno)} kg/ha*ano | origem: {resultado.metaisPesados?.origemSoloErodido ?? "-"}
                    </small>
    </>
  );
}

function renderN2OArResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      N2O total: {formatNumber(resultado.n2oAr?.n2oTotalKg)} kg | ha: {formatNumber(resultado.n2oAr?.n2oTotalKgHa)} kg/ha | t: {formatNumber(resultado.n2oAr?.n2oPorToneladaKg)} kg/t
                    </small>
                    <small>
                      Direto: {formatNumber(resultado.n2oAr?.n2oDiretoKg)} kg | indireto: {formatNumber(resultado.n2oAr?.n2oIndiretoKg)} kg | FCR: {resultado.n2oAr?.origemNitrogenioResiduosCultura ?? "-"}
                    </small>
    </>
  );
}

function renderNitrateLeachingResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Nitrato tecnico: {formatNumber(resultado.nitrateLeaching?.nitratoTotalTecnicoKgNo3HaAno)} kg NO3/ha*ano | talhao: {formatNumber(resultado.nitrateLeaching?.nitratoTotalTecnicoKgNo3TalhaoAno)} kg NO3/ano | t: {formatNumber(resultado.nitrateLeaching?.nitratoTotalTecnicoPorToneladaKgNo3)} kg NO3/t
                    </small>
                    <small>
                      LCI direto: {formatNumber(resultado.nitrateLeaching?.nitratoLciKgNo3HaAno)} kg NO3/ha*ano | residuos/solo: {formatNumber(resultado.nitrateLeaching?.nitratoResiduosSoloKgNo3HaAno)} kg NO3/ha*ano | origem residuos: {resultado.nitrateLeaching?.origemNitrogenioResiduosCultura ?? "-"}
                    </small>
    </>
  );
}

function renderNo2Result(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      NO2: {formatNumber(resultado.no2?.emissaoNo2KgHa)} kg/ha | talhao: {formatNumber(resultado.no2?.emissaoNo2KgTalhao)} kg | t: {formatNumber(resultado.no2?.emissaoNo2PorToneladaKg)} kg/t
                    </small>
                    <small>
                      N aplicado: {formatNumber(resultado.no2?.nitrogenioAplicadoTotalKgNHa)} kg N/ha | NH3 subtraido: {formatNumber(resultado.no2?.nitrogenioVolatilizadoComoNh3NKgNHa)} kg N/ha | vinhaca: {resultado.no2?.origemNitrogenioVinhaca ?? "-"}
                    </small>
    </>
  );
}

function renderPesticidasPestLciResult(resultado: EmissionResult) {
  const pestLci = resultado.pesticidasPestLci;
  const primeiraAplicacao = pestLci?.aplicacoes[0];

  return (
    <>
                    <small>
                      PestLCI: {formatTraceNumber(pestLci?.totalKgHa)} kg/ha | talhao: {formatTraceNumber(pestLci?.totalKgTalhao)} kg | kg produto: {formatTraceNumber(pestLci?.totalKgPorKgProduto)}
                    </small>
                    <small>
                      Regiao: {pestLci?.unidadeTerritorialRegional ?? "-"} | fator: {formatTraceNumber(pestLci?.fatorRegional)} | substancia: {primeiraAplicacao?.substancia ?? "-"}
                    </small>
    </>
  );
}

function renderOperacoesAgricolasResult(resultado: EmissionResult) {
  const operacoes = resultado.operacoesAgricolas;
  return (
    <>
      <small>
        Diesel: {formatTraceNumber(operacoes?.dieselKgHa)} kg/ha | Biodiesel: {formatTraceNumber(operacoes?.biodieselKgHa)} kg/ha
      </small>
      <small>
        Por kg de produto: diesel {formatTraceNumber(operacoes?.dieselKgPorKgProduto)} kg | biodiesel {formatTraceNumber(operacoes?.biodieselKgPorKgProduto)} kg | modo: {operacoes?.modoEntrada ?? "-"}
      </small>
    </>
  );
}

function renderLucBrlucResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      LUC: {formatNumber(resultado.lucBrlucCo2KgHaAno)} kg CO2/ha*ano | talhao: {formatNumber(resultado.lucBrlucCo2KgTalhaoAno)} kg CO2/ano | t: {formatNumber(resultado.lucBrlucCo2PorToneladaKg)} kg CO2/t
                    </small>
                    <small>
                      Fonte: {resultado.lucBrluc?.fonteLuc ?? "-"} | geografia: {resultado.lucBrluc?.geografiaBrluc ?? "-"}
                    </small>
    </>
  );
}

function renderCo2FossilResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Emissao: {formatNumber(resultado.co2FossilKg)} kg CO2 | ha: {formatNumber(resultado.co2FossilKgHa)} kg CO2/ha | t: {formatNumber(resultado.co2FossilPorToneladaKg)} kg CO2/t
                    </small>
                    {resultado.co2Fossil?.componentes && (
                      <small>
                        Componentes: calcario {formatNumber(resultado.co2Fossil.componentes.calcarioNaoDolomiticoKgCo2)} | dolomitico {formatNumber(resultado.co2Fossil.componentes.calcarioDolomiticoKgCo2)} | ureia {formatNumber(resultado.co2Fossil.componentes.ureiaKgCo2)} | UAN {formatNumber(resultado.co2Fossil.componentes.uanKgCo2)} | UAS {formatNumber(resultado.co2Fossil.componentes.uasKgCo2)} kg CO2
                      </small>
                    )}
    </>
  );
}

function renderCarbonUptakeResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Captura: {formatNumber(resultado.co2CapturadoKgTalhao)} kg CO2 | ha: {formatNumber(resultado.co2CapturadoKgHa)} kg CO2/ha | t: {formatNumber(resultado.porToneladaKgCo2)} kg CO2/t
                    </small>
                    <small>
                      Materia seca: {formatNumber(resultado.carbonUptake?.rendimentoMateriaSecaKgHa)} kg/ha | carbono: {formatNumber(resultado.carbonUptake?.carbonoMateriaSecaKgHa)} kg C/ha
                    </small>
    </>
  );
}

function renderAmoniaResult(resultado: EmissionResult) {

  return (
    <>
                    <small>
                      Total: {formatNumber(resultado.totalKgNh3Talhao)} kg NH3 | ha: {formatNumber(resultado.totalKgNh3Ha)} kg NH3/ha | t: {formatNumber(resultado.porToneladaKgNh3)} kg NH3/t
                    </small>
                    {resultado.componentes && (
                      <small>
                        Componentes: fertilizantes {formatNumber(resultado.componentes.fertilizantesMineraisKgNh3Ha)} | vinhaca {formatNumber(resultado.componentes.vinhacaKgNh3Ha)} | dejetos {formatNumber(resultado.componentes.manureKgNh3Ha)} kg NH3/ha
                      </small>
                    )}
    </>
  );
}

function Header({ title, subtitle }: { title: string; subtitle: string }) {
  return (
    <header className="page-header">
      <h1>{title}</h1>
      <p>{subtitle}</p>
    </header>
  );
}

function Kpi({ label, value }: { label: string; value: number }) {
  return (
    <div className="kpi">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function Input({ label, value, onChange, required = true }: { label: string; value: string; onChange: (value: string) => void; required?: boolean }) {
  return (
    <label>
      <span>{label}</span>
      <input value={value} onChange={(event) => onChange(event.target.value)} required={required} />
    </label>
  );
}

function NumberInput({ label, value, onChange, required = true, readOnly = false }: { label: string; value: number; onChange: (value: number) => void; required?: boolean; readOnly?: boolean }) {
  return (
    <label>
      <span>{label}</span>
      <input type="number" step="0.01" value={Number.isFinite(value) ? value : ""} onChange={(event) => onChange(Number(event.target.value))} required={required} readOnly={readOnly} />
    </label>
  );
}

function OptionalNumberInput({ label, value, onChange }: { label: string; value: number | null; onChange: (value: number | null) => void }) {
  return (
    <label>
      <span>{label}</span>
      <input
        type="number"
        step="any"
        value={value ?? ""}
        onChange={(event) => onChange(event.target.value === "" ? null : Number(event.target.value))}
      />
    </label>
  );
}

function MetaisPesadosValoresInputs({
  title,
  values,
  onChange,
}: {
  title: string;
  values: MetaisPesadosValoresIntake;
  onChange: (values: MetaisPesadosValoresIntake) => void;
}) {
  return (
    <>
      <h3>{title}</h3>
      <div className="question-grid">
        {METAIS_PESADOS_CAMPOS.map((metal) => (
          <OptionalNumberInput
            key={metal.key}
            label={metal.label}
            value={values[metal.key]}
            onChange={(value) => onChange({ ...values, [metal.key]: value })}
          />
        ))}
      </div>
    </>
  );
}

function formatNumber(value?: number | null) {
  if (value === null || value === undefined) return "-";
  return new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 }).format(value);
}

function formatTraceNumber(value?: number | null) {
  if (value === null || value === undefined) return "-";
  return new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 6 }).format(value);
}

function formatMetalValues(values?: MetaisPesadosValoresIntake | null) {
  if (!values) return "-";
  return METAIS_PESADOS_CAMPOS.map((metal) => `${metal.label} ${formatTraceNumber(values[metal.key])}`).join(" | ");
}

export { EmissoesView };

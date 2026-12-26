import { describe, expect, it } from "vitest";
import { enderecoTrabalho, lerRotaTrabalho, type RotaTrabalho } from "./rotasTrabalho";

const id = (numero: number) => `00000000-0000-0000-0000-${String(numero).padStart(12, "0")}`;
const inventario: RotaTrabalho = { pagina: "inventario", projetoId: id(1), fazendaId: id(2), inventarioId: id(3), revisaoId: id(4), area: "Ciclos produtivos" };

describe("endereços de Meu trabalho", () => {
  it("abre inventário sem área explícita na Visão geral e preserva links dos Ciclos", () => {
    const base = `#/projetos/${id(1)}/fazendas/${id(2)}/inventarios/${id(3)}`;
    expect(lerRotaTrabalho(base).area).toBe("Visão geral");
    expect(enderecoTrabalho({ ...inventario, area: undefined })).toContain("area=geral");
    expect(lerRotaTrabalho(base + `?area=ciclos&ciclo=${id(5)}`).cicloId).toBe(id(5));
    expect(lerRotaTrabalho(base + `?area=geral&ciclo=${id(5)}`)).toMatchObject({ area: "Ciclos produtivos", cicloId: id(5) });
    expect(lerRotaTrabalho(base + "?area=geral&previa=1")).toMatchObject({ area: "Ciclos produtivos", previa: true });
  });
  it("reabre cadastro e edição de Talhão dentro da Fazenda correta", () => {
    for (const pagina of ["novo-talhao", "editar-talhao"] as const) {
      const rota: RotaTrabalho = { pagina, projetoId: id(1), fazendaId: id(2), ...(pagina === "editar-talhao" ? { talhaoId: id(5) } : {}) };
      expect(lerRotaTrabalho(enderecoTrabalho(rota))).toEqual(rota);
    }
  });
  it("preserva Revisão, Ciclo, etapa e consulta ao reabrir um endereço", () => {
    const rota = { ...inventario, cicloId: id(5), secao: `ETAPA:${id(6)}`, consulta: true };
    expect(lerRotaTrabalho(enderecoTrabalho(rota))).toEqual({ ...rota, previa: undefined });
  });
  it.each(["Visão geral", "Escopo e contexto", "Resultados", "Exportações"] as const)("preserva a área %s sem seleção de Ciclo", area => {
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, area })).area).toBe(area);
  });
  it("preserva o grupo ambiental e a prévia interna dos Ciclos", () => {
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, cicloId: id(5), secao: "PARAMETROS:AGUA" })).secao).toBe("PARAMETROS:AGUA");
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, previa: true })).previa).toBe(true);
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, previa: true, cicloPreviaId: id(5) })).cicloPreviaId).toBe(id(5));
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, cicloPreviaId: id(5) })).cicloPreviaId).toBeUndefined();
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, area: "Resultados", apenasPendencias: true })).apenasPendencias).toBe(true);
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, area: "Visão geral", apenasPendencias: true })).apenasPendencias).toBeUndefined();
  });
  it("reabre pontos de retomada antigos de pastejo nos parâmetros de produção", () => {
    const antiga = enderecoTrabalho({ ...inventario, cicloId: id(5), secao: "PARAMETROS:PASTEJO" });
    expect(lerRotaTrabalho(antiga)).toMatchObject({ cicloId: id(5), secao: "PARAMETROS:PRODUCAO" });
  });
  it("mantém os endereços existentes de Cálculos anteriores", () => {
    expect(lerRotaTrabalho(`#calculos-anteriores/${id(5)}`)).toEqual({ pagina: "anteriores", calculoAnteriorId: id(5) });
    expect(enderecoTrabalho({ pagina: "anteriores", calculoAnteriorId: id(5) })).toBe(`#calculos-anteriores/${id(5)}`);
  });
  it.each(["#mt-conteudo", "#/projetos/invalido", "#/projetos/%ZZ/fazendas/abc", `#/projetos/${id(1)}/resto`])("trata endereço inválido sem quebrar a aplicação: %s", hash => {
    expect(lerRotaTrabalho(hash)).toEqual({ pagina: "inicio" });
  });
  it("descarta seleções malformadas ou incompatíveis com a área", () => {
    const url = enderecoTrabalho(inventario);
    expect(lerRotaTrabalho(url + "&ciclo=invalido&secao=CONCLUSAO").cicloId).toBeUndefined();
    expect(lerRotaTrabalho(url + `&ciclo=${id(5)}&secao=PARAMETROS:INEXISTENTE`).secao).toBeUndefined();
    expect(lerRotaTrabalho(enderecoTrabalho({ ...inventario, area: "Resultados", cicloId: id(5), consulta: true })).cicloId).toBeUndefined();
  });
});

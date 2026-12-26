export const areasDoInventario = {
  ciclos: "Ciclos produtivos", geral: "Visão geral", contexto: "Escopo e contexto", resultados: "Resultados", exportacoes: "Exportações",
} as const;
export type AreaInventario = typeof areasDoInventario[keyof typeof areasDoInventario];
export type RotaTrabalho = {
  pagina: "inicio" | "projeto" | "fazenda" | "nova-fazenda" | "novo-inventario" | "inventario" | "admin" | "anteriores" | "auditoria" | "novo-talhao" | "editar-talhao";
  projetoId?: string; fazendaId?: string; inventarioId?: string; revisaoId?: string; talhaoId?: string;
  area?: AreaInventario; cicloId?: string; secao?: string; consulta?: boolean; previa?: boolean; calculoAnteriorId?: string;
  cicloPreviaId?: string; apenasPendencias?: boolean;
};
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const idValido = (valor: string | null | undefined) => valor && uuid.test(valor) ? valor : undefined;
export function secaoCicloValida(valor: string | null | undefined): string | undefined {
  if (!valor) return undefined;
  // O grupo de pastejo foi desativado. Retome o percurso no primeiro grupo ambiental.
  if (valor === "PARAMETROS:PASTEJO") return "PARAMETROS:PRODUCAO";
  if (["CULTURA", "PRODUCAO", "ETAPAS", "QUEIMA", "PARAMETROS", "CONCLUSAO"].includes(valor)) return valor;
  if (/^PARAMETROS:(PRODUCAO|AGUA|SOLO|EROSAO|METAIS|LUC)$/.test(valor)) return valor;
  return valor.startsWith("ETAPA:") && idValido(valor.slice(6)) ? valor : undefined;
}

/** Só a localização vai para o endereço; documentos e credenciais ficam fora dele. */
export function lerRotaTrabalho(hash: string): RotaTrabalho {
  if (/^#calculos-anteriores(?:\/|$)/.test(hash)) {
    return { pagina: "anteriores", calculoAnteriorId: idValido(hash.slice("#calculos-anteriores/".length)) };
  }
  const [caminho, consulta = ""] = hash.replace(/^#/, "").split("?");
  const partes = caminho.split("/").filter(Boolean), parametros = new URLSearchParams(consulta);
  if (caminho === "/contas") return { pagina: "admin" };
  if (partes[0] !== "projetos" || !idValido(partes[1])) return { pagina: "inicio" };
  const projetoId = partes[1];
  if (partes.length === 2) return { pagina: "projeto", projetoId };
  if (partes.length === 3 && partes[2] === "historico") return { pagina: "auditoria", projetoId };
  if (partes.length === 3 && partes[2] === "nova-fazenda") return { pagina: "nova-fazenda", projetoId };
  if (partes[2] !== "fazendas" || !idValido(partes[3])) return { pagina: "inicio" };
  const fazendaId = partes[3];
  if (partes.length === 4) return { pagina: "fazenda", projetoId, fazendaId };
  if (partes.length === 5 && partes[4] === "novo-talhao") return { pagina: "novo-talhao", projetoId, fazendaId };
  if (partes.length === 6 && partes[4] === "talhoes" && idValido(partes[5])) return { pagina: "editar-talhao", projetoId, fazendaId, talhaoId: partes[5] };
  if (partes.length === 5 && partes[4] === "novo-inventario") return { pagina: "novo-inventario", projetoId, fazendaId };
  if (partes.length !== 6 || partes[4] !== "inventarios" || !idValido(partes[5])) return { pagina: "inicio" };
  const area = Object.entries(areasDoInventario).find(([id]) => id === parametros.get("area"))?.[1] ?? "Visão geral";
  const cicloId = ["Ciclos produtivos", "Visão geral"].includes(area) ? idValido(parametros.get("ciclo")) : undefined;
  const previa = !cicloId && ["Ciclos produtivos", "Visão geral"].includes(area) && parametros.get("previa") === "1" ? true : undefined;
  // Links antigos da Visão geral também abriam o editor e a prévia dos ciclos.
  return { pagina: "inventario", projetoId, fazendaId, inventarioId: partes[5], revisaoId: idValido(parametros.get("revisao")),
    area: cicloId || previa ? "Ciclos produtivos" : area,
    cicloId, secao: cicloId ? secaoCicloValida(parametros.get("secao")) : undefined,
    consulta: cicloId && parametros.get("consulta") === "calculos" ? true : undefined,
    previa, cicloPreviaId: previa ? idValido(parametros.get("origem")) : undefined,
    apenasPendencias: area === "Resultados" && parametros.get("pendencias") === "1" ? true : undefined };
}

export function enderecoTrabalho(rota: RotaTrabalho): string {
  if (rota.pagina === "inicio") return "#/";
  if (rota.pagina === "admin") return "#/contas";
  if (rota.pagina === "anteriores") return `#calculos-anteriores${rota.calculoAnteriorId ? "/" + encodeURIComponent(rota.calculoAnteriorId) : ""}`;
  const projeto = `#/projetos/${rota.projetoId}`;
  if (rota.pagina === "projeto") return projeto;
  if (rota.pagina === "auditoria") return projeto + "/historico";
  if (rota.pagina === "nova-fazenda") return projeto + "/nova-fazenda";
  const fazenda = `${projeto}/fazendas/${rota.fazendaId}`;
  if (rota.pagina === "fazenda") return fazenda;
  if (rota.pagina === "novo-talhao") return fazenda + "/novo-talhao";
  if (rota.pagina === "editar-talhao") return fazenda + "/talhoes/" + rota.talhaoId;
  if (rota.pagina === "novo-inventario") return fazenda + "/novo-inventario";
  const parametros = new URLSearchParams();
  if (rota.revisaoId) parametros.set("revisao", rota.revisaoId);
  parametros.set("area", Object.entries(areasDoInventario).find(([, nome]) => nome === rota.area)?.[0] ?? "geral");
  if (rota.cicloId) {
    parametros.set("ciclo", rota.cicloId);
    if (rota.secao) parametros.set("secao", rota.secao);
    if (rota.consulta) parametros.set("consulta", "calculos");
  } else if (rota.previa) {
    parametros.set("previa", "1");
    if (rota.cicloPreviaId) parametros.set("origem", rota.cicloPreviaId);
  }
  if (rota.area === "Resultados" && rota.apenasPendencias) parametros.set("pendencias", "1");
  return `${fazenda}/inventarios/${rota.inventarioId}?${parametros}`;
}

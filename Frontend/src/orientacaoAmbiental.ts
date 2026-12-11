import type { Ciclo, RequisitosCalculo } from "./ciclosApi";
import { grupoAmbientalDoCampo, type GrupoAmbiental } from "./gruposAmbientais";
import { localizarPendencia } from "./pendenciasCiclo";
import type { OrientacaoParametro } from "./EditorParametros";

/** Só utiliza diagnósticos recebidos para a versão confirmada, sem inferir requisitos científicos. */
export function orientacaoAmbiental(ciclo: Ciclo, requisitos: RequisitosCalculo | null, confirmado: boolean, grupo: GrupoAmbiental): OrientacaoParametro | undefined {
  if (!confirmado) return;
  const pertenceAoGrupo = (secao: string, campo: string) => grupo === "QUEIMA" ? secao === "QUEIMA"
    : secao.startsWith("PARAMETROS") && grupoAmbientalDoCampo(campo) === grupo;
  const pendencia = ciclo.pendencias.map(p => localizarPendencia(p, ciclo)).find(p => pertenceAoGrupo(p.destino.secao, p.campo));
  if (pendencia) return { rotulo: pendencia.rotulo, motivo: pendencia.mensagem, destino: pendencia.destino };
  if (!requisitos || requisitos.cicloId !== ciclo.id || requisitos.cicloVersao !== ciclo.versao) return;
  const requisito = requisitos.calculos.filter(c => c.cobertura === "DISPONIVEL").flatMap(c => c.requisitos)
    .find(r => ["AUSENTE", "INVALIDO", "FORNECEDOR_PENDENTE", "FORNECEDOR_SEM_ESCOPO", "RESULTADO_INVALIDO", "DESATUALIZADO"].includes(r.situacao)
      && pertenceAoGrupo(r.destino.secao, r.destino.campo));
  if (requisito) return { rotulo: requisito.rotulo, motivo: requisito.motivo, destino: requisito.destino };
}

import type { Ciclo, DocumentoAgricola } from "./ciclosApi";
import type { Parametro } from "./EditorParametros";
import { formatarDuasCasas } from "./formatacaoTrabalho";

export type Irrigacao = Ciclo["irrigacaoInsumos"];

// A resposta do servidor é a mesma usada pelo cálculo. Nunca a copie para o campo manual do rascunho.
export function irrigacaoAtual(documento: DocumentoAgricola, salvo: Ciclo): Irrigacao {
  const anterior = salvo.documento;
  const mudou = documento.etapas !== anterior.etapas || documento.area !== anterior.area
    || documento.areasTalhoes !== anterior.areasTalhoes || documento.talhaoIds !== anterior.talhaoIds;
  if (mudou && (salvo.irrigacaoInsumos || documento.etapas.some(e => e.tipo === "IRRIGACAO"))) {
    return { valor: "", unidade: "mm/ano", fonte: "Insumos agrícolas · Irrigação", disponibilidade: "SALVANDO",
      motivo: "Aguardando o salvamento para atualizar a irrigação anual." };
  }
  return salvo.irrigacaoInsumos;
}

export function laminaAnual(agua: NonNullable<Irrigacao>) {
  return agua.disponibilidade === "DISPONIVEL" ? `${formatarDuasCasas(agua.valor)} ${agua.unidade}` : agua.motivo;
}

export function parametroIrrigacao(agua: NonNullable<Irrigacao>, manual?: string, abrir?: () => void): Parametro {
  const disponivel = agua.disponibilidade === "DISPONIVEL";
  return {
    id: "irrigacaoMmAno", rotulo: "Irrigação anual", fonte: agua.fonte,
    valor: disponivel ? laminaAnual(agua) : agua.disponibilidade === "SALVANDO" ? "Aguardando salvamento" : "Pendente",
    erro: agua.disponibilidade === "INVALIDO" ? agua.motivo : undefined,
    editor: <div className="mt-cycle-context-field" tabIndex={-1} data-requisito-campo="irrigacaoMmAno">
      <output aria-label="Irrigação anual dos insumos"><strong>{laminaAnual(agua)}</strong></output>
      <p>A lâmina considera a água registrada em Insumos agrícolas → Irrigação e a área de cada aplicação. O cálculo usa o total do Ciclo em mm/ano, sem extrapolar pela duração do cultivo nem incluir chuva.</p>
      <small>1 mm equivale a 10 m³/ha. Para a água informada em massa, o cálculo considera 1 kg equivalente a 1 L.</small>
      {manual && <p>O valor manual de {formatarDuasCasas(manual)} mm/ano fica guardado enquanto houver uma declaração de irrigação nos insumos.</p>}
      {abrir && <div className="mt-actions"><button type="button" onClick={abrir}>Ver irrigação nos insumos</button></div>}
    </div>,
  };
}

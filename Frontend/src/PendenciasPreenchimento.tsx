import type { Ciclo } from "./ciclosApi";
import { localizarPendencia, type PendenciaDocumento } from "./pendenciasCiclo";

export function PendenciasPreenchimento({ ciclo, onCorrigir }: {
  ciclo: Ciclo; onCorrigir?: (pendencia: PendenciaDocumento) => void;
}) {
  if (!ciclo.pendencias.length) return null;
  return <ul className="mt-validation-list">{ciclo.pendencias.map((p, i) => {
    const { rotulo, mensagem } = localizarPendencia(p, ciclo);
    return <li key={i}>
      <div><strong>{rotulo}</strong><p>{mensagem}</p></div>
      {onCorrigir && <button type="button" onClick={() => onCorrigir(p)}
        aria-label={`Corrigir ${rotulo}`}>Corrigir</button>}
    </li>;
  })}</ul>;
}

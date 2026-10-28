import { useId, useState } from "react";
import { modoPh, PhPersonalizado, resolverPh } from "./PhFatores";
import { modoChuva, modoSolo, PrecipitacaoFatores, SoloNitrogenioFatores } from "./SoloNitrogenioFatores";
import type { ContextoInventario, Solo } from "./trabalhoApi";

export function FatoresContexto({ contexto, solo, alterarSolo, alterarChuva, talhoes = [], alterarTalhao, somenteLeitura = false }: {
  contexto: ContextoInventario;
  solo?: Solo | null;
  alterarSolo: (solo: Solo) => void;
  alterarChuva: (contexto: ContextoInventario) => void;
  talhoes?: ContextoInventario["talhoes"];
  alterarTalhao: (id: string, solo: Solo) => void;
  somenteLeitura?: boolean;
}) {
  const id = useId();
  const solos = [solo, ...talhoes.map(t => t.solo)];
  const personalizados = solos.reduce((total, valor) => {
    const ph = modoPh(valor), nitrogenio = modoSolo(valor);
    return total + (ph.ativo && ph.campos.includes("ph") ? 1 : 0) + (nitrogenio.ativo ? nitrogenio.campos.length : 0);
  }, modoChuva(contexto).ativo && modoChuva(contexto).campos.includes("precipitacao") ? 1 : 0);
  const [aberto, setAberto] = useState(personalizados > 0);
  const personalizacaoAberta = somenteLeitura ? undefined : aberto;

  return <section className="mt-context-factors" aria-label="Fatores personalizados do contexto">
    {!somenteLeitura && <button type="button" aria-expanded={aberto} aria-controls={id} onClick={() => setAberto(valor => !valor)}>Usar fatores personalizados</button>}
    {!somenteLeitura && !aberto && personalizados > 0 && <p role="status">{personalizados === 1 ? "1 valor personalizado em uso." : `${personalizados} valores personalizados em uso.`}</p>}
    <div id={id}>
      {!somenteLeitura && aberto && <p>Selecione os valores que deseja personalizar. Os demais mantêm as referências herdadas.</p>}
      <PhPersonalizado nome="pH do solo" escopo="da Revisão" solo={solo} alterar={alterarSolo} somenteLeitura={somenteLeitura} personalizacaoAberta={personalizacaoAberta} referencia={resolverPh({ ...contexto, solo: null })} />
      <PrecipitacaoFatores contexto={contexto} alterar={alterarChuva} somenteLeitura={somenteLeitura} personalizacaoAberta={personalizacaoAberta} />
      <SoloNitrogenioFatores contexto={contexto} solo={solo} alterar={alterarSolo} somenteLeitura={somenteLeitura} personalizacaoAberta={personalizacaoAberta} />
      {talhoes.map(t => <div key={t.id} data-talhao-id={t.id}>
        {(aberto || somenteLeitura) && <h3>{t.nome}</h3>}
        <PhPersonalizado nome={`pH do solo em ${t.nome}`} escopo={`do Talhão ${t.nome}`} solo={t.solo} alterar={valor => alterarTalhao(t.id, valor)} somenteLeitura={somenteLeitura} personalizacaoAberta={personalizacaoAberta} referencia={resolverPh({ ...contexto, solo })} />
        <SoloNitrogenioFatores contexto={{ ...contexto, solo }} solo={t.solo} nome={`do Talhão ${t.nome}`} talhao alterar={valor => alterarTalhao(t.id, valor)} somenteLeitura={somenteLeitura} personalizacaoAberta={personalizacaoAberta} />
      </div>)}
    </div>
  </section>;
}

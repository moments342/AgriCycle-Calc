import { useId, useState } from "react";
import { modoPh, PhPersonalizado, resolverPh } from "./PhFatores";
import { camposSolo, modoChuva, modoSolo, PrecipitacaoFatores, resolverChuva, resolverSolo, SoloNitrogenioFatores } from "./SoloNitrogenioFatores";
import { erroDecimal } from "./CampoDecimal";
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
  const chuva = modoChuva(contexto);
  const ajustes = solos.flatMap(valor => {
    const ph = modoPh(valor), nitrogenio = modoSolo(valor);
    const erros = camposSolo.filter(campo => nitrogenio.ativo && nitrogenio.campos.includes(campo))
      .map(campo => resolverSolo({ ...contexto, solo: valor }, campo).erro);
    if (ph.ativo && ph.campos.includes("ph")) erros.push(erroDecimal(valor?.ph ?? "", { maximo: 14, pendente: true }));
    return erros;
  });
  if (chuva.ativo && chuva.campos.includes("precipitacao")) ajustes.push(resolverChuva(contexto).erro);
  const pendentes = ajustes.filter(Boolean).length;
  const [aberto, setAberto] = useState(ajustes.length > 0);
  const personalizacaoAberta = somenteLeitura ? undefined : aberto;

  return <section className="mt-context-factors" aria-label="Fatores personalizados do contexto">
    {!somenteLeitura && <button type="button" aria-expanded={aberto} aria-controls={id} onClick={() => setAberto(valor => !valor)}>Usar fatores personalizados</button>}
    {!somenteLeitura && !aberto && ajustes.length > 0 && <p role="status">{pendentes
      ? pendentes === 1 ? "Confira 1 ajuste personalizado pendente." : `Confira ${pendentes} ajustes personalizados pendentes.`
      : ajustes.length === 1 ? "1 valor personalizado em uso." : `${ajustes.length} valores personalizados em uso.`}</p>}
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

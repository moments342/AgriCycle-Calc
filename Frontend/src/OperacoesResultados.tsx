import { textoReferencia } from "./textoReferencia";
import { formatarResultado as numero } from "./formatacaoTrabalho";
import type { ContribuicaoCiclo, SnapshotCiclo } from "./ciclosApi";
import type { OperacoesAgricolasResultado } from "./types";
import { nomesTier, ResumoOperacoes } from "./OperacoesCiclo";

export const nomesPoluentesOperacoes: Record<string, string> = {
  CARBON_DIOXIDE_FOSSIL: "CO₂ fóssil", CARBON_DIOXIDE_BIOGENIC: "CO₂ biogênico", METHANE_FOSSIL: "CH₄ fóssil", METHANE_BIOGENIC: "CH₄ biogênico",
  DINITROGEN_MONOXIDE: "N₂O", AMMONIA: "NH₃", SULFUR_DIOXIDE: "SO₂", BENZENE: "Benzeno", CADMIUM: "Cádmio", CHROMIUM: "Cromo", COPPER: "Cobre", NICKEL: "Níquel", SELENIUM: "Selênio", ZINC: "Zinco",
  BENZO_A_PYRENE: "Benzo(a)pireno", POLYCYCLIC_AROMATIC_HYDROCARBONS: "Hidrocarbonetos aromáticos policíclicos", HYDROCARBONS_UNSPECIFIED: "Hidrocarbonetos não especificados", CARBON_MONOXIDE_FOSSIL: "CO fóssil", NITROGEN_OXIDES: "NOx", PARTICULATES_LT_2_5_UM: "Partículas menores que 2,5 µm",
};
const combustivel = (tipo: string) => tipo === "BIODIESEL" ? "Biodiesel" : tipo === "DIESEL" ? "Diesel" : "Combustível não identificado";

export function ResultadoOperacoes({ resultado, contribuicoes }: { resultado: OperacoesAgricolasResultado; contribuicoes: ContribuicaoCiclo[] }) {
  return <section aria-label="Consumos e emissões das operações">
    <p>As massas de combustível já incluem a alocação. Emissões são apresentadas por combustível e modelagem, separadas dos demais cálculos do Ciclo.</p>
    <h4>Consumos alocados por operação</h4>
    {resultado.consumos.map((consumo, i) => <section className="mt-operation" aria-label={`Consumo alocado ${i + 1}`} key={i}>
      <h5>{[...new Set([consumo.operacao, nomesTier[consumo.tierOrigem]].filter(Boolean))].join(" · ")}</h5>
      {consumo.equipamento && <p>{consumo.equipamento}</p>}
      <dl className="mt-result-components"><div><dt>Diesel</dt><dd>{numero(consumo.dieselKgHa)} kg/ha</dd></div><div><dt>Biodiesel</dt><dd>{numero(consumo.biodieselKgHa)} kg/ha</dd></div>
        <div><dt>Fator aplicado, incluindo ajuste temporal</dt><dd>{numero(consumo.fatorAlocacao)}</dd></div>
        <div><dt>Fração de biodiesel</dt><dd>{numero(consumo.fracaoBiodiesel)}</dd></div>
        <div><dt>Consumo normalizado antes da alocação</dt><dd>{consumo.massaTotalNormalizadaKgHa != null ? `${numero(consumo.massaTotalNormalizadaKgHa)} kg/ha` : consumo.volumeNormalizadoLHa != null ? `${numero(consumo.volumeNormalizadoLHa)} L/ha` : "Não disponível"}</dd></div>
      </dl>
    </section>)}
    <h4>Emissões para o ar</h4><div className="mt-operation-table" role="region" aria-label="Emissões por operação e combustível" tabIndex={0}><table><thead><tr><th>Origem</th><th>Substância</th><th>Por hectare</th><th>Por kg de produto</th></tr></thead><tbody>
      {resultado.emissoes.map((e, i) => <tr key={i}><td>{e.operacaoOuCombustivel} · {nomesTier[e.tierOrigem]} · {combustivel(e.tipoCombustivel)}</td>
        <th scope="row">{nomesPoluentesOperacoes[e.poluente] ?? "Poluente não reconhecido"}</th><td>{numero(e.emissaoKgHa)} kg/ha</td><td>{numero(e.emissaoKgPorKgProduto)} kg/kg</td></tr>)}
    </tbody></table></div>
    {!!contribuicoes.length && <details><summary>Contribuições absolutas do Ciclo ({contribuicoes.length})</summary><p>Os combustíveis representam entradas da tecnosfera e os poluentes representam emissões para o ar. O detalhe mantém Tier 2 e Tier 3 separados.</p>
      <dl className="mt-result-components">{contribuicoes.map(c => <div key={c.id}><dt>{c.substancia === "DIESEL" || c.substancia === "BIODIESEL" ? combustivel(c.substancia) : nomesPoluentesOperacoes[c.substancia ?? ""] ?? c.substancia} · {c.compartimento === "AR" ? "ar" : "tecnosfera"}</dt>
        <dd>{numero(c.quantidadeAbsoluta)} {c.unidade} · {nomesTier[c.tierOrigem ?? ""]}<br />{c.operacao}{c.tipoCombustivel ? ` · ${combustivel(c.tipoCombustivel)}` : ""}
          {!!c.fontesOperacao?.length && <ul>{c.fontesOperacao.map(f => <li key={f.id}>{f.nomeOperacao ? `${f.nomeOperacao}: ` : ""}{textoReferencia(f.fonte)}</li>)}</ul>}
        </dd></div>)}</dl>
    </details>}
    {resultado.alertas.map((a, i) => <p key={i}>{textoReferencia(a)}</p>)}
  </section>;
}

export function OrigemOperacoes({ snapshot }: { snapshot: SnapshotCiclo }) {
  const bloco = snapshot.documento.operacoes;
  const alocacao = snapshot.adaptacao?.alocacaoCalculada;
  const bx = snapshot.adaptacao?.mapeamentoDieselBx;
  if (!bloco) return null;
  return <section className="mt-operation-origin" aria-label="Origem das operações"><h4>Dados usados nas operações</h4><ResumoOperacoes operacoes={bloco} />
    {alocacao && <section aria-label="Fatores calculados de alocação"><h5>Cargas e fatores calculados</h5><p>Período do sistema: {numero(alocacao.anosTotais)} anos.</p><dl className="mt-result-components">
      {alocacao.culturas.map(c => <div key={c.nomeCultura}><dt>{c.nomeCultura}</dt><dd>Carga: {numero(c.cargaCultura)} · Fator: {numero(c.fatorAlocacao)}</dd></div>)}
    </dl></section>}
    {snapshot.adaptacao?.origensOperacoes?.filter(o => o.ajusteTemporal != null).map(o => <p key={o.id}>{o.nomeOperacao} · ajuste temporal {numero(o.ajusteTemporal)} · fator efetivo {numero(o.fatorAlocacaoEfetivo)}</p>)}
    <details><summary>Identidades dos lançamentos</summary>{(bloco.operacoes ?? []).map(o => <p key={o.id}>{o.nomeOperacao}: {o.id}</p>)}{bloco.resumo && <p>Consumo resumido: {bloco.resumo.id}</p>}</details>
    {bx && <section aria-label="Projeção de Diesel BX"><h5>Diesel (BX)</h5>
      {bx.projecaoLegada === "VALIDADA_EM_MASSA" ? <>
        <p>Massa da mistura: {numero(bx.massaKgHa)} kg/ha · {numero(bx.massaKgCiclo)} kg no Ciclo · {numero(bx.massaKgPorKgProduto)} kg/kg de produto.</p>
        <p>Este subtotal reúne diesel e biodiesel já alocados {bx.escopo === "TIER_2" ? "das operações Tier 2" : "do consumo resumido"}. Os componentes são contabilizados uma única vez. Tier 3 permanece nas operações individuais.</p>
        {bx.legado && <details><summary>Conferência de unidades da referência</summary>
          <p>Volume da mistura na referência: {numero(bx.legado.volumeLHa)} L/ha. A referência vincula esse volume a um campo rotulado em kg; a projeção em massa usa a soma dos componentes calculados.</p>
        </details>}
      </> : <p>{bx.projecaoLegada === "NAO_APLICAVEL" ? "O subtotal de Diesel (BX) não se aplica a estas operações." : bx.projecaoLegada === "BLOQUEADO_UNIDADE"
        ? "Este resultado de Diesel (BX) foi gerado antes da atualização das unidades. A quantidade em massa está indisponível nesta versão."
        : bx.mensagem ?? "A quantidade de Diesel (BX) ainda não foi calculada. Confira as operações e os consumos informados."}</p>}
    </section>}
  </section>;
}

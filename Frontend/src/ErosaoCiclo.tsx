import { useState } from "react";
import { Dialogo } from "./Organizacao";
import type { Inventario } from "./trabalhoApi";
import type { DocumentoAgricola, ErosaoAgricola, ErosaoDados, ErosaoRecorte, Medida, ModoFonte } from "./ciclosApi";

type CampoErosao = Exclude<keyof ErosaoDados, "origens">;
type DefinicaoCampo = { campo: CampoErosao; rotulo: string; unidade: string; grupo: "solo" | "fatores" | "fosforo" | "metais" };

const definicoes: DefinicaoCampo[] = [
  { campo: "soloErodidoMedidoKgHaAno", rotulo: "Solo erodido medido", unidade: "kg solo/ha/ano", grupo: "solo" },
  { campo: "kErodibilidade", rotulo: "K de erodibilidade", unidade: "t h/MJ/mm", grupo: "fatores" },
  { campo: "lsDeclividade", rotulo: "LS da declividade", unidade: "fracao", grupo: "fatores" },
  { campo: "c1FatorCultura", rotulo: "Fator de cultura C1", unidade: "fracao", grupo: "fatores" },
  { campo: "c2FatorPreparoSolo", rotulo: "Fator de preparo do solo C2", unidade: "fracao", grupo: "fatores" },
  { campo: "fatorPraticaConservacionista", rotulo: "Fator de prática conservacionista", unidade: "fracao", grupo: "fatores" },
  { campo: "rErosividade", rotulo: "R de erosividade", unidade: "MJ mm/ha/h/ano", grupo: "fatores" },
  { campo: "teorFosforoTopsoilKgPKgSolo", rotulo: "Teor de fósforo no topsoil", unidade: "kg P/kg solo", grupo: "fosforo" },
  { campo: "fatorEnriquecimentoFosforo", rotulo: "Fator de enriquecimento de fósforo", unidade: "fracao", grupo: "fosforo" },
  { campo: "fracaoSoloErodidoChegaRio", rotulo: "Fração do solo erodido que chega ao rio", unidade: "fracao", grupo: "fosforo" },
  { campo: "fatorAcumulacaoMetais", rotulo: "Fator de acumulação de metais", unidade: "fracao", grupo: "metais" },
  { campo: "fatorErosaoMetais", rotulo: "Fator de erosão até a água", unidade: "fracao", grupo: "metais" },
];

const nomesGrupo: Record<DefinicaoCampo["grupo"], string> = {
  solo: "Solo erodido",
  fatores: "Fatores de erosão",
  fosforo: "Fósforo para água superficial",
  metais: "Fatores compartilhados com metais pesados",
};

const medida = (valor: string, unidade: string): Medida => ({ valor, unidade, escala: 6 });
const textoUnidade = (unidade: string) => unidade === "fracao" ? "fração" : unidade;
const temValor = (dados: ErosaoDados | null | undefined, campo: CampoErosao) => !!dados?.[campo]?.valor?.trim();
const fonteDo = (dados: ErosaoDados | null | undefined, campo: CampoErosao) => dados?.origens?.[campo] ?? "";

function nomeTalhao(inventario: Inventario, talhaoId: string) {
  return inventario.revisao.contexto.talhoes.find(talhao => talhao.id === talhaoId)?.nome ?? `Talhão fora do contexto (${talhaoId})`;
}

function ordenarRecortes(documento: DocumentoAgricola, erosao?: ErosaoAgricola) {
  return [...new Set([...(documento.talhaoIds ?? []), ...(erosao?.recortes ?? []).map(recorte => recorte.talhaoId)])];
}

export function ErosaoCiclo({ documento, inventario, alterar }: {
  documento: DocumentoAgricola; inventario: Inventario; alterar: (proximo: DocumentoAgricola) => void;
}) {
  const erosao = documento.erosao;
  const modo = erosao?.modo ?? "CONSOLIDADA";
  const ids = ordenarRecortes(documento, erosao);
  const [troca, setTroca] = useState<ModoFonte | null>(null);

  function atualizar(proximo: ErosaoAgricola) {
    alterar({ ...documento, schemaVersao: Math.max(documento.schemaVersao, 7), erosao: proximo });
  }

  function editarConsolidada(dados: ErosaoDados) {
    atualizar({ modo: "CONSOLIDADA", consolidada: dados, recortes: [] });
  }

  function editarRecorte(talhaoId: string, dados: ErosaoDados | null) {
    const participantes = documento.talhaoIds ?? [];
    const recortes = participantes.map(id => id === talhaoId
      ? { talhaoId: id, dados }
      : erosao?.recortes.find(recorte => recorte.talhaoId === id) ?? { talhaoId: id, dados: null });
    atualizar({ modo: "DISTRIBUIDA", consolidada: null, recortes });
  }

  function confirmarTroca() {
    if (!troca) return;
    if (troca === "DISTRIBUIDA") atualizar({ modo: troca, consolidada: null, recortes: (documento.talhaoIds ?? []).map(talhaoId => ({ talhaoId, dados: null })) });
    else atualizar({ modo: troca, consolidada: null, recortes: [] });
    setTroca(null);
  }

  function limpar() {
    const proximo = { ...documento };
    delete proximo.erosao;
    alterar(proximo);
  }

  return <section className="mt-cycle-erosao" aria-label="Erosão e fósforo para água superficial">
    <h3>Erosão e fósforo para água superficial</h3>
    <p>Informe uma medição de solo erodido ou confirme o uso dos fatores regionais da Revisão. Os mesmos fatores de erosão podem alimentar o cálculo de metais pesados.</p>
    <p className="mt-cycle-context-note">Os valores são anuais. Uma medição igual a zero é preservada como zero quando a fonte estiver registrada.</p>
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <label className="mt-erosao-source">Fonte territorial da erosão
      <select aria-label="Fonte territorial da erosão" value={modo} onChange={event => { const proximo = event.target.value as ModoFonte; if (proximo !== modo) setTroca(proximo); }}>
        <option value="CONSOLIDADA">Consolidada no Ciclo</option>
        <option value="DISTRIBUIDA">Distribuída nos Talhões</option>
      </select>
    </label>}
    {modo === "CONSOLIDADA" ? <DadosErosaoForm
      dados={erosao?.consolidada ?? null}
      onChange={dados => editarConsolidada(dados)}
      onConfirmarFallback={() => editarConsolidada({})}
      onLimpar={limpar}
      prefixo="Ciclo consolidado"
    /> : <section aria-label="Erosão por Talhão">
      <p>Preencha cada Talhão. Ao trocar a fonte, os valores informados para o Ciclo inteiro serão retirados do formulário. Preencha os valores de cada Talhão; eles não serão repartidos automaticamente.</p>
      {!ids.length && <p>Selecione os Talhões participantes em Cultura e período.</p>}
      {ids.map(talhaoId => {
        const recorte = erosao?.recortes.find(item => item.talhaoId === talhaoId);
        return <section className="mt-stage-parcel mt-erosao-parcel" aria-label={`Erosão em ${nomeTalhao(inventario, talhaoId)}`} key={talhaoId}>
          <h4>{nomeTalhao(inventario, talhaoId)}</h4>
          {!documento.talhaoIds.includes(talhaoId) && <p>Este Talhão está fora dos participantes. Confira a seleção em Cultura e período.</p>}
          <DadosErosaoForm
            dados={recorte?.dados ?? null}
            onChange={dados => editarRecorte(talhaoId, dados)}
            onConfirmarFallback={() => editarRecorte(talhaoId, {})}
            prefixo={nomeTalhao(inventario, talhaoId)}
          />
        </section>;
      })}
    </section>}
    {troca && <Dialogo titulo="Trocar fonte da erosão" ocupado={false} onFechar={() => setTroca(null)}>
      <p>{troca === "DISTRIBUIDA"
        ? "Os dados consolidados serão retirados. Preencha novamente cada Talhão; os valores não serão rateados automaticamente."
        : "Os dados dos Talhões serão retirados. Informe uma nova fonte consolidada para o Ciclo."}</p>
      <div className="mt-actions"><button onClick={() => setTroca(null)}>Manter fonte atual</button><button className="mt-primary" onClick={confirmarTroca}>Confirmar troca de fonte</button></div>
    </Dialogo>}
  </section>;
}

export const ErosaoCicloForm = ErosaoCiclo;

function DadosErosaoForm({ dados, onChange, onConfirmarFallback, onLimpar, prefixo }: {
  dados: ErosaoDados | null; onChange: (dados: ErosaoDados) => void; onConfirmarFallback: () => void; onLimpar?: () => void; prefixo: string;
}) {
  function alterarMedida(campo: CampoErosao, valor: string) {
    const proximo = { ...(dados ?? {}) };
    const origens = { ...(proximo.origens ?? {}) };
    if (!valor.trim()) {
      delete proximo[campo];
      delete origens[campo];
    } else {
      proximo[campo] = medida(valor.replace(",", "."), definicoes.find(definicao => definicao.campo === campo)?.unidade ?? "fracao");
    }
    if (Object.keys(origens).length) proximo.origens = origens;
    else delete proximo.origens;
    onChange(proximo);
  }

  function alterarFonte(campo: CampoErosao, fonte: string) {
    const proximo = { ...(dados ?? {}) }, origens = { ...(proximo.origens ?? {}) };
    if (fonte.trim()) origens[campo] = fonte;
    else delete origens[campo];
    if (Object.keys(origens).length) proximo.origens = origens;
    else delete proximo.origens;
    onChange(proximo);
  }

  const estadoFonte = !dados ? "fatores regionais ainda não confirmados" : (!Object.keys(dados).some(chave => chave !== "origens") && !Object.keys(dados.origens ?? {}).length ? "fatores regionais confirmados" : "dados preenchidos ou fonte regional confirmada");
  return <>
    <p className="mt-cycle-context-note">{prefixo}: {estadoFonte}.</p>
    {(["solo", "fatores", "fosforo", "metais"] as const).map(grupo => <section className="mt-erosao-group" aria-label={nomesGrupo[grupo]} key={grupo}>
      <h4>{nomesGrupo[grupo]}</h4>
      <div className="mt-form-grid">{definicoes.filter(definicao => definicao.grupo === grupo).map(definicao => {
        const valor = dados?.[definicao.campo];
        const fonte = fonteDo(dados, definicao.campo);
        const label = `${definicao.rotulo} (${textoUnidade(definicao.unidade)})`;
        return <div className="mt-erosao-field" key={definicao.campo}>
          <label>{label}<input inputMode="decimal" value={valor?.valor?.replace(".", ",") ?? ""} onChange={event => alterarMedida(definicao.campo, event.target.value)} /></label>
          <small>Deixe vazio para usar o valor regional ou o padrão da metodologia.</small>
          <label>Fonte de {definicao.rotulo.toLocaleLowerCase()}<input maxLength={400} value={fonte} required={!!valor?.valor?.trim()} onChange={event => alterarFonte(definicao.campo, event.target.value)} /></label>
        </div>;
      })}</div>
    </section>)}
    <div className="mt-actions mt-erosao-actions">
      <button type="button" onClick={onConfirmarFallback}>Usar fatores regionais</button>
      {onLimpar && <button type="button" onClick={onLimpar}>Limpar contexto de erosão</button>}
    </div>
  </>;
}

export function ResumoErosaoCiclo({ documento, inventario }: { documento: DocumentoAgricola; inventario: Inventario }) {
  const erosao = documento.erosao;
  if (!erosao) return <p>Erosão ainda não informada.</p>;
  const dados = erosao.modo === "CONSOLIDADA" ? [{ nome: "Ciclo consolidado", dados: erosao.consolidada }] : erosao.recortes.map(recorte => ({ nome: nomeTalhao(inventario, recorte.talhaoId), dados: recorte.dados }));
  return <ul>{dados.map(item => <li key={item.nome}><strong>{item.nome}</strong>: {!item.dados ? "Pendente" : Object.keys(item.dados).some(chave => chave !== "origens") || Object.keys(item.dados.origens ?? {}).length ? "Fonte confirmada" : "Fatores regionais confirmados"}
    {item.dados && <ul>{definicoes.filter(definicao => temValor(item.dados, definicao.campo)).map(definicao => <li key={definicao.campo}>{definicao.rotulo}: {item.dados?.[definicao.campo]?.valor?.replace(".", ",")} {textoUnidade(definicao.unidade)} · {fonteDo(item.dados, definicao.campo) || "Fonte pendente"}</li>)}</ul>}
  </li>)}</ul>;
}

export function dadosErosaoVazios(): ErosaoDados {
  return {};
}

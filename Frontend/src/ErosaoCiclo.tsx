import { useContext, useEffect, useId, useRef, useState } from "react";
import { ContextoEditorParametros, EditorParametros, erroMedidaParametro, valorParametro } from "./EditorParametros";
import { Dialogo } from "./Organizacao";
import { ConfirmarRemocao } from "./ConfirmarRemocao";
import { CampoDecimal } from "./CampoDecimal";
import type { Inventario } from "./trabalhoApi";
import type { DocumentoAgricola, ErosaoAgricola, ErosaoDados, Medida, ModoFonte } from "./ciclosApi";

type CampoErosao = Exclude<keyof ErosaoDados, "origens" | "fatoresRegionaisConfirmados">;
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
const temAjustes = (dados: ErosaoDados | null) => definicoes.some(({ campo }) => !!dados?.[campo]) || Object.values(dados?.origens ?? {}).some(Boolean);
const estadoFonteBase = (dados: ErosaoDados | null | undefined) => dados?.fatoresRegionaisConfirmados
  ? "fatores regionais confirmados" : temValor(dados, "soloErodidoMedidoKgHaAno")
    ? "medição informada; confira o número e a fonte" : "fatores regionais ainda não confirmados";
const erroCampo = (dados: ErosaoDados | null | undefined, campo: CampoErosao) => erroMedidaParametro(dados?.[campo], fonteDo(dados, campo), true,
  ["teorFosforoTopsoilKgPKgSolo", "fracaoSoloErodidoChegaRio", "fatorErosaoMetais"].includes(campo) ? 1 : undefined);
export const estadoFonteErosao = (dados: ErosaoDados | null | undefined) => `${estadoFonteBase(dados)}${definicoes.some(d => erroCampo(dados, d.campo)) ? " · ajuste manual incompleto" : ""}`;
const estadoFonte = estadoFonteErosao;
const referencias: Partial<Record<CampoErosao, { regional?: string; padrao?: string }>> = {
  kErodibilidade: { regional: "erodibilityFactor" }, lsDeclividade: { regional: "slopeFactor" },
  c1FatorCultura: { regional: "cropFactor" }, c2FatorPreparoSolo: { regional: "tillageFactor" },
  rErosividade: { regional: "erosivityFactor" }, fatorPraticaConservacionista: { padrao: "0.5" },
  teorFosforoTopsoilKgPKgSolo: { padrao: "0.00055" }, fatorEnriquecimentoFosforo: { padrao: "1.86" },
  fracaoSoloErodidoChegaRio: { padrao: "0.2" }, fatorAcumulacaoMetais: { padrao: "1.86" }, fatorErosaoMetais: { padrao: "0.2" },
};

function nomeTalhao(inventario: Inventario, talhaoId: string) {
  return inventario.revisao.contexto.talhoes.find(talhao => talhao.id === talhaoId)?.nome ?? `Talhão fora do contexto (${talhaoId})`;
}

function ordenarRecortes(documento: DocumentoAgricola, erosao?: ErosaoAgricola) {
  return [...new Set([...(documento.talhaoIds ?? []), ...(erosao?.recortes ?? []).map(recorte => recorte.talhaoId)])];
}

export function ErosaoCiclo({ documento, inventario, alterar }: {
  documento: DocumentoAgricola; inventario: Inventario; alterar: (proximo: DocumentoAgricola) => void;
}) {
  const { destino, somenteLeitura } = useContext(ContextoEditorParametros);
  const [talhaoSelecionado, setTalhaoSelecionado] = useState<string>();
  const erosao = documento.erosao;
  const modo = erosao?.modo ?? "CONSOLIDADA";
  const ids = ordenarRecortes(documento, erosao);
  const talhaoAtivo = destino?.talhaoId && ids.includes(destino.talhaoId) ? destino.talhaoId : ids.includes(talhaoSelecionado ?? "") ? talhaoSelecionado : ids[0];
  useEffect(() => { if (destino?.talhaoId) setTalhaoSelecionado(destino.talhaoId); }, [destino?.talhaoId]);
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
    <p>Uma medição com fonte, inclusive zero, tem prioridade sobre os fatores de erosão. Os valores são anuais; você também pode informar os fatores manualmente. Este contexto alimenta fósforo e metais pesados. Metais reutilizam a erosão mesmo quando o cálculo de fósforo está pendente.</p>
    {inventario.revisao.modoTerritorial === "COM_TALHOES" && <label className="mt-erosao-source">Fonte territorial da erosão
      <select data-requisito-campo="modo" disabled={somenteLeitura} aria-label="Fonte territorial da erosão" value={modo} onChange={event => { const proximo = event.target.value as ModoFonte; if (proximo !== modo) setTroca(proximo); }}>
        <option value="CONSOLIDADA">Consolidada no Ciclo</option>
        <option value="DISTRIBUIDA">Distribuída nos Talhões</option>
      </select>
    </label>}
    {modo === "CONSOLIDADA" ? <DadosErosaoForm
      dados={erosao?.consolidada ?? null}
      onChange={dados => editarConsolidada(dados)}
      onLimpar={limpar}
      inventario={inventario}
      prefixo="Ciclo consolidado"
    /> : <section aria-label="Erosão por Talhão">
      <p>Preencha cada Talhão; os valores não serão repartidos automaticamente.</p>
      {!ids.length && <p>Selecione os Talhões participantes em Cultura e período.</p>}
      <nav className="mt-erosao-parcels" aria-label="Talhões da erosão">{ids.map(id => <button type="button" key={id} aria-current={id === talhaoAtivo ? "true" : undefined} onClick={() => setTalhaoSelecionado(id)}>
        <strong>{nomeTalhao(inventario, id)}</strong><small>{estadoFonte(erosao?.recortes.find(r => r.talhaoId === id)?.dados)}</small>
      </button>)}</nav>
      {ids.filter(id => id === talhaoAtivo).map(talhaoId => {
        const recorte = erosao?.recortes.find(item => item.talhaoId === talhaoId);
        return <section className="mt-stage-parcel mt-erosao-parcel" data-talhao-id={talhaoId} aria-label={`Erosão em ${nomeTalhao(inventario, talhaoId)}`} key={talhaoId}>
          {!documento.talhaoIds.includes(talhaoId) && <p>Este Talhão está fora dos participantes. Confira a seleção em Cultura e período.</p>}
          <DadosErosaoForm
            dados={recorte?.dados ?? null}
            onChange={dados => editarRecorte(talhaoId, dados)}
            onLimpar={() => editarRecorte(talhaoId, null)}
            inventario={inventario}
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

function DadosErosaoForm({ dados, onChange, onLimpar, prefixo, inventario }: {
  dados: ErosaoDados | null; onChange: (dados: ErosaoDados) => void; onLimpar: () => void; prefixo: string; inventario: Inventario;
}) {
  const { somenteLeitura } = useContext(ContextoEditorParametros);
  const [confirmando, setConfirmando] = useState(false), [substituir, setSubstituir] = useState(false);
  const acionador = useRef<HTMLButtonElement>(null);
  const id = useId();
  function alterarMedida(campo: CampoErosao, valor: string) {
    onChange({ ...dados, [campo]: { ...(dados?.[campo] ?? medida("", definicoes.find(d => d.campo === campo)!.unidade)), valor } });
  }

  function alterarFonte(campo: CampoErosao, fonte: string) {
    const proximo = { ...(dados ?? {}) }, origens = { ...(proximo.origens ?? {}) };
    if (fonte.trim()) origens[campo] = fonte;
    else delete origens[campo];
    if (Object.keys(origens).length) proximo.origens = origens;
    else delete proximo.origens;
    onChange(proximo);
  }

  return <>
    <p className="mt-cycle-context-note">{prefixo}: {estadoFonte(dados)}.</p>
    <div className="mt-actions mt-erosao-actions">
      <button type="button" ref={acionador} data-requisito-campo="fatoresRegionaisConfirmados" onClick={() => { setSubstituir(false); setConfirmando(true); }}>{somenteLeitura ? "Consultar fatores regionais" : "Usar fatores regionais"}</button>
      <span>Confira valores, origem e versão antes de confirmar.</span>
    </div>
    <EditorParametros nome="Parâmetros de erosão" ajuda="Confira a medição disponível ou consulte os fatores regionais acima. Você também pode ajustar os fatores manualmente. Esta organização não verifica a suficiência dos cálculos de erosão, fósforo ou metais."
      parametros={definicoes.map(definicao => {
        const valor = dados?.[definicao.campo], fonte = fonteDo(dados, definicao.campo), ref = referencias[definicao.campo];
        const referencia = ref?.regional ? inventario.revisao.contexto.fatoresRegionais[ref.regional] : ref?.padrao;
        const origem = ref?.regional ? `Referência regional · ${dados?.fatoresRegionaisConfirmados ? "confirmada" : "não confirmada"}` : ref?.padrao ? "Padrão metodológico implementado · WFLDB" : "Medição não informada";
        return { id: definicao.campo, rotulo: definicao.rotulo, bloco: nomesGrupo[definicao.grupo], erro: erroCampo(dados, definicao.campo),
          valor: valor || fonte ? valorParametro(valor, textoUnidade(definicao.unidade)) : referencia !== undefined ? `${String(referencia).replace(".", ",")} ${textoUnidade(definicao.unidade)}` : ref ? "Referência indisponível" : `Não informado ${textoUnidade(definicao.unidade)}`,
          fonte: valor || fonte ? `Ajuste manual · ${fonte || "Fonte pendente"}` : origem,
          editor: <div className="mt-erosao-field">
            <p>{valor || fonte ? "Ajuste manual. Apagar o número conserva unidade e fonte." : origem + ". Abrir este editor não adota a referência."}</p>
            {ref && <p>Referência para consulta: {referencia === undefined ? "indisponível" : String(referencia).replace(".", ",")} {textoUnidade(definicao.unidade)} · {ref.regional ? "regional da Revisão" : "padrão WFLDB"}.</p>}
            <CampoDecimal nome={`${definicao.rotulo} (${textoUnidade(definicao.unidade)})`} campo={definicao.campo} valor={valor?.valor} escala={valor?.escala ?? 6} pendente={!!valor || !!fonte}
              maximo={["teorFosforoTopsoilKgPKgSolo", "fracaoSoloErodidoChegaRio", "fatorErosaoMetais"].includes(definicao.campo) ? 1 : undefined}
              alterar={numero => alterarMedida(definicao.campo, numero)} />
            <label>Fonte de {definicao.rotulo.toLocaleLowerCase()}<input data-requisito-campo={`origens.${definicao.campo}`} maxLength={400} value={fonte} required={!!valor?.valor?.trim()}
              aria-invalid={!!valor?.valor?.trim() && !fonte.trim() || undefined} aria-describedby={!!valor?.valor?.trim() && !fonte.trim() ? `${id}-${definicao.campo}-fonte` : undefined}
              onChange={event => alterarFonte(definicao.campo, event.target.value)} /></label>
            {!!valor?.valor?.trim() && !fonte.trim() && <small className="mt-field-error" id={`${id}-${definicao.campo}-fonte`}>Informe a fonte de {definicao.rotulo.toLocaleLowerCase()}.</small>}
          </div> };
      })} />
    <details className="mt-erosao-references"><summary>Consultar todos os valores, unidades e origens</summary>
      <ul>{definicoes.map(d => { const ref = referencias[d.campo], valor = ref?.regional ? inventario.revisao.contexto.fatoresRegionais[ref.regional] : ref?.padrao;
        return <li key={d.campo}><strong>{d.rotulo}</strong>: {dados?.[d.campo] || fonteDo(dados, d.campo) ? <>{valorParametro(dados?.[d.campo], textoUnidade(d.unidade))} · Ajuste manual · {fonteDo(dados, d.campo) || "Fonte pendente"}</> : <>{valor === undefined ? "Não informado" : String(valor).replace(".", ",")} {textoUnidade(d.unidade)} · {ref?.regional ? "Referência regional da Revisão" : ref?.padrao ? "Padrão metodológico implementado · WFLDB" : "Medição"}</>}</li>;
      })}</ul>
      <p>{inventario.revisao.contexto.origemFatores} · Versão {inventario.revisao.contexto.versaoRegional}. Consultar não confirma o uso regional.</p>
    </details>
    {!somenteLeitura && dados && <ConfirmarRemocao rotulo="Limpar contexto de erosão" confirmacao="Confirmar limpeza da erosão" focoAposRemover={acionador}
      descricao={`As medidas, unidades, fontes e a confirmação regional de ${prefixo} serão removidas deste rascunho. A remoção será salva automaticamente.`} onRemover={onLimpar} />}
    {confirmando && <Dialogo titulo="Confirmar fatores regionais de erosão" ocupado={false} onFechar={() => setConfirmando(false)} retornarFoco={() => acionador.current}>
      <p>Confira as referências salvas nesta Revisão para {prefixo}. A confirmação autoriza o uso dos fatores regionais que faltam; dados manuais incompletos continuam pendentes.</p>
      {!somenteLeitura && temAjustes(dados) && <label className="mt-check"><input type="checkbox" checked={substituir} onChange={event => setSubstituir(event.target.checked)} />Substituir também as medidas e fontes manuais pelas referências</label>}
      {substituir && <p className="mt-cycle-pending">As medidas e fontes manuais deste bloco serão removidas ao confirmar.</p>}
      <ul className="mt-erosao-references">{definicoes.filter(d => d.campo !== "soloErodidoMedidoKgHaAno").map(d => {
        const manual = !substituir && dados?.[d.campo];
        const ref = referencias[d.campo]!;
        const valor = manual ? manual.valor || "Número pendente" : ref.regional ? inventario.revisao.contexto.fatoresRegionais[ref.regional] ?? "Indisponível" : ref.padrao!;
        const fonte = manual ? fonteDo(dados, d.campo) || "Fonte pendente" : ref.regional
          ? "Referência regional da Revisão" : "Padrão metodológico implementado · WFLDB";
        return <li key={d.campo}><strong>{d.rotulo}</strong>: {String(valor).replace(".", ",")} {textoUnidade(d.unidade)}<br /><small>{fonte}</small></li>;
      })}</ul>
      <details><summary>Fonte e versão das referências regionais</summary><p>{inventario.revisao.contexto.fazenda.regiao.nome}</p>
        <p className="mt-erosao-reference-source">{inventario.revisao.contexto.origemFatores || "Fonte regional indisponível"}<br />Versão: {inventario.revisao.contexto.versaoRegional}</p></details>
      {!substituir && dados?.soloErodidoMedidoKgHaAno && <p>A medição de solo erodido será mantida e tem prioridade sobre os fatores de erosão. Se o número estiver vazio, continuará pendente.</p>}
      <div className="mt-actions"><button type="button" onClick={() => setConfirmando(false)}>Manter dados</button>
        {!somenteLeitura && <button type="button" className="mt-primary" onClick={() => { onChange({ ...(substituir ? {} : dados), fatoresRegionaisConfirmados: true }); setConfirmando(false); }}>Confirmar fatores regionais</button>}</div>
    </Dialogo>}
  </>;
}

export function ResumoErosaoCiclo({ documento, inventario }: { documento: DocumentoAgricola; inventario: Inventario }) {
  const erosao = documento.erosao;
  if (!erosao) return <p>Erosão ainda não informada.</p>;
  const dados = erosao.modo === "CONSOLIDADA" ? [{ nome: "Ciclo consolidado", dados: erosao.consolidada }] : erosao.recortes.map(recorte => ({ nome: nomeTalhao(inventario, recorte.talhaoId), dados: recorte.dados }));
  return <ul>{dados.map(item => <li key={item.nome}><strong>{item.nome}</strong>: {!item.dados ? "Pendente" : estadoFonte(item.dados)}
    {item.dados && <ul>{definicoes.filter(definicao => item.dados?.[definicao.campo] || fonteDo(item.dados, definicao.campo)).map(definicao => <li key={definicao.campo}>{definicao.rotulo}: {item.dados?.[definicao.campo]?.valor?.replace(".", ",") || "Número pendente"} {textoUnidade(item.dados?.[definicao.campo]?.unidade ?? definicao.unidade)} · {fonteDo(item.dados, definicao.campo) || "Fonte pendente"}</li>)}</ul>}
  </li>)}</ul>;
}

export function dadosErosaoVazios(): ErosaoDados {
  return {};
}

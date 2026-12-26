import { SelectAgricola, BotaoAgricola } from "./ControlesAgricolas";
import { dataCivil, formatarDuasCasas } from "./formatacaoTrabalho";
import { AjudaContextual } from "./AjudaContextual";
import { useEffect, useState } from "react";
import { ciclosApi, type Ciclo, type DocumentoAgricola, type Ocupacao, type TipoOcupacao } from "./ciclosApi";
import type { Inventario } from "./trabalhoApi";

export const tiposOcupacao = { CONSORCIO: "Consórcio na mesma área", AREAS_SEPARADAS: "Cultivos em áreas separadas" };
const chave = (o: Pick<Ocupacao, "cicloId" | "talhaoId">) => `${o.cicloId}/${o.talhaoId}`;
const periodoValido = (d: DocumentoAgricola) => /^\d{4}-\d{2}-\d{2}$/.test(d.dataInicial) && /^\d{4}-\d{2}-\d{2}$/.test(d.dataFinal) && d.dataInicial <= d.dataFinal;

export function OcupacaoCiclo({ token, cicloId, documento, inventario, alterar }: {
  token: string; cicloId: string; documento: DocumentoAgricola; inventario: Inventario; alterar: (d: DocumentoAgricola) => void;
}) {
  const [ciclos, setCiclos] = useState<Ciclo[]>([]), [erro, setErro] = useState(""), [carregando, setCarregando] = useState(true);
  async function carregar() {
    setCarregando(true);
    try { setCiclos((await ciclosApi.listar(token, inventario.revisao.id)).ciclos); setErro(""); }
    catch (e) { setErro(e instanceof Error ? e.message : "Não foi possível consultar os outros Ciclos. Confira sua conexão e tente novamente antes de classificar a ocupação da área."); }
    finally { setCarregando(false); }
  }
  useEffect(() => { void carregar(); }, [token, inventario.revisao.id, cicloId]);
  const semTalhoes = inventario.revisao.modoTerritorial === "SEM_TALHOES";
  const nomeEscopo = (id: string | null) => id === null ? "Fazenda" : inventario.revisao.contexto.talhoes.find(t => t.id === id)?.nome ?? `Talhão fora do contexto (${id})`;
  const periodoInformado = periodoValido(documento);
  const areaSelecionada = semTalhoes || documento.talhaoIds.length > 0;
  const podeConferir = !carregando && !erro && periodoInformado && areaSelecionada;
  const compartilhados = (podeConferir ? ciclos : []).filter(c => c.id !== cicloId && c.estado !== "DESCARTADO" && periodoValido(c.documento)
    && documento.dataInicial <= c.documento.dataFinal && c.documento.dataInicial <= documento.dataFinal)
    .flatMap(ciclo => (semTalhoes ? [null] : documento.talhaoIds.filter(id => ciclo.documento.talhaoIds.includes(id))).map(talhaoId => ({ ciclo, talhaoId })));
  const ocupacoes = documento.ocupacoes ?? [];
  function classificar(ciclo: Ciclo, talhaoId: string | null, tipo: string) {
    const restantes = ocupacoes.filter(o => chave(o) !== chave({ cicloId: ciclo.id, talhaoId }));
    alterar({ ...documento, ocupacoes: tipo ? [...restantes, { cicloId: ciclo.id, talhaoId, tipo: tipo as TipoOcupacao }] : restantes });
  }
  const inativas = ocupacoes.filter(o => !compartilhados.some(c => chave(o) === chave({ cicloId: c.ciclo.id, talhaoId: c.talhaoId })));
  return <section className="mt-area-distribution" aria-label="Ocupação simultânea"><div className="mt-factor-heading"><h3>Ocupação simultânea</h3><AjudaContextual sobre="ocupação simultânea">Indica como duas culturas ocupam a Fazenda ou o mesmo Talhão em datas coincidentes. Escolha Consórcio quando compartilham a mesma área ou Áreas separadas quando ocupam partes distintas. Cultivos sucessivos podem usar a mesma área em períodos diferentes. Os dias inicial e final contam para identificar a sobreposição.</AjudaContextual></div>
    <button disabled={carregando} onClick={() => void carregar()}>Atualizar Ciclos para conferência</button>
    {carregando && <p role="status">Consultando os Ciclos da Revisão…</p>}
    {erro && <p role="alert" className="mt-error">{erro}</p>}
    {!carregando && !erro && !compartilhados.length && <p>{!periodoInformado ? "Informe um período válido para conferir a ocupação." : !areaSelecionada ? "Selecione os Talhões para conferir a ocupação." : "Nenhum outro Ciclo compartilha o período e a área selecionados."}</p>}
    <div className="mt-form-grid">{compartilhados.map(({ ciclo, talhaoId }) => {
      const local = ocupacoes.find(o => chave(o) === chave({ cicloId: ciclo.id, talhaoId }));
      const outro = ciclo.documento.ocupacoes?.find(o => o.cicloId === cicloId && o.talhaoId === talhaoId);
      const area = talhaoId === null ? ciclo.documento.area.valor : ciclo.documento.areasTalhoes?.find(a => a.talhaoId === talhaoId)?.area.valor;
      return <section className="mt-area-parcel" key={chave({ cicloId: ciclo.id, talhaoId })}><h4>Ciclo {ciclo.numero} · {ciclo.documento.nome || "Sem nome"}</h4>
        <p>{nomeEscopo(talhaoId)} · {area ? `${formatarDuasCasas(area)} ha` : "Área pendente"} · {dataCivil(ciclo.documento.dataInicial)} a {dataCivil(ciclo.documento.dataFinal)}</p>
        <label>Ocupação com Ciclo {ciclo.numero} em {nomeEscopo(talhaoId)}<SelectAgricola aria-label={`Ocupação com Ciclo ${ciclo.numero} em ${nomeEscopo(talhaoId)}`} value={local?.tipo ?? ""} onChange={e => classificar(ciclo, talhaoId, e.target.value)}>
          <option value="">{outro ? "Usar declaração do outro Ciclo" : "Selecione a ocupação"}</option>
          {Object.entries(tiposOcupacao).map(([id, nome]) => <option key={id} value={id}>{nome}</option>)}
        </SelectAgricola></label>
        {outro && <p>Declarado no Ciclo {ciclo.numero}: {tiposOcupacao[outro.tipo]}.</p>}
        {local && outro && local.tipo !== outro.tipo && <p>As declarações divergem. Confira a ocupação da área nos dois Ciclos.</p>}
      </section>;
    })}</div>
    {podeConferir && !!inativas.length && <details><summary>Declarações fora do período ou da área selecionada</summary><p>Confira se ainda precisa manter estas declarações.</p>
      <ul>{inativas.map(o => <li key={chave(o)}>Ciclo {ciclos.find(c => c.id === o.cicloId)?.numero ?? o.cicloId} · {nomeEscopo(o.talhaoId)} · {tiposOcupacao[o.tipo]}
        <BotaoAgricola onClick={() => alterar({ ...documento, ocupacoes: ocupacoes.filter(atual => chave(atual) !== chave(o)) })}>Retirar esta classificação</BotaoAgricola></li>)}</ul>
    </details>}
    {!!compartilhados.length && <p>Nas áreas separadas, a soma de todos os cultivos simultâneos deve caber na área disponível registrada na Revisão. No consórcio, os hectares podem ser compartilhados.</p>}
  </section>;
}

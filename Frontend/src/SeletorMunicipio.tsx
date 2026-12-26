import { useId } from "react";
import { normalizarBusca } from "./formatacaoTrabalho";
import type { Municipio } from "./trabalhoApi";

export type EscolhaMunicipio = { uf: string; buscaMunicipio: string; municipioId: string };

export function SeletorMunicipio({ municipios, escolha, onChange }: {
  municipios: Municipio[]; escolha: EscolhaMunicipio; onChange: (escolha: EscolhaMunicipio) => void;
}) {
  const id = useId();
  const estados = [...new Map(municipios.map(m => [m.uf, m.estado])).entries()].sort((a, b) => a[1].localeCompare(b[1], "pt-BR"));
  const busca = normalizarBusca(escolha.buscaMunicipio);
  const encontrados = municipios.filter(m => m.uf === escolha.uf && normalizarBusca(m.nome).includes(busca))
    .sort((a, b) => a.nome.localeCompare(b.nome, "pt-BR"));
  return <>
    <label><span id={`${id}-uf`}>Estado (UF)</span><select aria-labelledby={`${id}-uf`} value={escolha.uf} required onChange={e => onChange({ uf: e.target.value, buscaMunicipio: "", municipioId: "" })}>
      <option value="">Selecione o estado</option>{estados.map(([uf, nome]) => <option key={uf} value={uf}>{nome} ({uf})</option>)}
    </select></label>
    <label>Buscar município (opcional)<input type="search" value={escolha.buscaMunicipio} disabled={!escolha.uf} placeholder="Nome do município"
      onChange={e => onChange({ ...escolha, buscaMunicipio: e.target.value, municipioId: "" })} /></label>
    <label className="mt-wide"><span id={`${id}-municipio`}>Município</span><select aria-labelledby={`${id}-municipio`} value={escolha.municipioId} required disabled={!escolha.uf}
      onChange={e => onChange({ ...escolha, municipioId: e.target.value })}>
      <option value="">{!escolha.uf ? "Selecione o estado primeiro" : encontrados.length ? "Selecione o município" : "Sem resultados"}</option>
      {encontrados.map(m => <option key={m.id} value={m.id}>{m.nome} / {m.uf}</option>)}
    </select></label>
    {escolha.uf && !encontrados.length && <p className="mt-wide" role="status">Nenhum município encontrado neste estado. Confira o nome ou limpe a busca.</p>}
  </>;
}

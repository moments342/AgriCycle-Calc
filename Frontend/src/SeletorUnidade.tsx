import { useId, useState } from "react";
import type { Medida } from "./ciclosApi";
import { SelectAgricola } from "./ControlesAgricolas";
import { converterMedida, producaoEmToneladas } from "./conversaoMedida";
import { Dialogo } from "./Organizacao";
import "./seletorUnidade.css";

type Props = {
  medida: Medida;
  rotulo: string;
  campo?: string;
  compacto?: boolean;
  opcoes?: string[];
  areaSafraHa?: string;
  onChange: (medida: Medida) => void;
};

export function unidadeHumana(unidade: string) {
  return (({ fracao: "fração", razao: "razão", un: "peças", "un/ha": "peças/ha" } as Record<string, string>)[unidade] || unidade)
    .replace(/CO2/g, "CO₂").replace(/NO3/g, "NO₃").replace(/N2O/g, "N₂O");
}

function numeroExato(valor: string) {
  if (!/^\d+([.,]\d+)?$/.test(valor)) return valor;
  const [inteiro, fracao] = valor.split(/[.,]/);
  return BigInt(inteiro).toLocaleString("pt-BR") + (fracao ? "," + fracao : "");
}

export function SeletorUnidade({ medida, rotulo, campo, compacto, opcoes = ["fracao", "%"], areaSafraHa, onChange }: Props) {
  const id = useId();
  const [destino, setDestino] = useState("");
  function selecionar(unidade: string) {
    if (unidade === medida.unidade) return;
    // Sem número, com zero equivalente ou com duas grafias da mesma razão, não há escolha ambígua.
    const semMudanca = /^0+([.,]0+)?$/.test(medida.valor) || ["C/N", "razao"].includes(medida.unidade);
    if (!medida.valor || (semMudanca && "valor" in converterMedida(medida, unidade))) {
      onChange({ ...medida, unidade });
    } else setDestino(unidade);
  }
  function aplicar(valor: string) {
    onChange({ ...medida, valor, unidade: destino });
    setDestino("");
  }
  const conversao = destino ? converterMedida(medida, destino) : null;
  const totalAtual = areaSafraHa && destino ? producaoEmToneladas(areaSafraHa, medida) : null;
  const totalMantido = areaSafraHa && totalAtual ? producaoEmToneladas(areaSafraHa, { ...medida, unidade: destino }) : null;

  return <>
    <label><span id={id}>{compacto ? "Unidade" : rotulo}</span>
      <SelectAgricola data-requisito-campo={campo} aria-label={compacto ? rotulo : undefined} aria-labelledby={compacto ? undefined : id}
        value={medida.unidade} onChange={e => selecionar(e.target.value)}>
        {opcoes.map(u => <option key={u} value={u}>{unidadeHumana(u)}</option>)}
      </SelectAgricola>
    </label>
    {conversao && <Dialogo titulo="Trocar unidade" ocupado={false} onFechar={() => setDestino("")}>
      <p>Você informou <strong>{numeroExato(medida.valor)} {unidadeHumana(medida.unidade)}</strong>.</p>
      {"aviso" in conversao ? <p>{conversao.aviso}</p> : <p>Converter preserva a medida original. Manter o número altera o valor usado nos cálculos.</p>}
      <div className="mt-unit-options">
        {"valor" in conversao && <button type="button" className="mt-primary" onClick={() => aplicar(conversao.valor)}>
          Converter para {numeroExato(conversao.valor)} {unidadeHumana(destino)}
          {totalAtual && <span>Produção de {numeroExato(totalAtual)} t</span>}
        </button>}
        <button type="button" onClick={() => aplicar(medida.valor)}>
          Manter {numeroExato(medida.valor)} {unidadeHumana(destino)}
          {totalMantido && <span>Produção de {numeroExato(totalMantido)} t</span>}
        </button>
        <button type="button" className="mt-text" onClick={() => setDestino("")}>Cancelar</button>
      </div>
    </Dialogo>}
  </>;
}

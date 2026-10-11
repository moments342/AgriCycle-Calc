import { useEffect, useState } from "react";
import { ciclosApi, type Ciclo, type RequisitosCalculo } from "./ciclosApi";
import type { ContextoInventario } from "./trabalhoApi";
import { revisoesApi } from "./revisoesApi";

/** Uma consulta compartilhada pela revisão, confirmação e orientação detalhada. Não salva nem calcula. */
export function useRequisitosCalculo(token: string, ciclo: Ciclo, contexto: ContextoInventario, confirmado: boolean, ativo: boolean) {
  const [tentativa, setTentativa] = useState(0);
  const chave = JSON.stringify([token, ciclo.id, ciclo.versao, ciclo.revisaoId, ciclo.estado, ciclo.documento.schemaVersao, contexto, confirmado, tentativa]);
  const [consulta, setConsulta] = useState<{ chave: string; dados: RequisitosCalculo | null; erro: string; carregando: boolean } | null>(null);
  useEffect(() => {
    if (!ativo || !confirmado) return;
    let vigente = true;
    setConsulta({ chave, dados: null, erro: "", carregando: true });
    void (async () => {
      try {
        const [base, revisao] = await Promise.all([ciclosApi.listar(token, ciclo.revisaoId), revisoesApi.obter(token, ciclo.revisaoId)]);
        if (!vigente) return;
        if (JSON.stringify(revisao.contexto) !== JSON.stringify(contexto)) throw new Error("O contexto da Revisão mudou. Reabra o Inventário para conferir as referências atuais.");
        if (base.revisaoVersao !== revisao.versao) throw new Error("A Revisão mudou durante a consulta. Atualize a consulta.");
        const salvo = base.ciclos.find(c => c.id === ciclo.id);
        if (salvo?.versao !== ciclo.versao || salvo.estado !== ciclo.estado) throw new Error("O Ciclo mudou no servidor. Reabra o preenchimento para conferir a versão atual.");
        const dados = await ciclosApi.requisitos(token, ciclo.id);
        if (!vigente) return;
        if (dados.cicloId !== ciclo.id || dados.revisaoId !== ciclo.revisaoId || dados.cicloVersao !== ciclo.versao
          || dados.revisaoVersao !== base.revisaoVersao || dados.schemaVersao !== ciclo.documento.schemaVersao || dados.avaliacaoVersao !== "requisitos-calculo-v3")
          throw new Error("A avaliação recebida não corresponde às versões confirmadas. Atualize a consulta.");
        setConsulta({ chave, dados, erro: "", carregando: false });
      } catch (e) {
        if (vigente) setConsulta({ chave, dados: null, erro: e instanceof Error ? e.message : "Não foi possível consultar os requisitos.", carregando: false });
      }
    })();
    return () => { vigente = false; };
  }, [chave, ativo]);
  const atual = ativo && confirmado && consulta?.chave === chave;
  return {
    dados: atual ? consulta.dados : null,
    erro: atual ? consulta.erro : "",
    carregando: ativo && confirmado && (!atual || consulta.carregando),
    atualizar: () => setTentativa(v => v + 1),
  };
}

export type ConsultaRequisitosCalculo = ReturnType<typeof useRequisitosCalculo>;

import { createContext, useCallback, useContext, useEffect, useRef, useState } from "react";
import { enderecoTrabalho, lerRotaTrabalho, type RotaTrabalho } from "./rotasTrabalho";

const chave = "agricycleNavegacao";
type Posicao = { sessao: string; indice: number };
function posicao(): Posicao | undefined {
  const valor = window.history.state?.[chave];
  return typeof valor?.sessao === "string" && Number.isInteger(valor?.indice) ? valor : undefined;
}

export function useHistoricoTrabalho(antesDeSair: () => Promise<boolean>) {
  const [rota, setRota] = useState(() => lerRotaTrabalho(window.location.hash));
  const atual = useRef({ rota, posicao: posicao() ?? { sessao: crypto.randomUUID(), indice: 0 } });
  const guarda = useRef(antesDeSair), geracao = useRef(0), confirmacao = useRef<Promise<boolean> | null>(null);
  guarda.current = antesDeSair;
  const podeSair = useCallback(() => {
    confirmacao.current ??= Promise.resolve().then(() => guarda.current()).catch(() => false).finally(() => { confirmacao.current = null; });
    return confirmacao.current;
  }, []);
  const registrar = useCallback((proxima: RotaTrabalho, substituir = false) => {
    const endereco = enderecoTrabalho(proxima);
    if (endereco === enderecoTrabalho(atual.current.rota) && !substituir) return;
    geracao.current++;
    const lugar = { ...atual.current.posicao, indice: atual.current.posicao.indice + (substituir ? 0 : 1) };
    window.history[substituir ? "replaceState" : "pushState"]({ ...window.history.state, [chave]: lugar }, "", endereco);
    atual.current = { rota: proxima, posicao: lugar }; setRota(proxima);
  }, []);
  const ir = useCallback(async (proxima: RotaTrabalho) => {
    if (enderecoTrabalho(proxima) === enderecoTrabalho(atual.current.rota)) return;
    const pedido = ++geracao.current;
    if (await podeSair() && pedido === geracao.current) registrar(proxima);
  }, [podeSair, registrar]);
  const atualizar = useCallback((campos: Partial<RotaTrabalho>, substituir = false) => registrar({ ...atual.current.rota, ...campos }, substituir), [registrar]);
  useEffect(() => {
    // A entrada inicial também precisa de índice para poder desfazer uma saída recusada.
    window.history.replaceState({ ...window.history.state, [chave]: atual.current.posicao }, "", enderecoTrabalho(atual.current.rota));
    async function percorrer() {
      const destino = lerRotaTrabalho(window.location.hash), lugar = posicao();
      if (lugar?.sessao === atual.current.posicao.sessao && lugar.indice === atual.current.posicao.indice
        && enderecoTrabalho(destino) === enderecoTrabalho(atual.current.rota)) return;
      const pedido = ++geracao.current;
      const permitido = await podeSair();
      if (pedido !== geracao.current) return;
      if (permitido) {
        const novaPosicao = lugar?.sessao === atual.current.posicao.sessao ? lugar : { ...atual.current.posicao, indice: atual.current.posicao.indice + 1 };
        window.history.replaceState({ ...window.history.state, [chave]: novaPosicao }, "", enderecoTrabalho(destino));
        atual.current = { rota: destino, posicao: novaPosicao }; setRota(destino);
      } else {
        // Volta à entrada original sem criar entradas, mantendo também o Avançar.
        const distancia = lugar?.sessao === atual.current.posicao.sessao ? atual.current.posicao.indice - lugar.indice : -1;
        if (distancia) window.history.go(distancia);
      }
    }
    window.addEventListener("popstate", percorrer);
    return () => { geracao.current++; window.removeEventListener("popstate", percorrer); };
  }, [podeSair]);
  return { rota, ir, registrar, atualizar };
}

export const ContextoNavegacaoTrabalho = createContext<ReturnType<typeof useHistoricoTrabalho> | null>(null);
export function useNavegacaoTrabalho() {
  const valor = useContext(ContextoNavegacaoTrabalho);
  if (!valor) throw new Error("A navegação deve estar dentro de Meu trabalho.");
  return valor;
}

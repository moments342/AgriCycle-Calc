import { useRef } from "react";

/** Reenvia a mesma chave após falha de rede; uma edição constitui outro comando. */
export function useComando() {
  const ultimo = useRef({ conteudo: "", chave: "" });
  return <T extends object,>(dados: T) => {
    const conteudo = JSON.stringify(dados);
    if (ultimo.current.conteudo !== conteudo) ultimo.current = { conteudo, chave: crypto.randomUUID() };
    return { ...dados, chaveIdempotente: ultimo.current.chave };
  };
}

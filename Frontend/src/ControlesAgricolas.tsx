import { createContext, forwardRef, useContext, type ComponentPropsWithoutRef } from "react";

/** Bloqueia edição agrícola sem bloquear ajuda e navegação de consulta. */
export const ContextoLeituraAgricola = createContext(false);
export const InputAgricola = forwardRef<HTMLInputElement, ComponentPropsWithoutRef<"input">>((props, ref) => {
  const leitura = useContext(ContextoLeituraAgricola);
  return <input {...props} ref={ref} disabled={leitura || props.disabled} />;
});
export const SelectAgricola = forwardRef<HTMLSelectElement, ComponentPropsWithoutRef<"select">>((props, ref) => {
  const leitura = useContext(ContextoLeituraAgricola);
  return <select {...props} ref={ref} disabled={leitura || props.disabled} />;
});
export const BotaoAgricola = forwardRef<HTMLButtonElement, ComponentPropsWithoutRef<"button">>((props, ref) => {
  const leitura = useContext(ContextoLeituraAgricola);
  return <button {...props} ref={ref} disabled={leitura || props.disabled} />;
});
export const TextareaAgricola = forwardRef<HTMLTextAreaElement, ComponentPropsWithoutRef<"textarea">>((props, ref) => {
  const leitura = useContext(ContextoLeituraAgricola);
  return <textarea {...props} ref={ref} disabled={leitura || props.disabled} />;
});

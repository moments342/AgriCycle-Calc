const desenhos = {
  overview: <><rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" /><rect x="3" y="14" width="7" height="7" rx="1" /><rect x="14" y="14" width="7" height="7" rx="1" /></>,
  context: <path d="m3 6 6-3 6 3 6-3v15l-6 3-6-3-6 3V6Zm6-3v15m6-12v15" />,
  cycles: <path d="M6 5h11l-2-2m3 16H7l2 2M4 8a8 8 0 0 0 0 8m16-8a8 8 0 0 1 0 8" />,
  results: <path d="M4 3v17h17M9 16V9m5 7V5m5 11v-4" />,
  exports: <path d="M12 3v12m-4-4 4 4 4-4M4 16v5h16v-5" />,
  history: <path d="M3 11a9 9 0 1 1 3 8M3 4v7h7m2-4v6l4 2" />,
  field: <path d="M4 20V7l8-4 8 4v13H4ZM8 20V9m4 11V7m4 13V9" />,
  plus: <path d="M12 5v14M5 12h14" />,
  up: <path d="M12 20V4m-6 6 6-6 6 6" />,
  down: <path d="M12 4v16m-6-6 6 6 6-6" />,
  chevron: <path d="m6 9 6 6 6-6" />,
  arrow: <path d="M4 12h16m-6-6 6 6-6 6" />,
  back: <path d="M20 12H4m6-6-6 6 6 6" />,
  more: <><circle cx="5" cy="12" r="1" /><circle cx="12" cy="12" r="1" /><circle cx="19" cy="12" r="1" /></>,
  trash: <path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7" />,
};

export function IconeInventario({ nome }: { nome: keyof typeof desenhos }) {
  return <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{desenhos[nome]}</svg>;
}

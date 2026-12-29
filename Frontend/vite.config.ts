import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react(), {
    name: "catalogos-publicos",
    enforce: "pre",
    transform(conteudo, id) {
      if (!/\/(catalogo-insumos-icv|metais-produtos-icv|defensivos-icv)-v1\.json$/.test(id)) return;
      // O navegador precisa dos produtos e de seus identificadores, sem os metadados da origem.
      const dados = JSON.parse(conteudo);
      for (const produto of dados.produtos) {
        delete produto.celula;
        delete produto.fonte;
        if (produto.grupo) produto.grupo = produto.grupo.replace(/ na planilha$/i, "");
      }
      return JSON.stringify({ produtos: dados.produtos, versao: id.endsWith("/metais-produtos-icv-v1.json") ? dados.versao : undefined });
    },
  }],
});



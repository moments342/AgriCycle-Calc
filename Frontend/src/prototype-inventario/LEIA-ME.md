# Protótipo descartável da página do Inventário

Pergunta: qual hierarquia facilita começar e retomar os Ciclos sem dispersar as ações da Revisão?

Abra **`prototipo-inventario.html`** diretamente no navegador. Ele reúne HTML, CSS, JavaScript e marca em um único arquivo e não precisa de servidor.

Os arquivos `index.html`, `prototype.css` e `prototype.js` são as fontes separadas da mesma demonstração. Para servi-los localmente, execute na raiz do repositório:

```powershell
python -m http.server 15743 --bind 127.0.0.1 --directory Frontend/src/prototype-inventario
```

Abra `http://127.0.0.1:15743/?variant=A`.

- **A · Área de trabalho:** abas, estado vazio com ação principal e contexto lateral.
- **B · Navegação lateral:** áreas à esquerda e lista de trabalho na área principal.
- **C · Percurso guiado:** preparação, Ciclos e revisão como sequência; próximo passo em destaque.

A barra inferior troca as propostas, também pelas setas do teclado. A escolha fica no parâmetro `variant` da URL. O seletor de cenário alterna entre vazio e dois Ciclos fictícios. É possível adicionar e editar exemplos em memória. “Estado da demonstração” expõe o estado completo e a intenção da proposta.

Os nomes do ambiente reproduzem o print; período e Ciclos são dados de demonstração. Não há API, autenticação, armazenamento local, cálculo ou persistência. Recarregar descarta o preenchimento. A pasta não é importada pela aplicação nem é uma entrada do build de produção. A barra só pertence a estes arquivos descartáveis.

A sintaxe JavaScript foi conferida. A inspeção visual no navegador integrado não foi concluída porque ele não conseguiu acessar a prévia local; não há certificação visual ou funcional de produção.

**Decisão pendente:** comparar as propostas e escolher uma estrutura ou combinação. Nenhuma alternativa foi incorporada à página real. O registro em branch descartável e a eventual implementação só fazem sentido após essa escolha e em uma etapa própria.

# Protótipos da seção de insumos agrícolas

Comparação descartável de três organizações da mesma seção, mantendo o entorno do editor de Ciclos. Dados de demonstração ficam somente na memória; nenhuma aplicação é enviada à API.

Com o frontend rodando (`npm run dev`, na pasta Frontend), abra:

- Lista compacta: http://localhost:5173/src/prototype-insumos/index.html?variant=A
- Tabela de aplicações: http://localhost:5173/src/prototype-insumos/index.html?variant=B
- Preenchimento guiado: http://localhost:5173/src/prototype-insumos/index.html?variant=C

A barra inferior alterna as opções. As setas do teclado também alternam quando nenhum campo está em edição. Os mesmos dados locais acompanham a troca de opção. Reiniciar restaura a demonstração.

É possível adicionar, remover, ordenar e renomear etapas; editar produtos, quantidades e unidades; abrir composição e metais; e percorrer as etapas do preenchimento guiado. A remoção oferece Desfazer. A navegação ao redor é ilustrativa e permanece igual nas três opções.

Nenhuma opção foi aplicada à interface de produção. A promoção de uma proposta depende da escolha do usuário.

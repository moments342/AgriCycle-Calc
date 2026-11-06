# Recursos da exportação

`snapshot-v1.schema.json` e `manifest-v1.schema.json` são os schemas locais validados durante a geração; o contrato de CSV está em `PacoteIcv` e é descrito no manifesto de cada pacote.

Noto Sans Regular e Bold, obtidas em 06/11/2026 do repositório oficial [notofonts/noto-fonts](https://github.com/notofonts/noto-fonts), em `hinted/ttf/NotoSans/`. Os bytes são versionados junto com a licença OFL (`OFL.txt`); nenhuma fonte é baixada durante a geração. SHA-256:

- `NotoSans-Regular.ttf`: `b85c38ecea8a7cfb39c24e395a4007474fa5a4fc864f6ee33309eb4948d232d5`.
- `NotoSans-Bold.ttf`: `c976e4b1b99edc88775377fcc21692ca4bfa46b6d6ca6522bfda505b28ff9d6a`.

PDFBox/XMPBox 3.0.8 e veraPDF Jakarta 1.30.3 estão fixados no POM. O perfil sRGB é incorporado ao documento; o veraPDF valida o artefato inteiro antes de persistir. Bibliotecas preservam suas licenças nos JARs distribuídos pelo Maven (Apache 2.0 e a opção MPL 2.0 do veraPDF).

## Bibliografia

`bibliografia-v1.json` preserva 23 registros da seção bibliográfica de `Methodologies`, extraídos por leitura do XML de `Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx` em 06/11/2026. Arquivo original preservado, sem salvar nem recalcular. SHA-256: `9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec`.

Cada registro mantém a célula de origem e a lista dos motores associados. Seleção do catálogo:

| Uso | Células bibliográficas |
| --- | --- |
| Amônia | C59, C60, C63, C81, C107, C108 |
| Nitrato | C63, C83, C108 |
| NO2 e captura de carbono | C108 |
| N2O | C63, C99 |
| CO2 de calcário/ureia | C97 |
| Queima de biomassa | C97, C99 |
| Mudança de uso da terra | C77, C90, C110 |
| Metais | C73, C89, C108, C111 |
| Fósforo na água | C63, C108, C117 |
| Pesticidas | C64, C67, C75, C84, C109, C120 |
| Operações históricas, quando aplicáveis | C81, C107 |
| Qualidade dos dados (adiada no MVP, #67) | C119 |

Normalização apenas de espaços, quebras e hífens tipográficos/opcionais. Autores, títulos, anos, edições, URLs e datas históricas de acesso não foram completados nem atualizados; diferenças ou erros bibliográficos do original não são corrigidos silenciosamente. A seleção reflete as bases metodológicas descritas no projeto e não certifica cada publicação ou a observação de campo do cenário.

`ReferenciasBibliograficas` seleciona uma vez as citações dos motores atuais do recorte e ignora registros com `adiadaNoMvp: true` (C119). A lista com versão/proveniência é congelada no snapshot de cada nova exportação. O PDF lê essa lista preservada e não exibe nome de arquivo, aba ou célula. Arquivos existentes continuam imutáveis e a geração não lê o XLSX nem acessa a rede. A retomada da avaliação de qualidade está na [melhoria #67](https://github.com/moments342/AgriCycle-Calc/issues/67).

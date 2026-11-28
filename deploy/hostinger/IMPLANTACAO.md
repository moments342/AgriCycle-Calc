# Implantação inicial — 27/11/2026

## Ambiente

- Hostinger KVM 2, VPS `2204510`, Campinas, Ubuntu 24.04 com Docker.
- IPv4: `189.24.26.202`.
- Endereço temporário validado: `https://srv2204510.hstgr.cloud`.
- Domínio solicitado: `agcalc.com.br`, com `www` redirecionado ao domínio principal.
- Aplicação baseada no commit `18467b20`, com os arquivos de infraestrutura desta pasta.
- Instalação em `/opt/agcalc/app`, Compose em `/opt/agcalc/app/deploy/hostinger`.

## Dados e acessos

Banco PostgreSQL novo, sem importação dos dados locais. Há exatamente duas contas ativas: `admin@agcalc.com.br` (ADMINISTRADOR) e `teste@agcalc.com.br` (USUARIO / Assistente técnico). Não há Projetos, Fazendas ou Inventários de demonstração. Os catálogos necessários ao sistema são inicializados normalmente.

As senhas são diferentes e geradas aleatoriamente. Os arquivos locais de acesso e a chave SSH estão em `.runtime/agcalc-vps`, ignorados pelo Git e com acesso restrito à conta Windows que realizou a implantação. A configuração `.env` e o arquivo de inicialização de contas na VPS têm permissão `600`; a pasta da implantação tem acesso restrito ao root. Nenhuma senha ou chave privada pertence a este registro.

## Verificações realizadas

- Suíte completa do backend em Java 21/Linux: 649 testes, nenhuma falha ou erro e 31 ignorados. Dois testes históricos da issue 35 foram alinhados à retirada da preparação manual; a classe também passou isoladamente (8 testes).
- Imagens do backend e frontend compiladas na VPS. O frontend inclui o logotipo e o catálogo compartilhados com a raiz/backend e chama a API pela mesma origem.
- Docker Compose e Caddyfile validados. API executada com usuário sem privilégios; banco e API saudáveis.
- HTTPS do hostname temporário validado pelo Windows/curl, pelo navegador Chrome e a partir da própria VPS.
- Login, persistência da sessão após recarregar e logout validados no Chrome em desktop (administrador) e celular (teste), sem erros de script/rede.
- Administrador visualiza exatamente duas contas. A conta de teste não acessa a administração; a API responde 403 a essa tentativa.
- Ambas as contas consultam listas vazias de Projetos e Inventários.
- Portas públicas 80/443 acessíveis. PostgreSQL 5432 e API local 18080 bloqueados externamente. SSH liberado no firewall da Hostinger somente para o IP administrativo autorizado.
- Banco em volume Docker persistente `agcalc_postgres_data`.
- Primeiro backup restaurado com sucesso em PostgreSQL descartável, sem rede: duas contas e zero Projetos/Inventários recuperados.
- Cron ativo e fuso do servidor `Etc/UTC`; backup local diário às 06:00 UTC, equivalente a 02:00 em Cuiabá, com retenção de 14 dias.

## DNS e conclusão do domínio

No Registro.br, o modo avançado foi ativado e estes registros foram salvos com confirmação de sucesso:

| Tipo | Nome | Destino |
| --- | --- | --- |
| A | agcalc.com.br | 189.24.26.202 |
| CNAME | www.agcalc.com.br | agcalc.com.br |

Na verificação inicial após salvar, os resolvedores públicos ainda devolviam a zona anterior, sem endereço A. Isso não confirma funcionamento do domínio definitivo. O serviço temporário já funciona com certificado válido. A conclusão requer confirmar o registro público, o certificado de `agcalc.com.br`, o redirecionamento de `www` e os logins pelo domínio definitivo.

Não foram criadas caixas de e-mail nem configurada uma cópia externa do backup. Os backups locais não protegem contra perda da própria VPS.

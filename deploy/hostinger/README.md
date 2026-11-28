# AgCalc na VPS Hostinger

Implantação para `agcalc.com.br`: Docker Compose com frontend React servido pelo Caddy, backend Java 21 e PostgreSQL 16. Somente Caddy publica portas de aplicação na internet (80/443). A API também tem acesso local em `127.0.0.1:18080` para manutenção; o banco não publica portas.

## Primeira implantação

1. Inicializar a VPS com Ubuntu 24.04 e Docker. Configurar acesso SSH por chave e firewall para SSH, HTTP e HTTPS.
2. Copiar este repositório para `/opt/agcalc/app`, incluindo os arquivos desta pasta.
3. Copiar `.env.example` para `.env`, gerar senhas diferentes para banco e administrador e aplicar `chmod 600 .env`. Nunca versionar esse arquivo ou credenciais de contas.
4. Executar `docker compose config --quiet` e `docker compose up -d --build` nesta pasta. O PostgreSQL inicia em volume novo e o Flyway cria o schema. Catálogos do sistema são carregados pelo aplicativo; não são importados dados de trabalho locais.
5. O seed cria apenas o administrador de `APP_ADMIN_EMAIL`. Criar a conta de teste com papel `USUARIO` usando a API administrativa; a primeira senha é temporária e deve ser trocada pelo fluxo de autenticação. Os endereços usados como login não criam caixas de e-mail.
6. No Registro.br, apontar o registro A da raiz ao IPv4 da VPS e criar `www` como CNAME para `agcalc.com.br`. Conferir a zona antes da alteração e preservar os demais registros. Caddy emite os certificados quando o DNS aponta corretamente e as portas 80/443 estão acessíveis.
7. Validar login das duas contas, bloqueio das funções administrativas para a conta de teste, dados de trabalho vazios e geração/download de PDF. Remover qualquer projeto de validação pelo fluxo normal antes da entrega, se criado.

`PREVIEW_HOST` permite validar por HTTPS pelo hostname fornecido pela Hostinger enquanto o domínio aguarda apontamento. Ele precisa resolver para a VPS. A aplicação usa URLs relativas para a API em ambos os endereços.

## Operação

Executar os comandos nesta pasta, com a configuração `.env` existente:

```sh
docker compose ps
docker compose logs --tail=100 backend
./backup.sh
docker compose up -d --build
```

Antes de atualizar, gerar um backup. Não usar `docker compose down -v`: essa opção apaga os volumes. Recriar containers preserva os dados, mas trocar o major do PostgreSQL exige migração própria.

Agendar `backup.sh` como root às 06:00 UTC (02:00 em Cuiabá). Os backups locais, com acesso restrito, ficam em `/var/backups/agcalc` por 14 dias. Validar uma restauração em banco separado. Uma cópia externa ainda precisa ser definida: o backup local não protege contra perda da VPS.

O firewall da Hostinger deve permitir HTTP/HTTPS ao público e SSH somente aos IPs administrativos autorizados. Se o IP da conexão administrativa mudar, atualizar essa regra pelo hPanel antes do próximo acesso SSH. Não publicar as portas do PostgreSQL ou da API diretamente.

Para restaurar, criar um banco separado e executar `pg_restore --no-owner --no-privileges` nele. Nunca restaurar sobre o banco em uso sem uma janela de manutenção e backup prévio. Guardar também a chave SSH e a configuração `.env` em armazenamento seguro.

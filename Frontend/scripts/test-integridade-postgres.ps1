param(
    [string]$PgBin = (Split-Path -Parent (Get-Command initdb -ErrorAction Stop).Source),
    [ValidateSet('desktop', 'tablet', 'celular', 'todos')]
    [string]$Projeto = 'todos',
    [switch]$Homologacao
)
$ErrorActionPreference = 'Stop'
$PgBin = (Resolve-Path -LiteralPath $PgBin).Path
$base = (Get-Item -LiteralPath ([IO.Path]::GetTempPath())).FullName.TrimEnd('\', '/')
$nome = 'agricycle-e2e-' + [guid]::NewGuid().ToString('N')
$pasta = (New-Item -ItemType Directory -Path (Join-Path $base $nome)).FullName
$dados = Join-Path $pasta 'dados'
$senha = Join-Path $pasta 'senha'
$anterior = @($env:AGRICYCLE_E2E_PG_PORT, $env:AGRICYCLE_E2E_PG_PASSWORD, $env:PGPASSWORD)

Push-Location (Join-Path $PSScriptRoot '..')
try {
    $env:AGRICYCLE_E2E_PG_PASSWORD = [guid]::NewGuid().ToString('N')
    [IO.File]::WriteAllText($senha, $env:AGRICYCLE_E2E_PG_PASSWORD, [Text.Encoding]::ASCII)
    & "$PgBin/initdb" -D $dados -U agricycle_e2e --encoding=UTF8 --locale=C --auth=scram-sha-256 --pwfile=$senha
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao inicializar o PostgreSQL de teste.' }

    $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
    $listener.Start()
    $porta = $listener.LocalEndpoint.Port
    $listener.Stop()
    # No Windows o servidor pode herdar o pipe de saida do pg_ctl e bloquear o PowerShell.
    # Aguarde apenas o iniciador, sem aguardar os processos filhos do PostgreSQL.
    $log = Join-Path $pasta 'postgres.log'
    $argumentos = 'start -D "{0}" -l "{1}" -o "-p {2} -h 127.0.0.1" -w' -f $dados, $log, $porta
    $controle = Start-Process -FilePath "$PgBin/pg_ctl.exe" -ArgumentList $argumentos -WindowStyle Hidden -PassThru
    $controle.WaitForExit()
    if ($controle.ExitCode -ne 0) {
        if (Test-Path -LiteralPath $log) { Get-Content -LiteralPath $log -Tail 10 }
        throw 'Falha ao iniciar o PostgreSQL de teste.'
    }
    $env:AGRICYCLE_E2E_PG_PORT = "$porta"
    $env:PGPASSWORD = $env:AGRICYCLE_E2E_PG_PASSWORD
    $conexao = @('-h', '127.0.0.1', '-p', "$porta", '-U', 'agricycle_e2e', '-w')
    & "$PgBin/psql" @conexao -X -d postgres -v ON_ERROR_STOP=1 -c 'create database agricycle_e2e;'
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar a base isolada.' }

    $filtro = if ($Homologacao) { '@integridade|@homologacao' } else { '@integridade' }
    $saida = if ($Homologacao) { 'homologacao' } else { 'integridade' }
    $opcoes = @('test', '--grep', $filtro, '--forbid-only', '--reporter=list', "--output=test-results/$saida")
    if ($Projeto -ne 'todos') { $opcoes += "--project=$Projeto" }
    & node node_modules/@playwright/test/cli.js @opcoes
    if ($LASTEXITCODE -ne 0) { throw 'Falha nos testes de integridade do Playwright.' }

    # Sem migracoes ou exportacoes nesta instancia, os testes teriam usado outra base.
    $sql = 'select version(), (select count(*) from flyway_schema_history where success), (select count(*) from inventarios), (select count(*) from ciclos), (select count(*) from exportacoes_inventario);'
    $resultado = & "$PgBin/psql" @conexao -X -d agricycle_e2e -At -v ON_ERROR_STOP=1 -c $sql
    if ($LASTEXITCODE -ne 0) { throw 'Falha na consulta de controle do PostgreSQL.' }
    Write-Output "PostgreSQL | migracoes | inventarios | ciclos | exportacoes"
    Write-Output $resultado
    $totais = $resultado.Split('|')
    $projetos = if ($Projeto -eq 'todos') { 3 } else { 1 }
    $inventarios, $ciclos, $exportacoes = if ($Homologacao) { 9, 15, 6 } else { 3, 3, 2 }
    if ([int]$totais[1] -lt 1 -or [int]$totais[2] -lt ($inventarios * $projetos) -or
        [int]$totais[3] -lt ($ciclos * $projetos) -or [int]$totais[4] -lt ($exportacoes * $projetos)) {
        throw 'Os inventarios e entregas esperados nao foram gravados na base de teste.'
    }
} finally {
    Pop-Location
    $env:AGRICYCLE_E2E_PG_PORT, $env:AGRICYCLE_E2E_PG_PASSWORD, $env:PGPASSWORD = $anterior
    if (Test-Path -LiteralPath (Join-Path $dados 'postmaster.pid')) {
        & "$PgBin/pg_ctl" stop -D $dados -m fast -w
        if ($LASTEXITCODE -ne 0) { throw "Confira o encerramento do PostgreSQL em $dados." }
    }
    $alvo = Get-Item -LiteralPath $pasta
    if ($alvo.Parent.FullName -eq $base -and $alvo.Name -eq $nome -and $nome -match '^agricycle-e2e-[a-f0-9]{32}$' -and !$alvo.LinkType) {
        Remove-Item -LiteralPath $alvo.FullName -Recurse -Force
    }
}

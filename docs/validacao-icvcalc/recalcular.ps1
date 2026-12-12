# PowerShell no Windows com Excel instalado. Nunca abre o original no Excel.
[CmdletBinding()]
param(
    [string] $Planilha,
    [string] $Cenario = '*',
    [switch] $Detalhes,
    [switch] $Integrado,
    [switch] $ReinterpretarIfna
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$hash = '9A2373172FCB05CD200376A93E013AC790FB89EAD97D6DD8E8F96917EDE9F6EC'
if (!$Planilha) { $Planilha = Join-Path $PSScriptRoot '../../Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx' }
$origem = (Resolve-Path -LiteralPath $Planilha).Path
if ((Get-FileHash -LiteralPath $origem).Hash -ne $hash) {
    throw 'Versao da ICVCalc diferente da referencia de junho de 2025. Confira a planilha antes de comparar.'
}
$dir = "$PSScriptRoot/../../Backend/src/test/resources/icvcalc"
if ($Integrado) { $dir += '-integrado' }
$ids = @{}
$casos = @(foreach ($arquivo in Get-ChildItem -LiteralPath $dir -Filter '*.json' -File | Sort-Object Name) {
    $itens = Get-Content -Raw -Encoding UTF8 -LiteralPath $arquivo.FullName | ConvertFrom-Json
    foreach ($item in $itens) {
        if (!$item.id -or $ids.ContainsKey($item.id)) { throw "Cenario sem id unico em $arquivo" }
        $ids[$item.id] = $true
        if ($item.id -notlike $Cenario) { continue }
        if (!$item.saidas -or !@($item.saidas.PSObject.Properties).Count) { throw "Sem saidas para $($item.id)" }
        foreach ($saida in $item.saidas.PSObject.Properties) {
            if ($saida.Value -isnot [decimal] -and $saida.Value -isnot [double] -and $saida.Value -isnot [long] -and $saida.Value -isnot [int]) {
                throw "Referencia nao numerica em $($item.id) $($saida.Name)"
            }
        }
        $item
    }
})
if (!$casos.Count) { throw "Nenhum caso para $Cenario" }

function Obter-CelulaIcv($livro, [string]$endereco) {
    if ($endereco -cnotmatch '^([^!]+)!([A-Z]{1,3}[1-9][0-9]*)$') { throw "Endereco invalido $endereco" }
    $livro.Worksheets.Item($Matches[1]).Range($Matches[2])
}

function Reinterpretar-FormulasIcv($livro) {
    # O XML deste arquivo armazena IFNA sem o prefixo de compatibilidade.
    # Reenviar o MESMO texto ao analisador do Excel apenas na copia em memoria.
    $abas = @{
        'BR - Calc' = 'E10 C11 F65 F66 E82 E128 E180 E181 E182 E183 E185 E221'
        ' Input Data' = 'E477 E478 E488 E489 E499 E500 E510 E511 E521 E522 E532 E533 E543 E544 E554 E555 E565 E566 E576 E577 E653 E654 E656 E657 E658 E668 E669 E670'
    }
    foreach ($nome in $abas.Keys) {
        $aba = $livro.Worksheets.Item($nome)
        foreach ($endereco in $abas[$nome].Split(' ')) {
            $c = $aba.Range($endereco)
            $formula = $c.Formula2
            if ($formula -notlike '*IFNA(*') { throw "Formula inesperada em $nome!$endereco" }
            if ($c.HasArray -and $c.CurrentArray.Count -ne 1) { throw "Matriz extensa em $nome!$endereco" }
            $c.Formula2 = $formula
            if ($c.Formula2 -cne $formula) { throw "Texto da formula mudou em $nome!$endereco" }
        }
    }
}

$copia = Join-Path ([IO.Path]::GetTempPath()) ("agricycle-" + [guid]::NewGuid() + ".xlsx")
$excel = $null
$falhas = 0
$total = 0
try {
    [IO.File]::Copy($origem, $copia)
    if ((Get-FileHash -LiteralPath $copia).Hash -ne $hash) { throw 'Copia de teste incorreta.' }
    $excel = New-Object -ComObject Excel.Application
    $excel.Visible = $false
    $excel.AutomationSecurity = 3
    $excel.DisplayAlerts = $false
    $excel.EnableEvents = $false
    $excel.AskToUpdateLinks = $false
    Write-Output "Excel $($excel.Version) build $($excel.Build) | SHA256 $hash | Reinterpretar IFNA=$ReinterpretarIfna"
    foreach ($caso in $casos) {
        # Reabrir a copia a cada caso descarta entradas e caches do caso anterior.
        $livro = $excel.Workbooks.Open($copia, 0, $true)
        try {
            $excel.Calculation = -4135
            if ($ReinterpretarIfna) { Reinterpretar-FormulasIcv $livro }
            $substituidas = @()
            foreach ($par in $caso.entradas.PSObject.Properties) {
                if ($caso.saidas.PSObject.Properties[$par.Name]) { throw "Entrada sobrepoe saida $($par.Name)" }
                $celula = Obter-CelulaIcv $livro $par.Name
                if ($celula.HasFormula) { $substituidas += $par.Name }
                if ($Integrado -and $celula.HasFormula) { throw "O ensaio integrado nao pode substituir a formula $($par.Name)" }
                if ($null -eq $par.Value) { $null = $celula.ClearContents() }
                elseif ($par.Value -is [string]) {
                    if ($par.Value.StartsWith('=')) { throw 'Entradas nao devem fornecer formulas.' }
                    $celula.Value2 = $par.Value
                } else { $celula.Value2 = [double]$par.Value }
            }
            $excel.CalculateFullRebuild()
            if ($excel.CalculationState -ne 0) { throw "Calculo incompleto em $($caso.id)" }
            $antes = $falhas
            foreach ($par in $caso.saidas.PSObject.Properties) {
                $celula = Obter-CelulaIcv $livro $par.Name
                $valor = $celula.Value2
                $esperado = [double]$par.Value
                $tolerancia = [Math]::Max(1e-12, [Math]::Abs($esperado) * 1e-12)
                $total++
                # Erros do Excel chegam como inteiros COM. Nunca interpretar vazio/erro como zero.
                $ok = $celula.HasFormula -and ($valor -is [double]) -and ([Math]::Abs($valor - $esperado) -le $tolerancia)
                if (!$ok) { $falhas++ }
                if ($Detalhes -or !$ok) {
                    $lido = if ($valor -is [double]) { $valor.ToString('R', [CultureInfo]::InvariantCulture) } else { $celula.Text }
                    Write-Output "$($caso.id) | $($par.Name) | Excel=$lido | JSON=$esperado | OK=$ok | $($celula.Formula)"
                }
            }
            Write-Output "$($caso.id) | falhas=$($falhas - $antes) | precedentes calculados fixados=[$($substituidas -join ', ')]"
        } finally {
            $livro.Close($false)
            [void][Runtime.InteropServices.Marshal]::ReleaseComObject($livro)
        }
    }
} finally {
    if ($null -ne $excel) {
        $excel.Quit()
        [void][Runtime.InteropServices.Marshal]::ReleaseComObject($excel)
    }
    if (Test-Path -LiteralPath $copia) { Remove-Item -LiteralPath $copia }
    if ((Get-FileHash -LiteralPath $origem).Hash -ne $hash) { throw 'O arquivo de origem mudou durante o teste.' }
}
Write-Output "$($casos.Count) cenarios | $total celulas | $falhas divergencias"
if ($falhas) { throw 'Os valores de referencia precisam de revisao.' }

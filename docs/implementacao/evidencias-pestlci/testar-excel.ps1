$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$sourceIcv = Join-Path $root 'Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx'
$sourceDtu = Join-Path $root '.scratch/issue32/fontes/olca-default-emissions-v1-0.xlsx'
$beforeIcv = (Get-FileHash -LiteralPath $sourceIcv -Algorithm SHA256).Hash
$beforeDtu = (Get-FileHash -LiteralPath $sourceDtu -Algorithm SHA256).Hash
$scratch = Join-Path $root '.scratch/issue33-validacao'
New-Item -ItemType Directory -Path $scratch -Force | Out-Null
$copyIcv = Join-Path $scratch 'icv-auditoria.xlsx'
$copyDtu = Join-Path $scratch 'dtu-auditoria.xlsx'
Copy-Item -LiteralPath $sourceIcv -Destination $copyIcv -Force
Copy-Item -LiteralPath $sourceDtu -Destination $copyDtu -Force
$results = [System.Collections.Generic.List[object]]::new()
$excel = $null
$icv = $null
$dtu = $null

function Assert-Near([double]$Actual, [double]$Expected, [string]$Label) {
    if ([double]::IsNaN($Actual) -or [Math]::Abs($Actual - $Expected) -gt 1e-10) {
        throw "$Label : esperado $Expected, obtido $Actual"
    }
}
function Read-Icv {
    $null = $lci.Range('D806').Calculate()
    $null = $lci.Range('D1339').Calculate()
    $null = $lci.Range('D1510').Calculate()
    $null = $lci.Range('D1157').Calculate()
    $air = [double]$lci.Range('D806').Value2
    $agri = [double]$lci.Range('D1339').Value2
    $natural = [double]$lci.Range('D1510').Value2
    $water = [double]$lci.Range('D1157').Value2
    return [ordered]@{air=$air; agricultural_soil=$agri; natural_soil=$natural; water=$water; sum=($air+$agri+$natural+$water)}
}
function Read-Dtu {
    $null = $res.Range('R43:W43').Calculate()
    return [ordered]@{air=[double]$res.Range('R43').Value2; agricultural_soil=[double]$res.Range('S43').Value2; natural_soil=[double]$res.Range('T43').Value2; water=[double]$res.Range('U43').Value2; sum=[double]$res.Range('W43').Value2}
}
function Compare-Vector($Actual, $Expected, [string]$Label) {
    foreach ($key in @('air','agricultural_soil','natural_soil','water','sum')) {
        Assert-Near $Actual[$key] $Expected[$key] "$Label/$key"
    }
}

try {
    $excel = New-Object -ComObject Excel.Application
    $excel.Visible = $false
    $excel.DisplayAlerts = $false
    $excel.AskToUpdateLinks = $false
    $excel.EnableEvents = $false
    $excel.AutomationSecurity = 3
    $icv = $excel.Workbooks.Open($copyIcv, 0, $true)
    $dtu = $excel.Workbooks.Open($copyDtu, 0, $true)
    $excel.Calculation = -4135 # Manual: explicitly calculate inspected native ranges.
    $calc = $icv.Worksheets.Item('BR - Calc')
    $lci = $icv.Worksheets.Item('BR - LCI')
    $res = $dtu.Worksheets.Item('NoBufferRes')
    $params = $dtu.Worksheets.Item('Params')
    $originalFormulas = [ordered]@{}
    foreach ($address in @('D806','D1339','D1510','D1157')) {
        $originalFormulas[$address] = [string]$lci.Range($address).Formula
    }
    $region = [string]$calc.Range('B1098').Value2
    if ($region -ne 'Mato Grosso') { throw "Regiao inesperada: $region" }
    $regional = @([double]$calc.Range('O1098').Value2,[double]$calc.Range('P1098').Value2,[double]$calc.Range('Q1098').Value2)
    $calc.Range('C5').Value2 = $region
    $lookup = [ordered]@{}
    foreach ($index in @(12,13,14,15,16)) {
        $lookup["$index"] = [double]$excel.WorksheetFunction.VLookup($region,$calc.Range('B950:Q1114'),$index,$false)
    }
    $results.Add([ordered]@{name='native_lookup_indices'; region=$region; values=$lookup; pass=$true})

    # Published SC42 oracle: 1 kg AI/ha; no leaf retention; no production-engine code.
    $oracleDtu = [ordered]@{air=0.1; agricultural_soil=0.893258319; natural_soil=0.0065169583; water=0.0002247227; sum=1.0}
    $nativeDtu = Read-Dtu
    Compare-Vector $nativeDtu $oracleDtu 'DTU SC42 defaults'
    $results.Add([ordered]@{name='published_dtu_sc42_recalculated'; actual=$nativeDtu; expected=$oracleDtu; pass=$true})
    $calc.Range('C325:I325').ClearContents()
    $calc.Range('C499:I499').ClearContents()
    $calc.Range('C325').Value2 = 0.1
    $calc.Range('D325').Value2 = 0.888763865
    $calc.Range('E325').Value2 = 0.0
    $calc.Range('F325').Value2 = 0.011236135

    # Real Mato Grosso factors: no regional-factor changes for this comparison.
    $literalRegional = Read-Icv
    $oracleLiteral = [ordered]@{air=0.1; agricultural_soil=0.9492558095263991; natural_soil=0.5018421430269088; water=0.004039325891366951; sum=1.5551372784446749}
    Compare-Vector $literalRegional $oracleLiteral 'ICV literal MT'
    $results.Add([ordered]@{name='original_indices_mato_grosso'; actual=$literalRegional; expected=$oracleLiteral; expected_mismatch_to_conservation=$true; pass=$true})

    # Candidate tested only in memory in a read-only disposable copy.
    $lci.Range('D1339').Formula = $originalFormulas['D1339'].Replace(',12,FALSE)',',14,FALSE)')
    $lci.Range('D1510').Formula = $originalFormulas['D1510'].Replace(',13,FALSE)',',15,FALSE)')
    $lci.Range('D1157').Formula = $originalFormulas['D1157'].Replace(',14,FALSE)',',16,FALSE)')
    $candidateFormulas = [ordered]@{}
    foreach ($address in @('D1339','D1510','D1157')) {
        $candidateFormulas[$address] = [string]$lci.Range($address).Formula
        if ($candidateFormulas[$address] -eq $originalFormulas[$address]) { throw "Formula nao modificada em $address" }
    }
    $candidateRegional = Read-Icv
    $oracleRegional = [ordered]@{air=0.1; agricultural_soil=0.892803190891367; natural_soil=0.007105353462402956; water=0.00009145564623009314; sum=1.0}
    Compare-Vector $candidateRegional $oracleRegional 'Candidate MT independent decimal oracle'
    $params.Range('A3').Value2 = [double]$regional[0]
    $params.Range('A4').Value2 = [double]$regional[1]
    $params.Range('A5').Value2 = [double]$regional[2]
    $dtuRegional = Read-Dtu
    Compare-Vector $candidateRegional $dtuRegional 'Candidate vs native DTU regional'
    $results.Add([ordered]@{name='candidate_mato_grosso_vs_dtu_regional'; actual=$candidateRegional; dtu=$dtuRegional; independent_oracle=$oracleRegional; pass=$true})

    # Controlled injection of DTU default factors into the disposable ICV copy.
    $calc.Range('O1098').Value2 = 0.4
    $calc.Range('P1098').Value2 = 0.58
    $calc.Range('Q1098').Value2 = 0.02
    $candidateDefaults = Read-Icv
    Compare-Vector $candidateDefaults $oracleDtu 'Candidate vs published DTU default outputs'
    $results.Add([ordered]@{name='candidate_with_injected_dtu_defaults'; actual=$candidateDefaults; expected=$oracleDtu; pass=$true})

    # Second independent case: SC65, also printed (rounded) in Nemecek 2022 Table 3.
    # Include the crop compartment once; input fractions sum to 0.999999999 due to source rounding.
    $calc.Range('D325').Value2 = 0.667104385
    $calc.Range('E325').Value2 = 0.222368128
    $calc.Range('F325').Value2 = 0.010527486
    $sc65 = Read-Icv
    $sc65['crop'] = 0.222368128
    $sc65['sum'] = $sc65['sum'] + $sc65['crop']
    $oracleSc65 = [ordered]@{air=0.1; agricultural_soil=0.6713153794; natural_soil=0.00610594188; water=0.00021054972; crop=0.222368128; sum=0.999999999}
    Compare-Vector $sc65 $oracleSc65 'Candidate SC65 vs published example'
    $params.Range('A3').Value2 = 0.4
    $params.Range('A4').Value2 = 0.58
    $params.Range('A5').Value2 = 0.02
    $null = $res.Range('R66:W66').Calculate()
    foreach ($pair in @(@('air','R66'),@('agricultural_soil','S66'),@('natural_soil','T66'),@('water','U66'),@('crop','V66'),@('sum','W66'))) {
        Assert-Near ([double]$res.Range($pair[1]).Value2) $oracleSc65[$pair[0]] ('Native DTU SC65/'+$pair[0])
    }
    $results.Add([ordered]@{name='candidate_and_native_dtu_sc65_published_example'; actual=$sc65; expected=$oracleSc65; pass=$true})

    # Preserve original Excel blank/zero precedence while changing only lookup indices.
    $calc.Range('C499').Value2 = 0.1
    $calc.Range('D499').Value2 = 0.888763865
    $calc.Range('H499').Value2 = 0.011236135
    $calc.Range('C325:F325').ClearContents()
    $fallback = Read-Icv
    Compare-Vector $fallback $oracleDtu 'Secondary-only fallback'
    $results.Add([ordered]@{name='secondary_only_fallback'; actual=$fallback; pass=$true})
    $calc.Range('C325').Value2 = 0.0
    $calc.Range('D325').Value2 = 0.0
    $calc.Range('F325').Value2 = 0.0
    $zeros = Read-Icv
    $zeroOracle = [ordered]@{air=0.0; agricultural_soil=0.0; natural_soil=0.0; water=0.0; sum=0.0}
    Compare-Vector $zeros $zeroOracle 'Initial zero overrides secondary'
    $results.Add([ordered]@{name='initial_zero_overrides_secondary'; actual=$zeros; pass=$true})

    $report = [ordered]@{
        timestamp=(Get-Date).ToString('o'); excel_version=$excel.Version; tolerance=1e-10
        originals_opened=$false; copies_opened_readonly=$true; copies_saved=$false
        source_icv=$sourceIcv; source_dtu=$sourceDtu; sha256_icv=$beforeIcv; sha256_dtu=$beforeDtu
        regional_factors=$regional; original_formulas=$originalFormulas; candidate_formulas=$candidateFormulas
        tests=$results
    }
} finally {
    if ($null -ne $dtu) { $dtu.Close($false) }
    if ($null -ne $icv) { $icv.Close($false) }
    if ($null -ne $excel) { $excel.Quit(); [void][Runtime.InteropServices.Marshal]::FinalReleaseComObject($excel) }
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}
$afterIcv = (Get-FileHash -LiteralPath $sourceIcv -Algorithm SHA256).Hash
$afterDtu = (Get-FileHash -LiteralPath $sourceDtu -Algorithm SHA256).Hash
if ($beforeIcv -ne $afterIcv -or $beforeDtu -ne $afterDtu) { throw 'Um arquivo original mudou durante a auditoria.' }
$report['original_hashes_unchanged'] = $true
$report | ConvertTo-Json -Depth 12 | Set-Content -LiteralPath (Join-Path $PSScriptRoot 'resultado-excel.json') -Encoding UTF8
Write-Output "PASS: $($results.Count) verificacoes no Excel $($report.excel_version); originais preservados por SHA-256."
$results | ForEach-Object { Write-Output ($_.name + ': PASS') }

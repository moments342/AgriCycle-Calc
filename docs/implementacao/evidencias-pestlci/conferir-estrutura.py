"""Read-only audit: original cells, Decimal arithmetic, native Excel evidence."""
from decimal import Decimal as D
from pathlib import Path
import hashlib
import json
import openpyxl

root = Path(__file__).resolve().parents[3]
folder = Path(__file__).resolve().parent
icv_path = root / 'Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx'
dtu_path = root / '.scratch/issue32/fontes/olca-default-emissions-v1-0.xlsx'
icv = openpyxl.load_workbook(icv_path, data_only=True)
dtu = openpyxl.load_workbook(dtu_path, data_only=True)
calc = icv['BR - Calc']
native = json.loads((folder / 'resultado-excel.json').read_text(encoding='utf-8-sig'))
for path, key in [(icv_path, 'sha256_icv'), (dtu_path, 'sha256_dtu')]:
    assert hashlib.sha256(path.read_bytes()).hexdigest().upper() == native[key]

regional = []
for row in range(950, 1115):
    factors = [D(str(calc.cell(row, col).value)) for col in (15, 16, 17)]
    assert all(D(0) <= factor <= D(1) for factor in factors), row
    error = abs(sum(factors) - D(1))
    assert error <= D('1e-9'), (row, factors, error)
    regional.append({'row': row, 'region': calc.cell(row, 2).value,
                     'factor_sum_error': str(error)})

res = dtu['NoBufferRes']
params = [D(str(dtu['Params'].cell(row, 1).value)) for row in (3, 4, 5)]
scenarios = []
for row in range(2, 96):
    air, field, crop, off = [D(str(res.cell(row, col).value)) for col in (2, 3, 4, 5)]
    outputs = [air, field + off * params[0], off * params[1], off * params[2], crop]
    errors = [abs(value - D(str(res.cell(row, col).value)))
              for col, value in zip(range(18, 23), outputs)]
    assert max(errors) <= D('1e-10'), (row, errors)
    # Conservation relative to actual rounded input, not an invented exact 1.
    assert abs(sum(outputs) - (air + field + crop + off)) <= D('1e-10')
    scenarios.append({'scenario': res.cell(row, 1).value, 'row': row,
                      'maximum_cache_difference': str(max(errors)),
                      'rounded_input_sum': str(air + field + crop + off)})

# Independent arithmetic using source input values, not application code.
air, field, crop, off = map(D, ['0.1', '0.888763865', '0', '0.011236135'])
for name, cols in [('original_indices_mato_grosso', (13, 14, 15)),
                   ('candidate_mato_grosso_vs_dtu_regional', (15, 16, 17))]:
    factors = [D(str(calc.cell(1098, col).value)) for col in cols]
    outputs = dict(zip(['air', 'agricultural_soil', 'natural_soil', 'water'],
                       [air, field + off * factors[0], off * factors[1], off * factors[2]]))
    outputs['sum'] = sum(outputs.values()) + crop
    test = next(test for test in native['tests'] if test['name'] == name)
    for key, expected in outputs.items():
        assert abs(D(str(test['actual'][key])) - expected) <= D('1e-10'), (name, key)

report = {'regional_rows_checked': len(regional), 'regional_rows_passed': len(regional),
          'dtu_cached_scenarios_checked': len(scenarios), 'dtu_cached_scenarios_passed': len(scenarios),
          'cache_is_not_native_recalculation': True,
          'native_excel_tests_passed': len(native['tests']),
          'independent_decimal_checks_match_native_excel': True,
          'original_hashes_match_native_audit': True,
          'regional_rows': regional, 'dtu_cached_scenarios': scenarios}
(folder / 'resultado-estrutura.json').write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding='utf-8')
print(f'PASS: {len(regional)} regional factor triples; {len(scenarios)} DTU cached scenarios; independent Decimal vs native Excel; SHA-256 originals.')

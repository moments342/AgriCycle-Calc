"""Memória independente: apenas Decimal + entradas bibliográficas e hipóteses.

Não importa o motor, não chama endpoints e não atualiza os esperados dos testes.
Falha se os resultados literais da ficha divergirem da aritmética dimensional.
"""
from decimal import Decimal as D, ROUND_HALF_UP
import json
import sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")
ROOT = Path(__file__).resolve().parents[4]
FICHA = ROOT / "Backend/src/test/resources/metais-cenario-bibliografico.json"
ficha = json.loads(FICHA.read_text(encoding="utf-8"))
dados = ficha["entradas"]
area = D(dados["areaHa"])
ms_organico = D(dados["organicoTonHa"]) * 1000 * D(dados["msOrganico"])
ms_colheita = D(dados["producaoTon"]) * 1000 / area * D(dados["msColheita"])
q6 = lambda valor: format(valor.quantize(D("0.000001"), rounding=ROUND_HALF_UP), "f")
apurado = {"rendimentoMateriaSecaKgHaAno": q6(ms_colheita)}
print("Metal | mineral mg/ha | orgânico mg/ha | colheita mg/ha | saldo mg/ha | água mg/ha | saldo kg/2ha | água kg/2ha")
for metal in ("cd", "cu", "pb", "cr", "hg", "as"):
    mineral = D(dados["mineral"][metal]) * D(dados["mineralKgHa"])
    organico = D(dados["organico"][metal]) * ms_organico
    colheita = D(dados["colheita"][metal]) * ms_colheita
    saldo = mineral + organico - colheita
    agua = D(dados["soloFixo"][metal]) * D(dados["soloErodidoKgHaAno"]) * D(dados["acumulacao"]) * D(dados["fracaoAteAgua"])
    valores = dict(entradaMineralMgHaAno=mineral, entradaManureMgHaAno=organico,
                   retiradaColheitaMgHaAno=colheita, soloAgricolaMgHaAno=saldo,
                   erosaoAguaSuperficialMgHaAno=agua,
                   soloAgricolaKgTalhaoAno=saldo * area / 1000000,
                   erosaoAguaSuperficialKgTalhaoAno=agua * area / 1000000)
    for campo, valor in valores.items():
        apurado.setdefault(campo, {})[metal] = q6(valor)
    print(metal, "|", " | ".join(q6(v) for v in valores.values()))
assert apurado == ficha["esperado"], "Divergência entre memória independente e ficha literal"
print("PASS: seis metais; sete parcelas por metal; rendimento de MS; nenhuma dependência da implementação.")

"""Leitura reprodutivel dos registros de metais e suas referencias, sem salvar o XLSX."""
from pathlib import Path
import csv, hashlib, json, sys
from openpyxl import load_workbook
sys.stdout.reconfigure(encoding="utf-8")
root = Path(__file__).resolve().parents[4]
source = root / "Planilhas/ICVCalc_jun2025_v1.1 (1).xlsx"
destination = root / ".scratch/issue30-fontes/planilha"
destination.mkdir(parents=True, exist_ok=True)
digest = hashlib.sha256(source.read_bytes()).hexdigest()
expected = "9a2373172fcb05cd200376a93e013ac790fb89ead97d6dd8e8f96917ede9f6ec"
if digest != expected:
    raise SystemExit(f"Workbook mudou: {digest}; revisar a referencia antes de reutilizar o levantamento.")
workbook = load_workbook(source, read_only=False, data_only=False)
metals = {"Cd": "C", "Cu": "D", "Pb": "F", "Cr": "H", "Hg": "I", "As": "J"}
rows = []
sheet = workbook["BR - Calc"]
for group, first, last in [("mineral/corretivo",898,914),("organico",917,925),("colheita",929,943)]:
    for number in range(first,last+1):
        row = {"grupo":group,"material":sheet[f"B{number}"].value,"linha":number}
        for metal,column in metals.items():
            cell = sheet[f"{column}{number}"]
            row[metal] = cell.value
        row["referencia_linha"] = sheet[f"K{number}"].value
        row["ausentes"] = ", ".join(m for m in metals if row[m] is None)
        row["na"] = ", ".join(m for m in metals if isinstance(row[m],str) and row[m].lower()=="na")
        rows.append(row)
with (destination/"cobertura-planilha.csv").open("w",encoding="utf-8",newline="") as file:
    writer=csv.DictWriter(file,fieldnames=list(rows[0]))
    writer.writeheader();writer.writerows(rows)
selected = {
    "BR - Calc": ["C233","C236","C241","D245","D246","D247","D250","D255","C287","D287","E287","F287","F292","D299","D300","D301","D302","D307","D308","E1261","E1262","E1263","E1264","E1265","E1266"],
    " Input Data": ["C87","C154","C269","C406","C417","I12"],
    "Guidance": ["E647"],
    "Methodologies": ["C73","C89","C108","C111","N18","N26"],
    "BR - LCI": ["D1148","D1153","D1326","D1331"]
}
evidence={"workbook":str(source.relative_to(root)),"sha256":digest,"tables":rows,"cells":{},"comments":{},"source_mentions":[]}
for name,coordinates in selected.items():
    for coordinate in coordinates:
        cell=workbook[name][coordinate]
        value=cell.value
        if hasattr(value,"text"): value=value.text
        evidence["cells"][name+"!"+coordinate]={"value":value,"comment":cell.comment.text if cell.comment else None}
for name in ["BR - Calc","Methodologies","Guidance"]:
    ws=workbook[name]
    if name=="BR - Calc":
        iterator=ws.iter_rows(min_row=897,max_row=943,min_col=2,max_col=15)
    else:
        iterator=ws.iter_rows()
    for line in iterator:
        for cell in line:
            if cell.comment:
                evidence["comments"][name+"!"+cell.coordinate]=cell.comment.text
            value=cell.value
            if isinstance(value,str) and not value.startswith("=") and any(term in value.lower() for term in ("freiermuth","schwermetall","wfldb","agribalyse","arsenic","arsênio","arsenio")):
                evidence["source_mentions"].append({"cell":name+"!"+cell.coordinate,"value":value})
(destination/"rastreio.json").write_text(json.dumps(evidence,ensure_ascii=False,indent=2,default=str),encoding="utf-8")
if hashlib.sha256(source.read_bytes()).hexdigest()!=digest: raise SystemExit("Hash do original foi alterado.")
print(json.dumps({"sha256":digest,"rows":len(rows),"six_numeric":[r["linha"] for r in rows if all(isinstance(r[m],(int,float)) for m in metals)],"out":str(destination)},ensure_ascii=False))
for group in ["mineral/corretivo","organico","colheita"]:
    subset=[r for r in rows if r["grupo"]==group]
    print(group, "registros",len(subset),"As ausente",sum(r["As"] is None for r in subset),"Hg ausente",sum(r["Hg"] is None for r in subset),"Hg na",sum(r["Hg"]=="na" for r in subset))

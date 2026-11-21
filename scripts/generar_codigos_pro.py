"""Genera códigos de canje del plan Pro de HemoLearn AI (formato HEMO-XXXX-XXXX).

Uso (desde la raíz del proyecto):
    .venv\\Scripts\\python.exe scripts\\generar_codigos_pro.py            -> crea 50 códigos nuevos
    .venv\\Scripts\\python.exe scripts\\generar_codigos_pro.py --cantidad 20

Qué hace:
1. Crea códigos al azar y los añade a docs/codigos_pro.csv (columnas: codigo, vendido_a, fecha).
   Ese archivo es tu control de ventas: git lo ignora y NO se sube a GitHub.
2. Reescribe android/app/src/main/assets/codigos_pro_hash.txt con la "huella" (hash) de TODOS los
   códigos del CSV. La app solo guarda las huellas, nunca los códigos (como las contraseñas).

Importante: los códigos nuevos solo funcionan en un APK compilado DESPUÉS de correr este script.
"""

import argparse
import csv
import hashlib
import secrets
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
CSV_CODIGOS = RAIZ / "docs" / "codigos_pro.csv"
ARCHIVO_HUELLAS = RAIZ / "android" / "app" / "src" / "main" / "assets" / "codigos_pro_hash.txt"

# Deben ser iguales a los de CodigosCanje.kt en la app
SAL = "HemoLearnAI-canje-v1"
ITERACIONES = 100_000

# Sin caracteres que se confunden: no hay O ni 0, ni I ni 1
ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
COLUMNAS = ["codigo", "vendido_a", "fecha"]


def nuevo_codigo() -> str:
    """Código al azar con el generador seguro de Python (secrets), por ejemplo HEMO-K7QM-3XPA."""
    parte = lambda: "".join(secrets.choice(ALFABETO) for _ in range(4))
    return f"HEMO-{parte()}-{parte()}"


def huella(codigo: str) -> str:
    """Hash PBKDF2-SHA256 del código (el mismo cálculo que hace la app)."""
    return hashlib.pbkdf2_hmac("sha256", codigo.encode(), SAL.encode(), ITERACIONES).hex()


def leer_csv() -> list[dict]:
    if not CSV_CODIGOS.exists():
        return []
    with open(CSV_CODIGOS, newline="", encoding="utf-8-sig") as f:
        return list(csv.DictReader(f))


def main():
    parser = argparse.ArgumentParser(description="Genera códigos de canje del plan Pro")
    parser.add_argument("--cantidad", type=int, default=50, help="cuántos códigos nuevos crear (50 por defecto)")
    args = parser.parse_args()

    filas = leer_csv()
    existentes = {f["codigo"] for f in filas}

    nuevos = []
    while len(nuevos) < args.cantidad:
        codigo = nuevo_codigo()
        if codigo not in existentes:
            existentes.add(codigo)
            nuevos.append(codigo)
    filas += [{"codigo": c, "vendido_a": "", "fecha": ""} for c in nuevos]

    # 1. Control de ventas (utf-8-sig para que Excel muestre bien las tildes)
    CSV_CODIGOS.parent.mkdir(parents=True, exist_ok=True)
    with open(CSV_CODIGOS, "w", newline="", encoding="utf-8-sig") as f:
        escritor = csv.DictWriter(f, fieldnames=COLUMNAS)
        escritor.writeheader()
        escritor.writerows(filas)

    # 2. Huellas para la app (se pueden subir a GitHub: de una huella no se saca el código)
    lineas = [
        "# Huellas (hash PBKDF2-SHA256) de los códigos Pro. Generado por scripts/generar_codigos_pro.py.",
        "# No editar a mano. Los códigos reales están en docs/codigos_pro.csv (no se sube a git).",
    ] + [huella(f["codigo"]) for f in filas]
    ARCHIVO_HUELLAS.write_text("\n".join(lineas) + "\n", encoding="utf-8")

    print(f"Códigos nuevos ({len(nuevos)}):")
    for c in nuevos:
        print("  " + c)
    print(f"\nTotal de códigos: {len(filas)}")
    print(f"Control de ventas: {CSV_CODIGOS.relative_to(RAIZ)}")
    print(f"Huellas para la app: {ARCHIVO_HUELLAS.relative_to(RAIZ)}")
    print("Recuerda: vuelve a compilar el APK para que los códigos nuevos funcionen.")


if __name__ == "__main__":
    main()

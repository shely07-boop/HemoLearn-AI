"""Genera los archivos que usa la app Android (carpeta android/app/src/main/assets/).

1. contenido_educativo.json: copia TAL CUAL el texto de docs/contenido_educativo.md
   (fichas de cada célula, feedback, datos curiosos y referencias).
2. imagenes/<clase>/*.jpg: 40 imágenes por clase del conjunto de TEST de PBC
   (outputs/splits/test.csv), ya redimensionadas a 224×224 igual que en el entrenamiento
   (bilineal, sin recorte). Así la app no tiene que redimensionarlas antes de pasarlas al modelo.

Uso (desde la raíz del repositorio):
    .venv\\Scripts\\python.exe scripts\\generar_assets_app.py
"""
import csv
import json
import random
import re
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
MARKDOWN = RAIZ / 'docs' / 'contenido_educativo.md'
SPLIT_TEST = RAIZ / 'outputs' / 'splits' / 'test.csv'
LABELS = RAIZ / 'outputs' / 'labels.json'
ASSETS = RAIZ / 'android' / 'app' / 'src' / 'main' / 'assets'

IMAGENES_POR_CLASE = 40
LADO_IMAGEN = 224       # tamaño de entrada del modelo
CALIDAD_JPEG = 92
SEMILLA = 42


def leer_contenido(texto):
    """Convierte el markdown en un diccionario, copiando cada texto sin cambiarlo."""
    lineas = texto.splitlines()
    contenido = {'titulo': '', 'introduccion': '', 'avisos': [], 'notas_generales': [],
                 'celulas': [], 'datos_curiosos': [], 'referencias': []}
    seccion = 'inicio'
    celula = None

    for linea in lineas:
        linea = linea.rstrip()
        if not linea or linea == '---':
            continue

        if linea.startswith('# '):
            contenido['titulo'] = linea[2:]
            continue

        # Inicio de la ficha de una célula: "## 1. Neutrófilo (`neutrophil`)"
        m = re.match(r'^## \d+\. (.+) \(`(\w+)`\)$', linea)
        if m:
            celula = {'clase': m.group(2), 'nombre': m.group(1), 'caracteristicas': [],
                      'feedback_acierto': '', 'feedback_fallo': ''}
            contenido['celulas'].append(celula)
            seccion = 'celula'
            continue
        if linea.startswith('## Datos curiosos'):
            seccion = 'datos_curiosos'
            continue
        if linea.startswith('## Referencias'):
            seccion = 'referencias'
            continue

        if seccion == 'inicio':
            if linea.startswith('> '):
                contenido['avisos'].append(linea[2:])
            elif linea.startswith('- '):
                contenido['notas_generales'].append(linea[2:])
            elif not linea.startswith('**Notas generales**'):
                contenido['introduccion'] = linea
        elif seccion == 'celula':
            if linea.startswith('|'):
                celdas = [c.strip() for c in linea.strip('|').split('|')]
                if celdas[0] in ('Campo', '---'):
                    continue
                contenido_celda = '|'.join(celdas[1:])  # por si el texto tuviera una barra
                celula['caracteristicas'].append({'campo': celdas[0], 'texto': contenido_celda})
            elif linea.startswith('**Feedback si acierta:** '):
                celula['feedback_acierto'] = linea[len('**Feedback si acierta:** '):]
            elif linea.startswith('**Feedback si falla:** '):
                celula['feedback_fallo'] = linea[len('**Feedback si falla:** '):]
            else:
                raise ValueError(f'Línea no reconocida en la ficha de {celula["clase"]}: {linea}')
        elif seccion == 'datos_curiosos':
            contenido['datos_curiosos'].append(linea[2:])
        elif seccion == 'referencias':
            m = re.match(r'^- \*\*\[(R\d+)\]\*\* (.+)$', linea)
            contenido['referencias'].append({'id': m.group(1), 'texto': m.group(2)})
    return contenido


def comprobar(contenido, texto_original):
    """Verifica que no falte nada y que cada texto exista literalmente en el markdown."""
    clases_modelo = json.loads(LABELS.read_text(encoding='utf-8'))
    clases_contenido = sorted(c['clase'] for c in contenido['celulas'])
    assert clases_contenido == sorted(clases_modelo), (clases_contenido, clases_modelo)
    for c in contenido['celulas']:
        assert len(c['caracteristicas']) == 9, (c['clase'], len(c['caracteristicas']))
        assert c['feedback_acierto'] and c['feedback_fallo'], c['clase']
        for f in c['caracteristicas']:
            assert f'| {f["campo"]} | {f["texto"]} |' in texto_original, f
        assert c['feedback_acierto'] in texto_original and c['feedback_fallo'] in texto_original
    for r in contenido['referencias']:
        assert r['texto'] in texto_original
    assert len(contenido['referencias']) == 8 and len(contenido['datos_curiosos']) == 4


def copiar_imagenes():
    """Elige IMAGENES_POR_CLASE imágenes de test por clase, las pasa a 224×224 y las guarda como JPEG."""
    random.seed(SEMILLA)
    with open(SPLIT_TEST, encoding='utf-8') as f:
        filas = list(csv.DictReader(f))
    resumen = {}
    for clase in json.loads(LABELS.read_text(encoding='utf-8')):
        rutas = sorted(fila['ruta'] for fila in filas if fila['clase'] == clase)
        elegidas = random.sample(rutas, IMAGENES_POR_CLASE)
        carpeta = ASSETS / 'imagenes' / clase
        carpeta.mkdir(parents=True, exist_ok=True)
        for viejo in carpeta.glob('*.jpg'):
            viejo.unlink()
        for i, ruta in enumerate(elegidas, start=1):
            with Image.open(RAIZ / ruta) as imagen:
                imagen = imagen.convert('RGB')
                # Mismo redimensionado que tf_eval del notebook (bilineal con antialias, sin recorte)
                imagen = imagen.resize((LADO_IMAGEN, LADO_IMAGEN), Image.BILINEAR)
                # El nombre conserva el archivo original de PBC para poder rastrearlo
                imagen.save(carpeta / f'{clase}_{i:02d}_{Path(ruta).stem}.jpg', quality=CALIDAD_JPEG)
        resumen[clase] = len(elegidas)
    return resumen


if __name__ == '__main__':
    texto = MARKDOWN.read_text(encoding='utf-8')
    contenido = leer_contenido(texto)
    comprobar(contenido, texto)
    contenido['fuente'] = 'docs/contenido_educativo.md (generado con scripts/generar_assets_app.py)'
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / 'contenido_educativo.json').write_text(
        json.dumps(contenido, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    print('contenido_educativo.json:', len(contenido['celulas']), 'células,',
          len(contenido['referencias']), 'referencias')
    print('imágenes por clase:', copiar_imagenes())

"""Genera los archivos que usa la app Android (carpeta android/app/src/main/assets/).

1. contenido_educativo.json (español) y contenido_educativo_en.json (inglés): copian TAL CUAL el texto de
   docs/contenido_educativo.md y docs/contenido_educativo_en.md (fichas, feedback, datos curiosos, referencias).
   La app elige uno u otro según el idioma del celular.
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
IDIOMAS = {   # archivo markdown → archivo JSON de la app
    'es': (RAIZ / 'docs' / 'contenido_educativo.md', 'contenido_educativo.json'),
    'en': (RAIZ / 'docs' / 'contenido_educativo_en.md', 'contenido_educativo_en.json'),
}
SPLIT_TEST = RAIZ / 'outputs' / 'splits' / 'test.csv'
LABELS = RAIZ / 'outputs' / 'labels.json'
ASSETS = RAIZ / 'android' / 'app' / 'src' / 'main' / 'assets'

IMAGENES_POR_CLASE = 40
LADO_IMAGEN = 224       # tamaño de entrada del modelo
CALIDAD_JPEG = 92
SEMILLA = 42

# Etiquetas del markdown en cada idioma (la estructura es la misma)
ETIQUETAS = {
    'es': {'notas': '**Notas generales**', 'campo': 'Campo', 'acierta': '**Feedback si acierta:** ',
           'falla': '**Feedback si falla:** ', 'curiosos': '## Datos curiosos', 'referencias': '## Referencias'},
    'en': {'notas': '**General notes**', 'campo': 'Field', 'acierta': '**Feedback if correct:** ',
           'falla': '**Feedback if wrong:** ', 'curiosos': '## Fun facts', 'referencias': '## References'},
}


def leer_contenido(texto, idioma):
    """Convierte el markdown en un diccionario, copiando cada texto sin cambiarlo."""
    e = ETIQUETAS[idioma]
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
        if linea.startswith(e['curiosos']):
            seccion = 'datos_curiosos'
            continue
        if linea.startswith(e['referencias']):
            seccion = 'referencias'
            continue

        if seccion == 'inicio':
            if linea.startswith('> '):
                contenido['avisos'].append(linea[2:])
            elif linea.startswith('- '):
                contenido['notas_generales'].append(linea[2:])
            elif not linea.startswith(e['notas']):
                contenido['introduccion'] = linea
        elif seccion == 'celula':
            if linea.startswith('|'):
                celdas = [c.strip() for c in linea.strip('|').split('|')]
                if celdas[0] in (e['campo'], '---'):
                    continue
                contenido_celda = '|'.join(celdas[1:])  # por si el texto tuviera una barra
                celula['caracteristicas'].append({'campo': celdas[0], 'texto': contenido_celda})
            elif linea.startswith(e['acierta']):
                celula['feedback_acierto'] = linea[len(e['acierta']):]
            elif linea.startswith(e['falla']):
                celula['feedback_fallo'] = linea[len(e['falla']):]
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


def comprobar_misma_estructura(es, en):
    """El contenido en inglés debe tener las mismas células (en el mismo orden), campos y referencias."""
    assert [c['clase'] for c in es['celulas']] == [c['clase'] for c in en['celulas']]
    for c_es, c_en in zip(es['celulas'], en['celulas']):
        assert len(c_es['caracteristicas']) == len(c_en['caracteristicas']), c_es['clase']
    assert [r['id'] for r in es['referencias']] == [r['id'] for r in en['referencias']]
    assert len(es['datos_curiosos']) == len(en['datos_curiosos'])
    assert len(es['notas_generales']) == len(en['notas_generales'])


if __name__ == '__main__':
    ASSETS.mkdir(parents=True, exist_ok=True)
    contenidos = {}
    for idioma, (markdown, archivo_json) in IDIOMAS.items():
        texto = markdown.read_text(encoding='utf-8')
        contenido = leer_contenido(texto, idioma)
        comprobar(contenido, texto)
        contenido['fuente'] = f'docs/{markdown.name} (generado con scripts/generar_assets_app.py)'
        (ASSETS / archivo_json).write_text(json.dumps(contenido, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
        contenidos[idioma] = contenido
        print(f'{archivo_json}:', len(contenido['celulas']), 'células,', len(contenido['referencias']), 'referencias')
    comprobar_misma_estructura(contenidos['es'], contenidos['en'])
    print('El contenido en español y en inglés tiene la misma estructura.')
    print('imágenes por clase:', copiar_imagenes())

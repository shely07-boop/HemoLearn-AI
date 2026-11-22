"""Convierte el modelo entrenado (MobileNetV2, PyTorch) a TensorFlow Lite y verifica que da lo mismo.

Camino: PyTorch (.pt) → ONNX (outputs/model.onnx, ya exportado por el notebook) → onnx2tf → model.tflite
(La herramienta oficial litert-torch no se puede instalar en Windows, por eso se pasa por ONNX.)

Uso (desde la raíz del proyecto, con el entorno de conversión):
    py -3.11 -m venv .venv-tflite
    .venv-tflite\\Scripts\\pip install -r scripts\\requirements_tflite.txt --extra-index-url https://download.pytorch.org/whl/cpu
    .venv-tflite\\Scripts\\python.exe scripts\\convertir_a_tflite.py

Qué hace:
1. Convierte outputs/model.onnx a outputs/model.tflite. onnx2tf cambia la entrada de NCHW [1, 3, 224, 224]
   (PyTorch) a NHWC [1, 224, 224, 3] (TensorFlow), como en el lab15. La salida son los 5 logits (sin softmax).
2. Compara PyTorch con TFLite en 50 imágenes del test de PBC: misma clase y logits casi iguales.
   Si la diferencia es grande, se detiene con un error.
3. Calcula los logits de PyTorch de 10 imágenes del banco de la app y los guarda en
   assets/paridad_python.json, para la pantalla "Verificar modelo" de la app (paridad Python–Kotlin).
   También escribe app/src/test/resources/paridad_python.csv (softmax con temperatura y normalización
   de píxeles calculados en Python) para las pruebas unitarias de Kotlin.
4. Copia model.tflite, labels.json y preprocessing.json a los assets de la app.
"""
import csv
import json
import random
import shutil
import sys
import tempfile
from pathlib import Path

import numpy as np
import timm
import torch
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
OUT = RAIZ / 'outputs'
ASSETS = RAIZ / 'android' / 'app' / 'src' / 'main' / 'assets'
TIMM_ID = 'mobilenetv2_100.ra_in1k'
SEMILLA = 42
N_TEST = 50
TOLERANCIA = 1e-3          # diferencia máxima aceptada entre logits de PyTorch y TFLite

PRE = json.loads((OUT / 'preprocessing.json').read_text(encoding='utf-8'))
CLASES = json.loads((OUT / 'labels.json').read_text(encoding='utf-8'))
MEAN = np.array(PRE['mean'], dtype=np.float32)
STD = np.array(PRE['std'], dtype=np.float32)


def preprocesar(ruta):
    """Igual que tf_eval del notebook: 224×224 bilineal sin recorte, RGB, /255, (x - media) / desviación.
    Devuelve un arreglo NHWC [1, 224, 224, 3]."""
    with Image.open(ruta) as imagen:
        imagen = imagen.convert('RGB').resize((224, 224), Image.BILINEAR)
        x = np.asarray(imagen, dtype=np.float32) / 255.0
    return ((x - MEAN) / STD)[None]


def cargar_pytorch():
    modelo = timm.create_model(TIMM_ID, pretrained=False, num_classes=len(CLASES))
    modelo.load_state_dict(torch.load(OUT / 'modelos' / 'mobilenetv2.pt', map_location='cpu', weights_only=True))
    return modelo.eval()


def logits_pytorch(modelo, x_nhwc):
    with torch.inference_mode():
        return modelo(torch.from_numpy(x_nhwc).permute(0, 3, 1, 2)).numpy()[0]   # NHWC → NCHW


def convertir(muestra):
    import onnx2tf
    import onnx2tf.onnx2tf as interno
    # onnx2tf descarga de internet unas imágenes de ejemplo para una prueba interna;
    # en su lugar le damos imágenes reales de PBC ya preprocesadas (no hace falta internet).
    ejemplos = np.concatenate([preprocesar(RAIZ / fila['ruta']) for fila in muestra[:4]])
    interno.download_test_image_data = lambda: ejemplos
    with tempfile.TemporaryDirectory() as carpeta:
        onnx2tf.convert(input_onnx_file_path=str(OUT / 'model.onnx'), output_folder_path=carpeta, non_verbose=True)
        shutil.copy(Path(carpeta) / 'model_float32.tflite', OUT / 'model.tflite')
    print(f'outputs/model.tflite: {(OUT / "model.tflite").stat().st_size / 1e6:.1f} MB')


def crear_interprete():
    import tensorflow as tf
    interprete = tf.lite.Interpreter(model_path=str(OUT / 'model.tflite'))
    interprete.allocate_tensors()
    entrada = interprete.get_input_details()[0]
    salida = interprete.get_output_details()[0]
    print('Entrada TFLite:', entrada['shape'].tolist(), entrada['dtype'].__name__,
          '| Salida:', salida['shape'].tolist())
    assert entrada['shape'].tolist() == [1, 224, 224, 3], 'se esperaba entrada NHWC [1, 224, 224, 3]'
    assert salida['shape'].tolist() == [1, len(CLASES)]

    def predecir(x_nhwc):
        interprete.set_tensor(entrada['index'], x_nhwc)
        interprete.invoke()
        return interprete.get_tensor(salida['index'])[0].copy()
    return predecir


def main():
    # 50 imágenes del test de PBC elegidas al azar (siempre las mismas, semilla 42)
    with open(OUT / 'splits' / 'test.csv', encoding='utf-8') as f:
        filas = list(csv.DictReader(f))
    random.seed(SEMILLA)
    muestra = random.sample(filas, N_TEST)

    convertir(muestra)
    tflite = crear_interprete()
    modelo = cargar_pytorch()

    # --- 2. PyTorch vs TFLite en las 50 imágenes del test ---
    misma_clase, dif_max = 0, 0.0
    for fila in muestra:
        x = preprocesar(RAIZ / fila['ruta'])
        a, b = logits_pytorch(modelo, x), tflite(x)
        misma_clase += int(a.argmax() == b.argmax())
        dif_max = max(dif_max, float(np.abs(a - b).max()))
    print(f'PyTorch vs TFLite ({N_TEST} imágenes del test): misma clase {misma_clase}/{N_TEST}, '
          f'diferencia máxima de logits {dif_max:.2e}')

    # --- 3. Referencia para la paridad Python–Kotlin (10 imágenes del banco, 2 por clase) ---
    referencia = []
    for clase in CLASES:
        for archivo in sorted((ASSETS / 'imagenes' / clase).glob('*.jpg'))[:2]:
            x = preprocesar(archivo)          # ya miden 224×224: el redimensionado no cambia nada
            referencia.append({'ruta': f'imagenes/{clase}/{archivo.name}',
                               'logits': [round(float(v), 6) for v in logits_pytorch(modelo, x)]})
    (ASSETS / 'paridad_python.json').write_text(json.dumps(
        {'descripcion': 'Logits de PyTorch para comprobar que la app (Kotlin + TFLite) da lo mismo',
         'tolerancia': 0.05, 'imagenes': referencia}, indent=2), encoding='utf-8')

    # --- 3b. Valores de Python para la prueba unitaria de Kotlin (ParidadPythonTest.kt) ---
    # softmax(logits / T) de las 10 imágenes y la normalización de algunos colores de píxel
    t = PRE['temperature']
    lineas = ['# Generado por scripts/convertir_a_tflite.py. tipo;entrada;esperado (Python)']
    for r in referencia:
        z = np.array(r['logits'], dtype=np.float64) / t
        p = np.exp(z - z.max()); p /= p.sum()
        lineas.append('softmax;' + ','.join(map(str, r['logits'])) + ';' + ','.join(f'{v:.7f}' for v in p))
    for rgb in [(0, 0, 0), (255, 255, 255), (128, 64, 200), (230, 180, 210), (90, 40, 140)]:
        n = (np.array(rgb, dtype=np.float32) / 255.0 - MEAN) / STD
        lineas.append('pixel;' + ','.join(map(str, rgb)) + ';' + ','.join(f'{v:.7f}' for v in n))
    recursos_test = RAIZ / 'android' / 'app' / 'src' / 'test' / 'resources'
    recursos_test.mkdir(parents=True, exist_ok=True)
    (recursos_test / 'paridad_python.csv').write_text('\n'.join(lineas) + '\n', encoding='utf-8')

    # --- 4. Archivos para la app ---
    PRE['tflite'] = {'archivo': 'model.tflite', 'input_shape': [1, 224, 224, 3], 'layout': 'NHWC',
                     'dtype': 'float32', 'output_shape': [1, len(CLASES)], 'salida': 'logits (sin softmax)',
                     'conversion': 'outputs/model.onnx → onnx2tf (scripts/convertir_a_tflite.py)',
                     'verificacion': {'imagenes_test': N_TEST, 'misma_clase': misma_clase,
                                      'diferencia_max_logits': dif_max}}
    (OUT / 'preprocessing.json').write_text(json.dumps(PRE, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    for nombre in ('model.tflite', 'labels.json', 'preprocessing.json'):
        shutil.copy(OUT / nombre, ASSETS / nombre)
    print('Copiados a assets: model.tflite, labels.json, preprocessing.json, paridad_python.json')

    if misma_clase < N_TEST or dif_max > TOLERANCIA:
        sys.exit(f'ATENCIÓN: TFLite no coincide con PyTorch (tolerancia {TOLERANCIA}). Revisar antes de usarlo.')
    print('OK: TFLite da los mismos resultados que PyTorch.')


if __name__ == '__main__':
    main()

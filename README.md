# HemoLearn AI — clasificador de leucocitos

Modelo de visión para la app educativa **HemoLearn AI** (Android: Kotlin + Jetpack Compose + Room).
Clasifica imágenes de **una sola célula** en 5 clases: `basophil`, `eosinophil`, `lymphocyte`, `monocyte` y `neutrophil`,
con **MobileNetV2** convertido a **TensorFlow Lite** para ejecutarse dentro del teléfono (LiteRT), sin internet.

> ⚠️ Herramienta educativa, **no de diagnóstico**.

## Estado actual

| Paso | Estado |
|---|---|
| Datos descargados y organizados en `data/` | ✅ Hecho |
| Notebook ajustado: solo MobileNetV2, umbral 0,65 calibrado | ✅ Hecho (pendiente de ejecutar) |
| Prueba rápida (`MODO_RAPIDO = True`) | ✅ Corre sin errores (≈1 min) |
| **Entrenamiento completo (`MODO_RAPIDO = False`)** | ✅ Hecho (17,7 min en RTX 4050; 17 épocas) |
| `outputs/model.onnx`, `labels.json`, `preprocessing.json` | ✅ Generados y en el repo |
| App Android, Study Mode (Kotlin + Compose + Room) en `android/` | ✅ Hecha (flashcards, quiz, progreso, créditos) |
| App v0.2.0, fase 1 de mejoras: diseño, perfil local, planes y tienda Pro, racha, logros, encuesta | ✅ Hecha |
| Modelo convertido a TFLite (`outputs/model.tflite`), verificado contra PyTorch | ✅ 50/50 misma clase, Δ logits máx. 3,9e-5 |
| App v0.3.0: IA (Pregúntale a la IA, Modo Laboratorio, foto propia BETA), app bilingüe, guías del código | ✅ Compila, lint sin errores (pendiente de probar en un celular) |

### Resultados (MobileNetV2, `outputs/`)

| Conjunto | Accuracy | F1 macro | A revisión manual (p_max < 0,65) | Accuracy de las aceptadas |
|---|---:|---:|---:|---:|
| PBC test (mismo centro) | 98,6 % | 98,3 % | 0,6 % | 99,0 % |
| Raabin TestA (otro centro) | 80,2 % | 52,4 % | 20,7 % | 88,8 % |
| Raabin Test-B (solo Linf y Neut) | 15,4 % | 26,5 % (2 clases) | 28,6 % | 8,9 % |

El modelo es excelente con imágenes como las de PBC, pero **generaliza mal a otros centros**. En TestA falla sobre
todo con eosinófilos (F1 15 %) y basófilos (35 %). En Test-B, cuyas imágenes son recortes mucho más cerrados (la célula
llena el encuadre), clasifica el 83 % como monocitos, y además con confianza alta, así que el umbral no lo frena.
ONNX coincide con PyTorch (diferencia máxima 2,4e-5; misma clase en 50/50).

## Contenido del repositorio

```
entrenamiento.ipynb   notebook principal (12 secciones)
requirements.txt      versiones exactas del entorno (Python 3.11)
CLAUDE.md             contexto del proyecto para Claude Code
android/              app Android (proyecto Gradle)
docs/                 contenido médico (contenido_educativo.md y su traducción _en.md),
                      guías del código (GUIA_DEL_CODIGO.md, CODE_GUIDE.md)
scripts/              generar_assets_app.py (contenido y banco de imágenes de la app),
                      convertir_a_tflite.py (modelo → TFLite), generar_codigos_pro.py (códigos Pro)
data/                 datasets (no se suben a git; ver abajo)
outputs/              se crea al ejecutar el notebook
```

Secciones del notebook: 1. Contexto y estado del arte · 2. Configuración · 3. Datos · 4. Particiones 70/15/15 ·
5. Preprocesamiento · 6. Entrenamiento por etapas · 7. Evaluación (PBC y Raabin) · 8. Calibración y umbral ·
9. Grad-CAM · 10. Regla de salud · 11. Exportación ONNX · 12. Entregables y conclusiones.

## Cómo reproducirlo

Pasos para otra computadora con Windows (los comandos son de PowerShell).

0. **Clonar el repositorio:**
   ```
   git clone https://github.com/shely07-boop/HemoLearn-AI.git HemoLearn
   cd HemoLearn
   ```
   Todos los comandos siguientes se ejecutan desde esa carpeta.

1. **Datos** (no están en git por tamaño). Estructura esperada:
   ```
   data/PBC_dataset_normal_DIB/<basophil, eosinophil, lymphocyte, monocyte, neutrophil, erythroblast, ig, platelet>/
   data/Raabin/TestA/<Basophil, Eosinophil, Lymphocyte, Monocyte, Neutrophil>/
   data/Raabin/Test-B/<Lymphocyte, Neutrophil>/
   ```
   - PBC: Acevedo et al., Mendeley Data, DOI [10.17632/snkd93bnjr.1](https://doi.org/10.17632/snkd93bnjr.1)
     Descomprimir y dejar las carpetas de las 8 clases dentro de `data/PBC_dataset_normal_DIB/`.
   - Raabin-WBC (recortes *double-labeled*): Mousavi Kouzehkanan et al., "A large dataset of white blood cells
     containing cell locations and types, along with segmented nuclei and cytoplasm", *Scientific Reports* 12:1123
     (2022). DOI [10.1038/s41598-021-04426-x](https://doi.org/10.1038/s41598-021-04426-x) (PMC8782871).
     Descarga: <https://dl.raabindata.com/Index%20of%20WBC%20Data/Index%20of%20WBC%20Cropped_double_labeled/>
     - Solo hacen falta `TestA.rar` y `TestB.zip` (`Train.rar` **no** se usa: Raabin nunca sirve para entrenar).
     - `TestA.rar` → `data/Raabin/TestA/` y `TestB.zip` → `data/Raabin/Test-B/` (con guion), cada uno con sus
       carpetas de clase como en la estructura de arriba.

   | Clase | PBC | Raabin TestA | Raabin Test-B |
   |---|---:|---:|---:|
   | neutrophil | 3 329 | 2 660 | 1 971 |
   | lymphocyte | 1 214 | 1 034 | 148 |
   | monocyte | 1 420 | 234 | — |
   | eosinophil | 3 117 | 322 | — |
   | basophil | 1 218 | 89 | — |
   | **total** | **10 298** | **4 339** | **2 119** |

2. **Entorno** (Python 3.11; GPU NVIDIA con CUDA 12.8 **opcional**). Sin GPU el notebook también funciona en CPU,
   pero el entrenamiento es mucho más lento (con una RTX 4050 tardó 17,7 min).
   ```
   py -3.11 -m venv .venv
   .venv\Scripts\activate
   pip install -r requirements.txt --extra-index-url https://download.pytorch.org/whl/cu128
   ```
   > ⚠️ **grad-cam puede quedar instalado vacío.** Se distribuye solo como código fuente y, al compilarlo con
   > setuptools recientes, pip dice "Successfully installed" pero `import pytorch_grad_cam` falla con
   > `ModuleNotFoundError`. Solución (compila con el setuptools del entorno):
   > ```
   > pip install wheel
   > pip install --force-reinstall --no-deps --no-build-isolation grad-cam==1.5.7
   > ```
   > Para comprobarlo: `python -c "from pytorch_grad_cam import GradCAM"`.
3. **Abrir el notebook** desde la carpeta del proyecto (las rutas son relativas), de una de estas formas:
   - **VS Code:** abrir la carpeta del proyecto, abrir `entrenamiento.ipynb` y elegir como kernel el Python de
     `.venv` (`.venv\Scripts\python.exe`). Necesita las extensiones *Python* y *Jupyter*.
   - **Jupyter:** con el entorno activado, `jupyter notebook entrenamiento.ipynb` (se abre en el navegador).

   Ejecutar todo con `MODO_RAPIDO = True`. Si termina sin errores, poner `MODO_RAPIDO = False` y ejecutar de nuevo.
   - Prueba rápida → `outputs/prueba_rapida/` (git la ignora; sus cifras no son válidas).
   - Entrenamiento completo → `outputs/` (incluye `model.onnx`, `labels.json` y `preprocessing.json` para la app).

## Decisiones tomadas

- **Clases:** 5 leucocitos (neutrófilo, linfocito, monocito, eosinófilo, basófilo). De PBC se ignoran `erythroblast`,
  `ig` (granulocitos inmaduros) y `platelet`.
- **Datos:** entrenamiento con PBC (partición estratificada 70/15/15). Validación externa con Raabin: **TestA** es la
  principal (5 clases) y **Test-B** la secundaria (solo linfocitos y neutrófilos; ahí solo se miden esas dos clases).
  Raabin nunca se usa para entrenar, ajustar ni calibrar.
- **Modelo:** solo **MobileNetV2** (`mobilenetv2_100.ra_in1k` de timm). Dos etapas (cabeza congelada → últimos bloques),
  pérdida con pesos por clase, precisión mixta, mejor época según F1 macro en validación.
- **Revisión manual:** si `max(softmax(logits / T)) < 0.65`. La temperatura `T` se ajusta con la validación de PBC
  (*temperature scaling*) para que la confianza sea realista; el umbral 0,65 es fijo.
- **Preprocesado idéntico al de la app:** 224×224 bilineal sin recorte, RGB, /255, media y desviación de ImageNet,
  NCHW float32. Se guarda en `preprocessing.json` junto con `T` y el umbral.
- **Formato del modelo:** el notebook exporta ONNX (opset 17, salida `logits` sin softmax) y
  `scripts/convertir_a_tflite.py` lo convierte a **TensorFlow Lite** para la app (entrada NHWC `[1, 224, 224, 3]`).

## Problemas encontrados y resueltos

- En `PBC/neutrophil` hay un archivo oculto de macOS (`.DS_169665.jpg`) que no es una imagen: se ignora.
- `cudnn.benchmark = True` hacía muy lenta la ejecución (≈30 s por cada tamaño de batch nuevo): se desactivó.
- timm inicializa la cabeza de MobileNetV2 con pesos grandes y no aprendía: se reinicializa con pesos pequeños.
- `grad-cam 1.5.7` quedaba instalado sin su código al compilarse con setuptools recientes: se reinstala con
  `--no-build-isolation` (ver "Cómo reproducirlo").

## App Android

Proyecto Gradle en `android/` (Kotlin + Jetpack Compose + Room + LiteRT, paquete `ec.edu.yachaytech.hemolearn`,
Android 8.0+, solo celulares de 64 bits `arm64-v8a`). Funciona sin internet y **no pide ningún permiso**. Se muestra en
**español o inglés** según el idioma del celular. Para entender el código: [docs/GUIA_DEL_CODIGO.md](docs/GUIA_DEL_CODIGO.md)
([English](docs/CODE_GUIDE.md)).

- **Bienvenida, registro y perfil local** (nombre y correo obligatorios). Los datos se quedan en el celular
  (`allowBackup="false"` y reglas de extracción: no van a Google Drive ni a otro celular).
- **Modo Estudio (gratis):** flashcards que se deslizan y se voltean, quiz de 5 preguntas con feedback (3 al día),
  Mi progreso (gráfico por célula y repaso de errores), racha, logros, encuesta de la prueba piloto y créditos.
- **Pro (1 USD, pago único; 7 días de prueba):** quizzes ilimitados, modo examen (20 preguntas, 10 min) y la IA:
  - **Pregúntale a la IA** en flashcards y quiz (en el quiz, solo después de responder).
  - **Modo Laboratorio de práctica:** conteo diferencial de 100 células del banco clasificadas por el modelo, alertas
    (NEU > 75 % → neutrofilia relativa; LYM < 20 % → linfopenia relativa) y reporte PDF para compartir.
  - **Foto propia (BETA):** galería o cámara, con control de calidad básico y aviso de que el modelo puede fallar con
    fotos de otros laboratorios.
- **IA en el celular:** `ia/ClasificadorCelulas.kt` carga `model.tflite` con LiteRT (como en el lab15), replica el
  preprocesado de `preprocessing.json` y aplica `softmax(logits / T)`; si `p_max < 0,65` muestra "Revisión manual".
- **Paridad Python–Kotlin:** pruebas unitarias (`.\gradlew.bat testDebugUnitTest`: normalización, softmax y los 7 casos
  de la regla de salud) y la pantalla "Verificar modelo" en Créditos (10 imágenes del banco contra los logits de PyTorch).

Ajustes que se cambian a mano (precio, enlace del formulario, días de prueba, límites): `android/app/src/main/java/ec/edu/yachaytech/hemolearn/Config.kt`.

### Convertir el modelo a TensorFlow Lite

La herramienta oficial `litert-torch` no se instala en Windows, así que se pasa por ONNX con `onnx2tf`, en un entorno
aparte (TensorFlow y el torch del entrenamiento no conviven bien):
```
py -3.11 -m venv .venv-tflite
.venv-tflite\Scripts\pip install -r scripts\requirements_tflite.txt --extra-index-url https://download.pytorch.org/whl/cpu
.venv-tflite\Scripts\python.exe scripts\convertir_a_tflite.py
```
El script genera `outputs/model.tflite`, lo compara con PyTorch en 50 imágenes del test (se detiene si no coinciden) y
copia a la app el modelo, `labels.json`, `preprocessing.json` y los valores de referencia para la paridad.

### Códigos de canje del plan Pro

Funcionan como una tarjeta de regalo: formato `HEMO-XXXX-XXXX`, sin O/0 ni I/1.

- La app **no** guarda los códigos, solo su *hash* (PBKDF2-SHA256, como se hace con las contraseñas), en
  `assets/codigos_pro_hash.txt`. Ese archivo se puede subir a GitHub: de un hash no se puede sacar el código.
- Los códigos reales y el control de ventas (`codigo, vendido_a, fecha`) están en `docs/codigos_pro.csv`, que git
  **ignora**. Haz una copia de seguridad de ese archivo (USB o tu Drive personal): es la única lista de códigos.
- Para crear más códigos: `.venv\Scripts\python.exe scripts\generar_codigos_pro.py --cantidad 20`. Los códigos nuevos
  solo funcionan en un APK compilado **después** de correr el script.
- Limitación (provisional): un código compartido también funciona en otro celular. En el futuro la validación la hará
  el backend en C#.

### Contenido, imágenes y compilación

- **Contenido médico:** las únicas fuentes son [`docs/contenido_educativo.md`](docs/contenido_educativo.md) y su
  traducción [`docs/contenido_educativo_en.md`](docs/contenido_educativo_en.md) (ambos **pendientes de revisión por un
  docente**). La app los lee desde `assets/contenido_educativo.json` y `assets/contenido_educativo_en.json`.
- **Textos de la interfaz:** `res/values/strings.xml` (español) y `res/values-en/strings.xml` (inglés), con las mismas claves.
- **Imágenes:** 40 por clase del conjunto de *test* de PBC (el modelo no las vio), ya en 224 × 224 como las ve el modelo.
- Si cambias el contenido o quieres otras imágenes: `.venv\Scripts\python.exe scripts\generar_assets_app.py`.
- **Requisitos para compilar:** Android Studio (trae el JDK en `jbr`) con el **Android SDK Platform 37** instalado
  (Android Studio → *Settings* → *Languages & Frameworks* → *Android SDK*). Para instalar la app: un celular con
  **Android 8.0 o superior** y procesador **arm64** (la app solo incluye `arm64-v8a`; casi todos los celulares
  actuales lo son).
- **`local.properties`** (ruta del SDK) no se sube a git. Android Studio lo crea solo al abrir la carpeta `android/`;
  sin abrirlo, se crea así desde la raíz del proyecto (cambia la ruta si tu SDK está en otro lugar):
  ```
  Set-Content android\local.properties "sdk.dir=$($env:LOCALAPPDATA -replace '\\','\\')\\Android\\Sdk" -Encoding ascii
  ```
  El archivo debe quedar con una línea como `sdk.dir=C:\\Users\\<usuario>\\AppData\\Local\\Android\\Sdk`
  (con barras invertidas dobles; también vale `sdk.dir=C:/Users/<usuario>/AppData/Local/Android/Sdk`).
- **Compilar el APK de prueba** (sin abrir Android Studio), en PowerShell:
  ```
  cd android
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat assembleDebug
  ```
  El APK queda en `android/app/build/outputs/apk/debug/app-debug.apk`. Se copia al celular y se instala (hay que
  permitir "instalar apps de origen desconocido").

## Próximos pasos

1. Probar la v0.3.0 en un celular (incluida la pantalla "Verificar modelo"), pegar el enlace real del formulario en
   `Config.kt`, revisión del contenido (español e inglés) por un docente y prueba piloto con 5 estudiantes.
2. Para fotos propias fiables: recorte que normalice el tamaño de la célula y un control de calidad más completo.
3. Mejorar la generalización entre centros (más aumento de color y escala, o entrenar con datos de varios centros).
4. Backend en C# para cuentas, validación de los códigos Pro y sincronización del progreso.

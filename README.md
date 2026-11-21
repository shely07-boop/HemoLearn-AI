# HemoLearn AI — clasificador de leucocitos

Modelo de visión para la app educativa **HemoLearn AI** (Android: Kotlin + Jetpack Compose + Room).
Clasifica imágenes de **una sola célula** en 5 clases: `basophil`, `eosinophil`, `lymphocyte`, `monocyte` y `neutrophil`,
con **MobileNetV2** exportado a ONNX para ejecutarse en el teléfono con ONNX Runtime para Android.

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
| App v0.2.0, fase 1 de mejoras: diseño, perfil local, planes y tienda Pro, racha, logros, encuesta | ✅ Compila (pendiente de probar en un celular) |
| Integración del ONNX en la app | ⏳ Pendiente (siguiente fase) |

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
android/              app Android del Study Mode (proyecto Gradle)
docs/                 contenido_educativo.md: fuente única del contenido médico
scripts/              generar_assets_app.py: genera el JSON y las imágenes de la app
data/                 datasets (no se suben a git; ver abajo)
outputs/              se crea al ejecutar el notebook
```

Secciones del notebook: 1. Contexto y estado del arte · 2. Configuración · 3. Datos · 4. Particiones 70/15/15 ·
5. Preprocesamiento · 6. Entrenamiento por etapas · 7. Evaluación (PBC y Raabin) · 8. Calibración y umbral ·
9. Grad-CAM · 10. Regla de salud · 11. Exportación ONNX · 12. Entregables y conclusiones.

## Cómo reproducirlo

1. **Datos** (no están en git por tamaño). Estructura esperada:
   ```
   data/PBC_dataset_normal_DIB/<basophil, eosinophil, lymphocyte, monocyte, neutrophil, erythroblast, ig, platelet>/
   data/Raabin/TestA/<Basophil, Eosinophil, Lymphocyte, Monocyte, Neutrophil>/
   data/Raabin/Test-B/<Lymphocyte, Neutrophil>/
   ```
   - PBC: Acevedo et al., Mendeley Data, DOI [10.17632/snkd93bnjr.1](https://doi.org/10.17632/snkd93bnjr.1)
   - Raabin-WBC (double-labeled): subconjuntos TestA y Test-B

   | Clase | PBC | Raabin TestA | Raabin Test-B |
   |---|---:|---:|---:|
   | neutrophil | 3 329 | 2 660 | 1 971 |
   | lymphocyte | 1 214 | 1 034 | 148 |
   | monocyte | 1 420 | 234 | — |
   | eosinophil | 3 117 | 322 | — |
   | basophil | 1 218 | 89 | — |
   | **total** | **10 298** | **4 339** | **2 119** |

2. **Entorno** (Python 3.11, GPU NVIDIA con CUDA 12.8):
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
3. Abrir `entrenamiento.ipynb` desde la carpeta del proyecto (las rutas son relativas) y ejecutar todo con
   `MODO_RAPIDO = True`. Si termina sin errores, poner `MODO_RAPIDO = False` y ejecutar de nuevo.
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
- **Formato del modelo:** ONNX (opset 17), salida `logits` sin softmax.

## Problemas encontrados y resueltos

- En `PBC/neutrophil` hay un archivo oculto de macOS (`.DS_169665.jpg`) que no es una imagen: se ignora.
- `cudnn.benchmark = True` hacía muy lenta la ejecución (≈30 s por cada tamaño de batch nuevo): se desactivó.
- timm inicializa la cabeza de MobileNetV2 con pesos grandes y no aprendía: se reinicializa con pesos pequeños.
- `grad-cam 1.5.7` quedaba instalado sin su código al compilarse con setuptools recientes: se reinstala con
  `--no-build-isolation` (ver "Cómo reproducirlo").

## App Android (Study Mode)

Proyecto Gradle en `android/` (Kotlin + Jetpack Compose + Room, paquete `ec.edu.yachaytech.hemolearn`, Android 8.0+).
Funciona sin internet y no pide ningún permiso. Incluye:

- **Bienvenida, registro y perfil local** (nombre y correo obligatorios; carrera, universidad y semestre opcionales).
  Los datos se guardan solo en el celular (`allowBackup="false"`: tampoco van a las copias de Google Drive).
- **Modo Estudio:** flashcards que se deslizan y se voltean, quiz de 5 preguntas con feedback, Mi progreso (gráfico de
  aciertos por célula y repaso de errores), racha diaria, logros, encuesta de la prueba piloto y créditos.
- **Planes:** Gratis (3 quizzes al día) o Pro (quizzes ilimitados y modo examen de 20 preguntas con cronómetro), con
  7 días de prueba. Las funciones de IA aparecen en la tienda como "Próximamente".

Ajustes que se cambian a mano (precio, enlace del formulario, días de prueba, límites): `android/app/src/main/java/ec/edu/yachaytech/hemolearn/Config.kt`.

### Códigos de canje del plan Pro

Funcionan como una tarjeta de regalo: formato `HEMO-XXXX-XXXX`, sin O/0 ni I/1.

- La app **no** guarda los códigos, solo su *hash* (PBKDF2-SHA256, como se hace con las contraseñas), en
  `assets/codigos_pro_hash.txt`. Ese archivo se puede subir a GitHub: de un hash no se puede sacar el código.
- Los códigos reales y el control de ventas (`codigo, vendido_a, fecha`) están en `docs/codigos_pro.csv`, que git
  **ignora**. Haz una copia de seguridad de ese archivo (USB o tu Drive personal): es la única lista de códigos.
- Para crear más códigos:
  ```
  .venv\Scripts\python.exe scripts\generar_codigos_pro.py --cantidad 20
  ```
  Los códigos nuevos solo funcionan en un APK compilado **después** de correr el script.
- Limitación (provisional): un código compartido también funciona en otro celular. En el futuro la validación la hará
  el backend en C#.

- **Contenido médico:** la única fuente es [`docs/contenido_educativo.md`](docs/contenido_educativo.md). La app lo lee
  desde `android/app/src/main/assets/contenido_educativo.json`, que se genera copiando el texto tal cual.
- **Imágenes:** 20 por clase del conjunto de *test* de PBC (el modelo no las vio), reducidas a 256 px.
- Si cambias el contenido o quieres otras imágenes, regenera los assets:
  ```
  .venv\Scripts\python.exe scripts\generar_assets_app.py
  ```
- **Compilar el APK de prueba** (sin abrir Android Studio), en PowerShell:
  ```
  cd android
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat assembleDebug
  ```
  El APK queda en `android/app/build/outputs/apk/debug/app-debug.apk`. `local.properties` (ruta del SDK) no se sube a
  git: Android Studio lo crea solo al abrir el proyecto.

## Próximos pasos

1. Probar la v0.2.0 en un celular, pegar el enlace real del formulario en `Config.kt`, revisión del contenido educativo
   por un docente y prueba piloto con 5 estudiantes (usando la encuesta de la app).
2. Integrar `outputs/model.onnx` en la app con ONNX Runtime para Android, usándolo con imágenes del banco de estudio
   (tipo PBC), donde el modelo es fiable.
3. Antes de aceptar fotos propias (cámara/galería): recorte que normalice el tamaño de la célula y control de calidad.
4. Mejorar la generalización entre centros (más aumento de color y escala, o entrenar con datos de varios centros).

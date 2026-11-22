# HemoLearn AI

App educativa para Android dirigida a estudiantes de ciencias de la salud, para aprender a identificar glóbulos
blancos (leucocitos) en imágenes de frotis de sangre. **Es una herramienta de estudio, NO de diagnóstico clínico**:
todo texto, resultado o alerta debe presentarse así.

Modelo de negocio: plan gratuito (Study Mode) con prueba gratis, suscripción mensual (Pro) y licencias para
universidades. Propuesta de valor: estudio organizado, simple y rápido, con retroalimentación inmediata y
seguimiento personalizado del aprendizaje.

## Decisiones vigentes (no cambiarlas sin preguntar)

- **Clases (5):** neutrófilo, linfocito, monocito, eosinófilo, basófilo. En código y en `labels.json` el orden es
  `['basophil', 'eosinophil', 'lymphocyte', 'monocyte', 'neutrophil']`; el modelo depende de ese orden.
- **Modelo:** solo **MobileNetV2** (`mobilenetv2_100.ra_in1k`, timm). Nada de ResNet18 ni DeiT-Tiny.
- **Formato en la app: TensorFlow Lite** (`outputs/model.tflite`, cargado con LiteRT 1.4.0 como en el lab15 de la
  autora), entrada `[1, 224, 224, 3]` **NHWC** float32 ya normalizada, salida `[1, 5]` logits sin softmax. Se obtiene con
  `scripts/convertir_a_tflite.py` (PyTorch → `outputs/model.onnx` (opset 17, NCHW) → onnx2tf → TFLite) en el entorno
  aparte `.venv-tflite` (`scripts/requirements_tflite.txt`); litert-torch no se instala en Windows. El script exige misma
  clase en 50/50 imágenes del test y |Δlogits| < 1e-3 (resultado: 50/50, 3,9e-5).
- **Revisión manual:** `p = softmax(logits / T)`; si `max(p) < 0.65` → "revisión manual". `T` se calibra con la
  validación de PBC; el umbral 0.65 es fijo.
- **Preprocesado (igual en Python y en la app):** resize directo a 224×224 bilineal sin recorte → RGB → `/255` →
  `(x - mean) / std` con media `[0.485, 0.456, 0.406]` y desviación `[0.229, 0.224, 0.225]` → NCHW.
- **Datos:** entrenamiento con PBC (70/15/15 estratificado, semilla 42). Validación externa con Raabin-WBC
  **TestA** (principal, 5 clases) y **Test-B** (solo linfocitos y neutrófilos). Raabin nunca se usa para entrenar,
  calibrar ni elegir nada. De PBC se ignoran `erythroblast`, `ig` y `platelet`.
- **App:** Android en **Kotlin + Jetpack Compose + Room** (no Java, no XML, no Flutter). Inferencia en el
  dispositivo con LiteRT (TensorFlow Lite), solo `arm64-v8a` para reducir el APK.
- **Backend (confirmado):** API REST en **C# (ASP.NET Core)** con **PostgreSQL** para cuentas, acceso Pro
  (HTTP 402 → pantalla de upgrade), sincronización del progreso de Room, lotes de laboratorio, alertas (Lab Mode)
  y reportes PDF.

## MVP

1. Flashcards de los 5 tipos de leucocitos
2. Quizzes cortos de 5 preguntas
3. Retroalimentación instantánea (respuesta correcta + explicación sobre núcleo y gránulos)
4. Progreso de aprendizaje (puntajes y revisión de errores), guardado offline con Room
5. Clasificación con IA de imágenes de una sola célula
6. Prueba piloto con 5 estudiantes

Modo Laboratorio (Pro, fuera del MVP; ya implementado en la app como práctica con células del banco): conteo diferencial con n ≥ 100; alertas `NEU > 75 %` → neutrofilia relativa y
`LYM < 20 %` → linfopenia relativa; reporte PDF de práctica. La lógica de referencia es `regla_salud` (sección 10
del notebook) y sus 7 casos de prueba.

Flujo previsto en la app: control de calidad de la imagen (tinción Wright/Giemsa, contraste, desenfoque, recorte de
una sola célula; si falla, rechazar explicando el motivo) → preprocesado → inferencia → validación formativa
(comparar con la etiqueta experta) → feedback.

## Estado del proyecto (21-11-2026)

- ✅ Datos descargados y organizados en `data/` (PBC 10 298, TestA 4 339, Test-B 2 119 imágenes de las 5 clases).
- ✅ Entorno `.venv` (Python 3.11.9, torch 2.11 + CUDA 12.8) funcionando con la GPU.
- ✅ Notebook `entrenamiento.ipynb` ajustado a MobileNetV2 + umbral 0.65 calibrado; prueba rápida y
  entrenamiento completo ejecutados sin errores (17,7 min, 17 épocas, T = 0.98).
- ✅ `outputs/model.onnx` (8,5 MB), `labels.json` y `preprocessing.json` generados y versionados.
- ✅ `outputs/model.tflite` (8,9 MB) con `scripts/convertir_a_tflite.py`: 50/50 misma clase que PyTorch, |Δlogits| máx. 3,9e-5.
- Resultados: PBC test acc 98,6 % / F1 macro 98,3 %; Raabin TestA acc 80,2 % / F1 macro 52,4 % (eosinófilo F1 15 %,
  basófilo 35 %); Raabin Test-B acc 15,4 % (el 83 % se predice como monocito: recortes más cerrados, la célula llena
  el encuadre). Con 0.65 va a revisión manual el 0,6 % de PBC test, el 20,7 % de TestA y el 28,6 % de Test-B.
- **Limitación clave:** el modelo solo es fiable con imágenes como las de PBC (mismo centro, escala y tinción). Fuera
  de ese dominio puede equivocarse con confianza alta, y el umbral 0.65 no lo detecta. No usarlo con fotos de
  cámara/galería sin antes normalizar el recorte/escala y añadir control de calidad.
- ✅ App Android del Study Mode en `android/` (Kotlin + Compose + Room, `ec.edu.yachaytech.hemolearn`, minSdk 26,
  compile/targetSdk 37): flashcards, quiz de 5 preguntas con feedback, Mi progreso (Room: puntajes y errores, con
  repaso) y Créditos. Sin internet. Probada en el emulador `Medium_Phone_API_37.0` sin fallos.
- ✅ App v0.2.0 (fase 1 de mejoras para venderla): diseño propio (paleta, logo vectorial, splash, color por célula,
  íconos Material copiados en `ui/Iconos.kt`), perfil local en Room (registro la primera vez, Mi perfil), planes
  Gratis (3 quizzes/día) y Pro (quizzes ilimitados + modo examen 20 preguntas/10 min) con 7 días de prueba, tienda
  "Hazte Pro" (funciones de IA como "Próximamente"), racha, logros, compartir resultado y encuesta de la prueba piloto.
- ✅ App v0.3.0 (fase 2): precio 1 USD; IA con TFLite solo para Pro ("Pregúntale a la IA" en flashcards y quiz,
  Modo Laboratorio con PDF, foto propia BETA); "Verificar modelo" en Créditos; app bilingüe (es/en); código
  simplificado (`BotonPrincipal`, `BotonSecundario`, `ColumnaDePantalla`); guías `docs/GUIA_DEL_CODIGO.md` y
  `docs/CODE_GUIDE.md`. Compila, 9 pruebas unitarias y lint sin errores. **Desde la v0.2.0 no se usa el emulador**: la
  usuaria prueba el APK en su celular y toma las capturas. No abrir el emulador.
- ❌ Falta: probar la v0.3.0 en un celular (incluida "Verificar modelo"), pegar el enlace real del formulario, revisión
  del contenido (es y en) por un docente, prueba piloto y backend en C#.

### App Android: reglas

- **Contenido médico:** únicas fuentes `docs/contenido_educativo.md` y su traducción `docs/contenido_educativo_en.md`
  (ambas pendientes de revisión docente). No inventar ni cambiar texto médico; si cambia el español, actualizar el
  inglés con el mismo significado. Los JSON de la app (`assets/contenido_educativo.json` y `_en.json`) se regeneran con
  `.venv\Scripts\python.exe scripts\generar_assets_app.py`, que copia el texto literal (con `**`/`*`, que la app muestra
  como negrita/cursiva) y comprueba clases (`outputs/labels.json`) y que ambos idiomas tengan la misma estructura.
- **Textos de la interfaz:** nunca escritos en el código; van en `res/values/strings.xml` (español, por defecto) y
  `res/values-en/strings.xml` (inglés), con las mismas claves. Datos guardados en Room como códigos, no como texto.
- **Imágenes:** 40 por clase del split de test de PBC, ya en 224×224 (bilineal, igual que `tf_eval`), en
  `assets/imagenes/<clase>/`.
- **IA:** `ia/ClasificadorCelulas.kt` (LiteRT como en el lab15). Funciones de IA solo para Pro. En el quiz, la IA solo
  se consulta después de responder. Si cambia el modelo, el preprocesado, T o el umbral: volver a correr
  `scripts/convertir_a_tflite.py` (actualiza assets, `paridad_python.json` y `src/test/resources/paridad_python.csv`).
- **Código sencillo** (lo mantiene una estudiante): sin Navigation ni librerías extra (la única añadida es LiteRT);
  cambio de pantalla con un `enum` en `MainActivity`; botones y columnas con los componentes de `ui/Comunes.kt`;
  comentarios cortos en español.
- **Versiones** (en `android/gradle/libs.versions.toml`): Gradle 9.6.0, AGP 9.5.1, Kotlin 2.3.21, KSP 2.3.14,
  Room 2.8.5, Compose BOM 2026.09.00, LiteRT 1.4.0, JUnit 4.13.2. Las BOM más nuevas (Compose 1.13) exigen el SDK
  37.1, que no está instalado. Solo `arm64-v8a` (`abiFilters`) para reducir el APK.
- **Ajustes de negocio** (precio 1 USD pago único, enlace del formulario `PEGAR_ENLACE_FORMULARIO`, días de prueba,
  límites): solo en `Config.kt`. La app no debe mostrar teléfono, cuenta bancaria ni datos personales de la autora.
- **Códigos Pro (PROVISIONAL):** códigos de canje `HEMO-XXXX-XXXX` (sin O/0/I/1). La app guarda solo su hash
  PBKDF2-SHA256 (sal `HemoLearnAI-canje-v1`, 100 000 iteraciones; iguales en `datos/CodigosCanje.kt` y en el script)
  en `assets/codigos_pro_hash.txt`. Los códigos reales están en `docs/codigos_pro.csv` (ignorado por git; nunca
  subirlo). Se generan con `scripts/generar_codigos_pro.py`. Limitación aceptada: un código compartido también
  funciona en otro celular, y la prueba de 7 días se reinicia al reinstalar. En el futuro la validación la hará el
  backend en C#.
- **Room:** versión 2 con `fallbackToDestructiveMigration`. Si se cambia el esquema cuando ya haya usuarios reales,
  escribir una migración para no borrar su progreso.
- **Compilar:** en `android/`, con `JAVA_HOME` = `C:\Program Files\Android\Android Studio\jbr`, ejecutar
  `gradlew.bat assembleDebug` → `android/app/build/outputs/apk/debug/app-debug.apk`. Pruebas: `gradlew.bat
  testDebugUnitTest`; lint: `gradlew.bat lintDebug` (debe quedar sin errores).

Entorno de entrenamiento: esta computadora (Windows 11, NVIDIA RTX 4050 Laptop 6 GB). Python 3.11 con
`requirements.txt` (torch 2.11 + CUDA 12.8).

## Estructura

```
entrenamiento.ipynb   notebook de entrenamiento (12 secciones)
requirements.txt      dependencias exactas (Python 3.11)
README.md             cómo reproducir y decisiones
android/              app Android, proyecto Gradle
docs/                 contenido_educativo.md + _en.md (contenido médico), GUIA_DEL_CODIGO.md + CODE_GUIDE.md
scripts/              generar_assets_app.py, convertir_a_tflite.py (+ requirements_tflite.txt), generar_codigos_pro.py
data/                 datasets (git los ignora)
outputs/              se genera al ejecutar: model.onnx, model.tflite, labels.json, preprocessing.json, métricas, figuras
outputs/prueba_rapida/  salidas de MODO_RAPIDO (git las ignora; cifras no válidas)
```

## Convenciones

- Código, comentarios, nombres de variables y textos en **español** (como el notebook existente).
- El notebook se ejecuta desde la raíz del proyecto: las rutas (`data/...`, `outputs/...`) son relativas.
- Ninguna cifra de resultados se escribe a mano: todas salen de la ejecución.
- Si cambia el preprocesado, la temperatura o el umbral en Python, actualizar `preprocessing.json` y la app a la vez;
  la app debe tener una prueba de paridad contra los logits de Python.

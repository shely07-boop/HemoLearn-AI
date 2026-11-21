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
- **Modelo:** solo **MobileNetV2** (`mobilenetv2_100.ra_in1k`, timm). Nada de ResNet18, DeiT-Tiny ni TFLite.
- **Formato:** ONNX (opset 17), entrada `input` `[1, 3, 224, 224]` NCHW float32, salida `logits` `[1, 5]` sin softmax.
- **Revisión manual:** `p = softmax(logits / T)`; si `max(p) < 0.65` → "revisión manual". `T` se calibra con la
  validación de PBC; el umbral 0.65 es fijo.
- **Preprocesado (igual en Python y en la app):** resize directo a 224×224 bilineal sin recorte → RGB → `/255` →
  `(x - mean) / std` con media `[0.485, 0.456, 0.406]` y desviación `[0.229, 0.224, 0.225]` → NCHW.
- **Datos:** entrenamiento con PBC (70/15/15 estratificado, semilla 42). Validación externa con Raabin-WBC
  **TestA** (principal, 5 clases) y **Test-B** (solo linfocitos y neutrófilos). Raabin nunca se usa para entrenar,
  calibrar ni elegir nada. De PBC se ignoran `erythroblast`, `ig` y `platelet`.
- **App:** Android en **Kotlin + Jetpack Compose + Room** (no Java, no XML, no Flutter). Inferencia en el
  dispositivo con ONNX Runtime para Android.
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

Lab Mode (Pro, fuera del MVP): conteo diferencial con n ≥ 100; alertas `NEU > 75 %` → neutrofilia relativa y
`LYM < 20 %` → linfopenia relativa; reporte PDF de práctica. La lógica de referencia es `regla_salud` (sección 10
del notebook) y sus 7 casos de prueba.

Flujo previsto en la app: control de calidad de la imagen (tinción Wright/Giemsa, contraste, desenfoque, recorte de
una sola célula; si falla, rechazar explicando el motivo) → preprocesado → inferencia → validación formativa
(comparar con la etiqueta experta) → feedback.

## Estado del proyecto (21-11-2026)

- ✅ Datos descargados y organizados en `data/` (PBC 10 298, TestA 4 339, Test-B 2 119 imágenes de las 5 clases).
- ✅ Notebook `entrenamiento.ipynb` ajustado a MobileNetV2 + umbral 0.65 calibrado, sin salidas guardadas.
  Revisado de forma estática (compila, sin nombres sin definir), **todavía sin ejecutar tras el ajuste**.
- ⏳ Pendiente: crear el entorno (Python 3.11), correr `MODO_RAPIDO = True` y luego el entrenamiento completo.
- ❌ No existe `outputs/model.onnx` todavía.
- ❌ No existe la app Android, ni el banco de preguntas/explicaciones, ni el backend en C#.

Entorno de entrenamiento: esta computadora (Windows 11, NVIDIA RTX 4050 Laptop 6 GB). Python 3.11 con
`requirements.txt` (torch 2.11 + CUDA 12.8).

## Estructura

```
entrenamiento.ipynb   notebook de entrenamiento (12 secciones)
requirements.txt      dependencias exactas (Python 3.11)
README.md             cómo reproducir y decisiones
data/                 datasets (git los ignora)
outputs/              se genera al ejecutar: model.onnx, labels.json, preprocessing.json, métricas, figuras
outputs/prueba_rapida/  salidas de MODO_RAPIDO (git las ignora; cifras no válidas)
```

## Convenciones

- Código, comentarios, nombres de variables y textos en **español** (como el notebook existente).
- El notebook se ejecuta desde la raíz del proyecto: las rutas (`data/...`, `outputs/...`) son relativas.
- Ninguna cifra de resultados se escribe a mano: todas salen de la ejecución.
- Si cambia el preprocesado, la temperatura o el umbral en Python, actualizar `preprocessing.json` y la app a la vez;
  la app debe tener una prueba de paridad contra los logits de Python.

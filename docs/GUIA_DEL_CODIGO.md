# Guía del código de HemoLearn AI

Esta guía explica, en lenguaje sencillo, cómo está hecha la app: qué hace cada archivo, cómo se conectan y qué
conceptos se usan. Está pensada para alguien que está aprendiendo Android. La versión en inglés está en
[CODE_GUIDE.md](CODE_GUIDE.md).

> HemoLearn AI es una **herramienta educativa, no de diagnóstico**.

---

## 1. La idea general

La app tiene dos partes que se hicieron por separado:

1. **El modelo de IA (Python).** En `entrenamiento.ipynb` se entrenó una red **MobileNetV2** con imágenes del
   dataset PBC para reconocer 5 tipos de leucocitos. El modelo entrenado se convirtió a **TensorFlow Lite**
   (`outputs/model.tflite`) para que funcione dentro del celular.
2. **La app Android (Kotlin).** Está en la carpeta `android/`. Muestra flashcards, quizzes y el progreso, y usa el
   modelo para las funciones de IA (Pro).

Todo funciona **sin internet**: el contenido, las imágenes y el modelo van dentro del APK, y los datos del
estudiante se guardan en el celular con una base de datos (Room).

```
docs/contenido_educativo.md  ──┐  (scripts/generar_assets_app.py)
docs/contenido_educativo_en.md ┴─►  assets/contenido_educativo*.json  ─┐
PBC (test) ─────────────────────►  assets/imagenes/<clase>/*.jpg     ─┤
modelo PyTorch → ONNX → TFLite ─►  assets/model.tflite + labels.json ─┼─►  APP  ─►  Room (perfil, progreso)
scripts/generar_codigos_pro.py ─►  assets/codigos_pro_hash.txt       ─┘
```

---

## 2. Cómo está organizado el código

Todo el código Kotlin está en `android/app/src/main/java/ec/edu/yachaytech/hemolearn/`, en tres carpetas:

| Carpeta | Qué contiene |
|---|---|
| `datos/` | Lo que la app **guarda o lee**: contenido educativo, banco de imágenes, base de datos, planes, estadísticas, códigos Pro |
| `ia/` | Todo lo del **modelo de IA**: clasificador, cálculos, regla de alertas, Modo Laboratorio, reporte PDF, control de calidad de fotos |
| `ui/` | Lo que se **ve**: una pantalla por archivo, más colores, íconos y piezas comunes |

### Archivos de la raíz

| Archivo | Para qué sirve |
|---|---|
| `MainActivity.kt` | Punto de entrada. Carga el contenido, las imágenes y la base de datos, y decide **qué pantalla se muestra**. Las pantallas son un `enum class Pantalla` y se cambia de una a otra cambiando una variable (sin librerías de navegación). También controla el límite de quizzes y qué funciones son Pro. |
| `Config.kt` | Ajustes que se cambian a mano: **precio** (1 USD), **enlace del formulario**, días de prueba y límites del plan gratis. |

### `datos/`

| Archivo | Para qué sirve |
|---|---|
| `ContenidoEducativo.kt` | Lee el JSON del contenido (fichas, feedback, referencias) en el idioma del celular. |
| `BancoImagenes.kt` | Lista las imágenes de `assets/imagenes/` y arma quizzes, exámenes y repasos al azar. |
| `BaseDeDatos.kt` | La base de datos **Room**: tablas (perfil, resultados, respuestas, errores, días de estudio, encuestas) y las consultas (`ProgresoDao`). |
| `Planes.kt` | Calcula el plan actual (Gratis, Prueba o Pro) y los días de prueba que quedan. |
| `Estadisticas.kt` | Calcula promedio, racha, aciertos por célula y logros a partir de lo guardado. |
| `CodigosCanje.kt` | Comprueba los códigos Pro comparando su **hash** (ver sección 3.7). |

### `ia/`

| Archivo | Para qué sirve |
|---|---|
| `ClasificadorCelulas.kt` | Carga `model.tflite` con **LiteRT** (igual que en el lab15), prepara la imagen y devuelve la predicción. |
| `Matematica.kt` | Normalización de píxeles y `softmax(logits / T)`. No usa nada de Android, por eso se puede probar en la computadora. |
| `ReglaSalud.kt` | Regla de alertas del Modo Laboratorio (neutrofilia y linfopenia relativa). Es la misma del notebook. |
| `Laboratorio.kt` | Arma el "frotis simulado" de 100 células según el caso elegido. |
| `ReportePdf.kt` | Crea el reporte PDF con `PdfDocument` y lo comparte. |
| `ControlCalidad.kt` | Rechaza fotos muy pequeñas, oscuras, claras o sin contraste. |

### `ui/`

| Archivo | Pantalla o pieza |
|---|---|
| `Tema.kt` | Colores de la app y el color de cada célula. |
| `Iconos.kt` | Íconos de Material copiados como trazos (para no añadir una librería pesada). |
| `Comunes.kt` | Piezas que usan varias pantallas: `PantallaBase` (barra superior), `ColumnaDePantalla`, `BotonPrincipal`, `BotonSecundario`, `Tarjeta`, imagen de una célula, texto con negritas, compartir y abrir enlaces. |
| `ComponentesIA.kt` | Botón "Pregúntale a la IA" y la tarjeta con la respuesta del modelo. |
| `PantallaBienvenida.kt` | Logo animado al abrir la app. |
| `PantallaRegistro.kt` | Registro la primera vez y formulario del perfil. |
| `PantallaPlanes.kt` | Elegir "Plan Gratis" o "Probar Pro 7 días". |
| `PantallaInicio.kt` | Saludo, resumen y menú. |
| `PantallaFlashcards.kt` | Tarjetas que se deslizan y se voltean. |
| `PantallaQuiz.kt` | Quiz de 5 preguntas, opciones y pantalla de resultado. |
| `PantallaExamen.kt` | Modo examen (20 preguntas con cronómetro). |
| `PantallaProgreso.kt` | Puntajes, gráfico por célula y errores para repasar. |
| `PantallaPerfil.kt` | Datos del estudiante, plan, racha y logros. |
| `PantallaPro.kt` | Tienda "Hazte Pro" y campo del código. |
| `PantallaLaboratorio.kt` | Modo Laboratorio de práctica. |
| `PantallaFoto.kt` | Subir foto propia (BETA). |
| `PantallaVerificarModelo.kt` | Prueba de paridad Python–Kotlin en el celular. |
| `PantallaEncuesta.kt` | Encuesta de la prueba piloto. |
| `PantallaCreditos.kt` | Aviso, privacidad, créditos y referencias. |

### Otros archivos importantes

| Archivo | Para qué sirve |
|---|---|
| `res/values/strings.xml` y `res/values-en/strings.xml` | Todos los textos de la app en español e inglés. |
| `AndroidManifest.xml` | Describe la app: no pide permisos, no hace copias de seguridad y declara el `FileProvider`. |
| `app/build.gradle.kts` y `gradle/libs.versions.toml` | Configuración y versiones de las librerías. |
| `app/src/test/` | Pruebas unitarias (regla de salud y paridad con Python). |

### Cómo se conectan (un ejemplo: responder una pregunta del quiz)

1. `PantallaInicio` llama a `alEmpezarQuiz` → `MainActivity.empezarQuiz()` revisa el límite diario y pide
   5 preguntas a `BancoImagenes.crearQuiz()`.
2. `MainActivity` cambia `pantalla = Pantalla.QUIZ` y Compose dibuja `PantallaQuiz`.
3. Al tocar una opción, `PantallaQuiz` guarda la respuesta con `ProgresoDao` (Room).
4. Room avisa que los datos cambiaron (**Flow**), `MainActivity` recalcula `Estadisticas` y el inicio y "Mi
   progreso" se actualizan solos.

---

## 3. Conceptos usados

### 3.1 Kotlin
Lenguaje oficial de Android. Es más corto y seguro que Java: por ejemplo, distingue entre variables que pueden ser
`null` (`Perfil?`) y las que no, y así evita muchos cierres inesperados de la app. Las `data class` guardan datos en
una línea, por ejemplo `data class ImagenCelula(val ruta: String, val clase: String)`.

### 3.2 Jetpack Compose
Forma moderna de dibujar pantallas **con código Kotlin**, sin archivos XML.
- Una **función `@Composable`** describe cómo se ve una parte de la pantalla, por ejemplo `PantallaQuiz(...)`.
- El **estado** son variables que, al cambiar, redibujan la pantalla solas. Se crean con
  `var elegida by remember { mutableStateOf<String?>(null) }`. `remember` hace que el valor no se pierda al redibujar.
- **`LaunchedEffect`** ejecuta código cuando la pantalla aparece (por ejemplo, el cronómetro del examen).
- **`stringResource(R.string.x)`** toma un texto de `strings.xml` en el idioma del celular.

### 3.3 Room (base de datos)
Room guarda datos en el celular con SQLite, pero con código Kotlin sencillo:
- Una **entidad** (`@Entity`) es una tabla, por ejemplo `ResultadoQuiz`.
- El **DAO** (`@Dao`, `ProgresoDao`) tiene las consultas: `@Insert`, `@Query("SELECT ...")`.
- Las consultas que devuelven **`Flow`** avisan cada vez que los datos cambian; con `collectAsState()` la pantalla
  se actualiza sola.
- Las funciones `suspend` se llaman dentro de una **corrutina** para no congelar la pantalla.

### 3.4 Corrutinas
Permiten hacer trabajo lento (guardar en la base de datos, usar el modelo) **sin congelar la pantalla**.
`corrutinas.launch { ... }` empieza un trabajo y `withContext(Dispatchers.Default) { ... }` lo hace en otro hilo.

### 3.5 TensorFlow Lite (LiteRT)
Es la versión para celulares de TensorFlow. Igual que en el lab15:
1. `model.tflite` se abre de `assets` como `MappedByteBuffer` (por eso no se comprime en el APK: `noCompress += "tflite"`).
2. Se crea un `Interpreter` una sola vez.
3. La imagen se convierte en un `ByteBuffer` de números `float32` con forma **`[1, 224, 224, 3]`** (NHWC: una
   imagen, 224 filas, 224 columnas, 3 colores).
4. `interpreter.run(entrada, salida)` llena la salida: 5 **logits** (un número por clase).

**Preprocesado** (igual que en Python, `preprocessing.json`): cada píxel R, G, B se divide entre 255 y se normaliza
con `(x - media) / desviación`. **Postprocesado**: `p = softmax(logits / T)`, con la temperatura `T = 0.98`
calibrada en Python. Si la probabilidad más alta es menor que **0.65**, la app muestra **"Revisión manual"** en vez
de una respuesta.

### 3.6 Recursos de idioma
Los textos no se escriben en el código: están en `res/values/strings.xml` (español) y `res/values-en/strings.xml`
(inglés). Android elige solo el archivo según el idioma del celular. Los **plurales** (`<plurals>`) resuelven "1 día"
y "3 días". El contenido médico tiene dos JSON (español e inglés) y la app elige uno con el mismo criterio.

### 3.7 Hash de los códigos Pro
Los códigos de canje (`HEMO-XXXX-XXXX`) no se guardan en la app, para que no se puedan leer en GitHub. Se guarda su
**hash**, como se hace con las contraseñas:
- Un hash es una "huella": del código sale siempre la misma huella, pero de la huella **no** se puede sacar el código.
- Cuando alguien escribe un código, la app calcula su huella y la busca en `assets/codigos_pro_hash.txt`.
- Se usa **PBKDF2-SHA256** con 100 000 repeticiones y una "sal" fija, para que probar millones de códigos al azar
  tome demasiado tiempo.
- Los códigos reales están solo en `docs/codigos_pro.csv`, que git ignora.

Limitación aceptada (provisional): un código compartido también funciona en otro celular. En el futuro lo validará el
backend en C#.

### 3.8 Compartir archivos y fotos sin permisos
- **Photo Picker**: abre la galería sin pedir permiso de almacenamiento.
- **Cámara** (`TakePicture`): se le pide la foto a la app de cámara del celular, así que no se necesita el permiso
  de cámara.
- **FileProvider**: da a otra app (WhatsApp, correo) un enlace temporal a un archivo nuestro (el PDF o la foto) sin
  abrirle el resto de la app.

### 3.9 PdfDocument
Clase que ya viene en Android para crear PDF: se pide una página, se dibuja texto en su `Canvas` y se guarda.

---

## 4. De PyTorch a TensorFlow Lite

**Por qué:** el modelo se entrenó con PyTorch, pero en clase (lab15) usamos TensorFlow Lite en Android. Para usar lo
que ya sabemos, el modelo se convirtió a `.tflite`.

**Cómo** (`scripts/convertir_a_tflite.py`):
1. El notebook ya había exportado el modelo a **ONNX** (`outputs/model.onnx`), un formato común entre librerías.
2. **onnx2tf** convierte el ONNX a TensorFlow y luego a TFLite. De paso cambia el orden de los datos de
   **NCHW** (PyTorch: canal primero) a **NHWC** (TensorFlow: canal al final), que es el que usa el lab15.
3. Se compara PyTorch con TFLite en **50 imágenes del test**: misma clase en **50 de 50** y diferencia máxima de
   logits de **0,000039**. Es decir, dan lo mismo.

La herramienta oficial de Google para pasar de PyTorch a TFLite (`litert-torch`) no se puede instalar en Windows,
por eso se pasó por ONNX. La conversión usa un entorno aparte (`.venv-tflite`) porque TensorFlow y la versión de
PyTorch del entrenamiento no conviven bien.

**Paridad Python–Kotlin:** las pruebas unitarias comprueban que Kotlin calcula la normalización y el softmax igual
que Python, y la pantalla **"Verificar modelo"** (en Créditos) compara en el celular los resultados del modelo con
los de PyTorch en 10 imágenes del banco.

---

## 5. ¿Por qué Kotlin y Compose y no Java y XML?

- **Es lo que recomienda Google hoy.** Kotlin es el lenguaje preferido para Android desde 2019 y Compose es la forma
  recomendada de hacer pantallas.
- **Menos código.** Con XML cada pantalla necesita un archivo de diseño y código Java que lo conecte
  (`findViewById`). Con Compose la pantalla y su lógica están juntas en un solo archivo Kotlin.
- **Menos errores.** Kotlin obliga a pensar en los valores `null`, y Compose redibuja la pantalla sola cuando cambia el
  estado (no hay que actualizar cada vista a mano).
- **Encaja con Room y las corrutinas**: un `Flow` de Room se convierte en estado de Compose en una línea.

---

## 6. Cómo regenerar y compilar

| Qué | Comando (desde la raíz del proyecto) |
|---|---|
| Contenido y banco de imágenes | `.venv\Scripts\python.exe scripts\generar_assets_app.py` |
| Convertir el modelo a TFLite | `.venv-tflite\Scripts\python.exe scripts\convertir_a_tflite.py` |
| Generar códigos Pro | `.venv\Scripts\python.exe scripts\generar_codigos_pro.py --cantidad 20` |
| Compilar el APK | en `android/`: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` y `.\gradlew.bat assembleDebug` |
| Pruebas unitarias | en `android/`: `.\gradlew.bat testDebugUnitTest` |

---

## 7. Diez preguntas que podría hacer el profe

**1. ¿Cómo cambias de pantalla si no usas la librería de navegación?**
Con un `enum class Pantalla` y una variable de estado en `MainActivity`: `var pantalla by remember { mutableStateOf(Pantalla.INICIO) }`. Un `when (pantalla)` decide qué función `@Composable` se dibuja. Al cambiar la variable, Compose redibuja la nueva pantalla. El botón "atrás" se maneja con `BackHandler`.

**2. ¿Dónde y cómo se guarda el progreso?**
En una base de datos **Room** dentro del celular (`hemolearn.db`). Cada quiz terminado es una fila de la tabla `resultados`, cada respuesta va a `respuestas` y cada error a `errores`. Las pantallas leen esos datos con `Flow`, así que se actualizan solas cuando se guarda algo nuevo.

**3. ¿Cómo usa la app el modelo de IA?**
`ClasificadorCelulas` abre `model.tflite` de `assets` con LiteRT, convierte la imagen de 224×224 en un `ByteBuffer` normalizado `[1, 224, 224, 3]`, ejecuta `interpreter.run()` y obtiene 5 logits. Luego aplica `softmax(logits / T)` y, si la confianza es menor que 0,65, muestra "Revisión manual".

**4. ¿Cómo sabes que la app da los mismos resultados que Python?**
En tres niveles: (a) el script de conversión compara PyTorch y TFLite en 50 imágenes (50/50 misma clase, diferencia máxima 0,000039); (b) pruebas unitarias en Kotlin comparan la normalización y el softmax con valores calculados en Python; (c) la pantalla "Verificar modelo" compara en el celular los logits del modelo con los de PyTorch en 10 imágenes.

**5. ¿Por qué hay una "revisión manual" y qué significa la temperatura?**
Un modelo puede equivocarse. La temperatura `T` (calibrada con la validación de PBC) ajusta las probabilidades para que la confianza sea realista. Si la probabilidad más alta es menor que 0,65, la app no da una respuesta y pide revisar la célula. Aun así, con fotos de otros laboratorios el modelo puede equivocarse con confianza alta, por eso la foto propia es BETA.

**6. ¿Cómo funciona el código Pro sin internet y sin que se pueda copiar de GitHub?**
La app solo tiene el **hash** (PBKDF2) de cada código. Al escribir un código, la app calcula su hash y lo busca en la lista. Del hash no se puede obtener el código, y el hash lento hace que adivinar códigos al azar sea muy lento. Limitación: si alguien comparte su código, también funciona; en el futuro lo validará un servidor.

**7. ¿Qué pasa con la privacidad de los datos?**
Todo se guarda solo en el celular: la app no tiene permiso de internet, `allowBackup="false"` y las reglas de extracción de datos impiden copiarlos a Google Drive o a otro celular. La encuesta no guarda nombre ni correo, y el estudiante decide si la comparte.

**8. ¿Por qué la app no pide permisos para la cámara ni la galería?**
Porque no los necesita: la galería se abre con el **Photo Picker** y la cámara con `TakePicture`, que le pide la foto a la app de cámara. El reporte PDF y la foto se comparten con un **FileProvider**, que da un acceso temporal solo a ese archivo.

**9. ¿Cómo funciona el Modo Laboratorio?**
Toma 100 células del banco según un caso de práctica (normal, neutrofilia, linfopenia o al azar), la IA clasifica cada una y se cuenta cuántas hay de cada tipo. Luego aplica la misma regla del notebook: con n ≥ 100, NEU > 75 % → neutrofilia relativa y LYM < 20 % → linfopenia relativa. Muestra también el conteo según el experto para comparar, y genera un PDF de práctica. La regla tiene 7 pruebas unitarias.

**10. ¿Cómo se traduce la app al inglés?**
Todos los textos están en `strings.xml` (español, por defecto) y `values-en/strings.xml` (inglés), con las mismas claves. Android elige uno según el idioma del celular. El contenido médico tiene su versión en inglés (`docs/contenido_educativo_en.md`, pendiente de revisión docente), y el script de assets comprueba que ambas versiones tengan la misma estructura.

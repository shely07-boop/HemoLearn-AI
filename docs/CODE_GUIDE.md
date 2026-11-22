# HemoLearn AI code guide

This guide explains, in plain language, how the app is built: what each file does, how the files connect and which
concepts are used. It is written for someone who is learning Android. The Spanish version is
[GUIA_DEL_CODIGO.md](GUIA_DEL_CODIGO.md). Code names (files, functions, variables) are in Spanish, as in the project.

> HemoLearn AI is an **educational tool, not for diagnosis**.

---

## 1. The big picture

The app has two parts that were built separately:

1. **The AI model (Python).** In `entrenamiento.ipynb` a **MobileNetV2** network was trained on images from the PBC
   dataset to recognize 5 types of leukocytes. The trained model was converted to **TensorFlow Lite**
   (`outputs/model.tflite`) so it can run inside the phone.
2. **The Android app (Kotlin).** It lives in `android/`. It shows flashcards, quizzes and progress, and it uses the
   model for the AI features (Pro).

Everything works **offline**: the content, the images and the model are packed inside the APK, and the student's
data is stored on the phone in a database (Room).

```
docs/contenido_educativo.md  ──┐  (scripts/generar_assets_app.py)
docs/contenido_educativo_en.md ┴─►  assets/contenido_educativo*.json  ─┐
PBC (test) ─────────────────────►  assets/imagenes/<class>/*.jpg     ─┤
PyTorch model → ONNX → TFLite ──►  assets/model.tflite + labels.json ─┼─►  APP  ─►  Room (profile, progress)
scripts/generar_codigos_pro.py ─►  assets/codigos_pro_hash.txt       ─┘
```

---

## 2. How the code is organized

All the Kotlin code is in `android/app/src/main/java/ec/edu/yachaytech/hemolearn/`, in three folders:

| Folder | What it contains |
|---|---|
| `datos/` ("data") | What the app **stores or reads**: educational content, image bank, database, plans, statistics, Pro codes |
| `ia/` ("AI") | Everything about the **AI model**: classifier, math, alert rule, Lab Mode, PDF report, photo quality check |
| `ui/` | What you **see**: one screen per file, plus colors, icons and shared pieces |

### Root files

| File | Purpose |
|---|---|
| `MainActivity.kt` | Entry point. Loads the content, the images and the database, and decides **which screen is shown**. Screens are an `enum class Pantalla` and the app switches screens by changing one variable (no navigation library). It also enforces the daily quiz limit and which features are Pro. |
| `Config.kt` | Settings you change by hand: **price** (1 USD), **form link**, trial days and free-plan limits. |

### `datos/`

| File | Purpose |
|---|---|
| `ContenidoEducativo.kt` | Reads the content JSON (cell sheets, feedback, references) in the phone's language. |
| `BancoImagenes.kt` | Lists the images in `assets/imagenes/` and builds random quizzes, exams and reviews. |
| `BaseDeDatos.kt` | The **Room** database: tables (profile, results, answers, mistakes, study days, surveys) and queries (`ProgresoDao`). |
| `Planes.kt` | Works out the current plan (Free, Trial or Pro) and the trial days left. |
| `Estadisticas.kt` | Computes average, streak, accuracy per cell and achievements from the stored data. |
| `CodigosCanje.kt` | Checks Pro codes by comparing their **hash** (see section 3.7). |

### `ia/`

| File | Purpose |
|---|---|
| `ClasificadorCelulas.kt` | Loads `model.tflite` with **LiteRT** (as in lab15), prepares the image and returns the prediction. |
| `Matematica.kt` | Pixel normalization and `softmax(logits / T)`. It uses nothing from Android, so it can be tested on the computer. |
| `ReglaSalud.kt` | Lab Mode alert rule (relative neutrophilia and lymphopenia). Same rule as in the notebook. |
| `Laboratorio.kt` | Builds the 100-cell "simulated smear" for the chosen case. |
| `ReportePdf.kt` | Creates the PDF report with `PdfDocument` and shares it. |
| `ControlCalidad.kt` | Rejects photos that are too small, dark, bright or flat. |

### `ui/`

| File | Screen or piece |
|---|---|
| `Tema.kt` | App colors and the color of each cell type. |
| `Iconos.kt` | Material icons copied as vector paths (to avoid adding a heavy library). |
| `Comunes.kt` | Pieces used by several screens: `PantallaBase` (top bar), `ColumnaDePantalla`, `BotonPrincipal`, `BotonSecundario`, `Tarjeta`, cell image, bold/italic text, sharing and opening links. |
| `ComponentesIA.kt` | "Ask the AI" button and the card with the model's answer. |
| `PantallaBienvenida.kt` | Animated logo when the app opens. |
| `PantallaRegistro.kt` | First-time sign-up and the profile form. |
| `PantallaPlanes.kt` | Choose "Free plan" or "Try Pro for 7 days". |
| `PantallaInicio.kt` | Greeting, summary and menu. |
| `PantallaFlashcards.kt` | Cards you swipe and flip. |
| `PantallaQuiz.kt` | 5-question quiz, answer options and result screen. |
| `PantallaExamen.kt` | Exam mode (20 questions with a timer). |
| `PantallaProgreso.kt` | Scores, per-cell chart and mistakes to review. |
| `PantallaPerfil.kt` | Student data, plan, streak and achievements. |
| `PantallaPro.kt` | "Go Pro" store and the code field. |
| `PantallaLaboratorio.kt` | Practice Lab Mode. |
| `PantallaFoto.kt` | Upload your own photo (BETA). |
| `PantallaVerificarModelo.kt` | Python–Kotlin parity check on the phone. |
| `PantallaEncuesta.kt` | Pilot test survey. |
| `PantallaCreditos.kt` | Notice, privacy, credits and references. |

### Other important files

| File | Purpose |
|---|---|
| `res/values/strings.xml` and `res/values-en/strings.xml` | All app texts in Spanish and English. |
| `AndroidManifest.xml` | Describes the app: no permissions, no backups, and declares the `FileProvider`. |
| `app/build.gradle.kts` and `gradle/libs.versions.toml` | Build settings and library versions. |
| `app/src/test/` | Unit tests (health rule and parity with Python). |

### How they connect (example: answering a quiz question)

1. `PantallaInicio` calls `alEmpezarQuiz` → `MainActivity.empezarQuiz()` checks the daily limit and asks
   `BancoImagenes.crearQuiz()` for 5 questions.
2. `MainActivity` sets `pantalla = Pantalla.QUIZ` and Compose draws `PantallaQuiz`.
3. When an option is tapped, `PantallaQuiz` saves the answer through `ProgresoDao` (Room).
4. Room reports that the data changed (**Flow**), `MainActivity` recomputes `Estadisticas`, and the home screen and
   "My progress" update by themselves.

---

## 3. Concepts used

### 3.1 Kotlin
Android's official language. It is shorter and safer than Java: for example, it separates variables that can be
`null` (`Perfil?`) from those that cannot, which prevents many crashes. A `data class` holds data in one line, e.g.
`data class ImagenCelula(val ruta: String, val clase: String)`.

### 3.2 Jetpack Compose
A modern way to build screens **with Kotlin code**, without XML files.
- A **`@Composable` function** describes how part of the screen looks, e.g. `PantallaQuiz(...)`.
- **State** is a variable that redraws the screen automatically when it changes. It is created with
  `var elegida by remember { mutableStateOf<String?>(null) }`. `remember` keeps the value between redraws.
- **`LaunchedEffect`** runs code when a screen appears (for example, the exam timer).
- **`stringResource(R.string.x)`** reads a text from `strings.xml` in the phone's language.

### 3.3 Room (database)
Room stores data on the phone using SQLite, but with simple Kotlin code:
- An **entity** (`@Entity`) is a table, e.g. `ResultadoQuiz`.
- The **DAO** (`@Dao`, `ProgresoDao`) holds the queries: `@Insert`, `@Query("SELECT ...")`.
- Queries that return a **`Flow`** notify every change; with `collectAsState()` the screen updates by itself.
- `suspend` functions are called inside a **coroutine** so the screen does not freeze.

### 3.4 Coroutines
They run slow work (saving to the database, running the model) **without freezing the screen**.
`corrutinas.launch { ... }` starts the work and `withContext(Dispatchers.Default) { ... }` runs it on another thread.

### 3.5 TensorFlow Lite (LiteRT)
The mobile version of TensorFlow. As in lab15:
1. `model.tflite` is opened from `assets` as a `MappedByteBuffer` (that is why it is not compressed in the APK:
   `noCompress += "tflite"`).
2. An `Interpreter` is created once.
3. The image becomes a `ByteBuffer` of `float32` numbers with shape **`[1, 224, 224, 3]`** (NHWC: one image,
   224 rows, 224 columns, 3 colors).
4. `interpreter.run(input, output)` fills the output: 5 **logits** (one number per class).

**Preprocessing** (same as Python, `preprocessing.json`): each R, G, B pixel is divided by 255 and normalized with
`(x - mean) / std`. **Postprocessing**: `p = softmax(logits / T)`, with temperature `T = 0.98` calibrated in Python.
If the highest probability is below **0.65**, the app shows **"Manual review"** instead of an answer.

### 3.6 Language resources
Texts are not written in the code: they are in `res/values/strings.xml` (Spanish) and `res/values-en/strings.xml`
(English). Android picks the file that matches the phone's language. **Plurals** (`<plurals>`) handle "1 day" vs
"3 days". The medical content has two JSON files (Spanish and English) and the app picks one the same way.

### 3.7 Hashing the Pro codes
The redeem codes (`HEMO-XXXX-XXXX`) are not stored in the app, so they cannot be read on GitHub. Their **hash** is
stored instead, as is done with passwords:
- A hash is a "fingerprint": the same code always gives the same fingerprint, but the code **cannot** be recovered
  from the fingerprint.
- When someone types a code, the app computes its fingerprint and looks it up in `assets/codigos_pro_hash.txt`.
- It uses **PBKDF2-SHA256** with 100,000 iterations and a fixed "salt", so trying millions of random codes takes too
  long.
- The real codes are only in `docs/codigos_pro.csv`, which git ignores.

Accepted (temporary) limitation: a shared code also works on another phone. In the future the C# backend will
validate codes.

### 3.8 Sharing files and photos without permissions
- **Photo Picker**: opens the gallery without asking for storage permission.
- **Camera** (`TakePicture`): asks the phone's camera app for the photo, so the camera permission is not needed.
- **FileProvider**: gives another app (WhatsApp, email) a temporary link to one of our files (the PDF or the photo)
  without opening the rest of the app.

### 3.9 PdfDocument
A class that ships with Android for creating PDFs: you request a page, draw text on its `Canvas` and save it.

---

## 4. From PyTorch to TensorFlow Lite

**Why:** the model was trained with PyTorch, but in class (lab15) we used TensorFlow Lite on Android. To use what we
already knew, the model was converted to `.tflite`.

**How** (`scripts/convertir_a_tflite.py`):
1. The notebook had already exported the model to **ONNX** (`outputs/model.onnx`), a format shared by many libraries.
2. **onnx2tf** converts ONNX to TensorFlow and then to TFLite. It also changes the data order from **NCHW**
   (PyTorch: channels first) to **NHWC** (TensorFlow: channels last), which is the one used in lab15.
3. PyTorch and TFLite are compared on **50 test images**: same class in **50 out of 50** and a maximum logit
   difference of **0.000039**. In other words, they give the same results.

Google's official PyTorch-to-TFLite tool (`litert-torch`) cannot be installed on Windows, so the conversion goes
through ONNX. It uses a separate environment (`.venv-tflite`) because TensorFlow and the PyTorch version used for
training do not work well together.

**Python–Kotlin parity:** unit tests check that Kotlin computes the normalization and the softmax exactly like Python,
and the **"Check model"** screen (in Credits) compares, on the phone, the model's results with PyTorch's on 10 bank
images.

---

## 5. Why Kotlin and Compose instead of Java and XML?

- **It is what Google recommends today.** Kotlin has been the preferred language for Android since 2019, and Compose
  is the recommended way to build screens.
- **Less code.** With XML, each screen needs a layout file plus Java code to wire it (`findViewById`). With Compose,
  the screen and its logic live together in one Kotlin file.
- **Fewer bugs.** Kotlin forces you to think about `null` values, and Compose redraws the screen when the state
  changes (no need to update every view by hand).
- **It fits Room and coroutines**: a Room `Flow` becomes Compose state in one line.

---

## 6. How to regenerate and build

| What | Command (from the project root) |
|---|---|
| Content and image bank | `.venv\Scripts\python.exe scripts\generar_assets_app.py` |
| Convert the model to TFLite | `.venv-tflite\Scripts\python.exe scripts\convertir_a_tflite.py` |
| Generate Pro codes | `.venv\Scripts\python.exe scripts\generar_codigos_pro.py --cantidad 20` |
| Build the APK | in `android/`: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` then `.\gradlew.bat assembleDebug` |
| Unit tests | in `android/`: `.\gradlew.bat testDebugUnitTest` |

---

## 7. Ten questions the teacher might ask

**1. How do you switch screens without the navigation library?**
With an `enum class Pantalla` and a state variable in `MainActivity`: `var pantalla by remember { mutableStateOf(Pantalla.INICIO) }`. A `when (pantalla)` decides which `@Composable` function is drawn. When the variable changes, Compose draws the new screen. The back button is handled with `BackHandler`.

**2. Where and how is progress stored?**
In a **Room** database on the phone (`hemolearn.db`). Each finished quiz is a row in the `resultados` table, each answer goes to `respuestas` and each mistake to `errores`. Screens read that data with `Flow`, so they update automatically when something new is saved.

**3. How does the app use the AI model?**
`ClasificadorCelulas` opens `model.tflite` from `assets` with LiteRT, turns the 224×224 image into a normalized `ByteBuffer` `[1, 224, 224, 3]`, runs `interpreter.run()` and gets 5 logits. It then applies `softmax(logits / T)` and, if the confidence is below 0.65, shows "Manual review".

**4. How do you know the app gives the same results as Python?**
At three levels: (a) the conversion script compares PyTorch and TFLite on 50 images (50/50 same class, maximum difference 0.000039); (b) Kotlin unit tests compare the normalization and the softmax with values computed in Python; (c) the "Check model" screen compares, on the phone, the model's logits with PyTorch's on 10 images.

**5. Why is there a "manual review", and what does the temperature mean?**
A model can be wrong. The temperature `T` (calibrated on the PBC validation set) adjusts the probabilities so the confidence is realistic. If the highest probability is below 0.65, the app gives no answer and asks for the cell to be checked. Even so, with photos from other laboratories the model can be confidently wrong, which is why "your own photo" is BETA.

**6. How does the Pro code work offline and without being copied from GitHub?**
The app only has the **hash** (PBKDF2) of each code. When a code is typed, the app computes its hash and looks it up in the list. The code cannot be obtained from the hash, and the slow hash makes guessing random codes very slow. Limitation: if someone shares their code, it also works; in the future a server will validate it.

**7. What about data privacy?**
Everything is stored only on the phone: the app has no internet permission, `allowBackup="false"` and the data extraction rules prevent copying it to Google Drive or to another phone. The survey does not store name or email, and the student decides whether to share it.

**8. Why doesn't the app ask for camera or gallery permissions?**
Because it doesn't need them: the gallery opens with the **Photo Picker** and the camera with `TakePicture`, which asks the camera app for the photo. The PDF report and the photo are shared through a **FileProvider**, which gives temporary access to that one file.

**9. How does Lab Mode work?**
It takes 100 cells from the bank according to a practice case (normal, neutrophilia, lymphopenia or random), the AI classifies each one, and the cells of each type are counted. Then it applies the same rule as the notebook: with n ≥ 100, NEU > 75 % → relative neutrophilia and LYM < 20 % → relative lymphopenia. It also shows the expert count for comparison and creates a practice PDF. The rule has 7 unit tests.

**10. How is the app translated to English?**
All texts are in `strings.xml` (Spanish, default) and `values-en/strings.xml` (English), with the same keys. Android picks one according to the phone's language. The medical content has an English version (`docs/contenido_educativo_en.md`, pending teacher review), and the assets script checks that both versions have the same structure.

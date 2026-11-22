// Reporte PDF de práctica del Modo Laboratorio, hecho con PdfDocument (ya viene en Android, sin librerías).
// Se guarda en la caché de la app y se comparte con FileProvider.
package ec.edu.yachaytech.hemolearn.ia

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private const val ANCHO = 595     // hoja A4 en puntos (1/72 de pulgada)
private const val ALTO = 842
private const val MARGEN = 50f

/** Crea el PDF del conteo y devuelve el archivo. */
fun crearReportePdf(context: Context, resultado: ResultadoConteo, contenido: ContenidoEducativo, estudiante: String): File {
    val documento = PdfDocument()
    val pagina = documento.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, 1).create())
    val lienzo = pagina.canvas

    // Estilos de letra
    val titulo = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(91, 42, 134) }
    val subtitulo = Paint().apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
    val normal = Paint().apply { textSize = 11f }
    val gris = Paint().apply { textSize = 9.5f; color = Color.DKGRAY }
    val alerta = Paint().apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = Color.rgb(200, 67, 94) }

    var y = MARGEN + 10
    /** Escribe una línea y baja. */
    fun linea(texto: String, estilo: Paint, salto: Float = 18f) {
        lienzo.drawText(texto, MARGEN, y, estilo)
        y += salto
    }

    linea(context.getString(R.string.pdf_titulo), titulo, 26f)
    linea(context.getString(R.string.pdf_aviso), alerta, 22f)
    val fecha = DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT, Locale.getDefault()).format(Date())
    linea(context.getString(R.string.pdf_estudiante, estudiante), normal)
    linea(context.getString(R.string.pdf_fecha, fecha), normal)
    linea(context.getString(R.string.pdf_caso, context.getString(nombreCaso(resultado.caso))), normal, 26f)

    // Tabla: clase | IA (n y %) | experto (n y %)
    linea(context.getString(R.string.pdf_tabla_titulo, resultado.saludIA.total), subtitulo, 20f)
    val columnas = floatArrayOf(MARGEN, 230f, 390f)
    lienzo.drawText(context.getString(R.string.pdf_col_celula), columnas[0], y, subtitulo)
    lienzo.drawText(context.getString(R.string.pdf_col_ia), columnas[1], y, subtitulo)
    lienzo.drawText(context.getString(R.string.pdf_col_experto), columnas[2], y, subtitulo)
    y += 18f
    for (clase in listOf("neutrophil", "lymphocyte", "monocyte", "eosinophil", "basophil")) {
        lienzo.drawText(contenido.celula(clase).nombre, columnas[0], y, normal)
        lienzo.drawText(celda(resultado.conteoIA, resultado.saludIA, clase), columnas[1], y, normal)
        lienzo.drawText(celda(resultado.conteoExperto, resultado.saludExperto, clase), columnas[2], y, normal)
        y += 18f
    }
    y += 10f
    linea(context.getString(R.string.lab_revision_manual, resultado.aRevisionManual), normal)
    linea(context.getString(R.string.lab_aciertos_ia, resultado.aciertosIA, CELULAS_POR_CONTEO), normal, 26f)

    // Alertas según la IA y según el experto
    linea(context.getString(R.string.pdf_alertas_ia), subtitulo, 18f)
    linea(textoAlertas(context, resultado.saludIA.alertas), alerta, 22f)
    linea(context.getString(R.string.pdf_alertas_experto), subtitulo, 18f)
    linea(textoAlertas(context, resultado.saludExperto.alertas), alerta, 26f)

    // Notas finales (en varias líneas cortas para que quepan en la hoja)
    for (nota in context.getString(R.string.pdf_nota).split("\n")) linea(nota, gris, 14f)

    documento.finishPage(pagina)
    val carpeta = File(context.cacheDir, "reportes").apply { mkdirs() }
    val archivo = File(carpeta, "reporte_laboratorio_hemolearn.pdf")
    archivo.outputStream().use { documento.writeTo(it) }
    documento.close()
    return archivo
}

/** Abre el menú de Android para compartir el PDF (correo, WhatsApp, Drive…). */
fun compartirPdf(context: Context, archivo: File) {
    // FileProvider da un enlace temporal al archivo, sin dar acceso al resto de la app
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.archivos", archivo)
    val intento = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intento, context.getString(R.string.compartir_con)))
}

/** "60 (60 %)" */
private fun celda(conteo: Map<String, Int>, salud: ResultadoSalud, clase: String): String =
    "${conteo[clase] ?: 0} (${"%.0f".format(salud.porcentajes[clase] ?: 0.0)} %)"

/** Texto de las alertas, o "Ninguna". */
fun textoAlertas(context: Context, alertas: List<Alerta>): String =
    if (alertas.isEmpty()) context.getString(R.string.alerta_ninguna)
    else alertas.joinToString(" · ") { context.getString(nombreAlerta(it)) }

fun nombreAlerta(alerta: Alerta): Int = when (alerta) {
    Alerta.CONTEO_INSUFICIENTE -> R.string.alerta_conteo_insuficiente
    Alerta.NEUTROFILIA_RELATIVA -> R.string.alerta_neutrofilia
    Alerta.LINFOPENIA_RELATIVA -> R.string.alerta_linfopenia
}

fun nombreCaso(caso: CasoLaboratorio): Int = when (caso) {
    CasoLaboratorio.NORMAL -> R.string.caso_normal
    CasoLaboratorio.NEUTROFILIA -> R.string.caso_neutrofilia
    CasoLaboratorio.LINFOPENIA -> R.string.caso_linfopenia
    CasoLaboratorio.AL_AZAR -> R.string.caso_azar
}

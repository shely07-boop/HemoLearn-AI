// Subir foto propia (BETA, Pro): elegir de la galería o tomar con la cámara, revisar la calidad
// y clasificar con la IA. No pide ningún permiso:
//  - Galería: Photo Picker (como en el lab15).
//  - Cámara: se le pide la foto a la app de cámara del celular (TakePicture).
package ec.edu.yachaytech.hemolearn.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import ec.edu.yachaytech.hemolearn.R
import ec.edu.yachaytech.hemolearn.datos.ContenidoEducativo
import ec.edu.yachaytech.hemolearn.ia.ClasificadorCelulas
import ec.edu.yachaytech.hemolearn.ia.Prediccion
import ec.edu.yachaytech.hemolearn.ia.ProblemaFoto
import ec.edu.yachaytech.hemolearn.ia.revisarFoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val LADO_MAXIMO = 1024   // las fotos grandes se reducen al leerlas (ahorra memoria)

@Composable
fun PantallaFoto(contenido: ContenidoEducativo, clasificador: ClasificadorCelulas, alVolver: () -> Unit) {
    val context = LocalContext.current
    val corrutinas = rememberCoroutineScope()
    var foto by remember { mutableStateOf<Bitmap?>(null) }
    var problema by remember { mutableStateOf<ProblemaFoto?>(null) }
    var prediccion by remember { mutableStateOf<Prediccion?>(null) }
    var analizando by remember { mutableStateOf(false) }
    var errorAbrir by remember { mutableStateOf(false) }

    /** Lee la foto, revisa su calidad y, si pasa, la clasifica. */
    fun analizar(uri: Uri) {
        analizando = true
        prediccion = null
        problema = null
        errorAbrir = false
        corrutinas.launch {
            val imagen = withContext(Dispatchers.IO) { leerFoto(context, uri) }
            foto = imagen
            if (imagen == null) {
                errorAbrir = true
            } else {
                val pixeles = IntArray(imagen.width * imagen.height)
                imagen.getPixels(pixeles, 0, imagen.width, 0, 0, imagen.width, imagen.height)
                problema = revisarFoto(imagen.width, imagen.height, pixeles)
                if (problema == null) prediccion = withContext(Dispatchers.Default) { clasificador.clasificar(imagen) }
            }
            analizando = false
        }
    }

    // Galería: Photo Picker, no necesita permisos
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) analizar(uri)
    }
    // Cámara: la app de cámara guarda la foto en un archivo nuestro (compartido con FileProvider)
    val archivoCamara = remember { File(File(context.cacheDir, "fotos").apply { mkdirs() }, "foto_camara.jpg") }
    val uriCamara = remember { FileProvider.getUriForFile(context, "${context.packageName}.archivos", archivoCamara) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { guardada ->
        if (guardada) analizar(uriCamara)
    }

    PantallaBase(titulo = stringResource(R.string.foto_titulo), alVolver = alVolver) { margenes ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(margenes)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            // Aviso BETA, siempre visible
            Tarjeta(color = RojoClaro, borde = Color.Transparent) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Iconos.Info, contentDescription = null, tint = RojoSuave)
                        Etiqueta(stringResource(R.string.etiqueta_beta), RojoSuave)
                    }
                    Text(stringResource(R.string.foto_aviso), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF5A1022))
                    Text(stringResource(R.string.foto_consejo), style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !analizando, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(50.dp),
                ) { Text(stringResource(R.string.foto_galeria)) }
                OutlinedButton(
                    onClick = {
                        try {
                            camara.launch(uriCamara)
                        } catch (e: ActivityNotFoundException) {
                            errorAbrir = true   // el celular no tiene app de cámara
                        }
                    },
                    enabled = !analizando, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Icon(Iconos.Camara, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  " + stringResource(R.string.foto_camara))
                }
            }

            foto?.let {
                Image(it.asImageBitmap(), contentDescription = stringResource(R.string.foto_descripcion), contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp)))
            }
            if (analizando) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            if (errorAbrir) Text(stringResource(R.string.foto_error_abrir), color = RojoError)
            problema?.let { Text(stringResource(R.string.foto_rechazada, stringResource(textoProblema(it))), color = RojoError) }
            prediccion?.let { TarjetaPrediccion(it, contenido) }
        }
    }
}

/** Explicación de por qué se rechazó la foto. */
private fun textoProblema(problema: ProblemaFoto): Int = when (problema) {
    ProblemaFoto.MUY_PEQUENA -> R.string.foto_problema_pequena
    ProblemaFoto.MUY_OSCURA -> R.string.foto_problema_oscura
    ProblemaFoto.MUY_CLARA -> R.string.foto_problema_clara
    ProblemaFoto.SIN_CONTRASTE -> R.string.foto_problema_contraste
}

/**
 * Lee una foto reduciéndola si es muy grande (como en el lab15) y la endereza según su EXIF
 * (las fotos de cámara a veces vienen giradas). Devuelve null si no se pudo abrir.
 */
private fun leerFoto(context: Context, uri: Uri): Bitmap? = try {
    // 1) Solo el tamaño, sin cargar los píxeles
    val tamano = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, tamano) }
    var factor = 1
    while (maxOf(tamano.outWidth, tamano.outHeight) / factor > LADO_MAXIMO) factor *= 2

    // 2) La imagen reducida
    val opciones = BitmapFactory.Options().apply { inSampleSize = factor; inPreferredConfig = Bitmap.Config.ARGB_8888 }
    val imagen = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }

    // 3) Girarla si el EXIF lo indica
    val orientacion = context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }
    val grados = when (orientacion) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (imagen != null && grados != 0f) {
        Bitmap.createBitmap(imagen, 0, 0, imagen.width, imagen.height, Matrix().apply { postRotate(grados) }, true)
    } else {
        imagen
    }
} catch (e: Exception) {
    null
}

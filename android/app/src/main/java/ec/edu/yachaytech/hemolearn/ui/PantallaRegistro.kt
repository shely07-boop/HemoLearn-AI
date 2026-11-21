// Registro (la primera vez que se abre la app) y formulario del perfil (también se usa para editarlo).
package ec.edu.yachaytech.hemolearn.ui

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ec.edu.yachaytech.hemolearn.datos.Perfil

@Composable
fun PantallaRegistro(alGuardar: (Perfil) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Logo(Modifier.size(72.dp))
        Text("Bienvenida/o a HemoLearn AI", style = MaterialTheme.typography.headlineSmall, color = Morado)
        Text(
            "Crea tu perfil para guardar tu progreso, tu racha y tus logros. " +
                "Tus datos se guardan solo en este celular.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextoSuave,
        )
        FormularioPerfil(inicial = null, textoBoton = "Continuar", alGuardar = alGuardar)
    }
}

/** Campos del perfil. Nombre y correo son obligatorios; el resto, opcional. */
@Composable
fun FormularioPerfil(inicial: Perfil?, textoBoton: String, alGuardar: (Perfil) -> Unit) {
    var nombre by remember { mutableStateOf(inicial?.nombre ?: "") }
    var correo by remember { mutableStateOf(inicial?.correo ?: "") }
    var carrera by remember { mutableStateOf(inicial?.carrera ?: "") }
    var universidad by remember { mutableStateOf(inicial?.universidad ?: "") }
    var semestre by remember { mutableStateOf(inicial?.semestre ?: "") }
    var intentoGuardar by remember { mutableStateOf(false) }   // para mostrar errores solo al pulsar el botón

    val nombreValido = nombre.isNotBlank()
    val correoValido = Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().imePadding()) {
        Campo("Nombre *", nombre, { nombre = it }, error = intentoGuardar && !nombreValido, mensajeError = "Escribe tu nombre",
            mayusculas = KeyboardCapitalization.Words)
        Campo("Correo *", correo, { correo = it }, error = intentoGuardar && !correoValido, mensajeError = "Escribe un correo válido",
            teclado = KeyboardType.Email)
        Campo("Carrera", carrera, { carrera = it }, mayusculas = KeyboardCapitalization.Sentences)
        Campo("Universidad", universidad, { universidad = it }, mayusculas = KeyboardCapitalization.Words)
        Campo("Semestre", semestre, { semestre = it }, teclado = KeyboardType.Number)
        Text("* Obligatorio", style = MaterialTheme.typography.bodySmall, color = TextoSuave)

        Button(
            onClick = {
                intentoGuardar = true
                if (nombreValido && correoValido) {
                    val base = inicial ?: Perfil(nombre = "", correo = "")
                    alGuardar(
                        base.copy(
                            nombre = nombre.trim(),
                            correo = correo.trim().lowercase(),
                            carrera = carrera.trim(),
                            universidad = universidad.trim(),
                            semestre = semestre.trim(),
                        )
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(textoBoton, style = MaterialTheme.typography.titleMedium) }
    }
}

/** Un campo de texto del formulario. */
@Composable
private fun Campo(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    error: Boolean = false,
    mensajeError: String = "",
    teclado: KeyboardType = KeyboardType.Text,
    mayusculas: KeyboardCapitalization = KeyboardCapitalization.None,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error,
        supportingText = if (error) ({ Text(mensajeError) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = teclado, capitalization = mayusculas),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

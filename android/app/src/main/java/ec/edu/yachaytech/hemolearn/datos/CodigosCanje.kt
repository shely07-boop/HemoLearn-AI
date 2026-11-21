// Códigos de canje del plan Pro (como una tarjeta de regalo), con formato HEMO-XXXX-XXXX.
//
// ¿Cómo se comprueba un código sin internet y sin que la lista quede a la vista en GitHub?
// Igual que se guardan las contraseñas: la app NO tiene los códigos, solo su "hash".
//  - Un hash es una huella: del código sale siempre la misma huella, pero de la huella
//    no se puede sacar el código.
//  - Cuando el estudiante escribe un código, la app calcula su huella y la busca en la lista
//    assets/codigos_pro_hash.txt. Si está, el código es válido.
//  - Usamos PBKDF2 (un hash lento, repetido 100 000 veces) para que probar millones de
//    códigos al azar tome demasiado tiempo.
// Los códigos y sus huellas se crean con scripts/generar_codigos_pro.py. La sal y las
// iteraciones deben ser iguales aquí y en el script.
package ec.edu.yachaytech.hemolearn.datos

import android.content.Context
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object CodigosCanje {
    private const val SAL = "HemoLearnAI-canje-v1"
    private const val ITERACIONES = 100_000

    /** Pone el código en mayúsculas y con guiones: "hemo abcd efgh" → "HEMO-ABCD-EFGH". */
    fun normalizar(texto: String): String {
        val letras = texto.uppercase().filter { it.isLetterOrDigit() }
        return if (letras.length == 12) "${letras.take(4)}-${letras.substring(4, 8)}-${letras.substring(8)}" else letras
    }

    /** Huella (hash) de un código, en hexadecimal. */
    fun huella(codigo: String): String {
        val especificacion = PBEKeySpec(codigo.toCharArray(), SAL.toByteArray(), ITERACIONES, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).encoded
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /** true si el código escrito está en la lista. Tarda un poco: llamarla fuera del hilo principal. */
    fun esValido(context: Context, texto: String): Boolean {
        val codigo = normalizar(texto)
        if (!codigo.startsWith("HEMO-") || codigo.length != 14) return false
        val huellasValidas = context.assets.open("codigos_pro_hash.txt").bufferedReader().useLines { lineas ->
            lineas.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toSet()
        }
        return huella(codigo) in huellasValidas
    }
}

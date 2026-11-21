// Ajustes que se pueden cambiar a mano: precio, enlace del formulario y límites del plan gratis.
// Todo está aquí, en un solo lugar.
package ec.edu.yachaytech.hemolearn

object Config {
    /** Precio del plan Pro, tal como se muestra en la tienda. */
    const val PRECIO_PRO = "1,99 USD"

    /** Los códigos de canje no caducan, así que el Pro es un pago único. */
    const val DETALLE_PRECIO = "pago único"

    /** Enlace del formulario de Google para solicitar el Pro. Cámbialo por el tuyo (https://forms.gle/...). */
    const val ENLACE_FORMULARIO = "PEGAR_ENLACE_FORMULARIO"

    /** Días que dura la prueba gratis del plan Pro. */
    const val DIAS_PRUEBA = 7

    /** Quizzes por día en el plan gratis (el repaso de errores no cuenta). */
    const val QUIZZES_GRATIS_POR_DIA = 3

    const val PREGUNTAS_QUIZ = 5
    const val PREGUNTAS_EXAMEN = 20
    const val MINUTOS_EXAMEN = 10

    /** Flashcards que hay que ver en un día para que ese día cuente en la racha. */
    const val FLASHCARDS_PARA_RACHA = 10
}

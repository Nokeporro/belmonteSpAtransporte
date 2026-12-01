package cl.belmontespa.myapplication.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cl.belmontespa.myapplication.R

// Familia incluida en la app para datos como folios, patentes y montos, con distintos grosores.
val IbmPlexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_mono_bold, FontWeight.Bold),
)

// Pone en IBM Plex Mono solo el folio o la patente que va dentro de un texto; el resto no cambia de letra.
fun String.conMono(fragmento: String?): AnnotatedString = buildAnnotatedString {
    append(this@conMono)
    fragmento?.let { dato ->
        val inicio = this@conMono.indexOf(dato)
        if (inicio >= 0) addStyle(SpanStyle(fontFamily = IbmPlexMono), inicio, inicio + dato.length)
    }
}

// Los textos generales usan los tamaños predeterminados de Material.
val Tipografia = Typography()

// Estilos específicos para datos y etiquetas; sp respeta el tamaño de letra elegido en Android.
object EstilosMono {

    val dato = TextStyle(
        fontFamily = IbmPlexMono,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    )

    val subtitulo = TextStyle(
        fontFamily = IbmPlexMono,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp,
    )

    val etiqueta = TextStyle(
        fontFamily = IbmPlexMono,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp,
    )

    val chip = TextStyle(
        fontFamily = IbmPlexMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp,
    )

    // Versión más legible del estilo de estado para el detalle del conductor.
    val chipGrande = chip.copy(
        fontSize = 13.sp,
    )

    val marca = TextStyle(
        fontFamily = IbmPlexMono,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = 1.5.sp,
    )
}

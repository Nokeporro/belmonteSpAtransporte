// Busca direcciones en Nominatim, el buscador de OpenStreetMap. Es un servicio público con reglas de uso:
// como máximo una consulta por segundo, solo cuando la persona la pide y con un User-Agent que identifique la app.
package cl.belmontespa.myapplication.repository.api

import androidx.annotation.VisibleForTesting
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.Ubicacion
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// Contrato de la búsqueda, para poder sustituirla en las pruebas.
interface BuscadorDeLugares {
    // Es falso en la build demo, donde el formulario ofrece la lista de lugares ficticios.
    val disponible: Boolean

    // Devuelve hasta cinco lugares de Chile; una lista vacía significa que no hubo coincidencias.
    suspend fun buscar(texto: String): Resultado<List<Ubicacion>>
}

private const val LARGO_DIRECCION = 200
// En el Gran Santiago, city suele decir «Santiago» y la comuna verdadera llega en suburb.
private const val CIUDAD_AMBIGUA = "Santiago"
private const val INTERVALO_MILIS = 1_000L
private const val PLAZO_SEGUNDOS = 15L

// Una calle, una localidad o un límite administrativo no se llaman por su nombre como un establecimiento.
private val CATEGORIAS_SIN_ESTABLECIMIENTO = setOf("highway", "place", "boundary")

@Serializable
internal data class LugarNominatim(
    val name: String? = null,
    val category: String? = null,
    val lat: String? = null,
    val lon: String? = null,
    val address: DireccionNominatim = DireccionNominatim(),
)

@Serializable
internal data class DireccionNominatim(
    val road: String? = null,
    @SerialName("house_number") val numero: String? = null,
    val suburb: String? = null,
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val municipality: String? = null,
    val state: String? = null,
)

private fun String?.conTexto(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

// Nominatim entrega las coordenadas como texto; se dejan con seis decimales y se descartan las inválidas.
private fun coordenada(texto: String?, maximo: Double): Double? {
    val valor = texto?.toDoubleOrNull()?.takeIf { it in -maximo..maximo } ?: return null
    return BigDecimal.valueOf(valor).setScale(6, RoundingMode.HALF_UP).toDouble()
}

// La comuna es city o, si falta, town, village o municipality. Si city es «Santiago» y viene suburb, es suburb.
private fun DireccionNominatim.comuna(): String {
    val ciudad = city.conTexto()
    if (ciudad == CIUDAD_AMBIGUA) return suburb.conTexto() ?: ciudad
    return ciudad ?: town.conTexto() ?: village.conTexto() ?: municipality.conTexto() ?: ""
}

// La dirección es el nombre del establecimiento o, si no lo es, calle y número. La comuna puede venir vacía:
// el formulario pide entonces elegirla del catálogo.
internal fun LugarNominatim.aUbicacion(): Ubicacion? {
    val nombre = name.conTexto()
    val establecimiento = nombre?.takeIf { category !in CATEGORIAS_SIN_ESTABLECIMIENTO }
    val calle = address.road.conTexto()?.let { listOfNotNull(it, address.numero.conTexto()).joinToString(" ") }
    val direccion = (establecimiento ?: calle ?: nombre)?.take(LARGO_DIRECCION) ?: return null
    return Ubicacion(
        direccion = direccion,
        comuna = address.comuna(),
        region = address.state.conTexto() ?: "",
        latitud = coordenada(lat, 90.0) ?: return null,
        longitud = coordenada(lon, 180.0) ?: return null,
    )
}

private interface NominatimApi {
    @GET("search?countrycodes=cl&accept-language=es&addressdetails=1&limit=5&format=jsonv2")
    suspend fun buscar(@Query("q") texto: String): List<LugarNominatim>
}

class Nominatim @VisibleForTesting constructor(
    urlBase: String,
    // Reloj en milisegundos que solo avanza, para separar las consultas.
    private val reloj: () -> Long = { System.nanoTime() / 1_000_000 },
) : BuscadorDeLugares {

    // No se agrega registro de peticiones: el texto buscado va en la dirección web y no debe llegar al log.
    private val api: NominatimApi = Retrofit.Builder()
        .baseUrl(urlBase)
        .client(
            OkHttpClient.Builder()
                .callTimeout(PLAZO_SEGUNDOS, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false)
                .addInterceptor { cadena ->
                    cadena.proceed(cadena.request().newBuilder().header("User-Agent", AGENTE).build())
                }
                .build(),
        )
        .addConverterFactory(ApiClient.json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(NominatimApi::class.java)

    private val turno = Mutex()
    private var ultimaConsulta: Long? = null

    override val disponible: Boolean get() = habilitadoPorDefecto

    override suspend fun buscar(texto: String): Resultado<List<Ubicacion>> {
        val consulta = texto.trim()
        if (consulta.isEmpty()) return Resultado.Exito(emptyList())
        return llamar {
            esperarTurno()
            api.buscar(consulta).mapNotNull { it.aUbicacion() }.distinct()
        }
    }

    // Deja pasar al menos un segundo entre el inicio de una consulta y el de la siguiente.
    private suspend fun esperarTurno() = turno.withLock {
        ultimaConsulta?.let { anterior ->
            val falta = INTERVALO_MILIS - (reloj() - anterior)
            if (falta > 0) delay(falta)
        }
        ultimaConsulta = reloj()
    }

    companion object {
        // Identifica la app, como exige la política de uso, sin datos de ninguna persona.
        internal val AGENTE = "BelmonteTraslados/${BuildConfig.VERSION_NAME} (Android)"

        @VisibleForTesting
        var habilitadoPorDefecto: Boolean = !BuildConfig.MODO_LOCAL

        // Una sola instancia para toda la app, así el límite por segundo vale entre pantallas.
        val compartido: Nominatim by lazy { Nominatim(BuildConfig.NOMINATIM_URL) }
    }
}

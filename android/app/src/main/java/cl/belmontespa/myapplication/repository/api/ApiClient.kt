// Construye el cliente que convierte llamadas Kotlin en peticiones HTTP al servidor.
// Retrofit prepara las rutas y OkHttp realiza la conexión.
package cl.belmontespa.myapplication.repository.api

import androidx.annotation.VisibleForTesting
import cl.belmontespa.myapplication.BuildConfig
import cl.belmontespa.myapplication.repository.interceptor.AuthInterceptor
import cl.belmontespa.myapplication.session.SesionStore
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object ApiClient {
    val json = Json {
        // Tolera campos nuevos del servidor y omite los valores null al escribir JSON.
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private var actual: Pair<SesionStore, BelmonteApi>? = null

    // Tiempo máximo para conectar, enviar o esperar la respuesta del servidor.
    private const val PLAZO_MILIS = 15_000L

    @Synchronized
    // Reutiliza el cliente de la misma sesión para no reconstruirlo en cada petición.
    fun de(sesiones: SesionStore): BelmonteApi {
        actual?.takeIf { it.first === sesiones }?.let { return it.second }
        return crear(sesiones, BuildConfig.API_BASE_URL).also { actual = sesiones to it }
    }

    @VisibleForTesting
    @Synchronized
    // Permite sustituir la red por un servidor o cliente controlado durante las pruebas.
    fun reemplazarParaPruebas(sesiones: SesionStore, api: BelmonteApi?) {
        actual = api?.let { sesiones to it }
    }

    @VisibleForTesting
    // Configura plazos de espera, autenticación y conversión de JSON al formato de datos de la app.
    // Las pruebas pasan un plazo corto para provocar un tiempo agotado real sin esperar los 15 segundos.
    fun crear(sesiones: SesionStore, urlBase: String, plazoMilis: Long = PLAZO_MILIS): BelmonteApi {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(plazoMilis, TimeUnit.MILLISECONDS)
            .readTimeout(plazoMilis, TimeUnit.MILLISECONDS)
            .writeTimeout(plazoMilis, TimeUnit.MILLISECONDS)
            // No repite automáticamente una escritura cuyo resultado podría haberse aplicado ya.
            .retryOnConnectionFailure(false)
            .addInterceptor(AuthInterceptor(sesiones))
            .apply {
                // El registro básico ayuda a depurar sin imprimir el cuerpo con datos personales.
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
                }
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(urlBase + "api/v1/")
            .client(cliente)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(BelmonteApi::class.java)
    }
}

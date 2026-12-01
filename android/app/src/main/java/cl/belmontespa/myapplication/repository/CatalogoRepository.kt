// Entrega las opciones válidas para formularios: bancos, medios de pago, recibos y comunas.
package cl.belmontespa.myapplication.repository

import android.app.Application
import cl.belmontespa.myapplication.database.DatosDemo
import cl.belmontespa.myapplication.model.Catalogos
import cl.belmontespa.myapplication.model.ErrorApp
import cl.belmontespa.myapplication.model.MedioPago
import cl.belmontespa.myapplication.model.Region
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.model.TipoRecibo
import cl.belmontespa.myapplication.repository.api.CatalogoRemoto
import java.text.Collator
import java.util.Locale

open class CatalogoRepository(private val local: SoporteLocal) {
    constructor(application: Application) : this(SoporteLocal.de(application))

    private val remoto by lazy { CatalogoRemoto(local) }

    // Obtiene los catálogos remotos, que se piden una vez por sesión, o los ejemplos locales, y los ordena
    // para mostrarlos de forma predecible.
    open suspend fun obtenerCatalogos(): Resultado<Catalogos> {
        if (!local.modoLocal) {
            return CatalogosEnMemoria.obtener(local.sesiones) { remoto.obtenerCatalogos().comoFalloDeCatalogos() }
        }
        val orden = Collator.getInstance(Locale.forLanguageTag("es-CL"))
        return Resultado.Exito(
            Catalogos(
                bancos = DatosDemo.bancos.sortedWith(compareBy(orden) { it.nombre }),
                mediosPago = MedioPago.entries.sortedBy { it.name },
                tiposRecibo = TipoRecibo.entries.sortedBy { it.name },
                regiones = DatosDemo.regiones
                    .map { Region(it.nombre, it.comunas.sortedWith(orden)) }
                    .sortedWith(compareBy(orden) { it.nombre }),
            ),
        )
    }

    // Para quien llena un formulario la causa da igual, salvo que deba volver a entrar o no tenga permiso.
    private fun Resultado<Catalogos>.comoFalloDeCatalogos(): Resultado<Catalogos> {
        val error = (this as? Resultado.Fallo)?.error ?: return this
        val reintentarNoSirve = error == ErrorApp.SesionExpirada || error is ErrorApp.SinPermiso
        return if (reintentarNoSirve) this else Resultado.Fallo(ErrorApp.CatalogosNoDisponibles)
    }
}

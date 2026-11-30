// Envía al servidor las consultas y cambios de conductores, vehículos y habilitaciones.
package cl.belmontespa.myapplication.repository.api

import cl.belmontespa.myapplication.model.Conductor
import cl.belmontespa.myapplication.model.Habilitacion
import cl.belmontespa.myapplication.model.Movil
import cl.belmontespa.myapplication.model.NuevaCuenta
import cl.belmontespa.myapplication.model.NuevoMovil
import cl.belmontespa.myapplication.model.Resultado
import cl.belmontespa.myapplication.repository.SoporteLocal
import cl.belmontespa.myapplication.repository.dto.ActivoRequest
import cl.belmontespa.myapplication.repository.dto.ConductorRequest
import cl.belmontespa.myapplication.repository.dto.HabilitacionRequest
import cl.belmontespa.myapplication.repository.dto.MovilRequest
import cl.belmontespa.myapplication.repository.dto.aModelo
import cl.belmontespa.myapplication.util.Validaciones

internal class FlotaRemoto(private val local: SoporteLocal) {
    private val api get() = ApiClient.de(local.sesiones)

    // Convierte la lista remota a los modelos que usan las pantallas.
    suspend fun listarConductores(): Resultado<List<Conductor>> = llamar { api.conductores().map { it.aModelo() } }

    // Normaliza el correo antes de buscar un conductor.
    suspend fun obtenerConductor(correo: String): Resultado<Conductor> = llamar {
        api.conductor(Validaciones.correo(correo)).aModelo()
    }

    // Quita espacios sobrantes y envía la contraseña inicial definida por el administrador.
    suspend fun registrarConductor(cuenta: NuevaCuenta): Resultado<Conductor> = llamar {
        api.registrarConductor(
            ConductorRequest(
                cuenta.nombre.trim(),
                Validaciones.correo(cuenta.correo),
                Validaciones.telefono(cuenta.telefono)?.takeIf { it.isNotBlank() },
                cuenta.password,
            ),
        ).aModelo()
    }

    // Solo envía una contraseña si se escribió una nueva.
    suspend fun actualizarConductor(correo: String, nombre: String, telefono: String?, password: String?): Resultado<Conductor> = llamar {
        val correoNormalizado = Validaciones.correo(correo)
        api.actualizarConductor(
            correoNormalizado,
            ConductorRequest(
                nombre.trim(),
                correoNormalizado,
                Validaciones.telefono(telefono)?.takeIf { it.isNotBlank() },
                password?.takeIf { it.isNotBlank() },
            ),
        ).aModelo()
    }

    // Pide cambiar la disponibilidad administrativa sin borrar la cuenta.
    suspend fun cambiarActivoConductor(correo: String, activo: Boolean): Resultado<Conductor> = llamar {
        api.cambiarActivoConductor(Validaciones.correo(correo), ActivoRequest(activo)).aModelo()
    }

    // Transforma los vehículos recibidos a modelos de la app.
    suspend fun listarMoviles(): Resultado<List<Movil>> = llamar { api.moviles().map { it.aModelo() } }

    // Consulta un solo vehículo por patente.
    suspend fun obtenerMovil(patente: String): Resultado<Movil> = llamar { api.movil(Validaciones.patente(patente)).aModelo() }

    // Normaliza la patente antes de registrar el vehículo.
    suspend fun registrarMovil(movil: NuevoMovil): Resultado<Movil> = llamar {
        api.registrarMovil(MovilRequest(Validaciones.patente(movil.patente), movil.capacidad, movil.gpsSerial)).aModelo()
    }

    // Pide activar o desactivar el vehículo y devuelve sus datos actualizados.
    suspend fun cambiarActivoMovil(patente: String, activo: Boolean): Resultado<Movil> = llamar {
        api.cambiarActivoMovil(Validaciones.patente(patente), ActivoRequest(activo)).aModelo()
    }

    // Normaliza los filtros opcionales antes de consultar las parejas autorizadas.
    suspend fun listarHabilitaciones(patente: String?, correo: String?): Resultado<List<Habilitacion>> = llamar {
        api.habilitaciones(patente?.let(Validaciones::patente), correo?.let(Validaciones::correo)).map { it.aModelo() }
    }

    // Envía la pareja conductor/vehículo con sus identificadores normalizados.
    suspend fun habilitar(patente: String, correoConductor: String): Resultado<Habilitacion> = llamar {
        api.habilitar(HabilitacionRequest(Validaciones.patente(patente), Validaciones.correo(correoConductor))).aModelo()
    }
}

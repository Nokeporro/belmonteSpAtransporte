// Enseña a la conversión JSON cómo escribir y leer fechas locales sin zona horaria.
package cl.belmontespa.myapplication.repository.dto

import cl.belmontespa.myapplication.util.FechaIso
import java.time.LocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object SerializadorFecha : KSerializer<LocalDateTime> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("LocalDateTime", PrimitiveKind.STRING)

    // Escribe la fecha con el mismo formato que esperan el servidor y la base local.
    override fun serialize(encoder: Encoder, value: LocalDateTime) = encoder.encodeString(FechaIso.texto(value))

    // Lee el texto recibido y acepta las fracciones de segundo que admite LocalDateTime.
    override fun deserialize(decoder: Decoder): LocalDateTime = FechaIso.leer(decoder.decodeString())
}

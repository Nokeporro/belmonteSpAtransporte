// Adapta el contenido recibido a la notificación visible de Android.
package cl.belmontespa.myapplication.notificaciones

import android.content.Context
import cl.belmontespa.myapplication.R

object PresentadorDeAvisos {
    // Si falta título usa el nombre de la app y deja que AvisosAndroid compruebe permisos y datos.
    fun presentar(contexto: Context, aviso: AvisoPush) {
        AvisosAndroid.mostrar(contexto, aviso,
            aviso.titulo ?: contexto.getString(R.string.app_name), aviso.mensaje.orEmpty())
    }
}

package com.example.chama.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

/** Telefone: formatação e atalhos de ligação e WhatsApp (números brasileiros, DDD + número). */
object ContatoUtils {

    fun digitos(telefone: String?): String = telefone?.filter { it.isDigit() }.orEmpty()

    /** "11912345678" → "(11) 91234-5678"; sem 10/11 dígitos devolve o texto original (ou null se vazio). */
    fun formatar(telefone: String?): String? {
        val d = digitos(telefone)
        return when (d.length) {
            11 -> "(${d.substring(0, 2)}) ${d.substring(2, 7)}-${d.substring(7)}"
            10 -> "(${d.substring(0, 2)}) ${d.substring(2, 6)}-${d.substring(6)}"
            else -> telefone?.ifBlank { null }
        }
    }

    /** Link wa.me com DDI 55 e, opcionalmente, a mensagem já preenchida. */
    fun linkWhatsApp(telefone: String, mensagem: String? = null): String {
        val base = "https://wa.me/55${digitos(telefone)}"
        if (mensagem.isNullOrBlank()) return base
        return "$base?text=" + URLEncoder.encode(mensagem, "UTF-8").replace("+", "%20")
    }

    fun ligar(context: Context, telefone: String) {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${digitos(telefone)}")))
    }

    fun abrirWhatsApp(context: Context, telefone: String, mensagem: String? = null) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkWhatsApp(telefone, mensagem))))
    }
}

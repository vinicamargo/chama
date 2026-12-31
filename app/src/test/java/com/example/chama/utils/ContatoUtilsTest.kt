package com.example.chama.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContatoUtilsTest {

    @Test
    fun formatar_celularEFixo() {
        assertEquals("(11) 91234-5678", ContatoUtils.formatar("11912345678"))
        assertEquals("(11) 4444-5555", ContatoUtils.formatar("(11) 4444-5555"))
        assertEquals("123", ContatoUtils.formatar("123"))
        assertNull(ContatoUtils.formatar(" "))
        assertNull(ContatoUtils.formatar(null))
    }

    @Test
    fun linkWhatsApp_semMensagem() {
        assertEquals("https://wa.me/5511912345678", ContatoUtils.linkWhatsApp("(11) 91234-5678"))
    }

    @Test
    fun linkWhatsApp_comMensagemCodificada() {
        val link = ContatoUtils.linkWhatsApp("11912345678", "Olá, Ana!\nBloco 3: nº 21 e 22")

        assertEquals(
            "https://wa.me/5511912345678?text=Ol%C3%A1%2C%20Ana%21%0ABloco%203%3A%20n%C2%BA%2021%20e%2022",
            link
        )
    }
}

package com.example.chama.telas

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ViewRootForTest
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowViewRootImpl
import org.robolectric.util.ReflectionHelpers

/**
 * Janela do Robolectric que termina o layout do Compose, como o desenho faz no aparelho.
 *
 * O Robolectric não desenha as telas. Com um campo de texto dentro de um diálogo, a cada passada
 * sobra um layout pendente, e a biblioteca de teste do Compose pede outra passada sem nunca parar.
 * Aqui o layout é concluído no momento em que ela pede. Não é defeito do app: acontece com qualquer
 * `OutlinedTextField` num `AlertDialog` (Compose 1.13.1 com Robolectric 4.19).
 */
@Implements(className = "android.view.ViewRootImpl", isInAndroidSdk = false)
class SombraJanela : ShadowViewRootImpl() {

    @RealObject
    private lateinit var janela: Any

    @Implementation
    fun scheduleTraversals() {
        Shadow.directlyOn<Any>(janela, "android.view.ViewRootImpl", "scheduleTraversals")
        // Só quando quem pede é a espera do teste: no meio de um layout do próprio app não é seguro
        val pedidoPelaEspera = Throwable().stackTrace.any { it.className == ESPERA_DO_COMPOSE && it.methodName == "requestLayoutIfNeeded" }
        if (pedidoPelaEspera) concluirLayout(ReflectionHelpers.getField<View?>(janela, "mView"))
    }

    private fun concluirLayout(view: View?) {
        if (view is ViewRootForTest && view.hasPendingMeasureOrLayout) view.measureAndLayoutForTest()
        if (view is ViewGroup) (0 until view.childCount).forEach { concluirLayout(view.getChildAt(it)) }
    }

    private companion object {
        const val ESPERA_DO_COMPOSE = "androidx.compose.ui.test.RobolectricIdlingStrategy"
    }
}

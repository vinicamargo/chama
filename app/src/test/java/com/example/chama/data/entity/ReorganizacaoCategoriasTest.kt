package com.example.chama.data.entity

import com.example.chama.data.entity.TipoMovimentacao.ENTRADA
import com.example.chama.data.entity.TipoMovimentacao.SAIDA
import org.junit.Assert.assertEquals
import org.junit.Test

class ReorganizacaoCategoriasTest {

    private fun antiga(id: Long, nome: String, tipo: TipoMovimentacao? = null, caixa: Long? = null, ativa: Boolean = true) =
        CategoriaAntiga(id, nome, tipo, caixa, ativa)

    @Test
    fun cadaCaixaETipoUsadoViraUmaCategoria_oPrimeiroMantemOId() {
        val r = reorganizarCategoriasPorCaixa(
            antigas = listOf(antiga(1, "Reembolso"), antiga(2, "Doces", ativa = false)),
            usos = listOf(
                UsoCategoria(10, 1, SAIDA, 5),
                UsoCategoria(11, 1, ENTRADA, 5),
                UsoCategoria(12, 1, SAIDA, 5),
                UsoCategoria(13, 1, SAIDA, 6),
                UsoCategoria(14, 2, ENTRADA, 6)
            )
        )

        assertEquals(
            listOf(
                CategoriaFinanceira(1, "Reembolso", SAIDA, 5),
                CategoriaFinanceira(3, "Reembolso", ENTRADA, 5),
                CategoriaFinanceira(4, "Reembolso", SAIDA, 6),
                CategoriaFinanceira(2, "Doces", ENTRADA, 6, ativa = false)
            ),
            r.categorias
        )
        // Só os lançamentos que mudaram
        assertEquals(mapOf(11L to 3L, 13L to 4L), r.categoriaDoLancamento)
    }

    @Test
    fun semUso_valeASugestao_ouACategoriaSome() {
        val r = reorganizarCategoriasPorCaixa(
            antigas = listOf(antiga(1, "Ônibus", SAIDA, 7), antiga(2, "Só tipo", ENTRADA), antiga(3, "Só caixa", caixa = 7)),
            usos = emptyList()
        )

        assertEquals(listOf(CategoriaFinanceira(1, "Ônibus", SAIDA, 7)), r.categorias)
    }

    @Test
    fun lancamentoSemCaixa_perdeACategoria() {
        val r = reorganizarCategoriasPorCaixa(
            antigas = listOf(antiga(1, "Doces", ENTRADA, 5)),
            usos = listOf(UsoCategoria(10, 1, ENTRADA, null))
        )

        // Sem uso com caixa, vale a sugestão; o lançamento sem caixa fica sem categoria
        assertEquals(listOf(CategoriaFinanceira(1, "Doces", ENTRADA, 5)), r.categorias)
        assertEquals(mapOf(10L to null), r.categoriaDoLancamento)
    }
}

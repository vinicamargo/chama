package com.example.chama.ui.components.financeiro

import com.example.chama.data.entity.CategoriaFinanceira
import com.example.chama.data.entity.Movimentacao
import com.example.chama.data.entity.TipoMovimentacao
import java.time.LocalDate

/** Estado do formulário de lançamento: texto livre do jeito que foi digitado. */
data class FormularioLancamento(
    val movimentacaoId: Long = 0,
    val data: LocalDate,
    val tipo: TipoMovimentacao = TipoMovimentacao.ENTRADA,
    val valorTexto: String = "",
    val contaId: Long? = null,
    val caixaId: Long? = null,
    val categoriaId: Long? = null,
    val descricao: String = "",
    val observacao: String = ""
) {
    val valorCentavos: Long? get() = lerValorEmCentavos(valorTexto)

    /** Primeiro problema que impede salvar; nulo quando está tudo certo. */
    fun erro(hoje: LocalDate): String? = when {
        valorTexto.isBlank() -> "Informe o valor"
        valorCentavos == null -> "Valor inválido"
        contaId == null -> "Escolha a conta"
        caixaId == null -> "Escolha o caixa"
        data.isAfter(hoje) -> "A data não pode ser no futuro"
        else -> null
    }

    /** Origem/destino é do caixa e do tipo: trocar um deles limpa a escolha. */
    fun comCaixa(novoCaixaId: Long?): FormularioLancamento =
        if (novoCaixaId == caixaId) this else copy(caixaId = novoCaixaId, categoriaId = null)

    fun comTipo(novoTipo: TipoMovimentacao): FormularioLancamento =
        if (novoTipo == tipo) this else copy(tipo = novoTipo, categoriaId = null)

    /** Origens (entradas) ou destinos (saídas) ativos do caixa escolhido, mais a que o lançamento já usa. */
    fun opcoesDeCategoria(categorias: List<CategoriaFinanceira>): List<CategoriaFinanceira> =
        categorias.filter { it.caixaId == caixaId && it.tipo == tipo && (it.ativa || it.categoriaId == categoriaId) }

    /** Movimentação pronta para salvar, ou nula se houver [erro]. Mantém cancelamento e transferência da original. */
    fun paraMovimentacao(hoje: LocalDate, original: Movimentacao? = null): Movimentacao? {
        if (erro(hoje) != null) return null
        val base = original ?: Movimentacao(data = "", tipo = tipo, valorCentavos = 0, contaId = 0)
        return base.copy(
            movimentacaoId = movimentacaoId,
            data = data.toString(),
            tipo = tipo,
            valorCentavos = valorCentavos!!,
            contaId = contaId!!,
            caixaId = caixaId,
            categoriaId = categoriaId,
            descricao = descricao.trim().ifEmpty { null },
            observacao = observacao.trim().ifEmpty { null }
        )
    }

    companion object {
        /** Formulário de um lançamento existente, para editar. */
        fun de(m: Movimentacao): FormularioLancamento = FormularioLancamento(
            movimentacaoId = m.movimentacaoId,
            data = LocalDate.parse(m.data),
            tipo = m.tipo,
            valorTexto = formatarReais(m.valorCentavos).removePrefix("R$ "),
            contaId = m.contaId,
            caixaId = m.caixaId,
            categoriaId = m.categoriaId,
            descricao = m.descricao.orEmpty(),
            observacao = m.observacao.orEmpty()
        )
    }
}

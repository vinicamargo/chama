package com.example.chama.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TipoMovimentacao(val rotulo: String) {
    ENTRADA("Entrada"),
    SAIDA("Saída")
}

/** Onde o dinheiro está: conta bancária ou espécie. */
@Entity(tableName = "contas_financeiras")
data class ContaFinanceira(
    @PrimaryKey(autoGenerate = true)
    val contaId: Long = 0,
    val nome: String,
    val ativa: Boolean = true
)

/**
 * Para que o dinheiro serve (ex: retiro, viagem, espórtula). O mesmo real está numa conta e num caixa.
 * Caixa encerrado sai das listas de lançamento, mas continua no histórico.
 */
@Entity(tableName = "caixas")
data class Caixa(
    @PrimaryKey(autoGenerate = true)
    val caixaId: Long = 0,
    val nome: String,
    /** Valor a alcançar, em centavos; nulo quando o caixa não tem meta. */
    val metaCentavos: Long? = null,
    val encerrado: Boolean = false
)

/**
 * Origem (de entradas) ou destino (de saídas) do dinheiro dentro de um caixa, ex: "Venda doces" na
 * Aparecida, "Ônibus" no retiro. Cada caixa tem as suas; inativa some do formulário, mas fica no histórico.
 */
@Entity(
    tableName = "categorias_financeiras",
    foreignKeys = [
        ForeignKey(
            entity = Caixa::class,
            parentColumns = ["caixaId"],
            childColumns = ["caixaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("caixaId")]
)
data class CategoriaFinanceira(
    @PrimaryKey(autoGenerate = true)
    val categoriaId: Long = 0,
    val nome: String,
    /** ENTRADA: é uma origem; SAIDA: é um destino. */
    val tipo: TipoMovimentacao,
    val caixaId: Long,
    val ativa: Boolean = true
)

/**
 * Entrada ou saída de dinheiro. Nunca é apagada: um lançamento errado é cancelado,
 * com motivo, e continua no histórico para a prestação de contas.
 *
 * Uma transferência (ex: depósito da espécie no banco) são duas movimentações com o mesmo
 * [transferenciaId]: a saída de um lado e a entrada do outro. Elas mexem nos saldos,
 * mas não contam como receita nem despesa.
 */
@Entity(
    tableName = "movimentacoes",
    foreignKeys = [
        ForeignKey(
            entity = ContaFinanceira::class,
            parentColumns = ["contaId"],
            childColumns = ["contaId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = Caixa::class,
            parentColumns = ["caixaId"],
            childColumns = ["caixaId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CategoriaFinanceira::class,
            parentColumns = ["categoriaId"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = Inscricao::class,
            parentColumns = ["inscricaoId"],
            childColumns = ["inscricaoId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("contaId"), Index("caixaId"), Index("categoriaId"), Index("data"), Index("inscricaoId")]
)
data class Movimentacao(
    @PrimaryKey(autoGenerate = true)
    val movimentacaoId: Long = 0,
    /** Data do lançamento, ISO (yyyy-MM-dd). */
    val data: String,
    val tipo: TipoMovimentacao,
    /** Sempre positivo; o [tipo] diz se soma ou subtrai. */
    val valorCentavos: Long,
    val contaId: Long,
    val caixaId: Long? = null,
    val categoriaId: Long? = null,
    val descricao: String? = null,
    /** Forma de pagamento e outras notas (ex: Pix). */
    val observacao: String? = null,
    val transferenciaId: String? = null,
    /** Data e hora do cancelamento, ISO; nulo enquanto o lançamento vale. */
    val canceladaEm: String? = null,
    val motivoCancelamento: String? = null,
    /** Data e hora da última alteração, ISO. Diz o que ainda não foi enviado à planilha. */
    val atualizadaEm: String = "",
    /** Inscrição em evento que este lançamento paga (ou devolve). */
    val inscricaoId: Long? = null
) {
    val cancelada: Boolean get() = canceladaEm != null
}

/** Contas criadas com o banco; dá para renomear depois. */
val CONTAS_INICIAIS = listOf("Nubank", "Espécie")

/** Categorias que a migração 15 → 16 criava (antes de pertencerem a um caixa). Banco novo não tem mais. */
val CATEGORIAS_INICIAIS: List<Pair<String, TipoMovimentacao?>> = listOf(
    "Inscrição retiro" to TipoMovimentacao.ENTRADA,
    "Reembolso" to null,
    "Compras supermercado" to TipoMovimentacao.SAIDA,
    "Compras padaria" to TipoMovimentacao.SAIDA,
    "Compras açougue" to TipoMovimentacao.SAIDA,
    "Sinal ônibus" to TipoMovimentacao.SAIDA,
    "Ônibus" to TipoMovimentacao.SAIDA,
    "Doação" to TipoMovimentacao.ENTRADA,
    "Rendimento" to TipoMovimentacao.ENTRADA,
    "Rendimento (parcial)" to TipoMovimentacao.ENTRADA,
    "Venda rifas" to TipoMovimentacao.ENTRADA,
    "Venda doces" to TipoMovimentacao.ENTRADA,
    "Espórtula" to null
)

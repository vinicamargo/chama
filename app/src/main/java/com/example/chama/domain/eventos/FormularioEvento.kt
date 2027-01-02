package com.example.chama.domain.eventos

import com.example.chama.data.entity.Evento
import com.example.chama.data.entity.TipoEvento
import com.example.chama.domain.financeiro.formatarReais
import com.example.chama.domain.financeiro.lerValorEmCentavos
import com.example.chama.utils.lerData
import java.time.LocalDate

private const val ONIBUS_ROMARIA = "2"
private const val LUGARES_ROMARIA = "48"
private const val MAXIMO_ONIBUS = 20

/** O que está digitado no formulário de evento, com a validação e a conversão para [Evento]. */
data class FormularioEvento(
    val nome: String = "",
    val tipo: TipoEvento = TipoEvento.RETIRO,
    val dataInicio: LocalDate,
    /** Nulo quando o evento é de um dia só. */
    val dataFim: LocalDate? = null,
    val local: String = "",
    /** Vazio quando não há cobrança. */
    val valorTexto: String = "",
    val onibusTexto: String = "",
    val lugaresTexto: String = ""
) {
    /** Retiro não tem ônibus: os campos somem e o evento é gravado sem ônibus. */
    val temOnibus: Boolean get() = tipo != TipoEvento.RETIRO
    private val quantidadeOnibus: Int? get() = when {
        !temOnibus || onibusTexto.isBlank() -> 0
        else -> onibusTexto.trim().toIntOrNull()
    }
    private val lugares: Int? get() = lugaresTexto.trim().toIntOrNull()

    /** Troca o tipo, sugerindo os ônibus da romaria (e tirando a sugestão ao sair dela). */
    fun comTipo(novo: TipoEvento): FormularioEvento = when {
        novo == TipoEvento.ROMARIA && onibusTexto.isBlank() && lugaresTexto.isBlank() ->
            copy(tipo = novo, onibusTexto = ONIBUS_ROMARIA, lugaresTexto = LUGARES_ROMARIA)
        tipo == TipoEvento.ROMARIA && novo != TipoEvento.ROMARIA &&
            onibusTexto == ONIBUS_ROMARIA && lugaresTexto == LUGARES_ROMARIA ->
            copy(tipo = novo, onibusTexto = "", lugaresTexto = "")
        else -> copy(tipo = novo)
    }

    /** Primeira pendência do formulário; nulo quando pode salvar. */
    fun erro(): String? {
        val onibus = quantidadeOnibus
        return when {
            nome.isBlank() -> "Informe o nome do evento"
            dataFim != null && dataFim < dataInicio -> "A data final não pode ser antes do início"
            valorTexto.isNotBlank() && lerValorEmCentavos(valorTexto) == null ->
                "Valor inválido. Deixe vazio se não houver cobrança"
            onibus == null || onibus !in 0..MAXIMO_ONIBUS -> "Quantidade de ônibus inválida"
            onibus > 0 && (lugares ?: 0) <= 0 -> "Informe os lugares por ônibus"
            else -> null
        }
    }

    /** Evento pronto para gravar, mantendo o que o formulário não mostra; nulo se houver [erro]. */
    fun paraEvento(original: Evento?): Evento? {
        if (erro() != null) return null
        val onibus = quantidadeOnibus ?: 0
        val base = original ?: Evento(nome = "", tipo = tipo, dataInicio = "")
        return base.copy(
            nome = nome.trim(),
            tipo = tipo,
            dataInicio = dataInicio.toString(),
            dataFim = dataFim?.takeIf { it != dataInicio }?.toString(),
            local = local.trim().ifBlank { null },
            valorCentavos = lerValorEmCentavos(valorTexto),
            quantidadeOnibus = onibus,
            lugaresPorOnibus = lugares.takeIf { onibus > 0 }
        )
    }

    companion object {
        fun de(evento: Evento, hoje: LocalDate) = FormularioEvento(
            nome = evento.nome,
            tipo = evento.tipo,
            dataInicio = lerData(evento.dataInicio) ?: hoje,
            dataFim = evento.dataFim?.let(::lerData),
            local = evento.local.orEmpty(),
            valorTexto = evento.valorCentavos?.let { formatarReais(it).removePrefix("R$ ") }.orEmpty(),
            onibusTexto = evento.quantidadeOnibus.takeIf { it > 0 }?.toString().orEmpty(),
            lugaresTexto = evento.lugaresPorOnibus?.toString().orEmpty()
        )
    }
}

package com.example.chama.domain.painel

import com.example.chama.data.entity.Crismando
import java.time.LocalDate

data class CrismandoFaltasInfo(
    val crismando: Crismando,
    val totalFaltas: Int,
    val totalPresentes: Int,
    val porcentagemPresenca: Float
)

data class CrismandoComIdade(
    val crismando: Crismando,
    val idadeExata: Int
)

data class PontoFrequencia(
    val dataIso: String,
    val dataFormatada: String,
    val porcentagem: Float,
    val quantidadePresentes: Int
)

data class AniversarianteInfo(
    val crismando: Crismando,
    val dataAniversario: LocalDate,
    val diasRestantes: Long,
    val idadeQueVaiFazer: Int
)

sealed class TipoSacramentoGrafico(val titulo: String) {
    object Batismo : TipoSacramentoGrafico("Batismo")
    object Certidao : TipoSacramentoGrafico("Certidão")
    object Comunhao : TipoSacramentoGrafico("1ª Comunhão")
}

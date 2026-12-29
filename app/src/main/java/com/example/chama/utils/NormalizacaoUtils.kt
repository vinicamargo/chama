package com.example.chama.utils

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object NormalizacaoUtils {

    fun normalizarNome(nomeBruto: String?): String {
        if (nomeBruto.isNullOrBlank()) return ""
        val preposicoes = setOf("de", "da", "do", "das", "dos", "e")

        return nomeBruto
            .trim()
            .replace("\\s+".toRegex(), " ")
            .split(" ")
            .joinToString(" ") { palavra ->
                val palavraMinuscula = palavra.lowercase(Locale.ROOT)
                if (preposicoes.contains(palavraMinuscula)) {
                    palavraMinuscula
                } else {
                    palavraMinuscula.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
                    }
                }
            }
    }

    fun normalizarTelefone(telefoneBruto: String?): String? {
        if (telefoneBruto.isNullOrBlank()) return null

        var digitos = telefoneBruto.filter { it.isDigit() }

        if (digitos.startsWith("55") && digitos.length in 12..13) {
            digitos = digitos.substring(2)
        }

        return if (digitos.length in 10..11) digitos else null
    }

    fun normalizarDataNascimento(dataBruta: String?): String? {
        if (dataBruta.isNullOrBlank()) return null

        // Remove partes de horário se houver timestamp (ex: "15/03/2011 14:30:00")
        val apenasData = dataBruta.trim().split(" ")[0]

        val formatos = listOf(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("d/M/yyyy")
        )

        for (formatter in formatos) {
            val resultado = runCatching {
                LocalDate.parse(apenasData, formatter).toString()
            }.getOrNull()

            if (resultado != null) return resultado
        }

        return null
    }

    fun normalizarPresenca(valorBruto: String?): Boolean {
        if (valorBruto.isNullOrBlank()) return false
        val valor = valorBruto.trim().uppercase()
        return valor in setOf("O", "P", "1", "TRUE", "SIM", "X", "PRESENTE")
    }

    fun abreviarNomeMeio(nomeCompleto: String?): String {
        if (nomeCompleto.isNullOrBlank()) return ""

        val preposicoes = setOf("de", "da", "do", "das", "dos", "e")
        // Divide os nomes ignorando espaços duplicados
        val partes = nomeCompleto.trim().split("\\s+".toRegex())

        if (partes.size <= 2) return nomeCompleto.trim()

        val primeiroNome = partes.first()
        val ultimoNome = partes.last()
        val nomesDoMeio = partes.subList(1, partes.size - 1)

        val nomesMeioAbreviados = nomesDoMeio.mapNotNull { parte ->
            val limpo = parte.lowercase()
            if (preposicoes.contains(limpo)) {
                null
            } else {
                "${parte.first().uppercase()}."
            }
        }

        return (listOf(primeiroNome) + nomesMeioAbreviados + listOf(ultimoNome)).joinToString(" ")
    }
}
package com.example.chama.utils

import java.time.LocalDate
import java.time.format.DateTimeFormatter

// As datas são guardadas em ISO (yyyy-MM-dd); aqui ficam os formatos mostrados e digitados.

private val DIA_MES = DateTimeFormatter.ofPattern("dd/MM")
private val DIA_MES_ANO = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** "08062026": só os dígitos, como nos campos com máscara. */
val FORMATO_DIGITOS_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("ddMMyyyy")

/** "08/06/26": cabeçalho das planilhas de presença. */
val FORMATO_DATA_PLANILHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")

/** Data ISO; null se for inválida. */
fun lerData(iso: String): LocalDate? = runCatching { LocalDate.parse(iso) }.getOrNull()

/** "08/06" */
fun LocalDate.diaMes(): String = format(DIA_MES)

/** "08/06/2026" */
fun LocalDate.diaMesAno(): String = format(DIA_MES_ANO)

/** "2026-06-08" → "08/06"; data inválida volta como veio. */
fun diaMes(iso: String): String = lerData(iso)?.diaMes() ?: iso

/** "2026-06-08" → "08/06/2026"; data inválida volta como veio. */
fun diaMesAno(iso: String): String = lerData(iso)?.diaMesAno() ?: iso

package com.example.chama.data.backup

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Texto do arquivo escolhido, mostrado na confirmação antes de substituir os dados. */
object ResumoBackup {

    const val FORMATO_ANTIGO = "Backup em formato antigo (planilha)."

    /** Ex: "Backup gerado em 31/12/2026 às 10:00, com 30 crismandos, 5 colaboradores e 120 presenças." */
    fun doManifest(manifest: BackupNormalizado.Manifest): String {
        val data = runCatching {
            LocalDateTime.parse(manifest.geradoEm).format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm"))
        }.getOrNull()

        fun contagem(arquivo: String, singular: String, plural: String): String? =
            manifest.contagens[arquivo]?.let { "$it ${if (it == 1) singular else plural}" }

        val itens = listOfNotNull(
            contagem(BackupNormalizado.CRISMANDOS, "crismando", "crismandos"),
            contagem(BackupNormalizado.COLABORADORES, "colaborador", "colaboradores"),
            contagem(BackupNormalizado.PRESENCAS, "presença", "presenças")
        )
        val conteudo = when (itens.size) {
            0 -> ""
            1 -> itens.single()
            else -> itens.dropLast(1).joinToString(", ") + " e " + itens.last()
        }

        return buildString {
            append("Backup")
            if (data != null) append(" gerado em $data")
            if (conteudo.isNotEmpty()) append(if (data != null) ", com " else " com ").append(conteudo)
            append(".")
        }
    }
}

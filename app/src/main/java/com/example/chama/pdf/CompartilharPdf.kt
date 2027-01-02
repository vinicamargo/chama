package com.example.chama.pdf

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Abre a janela de compartilhamento do Android com o PDF já gerado. */
fun compartilharPdf(context: Context, titulo: String, arquivo: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", arquivo)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, titulo))
}

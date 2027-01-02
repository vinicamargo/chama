package com.example.chama.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import com.example.chama.domain.rifas.AcertoRifas
import com.example.chama.domain.rifas.LinhaAcertoBloco
import com.example.chama.utils.ContatoUtils
import com.example.chama.utils.DateProvider
import com.example.chama.utils.NormalizacaoUtils
import com.example.chama.utils.diaMesAno
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Planilha de devolução dos blocos de rifa para imprimir: os blocos que estão com alguém,
 * em duas colunas por folha, cada um com uma caixa para marcar à caneta quando voltar.
 */
object PdfAcertoRifasGenerator {

    private const val PAGE_WIDTH = 842 // A4 paisagem
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 24f
    private const val ESPACO_ENTRE_COLUNAS = 24f

    private const val ROW_HEIGHT = 20f
    private const val HEADER_HEIGHT = 18f

    private const val COL_BLOCO = 34f
    private const val COL_CELULAR = 82f
    private const val COL_RIFAS = 52f
    private const val COL_DEVOLVIDO = 47f

    private val BORDO = "#5B0000".toColorInt()
    private val BORDO_ESCURO = "#4A0000".toColorInt()
    private val ZEBRA = "#EFEFEF".toColorInt()
    private val BORDA = "#697276".toColorInt()

    private val LARGURA_METADE = (PAGE_WIDTH - (2 * MARGIN) - ESPACO_ENTRE_COLUNAS) / 2f

    /** Vendedor ocupa o que sobra da metade da folha. */
    private val COL_VENDEDOR = LARGURA_METADE - (COL_BLOCO + COL_CELULAR + COL_RIFAS + COL_DEVOLVIDO)

    fun gerarPdf(
        context: Context,
        acerto: AcertoRifas,
        dataGeracao: LocalDate = DateProvider.dataDeHoje,
    ): File {
        val pdf = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = true; isLinearText = true }

        val topoTabela = MARGIN + 52f
        val linhasPorColuna = ((PAGE_HEIGHT - topoTabela - HEADER_HEIGHT - MARGIN) / ROW_HEIGHT).toInt()
        val paginas = acerto.linhasADevolver.chunked(linhasPorColuna * 2).ifEmpty { listOf(emptyList()) }

        paginas.forEachIndexed { indice, blocosDaPagina ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, indice + 1).create())
            val canvas = page.canvas

            desenharCabecalho(canvas, paint, textPaint, acerto, dataGeracao, indice + 1, paginas.size)

            // Preenche a coluna da esquerda de cima a baixo e depois a da direita
            blocosDaPagina.chunked(linhasPorColuna).forEachIndexed { coluna, linhas ->
                val xInicial = MARGIN + coluna * (LARGURA_METADE + ESPACO_ENTRE_COLUNAS)
                desenharTabela(canvas, paint, textPaint, linhas, xInicial, topoTabela)
            }

            pdf.finishPage(page)
        }

        val arquivo = File(context.cacheDir, "acerto_rifas_$dataGeracao.pdf")
        FileOutputStream(arquivo).use { pdf.writeTo(it) }
        pdf.close()
        return arquivo
    }

    private fun desenharCabecalho(
        canvas: Canvas, paint: Paint, textPaint: Paint,
        acerto: AcertoRifas, data: LocalDate, pagina: Int, totalPaginas: Int,
    ) {
        val topo = MARGIN
        textPaint.apply { color = BORDO; textSize = 13.5f; isFakeBoldText = true; textAlign = Paint.Align.LEFT }
        canvas.drawText("CHAMA • DEVOLUÇÃO DE BLOCOS DE RIFA", MARGIN, topo + 11f, textPaint)

        textPaint.apply { color = Color.DKGRAY; textSize = 8.5f; isFakeBoldText = false }
        val devolvidos = acerto.blocosComVendedor - acerto.linhasADevolver.size
        canvas.drawText(
            "${acerto.linhasADevolver.size} blocos a devolver  •  $devolvidos já devolvidos (registrados no app, fora da lista)",
            MARGIN, topo + 23f, textPaint,
        )

        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Gerado em: ${data.diaMesAno()}", PAGE_WIDTH - MARGIN, topo + 11f, textPaint)
        canvas.drawText("Página $pagina de $totalPaginas", PAGE_WIDTH - MARGIN, topo + 23f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        paint.apply { color = BORDO; strokeWidth = 1.8f; style = Paint.Style.STROKE }
        canvas.drawLine(MARGIN, topo + 32f, PAGE_WIDTH - MARGIN, topo + 32f, paint)

        textPaint.apply { color = Color.GRAY; textSize = 7f }
        canvas.drawText(
            "Marque \"Devolvido\" quando o bloco voltar e confira as rifas vendidas depois no app.",
            MARGIN, topo + 44f, textPaint,
        )
    }

    private fun desenharTabela(
        canvas: Canvas, paint: Paint, textPaint: Paint,
        linhas: List<LinhaAcertoBloco>, xInicial: Float, topo: Float,
    ) {
        var x = xInicial
        listOf(
            "Bloco" to COL_BLOCO,
            "Vendedor" to COL_VENDEDOR,
            "Celular" to COL_CELULAR,
            "Rifas" to COL_RIFAS,
            "Devolvido" to COL_DEVOLVIDO,
        ).forEach { (titulo, largura) ->
            celula(canvas, paint, textPaint, x, topo, largura, HEADER_HEIGHT, BORDO_ESCURO, Color.WHITE, titulo, negrito = true, tamanho = 7.5f)
            x += largura
        }

        var y = topo + HEADER_HEIGHT
        linhas.forEachIndexed { i, linha ->
            desenharLinha(canvas, paint, textPaint, linha, xInicial, y, if (i % 2 == 1) ZEBRA else Color.WHITE)
            y += ROW_HEIGHT
        }
    }

    private fun desenharLinha(
        canvas: Canvas, paint: Paint, textPaint: Paint,
        linha: LinhaAcertoBloco, xInicial: Float, y: Float, fundo: Int,
    ) {
        var x = xInicial
        celula(canvas, paint, textPaint, x, y, COL_BLOCO, ROW_HEIGHT, fundo, Color.BLACK, linha.bloco.toString(), negrito = true, tamanho = 8.5f)
        x += COL_BLOCO

        val nome = linha.vendedor?.let(NormalizacaoUtils::abreviarNomeMeio).orEmpty()
        celula(canvas, paint, textPaint, x, y, COL_VENDEDOR, ROW_HEIGHT, fundo, Color.BLACK, nome, tamanho = 8f, esquerda = true)
        x += COL_VENDEDOR

        celula(canvas, paint, textPaint, x, y, COL_CELULAR, ROW_HEIGHT, fundo, Color.DKGRAY, ContatoUtils.formatar(linha.celular).orEmpty(), tamanho = 7.5f)
        x += COL_CELULAR

        val faixa = if (linha.rifas.isEmpty()) "" else "${linha.rifas.first().numero} – ${linha.rifas.last().numero}"
        celula(canvas, paint, textPaint, x, y, COL_RIFAS, ROW_HEIGHT, fundo, Color.DKGRAY, faixa, tamanho = 7.5f)
        x += COL_RIFAS

        celula(canvas, paint, textPaint, x, y, COL_DEVOLVIDO, ROW_HEIGHT, fundo, Color.BLACK, "")
        val lado = 10f
        val caixa = RectF(
            x + (COL_DEVOLVIDO - lado) / 2f, y + (ROW_HEIGHT - lado) / 2f,
            x + (COL_DEVOLVIDO + lado) / 2f, y + (ROW_HEIGHT + lado) / 2f,
        )
        paint.apply { style = Paint.Style.FILL; color = Color.WHITE }
        canvas.drawRect(caixa, paint)
        paint.apply { style = Paint.Style.STROKE; color = Color.DKGRAY; strokeWidth = 0.9f }
        canvas.drawRect(caixa, paint)
    }

    private fun celula(
        canvas: Canvas, paint: Paint, textPaint: Paint,
        x: Float, y: Float, largura: Float, altura: Float,
        fundo: Int, corTexto: Int, texto: String,
        negrito: Boolean = false, tamanho: Float = 7.5f, esquerda: Boolean = false,
    ) {
        val rect = RectF(x, y, x + largura, y + altura)
        paint.apply { style = Paint.Style.FILL; color = fundo }
        canvas.drawRect(rect, paint)
        paint.apply { style = Paint.Style.STROKE; color = BORDA; strokeWidth = 0.6f }
        canvas.drawRect(rect, paint)
        if (texto.isBlank()) return

        textPaint.apply {
            color = corTexto
            textSize = tamanho
            isFakeBoldText = negrito
            textAlign = if (esquerda) Paint.Align.LEFT else Paint.Align.CENTER
        }
        val fm = textPaint.fontMetrics
        val textoY = y + (altura / 2f) - ((fm.descent + fm.ascent) / 2f)
        val padding = 5f
        var ajustado = texto
        if (textPaint.measureText(ajustado) > largura - (2 * padding)) {
            while (ajustado.isNotEmpty() && textPaint.measureText("$ajustado…") > largura - (2 * padding)) ajustado = ajustado.dropLast(1)
            ajustado = "$ajustado…"
        }
        canvas.drawText(ajustado, if (esquerda) x + padding else x + (largura / 2f), textoY, textPaint)
    }
}

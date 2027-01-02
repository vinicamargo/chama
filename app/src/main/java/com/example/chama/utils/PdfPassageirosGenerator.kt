package com.example.chama.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import com.example.chama.data.entity.Evento
import com.example.chama.ui.components.eventos.Participante
import com.example.chama.ui.components.eventos.tabelasDePassageiros
import com.example.chama.ui.components.eventos.periodoEvento
import java.io.File
import java.io.FileOutputStream

/**
 * Lista de passageiros para imprimir: só nome e RG. Duas tabelas lado a lado por folha, então os
 * dois ônibus da romaria cabem numa página só. Cada ônibus tem uma linha por lugar; as que sobram
 * saem em branco para completar à mão.
 */
object PdfPassageirosGenerator {

    private const val PAGE_WIDTH = 595 // A4 retrato
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f
    private const val ESPACO_ENTRE_TABELAS = 16f
    private const val ALTURA_TOPO = 62f

    /** 48 linhas (um ônibus) cabem numa coluna; ~5mm por linha, dá para escrever à mão. */
    private const val ROW_HEIGHT = 14.5f
    private const val HEADER_HEIGHT = 18f

    private const val LARGURA_TABELA = (PAGE_WIDTH - (2 * MARGIN) - ESPACO_ENTRE_TABELAS) / 2
    private const val COL_NUMERO = 22f
    private const val COL_RG = 78f
    private const val COL_NOME = LARGURA_TABELA - COL_NUMERO - COL_RG

    private val BORDO = "#5B0000".toColorInt()
    private val BORDO_ESCURO = "#4A0000".toColorInt()
    private val ZEBRA = "#EFEFEF".toColorInt()
    private val BORDA = "#697276".toColorInt()

    /** Um pedaço de tabela que cabe numa coluna. [passageiros] nulo é linha em branco. */
    private class Bloco(
        val titulo: String?,
        val ocupados: Int,
        val lugares: Int,
        val primeiroNumero: Int,
        val passageiros: List<Participante?>
    )

    fun gerarPdf(context: Context, evento: Evento, participantes: List<Participante>): File {
        val pdf = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = true; isLinearText = true }

        val topoTabela = MARGIN + ALTURA_TOPO
        val linhasPorColuna = ((PAGE_HEIGHT - topoTabela - HEADER_HEIGHT - MARGIN) / ROW_HEIGHT).toInt()
        val tabelas = tabelasDePassageiros(evento, participantes)
        val blocos = tabelas.flatMap { tabela ->
            val linhas: List<Participante?> = tabela.passageiros + List(tabela.linhas - tabela.passageiros.size) { null }
            linhas.chunked(linhasPorColuna).mapIndexed { indice, parte ->
                Bloco(tabela.titulo, tabela.passageiros.size, tabela.linhas, indice * linhasPorColuna + 1, parte)
            }
        }.ifEmpty { listOf(Bloco(null, 0, 0, 1, emptyList())) }

        val paginas = blocos.chunked(2)
        val total = tabelas.sumOf { it.passageiros.size }
        paginas.forEachIndexed { indice, doisBlocos ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, indice + 1).create())
            desenharTopo(page.canvas, paint, textPaint, evento, total, "Página ${indice + 1} de ${paginas.size}")
            doisBlocos.forEachIndexed { coluna, bloco ->
                val x = MARGIN + coluna * (LARGURA_TABELA + ESPACO_ENTRE_TABELAS)
                desenharTituloBloco(page.canvas, textPaint, bloco, x)
                desenharTabela(page.canvas, paint, textPaint, bloco, x, topoTabela)
            }
            pdf.finishPage(page)
        }

        val arquivo = File(context.cacheDir, "passageiros_${evento.dataInicio}.pdf")
        FileOutputStream(arquivo).use { pdf.writeTo(it) }
        pdf.close()
        return arquivo
    }

    private fun desenharTopo(
        canvas: Canvas, paint: Paint, textPaint: Paint, evento: Evento, total: Int, paginacao: String,
    ) {
        textPaint.apply { color = BORDO; textSize = 14f; isFakeBoldText = true; textAlign = Paint.Align.LEFT }
        canvas.drawText("LISTA DE PASSAGEIROS", MARGIN, MARGIN + 11f, textPaint)

        textPaint.apply { color = Color.DKGRAY; textSize = 9f; isFakeBoldText = false }
        val pessoas = if (total == 1) "1 pessoa" else "$total pessoas"
        canvas.drawText("${evento.nome}  •  ${periodoEvento(evento)}  •  $pessoas", MARGIN, MARGIN + 27f, textPaint)

        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(paginacao, PAGE_WIDTH - MARGIN, MARGIN + 11f, textPaint)

        paint.apply { color = BORDO; strokeWidth = 1.8f; style = Paint.Style.STROKE }
        canvas.drawLine(MARGIN, MARGIN + 36f, PAGE_WIDTH - MARGIN, MARGIN + 36f, paint)
    }

    /** Ex: "ÔNIBUS 1 • 12 de 48". */
    private fun desenharTituloBloco(canvas: Canvas, textPaint: Paint, bloco: Bloco, x: Float) {
        val titulo = bloco.titulo?.uppercase() ?: return
        val ocupacao = if (bloco.lugares > bloco.ocupados) "${bloco.ocupados} de ${bloco.lugares}" else "${bloco.ocupados}"
        textPaint.apply { color = BORDO; textSize = 10f; isFakeBoldText = true; textAlign = Paint.Align.LEFT }
        canvas.drawText("$titulo  •  $ocupacao", x, MARGIN + 54f, textPaint)
    }

    private fun desenharTabela(canvas: Canvas, paint: Paint, textPaint: Paint, bloco: Bloco, x: Float, topo: Float) {
        linha(canvas, paint, textPaint, x, topo, HEADER_HEIGHT, BORDO_ESCURO, Color.WHITE, "Nº", "Nome", "RG", true)
        bloco.passageiros.forEachIndexed { i, passageiro ->
            linha(
                canvas, paint, textPaint, x, topo + HEADER_HEIGHT + i * ROW_HEIGHT, ROW_HEIGHT,
                if (i % 2 == 1) ZEBRA else Color.WHITE, Color.BLACK,
                (bloco.primeiroNumero + i).toString(), passageiro?.nome.orEmpty(),
                if (passageiro == null) "" else passageiro.rg?.trim()?.ifEmpty { null } ?: "Não informado", false,
            )
        }
    }

    private fun linha(
        canvas: Canvas, paint: Paint, textPaint: Paint, inicio: Float, y: Float, altura: Float,
        fundo: Int, corTexto: Int, numero: String, nome: String, rg: String, negrito: Boolean,
    ) {
        textPaint.apply { color = corTexto; textSize = 8.5f; isFakeBoldText = negrito }
        var x = inicio
        listOf(numero to COL_NUMERO, nome to COL_NOME, rg to COL_RG).forEachIndexed { coluna, (texto, largura) ->
            celula(canvas, paint, textPaint, RectF(x, y, x + largura, y + altura), fundo, texto, esquerda = coluna == 1)
            x += largura
        }
    }

    private fun celula(
        canvas: Canvas, paint: Paint, textPaint: Paint, rect: RectF, fundo: Int, texto: String, esquerda: Boolean,
    ) {
        paint.apply { style = Paint.Style.FILL; color = fundo }
        canvas.drawRect(rect, paint)
        paint.apply { style = Paint.Style.STROKE; color = BORDA; strokeWidth = 0.6f }
        canvas.drawRect(rect, paint)

        val padding = 5f
        val disponivel = rect.width() - (2 * padding)
        var ajustado = texto
        if (textPaint.measureText(ajustado) > disponivel) {
            while (ajustado.isNotEmpty() && textPaint.measureText("$ajustado…") > disponivel) ajustado = ajustado.dropLast(1)
            ajustado = "$ajustado…"
        }
        textPaint.textAlign = if (esquerda) Paint.Align.LEFT else Paint.Align.CENTER
        val fm = textPaint.fontMetrics
        canvas.drawText(
            ajustado, if (esquerda) rect.left + padding else rect.centerX(),
            rect.centerY() - ((fm.descent + fm.ascent) / 2f), textPaint,
        )
    }
}

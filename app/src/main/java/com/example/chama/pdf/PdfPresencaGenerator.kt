package com.example.chama.pdf

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import com.example.chama.data.entity.Crismando
import com.example.chama.data.entity.Presenca
import com.example.chama.data.entity.StatusPresenca
import com.example.chama.utils.DateProvider
import com.example.chama.utils.NormalizacaoUtils
import com.example.chama.utils.diaMesAno
import java.io.File
import java.io.FileOutputStream
import java.text.Collator
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

internal const val MARCA_CERTIDAO_ENTREGUE = "✓"
internal const val MARCA_CERTIDAO_DISPENSADA = "D"

/**
 * Rótulo da coluna CB (certidão de batismo) do diário de presenças:
 * ✓ se entregue; "D" se dispensada (batizado na Diocese de Santo André);
 * vazio se pendente ou se o crismando não é batizado.
 */
internal fun rotuloCertidaoBatismo(
    isBatizado: Boolean,
    batizadoNaDiocese: Boolean,
    certidaoEntregue: Boolean
): String = when {
    !isBatizado -> ""
    certidaoEntregue -> MARCA_CERTIDAO_ENTREGUE
    batizadoNaDiocese -> MARCA_CERTIDAO_DISPENSADA
    else -> ""
}

/** "Catequese de Crisma (2026/2027)" a partir do ano do primeiro e do último encontro. */
internal fun subtituloCatequese(datasEncontros: List<LocalDate>): String {
    val base = "Catequese de Crisma"
    val anoInicio = datasEncontros.minOrNull()?.year ?: return base
    val anoFim = datasEncontros.maxOrNull()?.year ?: return base
    return if (anoInicio == anoFim) "$base ($anoInicio)" else "$base ($anoInicio/$anoFim)"
}

/** Percentual de presença arredondado; sem encontros válidos conta como 100%. */
internal fun percentualPresenca(presencas: Int, encontrosValidos: Int): Int =
    if (encontrosValidos > 0) (presencas * 100.0 / encontrosValidos).roundToInt() else 100

object PdfPresencaGenerator {

    private const val PAGE_WIDTH = 842 // A4 Paisagem (pontos a 72 DPI)
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 24f
    private val LOCALE_BR: Locale = Locale.forLanguageTag("pt-BR")

    fun gerarPdfPresencas(
        context: Context,
        crismandos: List<Crismando>,
        diasComChamada: List<String>,
        todasPresencas: List<Presenca>,
        dataLimite: LocalDate = DateProvider.dataDeHoje,
        tituloSub: String? = null // null = calcula pelos anos dos encontros
    ): File {
        val pdfDocument = PdfDocument()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isSubpixelText = true
            isLinearText = true
        }

        // Formatação e ordenação das datas
        val datasIso = diasComChamada.sorted()
        val datasLocalDate = datasIso.mapNotNull {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }

        val subtitulo = tituloSub ?: subtituloCatequese(datasLocalDate)

        val mapaPresencas = todasPresencas.associate {
            Pair(it.crismandoId, it.data) to it.status
        }

        // Agrupamento por Mês
        val mesesMap = datasLocalDate.groupBy { YearMonth.from(it) }

        // Configuração de dimensões da tabela
        val colNomeWidth = 110f
        val colSacramentoWidth = 18f
        val totalColsSacramentos = 3

        val colTotaisWidth = 26f
        val totalColsTotais = 2

        val larguraFixaEsquerda = colNomeWidth + (colSacramentoWidth * totalColsSacramentos)
        val larguraFixaDireita = colTotaisWidth * totalColsTotais

        val espacoParaDatas = (PAGE_WIDTH - (MARGIN * 2)) - larguraFixaEsquerda - larguraFixaDireita
        val colDataWidth = if (datasLocalDate.isNotEmpty()) espacoParaDatas / datasLocalDate.size else 30f

        val rowHeight = 16f
        val headerHeight = 32f

        // Ordenação idêntica ao app
        val collator = Collator.getInstance(LOCALE_BR).apply {
            strength = Collator.SECONDARY
        }
        val crismandosOrdenados = crismandos.sortedWith { a, b ->
            collator.compare(a.nome.trim(), b.nome.trim())
        }

        // Paginação ajustada para 30 alunos por página
        val rowsPerPage = 30
        val crismandosPaginados = crismandosOrdenados.chunked(rowsPerPage)
        val totalPaginas = crismandosPaginados.size.coerceAtLeast(1)

        crismandosPaginados.forEachIndexed { pageIndex, alunosDaPagina ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var currentY = MARGIN

            // 1. Cabeçalho Principal do Relatório
            textPaint.apply {
                color = Color.parseColor("#5B0000")
                textSize = 13.5f
                isFakeBoldText = true
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("CHAMA • DIÁRIO DE PRESENÇAS", MARGIN, currentY + 11f, textPaint)

            textPaint.apply {
                color = Color.DKGRAY
                textSize = 8.5f
                isFakeBoldText = false
            }
            canvas.drawText(subtitulo, MARGIN, currentY + 22f, textPaint)

            val dataHojeFormatada = dataLimite.diaMesAno()
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Gerado em: $dataHojeFormatada", PAGE_WIDTH - MARGIN, currentY + 11f, textPaint)
            canvas.drawText("Página ${pageIndex + 1} de $totalPaginas", PAGE_WIDTH - MARGIN, currentY + 22f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            currentY += 28f

            // Linha divisória bordô
            paint.apply {
                color = Color.parseColor("#5B0000")
                strokeWidth = 1.8f
                style = Paint.Style.STROKE
            }
            canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, paint)
            currentY += 6f

            // 2. Cabeçalho da Tabela
            val headerTop = currentY
            var currentX = MARGIN

            // Coluna Nome
            drawCell(
                canvas, paint, textPaint, currentX, headerTop, colNomeWidth, headerHeight,
                bgColor = Color.parseColor("#4A0000"), textColor = Color.WHITE, text = "Nome do Crismando", isBold = true, textSize = 8f, alignLeft = true
            )
            currentX += colNomeWidth

            // Colunas de Sacramentos (B, CB, PC)
            val sacramentosTitulos = listOf("B", "CB", "PC")
            sacramentosTitulos.forEach { sac ->
                drawCell(
                    canvas, paint, textPaint, currentX, headerTop, colSacramentoWidth, headerHeight,
                    bgColor = Color.parseColor("#4A0000"), textColor = Color.WHITE, text = sac, isBold = true, textSize = 7f
                )
                currentX += colSacramentoWidth
            }

            // Meses
            val mesFormatter = DateTimeFormatter.ofPattern("MMM/yy", LOCALE_BR)
            mesesMap.forEach { (anoMes, diasDoMes) ->
                val larguraMes = colDataWidth * diasDoMes.size
                val nomeMes = anoMes.format(mesFormatter).replace(".", "").uppercase()
                val tamanhoFonteMes = if (diasDoMes.size <= 2) 5.8f else 6.8f

                drawCell(
                    canvas, paint, textPaint, currentX, headerTop, larguraMes, headerHeight / 2f,
                    bgColor = Color.parseColor("#5B0000"), textColor = Color.WHITE, text = nomeMes, isBold = true, textSize = tamanhoFonteMes
                )
                currentX += larguraMes
            }

            // Totais
            drawCell(
                canvas, paint, textPaint, currentX, headerTop, colTotaisWidth, headerHeight,
                bgColor = Color.parseColor("#5B0000"), textColor = Color.WHITE, text = "Falt.", isBold = true, textSize = 7f
            )
            currentX += colTotaisWidth

            drawCell(
                canvas, paint, textPaint, currentX, headerTop, colTotaisWidth, headerHeight,
                bgColor = Color.parseColor("#5B0000"), textColor = Color.WHITE, text = "%", isBold = true, textSize = 7f
            )

            // Dias do Mês (Sub-header)
            currentX = MARGIN + colNomeWidth + (colSacramentoWidth * totalColsSacramentos)
            val subHeaderTop = headerTop + (headerHeight / 2f)

            datasLocalDate.forEach { data ->
                val textoDia = data.dayOfMonth.toString().padStart(2, '0')
                drawCell(
                    canvas, paint, textPaint, currentX, subHeaderTop, colDataWidth, headerHeight / 2f,
                    bgColor = Color.parseColor("#F5EBEB"), textColor = Color.DKGRAY, text = textoDia, isBold = true, textSize = 6.5f
                )
                currentX += colDataWidth
            }

            currentY += headerHeight

            // 3. Linhas com os Alunos
            alunosDaPagina.forEachIndexed { i, crismando ->
                val rowTop = currentY
                val isZebra = (i % 2 == 1)
                val rowBgColor = if (isZebra) "#e5e5e5".toColorInt() else Color.WHITE

                var rowX = MARGIN

                // Nome abreviado
                val nomeExibicao = NormalizacaoUtils.abreviarNomeMeio(crismando.nome)
                drawCell(
                    canvas, paint, textPaint, rowX, rowTop, colNomeWidth, rowHeight,
                    bgColor = rowBgColor, textColor = Color.BLACK, text = nomeExibicao, textSize = 7.5f, alignLeft = true
                )
                rowX += colNomeWidth

                // Coluna B (Batizado)
                val temBatismo = if (crismando.isBatizado) "✓" else ""
                drawCell(
                    canvas, paint, textPaint, rowX, rowTop, colSacramentoWidth, rowHeight,
                    bgColor = rowBgColor, textColor = Color.parseColor("#1B5E20"), text = temBatismo, isBold = true, textSize = 7f
                )
                rowX += colSacramentoWidth

                // Coluna CB (Certidão de Batismo): ✓ entregue, D dispensada (batizado na Diocese)
                val rotuloCertidao = rotuloCertidaoBatismo(
                    isBatizado = crismando.isBatizado,
                    batizadoNaDiocese = crismando.batizadoNaDiocese,
                    certidaoEntregue = crismando.certidaoBatismoEntregue
                )
                val corCertidao = if (rotuloCertidao == MARCA_CERTIDAO_DISPENSADA) {
                    Color.parseColor("#757575")
                } else {
                    Color.parseColor("#1B5E20")
                }
                drawCell(
                    canvas, paint, textPaint, rowX, rowTop, colSacramentoWidth, rowHeight,
                    bgColor = rowBgColor, textColor = corCertidao, text = rotuloCertidao, isBold = true, textSize = 7f
                )
                rowX += colSacramentoWidth

                // Coluna PC (Primeira Comunhão)
                val temComunhao = if (crismando.temPrimeiraComunhao) "✓" else ""
                drawCell(
                    canvas, paint, textPaint, rowX, rowTop, colSacramentoWidth, rowHeight,
                    bgColor = rowBgColor, textColor = Color.parseColor("#1B5E20"), text = temComunhao, isBold = true, textSize = 7f
                )
                rowX += colSacramentoWidth

                var presencasCount = 0
                var faltasCount = 0
                var encontrosValidosCount = 0

                // Células de Presença por Data
                datasIso.forEach { dataIso ->
                    val dataEncontro = runCatching { LocalDate.parse(dataIso) }.getOrNull()
                    val cellBg: Int
                    val cellText: String
                    val cellTextColor: Int

                    if (dataEncontro != null && dataEncontro <= dataLimite) {
                        val status = mapaPresencas[Pair(crismando.crismandoId, dataIso)] ?: StatusPresenca.FALTA

                        if (status.contaComoOportunidade) {
                            encontrosValidosCount++
                        }

                        when (status) {
                            StatusPresenca.PRESENTE -> {
                                presencasCount++
                                cellBg = Color.parseColor("#E8F5E9")
                                cellText = "●"
                                cellTextColor = Color.parseColor("#1B5E20")
                            }
                            StatusPresenca.FALTA -> {
                                faltasCount++
                                cellBg = Color.parseColor("#FFEBEE")
                                cellText = "F"
                                cellTextColor = Color.parseColor("#B71C1C")
                            }
                            StatusPresenca.JUSTIFICADO -> {
                                cellBg = Color.parseColor("#FFF8E1")
                                cellText = "J"
                                cellTextColor = Color.parseColor("#F57F17")
                            }
                            StatusPresenca.NAO_INSCRITO -> {
                                cellBg = Color.parseColor("#ebf5ec")
                                cellText = "-"
                                cellTextColor = Color.parseColor("#757575")
                            }
                        }
                    } else {
                        cellBg = rowBgColor
                        cellText = ""
                        cellTextColor = Color.TRANSPARENT
                    }

                    drawCell(
                        canvas, paint, textPaint, rowX, rowTop, colDataWidth, rowHeight,
                        bgColor = cellBg, textColor = cellTextColor, text = cellText, isBold = true, textSize = 8f
                    )
                    rowX += colDataWidth
                }

                // Totais
                val perc = percentualPresenca(presencasCount, encontrosValidosCount)

                drawCell(
                    canvas, paint, textPaint, rowX, rowTop, colTotaisWidth, rowHeight,
                    bgColor = Color.parseColor("#F0F0F0"), textColor = if (faltasCount > 3) Color.RED else Color.DKGRAY, text = "$faltasCount", textSize = 7.5f, isBold = true
                )
                rowX += colTotaisWidth

                drawCell(
                    canvas, paint, textPaint, rowX, rowTop, colTotaisWidth, rowHeight,
                    bgColor = Color.parseColor("#F0F0F0"), textColor = Color.BLACK, text = "$perc%", textSize = 7f
                )

                currentY += rowHeight
            }

            // 4. Rodapé da Folha
            val footerY = PAGE_HEIGHT - 10f

            val itensLegenda = listOf(
                Triple("●", "Presente", Color.parseColor("#1B5E20")),
                Triple("F", "Falta", Color.parseColor("#B71C1C")),
                Triple("J", "Justificado", Color.parseColor("#F57F17")),
                Triple("-", "Não Inscrito", Color.parseColor("#757575")),
                Triple("B", "Batismo", Color.DKGRAY),
                Triple("CB", "Certidão", Color.DKGRAY),
                Triple(MARCA_CERTIDAO_DISPENSADA, "Cert. dispensada (Diocese)", Color.parseColor("#757575")),
                Triple("PC", "1ª Comunhão", Color.DKGRAY)
            )

            textPaint.apply {
                textSize = 7f
                textAlign = Paint.Align.LEFT
                isFakeBoldText = true
                color = Color.parseColor("#5B0000")
            }

            var cursorX = MARGIN
            canvas.drawText("Legenda:", cursorX, footerY, textPaint)
            cursorX += textPaint.measureText("Legenda: ") + 4f

            val espacoEntreItens = 14f

            itensLegenda.forEachIndexed { index, (simbolo, rotulo, corSimbolo) ->
                textPaint.apply {
                    isFakeBoldText = true
                    color = corSimbolo
                }
                val textoSimbolo = "[ $simbolo ] "
                canvas.drawText(textoSimbolo, cursorX, footerY, textPaint)
                cursorX += textPaint.measureText(textoSimbolo)

                textPaint.apply {
                    isFakeBoldText = false
                    color = Color.DKGRAY
                }
                canvas.drawText(rotulo, cursorX, footerY, textPaint)
                cursorX += textPaint.measureText(rotulo)

                if (index < itensLegenda.lastIndex) {
                    cursorX += espacoEntreItens / 2f
                    textPaint.color = Color.LTGRAY
                    canvas.drawText("•", cursorX, footerY, textPaint)
                    cursorX += textPaint.measureText("•") + (espacoEntreItens / 2f)
                }
            }

            pdfDocument.finishPage(page)
        }

        val dataSufixo = DateProvider.dataDeHoje
        val file = File(context.cacheDir, "presencas_${dataSufixo}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
            out.flush()
        }
        pdfDocument.close()

        return file
    }

    @SuppressLint("UseKtx")
    private fun drawCell(
        canvas: Canvas,
        paint: Paint,
        textPaint: Paint,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        bgColor: Int,
        textColor: Int,
        text: String,
        isBold: Boolean = false,
        textSize: Float = 7.5f,
        alignLeft: Boolean = false
    ) {
        val rect = RectF(x, y, x + width, y + height)

        paint.style = Paint.Style.FILL
        paint.color = bgColor
        canvas.drawRect(rect, paint)

        paint.style = Paint.Style.STROKE
        paint.color = "#697276".toColorInt()
        paint.strokeWidth = 0.6f
        canvas.drawRect(rect, paint)

        if (text.isNotBlank()) {
            textPaint.apply {
                color = textColor
                this.textSize = textSize
                isFakeBoldText = isBold
                textAlign = if (alignLeft) Paint.Align.LEFT else Paint.Align.CENTER
            }

            val fontMetrics = textPaint.fontMetrics
            val textY = y + (height / 2f) - ((fontMetrics.descent + fontMetrics.ascent) / 2f)

            if (alignLeft) {
                val padding = 6f
                val maxWidth = width - (padding * 2)
                var textoAjustado = text

                if (textPaint.measureText(textoAjustado) > maxWidth) {
                    while (textoAjustado.isNotEmpty() && textPaint.measureText("$textoAjustado...") > maxWidth) {
                        textoAjustado = textoAjustado.dropLast(1)
                    }
                    textoAjustado = "$textoAjustado..."
                }
                canvas.drawText(textoAjustado, x + padding, textY, textPaint)
            } else {
                canvas.drawText(text, x + (width / 2f), textY, textPaint)
            }
        }
    }
}
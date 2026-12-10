package com.book.mykhata.presentation.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import com.book.mykhata.R
import com.book.mykhata.domain.usecase.transaction.PersonStatement
import com.book.mykhata.domain.usecase.transaction.StatementRow
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

class PersonStatementPdfGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN_X = 32f
        const val MARGIN_TOP = 32f
        const val MARGIN_BOTTOM = 32f
        const val FOOTER_HEIGHT = 24f
        const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2) // 531f
        const val MAX_CONTENT_Y = PAGE_HEIGHT - MARGIN_BOTTOM - FOOTER_HEIGHT // 786f

        const val COL_DATE_WIDTH = 68f
        const val COL_DESC_WIDTH = 171f
        const val COL_RECEIVED_WIDTH = 94f
        const val COL_SENT_WIDTH = 94f
        const val COL_BALANCE_WIDTH = 104f
    }

    private val textPrimary = ContextCompat.getColor(context, R.color.text_primary)
    private val textSecondary = ContextCompat.getColor(context, R.color.text_secondary)
    private val primaryBg = ContextCompat.getColor(context, R.color.primary_background)
    private val accentBg = ContextCompat.getColor(context, R.color.btn_add_person_background)
    private val primaryBorder = ContextCompat.getColor(context, R.color.primary_dark)
    private val lightBg = ContextCompat.getColor(context, R.color.background)
    private val cardBg = ContextCompat.getColor(context, R.color.card_background)
    private val dividerColor = ContextCompat.getColor(context, R.color.divider)
    private val receiveColor = ContextCompat.getColor(context, R.color.receive)
    private val receiveBg = ContextCompat.getColor(context, R.color.receive_background)
    private val payColor = ContextCompat.getColor(context, R.color.pay)
    private val payBg = ContextCompat.getColor(context, R.color.pay_background)

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val dayMonthFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

    fun writeToStream(statement: PersonStatement, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            renderDocument(document, statement)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun writeToCacheFile(statement: PersonStatement): File {
        val statementsDir = File(context.cacheDir, "statements").apply {
            mkdirs()
        }
        val safeName = statement.personName
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .trim('_')
            .ifBlank { "person" }
        val fileName = "MyKhata_${safeName}_${System.currentTimeMillis()}.pdf"
        val file = File(statementsDir, fileName)
        FileOutputStream(file).use { out ->
            writeToStream(statement, out)
        }
        return file
    }

    private fun renderDocument(document: PdfDocument, statement: PersonStatement) {
        var pageNumber = 1
        var page = startNewPage(document, pageNumber)
        var canvas = page.canvas
        var y = MARGIN_TOP

        y = drawFirstPageHeader(canvas, statement, y)
        y = drawSummaryCards(canvas, statement, y)
        y = drawTableHeader(canvas, y)

        fun paginate(continuationMonthLabel: String? = null) {
            drawFooter(canvas, pageNumber)
            document.finishPage(page)
            pageNumber += 1
            page = startNewPage(document, pageNumber)
            canvas = page.canvas
            y = drawContinuationHeader(canvas, statement)
            y = drawTableHeader(canvas, y)
            if (continuationMonthLabel != null) {
                y = drawMonthHeader(canvas, continuationMonthLabel, y)
            }
        }

        if (statement.yearSections.isEmpty()) {
            y = drawEmptyRowsPlaceholder(canvas, y)
        } else {
            statement.yearSections.forEachIndexed { yearIndex, yearSection ->
                yearSection.monthSections.forEach { section ->
                    val monthHeaderHeight = 24f
                    val firstRowHeight = section.rows.firstOrNull()
                        ?.let { measureRowHeight(it) } ?: 0f

                    if (y + monthHeaderHeight + firstRowHeight > MAX_CONTENT_Y) {
                        paginate()
                    }

                    y = drawMonthHeader(canvas, section.monthLabel, y)

                    section.rows.forEachIndexed { index, row ->
                        val descLayout = buildDescriptionLayout(row.description)
                        val rowHeight = maxOf(24f, descLayout.height + 12f)

                        if (y + rowHeight > MAX_CONTENT_Y) {
                            paginate(continuationMonthLabel = section.monthLabel)
                        }

                        y = drawTransactionRow(
                            canvas = canvas,
                            row = row,
                            descLayout = descLayout,
                            rowHeight = rowHeight,
                            isAlternate = index % 2 == 1,
                            y = y
                        )
                    }

                    val monthTotalHeight = 24f
                    if (y + monthTotalHeight > MAX_CONTENT_Y) {
                        paginate()
                    }
                    y = drawMonthTotalRow(
                        canvas = canvas,
                        monthLabel = section.monthLabel,
                        receivedPaise = section.totalReceivedPaise,
                        sentPaise = section.totalSentPaise,
                        netPaise = section.netBalancePaise,
                        y = y
                    )
                }

                val yearTotalHeight = 26f
                if (y + yearTotalHeight > MAX_CONTENT_Y) {
                    paginate()
                }
                y = drawYearTotalRow(
                    canvas = canvas,
                    yearLabel = yearSection.yearLabel,
                    receivedPaise = yearSection.totalReceivedPaise,
                    sentPaise = yearSection.totalSentPaise,
                    netPaise = yearSection.netBalancePaise,
                    y = y
                )

                val hasNextYear = yearIndex < statement.yearSections.lastIndex
                if (hasNextYear && y + 8f <= MAX_CONTENT_Y) {
                    y += 8f
                }
            }
        }

        val totalRowHeight = 28f
        if (y + totalRowHeight > MAX_CONTENT_Y) {
            paginate()
        }

        drawClosingTotalRow(canvas, statement, y)
        drawFooter(canvas, pageNumber)
        document.finishPage(page)
    }

    private fun startNewPage(document: PdfDocument, pageNumber: Int): PdfDocument.Page {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        return document.startPage(pageInfo)
    }

    private fun drawFirstPageHeader(
        canvas: Canvas,
        statement: PersonStatement,
        startY: Float
    ): Float {
        var y = startY

        val titlePaint = createPaint(18f, textPrimary, bold = true)
        val subtitlePaint = createPaint(9.5f, textSecondary)
        val rightPaint = createPaint(8.5f, textSecondary, align = Paint.Align.RIGHT)

        canvas.drawText(context.getString(R.string.header_app_title), MARGIN_X, y + 16f, titlePaint)
        canvas.drawText(
            context.getString(R.string.pdf_statement_title),
            MARGIN_X,
            y + 30f,
            subtitlePaint
        )
        canvas.drawText(
            context.getString(
                R.string.pdf_generated_at,
                dateTimeFormat.format(Date())
            ),
            MARGIN_X + CONTENT_WIDTH,
            y + 14f,
            rightPaint
        )

        y += 42f

        val boxHeight = 56f
        val boxRect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + boxHeight)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBg
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(boxRect, 8f, 8f, strokePaint)

        val labelPaint = createPaint(9f, textSecondary, bold = true)
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valueRegularPaint = createPaint(9.5f, textPrimary)

        val leftX = MARGIN_X + 12f
        val leftValueX = leftX + 46f
        val rightLabelX = MARGIN_X + CONTENT_WIDTH - 160f
        val rightValueX = MARGIN_X + CONTENT_WIDTH - 12f
        val rightAlignPaint = createPaint(9.5f, textPrimary, bold = true, align = Paint.Align.RIGHT)

        val row1Y = y + 21f
        val row2Y = y + 41f

        // Name & Start Date
        canvas.drawText(context.getString(R.string.pdf_name_label), leftX, row1Y, labelPaint)
        val maxNameWidth = (rightLabelX - leftValueX - 12f).coerceAtLeast(80f)
        val ellipsizedName = TextUtils.ellipsize(
            statement.personName,
            valuePaint,
            maxNameWidth,
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(ellipsizedName, leftValueX, row1Y, valuePaint)

        canvas.drawText(
            context.getString(R.string.pdf_start_date_label),
            rightLabelX,
            row1Y,
            labelPaint
        )
        canvas.drawText(
            dateFormat.format(Date(statement.startDateMillis)),
            rightValueX,
            row1Y,
            rightAlignPaint
        )

        // Phone & End Date
        canvas.drawText(context.getString(R.string.pdf_phone_label), leftX, row2Y, labelPaint)
        val phoneText = statement.personPhone ?: context.getString(R.string.no_phone_number)
        canvas.drawText(phoneText, leftValueX, row2Y, valueRegularPaint)

        canvas.drawText(
            context.getString(R.string.pdf_end_date_label),
            rightLabelX,
            row2Y,
            labelPaint
        )
        canvas.drawText(
            dateFormat.format(Date(statement.endDateMillis)),
            rightValueX,
            row2Y,
            rightAlignPaint
        )

        return y + boxHeight + 14f
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        statement: PersonStatement
    ): Float {
        val y = MARGIN_TOP
        val leftPaint = createPaint(10f, textPrimary, bold = true)
        val rightPaint = createPaint(9f, textSecondary, align = Paint.Align.RIGHT)

        val title = "${context.getString(R.string.header_app_title)} • ${statement.personName}"
        val range = "${dateFormat.format(Date(statement.startDateMillis))} - ${
            dateFormat.format(Date(statement.endDateMillis))
        }"

        canvas.drawText(title, MARGIN_X, y + 10f, leftPaint)
        canvas.drawText(range, MARGIN_X + CONTENT_WIDTH, y + 10f, rightPaint)

        return y + 22f
    }

    private fun drawSummaryCards(
        canvas: Canvas,
        statement: PersonStatement,
        startY: Float
    ): Float {
        val gap = 7f
        val cardWidth = (CONTENT_WIDTH - (gap * 3)) / 4f
        val cardHeight = 56f

        val netColor = balanceColor(statement.netBalancePaise)
        val openingColor = balanceColor(statement.openingBalancePaise)
        val netStatus = context.getString(
            when {
                statement.netBalancePaise > 0L -> R.string.status_will_get
                statement.netBalancePaise < 0L -> R.string.status_have_to_pay
                else -> R.string.settled
            }
        )

        val cards = listOf(
            SummaryCardData(
                title = context.getString(R.string.pdf_opening_balance),
                value = formatSignedAmount(statement.openingBalancePaise),
                subtitle = null,
                bgColor = lightBg,
                titleColor = textSecondary,
                valueColor = openingColor
            ),
            SummaryCardData(
                title = context.getString(R.string.pdf_total_received),
                value = formatAmount(statement.totalReceivedPaise),
                subtitle = null,
                bgColor = receiveBg,
                titleColor = receiveColor,
                valueColor = receiveColor
            ),
            SummaryCardData(
                title = context.getString(R.string.pdf_total_sent),
                value = formatAmount(statement.totalSentPaise),
                subtitle = null,
                bgColor = payBg,
                titleColor = payColor,
                valueColor = payColor
            ),
            SummaryCardData(
                title = context.getString(R.string.net_balance),
                value = formatSignedAmount(statement.netBalancePaise),
                subtitle = netStatus,
                bgColor = primaryBg,
                titleColor = textSecondary,
                valueColor = netColor
            )
        )

        cards.forEachIndexed { index, card ->
            val left = MARGIN_X + index * (cardWidth + gap)
            val rect = RectF(left, startY, left + cardWidth, startY + cardHeight)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = card.bgColor
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dividerColor
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

            val labelPaint = createPaint(8f, card.titleColor, bold = true)
            val valuePaint = createPaint(11.5f, card.valueColor, bold = true)
            fitTextSize(valuePaint, card.value, cardWidth - 18f, minSize = 7.5f)
            val subtitlePaint = createPaint(7.5f, card.valueColor)
            if (card.subtitle != null) {
                fitTextSize(subtitlePaint, card.subtitle, cardWidth - 18f, minSize = 6.5f)
            }

            canvas.drawText(card.title, left + 9f, startY + 17f, labelPaint)
            canvas.drawText(card.value, left + 9f, startY + 36f, valuePaint)
            if (card.subtitle != null) {
                canvas.drawText(card.subtitle, left + 9f, startY + 48f, subtitlePaint)
            }
        }

        return startY + cardHeight + 16f
    }

    private fun drawTableHeader(canvas: Canvas, startY: Float): Float {
        val headerHeight = 26f
        val bgPaint = Paint().apply {
            color = primaryBg
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = primaryBorder
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        canvas.drawRect(MARGIN_X, startY, MARGIN_X + CONTENT_WIDTH, startY + headerHeight, bgPaint)
        canvas.drawLine(
            MARGIN_X,
            startY + headerHeight,
            MARGIN_X + CONTENT_WIDTH,
            startY + headerHeight,
            borderPaint
        )

        val leftPaint = createPaint(8.5f, textPrimary, bold = true)
        val rightPaint = createPaint(8.5f, textPrimary, bold = true, align = Paint.Align.RIGHT)

        val textY = startY + 16.5f
        val col1X = MARGIN_X + 6f
        val col2X = MARGIN_X + COL_DATE_WIDTH + 6f
        val col3RightX = MARGIN_X + COL_DATE_WIDTH + COL_DESC_WIDTH + COL_RECEIVED_WIDTH - 6f
        val col4RightX = col3RightX + COL_SENT_WIDTH
        val col5RightX = MARGIN_X + CONTENT_WIDTH - 6f

        canvas.drawText(context.getString(R.string.pdf_col_date_month), col1X, textY, leftPaint)
        canvas.drawText(context.getString(R.string.pdf_col_description), col2X, textY, leftPaint)
        canvas.drawText(context.getString(R.string.you_got), col3RightX, textY, rightPaint)
        canvas.drawText(context.getString(R.string.you_gave), col4RightX, textY, rightPaint)
        canvas.drawText(context.getString(R.string.net_balance), col5RightX, textY, rightPaint)

        return startY + headerHeight
    }

    private fun drawMonthHeader(canvas: Canvas, monthLabel: String, startY: Float): Float {
        val height = 24f
        val bgPaint = Paint().apply {
            color = lightBg
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = dividerColor
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        canvas.drawRect(MARGIN_X, startY, MARGIN_X + CONTENT_WIDTH, startY + height, bgPaint)
        canvas.drawLine(
            MARGIN_X,
            startY + height,
            MARGIN_X + CONTENT_WIDTH,
            startY + height,
            borderPaint
        )

        val monthPaint = createPaint(9f, textPrimary, bold = true)
        canvas.drawText(monthLabel, MARGIN_X + 6f, startY + 15.5f, monthPaint)

        return startY + height
    }

    private fun drawTransactionRow(
        canvas: Canvas,
        row: StatementRow,
        descLayout: StaticLayout,
        rowHeight: Float,
        isAlternate: Boolean,
        y: Float
    ): Float {
        val bgPaint = Paint().apply {
            color = if (isAlternate) lightBg else cardBg
            style = Paint.Style.FILL
        }
        val dividerPaint = Paint().apply {
            color = dividerColor
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }

        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowHeight, bgPaint)
        canvas.drawLine(
            MARGIN_X,
            y + rowHeight,
            MARGIN_X + CONTENT_WIDTH,
            y + rowHeight,
            dividerPaint
        )

        val textY = y + 15.5f
        val datePaint = createPaint(8.5f, textPrimary)
        val dashPaint = createPaint(8.5f, textSecondary, align = Paint.Align.RIGHT)
        val receivePaint = createPaint(8.5f, receiveColor, bold = true, align = Paint.Align.RIGHT)
        val sentPaint = createPaint(8.5f, payColor, bold = true, align = Paint.Align.RIGHT)
        val balancePaint = createPaint(
            8.5f,
            balanceColor(row.runningBalancePaise),
            bold = true,
            align = Paint.Align.RIGHT
        )

        val col1X = MARGIN_X + 6f
        val col2X = MARGIN_X + COL_DATE_WIDTH + 6f
        val col3RightX = MARGIN_X + COL_DATE_WIDTH + COL_DESC_WIDTH + COL_RECEIVED_WIDTH - 6f
        val col4RightX = col3RightX + COL_SENT_WIDTH
        val col5RightX = MARGIN_X + CONTENT_WIDTH - 6f

        canvas.drawText(dayMonthFormat.format(Date(row.dateMillis)), col1X, textY, datePaint)

        canvas.save()
        canvas.translate(col2X, y + 6f)
        descLayout.draw(canvas)
        canvas.restore()

        val dash = context.getString(R.string.pdf_dash)
        if (row.receivedPaise != null) {
            canvas.drawText(formatAmount(row.receivedPaise), col3RightX, textY, receivePaint)
        } else {
            canvas.drawText(dash, col3RightX, textY, dashPaint)
        }

        if (row.sentPaise != null) {
            canvas.drawText(formatAmount(row.sentPaise), col4RightX, textY, sentPaint)
        } else {
            canvas.drawText(dash, col4RightX, textY, dashPaint)
        }

        canvas.drawText(
            formatSignedAmount(row.runningBalancePaise),
            col5RightX,
            textY,
            balancePaint
        )

        return y + rowHeight
    }

    private fun drawEmptyRowsPlaceholder(canvas: Canvas, startY: Float): Float {
        val height = 40f
        val paint = createPaint(9.5f, textSecondary, align = Paint.Align.CENTER)
        val dividerPaint = Paint().apply {
            color = dividerColor
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawText(
            context.getString(R.string.pdf_no_transactions),
            MARGIN_X + CONTENT_WIDTH / 2f,
            startY + 24f,
            paint
        )
        canvas.drawLine(
            MARGIN_X,
            startY + height,
            MARGIN_X + CONTENT_WIDTH,
            startY + height,
            dividerPaint
        )
        return startY + height
    }

    private fun drawMonthTotalRow(
        canvas: Canvas,
        monthLabel: String,
        receivedPaise: Long,
        sentPaise: Long,
        netPaise: Long,
        y: Float
    ): Float {
        return drawSummaryTotalRow(
            canvas = canvas,
            label = context.getString(R.string.pdf_month_total, monthLabel),
            receivedPaise = receivedPaise,
            sentPaise = sentPaise,
            netPaise = netPaise,
            startY = y,
            height = 24f,
            textSize = 8.5f,
            backgroundColor = lightBg,
            topBorderColor = dividerColor,
            bottomBorderColor = primaryBorder,
            borderStrokeWidth = 0.8f
        )
    }

    private fun drawYearTotalRow(
        canvas: Canvas,
        yearLabel: String,
        receivedPaise: Long,
        sentPaise: Long,
        netPaise: Long,
        y: Float
    ): Float {
        return drawSummaryTotalRow(
            canvas = canvas,
            label = context.getString(R.string.pdf_year_total, yearLabel),
            receivedPaise = receivedPaise,
            sentPaise = sentPaise,
            netPaise = netPaise,
            startY = y,
            height = 26f,
            textSize = 9f,
            backgroundColor = primaryBg,
            topBorderColor = primaryBorder,
            bottomBorderColor = primaryBorder,
            borderStrokeWidth = 1f
        )
    }

    private fun drawClosingTotalRow(
        canvas: Canvas,
        statement: PersonStatement,
        startY: Float
    ): Float {
        return drawSummaryTotalRow(
            canvas = canvas,
            label = context.getString(R.string.pdf_closing_total),
            receivedPaise = statement.totalReceivedPaise,
            sentPaise = statement.totalSentPaise,
            netPaise = statement.netBalancePaise,
            startY = startY,
            height = 28f,
            textSize = 9f,
            backgroundColor = accentBg,
            topBorderColor = primaryBorder,
            bottomBorderColor = primaryBorder,
            borderStrokeWidth = 1.2f
        )
    }

    private fun drawSummaryTotalRow(
        canvas: Canvas,
        label: String,
        receivedPaise: Long,
        sentPaise: Long,
        netPaise: Long,
        startY: Float,
        height: Float,
        textSize: Float,
        backgroundColor: Int,
        topBorderColor: Int,
        bottomBorderColor: Int,
        borderStrokeWidth: Float
    ): Float {
        val bgPaint = Paint().apply {
            color = backgroundColor
            style = Paint.Style.FILL
        }
        val topBorderPaint = Paint().apply {
            color = topBorderColor
            style = Paint.Style.STROKE
            strokeWidth = borderStrokeWidth
        }
        val bottomBorderPaint = Paint().apply {
            color = bottomBorderColor
            style = Paint.Style.STROKE
            strokeWidth = borderStrokeWidth
        }

        canvas.drawRect(MARGIN_X, startY, MARGIN_X + CONTENT_WIDTH, startY + height, bgPaint)
        canvas.drawLine(MARGIN_X, startY, MARGIN_X + CONTENT_WIDTH, startY, topBorderPaint)
        canvas.drawLine(
            MARGIN_X,
            startY + height,
            MARGIN_X + CONTENT_WIDTH,
            startY + height,
            bottomBorderPaint
        )

        val textY = startY + (height / 2f) + (textSize * 0.36f)
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val receivePaint = createPaint(textSize, receiveColor, bold = true, align = Paint.Align.RIGHT)
        val sentPaint = createPaint(textSize, payColor, bold = true, align = Paint.Align.RIGHT)
        val netPaint = createPaint(
            textSize,
            balanceColor(netPaise),
            bold = true,
            align = Paint.Align.RIGHT
        )

        val receivedText = formatAmount(receivedPaise)
        val sentText = formatAmount(sentPaise)
        val netText = formatSignedAmount(netPaise)

        fitTextSize(receivePaint, receivedText, COL_RECEIVED_WIDTH - 10f, minSize = 6.5f)
        fitTextSize(sentPaint, sentText, COL_SENT_WIDTH - 10f, minSize = 6.5f)
        fitTextSize(netPaint, netText, COL_BALANCE_WIDTH - 10f, minSize = 6.5f)

        val maxLabelWidth = (COL_DATE_WIDTH + COL_DESC_WIDTH - 12f).coerceAtLeast(80f)
        val ellipsizedLabel = TextUtils.ellipsize(
            label,
            labelPaint,
            maxLabelWidth,
            TextUtils.TruncateAt.END
        ).toString()

        val col3RightX = MARGIN_X + COL_DATE_WIDTH + COL_DESC_WIDTH + COL_RECEIVED_WIDTH - 6f
        val col4RightX = col3RightX + COL_SENT_WIDTH
        val col5RightX = MARGIN_X + CONTENT_WIDTH - 6f

        canvas.drawText(ellipsizedLabel, MARGIN_X + 6f, textY, labelPaint)
        canvas.drawText(receivedText, col3RightX, textY, receivePaint)
        canvas.drawText(sentText, col4RightX, textY, sentPaint)
        canvas.drawText(netText, col5RightX, textY, netPaint)

        return startY + height
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int) {
        val lineY = PAGE_HEIGHT - MARGIN_BOTTOM - 16f
        val dividerPaint = Paint().apply {
            color = dividerColor
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, lineY, MARGIN_X + CONTENT_WIDTH, lineY, dividerPaint)

        val leftPaint = createPaint(8f, textSecondary)
        val rightPaint = createPaint(8f, textSecondary, align = Paint.Align.RIGHT)
        val textY = PAGE_HEIGHT - MARGIN_BOTTOM - 4f

        canvas.drawText(context.getString(R.string.header_app_title), MARGIN_X, textY, leftPaint)
        canvas.drawText(
            context.getString(R.string.pdf_page_number, pageNumber),
            MARGIN_X + CONTENT_WIDTH,
            textY,
            rightPaint
        )
    }

    private fun measureRowHeight(row: StatementRow): Float {
        val descLayout = buildDescriptionLayout(row.description)
        return maxOf(24f, descLayout.height + 12f)
    }

    private fun buildDescriptionLayout(description: String): StaticLayout {
        val text = description.ifBlank { context.getString(R.string.pdf_dash) }
        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 8.5f
        }
        val availableWidth = (COL_DESC_WIDTH - 12f).toInt().coerceAtLeast(40)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, descPaint, availableWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .setIncludePad(false)
            .build()
    }

    private fun createPaint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = Typeface.create(
                Typeface.DEFAULT,
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
        }
    }

    private fun fitTextSize(
        paint: Paint,
        text: String,
        maxWidth: Float,
        minSize: Float
    ) {
        while (paint.textSize > minSize && paint.measureText(text) > maxWidth) {
            paint.textSize -= 0.5f
        }
    }

    private fun balanceColor(balancePaise: Long): Int {
        return when {
            balancePaise > 0L -> receiveColor
            balancePaise < 0L -> payColor
            else -> textPrimary
        }
    }

    private fun formatAmount(amountPaise: Long): String {
        return DecimalFormat("₹#,##,##0.00").format(abs(amountPaise) / 100.0)
    }

    private fun formatSignedAmount(balancePaise: Long): String {
        val formatted = formatAmount(balancePaise)
        return when {
            balancePaise > 0L -> "+ $formatted"
            balancePaise < 0L -> "- $formatted"
            else -> formatted
        }
    }

    private data class SummaryCardData(
        val title: String,
        val value: String,
        val subtitle: String?,
        val bgColor: Int,
        val titleColor: Int,
        val valueColor: Int
    )
}

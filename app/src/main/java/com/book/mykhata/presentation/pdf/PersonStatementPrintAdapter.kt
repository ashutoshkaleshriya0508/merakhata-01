package com.book.mykhata.presentation.pdf

import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import com.book.mykhata.domain.usecase.transaction.PersonStatement
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Executors

class PersonStatementPrintAdapter(
    private val statement: PersonStatement,
    private val pdfGenerator: PersonStatementPdfGenerator,
    private val documentFileName: String
) : PrintDocumentAdapter() {

    private val ioExecutor = Executors.newSingleThreadExecutor()

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }

        val info = PrintDocumentInfo.Builder(documentFileName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()

        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback
    ) {
        ioExecutor.execute {
            if (cancellationSignal.isCanceled) {
                callback.onWriteCancelled()
                return@execute
            }

            try {
                FileOutputStream(destination.fileDescriptor).use { output ->
                    pdfGenerator.writeToStream(statement, output)
                }

                if (cancellationSignal.isCanceled) {
                    callback.onWriteCancelled()
                } else {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            } catch (e: IOException) {
                callback.onWriteFailed(e.message)
            }
        }
    }

    override fun onFinish() {
        ioExecutor.shutdownNow()
    }
}

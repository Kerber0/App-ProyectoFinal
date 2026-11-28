package com.example.grupodorna.core.security

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.grupodorna.data.local.PrivateDocumentCache
import com.example.grupodorna.domain.model.DocumentAccess
import com.example.grupodorna.domain.model.CachedDocument
import com.example.grupodorna.domain.model.DocumentOpenResult
import com.example.grupodorna.domain.repository.DocumentFiles
import java.io.File

/** Open only verified files; lifecycle owner must clear on logout/company/permissions and disposal. */
class PrivateDocumentOpener(context: Context) : DocumentFiles {
    private val app = context.applicationContext
    val cache = PrivateDocumentCache(File(app.cacheDir, "document_open"), File(app.cacheDir, "document_stage"))
    private val issued = mutableSetOf<Uri>()
    @Synchronized fun prepareView(document: CachedDocument, current: DocumentAccess?, authorized: Boolean = false): Intent? {
        val file = cache.fileForOpening(document, current, authorized) ?: return null
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.private_documents", file)
        issued.add(uri)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, document.mime).apply {
            clipData = ClipData.newRawUri("Documento", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    @Synchronized override fun open(document: CachedDocument, current: DocumentAccess?, authorized: Boolean): DocumentOpenResult {
        val intent = prepareView(document, current, authorized) ?: return DocumentOpenResult.UNAVAILABLE
        return try { app.startActivity(intent); DocumentOpenResult.OPENED }
        catch (_: ActivityNotFoundException) { revoke(intent.data!!); DocumentOpenResult.NO_COMPATIBLE_APP }
        catch (_: SecurityException) { revoke(intent.data!!); DocumentOpenResult.UNAVAILABLE }
    }
    @Synchronized fun prepareShare(document: CachedDocument, current: DocumentAccess?, authorized: Boolean = false): Intent? {
        val view = prepareView(document, current, authorized) ?: return null
        return Intent(Intent.ACTION_SEND).setType(document.mime).apply {
            putExtra(Intent.EXTRA_STREAM, view.data)
            clipData = view.clipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    @Synchronized override fun share(document: CachedDocument, current: DocumentAccess?, authorized: Boolean): DocumentOpenResult {
        val send = prepareShare(document, current, authorized) ?: return DocumentOpenResult.UNAVAILABLE
        return try {
            app.startActivity(Intent.createChooser(send, app.getString(com.example.grupodorna.R.string.documents_share_private)).apply {
                clipData = send.clipData
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
            DocumentOpenResult.OPENED
        } catch (_: ActivityNotFoundException) {
            revoke(send.clipData!!.getItemAt(0).uri); DocumentOpenResult.NO_COMPATIBLE_APP
        } catch (_: SecurityException) {
            revoke(send.clipData!!.getItemAt(0).uri); DocumentOpenResult.UNAVAILABLE
        }
    }
    private fun revoke(uri: Uri) {
        try {
            app.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            issued.remove(uri)
        } catch (_: RuntimeException) {
            // Keep the URI for a later cleanup attempt; deny all new openings meanwhile.
            cache.block()
        }
    }
    @Synchronized override fun clear() {
        issued.toList().forEach(::revoke)
        cache.clear()
        if (issued.isNotEmpty()) cache.block()
    }
}

package com.example.grupodorna.domain.model

/** Distinct contracts, never merged by numeric ID or inferred from filenames. */
enum class DocumentSource { WORK_DOCUMENTS, WORK_FILES, QUOTE_FILES }
fun CompanySession.documentSources(): Set<DocumentSource> = if (!canRead("EMPRESA") || !canRead("DOCUMENTOS")) emptySet() else buildSet {
    if (canRead("OBRAS")) { add(DocumentSource.WORK_DOCUMENTS); add(DocumentSource.WORK_FILES) }
    if (canRead("PRESUPUESTOS")) add(DocumentSource.QUOTE_FILES)
}
data class DocumentQuery(val context: DocumentContext, val page: Int = 0, val query: String = "",
    val order: WorkDocumentOrder = WorkDocumentOrder.ID_ASC)
data class DocumentContext(val companyId: Long, val source: DocumentSource, val resourceId: Long)
data class DocumentSummary(val context: DocumentContext, val id: Long, val name: String,
    val type: String?, val date: String)
enum class WorkDocumentOrder { ID_ASC, ID_DESC, NAME_ASC, NAME_DESC, DATE_ASC, DATE_DESC }
fun DocumentContext.isValid() = companyId > 0 && resourceId > 0 &&
    (source != DocumentSource.WORK_DOCUMENTS || companyId <= Int.MAX_VALUE && resourceId <= Int.MAX_VALUE)
fun DocumentSummary.matches(expected: DocumentContext) = expected.isValid() && context == expected && id > 0 &&
    if (context.source == DocumentSource.WORK_DOCUMENTS) id <= Int.MAX_VALUE
    else name.length <= 200 && type in setOf("application/pdf", "image/png", "image/jpeg")

/** Reuses the existing work projection; its parent must actually match the requested work. */
fun WorkDocument.asDocumentSummary(context: DocumentContext): DocumentSummary? =
    if (context.source == DocumentSource.WORK_DOCUMENTS && workId == context.resourceId)
        DocumentSummary(context, id, name, type, uploadedAt).takeIf { it.matches(context) } else null

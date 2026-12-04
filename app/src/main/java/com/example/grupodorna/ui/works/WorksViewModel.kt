package com.example.grupodorna.ui.works

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.DirectoryPage
import com.example.grupodorna.domain.model.ClientsQuery
import com.example.grupodorna.domain.model.ClientsResult
import com.example.grupodorna.domain.model.WorksQuery
import com.example.grupodorna.domain.model.validDocumentId
import com.example.grupodorna.domain.repository.ClientsRepository
import com.example.grupodorna.domain.repository.WorksRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WorksUiState(val context: CompanySession? = null,
    val list: WorksListState = WorksListState(status = DirectoryStatus.DENIED), val selected: Long? = null,
    val detail: WorkDetailState = WorkDetailState(), val contactRelationId: Long? = null,
    val contactDetail: WorkContactDetailState = WorkContactDetailState(),
    val observationId: Long? = null, val observation: ObservationDetailState = ObservationDetailState(), val appliedState: String = "", val appliedClient: Long? = null,
    val form: ObservationFormState? = null, val writeError: NetworkError? = null,
    val retryAfterSeconds: Long = 0, val writeConfirmation: ObservationFormMode? = null)

@HiltViewModel
class WorksViewModel constructor(
    private val repository: WorksRepository
) : ViewModel() {
    private var clientsRepository: ClientsRepository? = null

    @Inject
    constructor(
        repository: WorksRepository,
        clientsRepository: ClientsRepository
    ) : this(repository) {
        this.clientsRepository = clientsRepository
    }

    private var optionsJob: Job? = null
    private val state = MutableStateFlow(WorksUiState())
    val uiState = state.asStateFlow()
    private var observationJob: Job? = null
    private var observationVersion = 0L
    private var contactJob: Job? = null
    private var contactVersion = 0L
    private var epoch = 0L
    private var listVersion = 0L
    private var detailVersion = 0L
    private var listJob: Job? = null
    private var detailJob: Job? = null
    private var debounce: Job? = null
    private val pages = mutableMapOf<String, Job>()
    private val pageVersions = mutableMapOf<String, Long>()
    private var writeJob: Job? = null
    private var writeVersion = 0L
    private var cooldownJob: Job? = null
    private var cooldownSeconds = 0L
    // IDs only, never draft text. Kept across back/context changes for this ViewModel lifetime.
    private val uncertainWrites = mutableSetOf<Triple<Long, Long, Long>>()
    val writesAvailable: Boolean get() = repository.writesAvailable

    fun canWriteObservations(): Boolean = state.value.context?.let {
        it.canRead("EMPRESA") && it.canRead("OBRAS") && it.canRead("OBSERVACIONES") &&
            it.canWrite("OBRAS") && it.canWrite("OBSERVACIONES")
    } == true
    private fun writeKey() = state.value.context?.let { context -> state.value.selected?.let {
        Triple(context.user.id, context.company.id, it)
    } }
    fun openObservationForm(mode: ObservationFormMode) {
        val current = state.value
        if (!canWriteObservations() || !writesAvailable || current.form != null ||
            current.selected == null || current.detail.status != DirectoryStatus.DATA) return
        if (mode == ObservationFormMode.RESOLVE && (current.observation.status != DirectoryStatus.DATA ||
            current.observation.detail?.summary?.state != "ABIERTA" || current.observationId == null)) return
        if (mode == ObservationFormMode.CREATE && current.observationId != null) return
        state.value = current.copy(form = ObservationFormState(mode, submission =
            if (writeKey() in uncertainWrites) ObservationSubmission.UNCERTAIN else ObservationSubmission.EDITING),
            writeError = null, retryAfterSeconds = cooldownSeconds, writeConfirmation = null)
    }
    fun editObservation(value: String) {
        if (!canWriteObservations()) return
        state.value = state.value.copy(form = state.value.form?.edit(value), writeError = null)
    }
    fun submitObservation(online: Boolean) {
        val current = state.value
        val context = current.context ?: return
        val work = current.selected ?: return
        val form = current.form ?: return
        val key = writeKey() ?: return
        if (!online || !writesAvailable || !canWriteObservations() || cooldownSeconds > 0 ||
            key in uncertainWrites || !form.editable || writeJob?.isActive == true ||
            current.detail.status != DirectoryStatus.DATA) return
        val id = current.observationId
        if (form.mode == ObservationFormMode.RESOLVE && (id == null ||
            current.observation.detail?.summary?.state != "ABIERTA" || current.observation.status != DirectoryStatus.DATA)) return
        val sending = form.beginSubmission()
        state.value = current.copy(form = sending, writeError = null, writeConfirmation = null)
        if (sending.submission != ObservationSubmission.SUBMITTING) return
        uncertainWrites.add(key)
        val version = ++writeVersion; val generation = epoch
        writeJob = viewModelScope.launch {
            val result = safely {
                if (form.mode == ObservationFormMode.CREATE) repository.createObservation(context.company.id, work, form.text)
                else repository.resolveObservation(context.company.id, work, id!!, form.text)
            }
            if (version != writeVersion || generation != epoch || state.value.context != context ||
                state.value.selected != work) return@launch
            when (result) {
                is ApiResult.Success -> {
                    val value = result.data
                    if (value.summary.workId != work || (id != null && value.summary.id != id) ||
                        value.summary.state != if (form.mode == ObservationFormMode.CREATE) "ABIERTA" else "RESUELTA") {
                        state.value = state.value.copy(form = sending.finish(false),
                            writeError = NetworkError(NetworkError.Kind.INVALID_RESPONSE))
                        return@launch
                    }
                    uncertainWrites.remove(key)
                    cancelObservation()
                    state.value = state.value.copy(form = null, writeError = null,
                        observationId = value.summary.id, observation = ObservationDetailState(DirectoryStatus.DATA, value),
                        writeConfirmation = form.mode)
                    refreshObservations()
                }
                is ApiResult.Failure -> {
                    val error = result.error
                    val rejected = error.httpStatus in setOf(400, 401, 403, 404, 409, 413, 429) ||
                        error.kind == NetworkError.Kind.NOT_CONFIGURED
                    if (rejected) uncertainWrites.remove(key)
                    if (restrict(error, false)) return@launch
                    if (error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND) || error.httpStatus == 409) {
                        state.value = state.value.copy(form = null, writeError = error,
                            observation = ObservationDetailState(if (error.httpStatus == 409) DirectoryStatus.PENDING else DirectoryStatus.DENIED))
                        refreshObservations()
                        if (error.httpStatus == 409 && state.value.observationId != null) reloadObservation()
                    } else {
                        state.value = state.value.copy(form = sending.finish(false, rejected), writeError = error)
                        if (error.kind == NetworkError.Kind.RATE_LIMITED) {
                            cooldownSeconds = error.retryAfterSeconds ?: 60
                            state.value = state.value.copy(retryAfterSeconds = cooldownSeconds)
                            cooldownJob?.cancel()
                            cooldownJob = viewModelScope.launch {
                                delay(cooldownSeconds.coerceAtMost(Long.MAX_VALUE / 1000) * 1000)
                                cooldownSeconds = 0; state.value = state.value.copy(retryAfterSeconds = 0)
                            }
                        }
                    }
                }
                ApiResult.NoContent -> state.value = state.value.copy(form = sending.finish(false),
                    writeError = NetworkError(NetworkError.Kind.INVALID_RESPONSE))
            }
        }
    }
    private fun refreshObservations() {
        pages.remove(WorkRelation.OBSERVATIONS.name)?.cancel()
        pageVersions[WorkRelation.OBSERVATIONS.name] = (pageVersions[WorkRelation.OBSERVATIONS.name] ?: 0) + 1
        state.value = state.value.copy(detail = state.value.detail.copy(relations = state.value.detail.relations.copy(
            observations = WorkRelatedPage(status = DirectoryStatus.PENDING))))
        relation(WorkRelation.OBSERVATIONS, 0)
    }
    private fun cancelWrite() {
        writeVersion++; writeJob?.cancel(); writeJob = null
        state.value = state.value.copy(form = null, writeError = null, writeConfirmation = null)
    }

    fun setContext(company: CompanySession?, authenticated: Boolean) {
        val next = company?.takeIf { authenticated && it.canRead("EMPRESA") && it.canRead("OBRAS") }
        val previous = state.value
        if (previous.context == next) return
        invalidate()
        val same = next != null && previous.context?.let { it.user.id == next.user.id && it.company.id == next.company.id } == true
        state.value = if (same) previous.copy(context = next, form = null, writeError = null,
            writeConfirmation = null,
            contactRelationId = null, contactDetail = WorkContactDetailState(),
            observationId = null, observation = ObservationDetailState(),
            list = previous.list.let { if (it.status == DirectoryStatus.LOADING) it.copy(status = DirectoryStatus.PENDING,
                isSearchPending = false, rows = emptyList(), hasNext = false) else it },
            detail = previous.detail.copy(contacts = WorkContactsState(), relations = WorkRelationsState()))
        else WorksUiState(context = next, list = WorksListState(status = if (next == null) DirectoryStatus.DENIED else DirectoryStatus.PENDING))
        if (next != null && next.canRead("CLIENTES")) {
            loadClientOptions(next, epoch)
        } else {
            state.value = state.value.copy(list = state.value.list.copy(clientOptions = emptyList()))
        }
        if (same && state.value.selected != null) {
            if (state.value.detail.status == DirectoryStatus.DATA) loadSections() else reloadDetail()
        }
    }
    fun activate() { if (state.value.list.status == DirectoryStatus.PENDING) reload() }
    fun query(value: String) {
        if (state.value.context == null || value.length > 100 || value == state.value.list.query) return
        listVersion++; listJob?.cancel(); debounce?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(query = value, page = 0,
            rows = emptyList(), hasNext = false, status = DirectoryStatus.LOADING, isSearchPending = true))
        debounce = viewModelScope.launch { delay(350); loadList() }
    }
    fun order(value: DirectoryOrder) {
        if (state.value.context == null || value == state.value.list.order) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(list = state.value.list.copy(order = value, page = 0)); reload()
    }
    fun stateFilter(value: String) {
        if (state.value.context == null || value.length > 300) return
        updateFilterDraft(state.value.list.copy(stateFilter = value))
    }
    fun clientFilter(value: String) {
        if (state.value.context == null) return
        updateFilterDraft(state.value.list.copy(clientFilter = value))
    }
    private fun updateFilterDraft(draft: WorksListState) {
        val current = state.value
        val pending = draft.stateFilter != current.appliedState || !validDocumentId(draft.clientFilter) ||
            draft.clientFilter.toLongOrNull() != current.appliedClient
        state.value = current.copy(list = draft.copy(filtersPending = pending))
    }
    fun applyFilters() {
        if (state.value.context == null) return
        val list = state.value.list
        val client = list.clientFilter.takeIf(String::isNotEmpty)?.toLongOrNull()
        if (list.stateFilter.length > 300 || (list.clientFilter.isNotEmpty() &&
            (list.clientFilter.any { it !in '0'..'9' } || client == null || client !in 1..Int.MAX_VALUE.toLong()))) return
        listVersion++; listJob?.cancel()
        state.value = state.value.copy(appliedState = list.stateFilter, appliedClient = client,
            list = list.copy(page = 0, filtersPending = false)); reload()
    }
    fun clearFilters() {
        if (state.value.context == null) return
        state.value = state.value.copy(list = state.value.list.copy(stateFilter = "", clientFilter = "")); applyFilters()
    }
    fun page(value: Int) {
        val list = state.value.list
        if (value !in 0..100000 || value == list.page || list.status !in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY) ||
            (value > list.page && !list.hasNext)) return
        state.value = state.value.copy(list = list.copy(page = value)); reload()
    }
    fun reload() { debounce?.cancel(); loadList() }
    private fun loadList() {
        val current = state.value
        val context = current.context ?: return
        if (listJob?.isActive == true && current.list.status == DirectoryStatus.LOADING) return
        listJob?.cancel(); val version = ++listVersion; val generation = epoch
        val query = WorksQuery(context.company.id, current.list.page, current.list.query,
            current.list.order == DirectoryOrder.CODE_ASC, current.appliedState, current.appliedClient)
        state.value = current.copy(list = current.list.copy(status = DirectoryStatus.LOADING,
            rows = emptyList(), hasNext = false, isSearchPending = false))
        listJob = viewModelScope.launch {
            val result = safely { repository.list(query) }
            if (version != listVersion || generation != epoch) return@launch
            val list = state.value.list
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(list = list.copy(
                    status = if (result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    rows = result.data.items, page = result.data.page, hasNext = result.data.hasNext))
                is ApiResult.Failure -> if (!restrict(result.error, true)) state.value = state.value.copy(
                    list = list.copy(status = status(result.error), rows = emptyList(), hasNext = false))
                ApiResult.NoContent -> state.value = state.value.copy(list = list.copy(status = DirectoryStatus.ERROR, rows = emptyList()))
            }
        }
    }
    private fun loadClientOptions(context: CompanySession, expectedEpoch: Long) {
        val clientsRepo = clientsRepository ?: return
        optionsJob?.cancel()
        optionsJob = viewModelScope.launch {
            val result = try { clientsRepo.list(ClientsQuery(context.company.id, page = 0)) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { null }
            if (expectedEpoch != epoch || state.value.context != context) return@launch
            if (result is ClientsResult.Data) {
                val options = result.value.items.mapNotNull { client ->
                    client.name?.takeIf { it.isNotBlank() }?.let { client.id to it }
                }
                state.value = state.value.copy(list = state.value.list.copy(clientOptions = options))
            }
        }
    }
    fun open(work: Long) {
        if (state.value.context == null || state.value.list.status != DirectoryStatus.DATA ||
            state.value.list.rows.none { it.id == work } || state.value.selected == work) return
        cancelDetail()
        state.value = state.value.copy(selected = work, detail = WorkDetailState()); reloadDetail()
    }
    fun openObservation(id: Long) {
        val current = state.value
        if (current.form != null || current.context?.canRead("OBSERVACIONES") != true || current.detail.status != DirectoryStatus.DATA ||
            current.detail.relations.observations.status != DirectoryStatus.DATA ||
            current.detail.relations.observations.rows.none { it.id == id && it.workId == current.selected } ||
            current.observationId == id) return
        cancelObservation()
        state.value = current.copy(observationId = id, observation = ObservationDetailState(),
            writeError = null, writeConfirmation = null)
        reloadObservation()
    }
    fun openContact(relation: Long) {
        val current = state.value
        val isResponsible = current.detail.detail?.responsableContactoRelacionId == relation
        if (current.form != null || current.observationId != null || current.context?.canRead("CLIENTES") != true ||
            current.detail.status != DirectoryStatus.DATA ||
            (!isResponsible && (current.detail.contacts.status != DirectoryStatus.DATA || current.detail.contacts.entries.none { it.id == relation })) ||
            current.contactRelationId == relation) return
        cancelContact()
        state.value = current.copy(contactRelationId = relation, contactDetail = WorkContactDetailState())
        reloadContact()
    }
    fun reloadContact() {
        val current = state.value
        val context = current.context ?: return
        val work = current.selected ?: return
        val relation = current.contactRelationId ?: return
        if (!context.canRead("CLIENTES") || current.detail.status != DirectoryStatus.DATA || contactJob?.isActive == true) return
        cancelContact(); val version = contactVersion; val generation = epoch; val workVersion = detailVersion
        state.value = current.copy(contactDetail = WorkContactDetailState(DirectoryStatus.LOADING))
        contactJob = viewModelScope.launch {
            val result = safely { repository.contact(context.company.id, work, relation) }
            if (generation != epoch || version != contactVersion || workVersion != detailVersion ||
                state.value.selected != work || state.value.contactRelationId != relation) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(contactDetail =
                    if (result.data.id == relation) WorkContactDetailState(DirectoryStatus.DATA, result.data)
                    else WorkContactDetailState(DirectoryStatus.ERROR))
                is ApiResult.Failure -> if (!restrict(result.error, false)) state.value = state.value.copy(
                    contactDetail = WorkContactDetailState(status(result.error)))
                ApiResult.NoContent -> state.value = state.value.copy(
                    contactDetail = WorkContactDetailState(DirectoryStatus.ERROR))
            }
        }
    }
    private fun cancelContact() { contactVersion++; contactJob?.cancel(); contactJob = null }
    fun reloadObservation() {
        val current = state.value
        val context = current.context ?: return
        val work = current.selected ?: return
        val id = current.observationId ?: return
        if (!context.canRead("OBSERVACIONES") || current.detail.status != DirectoryStatus.DATA || observationJob?.isActive == true) return
        cancelObservation(); val version = observationVersion; val generation = epoch; val workVersion = detailVersion
        state.value = current.copy(observation = ObservationDetailState(DirectoryStatus.LOADING))
        observationJob = viewModelScope.launch {
            val result = safely { repository.observation(context.company.id, work, id) }
            if (generation != epoch || version != observationVersion || workVersion != detailVersion ||
                state.value.selected != work || state.value.observationId != id) return@launch
            when (result) {
                is ApiResult.Success -> state.value = state.value.copy(observation =
                    if (result.data.summary.id == id && result.data.summary.workId == work)
                        ObservationDetailState(DirectoryStatus.DATA, result.data)
                    else ObservationDetailState(DirectoryStatus.ERROR))
                is ApiResult.Failure -> if (!restrict(result.error, false)) {
                    val denied = result.error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND)
                    state.value = state.value.copy(observation = ObservationDetailState(status(result.error)),
                        detail = if (denied) state.value.detail.copy(relations = state.value.detail.relations.copy(
                            observations = WorkRelatedPage(status = DirectoryStatus.PENDING))) else state.value.detail)
                }
                ApiResult.NoContent -> state.value = state.value.copy(observation = ObservationDetailState(DirectoryStatus.ERROR))
            }
        }
    }
    private fun cancelObservation() { observationVersion++; observationJob?.cancel(); observationJob = null }
    fun back(): Boolean {
        if (state.value.form != null) {
            val uncertain = state.value.form?.submission in setOf(ObservationSubmission.SUBMITTING, ObservationSubmission.UNCERTAIN)
            cancelWrite()
            if (uncertain) {
                refreshObservations()
                if (state.value.observationId != null) reloadObservation()
            }
            return true
        }
        if (state.value.observationId != null) {
            cancelObservation(); state.value = state.value.copy(observationId = null, observation = ObservationDetailState())
            if (state.value.detail.relations.observations.status == DirectoryStatus.PENDING) relation(WorkRelation.OBSERVATIONS, 0)
            return true
        }
        if (state.value.contactRelationId != null) {
            cancelContact(); state.value = state.value.copy(
                contactRelationId = null, contactDetail = WorkContactDetailState())
            return true
        }
        if (state.value.selected == null) return false
        cancelDetail(); state.value = state.value.copy(selected = null, detail = WorkDetailState())
        activate(); return true
    }
    fun reloadDetail() {
        val context = state.value.context ?: return
        val work = state.value.selected ?: return
        if (detailJob?.isActive == true && state.value.detail.status == DirectoryStatus.LOADING) return
        cancelDetail(); val version = detailVersion; val generation = epoch
        state.value = state.value.copy(detail = WorkDetailState(status = DirectoryStatus.LOADING))
        detailJob = viewModelScope.launch {
            val result = safely { repository.detail(context.company.id, work) }
            if (version != detailVersion || generation != epoch) return@launch
            when (result) {
                is ApiResult.Success -> {
                    if (result.data.id != work) {
                        state.value = state.value.copy(detail = WorkDetailState(status = DirectoryStatus.ERROR)); return@launch
                    }
                    state.value = state.value.copy(detail = WorkDetailState(DirectoryStatus.DATA, result.data)); loadSections()
                }
                is ApiResult.Failure -> if (!restrict(result.error, false)) {
                    state.value = state.value.copy(detail = WorkDetailState(status = status(result.error)),
                        list = if (result.error.kind in setOf(NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))
                            state.value.list.copy(status = DirectoryStatus.PENDING, rows = emptyList(), hasNext = false) else state.value.list)
                }
                ApiResult.NoContent -> state.value = state.value.copy(detail = WorkDetailState(status = DirectoryStatus.ERROR))
            }
        }
    }
    private fun loadSections() { contacts(0); relation(WorkRelation.QUOTES, 0); relation(WorkRelation.DOCUMENTS, 0); relation(WorkRelation.OBSERVATIONS, 0) }
    fun contacts(page: Int = state.value.detail.contacts.page) {
        val old = state.value.detail.contacts
        loadPage("contacts", page, old.page, old.hasNext, state.value.context?.canRead("CLIENTES") == true,
            repository::contacts) { status, rows, index, next ->
            state.value = state.value.copy(detail = state.value.detail.copy(contacts = WorkContactsState(status, rows, index, next)))
        }
    }
    fun retryRelation(kind: WorkRelation) {
        val current = state.value.detail.relations
        relation(kind, when (kind) { WorkRelation.QUOTES -> current.quotes.page
            WorkRelation.DOCUMENTS -> current.documents.page; WorkRelation.OBSERVATIONS -> current.observations.page })
    }
    fun relation(kind: WorkRelation, page: Int) {
        val current = state.value.detail.relations
        val context = state.value.context ?: return
        when (kind) {
            WorkRelation.QUOTES -> loadPage(kind.name, page, current.quotes.page, current.quotes.hasNext,
                context.canRead("PRESUPUESTOS"), repository::quotes) { status, rows, index, next ->
                state.value = state.value.copy(detail = state.value.detail.copy(relations = state.value.detail.relations.copy(
                    quotes = WorkRelatedPage(status, rows, index, next)))) }
            WorkRelation.DOCUMENTS -> loadPage(kind.name, page, current.documents.page, current.documents.hasNext,
                context.canRead("DOCUMENTOS"), repository::documents) { status, rows, index, next ->
                state.value = state.value.copy(detail = state.value.detail.copy(relations = state.value.detail.relations.copy(
                    documents = WorkRelatedPage(status, rows, index, next)))) }
            WorkRelation.OBSERVATIONS -> loadPage(kind.name, page, current.observations.page, current.observations.hasNext,
                context.canRead("OBSERVACIONES"), repository::observations) { status, rows, index, next ->
                state.value = state.value.copy(detail = state.value.detail.copy(relations = state.value.detail.relations.copy(
                    observations = WorkRelatedPage(status, rows, index, next)))) }
        }
    }
    private fun <T> loadPage(key: String, page: Int, oldPage: Int, hasNext: Boolean, authorized: Boolean,
        fetch: suspend (Long, Long, Int) -> ApiResult<DirectoryPage<T>>,
        update: (DirectoryStatus, List<T>, Int, Boolean) -> Unit
    ) {
        val context = state.value.context ?: return
        val work = state.value.selected ?: return
        if (state.value.detail.status != DirectoryStatus.DATA || page !in 0..100000) return
        if (!authorized) { update(DirectoryStatus.DENIED, emptyList(), 0, false); return }
        if (pages[key]?.isActive == true || (page > oldPage && !hasNext)) return
        val generation = epoch; val version = detailVersion
        val pageVersion = (pageVersions[key] ?: 0) + 1
        pageVersions[key] = pageVersion
        update(DirectoryStatus.LOADING, emptyList(), page, false)
        pages[key] = viewModelScope.launch {
            val result = safely { fetch(context.company.id, work, page) }
            if (generation != epoch || version != detailVersion || pageVersions[key] != pageVersion || state.value.selected != work) return@launch
            when (result) {
                is ApiResult.Success -> update(if (result.data.items.isEmpty()) DirectoryStatus.EMPTY else DirectoryStatus.DATA,
                    result.data.items, result.data.page, result.data.hasNext)
                is ApiResult.Failure -> if (!restrict(result.error, false)) update(status(result.error), emptyList(), page, false)
                ApiResult.NoContent -> update(DirectoryStatus.ERROR, emptyList(), page, false)
            }
        }
    }
    private fun restrict(error: NetworkError, entireModule: Boolean): Boolean {
        if (error.kind == NetworkError.Kind.UNAUTHORIZED || (entireModule && error.kind in setOf(
                NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND))) {
            invalidate(); state.value = WorksUiState(context = state.value.context); return true
        }
        return false
    }
    private fun cancelDetail() { cancelWrite(); cancelObservation(); cancelContact(); state.value = state.value.copy(
        contactRelationId = null, contactDetail = WorkContactDetailState(),
        observationId = null, observation = ObservationDetailState()); detailVersion++; detailJob?.cancel(); pages.values.forEach { it.cancel() }; pages.clear() }
    private fun invalidate() { epoch++; listVersion++; listJob?.cancel(); debounce?.cancel(); optionsJob?.cancel(); optionsJob = null; cancelDetail() }
    private fun status(error: NetworkError) = when (error.kind) {
        NetworkError.Kind.UNAUTHORIZED, NetworkError.Kind.FORBIDDEN, NetworkError.Kind.NOT_FOUND -> DirectoryStatus.DENIED
        NetworkError.Kind.NOT_CONFIGURED -> DirectoryStatus.PENDING
        else -> DirectoryStatus.ERROR
    }
    private suspend fun <T> safely(block: suspend () -> ApiResult<T>): ApiResult<T> = try { block() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { ApiResult.Failure(NetworkError(NetworkError.Kind.UNEXPECTED)) }
}

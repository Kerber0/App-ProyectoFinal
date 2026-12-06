package com.example.grupodorna.ui.works

enum class ObservationFormMode { CREATE, RESOLVE }
typealias ObservationTextError = com.example.grupodorna.domain.model.ObservationTextError
fun validateObservationText(text: String) = com.example.grupodorna.domain.model.validateObservationText(text)
enum class ObservationSubmission { EDITING, SUBMITTING, UNCERTAIN, COMPLETE }

/** In-memory draft only: no SavedState, persistence, network or automatic retry. */
data class ObservationFormState(
    val mode: ObservationFormMode,
    val text: String = "",
    val attempted: Boolean = false,
    val submission: ObservationSubmission = ObservationSubmission.EDITING,
) {
    val error: ObservationTextError? get() = validateObservationText(text)
    val editable: Boolean get() = submission == ObservationSubmission.EDITING
    fun edit(value: String) = if (editable) copy(text = value) else this

    /** The owner must commit this transition before invoking its future write callback. */
    fun beginSubmission(): ObservationFormState = if (editable && error == null)
        copy(attempted = true, submission = ObservationSubmission.SUBMITTING)
    else copy(attempted = true)

    /** Only a confirmed rejection allows editing/retry. Ambiguous outcomes stay locked. */
    fun finish(confirmedSuccess: Boolean, confirmedRejection: Boolean = false): ObservationFormState {
        if (submission != ObservationSubmission.SUBMITTING) return this
        return when {
            confirmedSuccess -> copy(text = "", submission = ObservationSubmission.COMPLETE)
            confirmedRejection -> copy(submission = ObservationSubmission.EDITING)
            else -> copy(submission = ObservationSubmission.UNCERTAIN)
        }
    }

    override fun toString() = "ObservationFormState(mode=$mode, submission=$submission, text=[REDACTED])"
}

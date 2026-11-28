package com.example.grupodorna.core.ui

import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.domain.model.AuthFailure
import com.example.grupodorna.domain.model.SessionState

enum class DornaUiStatus {
    PENDING, LOADING, SUCCESS, EMPTY, ERROR, OFFLINE, REFRESHING, UNAUTHORIZED, SESSION_EXPIRED
}

/** A projection of owner state, never an authorization source or another state holder. */
data class DornaUiSemantics(val status: DornaUiStatus, val content: DirectoryStatus) {
    val canShowRows: Boolean get() = content == DirectoryStatus.DATA &&
        status in setOf(DornaUiStatus.SUCCESS, DornaUiStatus.OFFLINE)
}

fun DirectoryStatus.uiSemantics(
    session: SessionState = SessionState.SIGNED_IN,
    sessionFailure: AuthFailure? = null,
    offlineCopy: Boolean = false,
    refreshing: Boolean = false
): DornaUiSemantics {
    if (session == SessionState.CHECKING) return DornaUiSemantics(DornaUiStatus.LOADING, DirectoryStatus.LOADING)
    if (session == SessionState.SIGNED_OUT) return DornaUiSemantics(
        if (sessionFailure == AuthFailure.SESSION_EXPIRED) DornaUiStatus.SESSION_EXPIRED else DornaUiStatus.UNAUTHORIZED,
        DirectoryStatus.DENIED)
    val status = when (this) {
        DirectoryStatus.PENDING -> DornaUiStatus.PENDING
        DirectoryStatus.DENIED -> DornaUiStatus.UNAUTHORIZED
        DirectoryStatus.LOADING -> if (refreshing) DornaUiStatus.REFRESHING else DornaUiStatus.LOADING
        DirectoryStatus.ERROR -> DornaUiStatus.ERROR
        DirectoryStatus.DATA -> if (offlineCopy) DornaUiStatus.OFFLINE else DornaUiStatus.SUCCESS
        DirectoryStatus.EMPTY -> if (offlineCopy) DornaUiStatus.OFFLINE else DornaUiStatus.EMPTY
    }
    return DornaUiSemantics(status, this)
}

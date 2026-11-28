package com.example.grupodorna.domain.repository

/** Process-local monotonic time of permission confirmation, never a server timestamp or disk authority. */
fun interface SessionAuthorizationClock { fun elapsedMillis(): Long }

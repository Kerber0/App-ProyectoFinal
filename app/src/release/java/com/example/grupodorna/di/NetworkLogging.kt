package com.example.grupodorna.di

import okhttp3.OkHttpClient

internal object NetworkLogging {
    fun install(builder: OkHttpClient.Builder) = Unit
}

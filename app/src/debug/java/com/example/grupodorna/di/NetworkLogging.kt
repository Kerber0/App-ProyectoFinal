package com.example.grupodorna.di

import android.util.Log
import com.example.grupodorna.data.remote.interceptor.NetworkDiagnosticsInterceptor
import okhttp3.OkHttpClient

internal object NetworkLogging {
    fun install(builder: OkHttpClient.Builder) {
        builder.addInterceptor(NetworkDiagnosticsInterceptor { Log.d("DornaNetwork", it) })
    }
}

package cl.uc.cimuce.data.remote

import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor

/** Solo en debug: registra en logcat cada request/response (método, URL, código y tiempo). */
internal fun interceptoresDeDepuracion(): List<Interceptor> =
    listOf(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })

package cl.uc.cimuce.data.remote

import okhttp3.Interceptor

/** En release no se registra el tráfico de red (el logging-interceptor ni siquiera se incluye). */
internal fun interceptoresDeDepuracion(): List<Interceptor> = emptyList()

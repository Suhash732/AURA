package com.aura.ai.network

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.ConnectException
import java.net.SocketException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import com.google.gson.JsonSyntaxException

enum class NetworkErrorCategory {
    TIMEOUT,
    CONNECTION_FAILED,
    CONNECTION_RESET,
    HTTP_ERROR,
    BAD_RESPONSE,
    PARSING_ERROR,
    CANCELLED,
    BACKEND_ERROR,
    CONFIGURATION_ERROR,
    UNKNOWN
}

object NetworkErrorClassifier {
    fun classify(error: Throwable): NetworkErrorCategory {
        return when (error) {
            is SocketTimeoutException -> NetworkErrorCategory.TIMEOUT
            is ConnectException, is UnknownHostException -> NetworkErrorCategory.CONNECTION_FAILED
            is SocketException -> NetworkErrorCategory.CONNECTION_RESET
            is HttpException -> {
                when (error.code()) {
                    in 500..599 -> NetworkErrorCategory.BACKEND_ERROR
                    404 -> NetworkErrorCategory.CONFIGURATION_ERROR
                    else -> NetworkErrorCategory.HTTP_ERROR
                }
            }
            is JsonSyntaxException -> NetworkErrorCategory.PARSING_ERROR
            is CancellationException -> NetworkErrorCategory.CANCELLED
            is IOException -> NetworkErrorCategory.CONNECTION_FAILED
            else -> NetworkErrorCategory.UNKNOWN
        }
    }
}

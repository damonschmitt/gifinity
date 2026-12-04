package com.gifinity.domain.model

sealed class GifError(cause: Throwable? = null) : Exception(cause) {
    class NoInternet(cause: Throwable? = null) : GifError(cause)
    class Api(val code: Int, cause: Throwable? = null) : GifError(cause)
    class Unknown(cause: Throwable? = null) : GifError(cause)
}

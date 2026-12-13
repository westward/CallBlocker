package ua.cv.westward.blocker.utils

/**
 * Short one-line description instead of a stack trace, like "(IOException) disk full"
 */
val Throwable.brief: String
    get() = "(${javaClass.simpleName}) ${message ?: cause}"

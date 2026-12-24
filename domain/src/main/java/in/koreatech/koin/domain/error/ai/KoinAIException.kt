package `in`.koreatech.koin.domain.error.ai

import `in`.koreatech.koin.domain.error.KoinErrorException

sealed class KoinAIException : KoinErrorException() {
    class DeviceNotSupportedException : KoinAIException()
    class ModelFileNotFoundException : KoinAIException()
    class DataForSummaryNotFoundException : KoinAIException()
}

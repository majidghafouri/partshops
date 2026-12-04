package ir.partshops.nativeapp.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class ApiException(
    val status: Int,
    override val message: String,
    val field: String? = null,
) : Exception(message)

private val errorJson = kotlinx.serialization.json.Json {
    ignoreUnknownKeys = true
    isLenient = true
}

fun HttpException.toApiException(): ApiException {
    val raw = runCatching { response()?.errorBody()?.string() }.getOrNull()
    val parsed = runCatching {
        raw?.let { errorJson.decodeFromString<ApiError>(it) }
    }.getOrNull()

    val fallback = when (code()) {
        400 -> "درخواست نامعتبر است"
        401 -> "ابتدا وارد شوید"
        403 -> "دسترسی غیرمجاز"
        404 -> "موردی یافت نشد"
        409 -> "این اطلاعات قبلاً ثبت شده است"
        429 -> "کمی بعد دوباره تلاش کنید"
        in 500..599 -> "خطای سرور رخ داد"
        else -> "درخواست انجام نشد"
    }
    return ApiException(code(), parsed?.error ?: fallback, parsed?.field)
}

suspend fun <T> apiCall(block: suspend () -> T): T {
    return try {
        block()
    } catch (error: HttpException) {
        throw error.toApiException()
    } catch (error: IOException) {
        throw ApiException(
            0,
            "ارتباط با سرور برقرار نشد. اتصال اینترنت را بررسی کنید."
        )
    } catch (error: CancellationException) {
        throw error
    } catch (error: ApiException) {
        throw error
    } catch (error: Exception) {
        throw ApiException(0, error.message ?: "خطای غیرمنتظره رخ داد")
    }
}

fun Throwable.userMessage(): String =
    (this as? ApiException)?.message ?: message ?: "خطای غیرمنتظره رخ داد"

fun Throwable.isUnauthorized(): Boolean =
    (this as? ApiException)?.status == 401

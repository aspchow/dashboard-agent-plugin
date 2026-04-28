package com.phonepe.plugin.data

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/**
 * Concrete GitLab API implementation using Ktor + kotlinx.serialization.
 *
 * Registered as an application-level IntelliJ service — the HttpClient
 * is created once and reused across the entire plugin lifecycle.
 */
@Service(Service.Level.APP)
class GitLabApiImpl : GitLabApi {

    private val log = logger<GitLabApiImpl>()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = HttpClient(CIO) {
        engine {
            https {
                trustManager = @Suppress("CustomX509TrustManager")
                object : javax.net.ssl.X509TrustManager {
                    @Suppress("TrustAllX509TrustManager")
                    override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>?, authType: String?) {}
                    @Suppress("TrustAllX509TrustManager")
                    override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = emptyArray()
                }
            }
        }
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 10_000
        }
    }

    override fun fetchMrChanges(token: String, projectPath: String, mrIid: Int): Result<MrWithChanges> {
        val settings = com.phonepe.plugin.settings.DashboardSettings.getInstance()
        val baseUrl = settings.state.gitlabBaseUrl.lines().first().trim().trimEnd('/')
        return runCatching {
            runBlocking {
                require(token.isNotBlank()) { "GitLab private token is not configured" }

                val encodedPath = projectPath.trim().encodeURLPathPart()
                val fullUrl = "$baseUrl/api/v4/projects/$encodedPath/merge_requests/$mrIid/changes"
                log.info("GitLab GET $fullUrl")

                val response = client.get(fullUrl) {
                    header("PRIVATE-TOKEN", token)
                    header("Accept", "application/json")
                }
                if (!response.status.isSuccess()) {
                    val body = response.body<String>()
                    error("HTTP ${response.status.value}: ${body.take(500)}")
                }
                response.body<MrWithChanges>()
            }
        }.onFailure { ex ->
            log.error("fetchMrChanges failed: ${ex::class.simpleName}: ${ex.message}", ex)
        }.fold(
            onSuccess = { Result.success(it) },
            onFailure = { ex ->
                Result.failure(Exception("${ex::class.simpleName}: ${ex.message ?: "No details available"}", ex))
            }
        )
    }

    companion object {
        fun getInstance(): GitLabApiImpl = service()
    }
}

package com.bobrdobr.vpn.tv

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.bobrdobr.vpn.config.ConfigValidator
import com.bobrdobr.vpn.config.ValidationResult
import com.bobrdobr.vpn.ui.model.ServerProfile
import com.bobrdobr.vpn.ui.viewmodel.MainViewModel
import org.bobrdobr.vpn.core.model.VpnProtocol
import org.json.JSONObject

/**
 * Validates and applies payloads received from the phone via [LocalImportServer] on Android TV.
 * Safely dispatches ViewModel updates onto the main thread.
 */
object LanImportHandler {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun handle(
        context: Context,
        viewModel: MainViewModel,
        payload: LanImportPayload
    ): Result<String> {
        return when (payload) {
            is LanImportPayload.Subscription -> {
                val url = payload.url.trim()
                if (!url.startsWith("http://", ignoreCase = true) &&
                    !url.startsWith("https://", ignoreCase = true)
                ) {
                    return Result.failure(IllegalArgumentException("Ссылка должна начинаться с http:// или https://"))
                }
                mainHandler.post {
                    viewModel.refreshSubscription(context, url)
                }
                Result.success("Подписка получена! Идёт обновление на ТВ…")
            }

            is LanImportPayload.AmneziaWg -> {
                when (val v = ConfigValidator.validateAwg(payload.configText)) {
                    is ValidationResult.SuccessAwg -> {
                        val server = ServerProfile(
                            id = "custom-awg-${System.currentTimeMillis()}",
                            name = payload.name.ifBlank { "AmneziaWG TV" },
                            location = "Пользовательский",
                            countryCode = "DE",
                            flagEmoji = "⚡",
                            protocol = VpnProtocol.AMNEZIA_WG,
                            serverAddress = v.serverAddress,
                            serverPort = v.serverPort,
                            dnsServers = v.dnsServers,
                            configText = payload.configText,
                            isCustom = true,
                            rawConfigJson = JSONObject().apply {
                                put("protocol", "AMNEZIA_WG")
                                put("server", v.serverAddress)
                                put("port", v.serverPort)
                                put("config_text", payload.configText)
                                v.obfuscationParams.forEach { (k, valNum) -> put(k.lowercase(), valNum) }
                            }.toString()
                        )
                        mainHandler.post { viewModel.addCustomServer(context, server) }
                        Result.success("Шлюз AmneziaWG «${server.name}» добавлен на ТВ!")
                    }
                    is ValidationResult.Error -> Result.failure(IllegalArgumentException(v.message))
                    else -> Result.failure(IllegalArgumentException("Некорректный формат AmneziaWG"))
                }
            }

            is LanImportPayload.OpenConnect -> {
                when (val v = ConfigValidator.validateOcserv(
                    host = payload.host,
                    port = payload.port,
                    username = payload.username,
                    password = payload.password,
                    group = payload.secret.ifBlank { "split" }
                )) {
                    is ValidationResult.SuccessOcserv -> {
                        val secretVal = payload.secret.ifBlank { "split" }
                        val server = ServerProfile(
                            id = "custom-oc-${System.currentTimeMillis()}",
                            name = payload.name.ifBlank { v.username.ifBlank { v.host } },
                            location = "Пользовательский",
                            countryCode = "NL",
                            flagEmoji = "🛡",
                            protocol = VpnProtocol.OPENCONNECT,
                            serverAddress = v.host,
                            serverPort = v.port,
                            username = v.username,
                            password = payload.password,
                            group = secretVal,
                            secret = secretVal,
                            isCustom = true,
                            rawConfigJson = JSONObject().apply {
                                put("protocol", "OPENCONNECT")
                                put("server", v.host)
                                put("port", v.port)
                                put("username", v.username)
                                put("password", payload.password)
                                put("group", secretVal)
                                put("secret", secretVal)
                            }.toString()
                        )
                        mainHandler.post { viewModel.addCustomServer(context, server) }
                        Result.success("Шлюз OpenConnect «${server.name}» добавлен на ТВ!")
                    }
                    is ValidationResult.Error -> Result.failure(IllegalArgumentException(v.message))
                    else -> Result.failure(IllegalArgumentException("Некорректные параметры OpenConnect"))
                }
            }
        }
    }
}

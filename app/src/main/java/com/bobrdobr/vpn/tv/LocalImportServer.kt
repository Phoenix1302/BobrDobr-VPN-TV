package com.bobrdobr.vpn.tv

import org.bobrdobr.vpn.core.logger.DebugLogger
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicBoolean

enum class ImportMode(val key: String, val label: String) {
    SUBSCRIPTION("sub", "Подписка"),
    AMNEZIA_WG("awg", "AmneziaWG"),
    OPENCONNECT("oc", "OpenConnect")
}

sealed class LanImportPayload {
    data class Subscription(val url: String) : LanImportPayload()
    data class AmneziaWg(val name: String, val configText: String) : LanImportPayload()
    data class OpenConnect(
        val name: String,
        val host: String,
        val port: Int,
        val username: String,
        val password: String,
        val secret: String
    ) : LanImportPayload()
}

/**
 * Lightweight zero-dependency LAN HTTP server for Android TV.
 *
 * Lets users scan a QR code on their TV screen with a phone to:
 *  - paste a subscription URL,
 *  - paste or upload an AmneziaWG .conf file,
 *  - enter OpenConnect credentials,
 *  - or download a diagnostic dump text file.
 *
 * Protected by a one-time random session token in the URL path and auto-closed when the dialog closes.
 */
class LocalImportServer private constructor(
    private val initialMode: ImportMode,
    private val downloadFileName: String? = null,
    private val downloadContent: ByteArray? = null,
    private val onPayload: ((LanImportPayload) -> Result<String>)? = null
) : Closeable {

    companion object {
        private const val TAG = "LocalImportServer"
        private const val MAX_BODY_BYTES = 256 * 1024 // 256 KB ceiling
        private val random = SecureRandom()

        fun startImport(
            initialMode: ImportMode,
            onPayload: (LanImportPayload) -> Result<String>
        ): LocalImportServer? {
            return try {
                LocalImportServer(initialMode = initialMode, onPayload = onPayload).also { it.start() }
            } catch (e: Exception) {
                DebugLogger.e(TAG, "Failed to start LAN import server: ${e.message}", e)
                null
            }
        }

        fun startDownload(
            fileName: String,
            content: String
        ): LocalImportServer? {
            return try {
                LocalImportServer(
                    initialMode = ImportMode.SUBSCRIPTION,
                    downloadFileName = fileName,
                    downloadContent = content.toByteArray(Charsets.UTF_8)
                ).also { it.start() }
            } catch (e: Exception) {
                DebugLogger.e(TAG, "Failed to start LAN download server: ${e.message}", e)
                null
            }
        }

        /**
         * Finds the best LAN IPv4 address for phone-to-TV connections.
         * Prefers physical Wi-Fi / Ethernet interfaces over VPN/TUN/loopback interfaces.
         */
        fun findLocalLanIp(): String? {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                val candidates = mutableListOf<Pair<Int, String>>()

                for (ni in interfaces) {
                    if (!ni.isUp || ni.isLoopback || ni.isPointToPoint) continue
                    val name = ni.name.lowercase()
                    if (name.startsWith("tun") || name.startsWith("tap") ||
                        name.startsWith("ppp") || name.startsWith("wg") ||
                        name.startsWith("rmnet") || name.startsWith("dummy")
                    ) continue

                    val priority = when {
                        name.startsWith("wlan") || name.startsWith("wifi") -> 0
                        name.startsWith("eth") || name.startsWith("en") -> 1
                        else -> 2
                    }

                    for (addr in ni.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            addr.hostAddress?.let { candidates.add(priority to it) }
                        }
                    }
                }

                candidates.minByOrNull { it.first }?.second
            } catch (e: Exception) {
                DebugLogger.w(TAG, "Error detecting LAN IP: ${e.message}")
                null
            }
        }

        private fun generateToken(): String {
            val bytes = ByteArray(8)
            random.nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    private val token = generateToken()
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    val lanIp: String? = findLocalLanIp()
    val port: Int get() = serverSocket?.localPort ?: -1
    val accessUrl: String?
        get() = if (lanIp != null && port > 0) "http://$lanIp:$port/$token" else null

    private fun start() {
        val ss = ServerSocket(0)
        ss.reuseAddress = true
        serverSocket = ss
        running.set(true)

        acceptThread = Thread({
            DebugLogger.i(TAG, "LAN server listening on port ${ss.localPort} (ip=$lanIp)")
            while (running.get()) {
                try {
                    val client = ss.accept()
                    client.soTimeout = 10_000
                    Thread({ handleClient(client) }, "tv-lan-req").apply { isDaemon = true }.start()
                } catch (_: SocketException) {
                    break
                } catch (e: Exception) {
                    if (running.get()) {
                        DebugLogger.w(TAG, "Accept error: ${e.message}")
                    }
                }
            }
        }, "tv-lan-accept").apply {
            isDaemon = true
            start()
        }
    }

    override fun close() {
        if (!running.getAndSet(false)) return
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        acceptThread?.interrupt()
        acceptThread = null
        DebugLogger.i(TAG, "LAN server stopped")
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            try {
                val input = BufferedInputStream(s.getInputStream())
                val output = s.getOutputStream()

                val requestLine = readAsciiLine(input) ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) {
                    writeResponse(output, 400, "Bad Request", "text/plain; charset=utf-8", "Bad request".toByteArray())
                    return
                }

                val method = parts[0].uppercase()
                val rawPath = parts[1].substringBefore("?")

                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = readAsciiLine(input) ?: break
                    if (line.isEmpty()) break
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                    }
                }

                // Token check
                val expectedBase = "/$token"
                if (rawPath != expectedBase && rawPath != "$expectedBase/submit") {
                    writeResponse(output, 404, "Not Found", "text/plain; charset=utf-8", "Not found".toByteArray())
                    return
                }

                // File download mode
                if (downloadContent != null && downloadFileName != null) {
                    val safeName = downloadFileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    writeResponse(
                        output = output,
                        status = 200,
                        reason = "OK",
                        contentType = "text/plain; charset=utf-8",
                        body = downloadContent,
                        extraHeaders = mapOf("Content-Disposition" to "attachment; filename=\"$safeName\"")
                    )
                    return
                }

                if (method == "GET" && rawPath == expectedBase) {
                    val html = buildImportHtml(initialMode, expectedBase)
                    writeResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                    return
                }

                if (method == "POST" && rawPath == "$expectedBase/submit") {
                    val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
                    if (contentLength <= 0 || contentLength > MAX_BODY_BYTES) {
                        writeJson(output, 400, false, "Некорректный размер данных")
                        return
                    }
                    val bodyBytes = readExactBytes(input, contentLength)
                    val json = JSONObject(String(bodyBytes, Charsets.UTF_8))
                    val payload = parsePayload(json)
                    if (payload == null) {
                        writeJson(output, 400, false, "Проверьте заполнение полей")
                        return
                    }
                    val result = onPayload?.invoke(payload) ?: Result.failure(IllegalStateException("Handler missing"))
                    result.fold(
                        onSuccess = { msg -> writeJson(output, 200, true, msg) },
                        onFailure = { err -> writeJson(output, 400, false, err.message ?: "Ошибка импорта") }
                    )
                    return
                }

                writeResponse(output, 405, "Method Not Allowed", "text/plain; charset=utf-8", "Method not allowed".toByteArray())
            } catch (e: Exception) {
                DebugLogger.w(TAG, "Client handling error: ${e.message}")
            }
        }
    }

    private fun parsePayload(json: JSONObject): LanImportPayload? {
        return when (json.optString("type")) {
            "sub" -> {
                val url = json.optString("url").trim()
                if (url.isBlank()) null else LanImportPayload.Subscription(url)
            }
            "awg" -> {
                val name = json.optString("name").trim()
                val config = json.optString("config").trim()
                if (config.isBlank()) null else LanImportPayload.AmneziaWg(name, config)
            }
            "oc" -> {
                val name = json.optString("name").trim()
                val host = json.optString("host").trim()
                val port = json.optString("port").toIntOrNull() ?: 443
                val username = json.optString("username").trim()
                val password = json.optString("password")
                val secret = json.optString("secret").trim().ifBlank { "split" }
                if (host.isBlank() || username.isBlank()) null
                else LanImportPayload.OpenConnect(name, host, port, username, password, secret)
            }
            else -> null
        }
    }

    private fun readAsciiLine(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        var b: Int
        var sawAny = false
        while (input.read().also { b = it } != -1) {
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) out.write(b)
            if (out.size() > 8192) break
        }
        return if (!sawAny && out.size() == 0) null else String(out.toByteArray(), Charsets.ISO_8859_1)
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(buf, offset, length - offset)
            if (read == -1) break
            offset += read
        }
        return if (offset == length) buf else buf.copyOf(offset)
    }

    private fun writeJson(output: OutputStream, status: Int, ok: Boolean, message: String) {
        val body = JSONObject().put("ok", ok).put("message", message).toString().toByteArray(Charsets.UTF_8)
        val reason = if (status == 200) "OK" else "Bad Request"
        writeResponse(output, status, reason, "application/json; charset=utf-8", body)
    }

    private fun writeResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
        extraHeaders: Map<String, String> = emptyMap()
    ) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 $status $reason\r\n")
        sb.append("Content-Type: $contentType\r\n")
        sb.append("Content-Length: ${body.size}\r\n")
        sb.append("Cache-Control: no-store\r\n")
        sb.append("Connection: close\r\n")
        extraHeaders.forEach { (k, v) -> sb.append("$k: $v\r\n") }
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
        output.write(body)
        output.flush()
    }

    private fun buildImportHtml(defaultMode: ImportMode, basePath: String): String {
        val activeTab = defaultMode.key
        return """
<!DOCTYPE html>
<html lang="ru">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>БобрДобр VPN TV — Импорт</title>
<style>
  *{box-sizing:border-box}
  body{margin:0;padding:18px;font-family:system-ui,-apple-system,sans-serif;background:#0C1316;color:#F1F5F9}
  .card{max-width:480px;margin:0 auto;background:#141F26;border:1px solid #1F333E;border-radius:18px;padding:18px}
  h1{margin:0 0 4px;font-size:20px;color:#FFA000}
  .sub{margin:0 0 16px;font-size:13px;color:#94A3B8}
  .tabs{display:flex;gap:6px;background:#090E11;padding:4px;border-radius:12px;border:1px solid #1F333E;margin-bottom:14px}
  .tab{flex:1;padding:10px 6px;border:none;border-radius:9px;background:transparent;color:#94A3B8;font-weight:600;font-size:13px;cursor:pointer}
  .tab.active{background:rgba(56,189,248,.18);color:#38BDF8;border:1px solid rgba(56,189,248,.5)}
  label{display:block;font-size:12px;color:#94A3B8;margin:10px 0 4px}
  input,textarea{width:100%;padding:11px 12px;border-radius:10px;border:1px solid #1F333E;background:#090E11;color:#F1F5F9;font-size:14px}
  textarea{min-height:140px;font-family:monospace;font-size:12px}
  .row{display:flex;gap:8px}
  .row>*:first-child{flex:2}
  .row>*:last-child{flex:1}
  .btn{width:100%;margin-top:16px;padding:13px;border:none;border-radius:12px;background:#38BDF8;color:#0C1316;font-size:15px;font-weight:800;cursor:pointer}
  .btn:disabled{opacity:.5}
  .filebtn{display:inline-block;margin-top:6px;padding:8px 12px;border-radius:9px;border:1px solid #38BDF8;color:#38BDF8;font-size:12px;cursor:pointer}
  .msg{margin-top:14px;padding:11px;border-radius:10px;font-size:13px;display:none}
  .msg.ok{display:block;background:rgba(16,185,129,.15);border:1px solid #10B981;color:#34D399}
  .msg.err{display:block;background:rgba(248,113,113,.15);border:1px solid #F87171;color:#FCA5A5}
  .panel{display:none}
  .panel.active{display:block}
</style>
</head>
<body>
<div class="card">
  <h1>БобрДобр VPN TV</h1>
  <p class="sub">Передайте подписку или конфигурацию на телевизор по локальной сети</p>
  <div class="tabs">
    <button class="tab" data-tab="sub" onclick="switchTab('sub')">Подписка</button>
    <button class="tab" data-tab="awg" onclick="switchTab('awg')">AmneziaWG</button>
    <button class="tab" data-tab="oc" onclick="switchTab('oc')">OpenConnect</button>
  </div>

  <div id="panel-sub" class="panel">
    <label>Ссылка на подписку</label>
    <input id="sub-url" type="url" placeholder="https://sub.domain.com/api/v1/sub/...">
    <button class="btn" onclick="sendSub()">Отправить на ТВ</button>
  </div>

  <div id="panel-awg" class="panel">
    <label>Название шлюза (необязательно)</label>
    <input id="awg-name" type="text" placeholder="Например: Дом / Германия">
    <label>Файл .conf</label>
    <label class="filebtn">Выбрать .conf файл<input id="awg-file" type="file" accept=".conf,.txt,*/*" style="display:none" onchange="loadConfFile(this)"></label>
    <label>Конфигурация WireGuard / AmneziaWG</label>
    <textarea id="awg-config" placeholder="[Interface]&#10;PrivateKey = ...&#10;&#10;[Peer]&#10;PublicKey = ...&#10;Endpoint = ..."></textarea>
    <button class="btn" onclick="sendAwg()">Отправить на ТВ</button>
  </div>

  <div id="panel-oc" class="panel">
    <label>Название шлюза (необязательно)</label>
    <input id="oc-name" type="text" placeholder="OpenConnect">
    <div class="row">
      <div><label>Сервер / IP</label><input id="oc-host" type="text" placeholder="vpn.example.com"></div>
      <div><label>Порт</label><input id="oc-port" type="number" value="443"></div>
    </div>
    <label>Секрет камуфляжа (?secret)</label>
    <input id="oc-secret" type="text" placeholder="split">
    <label>Логин</label>
    <input id="oc-user" type="text" placeholder="user">
    <label>Пароль</label>
    <input id="oc-pass" type="password" placeholder="••••••••">
    <button class="btn" onclick="sendOc()">Отправить на ТВ</button>
  </div>

  <div id="msg" class="msg"></div>
</div>
<script>
function switchTab(t){
  document.querySelectorAll('.tab').forEach(b=>b.classList.toggle('active',b.dataset.tab===t));
  document.querySelectorAll('.panel').forEach(p=>p.classList.toggle('active',p.id==='panel-'+t));
  showMsg('',false,true);
}
function showMsg(text,ok,hide){
  const m=document.getElementById('msg');
  if(hide){m.className='msg';m.textContent='';return;}
  m.className='msg '+(ok?'ok':'err');
  m.textContent=text;
}
function loadConfFile(inp){
  const f=inp.files&&inp.files[0]; if(!f) return;
  const r=new FileReader();
  r.onload=()=>{
    document.getElementById('awg-config').value=String(r.result||'');
    const nameEl=document.getElementById('awg-name');
    if(!nameEl.value.trim()) nameEl.value=f.name.replace(/\.conf$/i,'');
  };
  r.readAsText(f);
}
async function post(payload){
  try{
    const res=await fetch('$basePath/submit',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)});
    const data=await res.json();
    showMsg(data.message||(data.ok?'Готово!':'Ошибка'),!!data.ok,false);
  }catch(e){
    showMsg('Не удалось связаться с ТВ: '+e.message,false,false);
  }
}
function sendSub(){
  const url=document.getElementById('sub-url').value.trim();
  if(!url){showMsg('Вставьте ссылку на подписку',false,false);return;}
  post({type:'sub',url});
}
function sendAwg(){
  const name=document.getElementById('awg-name').value.trim();
  const config=document.getElementById('awg-config').value.trim();
  if(!config){showMsg('Вставьте или выберите .conf файл',false,false);return;}
  post({type:'awg',name,config});
}
function sendOc(){
  const host=document.getElementById('oc-host').value.trim();
  const username=document.getElementById('oc-user').value.trim();
  if(!host||!username){showMsg('Укажите сервер и логин',false,false);return;}
  post({type:'oc',name:document.getElementById('oc-name').value.trim(),host,port:document.getElementById('oc-port').value.trim()||'443',secret:document.getElementById('oc-secret').value.trim(),username,password:document.getElementById('oc-pass').value});
}
switchTab('$activeTab');
</script>
</body>
</html>
""".trimIndent()
    }
}

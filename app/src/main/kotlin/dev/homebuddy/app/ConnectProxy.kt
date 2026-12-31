package dev.homebuddy.app

import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Connects names under [domain] to the homeBuddy computer. It only passes bytes on: TLS stays
 * between the web engine and the server, so it never sees what is said.
 */
class ConnectProxy(
    private val domain: String,
    private val address: () -> String,
    /** Where the homeBuddy computer listens; only tests use another port. */
    private val targetPort: Int = HTTPS,
) : AutoCloseable {
    private val server = ServerSocket(0, BACKLOG, InetAddress.getByName("127.0.0.1"))
    val port: Int get() = server.localPort

    fun start() {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: continue
                thread(isDaemon = true) { client.use { runCatching { serve(it) } } }
            }
        }
    }

    override fun close() = server.close()

    private fun serve(client: Socket) {
        val input = client.getInputStream()
        val output = client.getOutputStream()
        val request = readLine(input) ?: return
        while (!readLine(input).isNullOrEmpty()) Unit
        if (!allowed(request)) {
            output.write(answer("403 Forbidden"))
            return
        }
        Socket().use { target ->
            val connected = runCatching { target.connect(InetSocketAddress(address(), targetPort), CONNECT_TIMEOUT) }
            if (connected.isFailure) {
                output.write(answer("502 Bad Gateway"))
                return
            }
            output.write("HTTP/1.1 200 Connection established\r\n\r\n".toByteArray())
            val back = thread(isDaemon = true) {
                runCatching { target.getInputStream().copyTo(output) }
                runCatching { client.close() }
            }
            runCatching { input.copyTo(target.getOutputStream()) }
            runCatching { target.close() }
            back.join()
        }
    }

    /** Only `CONNECT` to a name under the domain on port 443. */
    private fun allowed(request: String): Boolean {
        val parts = request.split(' ')
        if (parts.size != 3 || parts[0] != "CONNECT" || !parts[1].endsWith(":$HTTPS")) return false
        return parts[1].removeSuffix(":$HTTPS").lowercase().endsWith(".$domain")
    }

    private fun answer(status: String) = "HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()

    /** One header line, read byte by byte so that nothing of the tunnel is consumed. */
    private fun readLine(input: InputStream): String? {
        val line = StringBuilder()
        while (line.length < MAX_LINE) {
            val byte = input.read()
            if (byte < 0) return null
            if (byte == '\n'.code) return line.toString().trimEnd('\r')
            line.append(byte.toChar())
        }
        return null
    }

    private companion object {
        const val HTTPS = 443
        const val BACKLOG = 50
        const val CONNECT_TIMEOUT = 10_000
        const val MAX_LINE = 8192
    }
}

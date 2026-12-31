package dev.homebuddy.app

import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectProxyTest {
    private val home = ServerSocket(0)
    private val proxy = ConnectProxy("homebuddy.home.arpa", { "127.0.0.1" }, home.localPort).apply { start() }

    @After
    fun close() {
        proxy.close()
        home.close()
    }

    private fun request(line: String, then: (Socket) -> Unit = {}): String =
        Socket("127.0.0.1", proxy.port).use { socket ->
            socket.soTimeout = 5000
            socket.getOutputStream().write("$line\r\nHost: x\r\n\r\n".toByteArray())
            val status = socket.getInputStream().readLine()
            if (status.contains("200")) then(socket)
            status
        }

    private fun java.io.InputStream.readLine(): String {
        val line = StringBuilder()
        while (true) {
            val byte = read()
            if (byte < 0 || byte == '\n'.code) return line.toString().trim()
            line.append(byte.toChar())
        }
    }

    @Test
    fun `passes bytes on for a name under the domain`() {
        thread {
            home.accept().use { it.getOutputStream().write(it.getInputStream().readLine().uppercase().plus("\n").toByteArray()) }
        }
        val status = request("CONNECT calendar.homebuddy.home.arpa:443 HTTP/1.1") { socket ->
            socket.getInputStream().readLine() // the empty line after the status
            socket.getOutputStream().write("hello\n".toByteArray())
            assertEquals("HELLO", socket.getInputStream().readLine())
        }
        assertEquals("HTTP/1.1 200 Connection established", status)
    }

    @Test
    fun `refuses every other request`() {
        listOf(
            "GET https://calendar.homebuddy.home.arpa/ HTTP/1.1",
            "CONNECT example.com:443 HTTP/1.1",
            "CONNECT homebuddy.home.arpa:443 HTTP/1.1",
            "CONNECT evilhomebuddy.home.arpa:443 HTTP/1.1",
            "CONNECT calendar.homebuddy.home.arpa.example.com:443 HTTP/1.1",
            "CONNECT calendar.homebuddy.home.arpa:22 HTTP/1.1",
            "CONNECT calendar.homebuddy.home.arpa HTTP/1.1",
        ).forEach { assertEquals(it, "HTTP/1.1 403 Forbidden", request(it)) }
    }

    @Test
    fun `says when the computer does not answer`() {
        home.close()
        assertEquals("HTTP/1.1 502 Bad Gateway", request("CONNECT calendar.homebuddy.home.arpa:443 HTTP/1.1"))
    }
}

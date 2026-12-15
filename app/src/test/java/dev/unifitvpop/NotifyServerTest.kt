package dev.unifitvpop

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

/** Exercises the HTTP API over a real socket, the way Home Assistant calls it. */
class NotifyServerTest {
    private var notified: JSONObject? = null
    private var cancels = 0
    private lateinit var server: NotifyServer

    @Before
    fun start() {
        server = NotifyServer(0, { notified = it }, { cancels++ }) // port 0 = any free port
        server.start(5000, false)
    }

    @After
    fun stop() {
        server.stop()
    }

    private fun request(method: String, path: String, body: String? = null, type: String = "application/json"): Pair<Int, String> {
        val c = URL("http://127.0.0.1:${server.listeningPort}$path").openConnection() as HttpURLConnection
        c.requestMethod = method
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", type)
            c.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
        return code to text
    }

    @Test
    fun notifyPassesJsonToCallback() {
        val (code, text) = request("POST", "/notify", """{"title":"Front door","duration":30,"media":{"video":{"uri":"rtsp://x"}}}""")
        assertEquals(200, code)
        assertEquals("ok", text)
        assertEquals("Front door", notified!!.getString("title"))
        assertEquals(30, notified!!.getInt("duration"))
        assertEquals("rtsp://x", notified!!.getJSONObject("media").getJSONObject("video").getString("uri"))
    }

    @Test
    fun invalidJsonIsRejected() {
        val (code, text) = request("POST", "/notify", "{not json")
        assertEquals(400, code)
        assertTrue(text.startsWith("Invalid JSON"))
        assertNull(notified)
    }

    @Test
    fun formEncodedBodyIsRejectedWithHint() {
        val (code, text) = request("POST", "/notify", "title=hi", "application/x-www-form-urlencoded")
        assertEquals(400, code)
        assertTrue(text.contains("application/json"))
        assertNull(notified)
    }

    @Test
    fun cancelCallsCallback() {
        val (code, _) = request("POST", "/cancel")
        assertEquals(200, code)
        assertEquals(1, cancels)
    }

    @Test
    fun getIsNotAllowed() {
        assertEquals(405, request("GET", "/notify").first)
        assertNull(notified)
    }

    @Test
    fun unknownPathIs404() {
        assertEquals(404, request("POST", "/nope", "{}").first)
        assertNull(notified)
    }
}

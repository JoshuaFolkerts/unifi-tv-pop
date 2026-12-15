package dev.unifitvpop

import fi.iki.elonen.NanoHTTPD
import org.json.JSONException
import org.json.JSONObject

/**
 * PiPup-compatible HTTP API: `POST /notify` with a JSON body, `POST /cancel`.
 * Callbacks run on the server thread, before the response is sent.
 */
class NotifyServer(
    port: Int,
    private val onNotify: (JSONObject) -> Unit,
    private val onCancel: () -> Unit,
) : NanoHTTPD(port) {

    override fun serve(s: IHTTPSession): Response {
        if (s.method != Method.POST) {
            return text(Response.Status.METHOD_NOT_ALLOWED, "POST /notify or /cancel")
        }
        return when (s.uri) {
            "/notify" -> {
                val body = HashMap<String, String>()
                s.parseBody(body)
                val raw = body["postData"]
                    ?: return text(Response.Status.BAD_REQUEST, "Send a JSON body with Content-Type: application/json")
                val json = try {
                    JSONObject(raw)
                } catch (e: JSONException) {
                    return text(Response.Status.BAD_REQUEST, "Invalid JSON: ${e.message}")
                }
                onNotify(json)
                text(Response.Status.OK, "ok")
            }
            "/cancel" -> {
                onCancel()
                text(Response.Status.OK, "ok")
            }
            else -> text(Response.Status.NOT_FOUND, "not found")
        }
    }

    private fun text(status: Response.Status, msg: String) = newFixedLengthResponse(status, MIME_PLAINTEXT, msg)
}

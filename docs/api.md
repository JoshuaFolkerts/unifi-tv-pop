# HTTP API

The app listens on port **7979** on all of the TV's network interfaces. The API matches PiPup's.

## `POST /notify`

Shows a pop-up and replaces any pop-up already on screen.

Headers: `Content-Type: application/json` (required)

```json
{
  "title": "Front door",
  "message": "Someone is at the door",
  "duration": 30,
  "position": 0,
  "titleColor": "#FFFFFF",
  "titleSize": 20,
  "messageColor": "#FFFFFF",
  "messageSize": 14,
  "backgroundColor": "#CC000000",
  "media": {
    "video": { "uri": "rtsps://192.168.30.30:7441/AbCdEf123456?enableSrtp", "width": 480 }
  }
}
```

Every field is optional.

| Field | Type | Default | Notes |
|---|---|---|---|
| `title` | string | none | Hidden when empty |
| `message` | string | none | Hidden when empty |
| `duration` | int | `5` | Seconds before the pop-up closes |
| `position` | int | `0` | `0` top-right, `1` top-left, `2` bottom-right, `3` bottom-left, `4` center. Anything else is top-right |
| `titleColor` | string | `#FFFFFF` | `#RRGGBB` or `#AARRGGBB`. Invalid values fall back to the default |
| `titleSize` | number | `20` | sp |
| `messageColor` | string | `#FFFFFF` | |
| `messageSize` | number | `14` | sp |
| `backgroundColor` | string | `#CC000000` | Semi-transparent black |
| `media.video` | object | none | `{ "uri": string, "width": int = 480 }`. Height is width × 9/16 |
| `media.image` | object | none | `{ "uri": string, "width": int = 480 }`. Height keeps the aspect ratio |
| `media.web` | object | none | `{ "uri": string, "width": int = 640, "height": int = 480 }`. JavaScript is enabled |

Sizes are in dp, so they look the same on 1080p and 4K TVs.

### Video sources

| URI | Handling |
|---|---|
| `rtsps://host:7441/token?enableSrtp` (UniFi Protect) | Rewritten to `rtsp://host:7447/token` |
| `rtsp://…` | RTSP over TCP |
| `http(s)://….m3u8` | HLS |
| `http(s)://….mp4` and other files | Progressive download |

Audio tracks are always disabled. Buffers are kept small (0.5–2 s) so the picture stays close to live.

### Responses

| Status | Body | When |
|---|---|---|
| 200 | `ok` | Accepted. The pop-up appears a moment later |
| 400 | `Send a JSON body with Content-Type: application/json` | No body, or not sent as JSON |
| 400 | `Invalid JSON: …` | Body isn't valid JSON |
| 404 | `not found` | Unknown path |
| 405 | `POST /notify or /cancel` | Method other than POST |

A 200 means the request was accepted, not that the video played. Playback errors are only logged on the TV
(see [Troubleshooting](troubleshooting.md)).

## `POST /cancel`

Closes the current pop-up, if there is one. No body needed. Returns `200 ok`.

## Security

There is no authentication, the same as PiPup. Anyone who can reach port 7979 can put content on the TV. Restrict access with
firewall rules to the hosts that should send notifications.

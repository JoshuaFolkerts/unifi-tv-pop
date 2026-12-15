# UniFi Protect setup

## Get the stream link

1. UniFi Protect > select the camera > **Settings** > **Advanced** > **RTSP**.
2. Turn on a stream. **Medium** (usually 1280×720) is the right size for a pop-up; **High** works but uses more bandwidth.
3. Copy the link. It looks like:

   ```
   rtsps://192.168.30.30:7441/AbCdEf123456?enableSrtp
   ```

Use it as is. UniFi TV Pop rewrites it to the same stream as plain RTSP:

```
rtsp://192.168.30.30:7447/AbCdEf123456
```

ExoPlayer cannot play SRTP, and the plain RTSP stream on port 7447 is the same video. The rewrite only applies to
`rtsps://` links on port 7441, so links from other cameras are left untouched.

> Anyone who has the link can watch the stream, so keep it out of public files.

## Firewall and VLANs

Common UniFi setups put TVs and cameras on separate VLANs that block each other. The TV must be able to **start**
a TCP connection to the NVR on port **7447**.

UniFi Network (zone-based firewall) > Settings > Policy Table > **Create New Policy**:

| Field | Value |
|---|---|
| Action | Allow |
| Source zone / address | the TV's zone, and the TV's IP (or its whole network) |
| **Source port** | **Any** |
| Destination zone / address | the NVR's zone, and the NVR's IP |
| Destination port | 7447 |
| Protocol | TCP |
| Auto allow return traffic | on |

**Source port must be Any.** The TV connects from a random high port, such as 49292. A policy whose source port
is set to RTSP never matches; it shows 0 hits and the traffic falls through to *Block All Traffic*.

Also make sure whatever sends notifications (for example Home Assistant) can reach each TV on TCP **7979**.

### Check the rule

From a PC with adb, trigger a pop-up and look at the TV's connections:

```powershell
adb shell "ss -tn | grep 7447"
```

- `ESTAB` means the rule works.
- `SYN-SENT` means it's still blocked. The policy has 0 hits, or a block rule above it wins.

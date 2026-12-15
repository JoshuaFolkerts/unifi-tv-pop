# Home Assistant

## Define the command

`configuration.yaml`:

```yaml
rest_command:
  tv_pop:
    url: "http://{{ tv }}:7979/notify"
    method: post
    content_type: application/json
    payload: >
      {
        "title": "{{ title }}",
        "message": "{{ message | default('') }}",
        "duration": {{ duration | default(30) }},
        "position": {{ position | default(0) }},
        "media": {"video": {"uri": "{{ uri }}", "width": {{ width | default(480) }}}}
      }

  tv_pop_cancel:
    url: "http://{{ tv }}:7979/cancel"
    method: post
```

`content_type: application/json` is required. A form-encoded body is rejected with HTTP 400.

Store the camera link in `secrets.yaml` (`front_door_stream: rtsps://…`) and reference it with `!secret` wherever
you write it out, because the link contains the stream token.

## Doorbell automation

```yaml
automation:
  - alias: Doorbell on the TV
    trigger:
      - platform: state
        entity_id: binary_sensor.front_door_doorbell
        to: "on"
    action:
      - service: rest_command.tv_pop
        data:
          tv: 192.168.20.70
          title: Front door
          message: Someone is at the door
          duration: 30
          uri: rtsps://192.168.30.30:7441/AbCdEf123456?enableSrtp
```

## Several TVs

```yaml
    action:
      - repeat:
          for_each: [192.168.20.70, 192.168.20.71]
          sequence:
            - service: rest_command.tv_pop
              data:
                tv: "{{ repeat.item }}"
                title: Front door
                uri: rtsps://192.168.30.30:7441/AbCdEf123456?enableSrtp
```

## Only when the TV is on

Add a condition on your TV's `media_player` entity so pop-ups aren't sent to a sleeping TV:

```yaml
    condition:
      - condition: not
        conditions:
          - condition: state
            entity_id: media_player.living_room_tv
            state: "off"
```

## Coming from PiPup

Your existing PiPup `rest_command` keeps working: same port, same paths, same JSON fields. The only change is that
UniFi links now actually play.

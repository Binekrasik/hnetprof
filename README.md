# HNetProf

A NeoForge mod that measures ping, jitter and packet loss between a server and each player on it.

Server operators can watch any player's connection live in chat. Players who install the mod get a small
on-screen widget with their own numbers, configured from Sodium's video settings. Players without the mod can
still join a server that runs it, and the server measures their connection too.

| Minecraft | NeoForge   | Sodium (client only) |
|-----------|------------|----------------------|
| 26.3      | 26.3.0.118 | 0.9.3 or later 0.9.x |
| 1.21.1    | 21.1.267   | 0.8.13 or later 0.8.x |

Each Minecraft version has its own jar, named `hnetprof-<version>+mc<minecraft version>.jar`. They behave the same.

## Installing

| Side   | What to install          | Notes                                                                      |
|--------|--------------------------|----------------------------------------------------------------------------|
| Server | HNetProf                 | Sodium isn't needed on a dedicated server.                                 |
| Client | HNetProf, Sodium         | Optional. Without it a player can still join, just without the widget.     |

The mod also works in singleplayer and on LAN worlds, since the integrated server runs it too.

## Watching a player

```
/netprof watch <player>   report the player's connection every 2 seconds
/netprof stop             stop all your watches
/netprof stop <player>    stop watching one player
```

The commands need operator permission level 2, the same as `/gamemode`. A report looks like this:

```
[NetProf] Steve | ping 42.3 ms (38.1 ms - 61.0 ms) | jitter 3.2 ms | loss 0.0% (0/60) | TCP retransmits 0
```

Values are colored green, yellow, orange or red by connection quality. A watch started from the server console
reports to the console. Watches end on their own when either player disconnects.

## How it measures

Every 500 ms the server sends each player a vanilla `Ping` packet, and every client answers with a `Pong`. Probe
ids are tagged, so they never collide with pings from other mods, and the replies are consumed before they reach
the game. The mod times both packets on the connection's network thread, right next to the socket, so a lagging
server tick doesn't distort the numbers.

All statistics cover the last 30 seconds of probes:

- **Ping** is the mean round-trip time, with the lowest and highest in brackets. The client answers on its main
  thread, the same way it answers keep-alives, so ping includes the client's frame time. That's the delay the
  game actually experiences, and it's also why ping to `localhost` reads a few milliseconds instead of zero.
- **Jitter** is the mean absolute difference between consecutive round-trip times.
- **Loss** is the share of probes that got no answer within 3 seconds. Minecraft runs over TCP, which resends
  lost packets, so network loss mostly shows up as delay spikes and jitter. A probe that isn't answered in 3
  seconds means the connection stalled long enough that the player noticed.
- **TCP retransmits** counts the segments the server's kernel had to resend to that player during the window.
  This is the network-level loss that TCP hides from the game. It's read from the socket's `TCP_INFO`, so it's
  only available on Linux servers using the native epoll transport, which is Minecraft's default there.

## Configuration

### Server

`config/hnetprof-server.toml` is created on first start. Changes apply without a restart, and the measurement
window starts over when probe settings change.

| Key                    | Default | Meaning                                                   |
|------------------------|---------|-----------------------------------------------------------|
| `probeIntervalMs`      | 500     | Time between probes sent to each player.                  |
| `lossTimeoutMs`        | 3000    | A probe with no answer after this long counts as lost.    |
| `windowSeconds`        | 30      | Length of the window the statistics cover.                |
| `watchIntervalSeconds` | 2       | Time between `/netprof watch` reports.                    |
| `clientSyncIntervalMs` | 1000    | How often modded clients receive their own statistics.    |

### Client

Open **Options > Video Settings** and pick **HNetProf** in Sodium's sidebar. From there you can turn the widget
on or off, move it to any corner, change its offset, scale and background, and choose which values it shows.
The settings are saved to `config/hnetprof-client.toml`.

On a server that doesn't run HNetProf, the widget falls back to the latency the server reports in the player
list, which is the only number a vanilla server provides.

## Building

You need JDK 25. Gradle downloads JDK 21 for the 1.21.1 build if it isn't installed.

```
./gradlew build
```

This builds every Minecraft version. Each jar ends up in `versions/<minecraft version>/build/libs/`.

Code shared by all versions lives in `common/`. Each directory in `versions/` holds the classes that differ for one
Minecraft version, and its `gradle.properties` sets the Minecraft, NeoForge and Sodium versions it builds against.

To start a development client or server for one version, run its tasks, for example
`./gradlew :1.21.1:runClient` or `./gradlew :26.3:runServer`. They run in `versions/<minecraft version>/run/`.

## License

[GPL-3.0-only](LICENSE)

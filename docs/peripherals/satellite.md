---
title: Satellites
hide:
  - navigation
---

Satellites are a wireless communication network based on abstract satellites orbiting the world.

Communicating with the network requires a **Satellite Dish**, while launching new satellites into orbit requires a
**Satellite Launcher**.

## Satellite Launcher

<div class="infobox" markdown>

| Label     | Value               |
|-----------|---------------------|
| **ID**    | `satellite_launcher` |
| **Since** | v0.7.0              |

</div>

The Satellite Launcher is a block with a GUI and a peripheral used to launch satellites into orbit.

Open the GUI to insert:

* **Gunpowder** (slot 1): the fuel of the launch, determines part of the final altitude.
* **Satellite** (slot 2): the satellite to launch, one of Relay, GPS or CPU.
* **Firework Rocket** (slot 3): the rocket power, determines the base altitude.

The launcher must be able to see the sky above it, and cannot be used if a satellite already orbits above the same
position or too many satellites are nearby.

### Launch altitude

The final orbit altitude of a satellite is determined by the fuel and the rocket power:

* The **firework rocket flight duration** sets the base altitude, from **Y3000** (duration 0) to **Y6000**
  (duration 3 or more).
* The **gunpowder amount** adds up to **1000** extra blocks, scaled by the fullness of the gunpowder stack.
* A random deviation of **±50** blocks is applied.

The launch consumes the whole gunpowder stack, one firework rocket and one satellite.

### Methods

The peripheral name of the Satellite Launcher is `satellite_launcher`, you can wrap it via the peripheral functions
like `peripheral.wrap` or `peripheral.find`.

* `launch(): string` Launch the loaded satellite into orbit and return its UUID. Throws an error if the launcher is
  not ready.
* `isReady(): boolean, string` Whether the launcher is ready to launch. Returns `false` plus a reason code:
    * `"client_side"`: The call was made on the client. This should never happen.
    * `"launching"`: A launch sequence is already in progress.
    * `"empty"`: No satellite loaded.
    * `"no_firmware"`: The loaded satellite requires firmware to be flashed first (CPU satellites).
    * `"no_fuel"`: Missing gunpowder or firework rocket.
    * `"obstructed"`: The sky above the launcher is not clear.
    * `"occupied"`: A satellite is already orbiting above the same position.
    * `"crowded"`: Too many satellites orbiting nearby.
    * `"ready"`: The launcher is ready to launch.
* `getType(): string?` The type of the loaded satellite: `"classicperipherals:relay"`,
  `"classicperipherals:gps"` or `"classicperipherals:cpu"`. Returns `nil` if no satellite is loaded.
* `setChannel(channel: number): void` Set the channel of the launched satellite. It can be **any integer between 0
  and 65535 (inclusive)**.
* `getChannel(): number` Get the configured channel of the satellite yet to launch.
* `flash(firmware: string, label: string|nil): void` Flash firmware onto the loaded satellite. Only CPU satellites
  accept firmware. The firmware can be up to **64 KiB**.
* `destroy(uuid: string): boolean` Destroy an orbiting satellite by its UUID. Only works for satellites orbiting
  above chunks close to the launcher.
* `getStatus(uuid: string): ...` Get the status of an orbiting satellite. For CPU satellites, returns `true` when
  running, or `false` plus the trap cause and value when the firmware has crashed.
* `update(uuid: string, firmware: string): boolean` Over-the-air update of a CPU satellite firmware. The satellite
  must be restarted to apply the new firmware.
* `restart(uuid: string): void` Restart an orbiting CPU satellite.

### ROM programs

Two programs are provided in the ComputerCraft ROM:

* `satellite`: manage launches and orbiting satellites.
    * `satellite launch`: launch the loaded satellite and save its UUID to the `satellite.uuid` setting.
    * `satellite channel [channel]`: get or set the launcher channel.
    * `satellite [uuid] status`: get the status of a satellite.
    * `satellite [uuid] restart`: restart a CPU satellite.
    * `satellite [uuid] update <firmware path>`: upload new firmware to a CPU satellite.
    * `satellite [uuid] destroy`: destroy a satellite.
    * If no UUID is given, the one saved in the `satellite.uuid` setting is used.
* `flash <firmware> [label]`: flash a firmware file onto the loaded satellite.

## Satellite Dish

<div class="infobox" markdown>

| Label     | Value    |
|-----------|----------|
| **ID**    | `satellite` |
| **Since** | v0.7.0   |

</div>

The Satellite Dish is a peripheral able to send and receive messages from the satellite network. It works like a
modem, and must be placed against a solid block.

The dish can only transreceive when the sky is visible above it.

### Methods

The peripheral name of the Satellite Dish is `satellite`, you can wrap it via the peripheral functions like
`peripheral.wrap` or `peripheral.find`.

* `broadcast(data: string): void` Broadcast a message to the satellites of the network.
* `setChannel(channel: number): void` Set the channel of the dish. It can be **any integer between 0 and 65535
  (inclusive)**.
* `getChannel(): number` Get the channel of the dish.

### Events

Upon receiving a message from a satellite, the `satellite_message` event is fired to all computers connected to the
dish:

1. `string`: The event name. Always `satellite_message`.
2. `string`: The attachment name of the peripheral that received the message.
3. `string`: The message data.
4. `number`: The distance between the sender and the dish.

### Pocket computers and turtles

A `satellite` upgrade can be crafted and installed on Pocket Computers and Turtles, turning them into mobile satellite
dishes. Like the block dish, they can only transreceive when the sky is visible above them.

## Satellite types

Satellites are launched into orbit and orbit the world at high altitude. Each type of satellite has a different
behaviour:

| Type | Item | Can receive | Can run firmware |
|------|------|-------------|------------------|
| Relay | `satellite_relay` | Yes | No |
| GPS | `satellite_gps` | No | No |
| CPU | `satellite_cpu` | Yes | Yes |

### Relay satellite

The Relay satellite receives messages targeted at satellites and re-broadcasts them, extending the range of the
network. It can only receive and transmit messages to and from other satellites, not dishes.

### GPS satellite

The GPS satellite broadcasts its own coordinates once every second, in the format `x;y;z`, to all dishes on its
channel. Dishes receive these messages through the `satellite_message` event.

### CPU satellite

The CPU satellite is a programmable satellite. It runs a **RISC-V** (RV32IMF_Zicsr) machine executing firmware that you flash onto
it. Firmware can be flashed before launch with the `flash` method or program, or updated over-the-air with the
`update` method.

The machine has **64 KiB** of memory and executes **20,000 instructions per second** (configurable). If the firmware
crashes, the satellite automatically restarts after **5 seconds**.

The firmware has access to two devices:

#### `satellite` device

* `send(index: number, length: number, recipientType: number): number` Broadcast a message read from the machine
  memory. `recipientType` is `0` for satellites or `1` for dishes. Returns the number of bytes sent.
* `receive(index: number, length: number): number` Write the next incoming message into the machine memory.
  Returns the number of bytes received, or `0` if no message is available.
* `available(): number` Get the number of incoming messages.
* `size(): number` Get the size in bytes of the next incoming message.
* `sourceType(): number` Get the device type of the sender of the next incoming message: `0` for satellites, `1`
  for dishes.
* `setChannel(channel: number): number` Set the satellite channel, from 0 to 65535.
* `getChannel(): number` Get the satellite channel.
* `getDistance(): number` Get the distance between the satellite and the sender of the next incoming message.
* `destroy(): number` Destroy the satellite.

#### `world` device

* `getWorldTime(): number` Get the world day time.
* `getX(): number`, `getY(): number`, `getZ(): number` Get the position of the satellite.

An example of Satellite firmware in C language is available here: [Ale32bit/SatelliteFirmware](https://github.com/Ale32bit/SatelliteFirmware).
There is also a Rust version: [delightfulsov/satellite-rust](https://git.proto.land/delightfulsov/satellite-rust).

## Network

Satellites and dishes communicate through channels, like radio frequencies. Both must be tuned to the same channel,
an integer between **0** and **65535**, to exchange messages.

Messages are routed by **device type**:

* Dishes broadcast messages targeted at **satellites**.
* GPS satellites broadcast messages targeted at **dishes**.
* CPU satellites can target either with the `send` function.
* Relay satellites only forward messages targeted at satellites.

The maximum range of the network is **16384** blocks by default, configurable in the configuration file. The effective
range of a transmission is the maximum between the sender and the receiver range, measured on the horizontal (X/Z)
plane.

### Destruction

Destroying a satellite makes it fall back to the ground: the fall takes time, proportional to the altitude. If a
player is nearby when it lands, there is a chance (configurable) of the satellite striking and exploding near them.

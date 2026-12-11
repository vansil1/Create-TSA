<p align="center">
    <img src="src/main/resources/logo.png" alt="Create: TSA Logo" width="180">
</p>

<h1 align="center">
    Create: Train Signals and Announcements
</h1>

<p align="center">
    <i>Bring your Create railway network to life.</i>
</p>

<p align="center">
    <img src="https://img.shields.io/badge/Minecraft-1.21.1-green" alt="Minecraft">
    <img src="https://img.shields.io/badge/Modloader-NeoForge-orange" alt="NeoForge">
    <img src="https://img.shields.io/badge/Create-6.0.10-blue" alt="Create">
    <img src="https://img.shields.io/badge/Java-21-red" alt="Java">
    <img src="https://img.shields.io/badge/Status-In%20Development-yellow" alt="Status">
</p>

<p align="center">
    <a href="https://github.com/vansil1/Create-TSA/releases">Releases</a>
    ·
    <a href="https://github.com/vansil1/Create-TSA/issues">Report a Bug</a>
    ·
    <a href="https://github.com/vansil1/Create-TSA/issues">Request a Feature</a>
</p>

---

## About

**Create: Train Signals and Announcements (TSA)** is an addon
for Create that brings realistic railway audio systems to Minecraft.

From departure warning signals and automatic passenger announcements
to a centralized Audio Manager, TSA aims to create a more immersive
and authentic railway experience.

The mod integrates directly into Create's train schedule system,
allowing players to customize announcements for individual trains
and stations.

## Table of Contents

- [Features](#features)
- [Requirements](#requirements)
- [Installation](#installation)
- [Usage](#usage)
- [Custom Audio Files](#custom-audio-files)
- [Configuration](#configuration)
- [Sound Attenuation](#sound-attenuation)
- [Building from Source](#building-from-source)
- [Roadmap](#roadmap)
- [Development Status](#development-status)
- [AI-Assisted Development](#ai-assisted-development)
- [Contributing](#contributing)
- [Credits](#credits)

## Features

### Departure Warning Signals

- Automatic warning signals before train departure
- Configurable warning time (default: 5 seconds)
- Individual activation through the Create schedule GUI
- Customizable departure sounds
- Dynamic, non-linear distance-based sound attenuation
- Configurable sound range and volume
- Prevention of repeated warnings during the same station stop

### Passenger Announcements

- Automatic next-stop announcements after departure
- Arrival announcements before reaching the destination
- Optional exit-side announcements
- Moving audio sources that follow the train
- Support for modular and complete audio recordings
- Individual announcement settings for each destination
- Optional announcement gong
- Intelligent station name matching
- Support for platform numbers and additional station name suffixes

### Delay Announcements

- Automatic detection of occupied railway sections
- Passenger announcements when waiting at red signals
- Support for standard signals and chain signals
- Detection of occupied sections along the relevant signal chain
- Configurable waiting time before an announcement
- No repeated announcements during the same signal stop
- Distinction between occupied tracks and Redstone restrictions

### Audio Manager

A built-in graphical interface for managing custom audio files
directly in Minecraft.

- Import audio files through a file selection dialog
- Replace existing audio files
- Rename and delete custom recordings
- Search and filter the audio library
- Preview individual audio files
- Preview modular and complete announcements
- Automatic sound registration
- Reload audio resources without restarting Minecraft

### Multiplayer

- Centralized server-side audio storage
- Automatic audio synchronization between server and clients
- Administrator permissions for audio management
- World-specific audio libraries
- Persistent custom audio files outside the mod JAR
- Automatic synchronization for newly connected players

## Requirements

| Dependency | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| Mod Loader | NeoForge |
| Create | 6.0.10 |
| Java | 21 |

Create: TSA requires the Create mod and its dependencies.

## Installation

1. Install NeoForge for Minecraft 1.21.1.
2. Install Create and its required dependencies.
3. Download Create: TSA from [GitHub Releases](https://github.com/vansil1/Create-TSA/releases) once available, or build it from source.
4. Place the mod JAR in your Minecraft `mods` folder.
5. Launch Minecraft.

> [!IMPORTANT]
> For multiplayer, the same version of Create: TSA must be
> installed on both the server and all clients.

## Usage

### Departure Signals

1. Open a Create train schedule.
2. Select your destination.
3. Add the **Wait with Departure Signal** condition.
4. Configure the waiting time.

The train will automatically play a warning signal before
the scheduled departure.

Standard Create waiting conditions remain available for
station stops without departure signals.

### Passenger Announcements

Create: TSA adds two announcement-enabled destination
instructions to the schedule GUI.

| Destination Type | Description |
| --- | --- |
| Standard destination | No passenger announcements |
| Modular announcement | Combines individual audio recordings |
| Complete announcement | Plays prerecorded announcements |

The exit side can optionally be configured for each destination:

- Left
- Right
- Both sides
- No exit-side announcement

Next-stop announcements are played after departure,
while arrival announcements are triggered shortly before
the train reaches its destination.

### Delay Announcements

When a train is waiting at a red signal because another
train occupies a relevant track section, TSA can
automatically play a passenger delay announcement.

Both standard signals and chain signals are supported
by the current implementation.

The waiting time before the announcement can be configured.

By default, the announcement is triggered after
10 seconds of waiting and is played only once per signal stop.

An example announcement:

> Dear passengers, our journey is currently delayed because
> the tracks ahead are still occupied by another train.
> Thank you for your understanding.

The announcement can be replaced with a custom audio recording
through the Audio Manager.

### Audio Manager

| Key / Command | Action |
| --- | --- |
| `J` | Open the Audio Manager |
| `/tsa audio` | Open the Audio Manager |
| `/tsa reload` | Synchronize the audio library |

The default key binding can be changed in Minecraft's
control settings.

The Audio Manager allows administrators to manage the
server's audio library without rebuilding the mod.

#### Permissions

| Action | Player | Administrator |
| --- | :---: | :---: |
| Open Audio Manager | Yes | Yes |
| View audio files | Yes | Yes |
| Preview audio files | Yes | Yes |
| Import audio files | No | Yes |
| Replace audio files | No | Yes |
| Rename audio files | No | Yes |
| Delete audio files | No | Yes |

Administrator permissions require an operator permission
level of at least 2.

## Custom Audio Files

Create: TSA supports custom audio recordings in the
**OGG Vorbis** format.

Mono recordings are required by the Audio Manager and
recommended for spatial audio.

Custom recordings can be imported directly through the
Audio Manager.

No recompilation or external sound registration script
is required for centrally managed audio files.

### Audio Library Structure

The centralized audio library is stored inside the world
directory.

```text
world/
└── create_tsa/
    └── audio/
        ├── departure.ogg
        └── announcements/
            ├── gong.ogg
            ├── next_stop.ogg
            ├── arrival.ogg
            ├── exit_left.ogg
            ├── exit_right.ogg
            ├── exit_both.ogg
            ├── signal_delay.ogg
            ├── stations/
            │   ├── olching.ogg
            │   ├── birchdorf.ogg
            │   └── muenchen_hauptbahnhof.ogg
            └── complete/
                └── olching/
                    ├── next_stop.ogg
                    └── arrival.ogg
```

Custom audio files are stored outside the mod JAR,
allowing them to remain available across mod updates.

### Modular Announcements

Modular announcements combine individual audio recordings
into a complete announcement.

```text
gong.ogg
    ↓
next_stop.ogg
    ↓
stations/olching.ogg
```

For arrival announcements with exit-side information:

```text
gong.ogg
    ↓
arrival.ogg
    ↓
stations/olching.ogg
    ↓
exit_right.ogg
```

This allows new stations to be added without recording
every possible announcement individually.

### Complete Announcements

Complete announcements use prerecorded audio files
for individual stations.

```text
announcements/complete/olching/next_stop.ogg
announcements/complete/olching/arrival.ogg
```

This option provides more natural speech and greater
flexibility when creating custom announcements.

The announcement gong and optional exit-side information
are added separately.

### Station Naming

Station names are automatically converted into
audio-compatible identifiers.

| Station Name | Audio Filename |
| --- | --- |
| Olching | `olching.ogg` |
| München Hauptbahnhof | `muenchen_hauptbahnhof.ogg` |
| Birchdorf West | `birchdorf_west.ogg` |
| Hauptbahnhof | `hauptbahnhof.ogg` |

### Intelligent Station Name Matching

Create: TSA supports additional station name suffixes,
such as platform numbers or custom identifiers.

This allows multiple Create stations to share the same
announcement without requiring duplicate audio files.

| Station Name | Matching Audio Filename |
| --- | --- |
| Olching Gleis 1 | `olching.ogg` |
| Olching Platform 2 | `olching.ogg` |
| Birchdorf Gl. 2 | `birchdorf.ogg` |
| Birchdorf (Gleis 3) | `birchdorf.ogg` |
| München Hauptbahnhof Gleis 4 | `muenchen_hauptbahnhof.ogg` |

The mod always prioritizes the most specific available
audio recording.

For example, a station named `Birchdorf West Gl. 2`
will be resolved in the following order:

```text
birchdorf_west_gl_2.ogg
birchdorf_west_gl.ogg
birchdorf_west.ogg
birchdorf.ogg
```

The first available recording will be selected.

This feature works with both modular and complete
announcements, including the Audio Manager preview.

> [!TIP]
> You only need one recording per station, regardless
> of how many platforms the station has.
>
> Additional platform-specific recordings can optionally
> be provided and will take priority.

### Audio Requirements

| Property | Requirement |
| --- | --- |
| Format | OGG Vorbis |
| Channels | Mono |
| Sample rate | 8,000–48,000 Hz |
| Maximum file size | 4 MiB |
| Maximum library size | 32 MiB |
| Maximum number of files | 256 |

## Configuration

The configuration file is located at:

```text
config/create_tsa-common.toml
```

### Departure Signals

```toml
[departure]
    enabled = true
    warningSeconds = 5
    volume = 1.0
    maxRange = 64
    fullVolumeRange = 8
    attenuationExponent = 1.5
```

| Parameter | Default | Description |
| --- | --- | --- |
| `enabled` | true | Enable departure signals |
| `warningSeconds` | 5 | Time before scheduled departure |
| `volume` | 1.0 | Base sound volume |
| `maxRange` | 64 | Maximum audible distance |
| `fullVolumeRange` | 8 | Radius with full volume |
| `attenuationExponent` | 1.5 | Sound attenuation curve exponent |

### Passenger Announcements

```toml
[announcements]
    enabled = true
    nextStopEnabled = true
    arrivalEnabled = true
    gongEnabled = true

    afterDepartureSeconds = 5
    arrivalDistance = 100

    volume = 1.0
    maxRange = 12

    signalDelayEnabled = true
    signalDelaySeconds = 10
```

| Parameter | Default | Description |
| --- | --- | --- |
| `enabled` | true | Enable passenger announcements |
| `nextStopEnabled` | true | Enable next-stop announcements |
| `arrivalEnabled` | true | Enable arrival announcements |
| `gongEnabled` | true | Enable the announcement gong |
| `afterDepartureSeconds` | 5 | Delay after departure |
| `arrivalDistance` | 100 | Distance before arrival |
| `volume` | 1.0 | Base announcement volume |
| `maxRange` | 12 | Announcement hearing range |
| `signalDelayEnabled` | true | Enable delay announcements |
| `signalDelaySeconds` | 10 | Minimum waiting time at a signal |

## Sound Attenuation

Create: TSA uses a configurable, non-linear attenuation
curve for departure signals.

Unlike standard linear attenuation, this system allows
sounds to remain audible over longer distances while
gradually reducing their volume.

The following parameters can be customized:

- Maximum audible distance
- Full-volume radius
- Base volume
- Attenuation exponent

The sound attenuation is updated dynamically according
to the player's distance from the sound source.

This allows the audio system to be adapted to anything
from small railway stops to large central stations.

## Building from Source

Clone the repository:

```bash
git clone https://github.com/vansil1/Create-TSA.git
cd Create-TSA
```

### Windows

```powershell
.\gradlew.bat build
```

### Linux / macOS

```bash
./gradlew build
```

The compiled JAR will be available in:

```text
build/libs/
```

### Development Environment

- IntelliJ IDEA
- Java Development Kit 21
- Gradle
- NeoForge ModDevGradle

To launch the development client:

**Windows**

```powershell
.\gradlew.bat runClient
```

**Linux / macOS**

```bash
./gradlew runClient
```

## Roadmap

### Core Features

- [x] Automatic departure warning signals
- [x] Create schedule GUI integration
- [x] Custom sound files
- [x] Non-linear sound attenuation
- [x] Next-stop announcements
- [x] Arrival announcements
- [x] Modular announcements
- [x] Complete announcements
- [x] Manual exit-side selection
- [x] Moving audio sources
- [x] In-game Audio Manager
- [x] Audio file selection dialog
- [x] Announcement previews
- [x] Server-side audio management
- [x] Automatic audio synchronization
- [x] Administrator permissions
- [x] Delay announcements
- [x] Intelligent station name matching
- [x] Platform suffix support
- [x] Chain signal detection

## Development Status

> [!NOTE]
> Create: TSA is currently under active development.
> Some features are experimental and may require
> additional testing.

### Known Limitations

- Departure signals are currently designed for simple
  time-based waiting conditions.
- Actual train departure may be delayed by railway signals.
- Exit-side announcements must be configured manually.
- Complex chain signal configurations may require further testing.
- Audio resource reloading may interrupt currently playing sounds.
- Renaming audio files does not automatically update
  existing references.
- Train walls do not provide realistic acoustic isolation.
- Station name matching may fall back to a shorter station
  name if a more specific recording is unavailable.

Bugs, feedback, and feature suggestions are welcome.

## AI-Assisted Development

This mod was developed primarily with the assistance of
artificial intelligence, with human guidance, testing,
and iterative refinement throughout the development process.

## Contributing

Contributions are welcome!

If you encounter an issue or have an idea for a new
feature, feel free to open an issue or submit a
pull request.

- [Report a Bug](https://github.com/vansil1/Create-TSA/issues)
- [Request a Feature](https://github.com/vansil1/Create-TSA/issues)
- [Pull Requests](https://github.com/vansil1/Create-TSA/pulls)

## Credits

Developed by **[vansil1](https://github.com/vansil1)**.

Built upon the amazing work of:

- [Create](https://github.com/Creators-of-Create/Create)
- [NeoForge](https://neoforged.net/)
- The Minecraft modding community

Create: TSA is an independent addon and is not officially
affiliated with the Create development team or Mojang Studios.

---

<p align="center">
    <img src="src/main/resources/logo.png" alt="TSA Logo" width="60">
</p>

<p align="center">
    <i>Making Minecraft railways sound like real railways.</i>
</p>
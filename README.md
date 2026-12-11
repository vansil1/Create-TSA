# Create: Train Signals and Announcements (TSA)

*Bring your Create railway network to life.*

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green)
![NeoForge](https://img.shields.io/badge/Modloader-NeoForge-orange)
![Create](https://img.shields.io/badge/Create-6.0.10-blue)
![Java](https://img.shields.io/badge/Java-21-red)
![Status](https://img.shields.io/badge/Status-In%20Development-yellow)

## About

**Create: Train Signals and Announcements (TSA)** is an addon
for Create that brings realistic railway audio systems to Minecraft.

From departure warning signals and passenger announcements
to a centralized Audio Manager, TSA creates a more immersive
and authentic railway experience.

The mod integrates directly into Create's train schedule system,
allowing players to customize announcements for individual
trains and stations.

## Features

### Departure Warning Signals

- Automatic warning signals before train departure
- Configurable warning time (default: 5 seconds)
- Individual activation through the Create schedule GUI
- Customizable departure sounds
- Dynamic, non-linear distance-based sound attenuation
- Configurable sound range and volume

### Passenger Announcements

- Automatic next-stop announcements after departure
- Arrival announcements before reaching the destination
- Optional exit-side announcements
- Moving audio sources that follow the train
- Support for modular and complete audio recordings
- Individual announcement settings for each destination

### Delay Announcements

- Automatic detection of occupied railway sections
- Passenger announcements when waiting at red signals
- Configurable waiting time before an announcement
- No repeated announcements during the same signal stop
- Distinction between occupied tracks and Redstone restrictions

### Audio Manager

A built-in graphical interface for managing custom audio files
directly in Minecraft.

- Import and replace OGG audio files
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

## Requirements

| Dependency | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| Mod Loader | NeoForge |
| Create | 6.0.10 |
| Java | 21 |

## Installation

1. Install NeoForge for Minecraft 1.21.1.
2. Install Create and its required dependencies.
3. Download Create: TSA from GitHub Releases once available,
   or build it from source.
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
- No announcement

### Delay Announcements

When a train is waiting at a red signal because another
train occupies the relevant track section, TSA can
automatically play a passenger delay announcement.

The waiting time before the announcement can be configured.

### Audio Manager

| Key / Command | Action |
| --- | --- |
| `J` | Open the Audio Manager |
| `/tsa audio` | Open the Audio Manager |
| `/tsa reload` | Synchronize the audio library |

The default key binding can be changed in Minecraft's
control settings.

## Custom Audio Files

Create: TSA supports custom audio recordings in the
**OGG Vorbis** format.

Mono recordings are recommended for spatial audio.

Custom recordings can be imported directly through the
Audio Manager.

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
            │   └── muenchen_hauptbahnhof.ogg
            └── complete/
                └── olching/
                    ├── next_stop.ogg
                    └── arrival.ogg
```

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

### Station Naming

Station names are automatically converted into
audio-compatible identifiers.

| Station Name | Audio Filename |
| --- | --- |
| Olching | `olching.ogg` |
| München Hauptbahnhof | `muenchen_hauptbahnhof.ogg` |
| Birchdorf West | `birchdorf_west.ogg` |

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
- [x] In-game Audio Manager
- [x] Server-side audio management
- [x] Automatic audio synchronization
- [x] Delay announcements

## Development Status

> [!NOTE]
> Create: TSA is currently under active development.
> Some features are experimental and may require
> additional testing.

## AI-Assisted Development

This mod was developed primarily with the assistance of
artificial intelligence, with human guidance, testing,
and iterative refinement throughout the development process.

Bugs, feedback, and feature suggestions are welcome.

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

*Making Minecraft railways sound like real railways.*
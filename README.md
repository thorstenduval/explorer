# Explorer

Explorer builds **Orcs & Elves** (the 2007 phone game by Electronic Arts, developed by Fountainhead Entertainment) into a
native desktop app, from **your own copy** of the game. macOS and Linux.

It contains none of the game: no game file, no game code. Your copy of the game is the only source of it.

## How it works

1. You choose your own `.jar` (version 1.3.38, Nokia 6280). Explorer checks its SHA-256.
2. It downloads two open-source tools once, each checked against a fixed SHA-256: the **jadx** decompiler (Apache-2.0).
3. jadx turns the classes in *your* jar back into Java, using `mappings/names.mapping` (real names for the classes, fields and methods).
4. `patch/fixes.patch` corrects what the decompiler gets wrong. It holds only replacement lines, each region guarded by a hash
   of the text it replaces, so it only fits the exact tested jar and tool version.
5. The result is compiled together with `shim/` (a MIDP 2.0 phone-API layer on Java SE: screen, keys, saves, music) and packed
   into `Explorer.app` (macOS) or `Explorer/bin/Explorer` (Linux).

The only network access is step 2. Nothing is sent anywhere.

## You need

- Your own copy of the game, Nokia 6280 build, version 1.3.38 (`091b723cefb20c178d90d3570a68c037afb1dd05a679167a2da87ea422156f9a`).
  It is not included. Other versions will stop at the hash check.
- A JDK 17 or newer (not just a JRE) with `javac` and `jpackage`. Tested with JDK 25 on macOS.
  Without `jpackage` you get a plain `explorer.jar` (`java -jar explorer.jar`).
- Internet for the first build (about 75 MB of tools). Offline: put the file `jadx-1.5.6.zip` into a `tools/` folder here.

## Use

```
tar xzf explorer-kit.tar.gz && cd explorer
./explorer.sh                                   # window
./explorer.sh --build game.jar [--out folder]   # without a window
```

The app and your saves (`saves/`) go to `~/Documents/Explorer` unless you choose another folder. Building takes 1-2 minutes.

## Playing

| Key | Does |
|---|---|
| Arrows | Move, turn |
| Enter or Space | Fire, select |
| Z / X | Left / right softkey (Map, Menu, Back) |
| 0 | Menu |
| 1 / 3 | Strafe left / right |
| 7 / `*` | Next / previous weapon |
| 9 | Wait a turn |
| Backspace | Clear, back |

Music uses Java's built-in MIDI synthesizer. A SoundFont named `soundfont.sf2` in the Explorer folder is used if present;
`-Doe.midiout=<device>` sends music to a MIDI device, `-Doe.mute=true` turns it off.

## Legal

Orcs & Elves and its name belong to their owners. This project is not affiliated with or endorsed by Electronic Arts or
Fountainhead Entertainment and does not distribute the game. You are responsible for where your copy comes from.
The code, the mapping file and the patch in this kit are under the MIT License (`LICENSE`), which does not cover the game.
jadx is Apache-2.0 and is downloaded from its own release page, not redistributed here.

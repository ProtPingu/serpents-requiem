# Serpent's Requiem

A RuneLite plugin that shows the current and next Zulrah phase, where to stand and what to pray.
You turn the pages: it never reads her form, position or attacks.

A box with a map showing where Zulrah is, where to stand, what to pray, and the next phase. White is now, yellow is next.

| Key | What it does |
| --- | --- |
| Ctrl+Z | Open the guide, then next phase. Press each time Zulrah dives |
| Ctrl+1 / 2 / 3 | She turned green / blue / red, when the guide asks. When she can only be green, 1 and 2 are the two places she can be |
| Ctrl+X | Undo the last press, even if it started a new rotation |
| Ctrl+C | Start the Jad prayer timer, on her first attack of that phase |
| Ctrl+Q | Close |
| Ctrl+Shift+C / Ctrl+Shift+V | Copy your tiles as a code / load a code from your clipboard |

**Set your own keys** under **Keys** in the plugin's settings: click a key there and press the one you want. The guide and
prompts show your keys. If one is used twice, or RuneLite's Chat Commands plugin takes it, chat tells you.

**Key prompts** at the top of the screen say which key comes next. Once a phase has been learned they count you in:
"Get ready: Ctrl+Z in 3", then "Press Ctrl+Z now". Turn them off with the switch of the same name.

**Point your camera south** so the map lines up: left on the map is left on your screen. After the first full rotation Zulrah
can break the pattern, so trust what you see over the guide.

## Colors and icons

- **Form colors:** set the mage, range and melee colors. Dark ones are lightened for text so you can still read it.
- **Phase overlays:** icons for the prayers in order, and how many attacks, venom volleys and snakeling orbs the phase has.
  Each can be turned off.
- **Weakness:** whether to hit her with magic or ranged.

The icons are from Zulrah Helper (BSD 2-Clause, license included next to them).

## At the shrine

These work without a key press, and each has a switch:

- **Open and close by itself:** the guide opens on page 1 when you arrive and closes when you leave or she dies. You still
  press Ctrl+Z at every dive.
- **Highlight snakelings:** outlines them in a color you choose.
- **Recoil reminder:** while snakelings are out, tells you to put on the ring of recoil in your inventory, with a voice cue. It
  stays quiet when you wear one, or a ring of suffering with recoil, or didn't bring one.
- **Kill times:** after each kill, chat shows the time, your best, your average and kills an hour.

## Is it allowed?

It isn't an approved plugin, and using it is at your own risk. Jagex's
[guidelines](https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1) ban showing "which prayer to use in
any combat situation", and that line has no exception for hand-triggered tools. They do allow manually triggered boss cues and
tiles you marked yourself. For a lower-risk setup,
turn off **Prayer help** at the top of the settings: it removes prayers from the box, tiles, voice and Jad timer at once.

## Voice

As each phase starts it says her color, "move" if you need a different spot, and the prayer. It says "3, 2, 1, dive" before
she goes under. Each of these can be turned off.

- **It learns the dive timing from you.** There's no reliable public list of phase lengths, so the first time you go through a
  phase the box says "Learning", and from then on it counts down. Lengths are saved between sessions.
- **It counts game ticks, not seconds**, so the callouts stay in step when the server lags. Lengths learned by older versions
  are in seconds and are learned again.
- **Press Ctrl+Z at every dive**, even when you have to pick her color: press it as she dives, then Ctrl+1, 2 or 3 when she
  comes up. If you only pick, the phase before and after can't be timed.
- The first phase of a kill has no countdown, because it depends on when you open the guide.
- A stray press is ignored or outvoted: it uses the middle value of your last five.

## Jad phase timer

In the phase where she swaps between ranged and magic, press **Ctrl+C on her first attack**. It then calls each prayer swap
every 3 ticks and shows it in the box and on your tile. If you were early or late, it stays that much off, so go by her
attacks if they disagree. It stops by itself after her last attack, or when you change page. Pressing Ctrl+C again starts
over from the first attack. Turn it off with **Jad prayer timer**.

## Tiles on your screen

The guide lights up the tile to stand on, with a bouncing arrow, and outlines the next one. Mark the spots once first:

1. Go to the shrine. Zulrah doesn't attack in the first phase, but it fills the area with venom, so be quick or teleport out
   and come back. Marked tiles are saved as you go.
2. With the guide closed, press **Ctrl+M** and face south.
3. Point at the tile the box asks for and press **Ctrl+M**. Tiles outside the shrine are refused. Ctrl+Z skips a spot, Ctrl+X goes back, Ctrl+Q stops.

Each tile also shows the prayer to use, the next swap and a short phase note. Turn that off with **Prayer and notes on tiles**.

In the **red phase** a second, red tile shows where to step when the tail winds up. There are three of those to mark, one for
each place you stand for red. If you marked your five spots before these existed, Ctrl+M starts at the first missing one.

To fix one later, press Ctrl+M with the guide open: it re-marks the current spot, or in the red phase the tail tile.

The guide only moves when you press a key. Jagex bans automatic phase prediction and stand-here markers,
but exempts tiles you marked yourself, which is why there are no built-in ones. Don't connect it to game events.

Rotations are from the [OSRS Wiki](https://oldschool.runescape.wiki/w/Zulrah/Strategies). Standing spots follow
[Zulrah Helper](https://github.com/while-loop/runelite-plugins/tree/zulrah-helper) by while-loop and raiyni (BSD 2-Clause).

Tiles you marked in the Overlord plugin are copied over the first time this one starts. Overlord has the same guide on the
same keys, so if you ever load both in one client, turn one of them off.

## Run it

You need a Java JDK, version 17 or newer (for example Temurin from https://adoptium.net), and an internet connection the
first time, because it downloads RuneLite and the build tools.

From this folder:

    .\gradlew.bat run

This opens a RuneLite developer client with Serpent's Requiem loaded, using your normal RuneLite settings.
The regular RuneLite app can't load plugins from a folder.

### Logging in with a Jagex account

The developer client can't use the Jagex Launcher directly. RuneLite's documented way around that:

1. Open **RuneLite (configure)** from the Start menu.
2. Put `--insecure-write-credentials` in **Client arguments** and save.
3. Start RuneLite once through the Jagex Launcher.
4. Run Serpent's Requiem with the command above. It will be logged in.

This writes `.runelite\credentials.properties` in your user folder. **Anyone with that file can log in to your
account**, so never share it. Delete it when you're done, and remove the argument again.

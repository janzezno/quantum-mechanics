---
navigation:
  title: Quantum Scanner
  parent: qubits/qubits.md
  position: 110
  icon: qmech:quantum_scanner
item_ids:
  - qmech:quantum_scanner
---

# The Quantum Scanner

<ItemImage id="qmech:quantum_scanner" scale="4" />

The Quantum Scanner is a handheld tool that tells you whether there's ore within 20 blocks of you, and points a needle
toward it. Each scan uses up 36 prepared [Qubit Cells](qubit_cell.md) and leaves the empty cells behind in its
magazine.

See also: [Ramsey sensing](../theory/scanner.md)

<ResearchLocked research="qmech:superposition">

## Using it

1. Prepare some |+⟩ cells the way [Qubits](qubits.md) shows, with a Qubit Generator followed by a Gate Station set to
   **H**.
2. Sneak and use the scanner to open its screen, then pick a target.
3. Press **Load**. The scanner takes the prepared cells from your inventory, up to 252 cells, which is seven scans. For
   every cell it takes, it puts a spent empty cell back in that slot, as long as it still has spent cells to give.
4. Use the scanner. It reads all around you, so it doesn't matter which way you're facing. Each scan uses exactly 36
   cells. If there are fewer than that loaded, it doesn't use any and tells you so.

**Unload** gives you back the prepared cells first and then the empty ones, as far as your inventory has room. Empty
cells can be refilled at your Qubit Generator, or you can use a [Scanner Dock](scanner_dock.md) to refill the scanner
automatically.

The result of a scan is written out in plain words:

- **Niobium Ore within 20 blocks** means it found some, and says whether it's above you, below you or level with you.
  The needle points the way.
- **No Niobium Ore within 20 blocks** means there's none in range. Move more than 20 blocks before you scan again.
- **Can't tell: the cells have lost coherence** means your cells are too old. Load some fresher ones.
- **Can't read: the cells aren't in |+⟩** means you loaded cells in some other state, like |−⟩.

Hover over the reading on the scanner's screen to see the numbers behind it.

## Targets

The scanner looks for one kind of ore at a time, which you pick with the arrows on its screen. It recognizes ores by
their common tag. That covers coal, copper, iron, gold, redstone, lapis, emerald, diamond, nether quartz, ancient
debris, niobium and monazite, plus ores like osmium, tin or uranium if a mod in your pack adds them. Deepslate and
nether variants count too. A new scanner starts out set to niobium.

Coal, iron and copper are within 20 blocks almost anywhere underground, so scanning for them nearly always finds
something. The needle then points along the combined pull of every block in range, which usually means toward the
nearest or biggest vein. The scanner is really worth its cells when you're looking for rare ores.

## Homing in

After a find, the needle points toward the ore, whether it's level with you or far below. Turn until the needle points
straight ahead, and the ore is in front of you, above, below or level, as the scan said. The needle turns as you turn,
but it always shows the direction measured from the spot where you scanned. That direction is accurate to about 30°,
so scan again after moving to get a fresh one.

A good rhythm is to walk about six blocks in the needle's direction and scan again. From the edge of the range, it
usually takes three to five scans. Take shorter steps if the reading says the ore is below you. If the needle suddenly
points back the way you came, the vein is probably under your last few steps. Ore above you works the same way.

When you're right above or below the ore, the needle may swing around wildly, because there's no horizontal direction
left to show. After a scan that found nothing, it spins. Every vein in range pulls on the needle, but nearby blocks
pull the hardest, so it usually points toward the closest one.

## How reliable it is

These numbers assume the default [coherence times](../theory/decoherence.md) in quiet plains. If your pack doubles T₂,
the 10-minute row applies after 20 minutes instead.

| Cells | A single ore block within 20 blocks | Over bare rock |
|---|---|---|
| Fresh | found about 49,999 times in 50,000 | "none" 996 scans in 1,000 |
| 5 minutes warm | found about 5 scans in 6 | "none" about 7 scans in 10 |
| 10 minutes warm | found about 1 scan in 2 | "none" about 1 scan in 2 |
| 20 minutes warm | found about 1 scan in 8 | mostly "lost coherence" |

Over bare rock, about one scan in 265 claims there's ore when there isn't. Scanning again sorts it out, since a false
find rarely happens twice in a row. Going the other way, a scan almost never says "none" when there is ore in range,
even with warm cells: about 3 scans in 100 after 20 minutes, and fewer before that.

## Keeping the cells fresh

A cell you carry around in plains loses its coherence over about 20 minutes, the same as one left warm in a Qubit
Storage. After 20 minutes, scans mostly come back saying the cells have lost coherence. Cells kept in a
[Qubit Storage](qubit_storage.md) with a [Cryocooler](cryocooler.md) and a [Decoherence Shield](decoherence_shield.md)
stay fresh for hours, and so does a scanner waiting in a cooled and shielded [Scanner Dock](scanner_dock.md). Once they're in the scanner, they decohere according to
wherever you're standing.

## Recipe

<RecipeFor id="qmech:quantum_scanner" />

</ResearchLocked>

---
navigation:
  title: Photonic Generator
  parent: photoelectric/photoelectric_effect.md
  position: 30
  icon: qmech:photonic_generator
item_ids:
  - qmech:photonic_generator
  - qmech:silicon_solar_cell
  - qmech:selenium_solar_cell
---

# Photonic Generator

<BlockImage id="qmech:photonic_generator" scale="4" />

Generate FE from sunlight or receive it from a [Power Laser](power_laser.md).
The order of the solar cells sets the output.

[Theory · Solar cells and laser power](../theory/solar.md)

<ResearchLocked research="qmech:photoelectric_effect">

## Using it

**Automation** — Set an energy face to **Out** and connect a cable. Hoppers can insert and remove cells.
Set the loading face to **In** and turn off unused item faces to keep the cells installed.

The cells face the sky on the generator's top, so the top needs open sky. Glass lets the sunlight through; any other
block shades it, leaves included. The generator has two cell slots. Light reaches the top cell first, and the bottom
cell gets only what the top one lets through. It sends its FE out of its energy output faces, as the
[Basic Generator](../getting_started/basic_generator.md) does, up to 120 FE per tick, and stores 20,000 FE.

At a clear noon:

| Cells, top over bottom | Output |
|---|---|
| Silicon alone | 45 FE/t |
| Selenium alone | 31.2 FE/t |
| Selenium over silicon | 58.3 FE/t |
| Silicon over selenium | 45 FE/t: the selenium gets nothing |

Output follows the sun's height, so mornings and evenings give less and nights nothing. Rain clouds let through 30 % of
the light and a thunderstorm 10 %, except in biomes where it never rains. Over a whole day and night a generator makes a
little under 40 % of its noon output. The panel shows the sunlight, how much of it the cells keep, and the output.

After Beamed Power the generator's front can also take the beam of a [Power Laser](power_laser.md): FE sent
across a gap as light. The same cells turn it back into FE, so sunlight and beam add up, and a beam works at night and
underground. The panel's beam line shows the laser's wavelength and how much of its light the cells keep.

<Row>
  <ItemImage id="qmech:silicon_solar_cell" scale="3" />
  <ItemImage id="qmech:selenium_solar_cell" scale="3" />
</Row>

The Silicon Solar Cell is a doped silicon wafer with copper contacts. The Selenium Solar Cell is Fritts's cell:
[selenium](../getting_started/selenium.md) on an iron plate under a gold film thin enough to see through.

<RecipeFor id="qmech:photonic_generator" />

<RecipeFor id="qmech:silicon_solar_cell" />

<RecipeFor id="qmech:selenium_solar_cell" />

</ResearchLocked>

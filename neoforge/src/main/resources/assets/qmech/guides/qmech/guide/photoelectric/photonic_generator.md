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

# The Photonic Generator

<BlockImage id="qmech:photonic_generator" scale="4" />

The Photonic Generator makes FE from sunlight, or from the beam of a [Power Laser](power_laser.md). How much it makes
depends on which solar cells you put in it and in what order.

See also: [Solar cells and laser power](../theory/solar.md)

<ResearchLocked research="qmech:photoelectric_effect">

## Using it

The cells sit on top of the generator facing the sky, so the top needs a clear view of the sky. Glass lets sunlight
through, but any other block shades it, leaves included.

There are two cell slots. Light hits the top cell first, and the bottom cell only gets whatever the top one lets
through. Like the [Basic Generator](../getting_started/basic_generator.md), it sends FE out of its energy output faces,
up to 120 FE per tick, and it stores 20,000 FE.

Output at noon on a clear day:

| Cells, top over bottom | Output |
|---|---|
| Silicon alone | 45 FE/t |
| Selenium alone | 31.2 FE/t |
| Selenium over silicon | 58.3 FE/t |
| Silicon over selenium | 45 FE/t (the selenium gets nothing) |

The output follows the height of the sun, so you get less in the morning and evening and nothing at night. Rain clouds
let through 30 % of the light and thunderstorms 10 %, except in biomes where it never rains. Averaged over a full day
and night, a generator makes a bit under 40 % of its noon output. The panel shows the sunlight, how much of it the
cells keep, and the output.

Once you have Beamed Power, the front of the generator can also take the beam from a [Power Laser](power_laser.md),
which is FE sent across a gap as light. The same cells turn the beam back into FE, so sunlight and beam add up, and a
beam keeps working at night and underground. The beam line on the panel shows the laser's wavelength and how much of
its light the cells keep.

## Solar cells

<Row>
  <ItemImage id="qmech:silicon_solar_cell" scale="3" />
  <ItemImage id="qmech:selenium_solar_cell" scale="3" />
</Row>

The Silicon Solar Cell is a doped silicon wafer with copper contacts. The Selenium Solar Cell is the same design
Charles Fritts used: [selenium](../getting_started/selenium.md) on an iron plate, under a layer of gold so thin you can
see through it.

## Automation

Set an energy face to **Out** and hook up a cable. Hoppers can put cells in and take them out. Set the face you load
from to **In** and turn off the other item faces so the cells stay put.

## Recipes

<RecipeFor id="qmech:photonic_generator" />

<RecipeFor id="qmech:silicon_solar_cell" />

<RecipeFor id="qmech:selenium_solar_cell" />

</ResearchLocked>

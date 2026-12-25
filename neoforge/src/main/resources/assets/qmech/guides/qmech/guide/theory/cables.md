---
navigation:
  title: Resistance and superconductivity
  parent: theory/theory.md
  position: 110
  icon: qmech:niobium_cable
---

# Resistance and superconductivity

A current going through a wire runs into resistance, and the wire heats up. That's the same heat a kettle or a toaster
makes on purpose. A real power line loses more the more current it carries, which is why power grids raise the
voltage, so they can send the same power with less current. Copper Cable keeps things simple and always loses the
same share of whatever it carries, as if it were always running at full load.

A superconductor has no resistance at all. So once you're able to cool things down to a few kelvin, a
[Niobium Cable](../qubits/niobium_cable.md) can carry power without losing any.

## Superconductivity

Below a certain critical temperature, some metals lose their electrical resistance completely. A current started in a
superconducting ring will keep flowing for years with nothing driving it. Niobium has the highest critical temperature
of any element, 9.2 K, which is why it's also used for superconducting qubits and for the cavities in particle
accelerators. Above that temperature niobium is just an ordinary metal, with about nine times the resistance of
copper.

Keeping a cable cold takes constant work. Heat leaks in through the insulation along its whole length, and the
coolers have to pump it out as fast as it comes in. Each cold head can handle the heat from a fixed length of cable.
If the coolers can't keep up, the line warms past its critical temperature and its resistance comes back all at once.
This is called a quench.

To try this in the lab, see [Niobium Cable](../qubits/niobium_cable.md).

---
navigation:
  title: Power lines
  parent: examples.md
  position: 7
---

# Power lines

When you need more than one Very High Voltage Cable carries, about 15 kW, or to reach far parts of your base, use
utility poles. They are too big for indoors, but cheap.

<Row>
  <ItemImage id="eln:utility_pole" />
  <ItemImage id="eln:utility_pole_w_dc_dc_converter" />
  <ItemImage id="eln:distribution_substation" />
  <ItemImage id="eln:dc_dc_converter" />
  <ItemImage id="eln:electrical_breaker" />
</Row>

## Basics

A power line is a cable without insulation: air is the insulator. Link two poles with **high voltage cable**: use it on
one, then on the other. At 12.8 kV the loss is very low, a little higher than Very High Voltage Cable but much cheaper.
Each line carries 20 A, about 250 kW.

A **Utility Pole with DC-DC Converter** joins the line to your cables: it takes 12.8 kV down to 3.2 kV for a cable at its
foot.

## Generation and transmission

Lines from the power station bring the power to a substation: see [the grid](grid.md) for the step-up and distribution
substations and the transmission towers.

## Distribution

1. From the substation, poles run along the street and give power wherever it is needed.
2. A pole with a transformer gives 3.2 kV; DC-DC converters take it down to 800 V for what needs that.
3. What needs less gets 800 V too, with its own converter: here one per house, giving 200 V.
4. At the end of each line, an **Electrical Breaker** for extra protection. Then the house is yours to wire.

This is one of many ways to use power lines; recloser and fuse cutout poles protect the streets, as in
[the grid](grid.md).

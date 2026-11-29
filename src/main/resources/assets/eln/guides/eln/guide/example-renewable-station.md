---
navigation:
  title: Renewable power station
  parent: examples.md
  position: 8
---

# Renewable power station

A power station on solar, wind and water only, feeding villages over 12.8 kV lines, with batteries for the weather and
the night.

<Row>
  <ItemImage id="eln:small_solar_panel" />
  <ItemImage id="eln:wind_turbine" />
  <ItemImage id="eln:water_turbine" />
  <ItemImage id="eln:electrical_anemometer_sensor" />
  <ItemImage id="eln:data_logger" />
  <ItemImage id="eln:life_oriented_battery" />
  <ItemImage id="eln:10a_diode" />
</Row>

## Solar

Four solar panels in series give the same voltage as the wind and water turbines.

They were connected to ground through a resistor (56 Ω) by a relay that a daylight sensor works, so that at night the
line does not sit at their voltage. Put a **diode** in, so power cannot flow from the station back to ground.

## Wind

**Wind turbines** on top of a building, with an **Electrical Anemometer Sensor** above it to measure the wind, and data
loggers inside for power, voltage, current and wind speed. A ground makes no sense here: the wind blows day and night.

## Water

**Water turbines** in a powerhouse, with more data loggers. Its lights run on their own water turbine and batteries, so
there is light even when the station is down. Downstairs, the batteries, the transformer, and a ground for the turbines:
when the water is shut off, a relay connects the turbines to ground through a 180 Ω resistor.

## Batteries

Sun, wind and water vary, by day and night, by wind speed, by water. A bank of 40 **life oriented batteries** evens it
out. See [batteries](batteries.md) for choosing a chemistry.

## The transformer station

DC-DC converters step the station's voltage up to 12.8 kV for the power lines to the villages. See
[power lines](example-powerline.md) and [solar and wind](renewables.md).

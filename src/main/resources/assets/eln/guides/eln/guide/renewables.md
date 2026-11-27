---
navigation:
  title: Solar and wind
  position: 6
item_ids:
  - eln:monocrystalline_solar_panel
  - eln:permanent_magnet_wind_turbine
  - eln:mppt_charge_controller
  - eln:200v_grid_tie_solar_inverter
  - eln:800v_grid_tie_solar_inverter
  - eln:200v_off_grid_solar_inverter
  - eln:small_diesel_generator
  - eln:large_diesel_generator
---

# Solar and wind

<Row>
  <ItemImage id="eln:monocrystalline_solar_panel" />
  <ItemImage id="eln:mppt_charge_controller" />
</Row>

A real solar panel gives its full power only at one voltage, about 80 % of its open-circuit voltage; a wind turbine
only at one rotor speed. Connected straight to a battery, they work wherever the battery puts them, often at half
their power.

## MPPT Charge Controller

It finds that best point by itself (maximum power point tracking) and charges the battery from it.

- **Front**: the + of the panels or turbine. **Back**: the + of the battery.
- **Right**: the common negative. Wire the − of the panels and of the batteries here: batteries are not grounded,
  so without it no current flows.
- Leave the charge voltage at 0: it finds how many 50 V batteries are in series and charges each to 54 V.
- It takes up to 300 V in, so two monocrystalline panels can go in series.

## The wind turbine

The permanent-magnet wind turbine simulates its rotor: the power of the wind grows with the cube of its speed, the
blades pitch to limit power above the rated wind, and feather in a storm. An MPPT controller keeps it at its best speed.

## Solar inverters

<ItemImage id="eln:200v_grid_tie_solar_inverter" />

The MPPT controller's tracking, feeding a fixed voltage instead of a battery: wired the same way (panels' + at the
front, output + at the back, common negative on the right).

- A **grid-tie inverter** (200 or 800 V) pushes the panels' power into a grid that is already there. Without one it
  stops (anti-islanding): it never powers a dead line someone may be working on.
- An **off-grid inverter** (200 V) makes its own supply from the panels, for a place without a grid.

## Diesel generator sets

<Row>
  <ItemImage id="eln:small_diesel_generator" />
  <ItemImage id="eln:large_diesel_generator" />
</Row>

An engine and an alternator in one enclosure: the small one gives 800 V and 20 kW (use an 800V supply cable), the
large one 3.2 kV and 120 kW (a 3200V supply cable, into a step-up substation). They burn diesel, gasoline or gas
poured in with buckets or pipes, or coal and other solid fuel thrown in by hand.

Start one in its screen, by SCADA, by computer, or with a signal on its left side (a transfer switch's backup signal
makes a standby set); its right side gives a signal while it runs. It cranks for a few seconds, then holds its
voltage; above 110 % of its rating for five seconds it trips. It can start a dead grid again: a black start.

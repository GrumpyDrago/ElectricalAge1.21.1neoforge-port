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
  - eln:200v_hybrid_inverter
  - eln:800v_hybrid_inverter
  - eln:central_solar_inverter
  - eln:200v_wall_hybrid_inverter
  - eln:800v_wall_hybrid_inverter
  - eln:small_diesel_generator
  - eln:medium_diesel_generator
  - eln:large_diesel_generator
  - eln:string_combiner_box
  - eln:recombiner_box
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
- It takes panels in strings of up to 300 V (two monocrystalline panels in series) and up to 20 A, about 3.8 kW:
  three strings, through a combiner box and an 800V supply cable. It gives up to 60 A, about 3 kW, at 50 V: use a
  50V supply cable.

## Wind farms

Wind turbines turn slowly into the wind, which wanders over the day; while they turn they catch less of it. A turbine
behind another, downwind, sits in its wake and gets less wind: space them several rotor widths apart along the wind,
or side by side across it. Jade shows where the wind comes from, how well a turbine faces it and how much its wake
costs it.

## The wind turbine

The permanent-magnet wind turbine simulates its rotor: the power of the wind grows with the cube of its speed, the
blades pitch to limit power above the rated wind, and feather in a storm. An MPPT controller keeps it at its best speed.

## String combiner box

<ItemImage id="eln:string_combiner_box" />

For solar farms: three strings of panels come in at its left, back and right, each through a breaker of its own, and
leave together at its front, to an inverter. A string is panels in series, up to 600 V, carrying the current of one
panel: each breaker is rated 8 A, so wire each string with a plain or heavy 800V cable, and take the three together
(24 A) out on an 800V supply cable. A breaker trips on an overcurrent, or when current
flows back into its string (a shorted or shaded string), so one bad string does not take the others down. Use it with
an empty hand to reset tripped breakers, or to switch every string off and on; Jade shows each string's current.

## Recombiner box

<ItemImage id="eln:recombiner_box" />

For big solar farms: four string combiner boxes into one busway, each through a breaker of its own (24 A, a combiner's
output). It is two blocks wide: the combiners come in at the **left** and **back** of its left block and the **back**
and **right** of its right block, and leave together at the **front of its left block**, on an 800V busway (up to
96 A). Four combiners of three strings of five panels each, 60 panels, fill one input of a central solar inverter. It
trips, resets and switches like a combiner box.

## Solar inverters

<ItemImage id="eln:200v_grid_tie_solar_inverter" />

The MPPT controller's tracking, feeding a fixed voltage instead of a battery: wired the same way (panels' + at the
front, output + at the back, common negative on the right).

- A **grid-tie inverter** (200 or 800 V) pushes the panels' power into a grid that is already there. Without one it
  stops (anti-islanding): it never powers a dead line someone may be working on.
- An **off-grid inverter** (200 V) makes its own supply from the panels, for a place without a grid.

Panels go in series, in strings of up to 600 V (five monocrystalline panels). Each takes a little more panel than it
gives, as real installations are made, so it works at full power for more of the day:

| Inverter | Gives | Panels | Cables |
| --- | --- | --- | --- |
| 200V grid-tie or off-grid | 4 kW (20 A) | up to 600 V, 10 A (4.7 kW): two strings | heavy cables both sides |
| 800V grid-tie | 10 kW (12.5 A) | up to 600 V, 25 A (11.8 kW): a combiner box | heavy out, supply cable in |

Grid-tie inverters back off as the grid voltage rises above about 102 % of nominal, and give nothing at 108 %, so a
street full of panels does not push its line too high. SCADA (the **Export** button) and computers can stop them
feeding; Jade shows what they produced today.

## Hybrid inverters

<Row>
  <ItemImage id="eln:200v_hybrid_inverter" />
  <ItemImage id="eln:800v_hybrid_inverter" />
  <ItemImage id="eln:200v_wall_hybrid_inverter" />
  <ItemImage id="eln:800v_wall_hybrid_inverter" />
</Row>

Panels, a battery, the grid and your loads in one cabinet, two blocks high. Its cables join the bottom block:
**front** to the loads, **back** to the grid, **left** to the panels, **right** to the battery's + (its - to
ground).

| Hybrid inverter | Gives | Panels | Battery | Cables |
| --- | --- | --- | --- | --- |
| 200 V | 8 kW | up to 600 V, 20 A (9.4 kW) | a 200 V battery bank | 200V supply cables; the panels through a combiner box |
| 800 V | 40 kW | up to 600 V, 100 A (47 kW) | battery containers | 800V busways; the panels through a recombiner box |

One container gives 5 to 18 kW, by chemistry, so to run the 800 V one at its full 40 kW on battery, build a
**bank**: wire several containers side by side on the same + and - (three LiFePO4 or four lithium-ion ones; an 800V
busway carries them all, see [breaker boxes](breaker-boxes.md)).

The **wall** hybrid inverters are the same inside, hung on a wall: place one with its back to the wall. The
**battery** comes in at the front of its bottom block, the **grid** on top of it, the **panels** at the left and the
**loads** at the right of its top block, on cables along the wall. A floor one crafts into a wall one and back. Its screen sets what it does while the grid is up:

- **Backup**: keeps the battery full for outages, from the sun and, when the sun is not enough, from the grid.
- **Self-use**: runs the loads from the sun first, then the battery, and buys from the grid only what is missing;
  spare sun charges the battery, then goes to the grid.
- **Export**: sells the sun's power and the battery's, down to about half of it, to the grid.

When the grid goes down it opens from it at once (its orange lamp lights) and runs the loads from the sun and the
battery on its own, then joins the grid again when it has been back for five seconds. The **export limit** caps what it
sends into the grid.

**With a generator**: when the battery runs low and there is no grid, it sends a wireless signal on its generator
channel (`Generator` unless set in its screen). Put a wireless receiver on that channel by the start pin of a
generator set, and its power into the inverter's grid side (the small diesel set's 800 V straight into the 800 V
hybrid; through a transformer for the 200 V one): the set starts, charges the battery, and stops when it is
full. A cabin then runs on its own from sun, battery and a little diesel.

## Central solar inverter

<ItemImage id="eln:central_solar_inverter" />

For solar farms: two panel inputs (left and right, each up to 600 V and 77 A), up to 60 kW, fed into 3.2 kV at its
front, straight to a step-up substation on a 3200V supply cable: seven of them fill one. A farm for it:

1. Strings of five monocrystalline panels in series (about 470 V and 6.4 A at noon).
2. Three strings into each **string combiner box**, on plain or heavy 800V cables.
3. Four combiner boxes into each **recombiner box**, on 800V supply cables.
4. A recombiner box into each input, on an 800V busway.

That is 120 panels for its full 60 kW at noon in clear weather; fewer give less. Two blocks long and two high. It stops without a grid and backs off when the
grid voltage runs high, like the smaller ones.

## Diesel generator sets

<Row>
  <ItemImage id="eln:small_diesel_generator" />
  <ItemImage id="eln:medium_diesel_generator" />
  <ItemImage id="eln:large_diesel_generator" />
</Row>

An engine and an alternator in one enclosure, in three sizes. Bigger engines get more out of their fuel:

| Set | Gives | Cable | A bucket of diesel at full load |
| --- | --- | --- | --- |
| Small (yellow) | 800 V, 10 kW | an 800V supply cable | lasts about 5 minutes |
| Medium (blue) | 800 V, 25 kW | an 800V busway | lasts about 2 minutes, and gives 8 % more |
| Large (green) | 3.2 kV, 60 kW | a 3200V supply cable, into a step-up substation | lasts about 1 minute, and gives 17 % more |

They burn diesel, gasoline or gas poured in with buckets or pipes.
Coal and other solid fuel can be thrown in by hand, but a diesel engine burns it badly: it is for emergencies.

Start one in its screen, by SCADA, by computer, or with a signal on its left side (a transfer switch's backup signal
makes a standby set); its right side gives a signal while it runs. It cranks for a few seconds, then holds its
voltage. Asked for more than its rating, it gives up to 130 % for five seconds, then its rating, and its voltage sags
to what the load takes. If the voltage collapses (below 85 % for five seconds, or a short circuit) it trips. It can
start a dead grid again: a black start.

**Charging batteries.** A set's controller is **automatic**, as on the generators of off-grid and telecom sites.
With a battery on its line it charges it: at its full rating until the battery reaches its charge voltage (108 %, 864
V for the small set), then holding that while the current tapers. When the battery is full (it takes under 5 % of
the rating for 30 seconds, or its battery management system cuts it off) the set stops and **stands by**, and when
the battery runs low (below 97 % of the nominal voltage) it starts again by itself. Without a battery it holds its
nominal voltage. The **-** and **+** buttons set it **by hand** instead (90 to 110 %), and the mode button puts it back
on automatic. Its line sits at the charge voltage while it charges: everything on it gets up to 864 V.

Batteries float: ground their **-** side with a ground cable, or no current goes in (Jade says so).

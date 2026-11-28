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
  - eln:large_diesel_generator
  - eln:string_combiner_box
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
leave together at its front, to a charge controller or an inverter. A breaker trips on an overcurrent, or when current
flows back into its string (a shorted or shaded string), so one bad string does not take the others down. Use it with
an empty hand to reset tripped breakers, or to switch every string off and on; Jade shows each string's current.

## Solar inverters

<ItemImage id="eln:200v_grid_tie_solar_inverter" />

The MPPT controller's tracking, feeding a fixed voltage instead of a battery: wired the same way (panels' + at the
front, output + at the back, common negative on the right).

- A **grid-tie inverter** (200 or 800 V) pushes the panels' power into a grid that is already there. Without one it
  stops (anti-islanding): it never powers a dead line someone may be working on.
- An **off-grid inverter** (200 V) makes its own supply from the panels, for a place without a grid.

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
**front** to the loads, **back** to the grid, **left** to the panels (up to 300 V), **right** to the battery's + (its -
to ground). The 200 V one handles 10 kW with a 200 V battery bank; the 800 V one 50 kW, with a battery container.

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

For solar farms: two panel inputs (left and right, each up to 300 V and 180 A), up to 100 kW, fed into 3.2 kV at its
front, straight to a step-up substation. Wire the panels in series, in strings of up to 300 V, and bring each input an
800V busway: a supply cable carries too little for a farm. Two blocks long and two high. It stops without a grid and backs off when the
grid voltage runs high, like the smaller ones.

## Diesel generator sets

<Row>
  <ItemImage id="eln:small_diesel_generator" />
  <ItemImage id="eln:large_diesel_generator" />
</Row>

An engine and an alternator in one enclosure: the small one gives 800 V and 10 kW (use an 800V supply cable), the
large one 3.2 kV and 60 kW (a 3200V supply cable, into a step-up substation). They burn diesel, gasoline or gas
poured in with buckets or pipes; a bucket of diesel lasts the small set about five minutes at full load.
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

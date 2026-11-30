---
navigation:
  title: The grid
  position: 5
item_ids:
  - eln:transmission_tower
  - eln:utility_pole
  - eln:distribution_substation
  - eln:step_up_substation
  - eln:3200v_supply_cable
  - eln:recloser_pole
  - eln:fuse_cutout_pole
  - eln:fault_indicator_pole
  - eln:hook_stick
  - eln:cutout_fuse
  - eln:grid_map
---

# The grid

<Row>
  <ItemImage id="eln:step_up_substation" />
  <ItemImage id="eln:transmission_tower" />
  <ItemImage id="eln:distribution_substation" />
  <ItemImage id="eln:utility_pole" />
</Row>

For power over long distances, build a grid in three tiers, as in the real world:

| Tier | Voltage | Carried by | Each line |
| --- | --- | --- | --- |
| Transmission | 51.2 kV | T2 transmission towers | 40 A, about 2 MW |
| Distribution | 12.8 kV | T1 utility poles | 20 A, about 250 kW |
| Local | 3.2 kV | the pole transformer, then cables | as the cables |

Link poles, towers and substations with **high voltage cable**: use it anywhere on one, then anywhere on the other.
Where you click does not matter: a substation puts the line on the side of its voltage by itself. Two ends of different
voltages, such as a transmission tower and a utility pole, are refused: put a substation between them.

## From the power station: the step-up substation

Bring your power station's 3.2 kV to a **step-up substation**, at the ground, with **3200V supply cables**, about
60 kW each. It has nine **feeder bays** for them, marked with orange terminals: the three faces of its front and the
three faces down each side. It takes up to 400 kW: a single 3200V busway (480 kW) in one bay carries all of it, or
seven or more supply cables; Jade tells how many bays have a cable. Link transmission towers to it: out comes 51.2 kV,
up to 400 kW. A distribution substation takes 2 MW, so it takes up to five step-up substations to load one fully.

## To the town: the distribution substation

Link the transmission line and utility poles to a **distribution substation**; each goes to the side of its voltage.
It gives 12.8 kV, up to 2 MW. A utility pole with a transformer then gives 3.2 kV for cables and transformers.

## Tap changers

A long, heavily loaded line loses voltage, and a weak supply gives too little. Each substation's transformer has an
**on-load tap changer**: eight taps up and eight down, of 1.25 % each (±10 %), which change its ratio while it carries
load. On **automatic** it holds the voltage of the side it feeds (12.8 kV out of a distribution substation, 51.2 kV
out of a step-up one) within 1.5 %: while the voltage is outside that, it moves a tap every five seconds, with a clunk.
The **-** and **+** in the substation's screen set it by hand instead; the mode button puts it back on automatic.

## Breakers and protection

Each side of a substation has a breaker with a protection relay. It trips on an overcurrent, closes again once by
itself after five seconds to clear a passing fault, and then stays open until you close it in the substation's
screen. The transformer trips both breakers if it overheats (it runs at 50 °C above ambient at full load, and trips at
75 °C) or sees too high a voltage; let it cool and close them again. Breaking a fault at these voltages makes a big arc
flash: keep your distance.

## Reclosers and fuse cutouts

<Row>
  <ItemImage id="eln:recloser_pole" />
  <ItemImage id="eln:fuse_cutout_pole" />
  <ItemImage id="eln:hook_stick" />
  <ItemImage id="eln:cutout_fuse" />
</Row>

Utility poles with protection, for 12.8 kV lines, so a fault on one street does not black out the town. **Link their
supply first**: the first line linked goes to the supply side, the lines after it to the load side.

- A **recloser pole** trips on a fault, then closes again by itself up to three times, which clears passing faults (a
  branch, lightning); then it locks out. Use it with an empty hand to open it or to reset it. Its lamps show green
  while closed and red when open.
- A **fuse cutout pole** blows on a fault and its fuse tube hangs open, so you can see from the ground which one went.
  Use a **hook stick** on it, with a **cutout fuse** in your inventory, to put a new one in; a hook stick also opens
  a closed cutout by hand (mind the arc if it carries a load).

## Fault indicators

<ItemImage id="eln:fault_indicator_pole" />

A **fault indicator pole** never opens. It watches the current through it, and when a fault current passes (over twice
its 20 A rating) its red lamp flashes. Put them along a long line: after a trip, the fault is beyond the **last one
flashing** and before the first one dark, so you know which stretch to walk. The grid map shows them flashing too. They
reset by themselves once the line has been back on for 30 seconds without a fault, or when used with an empty hand.

## Grid map

<ItemImage id="eln:grid_map" />

Use a **grid map** to see the grid within 512 blocks from above: towers, poles, substations, reclosers, cutouts and
fault indicators, the lines between them, and what has tripped or seen a fault (blinking red). Point at a part to see its name and place.

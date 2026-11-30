---
navigation:
  title: Breaker boxes
  position: 4
item_ids:
  - eln:50v_breaker_box
  - eln:200v_breaker_box
  - eln:800v_breaker_box
  - eln:50v_power_conduit
  - eln:200v_power_conduit
  - eln:800v_power_conduit
  - eln:50v_power_bundle_cable
  - eln:200v_power_bundle_cable
  - eln:800v_power_bundle_cable
  - eln:50v_supply_cable
  - eln:200v_supply_cable
  - eln:800v_supply_cable
  - eln:200v_busway
  - eln:800v_busway
  - eln:3200v_busway
  - eln:lockout_padlock
---

# Breaker boxes

<Row>
  <ItemImage id="eln:50v_breaker_box" />
  <ItemImage id="eln:200v_breaker_box" />
  <ItemImage id="eln:800v_breaker_box" />
  <ItemImage id="eln:200v_power_conduit" />
  <ItemImage id="eln:lockout_padlock" />
</Row>

A breaker box is a house's consumer unit: one supply in, eight circuits out, each with its own breaker, all in one
**power conduit**.

| | 50 V | 200 V | 800 V |
| --- | --- | --- | --- |
| Each line | 20 A | 10 A | 6.25 A |
| All eight lines | 8 kW | 16 kW | 40 kW |
| Its supply cable | 4 kW | 8 kW | 20 kW |

Like a real consumer unit, a box is built for its circuits not all running flat out at once: its supply cable carries
half of what all eight lines could. To run every line at full load, feed a 200 V or 800 V box with a busway.

1. Feed the front of the box with the **supply cable** of its voltage; an ordinary cable only carries one line's worth.
2. Run the **power conduit** of the same voltage from its back. Conduits join each other line for line.
3. Where a conduit meets a machine or a cable, **open the conduit** (use it with an empty hand) and pick the line each
   side joins: **black, red, orange, yellow, green, blue, purple, white**, or off (shift-click goes back a colour). A band in that colour shows on the
   conduit where it joins; change it any time.

In the box's screen, switch breakers on and off and set their ratings (shift-click to lower). A breaker trips within
five seconds on an overload and at once on a short circuit; its red light shows through the door, and its handle drops
to the middle. Switch it on to reset it. The door swings open while the box is in use, and stays open a moment after.

Click a circuit's colour tag to pick it, then name it (what it feeds: Jade, SCADA and computers show the name) and set
the hours of the Minecraft day it switches itself on and off, for street lights or charging at night. A tripped circuit
stays tripped until you reset it.

A conduit carries every line at its rating without overheating. The older **power bundle cables** still work where
they are, but conduits replace them: a bundle crafts into a conduit of its voltage.

## Busways

<Row>
  <ItemImage id="eln:200v_busway" />
  <ItemImage id="eln:800v_busway" />
  <ItemImage id="eln:3200v_busway" />
</Row>

Bus duct: heavy copper bars in a steel case, for the machines bigger than a supply cable carries. Each is a single
circuit, laid like a cable, and costs eight supply cables of its voltage and an iron plate.

## Cable sizes

Every cable costs copper in proportion to what it carries, and at its rating loses the same share of its voltage
per block, whatever its size: a bigger cable is not better than the smaller ones it is made of, only more compact.

| Cable | Copper | 50 V | 200 V | 800 V | 3.2 kV |
| --- | --- | --- | --- | --- | --- |
| Light cable | half a cable | 500 W | 1 kW | 2.5 kW | 7.5 kW |
| Cable | 1 cable | 1 kW | 2 kW | 5 kW | 15 kW |
| Heavy cable | 2 cables | 2 kW | 4 kW | 10 kW | 30 kW |
| Supply cable | 4 cables | 4 kW | 8 kW | 20 kW | 60 kW |
| Busway | 8 supply cables | | 64 kW | 160 kW | 480 kW |

A cable splits into two light ones, and two light ones make a cable again; two cables and a rubber make a heavy one,
and four cables and a rubber a supply cable. A cable carries up to 1.2 times its rating before it overheats.

Use a busway for:
- the current oriented LiFePO4 and nickel-cadmium battery containers (36 and 27 kW at 800 V);
- the 800V hybrid inverters (40 kW);
- the medium diesel generator set (25 kW at 800 V);
- the panel inputs of the 800V hybrid inverters (100 A) and of the central solar inverter (77 A each);
- a recombiner box's output (four string combiner boxes, up to 96 A).

## Feeders

Supply cables and busways are **feeders**: they carry the power of a battery, generator or inverter to where it is
shared out. They join batteries, generators, inverters, transformers, substations, breaker boxes, switchgear, ground
cables and each other, but **not plain cables** of any size, nor the machines that only use power (furnaces,
macerators and the other machines, lamps, sockets, chargers). A load is always fed through a breaker box, a breaker,
relay or switch from a feeder, never straight off it.

## Lockout/tagout

Before working on a circuit, use a **lockout padlock** on the breaker, switch, box or substation that feeds it. It
opens, and nobody can close it, by hand, by signal or by computer, until every lock is off. Only you can take your
lock off, by using a padlock on it again.

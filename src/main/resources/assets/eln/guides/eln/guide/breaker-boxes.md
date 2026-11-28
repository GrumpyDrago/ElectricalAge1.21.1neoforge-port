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
| Whole box | 8 kW | 16 kW | 40 kW |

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
circuit, laid like a cable, and costs three supply cables of its voltage.

| Cable | 50 V | 200 V | 800 V | 3.2 kV |
| --- | --- | --- | --- | --- |
| Supply cable | 8 kW | 16 kW | 40 kW | 120 kW |
| Busway | | 50 kW | 250 kW | 1 MW |

Use them for the bigger battery containers (up to 108 kW at 800 V), the 800V hybrid inverters (50 kW), the panel inputs of the
800V and central inverters and a string combiner's output (up to 180 A of panels in series, at up to 300 V: an 800V
busway), and the high side of a step-up substation.

Supply cables and busways are feeders: they join batteries, generators, inverters, transformers, substations,
breaker boxes and other cables, but not the machines that only use power (furnaces, macerators and the other
machines, lamps, sockets, chargers). Run an ordinary cable of the right voltage to those.

## Lockout/tagout

Before working on a circuit, use a **lockout padlock** on the breaker, switch, box or substation that feeds it. It
opens, and nobody can close it, by hand, by signal or by computer, until every lock is off. Only you can take your
lock off, by using a padlock on it again.

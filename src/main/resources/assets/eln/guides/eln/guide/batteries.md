---
navigation:
  title: Batteries
  position: 2
item_ids:
  - eln:lead_acid_battery
  - eln:nickel_cadmium_battery
  - eln:lithium_ion_battery
  - eln:lifepo4_battery
  - eln:cost_oriented_battery
  - eln:capacity_oriented_lead_acid_battery
  - eln:voltage_oriented_lead_acid_battery
  - eln:current_oriented_lead_acid_battery
  - eln:life_oriented_lead_acid_battery
  - eln:capacity_oriented_nickel_cadmium_battery
  - eln:voltage_oriented_nickel_cadmium_battery
  - eln:current_oriented_nickel_cadmium_battery
  - eln:life_oriented_nickel_cadmium_battery
  - eln:capacity_oriented_lithium_ion_battery
  - eln:voltage_oriented_lithium_ion_battery
  - eln:current_oriented_lithium_ion_battery
  - eln:life_oriented_lithium_ion_battery
  - eln:capacity_oriented_lifepo4_battery
  - eln:voltage_oriented_lifepo4_battery
  - eln:current_oriented_lifepo4_battery
  - eln:life_oriented_lifepo4_battery
  - eln:battery_container
  - eln:lead_acid_battery_container
  - eln:nickel_cadmium_battery_container
  - eln:lithium_ion_battery_container
  - eln:capacity_oriented_battery_container
  - eln:current_oriented_battery_container
  - eln:life_oriented_battery_container
  - eln:capacity_oriented_lead_acid_battery_container
  - eln:current_oriented_lead_acid_battery_container
  - eln:life_oriented_lead_acid_battery_container
  - eln:capacity_oriented_nickel_cadmium_battery_container
  - eln:current_oriented_nickel_cadmium_battery_container
  - eln:life_oriented_nickel_cadmium_battery_container
  - eln:capacity_oriented_lithium_ion_battery_container
  - eln:current_oriented_lithium_ion_battery_container
  - eln:life_oriented_lithium_ion_battery_container
  - eln:lifepo4_cell_pack
  - eln:battery_shunt_monitor
  - eln:lead_acid_cell_pack
  - eln:nickel_cadmium_cell_pack
  - eln:lithium_ion_cell_pack
  - eln:capacity_oriented_lifepo4_cell_pack
  - eln:current_oriented_lifepo4_cell_pack
  - eln:life_oriented_lifepo4_cell_pack
  - eln:capacity_oriented_lead_acid_cell_pack
  - eln:current_oriented_lead_acid_cell_pack
  - eln:life_oriented_lead_acid_cell_pack
  - eln:capacity_oriented_nickel_cadmium_cell_pack
  - eln:current_oriented_nickel_cadmium_cell_pack
  - eln:life_oriented_nickel_cadmium_cell_pack
  - eln:capacity_oriented_lithium_ion_cell_pack
  - eln:current_oriented_lithium_ion_cell_pack
  - eln:life_oriented_lithium_ion_cell_pack
---

# Batteries

<Row>
  <ItemImage id="eln:lead_acid_battery" />
  <ItemImage id="eln:nickel_cadmium_battery" />
  <ItemImage id="eln:lithium_ion_battery" />
  <ItemImage id="eln:lifepo4_battery" />
</Row>

Besides the classic batteries there are four of real chemistries:

| | Lead-acid | Nickel-cadmium | Lithium-ion | LiFePO4 |
| --- | --- | --- | --- | --- |
| Voltage | sloping | very flat | sloping | flattest |
| Power | 1.5× | 2× | 2× | 3× |
| Energy | 1.8× | 1.3× | 3× | 3× |
| Life | 1.5× | 4× | 2× | 6× |

(Multiples of the cost oriented battery.) All are made for 50 V; put them in series for more.

## Variants

Like the classic batteries, each chemistry comes in four variants, made from it with two more ingredients. The colored
band on the icon tells them apart:

| Variant | Band | Made with | Compared with the standard battery |
| --- | --- | --- | --- |
| Capacity oriented | blue | lead | half the voltage (25 V), twice the energy |
| Voltage oriented | yellow | iron cable | twice the voltage (100 V) |
| Current oriented | red | copper | twice the power, half the energy |
| Life oriented | green | gold | does not wear out |

## Wear

Batteries wear only with use, more at high current. Heat makes that wear faster (twice as fast for every 10 °C above
25 °C), lead-acid wears when run flat, and lithium cells are damaged by charging below freezing. A battery that sits
unused keeps its life. The cold also raises their resistance, so they give less power in winter. The life oriented
batteries never wear out, not even when they vent.

## Battery management

Every battery has an **addon slot** in its GUI. Put a **battery management system** in it and it manages the cells by
itself: it cuts them off when they are flat (a charger still brings them back), stops charging when they are full (a
load can still draw) and opens on a short circuit. Take it out and the battery is unmanaged again. The battery
containers have one built in.

## Shunt monitor

<ItemImage id="eln:battery_shunt_monitor" />

A **battery shunt monitor** goes in a bank's + or - line, batteries at its front and everything else at its back, so
all the bank's current goes through it. It finds the batteries of its bank and shows their **state of charge** (counted
in amp-hours, as real monitors do), the current and power in or out, the time until empty or full, and the energy in
and out today. Its left side gives the state of charge as a signal, to start a generator or shed loads when it is low.
Read it with Jade, with an empty hand, or from a computer or SCADA.

## Overheating

A battery pushed too hard, or overcharged, does not explode: it **vents**. It cuts itself off, glows red, smokes and
loses a tenth of its life. Use a **water bucket** on it to cool it and bring it back, or break and replace it. A
battery that turns reddish and smokes a little is close to its limit: give it less current.

Lithium-ion cells above 80 °C heat themselves faster and faster (thermal runaway) until they vent. Keep them cool.

## Cooling

Every battery stays cool enough on its own up to its rated power, even on a hot day: cooling is never needed, but it
helps. Batteries shed their heat several times faster with water or ice next to them: each block of water beside one
adds as much as the air does, ice twice that, blue ice four times. A battery bank in a pool, or packed with ice, can
be worked past its rating, or in a desert, before it vents. Jade says when a battery is running warm, and how much
faster it cools.

## Battery container

<Row>
  <ItemImage id="eln:battery_container" />
  <ItemImage id="eln:lead_acid_battery_container" />
  <ItemImage id="eln:nickel_cadmium_battery_container" />
  <ItemImage id="eln:lithium_ion_battery_container" />
</Row>

A grid-scale LiFePO4 bank: 800 V, 18 kW for ten minutes (3 kWh), four blocks long and two high. Its + and - are on
the sides of its front block. It has liquid cooling built in, and a **battery management system**: it cuts itself off
when it is flat and discharging, full and charging, or shorted, and every couple of seconds checks whether the current
would now go the allowed way, so a charger brings a flat bank back by itself.

The other chemistries come in containers too, at 800 V like it. A container holds the energy of the cells it is made
of and a tenth more; its built-in BMS sets how fast it gives it, by chemistry, as real grid batteries are built:

| Container | Power | Energy | Lasts at full power | For |
| --- | --- | --- | --- | --- |
| Nickel-cadmium | 13 kW | 1.3 kWh | 6 minutes | short, hard bursts: backup and UPS; long-lived |
| LiFePO4 | 18 kW | 3 kWh | 10 minutes | everything; the longest life |
| Lithium-ion | 11 kW | 3 kWh | 16 minutes | long storage, through the night; wears faster |
| Lead-acid | 5.3 kW | 1.8 kWh | 20 minutes | cheap, slow bulk storage; wears fastest |

 Every chemistry comes in three variants too, all at 800 V: **capacity
oriented** (half the power for four times as long), **current oriented** (twice the power for a quarter of the time)
and **life oriented** (never wears).

The current oriented LiFePO4 (36 kW) and nickel-cadmium (27 kW) containers give more than an 800V supply cable
carries (the current oriented lithium-ion one, 22 kW, runs one warm at full power): wire them with an
**800V busway** (see
[breaker boxes](breaker-boxes.md)).

Containers are a big build: nine batteries, in a 3x3, make a **cell pack** (a crafting part, which cannot be placed), and a
container takes three cell packs of its kind, a battery management system, two 800V supply cables and iron plates.

<Row>
  <ItemImage id="eln:lifepo4_cell_pack" />
  <ItemImage id="eln:lead_acid_cell_pack" />
  <ItemImage id="eln:nickel_cadmium_cell_pack" />
  <ItemImage id="eln:lithium_ion_cell_pack" />
</Row>

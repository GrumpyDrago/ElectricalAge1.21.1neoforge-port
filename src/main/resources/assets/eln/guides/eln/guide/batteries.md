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
unused keeps its life. The cold also raises their resistance, so they give less power in winter.

## Overheating

A battery pushed too hard, or overcharged, does not explode: it **vents**. It cuts itself off, glows red, smokes and
loses a tenth of its life. Use a **water bucket** on it to cool it and bring it back, or break and replace it. A
battery that turns reddish and smokes a little is close to its limit: give it less current.

Lithium-ion cells above 80 °C heat themselves faster and faster (thermal runaway) until they vent. Keep them cool.

## Cooling

Batteries shed their heat several times faster with water or ice next to them: each block of water beside one adds
as much as the air does, ice twice that, blue ice four times. A battery bank in a pool, or packed with ice, can be
worked harder before it vents. Jade shows how much faster it cools.

## Battery container

<ItemImage id="eln:battery_container" />

A grid-scale LiFePO4 bank: 800 V, 100 kW for about twelve minutes, four blocks long and two high. Its + and - are on
the sides of its front block. It has liquid cooling built in, and a **battery management system**: it cuts itself off
when it is flat and discharging, full and charging, or shorted, and every couple of seconds checks whether the current
would now go the allowed way, so a charger brings a flat bank back by itself.

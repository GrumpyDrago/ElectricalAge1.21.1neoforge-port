---
navigation:
  title: Example builds
  position: 11
---

# Example builds

Electrical Age has no all-in-one blocks: many parts work together, as in real circuits. These are example systems,
with power and machines; yours do not have to be exactly like them. Everything useful is unlocked by the 800 V tier,
but there are good things before it.

| Voltage | Difficulty | Example |
| --- | --- | --- |
| 50 V | Start here | [50 V starter build](example-50v.md) |
| 200 V | Fairly simple | [200 V build](example-200v.md) |
| 800 V | Medium | [Auto miner](example-autominer.md) |
| 3.2 kV | Complex | [Gas turbine control](example-gas-turbine.md) |
| 3.2 kV | Complex | [Steam turbine](example-steam-turbine.md) |
| 3.2 kV to 51.2 kV | Very complex | [Turbine power station](example-turbine-station.md) |
| 200 V to 12.8 kV | Complex | [Power lines](example-powerline.md) |
| 50 V to 12.8 kV | Complex | [Renewable power station](example-renewable-station.md) |

These are adapted from the examples on the Electrical Age wiki. Shaft speeds here are a quarter of the wiki's: a
turbine's best speed is 200 rad/s and a shaft breaks over 250 rad/s.

## A grid, from power station to street

![A step-up substation, a transmission tower, a distribution substation, a recloser pole and a fuse cutout pole](images/grid_chain.png)

1. A power station feeds a **step-up substation** with 3.2 kV supply cables, at the front, at the ground.
2. High voltage cable from the substation to a **transmission tower**, and on from tower to tower: 51.2 kV.
3. The last tower to a **distribution substation**, which gives 12.8 kV.
4. From it, **utility poles** down the street. Put a **recloser pole** at the start of each street, and **fuse cutout
   poles** where a branch leaves it: a fault on one branch then darkens only that branch.
5. A pole transformer gives 3.2 kV for the houses, and transformers take that down to 800, 200 or 50 V.

Link the supply side of a recloser or cutout pole first. Use a **grid map** to see the whole grid, and what tripped.

## A house: breaker box and conduit

![A breaker box, a power bundle cable, and painted cables leaving it](images/breaker_box.png)

A supply cable into the front of a **breaker box**; a **power conduit** from its back along the house; and where a
room needs power, the conduit meets the machine or a cable, on the line picked in the conduit's screen. Each line has
its own breaker: a short in one room trips only that one. Lock the box out with a padlock before working on its circuits.

## A control room

![The SCADA monitor's screen](images/scada_monitor.png)

A **SCADA monitor** on the wall, with the devices of a site linked to it or reported by **SCADA transmitters**: one
glance shows what tripped (in red), and its buttons open and close breakers, start and stop generators.

## Backup power

![Generator sets, a battery container, poles, signs and an inverter](images/new_parts.png)

A **battery container** carries the load through a short outage, its built-in BMS keeping it from running flat. A
**diesel generator set**, started by a signal from a transfer switch or by SCADA, takes over for longer ones, and can
start a dead grid again (a black start). Signs warn of the high voltage around them.

## A battery bank

![Batteries of four chemistries, one vented](images/batteries.png)

Batteries of different chemistries, one of them vented: glowing red and smoking. Put batteries next to water or ice to
cool them; use a bucket of water on a vented one to bring it back.

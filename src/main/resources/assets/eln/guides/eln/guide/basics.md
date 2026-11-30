---
navigation:
  title: The basics
  position: 1
item_ids:
  - eln:label_gun
---

# The basics

**Voltage** (volts, V) is the push; **current** (amps, A) is how much flows; **power** (watts, W) is the two
multiplied. A 50 V battery giving 20 A gives 1000 W.

Every cable has a **resistance**, which turns some of the power into heat. The loss grows with the square of the
current: twice the current, four times the heat. That is why power travels far at a high voltage and a low current.

## The voltages

| Voltage | Cable | For |
| --- | --- | --- |
| 50 V | Low Voltage Cable | small machines, batteries, solar |
| 200 V | Medium Voltage Cable | most machines |
| 800 V | High Voltage Cable | big machines, links between buildings |
| 3.2 kV | Very High Voltage Cable | long runs, power stations |

Transformers and DC-DC converters change one voltage into another. A machine fed more than about 1.3 times its
voltage burns out; a cable carrying more than its current overheats and burns.

## Heat

Parts heat up as they work, and the **ambient temperature** of the biome and the depth adds to it: deep underground
or in a desert, parts run hotter. Jade and the thermometer show temperatures; the thermal camera shows them all at once.

## Cable ports

Machines and parts with several cables have a coloured tab at each port, and Jade lists them: where each is, what
goes there, and whether a cable is on it. The colours are the same everywhere:

| Colour | Port |
| --- | --- |
| Orange | power in: a supply |
| Green | power out: the loads |
| Blue | the grid |
| Yellow | solar panels |
| Red | a battery's + |
| Black | negative |
| White | a signal in |
| Light blue | a signal out |

## Placing big machines

Holding a machine bigger than one block, you see an outline of every block it will take where you look: green if it
fits, red if not, with the reason above the hotbar.

Machines, cables and parts go against any full, solid face: a full block, a top or double slab, an upside-down stair
or glass. Not a bottom slab, whose surface is half a block down: they would float over it.

## Powering other mods

The **energy exporter** turns the grid's power into Forge Energy for the machines beside it: an Applied Energistics 2
network (through its energy acceptor or controller), a Refined Storage controller, or any machine that takes FE. It
draws only what they take, so it is a load like any other, and never more than the limit set in its screen. Its screen
shows what it draws and what it feeds. The config sets the most an exporter may draw
(`integrations.energyExporter.maxPowerWatts`), the limit new ones start at (`defaultLimitWatts`) and the exchange
rate (`balance.integrationConversion.wattsToRf`).

## Hum

Transformers, substations and DC/DC converters hum faintly as soon as they are energised, louder and a little higher
with their load; inverters whine as they work. A loud substation is a busy one.

## Handy tools and habits

- **Labels**: use the **label gun** in the air to type a label, then on any part or machine to print it on, for a
  sheet of paper from your inventory. Jade, SCADA and the grid map show it. An empty label takes one off, for free.
- **Cable colours**: sneak and scroll with cables in hand to pick the colour they are placed in, as if painted with a
  brush; the cable router lays them in it too.
- **Cable sizes**: each voltage has a light cable (half the current), the cable, and a heavy one (twice the current).
  Supply cables (four times) and busways feed breaker boxes and big machines; see [breaker boxes](breaker-boxes.md).
- **Cable spools**: a spool holds 256 m of one cable in a single slot. Click cable onto it to wind it on (an empty
  spool takes any cable), and right-click it onto an empty slot to take a stack off. Use it to lay its cable, a metre a
  block; the cable router lays from a spool in your other hand, and poles take their lines from it. Cable of its kind
  that you pick up, such as a run you broke, winds back onto it, and what does not fit goes in your inventory as
  usual. Sneak and scroll with it to pick its colour, as with cable.
- **Wiring overlay**: hold a cable, and the ports of the machines and parts around you light up in their colours.
- **Whole circuit**: sneak and use a cable with an empty hand, and every block of its circuit is outlined for a few
  seconds.
- **Copying settings**: the config copy tool copies a part's settings (sneaking) and pastes them. Sneak and use it in
  the air for bulk mode: it then pastes to every part or machine of the same kind within 8 blocks, such as all the
  breaker boxes of a street or all the inverters of a farm.
- **Notifications**: when something you placed trips, vents or runs out of fuel, you are told. `/eln notify off` stops
  it, `/eln notify on` starts it again.
- **Why is this off?**: Jade tells, in red, why a part or machine has no power: the breaker, switch, fuse or relay
  open between it and a live line, or the generator or battery that stopped, with where it is.
- **Voltage drop**: Jade on a cable shows how far below its system voltage (50, 200, 800 V...) the line is there, and
  how much each block loses. Past 5 % it turns orange: a shorter run, a thicker cable or a higher voltage would lose
  less.
- **Achievements**: an Electrical Age tab of advancements, from a first breaker trip to a black start.
- **Offline devices**: a SCADA monitor keeps showing a device whose chunk is not loaded, greyed out as offline,
  instead of dropping it or showing old readings. Machines just loaded keep quiet for a few seconds, so loading a world
  does not set off alarms.
- **Self-check**: at start, the mod checks the machines of the loaded world (lost ghost blocks, bad stacks) and fixes
  what it safely can. `/eln check` looks again, `/eln check fix` fixes.


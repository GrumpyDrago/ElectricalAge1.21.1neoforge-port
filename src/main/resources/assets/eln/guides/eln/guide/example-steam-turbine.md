---
navigation:
  title: Steam turbine
  parent: examples.md
  position: 5
---

# Steam turbine

A first steam turbine with the bare essentials. As your needs grow, regulate it better, with a PID Regulator for
example.

## What you need

<Row>
  <ItemImage id="eln:steam_turbine" />
  <ItemImage id="eln:generator" />
  <ItemImage id="eln:signal_trimmer" />
  <ItemImage id="eln:tachometer" />
  <ItemImage id="eln:very_high_voltage_relay" />
  <ItemImage id="eln:large_rheostat" />
  <ItemImage id="eln:small_passive_thermal_dissipator" />
  <ItemImage id="eln:ground_cable" />
</Row>

- A steady supply of steam, from another mod's boiler.
- A **Steam Turbine** and a **Generator**.
- A **Signal Trimmer**, a **Tachometer** and some **Signal Cable**.
- A **Very High Voltage Relay**.
- Two **Large Rheostats**, and about 96 coal dust to set their resistance.
- Four or more **Small Passive Thermal Dissipators** (fewer if they are active ones).
- A **Ground Cable**.

Also useful: Very High Voltage Cable, two **Electrical Breakers** (one at the input, one at the output), DC-DC converters
with cables and cores for the voltage you want, and probes and data loggers to watch it.

## Layout

Steam goes into the turbine; the turbine and generator share a shaft.

- **Throttle**: a Signal Trimmer on the turbine's throttle limits the steam. Start low, the wiki build used 16 %, and
  raise it carefully: with too much steam the rheostats cannot hold the shaft and it speeds up until it breaks.
- **Overspeed**: next to the generator, a **Tachometer** gives full signal below 200 rad/s and none above 201 rad/s.
  Its signal works a **Very High Voltage Relay**, set *normally closed*: when the shaft goes too fast the signal drops,
  the relay closes and dumps the generator's power into the rheostats, as heat, which slows the shaft. The output
  voltage dips a little while it does.
- **Dump**: two **Large Rheostats** in a row, then to ground. Coal dust sets their resistance, ten times higher for
  every 12 dust: with 36 in each (about 1 kΩ each), the pair takes about 5 kW at 3.2 kV, which each sheds without
  help. Fewer dust takes more power: then put dissipators against them. A heat turbine can even get some of that heat
  back.

## Output

Watch the line with probes and data loggers (set their range to match the probe). Then a breaker at 3.6 kV: above
that it opens before the cable burns, and it stops too much current being drawn.

To get 800 V, a DC-DC converter with 4 Very High Voltage Cables on one side, 1 High Voltage Cable on the other and an
optimal core: 3.2 kV to 800 V.

## Starting it

The shaft turns as soon as steam comes in, so have the control in place first: it breaks over 250 rad/s. Do not put
Very High Voltage Cable into a converter while it is powered, and
mind which side gets which cable.

A steam turbine can start on steam alone, but spinning it up with motors as for the
[gas turbine](example-gas-turbine.md) saves several minutes, and with **flywheels** on the shaft you will need to.
Flywheels make it take much longer to start, but keep its speed steadier afterwards. Never start it under load: it
is too inefficient at low speed to get going.

## Going further

- Regulate for 3.2 kV with a **PID Regulator** on an Electrical Probe's voltage: voltage and shaft speed go together.
- Regulate the steam better, so the rheostats have less to do.
- Find the best number of generators for each turbine.

## A rheostat regulated turbine

A design that wastes its idle power as heat, but holds its voltage within a volt or two whatever the load does, even
with loads switching on and off suddenly. That matters on long high voltage lines, where one generator should not
drive another.

- **Four generators per turbine**, as many as you like along the shaft.
- Behind each generator a Very High Voltage Relay, *normally closed*, so that a broken signal cable stops it instead of
  blowing it up. Each relay goes to a Large Rheostat, and its other side to ground. With 41 coal dust (about 2.6 kΩ)
  a rheostat takes about 4 kW at 3.2 kV: one generator's full power, and what it sheds without help.
- A probe on the voltage: above 3201 V the signal goes to 0 and every rheostat takes the power; below 3200 V the relays
  open and the generators give their all.
- Put **diodes** before the poles, or it pulls the grid down along with its own voltage.

It is modular: it is easy to make longer, takes a flywheel, and adapts to PID control, with the rheostats left only
for emergencies.

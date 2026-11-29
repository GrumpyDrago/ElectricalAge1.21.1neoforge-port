---
navigation:
  title: Gas turbine control
  parent: examples.md
  position: 4
---

# Gas turbine control

A gas turbine needs nothing fancy: a probe or two and a signal processor working out A × B × C.

<Row>
  <ItemImage id="eln:gas_turbine" />
  <ItemImage id="eln:generator" />
  <ItemImage id="eln:electrical_probe" />
  <ItemImage id="eln:signal_processor" />
  <ItemImage id="eln:very_high_voltage_relay" />
  <ItemImage id="eln:large_rheostat" />
  <ItemImage id="eln:ground_cable" />
</Row>

## Starting it

A gas turbine cannot start by itself: below about 160 rad/s it makes no power. Spin it up through its **Generators**,
which work backwards as motors when you feed them power. Your old 200 V system does it: step it up to 3.2 kV with
DC-DC converters. Three heat turbines are usually enough; more gives you an emergency supply too.

Once the shaft is past about 160 rad/s and the turbine has fuel, it keeps going by itself. Then it keeps *speeding up*:
it starts at full throttle, and a shaft breaks apart over 250 rad/s.

## Throttle on voltage

The generators' voltage follows the shaft's speed: 3.2 kV at 200 rad/s, the turbine's best speed, with no load. So put
an **Electrical Probe** on the line, with 100 % output below `3160` V and 0 % output above `3250` V, and run its signal
to the turbine's throttle. Too fast, and it throttles down; room to go faster, and it throttles up.

## What can still go wrong

### Too much current

The turbine and generators can push more current than the cable carries, and the cable burns. Put a second probe on the
line measuring **current**: 100 % below `4.6` A, 0 % above `4.7` A (a Very High Voltage Cable carries 4.69 A).

Bring both signals into a **Signal Processor** and multiply them, `A*B`. That works because they are fractions: 100 %
allowed by current times 60 % wanted by voltage is 60 %. Add a switch as a third input, 1 for on and 0 for off, and the
formula becomes `A*B*C`. That is all the logic you need.

### The shaft keeps turning

The shaft is heavy. If a breaker trips, the throttle closes, but the shaft and generators keep turning and making
power, with nowhere for it to go. Give it a way out: a **Very High Voltage Relay** to ground through a **Large
Rheostat** at its highest resistance (it gets rid of about 4 kW without help), closed by a probe when the voltage climbs
higher than it ever does in normal running. Never dump straight to ground with no resistance.

See also the [steam turbine](example-steam-turbine.md).

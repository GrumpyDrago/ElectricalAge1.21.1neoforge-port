---
navigation:
  title: Turbine power station
  parent: examples.md
  position: 6
---

# Turbine power station

For hundreds of kilowatts, a clean design with failsafes matters. This one makes 512 kW, with an Irresponsible
Electrical Drill in an auto miner as the main load.

<Row>
  <ItemImage id="eln:gas_turbine" />
  <ItemImage id="eln:steam_turbine" />
  <ItemImage id="eln:generator" />
  <ItemImage id="eln:clutch" />
  <ItemImage id="eln:flywheel" />
  <ItemImage id="eln:fixed_shaft" />
  <ItemImage id="eln:shaft_motor" />
  <ItemImage id="eln:tachometer" />
  <ItemImage id="eln:step_up_substation" />
</Row>

## Basics

- Round up to a power of two: 256 kW for the drill, 512 kW here. Turbines and generators then divide neatly, close to
  the cables' limits.
- Build turbines, generators and the rest of the shaft in separate **banks**: easier to look after, and you can turn
  whole banks off when you need less.
- Have **enough fuel**. A steam turbine needs a big steady steam supply. A gas turbine reacts faster and uses a more
  reasonable amount of fuel, but you still need plenty.
- You want storage, protection from overspeed and overvoltage, a limit on the power taken from the shaft so it never
  has to be spun up again, and a start that runs by itself after a shutdown.

## Starting up

Steam turbines start on their own, but slowly with many flywheels; gas turbines need spinning up. **Shaft Motors** do
it. For a start by hand, 200 V fuel generators give a lot of power for their size. For a start by itself, use solar
panels with one of the storage choices below.

The motors must stop once the turbines run. Put them behind a **Clutch**, and let a **Tachometer** release it above
about 175 rad/s, where the gas turbines have lit (steam turbines are fairly efficient from there too).

## Storage

There will be times you take more than you make. Three ways, none of them best:

- **Flywheels on the turbine shaft**: simple, and they hold a lot. But they spin up and down with the turbines, so
  starting takes more energy, and if you take too much they slow down: the voltage drops, and you have to take less,
  drop generators, or spin up again.
- **Batteries**, separate from the shaft. Near the turbines' best speed, 200 rad/s (3.2 kV), they charge slowly,
  because the voltage difference is small. You need a Signal Processor reading their charge to stop charging when full,
  and all but life oriented batteries wear out in time.
- **Flywheel banks behind a clutch**, so that the turbines' speed never drops below a floor: the opposite of the starter
  motors. The voltage still drops as they slow, but the turbines are kept apart.

## Generators

A **Generator** gives 3.2 kV and 4 kW, so 512 kW takes 128 of them. A Very High Voltage Cable carries 15 kW, so put
three on each cable (four at full power would be a little over), and make as many banks as you need.

Protect them: before the cables leave, a **Very High Voltage Relay** that opens on more current than the cable carries.
The current of a bank is 4 kW × its generators ÷ 3200 V.

## Stepping up

Instead of many 3.2 kV lines, take the power to a **step-up substation** with 3200V supply cables, about 120 kW each in
its nine feeder bays, and on with transmission towers at 51.2 kV. See [the grid](grid.md).

## Turbines

Divide the power you want by what one turbine gives (its tooltip shows it) to get how many you need, and build them in
banks: here four banks, one quarter each, so some can be turned off while the shaft keeps turning at the right speed.
Each needs fuel, and a signal that keeps it from overspeeding the shaft.

## Control and safety

Do not start it yet: control first.

- **Turbines**: a **PID Regulator** on speed, since you do not use all the power all the time. Steam turbines react
  slower than gas turbines, so give them tighter margins. Turn banks off by demand.
- **Generators**: on and off by shaft speed. Here one bank comes on at about 188 rad/s and another at about 194 rad/s,
  so the gas turbines never need restarting unless a lot is taken at once. They can also go off when the batteries are
  full.
- **Starter motors**: off as the speed rises; the number running is about (175 − speed) ÷ 175 × 4.
- **Overspeed**: a Clutch that couples a **Fixed Shaft** once the shaft passes about 244 rad/s. It wastes power quickly,
  but the turbines do not break.

## What it is for

The Irresponsible Electrical Drill in an auto miner is very fast; with an arc furnace, even more so. Or power a town and
the rest of your machines.

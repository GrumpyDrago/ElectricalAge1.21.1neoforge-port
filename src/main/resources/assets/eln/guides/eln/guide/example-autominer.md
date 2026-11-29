---
navigation:
  title: Auto miner
  parent: examples.md
  position: 3
---

# Auto miner

<Row>
  <ItemImage id="eln:auto_miner" />
  <ItemImage id="eln:dc_dc_converter" />
  <ItemImage id="eln:average_ferromagnetic_core" />
  <ItemImage id="eln:high_voltage_cable" />
  <ItemImage id="eln:mining_pipe" />
  <ItemImage id="eln:average_electrical_drill" />
  <ItemImage id="eln:electrical_breaker" />
</Row>

## A 200 V supply

Use the power unit of the [200 V build](example-200v.md): an existing 200 V line, or a new unit just for the miner.

## Up to 800 V

The **Auto Miner** runs on 800 V, so step the 200 V up with a **DC-DC Converter**. Note which of its sides is which in
the world, then in its screen:

- 4 **High Voltage Cables** on the 800 V side,
- 1 **Medium Voltage Cable** on the 200 V side,
- a **ferromagnetic core** of any kind in the middle.

That is a ratio of 1 to 4, and 200 × 4 = 800.

## The miner

Place the Auto Miner where you want to mine, and connect it to the converter with High Voltage Cable.

- It mines down to bedrock in a circle of 10 blocks radius.
- It leaves an open shaft in the middle, and fills what it digs with cobblestone.

In its screen, put an **electrical drill** (any kind) and a stack of **Mining Pipe** in their slots, and put a chest or
another inventory at the back of the miner for the ore.

## A breaker

Use **Electrical Breakers** early and often: they open the line on too high a voltage or current, before something
burns. Here one also turns the miner on and off. Put it on the 200 V line and set its maximum voltage to 250 V (a little
over the line's voltage does no harm).

## Run it

Fuel the 200 V unit, close the breaker, and the miner digs, slowly but surely. It is no silver bullet: you will still
have to move it now and then.

With much more power, an **Irresponsible Electrical Drill** in the miner is very fast: see the
[turbine power station](example-turbine-station.md).

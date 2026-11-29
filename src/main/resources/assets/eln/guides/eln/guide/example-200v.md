---
navigation:
  title: 200 V build
  parent: examples.md
  position: 2
---

# 200 V build

Start with the [50 V starter build](example-50v.md): this one is the same, one voltage up.

<Row>
  <ItemImage id="eln:200v_turbine" />
  <ItemImage id="eln:medium_voltage_cable" />
  <ItemImage id="eln:200v_macerator" />
  <ItemImage id="eln:200v_compressor" />
  <ItemImage id="eln:200v_magnetizer" />
  <ItemImage id="eln:200v_plate_machine" />
</Row>

## What changes

- **Medium Voltage Cable** instead of Low Voltage Cable.
- The **200V Turbine** instead of the 50V Turbine.
- The 200 V machines instead of the 50 V ones.

## Voltage control

Set the **Electrical Probe** near 200 V instead of 50 V, for example 100 % output at `200` and 0 % output at `210`.
Going a little over the line's voltage is fairly safe; going over its current is not.

With an **Analogic Regulator** instead, about 350 °C gives the same.

## Faster machines

**Machine Boosters** make 200 V machines much faster than the 50 V ones. With every machine boosted to the full, take
turns with them, or they draw more than the line carries.

## Next

This is a good base for the other examples. The [auto miner](example-autominer.md) is a good next step.

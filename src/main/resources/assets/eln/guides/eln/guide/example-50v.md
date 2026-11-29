---
navigation:
  title: 50 V starter build
  parent: examples.md
  position: 1
---

# 50 V starter build

The first and simplest power system you can build in survival, and the one that makes the parts for everything
after it.

<Row>
  <ItemImage id="eln:stone_heat_furnace" />
  <ItemImage id="eln:50v_turbine" />
  <ItemImage id="eln:small_passive_thermal_dissipator" />
  <ItemImage id="eln:low_voltage_cable" />
  <ItemImage id="eln:50v_macerator" />
</Row>

## Heat into power

A **50V Turbine** makes power from the difference in temperature between its hot side (marked red) and its cold side
(marked blue). Put a **Stone Heat Furnace** against the hot side and a few **Small Passive Thermal Dissipators** on the
cold side.

The furnace burns what a vanilla furnace burns; charcoal is a good start. It gives 4 kW of heat at full burn, and each
**Combustion Chamber** in it (up to eight) adds 500 W.

Connect a **50V Macerator** to the turbine with **Low Voltage Cable**.

## Running a machine

A machine works best with its voltage bar in the green. Its voltage drops when it starts working, so the furnace needs
more heat; when the machine stops, that heat is too much, and the furnace can overheat and explode. You can turn the
furnace up and down by hand with its control gauge, but that soon gets tiring. You can also hear it: the pitch and
loudness of a machine tell you whether it is running at its best.

## Steady temperature: the Analogic Regulator

<ItemImage id="eln:analogic_regulator" />

Put an **Analogic Regulator** in the furnace and it holds the temperature you set on the temperature gauge, the *set
point*, by working the control gauge itself. 250 to 300 °C gives roughly 50 V.

## Steady voltage: external control

<Row>
  <ItemImage id="eln:electrical_probe" />
  <ItemImage id="eln:signal_cable" />
</Row>

Better still, measure the voltage on the line and let that drive the furnace:

1. Put an **Electrical Probe** on the line and open it. Leave it measuring **voltage**.
2. Set the value for 100 % output to `50` and the value for 0 % output to `55`.
3. Make sure the probe is joined to the line's cable.
4. Run a **Signal Cable** from the probe to the side of the furnace.
5. In the furnace's screen, press **Internal control** once, so it reads **External control**.

The line now stays near 50 V whatever the machines do. External control is the base of every bigger build.

## More power

One 50V Turbine at full power gives 1 kW, all that one Low Voltage Cable carries. To add more, give each turbine its
own cable, or move up to the [200 V build](example-200v.md). Turbines in a line, front to back, share their power, and
furnaces side by side share their control signal, so one probe can run them all.

<Row>
  <ItemImage id="eln:50v_magnetizer" />
  <ItemImage id="eln:50v_compressor" />
  <ItemImage id="eln:50v_plate_machine" />
  <ItemImage id="eln:50v_macerator" />
  <ItemImage id="eln:machine_booster" />
</Row>

Add a **50V Magnetizer**, **50V Compressor**, **50V Plate Machine** and the **50V Macerator**: with these you can make
the parts for every other example, if slowly. **Machine Boosters** make machines faster, but draw more power.

## Next

Make **Alloy Plates**, **Advanced Electrical Motors** and **Advanced Machine Blocks**, then move on to the
[200 V build](example-200v.md).

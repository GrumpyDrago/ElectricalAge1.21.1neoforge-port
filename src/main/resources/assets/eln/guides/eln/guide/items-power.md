---
navigation:
  title: Power and cables
  parent: items.md
  position: 20
item_ids:
  - eln:energy_converter
  - eln:solar_tracker
  - eln:small_fuel_burner
  - eln:medium_fuel_burner
  - eln:big_fuel_burner
  - eln:hub
  - eln:low_voltage_cable
  - eln:medium_voltage_cable
  - eln:high_voltage_cable
  - eln:very_high_voltage_cable
  - eln:light_low_voltage_cable
  - eln:heavy_low_voltage_cable
  - eln:light_medium_voltage_cable
  - eln:heavy_medium_voltage_cable
  - eln:light_high_voltage_cable
  - eln:heavy_high_voltage_cable
  - eln:light_very_high_voltage_cable
  - eln:heavy_very_high_voltage_cable
  - eln:low_current_cable
  - eln:medium_current_cable
  - eln:high_current_cable
  - eln:copper_thermal_cable
  - eln:low_current_relay
  - eln:medium_current_relay
  - eln:high_current_relay
  - eln:type_j_socket
  - eln:type_e_socket
  - eln:low_voltage_relay
  - eln:medium_voltage_relay
  - eln:high_voltage_relay
  - eln:very_high_voltage_relay
  - eln:signal_relay
  - eln:10a_diode
  - eln:25a_diode
  - eln:power_capacitor
  - eln:power_inductor
  - eln:variable_inductor
  - eln:power_resistor
  - eln:rheostat
  - eln:thermistor
  - eln:very_high_voltage_switch
  - eln:high_voltage_switch
  - eln:low_voltage_switch
  - eln:medium_voltage_switch
  - eln:electrical_breaker
  - eln:energy_meter
  - eln:advanced_energy_meter
  - eln:mqtt_energy_meter
  - eln:electrical_fuse_holder
  - eln:configurable_summing_unit
  - eln:sample_and_hold
  - eln:lowpass_filter
  - eln:weak_50v_battery_charger
  - eln:50v_battery_charger
  - eln:200v_battery_charger
  - eln:50v_sub_main_board
  - eln:200v_sub_main_board
  - eln:800v_sub_main_board
  - eln:50v_busway
  - eln:50v_heavy_supply_cable
  - eln:200v_heavy_supply_cable
  - eln:800v_heavy_supply_cable
  - eln:50v_feeder_conduit
  - eln:200v_feeder_conduit
  - eln:800v_feeder_conduit
  - eln:feeder_crossover
  - eln:variable_dc_dc_converter
  - eln:dc_dc_converter
  - eln:50v_turbine
  - eln:200v_turbine
  - eln:steam_turbine
  - eln:generator
  - eln:gas_turbine
  - eln:joint
  - eln:joint_hub
  - eln:flywheel
  - eln:tachometer
  - eln:shaft_motor
  - eln:clutch
  - eln:fixed_shaft
  - eln:radial_motor
  - eln:crank_shaft
  - eln:rolling_shaft_machine
  - eln:large_steam_turbine
  - eln:large_gas_turbine
  - eln:large_generator
  - eln:large_shaft_motor
  - eln:polarized_shaft_generator
  - eln:polarized_shaft_motor
  - eln:low_power_transmitter_antenna
  - eln:low_power_receiver_antenna
  - eln:medium_power_transmitter_antenna
  - eln:medium_power_receiver_antenna
  - eln:high_power_transmitter_antenna
  - eln:high_power_receiver_antenna
  - eln:capacity_oriented_battery
  - eln:voltage_oriented_battery
  - eln:current_oriented_battery
  - eln:life_oriented_battery
  - eln:single_use_battery
  - eln:experimental_battery
  - eln:small_solar_panel
  - eln:small_rotating_solar_panel
  - eln:2x3_solar_panel
  - eln:2x3_rotating_solar_panel
  - eln:wind_turbine
  - eln:water_turbine
  - eln:small_passive_thermal_dissipator
  - eln:small_active_thermal_dissipator
  - eln:200v_active_thermal_dissipator
  - eln:50v_fuel_generator
  - eln:200v_fuel_generator
  - eln:50v_sub_main_cabinet
  - eln:200v_sub_main_cabinet
  - eln:800v_sub_main_cabinet
  - eln:800v_unit_substation
  - eln:200v_unit_substation
  - eln:50v_unit_substation
  - eln:50v_main_distribution_board
  - eln:200v_main_distribution_board
  - eln:800v_main_distribution_board
  - eln:overhead_lines
  - eln:large_rheostat
  - eln:grid_dc_dc_converter
  - eln:utility_pole_w_dc_dc_converter
  - eln:direct_utility_pole
  - eln:grid_switch
---

# Power and cables

Cables, generators, transformers, batteries and switching.

## Energy Exporter

<ItemImage id="eln:energy_converter" />

Gives Electrical Age power to the machines of other mods, as FE.  

It works in a line: Electrical Age cables go on its front, the copper face towards you when you place it, and the FE comes out of its back, the face with the glowing amber window, to the machine there. Place it against the machine you want to feed.

Only one way: power from other mods cannot be turned into Electrical Age power. Burn their fuels in the generators instead, or their steam in the steam turbine.

## Solar Tracker

<ItemImage id="eln:solar_tracker" />

Solar panel upgrade  

Goes in a rotating solar panel so it follows the sun all day by itself, which gives much more power than a fixed panel.

## Small Fuel Burner

<ItemImage id="eln:small_fuel_burner" />

Burn unit for the gas heat furnace.  
Produced heat power: 5.00kW  

## Medium Fuel Burner

<ItemImage id="eln:medium_fuel_burner" />

Burn unit for the gas heat furnace.  
Produced heat power: 10.0kW  

## Big Fuel Burner

<ItemImage id="eln:big_fuel_burner" />

Burn unit for the gas heat furnace.  
Produced heat power: 25.0kW  

## Hub

<ItemImage id="eln:hub" />

Allows crossing cables  
on one single block.  
Plain cables only: supply cables and  
busways cross on a Feeder Crossover.  

Routes cables: in its screen, click the paths between its sides on or off, to cross cables, or make a T or Y. Each of its four sides has its own cable slot, and a side connects only with a cable in it. That cable sets the side's limits, whatever cable meets it, so mind the voltages: a low voltage cable in a side on a high voltage line burns.

## Low Voltage Cable

<ItemImage id="eln:low_voltage_cable" />

Sneak and scroll to pick its colour.  
Nominal Ratings:  
- Voltage: 50.0V
- Current: 20.0A
- Power: 1.00kW
- Serial resistance: 25.0mΩ
- Conductor: 5.0 mm²

Place it on any side of a solid block, even upside down on a ceiling; cables on faces that meet join by themselves, unless a solid block is in the way. Painted cables only join cables of their colour, and a Hub joins exactly the ones you choose. Players walk through cables.

Every cable has a resistance, so it loses power as heat: the loss grows with the square of the current, which is why high voltages carry power further. Two cables side by side between the same points share the current and lose less. Above its voltage or current limit a cable burns: an Electrical Breaker prevents that.

## Medium Voltage Cable

<ItemImage id="eln:medium_voltage_cable" />

Sneak and scroll to pick its colour.  
Nominal Ratings:  
- Voltage: 200V
- Current: 10.0A
- Power: 2.00kW
- Serial resistance: 100mΩ
- Conductor: 2.5 mm²

Place it on any side of a solid block, even upside down on a ceiling; cables on faces that meet join by themselves, unless a solid block is in the way. Painted cables only join cables of their colour, and a Hub joins exactly the ones you choose. Players walk through cables.

Every cable has a resistance, so it loses power as heat: the loss grows with the square of the current, which is why high voltages carry power further. Two cables side by side between the same points share the current and lose less. Above its voltage or current limit a cable burns: an Electrical Breaker prevents that.

## High Voltage Cable

<ItemImage id="eln:high_voltage_cable" />

Sneak and scroll to pick its colour.  
Nominal Ratings:  
- Voltage: 800V
- Current: 6.25A
- Power: 5.00kW
- Serial resistance: 200mΩ
- Conductor: 1.6 mm²

Place it on any side of a solid block, even upside down on a ceiling; cables on faces that meet join by themselves, unless a solid block is in the way. Painted cables only join cables of their colour, and a Hub joins exactly the ones you choose. Players walk through cables.

Every cable has a resistance, so it loses power as heat: the loss grows with the square of the current, which is why high voltages carry power further. Two cables side by side between the same points share the current and lose less. Above its voltage or current limit a cable burns: an Electrical Breaker prevents that.

## Very High Voltage Cable

<ItemImage id="eln:very_high_voltage_cable" />

Sneak and scroll to pick its colour.  
Nominal Ratings:  
- Voltage: 3.20kV
- Current: 4.69A
- Power: 15.0kW
- Serial resistance: 133mΩ
- Conductor: 1.2 mm²

Place it on any side of a solid block, even upside down on a ceiling; cables on faces that meet join by themselves, unless a solid block is in the way. Painted cables only join cables of their colour, and a Hub joins exactly the ones you choose. Players walk through cables.

Every cable has a resistance, so it loses power as heat: the loss grows with the square of the current, which is why high voltages carry power further. Two cables side by side between the same points share the current and lose less. Above its voltage or current limit a cable burns: an Electrical Breaker prevents that.

## Light Low Voltage Cable

<ItemImage id="eln:light_low_voltage_cable" />

Sneak and scroll to pick its colour.  
Light: half the copper of a cable of its  
voltage, half the current, twice the loss  
per block. Two make a cable.  
Nominal Ratings:  
- Voltage: 50.0V
- Current: 10.0A
- Power: 500W
- Serial resistance: 50.0mΩ
- Conductor: 2.5 mm²

## Heavy Low Voltage Cable

<ItemImage id="eln:heavy_low_voltage_cable" />

Sneak and scroll to pick its colour.  
Heavy: twice the copper of a cable of its  
voltage, twice the current, half the loss  
per block.  
Nominal Ratings:  
- Voltage: 50.0V
- Current: 40.0A
- Power: 2.00kW
- Serial resistance: 12.5mΩ
- Conductor: 10.0 mm²

## Light Medium Voltage Cable

<ItemImage id="eln:light_medium_voltage_cable" />

Sneak and scroll to pick its colour.  
Light: half the copper of a cable of its  
voltage, half the current, twice the loss  
per block. Two make a cable.  
Nominal Ratings:  
- Voltage: 200V
- Current: 5.00A
- Power: 1.00kW
- Serial resistance: 200mΩ
- Conductor: 1.3 mm²

## Heavy Medium Voltage Cable

<ItemImage id="eln:heavy_medium_voltage_cable" />

Sneak and scroll to pick its colour.  
Heavy: twice the copper of a cable of its  
voltage, twice the current, half the loss  
per block.  
Nominal Ratings:  
- Voltage: 200V
- Current: 20.0A
- Power: 4.00kW
- Serial resistance: 50.0mΩ
- Conductor: 5.0 mm²

## Light High Voltage Cable

<ItemImage id="eln:light_high_voltage_cable" />

Sneak and scroll to pick its colour.  
Light: half the copper of a cable of its  
voltage, half the current, twice the loss  
per block. Two make a cable.  
Nominal Ratings:  
- Voltage: 800V
- Current: 3.13A
- Power: 2.50kW
- Serial resistance: 400mΩ
- Conductor: 0.8 mm²

## Heavy High Voltage Cable

<ItemImage id="eln:heavy_high_voltage_cable" />

Sneak and scroll to pick its colour.  
Heavy: twice the copper of a cable of its  
voltage, twice the current, half the loss  
per block.  
Nominal Ratings:  
- Voltage: 800V
- Current: 12.5A
- Power: 10.0kW
- Serial resistance: 100mΩ
- Conductor: 3.1 mm²

## Light Very High Voltage Cable

<ItemImage id="eln:light_very_high_voltage_cable" />

Sneak and scroll to pick its colour.  
Light: half the copper of a cable of its  
voltage, half the current, twice the loss  
per block. Two make a cable.  
Nominal Ratings:  
- Voltage: 3.20kV
- Current: 2.34A
- Power: 7.50kW
- Serial resistance: 267mΩ
- Conductor: 0.6 mm²

## Heavy Very High Voltage Cable

<ItemImage id="eln:heavy_very_high_voltage_cable" />

Sneak and scroll to pick its colour.  
Heavy: twice the copper of a cable of its  
voltage, twice the current, half the loss  
per block.  
Nominal Ratings:  
- Voltage: 3.20kV
- Current: 9.38A
- Power: 30.0kW
- Serial resistance: 66.7mΩ
- Conductor: 2.3 mm²

## Low Current Cable

<ItemImage id="eln:low_current_cable" />

Nominal Ratings:  
- Voltage: 120KV
- Current: 5.00A
- Power: 600KW
- Serial resistance: 20.0mΩ

## Medium Current Cable

<ItemImage id="eln:medium_current_cable" />

Nominal Ratings:  
- Voltage: 120KV
- Current: 20.0A
- Power: 2.40MW
- Serial resistance: 20.0mΩ

## High Current Cable

<ItemImage id="eln:high_current_cable" />

Nominal Ratings:  
- Voltage: 120KV
- Current: 100A
- Power: 12.0MW
- Serial resistance: 20.0mΩ

## Copper Thermal Cable

<ItemImage id="eln:copper_thermal_cable" />

Max. temperature: 980°C  
Min. temperature: -200°C  
Serial resistance: 1.00mK/W  
Parallel resistance: 50.0K/W  
Low serial resistance  
-\> High conductivity.  
High parallel resistance  
-\> Low power dissipation.  

Carries heat, as a cable carries power: between heat furnaces, turbines and dissipators. It stands up to 980 °C, hotter than the furnaces themselves.

## Low Current Relay

<ItemImage id="eln:low_current_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

## Medium Current Relay

<ItemImage id="eln:medium_current_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

## High Current Relay

<ItemImage id="eln:high_current_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

## Type J Socket

<ItemImage id="eln:type_j_socket" />

Supplies any device  
plugged in with energy.  

## Type E Socket

<ItemImage id="eln:type_e_socket" />

Supplies any device  
plugged in with energy.  

## Low Voltage Relay

<ItemImage id="eln:low_voltage_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

Opens or closes its line by signal: it switches on when the signal rises above 70 %, and off again only when it falls below 30 %, so a noisy signal does not make it chatter. In its screen you can choose whether it is closed or open without a signal. It has the same voltage and current limits as its cable.

## Medium Voltage Relay

<ItemImage id="eln:medium_voltage_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

Opens or closes its line by signal: it switches on when the signal rises above 70 %, and off again only when it falls below 30 %, so a noisy signal does not make it chatter. In its screen you can choose whether it is closed or open without a signal. It has the same voltage and current limits as its cable.

## High Voltage Relay

<ItemImage id="eln:high_voltage_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

Opens or closes its line by signal: it switches on when the signal rises above 70 %, and off again only when it falls below 30 %, so a noisy signal does not make it chatter. In its screen you can choose whether it is closed or open without a signal. It has the same voltage and current limits as its cable.

## Very High Voltage Relay

<ItemImage id="eln:very_high_voltage_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

Opens or closes its line by signal: it switches on when the signal rises above 70 %, and off again only when it falls below 30 %, so a noisy signal does not make it chatter. In its screen you can choose whether it is closed or open without a signal. It has the same voltage and current limits as its cable.

## Signal Relay

<ItemImage id="eln:signal_relay" />

A relay is an electrical  
contact that conducts  
current when a signal  
voltage is applied.  
The relay's input behaves  
like a Schmitt Trigger.  

Opens or closes its line by signal: it switches on when the signal rises above 70 %, and off again only when it falls below 30 %, so a noisy signal does not make it chatter. In its screen you can choose whether it is closed or open without a signal. It has the same voltage and current limits as its cable.

## 10A Diode

<ItemImage id="eln:10a_diode" />

Electrical current can only  
flow through the diode  
from anode to cathode  

## 25A Diode

<ItemImage id="eln:25a_diode" />

Electrical current can only  
flow through the diode  
from anode to cathode  

## Power Capacitor

<ItemImage id="eln:power_capacitor" />

Provides capacitance. Use with dielectrics and redstone  

Stores a little energy in an electric field, and gives it back as fast as it is taken: it smooths the voltage of a line and bridges short gaps, as when one generator takes over from another. Redstone sets its capacitance, and dielectrics its voltage: each dielectric raises its voltage but lowers its capacitance, so use no more than the line needs. It stores C × V² ÷ 2 joules.

Connect it between the line and ground: it charges while the line is high and discharges when it sags. In series, capacitors add their voltages; side by side, their capacitance.

## Power Inductor

<ItemImage id="eln:power_inductor" />

Provides inductance. Use with iron cores and bare copper cables  

Keeps a current flowing: it stores energy in a magnetic field while current flows, and gives it back when the current drops. Bare copper cables set its inductance, up to 19 cables for 100 H, and the core how much it wastes. It stores L × I² ÷ 2 joules, so it stores the most at a high current and low voltage. With nowhere for its current to go, its energy is lost.

## Variable Inductor

<ItemImage id="eln:variable_inductor" />

Signal controlled inductor  
Connect a signal wire to modulate inductance  
Inductance range: 100mH-100H  

## Power Resistor

<ItemImage id="eln:power_resistor" />

It's a resistor  

Limits the current: by Ohm's law, current = voltage ÷ resistance, so 50 V across 50 Ω gives 1 A. Coal dust sets its resistance. The power it takes becomes heat, and too much burns it.

## Rheostat

<ItemImage id="eln:rheostat" />

It's a resistor  

A resistor whose resistance a signal sets: at 100 % it is the resistance set with coal dust; at less, it resists less.

## Thermistor

<ItemImage id="eln:thermistor" />

It's a resistor  

## Very High Voltage Switch

<ItemImage id="eln:very_high_voltage_switch" />

Can break an electrical circuit  
interrupting the current.  

Breaks the circuit: use it to turn it on and off. It has the same limits as the cable it is made from.

## High Voltage Switch

<ItemImage id="eln:high_voltage_switch" />

Can break an electrical circuit  
interrupting the current.  

Breaks the circuit: use it to turn it on and off. It has the same limits as the cable it is made from.

## Low Voltage Switch

<ItemImage id="eln:low_voltage_switch" />

Can break an electrical circuit  
interrupting the current.  

Breaks the circuit: use it to turn it on and off. It has the same limits as the cable it is made from.

## Medium Voltage Switch

<ItemImage id="eln:medium_voltage_switch" />

Can break an electrical circuit  
interrupting the current.  

Breaks the circuit: use it to turn it on and off. It has the same limits as the cable it is made from.

## Electrical Breaker

<ItemImage id="eln:electrical_breaker" />

Protects electrical components  
Opens contact if:  
- - Voltage exceeds a certain level
- - Current exceeds the cable limit

Opens the line before a cable burns: when the current is more than its cable carries, or the voltage leaves the range you set. Its button opens and closes it by hand; closing it while the line is outside its limits trips it again.

The cable in its slot is what it measures by, not what it connects to: put in the cable of the line it protects. A high voltage cable in a breaker on a heavy low voltage line trips it (and can burn) even though the line itself is fine.

## Energy Meter

<ItemImage id="eln:energy_meter" />

Measures the energy and power going through it, between its two sides.  

## Advanced Energy Meter

<ItemImage id="eln:advanced_energy_meter" />

An energy meter with more readings and a time base.  

## MQTT Energy Meter

<ItemImage id="eln:mqtt_energy_meter" />

An energy meter that publishes its readings over MQTT.  

## Electrical Fuse Holder

<ItemImage id="eln:electrical_fuse_holder" />

Protects electrical components.  
Fuse melts if current exceeds the  
fuse limit  

## Configurable summing unit

<ItemImage id="eln:configurable_summing_unit" />

The summing unit outputs the sum of  
the three weighted inputs.The  
gain for each input can be configured.  

Adds its inputs, each multiplied by its own gain set in its screen (1 by default). A negative gain subtracts that input.

## Sample and hold

<ItemImage id="eln:sample_and_hold" />

Samples the voltage of a varying analog signal when  
the clock input changes from 0 to 1 and holds its  
output voltage at a constant level until next clock pulse.  
You can see it as an analog D-Flipflop.  

## Lowpass filter

<ItemImage id="eln:lowpass_filter" />

Lowpass filter - Passes signals with a  
frequency lower than a certain cutoff frequency  
and attenuates signals with frequencies higher  
than the cutoff frequency.  

## Weak 50V Battery Charger

<ItemImage id="eln:weak_50v_battery_charger" />

Can be used to recharge  
electrical items like:  
Flash Light, X-Ray scanner  
and Portable Battery ...  
Nominal power: 200W  

Charges portable batteries and capacitors, flashlights, the portable drill and axe, the X-Ray scanner and E-Coal armor. Machine Boosters make it charge faster.

## 50V Battery Charger

<ItemImage id="eln:50v_battery_charger" />

Can be used to recharge  
electrical items like:  
Flash Light, X-Ray scanner  
and Portable Battery ...  
Nominal power: 400W  

Charges portable batteries and capacitors, flashlights, the portable drill and axe, the X-Ray scanner and E-Coal armor. Machine Boosters make it charge faster.

## 200V Battery Charger

<ItemImage id="eln:200v_battery_charger" />

Can be used to recharge  
electrical items like:  
Flash Light, X-Ray scanner  
and Portable Battery ...  
Nominal power: 1.00kW  

Charges portable batteries and capacitors, flashlights, the portable drill and axe, the X-Ray scanner and E-Coal armor. Machine Boosters make it charge faster.

## Overcurrent Protection Relay

<ItemImage id="eln:overcurrent_protection_relay" />

A breaker driven by an overcurrent relay, as on power lines.  
Trips on inverse-time curves, at once on a short circuit,  
and can close again by itself a few times.  
Put a cable in it to rate the contacts.  
Left: closed signal output. Right: remote trip input.  

More: [protection](protection.md).

## Battery Management System

<ItemImage id="eln:battery_management_system" />

A battery addon: put it in a battery's slot.  
It cuts the cells off when they are flat,  
stops charging when they are full,  
and opens on overcurrent, by itself.  

More: [protection](protection.md).

## Automatic Transfer Switch

<ItemImage id="eln:automatic_transfer_switch" />

Feeds a load from the mains, and switches it  
to a backup source when the mains fail.  
With a battery and a charger it makes a UPS.  
Front: load. Back: mains. Left: backup. Right: on-backup signal.  
Put a cable in it to rate the contacts.  

More: [protection](protection.md).

## 200V Breaker Box

<ItemImage id="eln:200v_breaker_box" />

Eight circuit breakers that feed the lines  
of a power bundle cable from one supply.  
Front: supply. Back: power bundle cable.  
Nominal voltage: 200V  
Breakers from 1.00 to 10.0 A; feed it with a supply cable.  
Each trips on a lasting overload or at once on a short circuit.  
Breaking a short circuit can make an arc flash.  

More: [breaker boxes](breaker-boxes.md).

## 50V Breaker Box

<ItemImage id="eln:50v_breaker_box" />

Eight circuit breakers that feed the lines  
of a power bundle cable from one supply.  
Front: supply. Back: power bundle cable.  
Nominal voltage: 50.0V  
Breakers from 2.00 to 20.0 A; feed it with a supply cable.  
Each trips on a lasting overload or at once on a short circuit.  
Breaking a short circuit can make an arc flash.  

More: [breaker boxes](breaker-boxes.md).

## 800V Breaker Box

<ItemImage id="eln:800v_breaker_box" />

Eight circuit breakers that feed the lines  
of a power bundle cable from one supply.  
Front: supply. Back: power bundle cable.  
Nominal voltage: 800V  
Breakers from 1.00 to 6.00 A; feed it with a supply cable.  
Each trips on a lasting overload or at once on a short circuit.  
Breaking a short circuit can make an arc flash.  

More: [breaker boxes](breaker-boxes.md).

## 50V Sub-Main Board

<ItemImage id="eln:50v_sub_main_board" />

A sub-main board: one feeder in through its  
incoming breaker, three ways out, each  
with its own breaker.  
Nominal voltage: 50.0V  
Ways from 20.0 to 160 A, the incomer from 80.0 to 480 A.  
Takes supply cables, heavy supply cables  
and busways; a heavy supply cable feeds a  
breaker box at its full output.  
Trips after the breaker boxes it feeds.  
Fed by a feeder conduit, it takes the line picked in its screen.  
Craft it alone to swap the one block board and the two block cabinet.  
Hung on a wall. Top: feeder in. Left, bottom and right: ways out.  

## 200V Sub-Main Board

<ItemImage id="eln:200v_sub_main_board" />

A sub-main board: one feeder in through its  
incoming breaker, three ways out, each  
with its own breaker.  
Nominal voltage: 200V  
Ways from 10.0 to 80.0 A, the incomer from 40.0 to 240 A.  
Takes supply cables, heavy supply cables  
and busways; a heavy supply cable feeds a  
breaker box at its full output.  
Trips after the breaker boxes it feeds.  
Fed by a feeder conduit, it takes the line picked in its screen.  
Craft it alone to swap the one block board and the two block cabinet.  
Hung on a wall. Top: feeder in. Left, bottom and right: ways out.  

## 800V Sub-Main Board

<ItemImage id="eln:800v_sub_main_board" />

A sub-main board: one feeder in through its  
incoming breaker, three ways out, each  
with its own breaker.  
Nominal voltage: 800V  
Ways from 6.00 to 50.0 A, the incomer from 25.0 to 150 A.  
Takes supply cables, heavy supply cables  
and busways; a heavy supply cable feeds a  
breaker box at its full output.  
Trips after the breaker boxes it feeds.  
Fed by a feeder conduit, it takes the line picked in its screen.  
Craft it alone to swap the one block board and the two block cabinet.  
Hung on a wall. Top: feeder in. Left, bottom and right: ways out.  

## MPPT Charge Controller

<ItemImage id="eln:mppt_charge_controller" />

Charges a battery from solar panels or a wind turbine  
at their maximum power point, whatever the battery voltage.  
Front: + of the panels or turbine. Back: + of the battery.  
Right: common negative, for the - of both. Left: power signal.  
Maximum input voltage:  300V  
Maximum output current:  60.0A  
Efficiency:  97.5%  

More: [renewables](renewables.md).

## 200V Grid-Tie Solar Inverter

<ItemImage id="eln:200v_grid_tie_solar_inverter" />

Output voltage:  200V  
Feeds the power of solar panels into a grid  
at their maximum power point. Stops when the  
grid is down, so it never powers a dead line.  
Front: + of the panels. Back: + of the output.  
Right: common negative. Left: power signal.  
Maximum input voltage:  600V  
Efficiency:  97.5%  

More: [renewables](renewables.md).

## 800V Grid-Tie Solar Inverter

<ItemImage id="eln:800v_grid_tie_solar_inverter" />

Output voltage:  800V  
Feeds the power of solar panels into a grid  
at their maximum power point. Stops when the  
grid is down, so it never powers a dead line.  
Front: + of the panels. Back: + of the output.  
Right: common negative. Left: power signal.  
Maximum input voltage:  600V  
Efficiency:  97.5%  

More: [renewables](renewables.md).

## 200V Off-Grid Solar Inverter

<ItemImage id="eln:200v_off_grid_solar_inverter" />

Output voltage:  200V  
Makes its own supply from solar panels, at  
their maximum power point, with no grid.  
Front: + of the panels. Back: + of the output.  
Right: common negative. Left: power signal.  
Maximum input voltage:  600V  
Efficiency:  97.5%  

More: [renewables](renewables.md).

## 50V Supply Cable

<ItemImage id="eln:50v_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 50.0V
- Current: 80.0A
- Power: 4.00kW
- Serial resistance: 6.25mΩ
- Conductor: 20.0 mm²

More: [breaker boxes](breaker-boxes.md).

## 200V Supply Cable

<ItemImage id="eln:200v_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 200V
- Current: 40.0A
- Power: 8.00kW
- Serial resistance: 25.0mΩ
- Conductor: 10.0 mm²

More: [breaker boxes](breaker-boxes.md).

## 800V Supply Cable

<ItemImage id="eln:800v_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 800V
- Current: 25.0A
- Power: 20.0kW
- Serial resistance: 50.0mΩ
- Conductor: 6.3 mm²

More: [breaker boxes](breaker-boxes.md).

## 50V Power Conduit

<ItemImage id="eln:50v_power_conduit" />

Eight circuits in one pipe. It joins other  
conduits, bundles and breaker boxes line for line.  
Where it meets a machine or a cable, open it  
to pick the line that side joins.  
Each line: 50.0 V, 20.0 A.  

More: [breaker boxes](breaker-boxes.md).

## 200V Power Conduit

<ItemImage id="eln:200v_power_conduit" />

Eight circuits in one pipe. It joins other  
conduits, bundles and breaker boxes line for line.  
Where it meets a machine or a cable, open it  
to pick the line that side joins.  
Each line: 200 V, 10.0 A.  

More: [breaker boxes](breaker-boxes.md).

## 800V Power Conduit

<ItemImage id="eln:800v_power_conduit" />

Eight circuits in one pipe. It joins other  
conduits, bundles and breaker boxes line for line.  
Where it meets a machine or a cable, open it  
to pick the line that side joins.  
Each line: 800 V, 6.25 A.  

More: [breaker boxes](breaker-boxes.md).

## 200V Busway

<ItemImage id="eln:200v_busway" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 200V
- Current: 320A
- Power: 64.0kW
- Serial resistance: 3.13mΩ
- Conductor: 80.0 mm²

More: [breaker boxes](breaker-boxes.md).

## 800V Busway

<ItemImage id="eln:800v_busway" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 800V
- Current: 200A
- Power: 160KW
- Serial resistance: 6.25mΩ
- Conductor: 50.0 mm²

More: [breaker boxes](breaker-boxes.md).

## 3200V Busway

<ItemImage id="eln:3200v_busway" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 3.20kV
- Current: 150A
- Power: 480KW
- Serial resistance: 4.17mΩ
- Conductor: 37.5 mm²

More: [breaker boxes](breaker-boxes.md).

## 50V Busway

<ItemImage id="eln:50v_busway" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 50.0V
- Current: 640A
- Power: 32.0kW
- Serial resistance: 7.81µΩ
- Conductor: 160.0 mm²

## 50V Heavy Supply Cable

<ItemImage id="eln:50v_heavy_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 50.0V
- Current: 160A
- Power: 8.00kW
- Serial resistance: 3.13mΩ
- Conductor: 40.0 mm²

## 200V Heavy Supply Cable

<ItemImage id="eln:200v_heavy_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 200V
- Current: 80.0A
- Power: 16.0kW
- Serial resistance: 12.5mΩ
- Conductor: 20.0 mm²

## 800V Heavy Supply Cable

<ItemImage id="eln:800v_heavy_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 800V
- Current: 50.0A
- Power: 40.0kW
- Serial resistance: 25.0mΩ
- Conductor: 12.5 mm²

## 50V Feeder Conduit

<ItemImage id="eln:50v_feeder_conduit" />

Four feeders in one trunking, from a main  
board to its sub-main boards.  
It joins only feeder conduits, main boards  
and sub-main boards; each sub-main board  
takes the line picked in its screen.  
Each line: 50.0 V, 160 A.  

## 200V Feeder Conduit

<ItemImage id="eln:200v_feeder_conduit" />

Four feeders in one trunking, from a main  
board to its sub-main boards.  
It joins only feeder conduits, main boards  
and sub-main boards; each sub-main board  
takes the line picked in its screen.  
Each line: 200 V, 80.0 A.  

## 800V Feeder Conduit

<ItemImage id="eln:800v_feeder_conduit" />

Four feeders in one trunking, from a main  
board to its sub-main boards.  
It joins only feeder conduits, main boards  
and sub-main boards; each sub-main board  
takes the line picked in its screen.  
Each line: 800 V, 50.0 A.  

## Feeder Crossover

<ItemImage id="eln:feeder_crossover" />

Two supply cables or busways crossing  
on one block without touching.  
Put a feeder in each slot. In its screen,  
send them straight across or turn them.  

## 3200V Supply Cable

<ItemImage id="eln:3200v_supply_cable" />

Sneak and scroll to pick its colour.  
A feeder: joins batteries, generators, inverters,  
breaker boxes, switchgear and other feeders,  
not plain cables or machines that only use power.  
Nominal Ratings:  
- Voltage: 3.20kV
- Current: 18.8A
- Power: 60.0kW
- Serial resistance: 33.3mΩ
- Conductor: 4.7 mm²

More: [grid](grid.md).

## Variable DC-DC Converter

<ItemImage id="eln:variable_dc_dc_converter" />

Transforms an input voltage to  
an output voltage.  
The output voltage is controlled  
from a signal input  

## DC-DC Converter

<ItemImage id="eln:dc_dc_converter" />

Transforms an input voltage to  
an output voltage.  

Changes one voltage into another. Put cables in its two windings and a ferromagnetic core in the middle: output voltage = input voltage × output cables ÷ input cables. One Low Voltage Cable on a 50 V side and four Medium Voltage Cables on the other give 200 V. Either side can be the input. Do not change the cables while it is powered.

## 50V Turbine

<ItemImage id="eln:50v_turbine" />

Generates electricity using heat.  
Nominal usage:  
- Temperature difference: 250°C
- Voltage: 50.0V
- Power: 1.00kW

Makes power from the difference in temperature between its hot side (red) and its cold side (blue): a Stone Heat Furnace on the hot side, dissipators on the cold side. The bigger the difference, the more power, and the higher its pitch. It passes heat through as the load asks for power. The hotter the hot side compared with the cold side, the larger the share of the heat it turns into power. Turbines in a line, front to back, share their power. Spin it up too hard and it fails. See the 50 V starter build.

## 200V Turbine

<ItemImage id="eln:200v_turbine" />

Generates electricity using heat.  
Nominal usage:  
- Temperature difference: 350°C
- Voltage: 200V
- Power: 2.00kW

Makes power from the difference in temperature between its hot side (red) and its cold side (blue), as the 50V Turbine, at 200 V. See the 200 V build.

## Steam Turbine

<ItemImage id="eln:steam_turbine" />

Converts steam into mechanical energy.  
Nominal usage -\>  
- Steam input: 7.20 B/s
- Power out: 1.63kW  - 130KW
Optimal rads: 200rad/s  
Max rads: 250rad/s  

Turns steam into rotation; put a Generator on its shaft for power. It starts on steam alone, slowly; for a quicker start, spin it up with the generator. See the steam turbine example.

## Generator

<ItemImage id="eln:generator" />

Converts mechanical energy into electricity, or (badly) vice versa.  
Nominal usage -\>  
Voltage out: 3.20kV  
Power out: 4.00kW  
- Rads:  200rad/s
Max rads: 250rad/s  

Turns the rotation of a shaft into power, and back: fed power, it spins the shaft up, which is how gas turbines are started. That way round it is less efficient, so do not let power flow back into it unless you mean to. Its voltage follows the shaft speed: 3.2 kV at 200 rad/s. Its lights show red while it draws power, green while it gives power. See the turbine examples.

## Gas Turbine

<ItemImage id="eln:gas_turbine" />

Converts fuel into mechanical energy.  
Nominal usage -\>  
- Fuel input: 4.00 mB/s
- Power out: 2.05kW  - 13.5kW
Optimal rads: 200rad/s  
Max rads: 250rad/s  

Turns fuel into rotation; put a Generator on its shaft for power. It burns light fuels (gasoline, diesel, ethanol and the like) and burnable gases. It cannot start itself: spin it past about 160 rad/s with its generator first, then throttle it by signal, or it speeds up until the shaft breaks. See the gas turbine example.

## Joint

<ItemImage id="eln:joint" />

Joins shafts, to carry rotation between machines.  

## Joint hub

<ItemImage id="eln:joint_hub" />

Joins up to four shafts.  

## Flywheel

<ItemImage id="eln:flywheel" />

Stores energy in its spin and smooths the speed of a shaft.  

Stores energy in its spin, so the shaft speed changes more slowly: steadier, but slower to start.

## Tachometer

<ItemImage id="eln:tachometer" />

Gives the speed of a shaft as a signal.  

Gives a shaft's speed as a signal. Set the speed for 100 % and the speed for 0 %; in between, the signal follows the speed, and beyond them it stays at the end. Set the 100 % speed below the 0 % one for a signal that falls as the shaft speeds up: 100 % at 100 rad/s and 0 % at 150 rad/s gives 50 % at 125 rad/s.

## Shaft Motor

<ItemImage id="eln:shaft_motor" />

Converts electricity into mechanical energy, or (badly) vice versa.  
Nominal usage -\>  
- Voltage in: 3.20kV
- Power in: 1.20kW
- rad/s:  200rad/s
Max rad/s:  250rad/s  

## Clutch

<ItemImage id="eln:clutch" />

Joins or splits two shafts, by signal.  

## Fixed Shaft

<ItemImage id="eln:fixed_shaft" />

A shaft that does not turn: holds the shafts joined to it still.  

## Radial Motor

<ItemImage id="eln:radial_motor" />

Converts fuel into mechanical energy.  
Nominal usage -\>  
- Fuel input: 64.0 mB/s
- Power out: 16.4kW  - 108KW
Optimal rads: 200rad/s  
Max rads: 250rad/s  

## Crank Shaft

<ItemImage id="eln:crank_shaft" />

Player crankable shaft  
Can rotate slowly  
Max rads: 20.0rad/s  

## Rolling Shaft Machine

<ItemImage id="eln:rolling_shaft_machine" />

Makes shafts.  

## Large Steam Turbine

<ItemImage id="eln:large_steam_turbine" />

Converts steam into mechanical energy.  
Nominal usage -\>  
- Steam input: 194 B/s
- Power out: 43.9kW  - 3.51MW
Optimal rads: 200rad/s  
Max rads: 250rad/s  

## Large Gas Turbine

<ItemImage id="eln:large_gas_turbine" />

Converts fuel into mechanical energy.  
Nominal usage -\>  
- Fuel input: 108 mB/s
- Power out: 55.4kW  - 365KW
Optimal rads: 200rad/s  
Max rads: 250rad/s  

## Large Generator

<ItemImage id="eln:large_generator" />

Converts mechanical energy into electricity, or (badly) vice versa.  
Nominal usage -\>  
Voltage out: 12.8kV  
Power out: 108KW  
- Rads:  200rad/s
Max rads: 250rad/s  

## Large Shaft Motor

<ItemImage id="eln:large_shaft_motor" />

Converts electricity into mechanical energy, or (badly) vice versa.  
Nominal usage -\>  
- Voltage in: 12.8kV
- Power in: 32.4kW
- rad/s:  200rad/s
Max rad/s:  250rad/s  

## Polarized Shaft Generator

<ItemImage id="eln:polarized_shaft_generator" />

Converts mechanical energy into electricity, or (badly) vice versa.  
Nominal usage -\>  
Voltage out: 3.20kV  
Power out: 4.00kW  
- Rads:  200rad/s
Max rads: 250rad/s  

## Polarized Shaft Motor

<ItemImage id="eln:polarized_shaft_motor" />

Converts electricity into mechanical energy, or (badly) vice versa.  
Nominal usage -\>  
- Voltage in: 3.20kV
- Power in: 1.20kW
- rad/s:  200rad/s
Max rad/s:  250rad/s  

## Low Power Transmitter Antenna

<ItemImage id="eln:low_power_transmitter_antenna" />

Wireless energy transmitter.  
Nominal usage:  
- Voltage: 50.0V
- Power: 250W
- Range: 200 blocks
- Efficiency: 70.0% up to 90.0%

Beams power through the air to a receiver antenna facing it, less of it the further away. Its control input sets how much it sends (nothing at 0 %); its signal input gets what the receiver sends back, so the receiver can throttle it before it is overloaded. Strong transmitters can set things on fire.

## Low Power Receiver Antenna

<ItemImage id="eln:low_power_receiver_antenna" />

Wireless energy receiver.  
Nominal usage:  
- Voltage: 50.0V
- Power: 250W

Catches the power of a transmitter antenna facing it. A signal on its signal input goes back to the transmitter, to throttle it: a receiver given more power than it handles fails.

## Medium Power Transmitter Antenna

<ItemImage id="eln:medium_power_transmitter_antenna" />

Wireless energy transmitter.  
Nominal usage:  
- Voltage: 200V
- Power: 1.00kW
- Range: 250 blocks
- Efficiency: 75.0% up to 90.0%

Beams power through the air to a receiver antenna facing it; see the Low Power Transmitter Antenna.

## Medium Power Receiver Antenna

<ItemImage id="eln:medium_power_receiver_antenna" />

Wireless energy receiver.  
Nominal usage:  
- Voltage: 200V
- Power: 1.00kW

Catches the power of a transmitter antenna facing it; see the Low Power Receiver Antenna.

## High Power Transmitter Antenna

<ItemImage id="eln:high_power_transmitter_antenna" />

Wireless energy transmitter.  
Nominal usage:  
- Voltage: 800V
- Power: 2.00kW
- Range: 300 blocks
- Efficiency: 80.0% up to 95.0%

Beams power through the air to a receiver antenna facing it; see the Low Power Transmitter Antenna.

## High Power Receiver Antenna

<ItemImage id="eln:high_power_receiver_antenna" />

Wireless energy receiver.  
Nominal usage:  
- Voltage: 800V
- Power: 2.00kW

Catches the power of a transmitter antenna facing it; see the Low Power Receiver Antenna.

## Cost Oriented Battery

<ItemImage id="eln:cost_oriented_battery" />

Nominal voltage: 50.0V  
Nominal power: 250W  
Energy capacity: 120KJ  
Internal resistance: 400mΩ  
Actual charge: 50.0%  
Life: 100%  

The cheapest rechargeable battery, from lead. Like real batteries, it wears with use, faster when charged or discharged too hard or pushed above its voltage. See the batteries page.

More: [batteries](batteries.md).

## Capacity Oriented Battery

<ItemImage id="eln:capacity_oriented_battery" />

Nominal voltage: 12.5V  
Nominal power: 125W  
Energy capacity: 480KJ  
Internal resistance: 50.0mΩ  
Actual charge: 50.0%  
Life: 100%  

Holds the most energy, at a lower voltage. Like real batteries, it wears with use, faster when charged or discharged too hard or pushed above its voltage. See the batteries page.

## Voltage Oriented Battery

<ItemImage id="eln:voltage_oriented_battery" />

Nominal voltage: 200V  
Nominal power: 250W  
Energy capacity: 120KJ  
Internal resistance: 6.40Ω  
Actual charge: 50.0%  
Life: 100%  

A 200 V battery, where most are 50 V. Like real batteries, it wears with use, faster when charged or discharged too hard or pushed above its voltage. See the batteries page.

## Current Oriented Battery

<ItemImage id="eln:current_oriented_battery" />

Nominal voltage: 50.0V  
Nominal power: 1.00kW  
Energy capacity: 80.0kJ  
Internal resistance: 100mΩ  
Actual charge: 50.0%  
Life: 100%  

Gives and takes large currents without harm: fast to charge and discharge. Like real batteries, it wears with use, faster when charged or discharged too hard or pushed above its voltage. See the batteries page.

## Life Oriented Battery

<ItemImage id="eln:life_oriented_battery" />

Nominal voltage: 50.0V  
Nominal power: 250W  
Energy capacity: 120KJ  
Internal resistance: 400mΩ  
Actual charge: 50.0%  

Lasts much longer than the others, for gold. Like real batteries, it wears with use, faster when charged or discharged too hard or pushed above its voltage. See the batteries page.

## Single-use Battery

<ItemImage id="eln:single_use_battery" />

Nominal voltage: 50.0V  
Nominal power: 500W  
Energy capacity: 60.0kJ  
Internal resistance: 200mΩ  
Actual charge: 100%  

Comes fully charged and cannot be recharged; it holds a little more than the others. Made with coal or charcoal.

## Experimental Battery

<ItemImage id="eln:experimental_battery" />

Nominal voltage: 100V  
Nominal power: 2.00kW  
Energy capacity: 240KJ  
Internal resistance: 200mΩ  
Actual charge: 50.0%  

## Lead-Acid Battery

<ItemImage id="eln:lead_acid_battery" />

Nominal voltage: 50.0V  
Nominal power: 375W  
Energy capacity: 216KJ  
Internal resistance: 667mΩ  
Chemistry: Lead-acid  
Full at 53.0 V, empty at 40.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Nickel-Cadmium Battery

<ItemImage id="eln:nickel_cadmium_battery" />

Nominal voltage: 50.0V  
Nominal power: 500W  
Energy capacity: 161KJ  
Internal resistance: 350mΩ  
Chemistry: Nickel-cadmium  
Full at 53.0 V, empty at 42.5 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Lithium-Ion Battery

<ItemImage id="eln:lithium_ion_battery" />

Nominal voltage: 50.0V  
Nominal power: 500W  
Energy capacity: 360KJ  
Internal resistance: 150mΩ  
Chemistry: Lithium-ion  
Full at 55.0 V, empty at 42.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## LiFePO4 Battery

<ItemImage id="eln:lifepo4_battery" />

Nominal voltage: 50.0V  
Nominal power: 750W  
Energy capacity: 360KJ  
Internal resistance: 100mΩ  
Chemistry: Lithium iron phosphate  
Full at 52.5 V, empty at 44.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Battery Container

<ItemImage id="eln:battery_container" />

Nominal voltage: 800V  
Nominal power: 17.8kW  
Energy capacity: 10.7MJ  
Internal resistance: 1.08Ω  
Chemistry: Lithium iron phosphate  
Full at 840.0 V, empty at 704.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Lead-Acid Battery Container

<ItemImage id="eln:lead_acid_battery_container" />

Nominal voltage: 800V  
Nominal power: 5.35kW  
Energy capacity: 6.42MJ  
Internal resistance: 12.0Ω  
Chemistry: Lead-acid  
Full at 848.0 V, empty at 640.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Nickel-Cadmium Battery Container

<ItemImage id="eln:nickel_cadmium_battery_container" />

Nominal voltage: 800V  
Nominal power: 13.3kW  
Energy capacity: 4.78MJ  
Internal resistance: 3.38Ω  
Chemistry: Nickel-cadmium  
Full at 848.0 V, empty at 680.0 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Lithium-Ion Battery Container

<ItemImage id="eln:lithium_ion_battery_container" />

Nominal voltage: 800V  
Nominal power: 11.1kW  
Energy capacity: 10.7MJ  
Internal resistance: 1.72Ω  
Chemistry: Lithium-ion  
Full at 880.0 V, empty at 672.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Capacity Oriented Battery Container

<ItemImage id="eln:capacity_oriented_battery_container" />

Nominal voltage: 800V  
Nominal power: 8.91kW  
Energy capacity: 21.4MJ  
Internal resistance: 2.15Ω  
Chemistry: Lithium iron phosphate  
Full at 840.0 V, empty at 704.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Battery Container

<ItemImage id="eln:current_oriented_battery_container" />

Nominal voltage: 800V  
Nominal power: 35.6kW  
Energy capacity: 5.35MJ  
Internal resistance: 539mΩ  
Chemistry: Lithium iron phosphate  
Full at 840.0 V, empty at 704.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Battery Container

<ItemImage id="eln:life_oriented_battery_container" />

Nominal voltage: 800V  
Nominal power: 17.8kW  
Energy capacity: 10.7MJ  
Internal resistance: 1.08Ω  
Chemistry: Lithium iron phosphate  
Full at 840.0 V, empty at 704.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented Lead-Acid Battery Container

<ItemImage id="eln:capacity_oriented_lead_acid_battery_container" />

Nominal voltage: 800V  
Nominal power: 2.67kW  
Energy capacity: 12.8MJ  
Internal resistance: 23.9Ω  
Chemistry: Lead-acid  
Full at 848.0 V, empty at 640.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Lead-Acid Battery Container

<ItemImage id="eln:current_oriented_lead_acid_battery_container" />

Nominal voltage: 800V  
Nominal power: 10.7kW  
Energy capacity: 3.21MJ  
Internal resistance: 5.99Ω  
Chemistry: Lead-acid  
Full at 848.0 V, empty at 640.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Lead-Acid Battery Container

<ItemImage id="eln:life_oriented_lead_acid_battery_container" />

Nominal voltage: 800V  
Nominal power: 5.35kW  
Energy capacity: 6.42MJ  
Internal resistance: 12.0Ω  
Chemistry: Lead-acid  
Full at 848.0 V, empty at 640.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented Nickel-Cadmium Battery Container

<ItemImage id="eln:capacity_oriented_nickel_cadmium_battery_container" />

Nominal voltage: 800V  
Nominal power: 6.63kW  
Energy capacity: 9.55MJ  
Internal resistance: 6.75Ω  
Chemistry: Nickel-cadmium  
Full at 848.0 V, empty at 680.0 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Nickel-Cadmium Battery Container

<ItemImage id="eln:current_oriented_nickel_cadmium_battery_container" />

Nominal voltage: 800V  
Nominal power: 26.5kW  
Energy capacity: 2.39MJ  
Internal resistance: 1.69Ω  
Chemistry: Nickel-cadmium  
Full at 848.0 V, empty at 680.0 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Nickel-Cadmium Battery Container

<ItemImage id="eln:life_oriented_nickel_cadmium_battery_container" />

Nominal voltage: 800V  
Nominal power: 13.3kW  
Energy capacity: 4.78MJ  
Internal resistance: 3.38Ω  
Chemistry: Nickel-cadmium  
Full at 848.0 V, empty at 680.0 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented Lithium-Ion Battery Container

<ItemImage id="eln:capacity_oriented_lithium_ion_battery_container" />

Nominal voltage: 800V  
Nominal power: 5.57kW  
Energy capacity: 21.4MJ  
Internal resistance: 3.45Ω  
Chemistry: Lithium-ion  
Full at 880.0 V, empty at 672.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Lithium-Ion Battery Container

<ItemImage id="eln:current_oriented_lithium_ion_battery_container" />

Nominal voltage: 800V  
Nominal power: 22.3kW  
Energy capacity: 5.35MJ  
Internal resistance: 862mΩ  
Chemistry: Lithium-ion  
Full at 880.0 V, empty at 672.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Lithium-Ion Battery Container

<ItemImage id="eln:life_oriented_lithium_ion_battery_container" />

Nominal voltage: 800V  
Nominal power: 11.1kW  
Energy capacity: 10.7MJ  
Internal resistance: 1.72Ω  
Chemistry: Lithium-ion  
Full at 880.0 V, empty at 672.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented Lead-Acid Battery

<ItemImage id="eln:capacity_oriented_lead_acid_battery" />

Nominal voltage: 25.0V  
Nominal power: 188W  
Energy capacity: 432KJ  
Internal resistance: 333mΩ  
Chemistry: Lead-acid  
Full at 26.5 V, empty at 20.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Voltage Oriented Lead-Acid Battery

<ItemImage id="eln:voltage_oriented_lead_acid_battery" />

Nominal voltage: 100V  
Nominal power: 375W  
Energy capacity: 216KJ  
Internal resistance: 2.67Ω  
Chemistry: Lead-acid  
Full at 106.0 V, empty at 80.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Lead-Acid Battery

<ItemImage id="eln:current_oriented_lead_acid_battery" />

Nominal voltage: 50.0V  
Nominal power: 750W  
Energy capacity: 108KJ  
Internal resistance: 333mΩ  
Chemistry: Lead-acid  
Full at 53.0 V, empty at 40.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Lead-Acid Battery

<ItemImage id="eln:life_oriented_lead_acid_battery" />

Nominal voltage: 50.0V  
Nominal power: 375W  
Energy capacity: 216KJ  
Internal resistance: 667mΩ  
Chemistry: Lead-acid  
Full at 53.0 V, empty at 40.0 V  
Cheap and sturdy; wears out when run flat.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented Nickel-Cadmium Battery

<ItemImage id="eln:capacity_oriented_nickel_cadmium_battery" />

Nominal voltage: 25.0V  
Nominal power: 250W  
Energy capacity: 322KJ  
Internal resistance: 175mΩ  
Chemistry: Nickel-cadmium  
Full at 26.5 V, empty at 21.3 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Voltage Oriented Nickel-Cadmium Battery

<ItemImage id="eln:voltage_oriented_nickel_cadmium_battery" />

Nominal voltage: 100V  
Nominal power: 500W  
Energy capacity: 161KJ  
Internal resistance: 1.40Ω  
Chemistry: Nickel-cadmium  
Full at 106.0 V, empty at 85.0 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Nickel-Cadmium Battery

<ItemImage id="eln:current_oriented_nickel_cadmium_battery" />

Nominal voltage: 50.0V  
Nominal power: 1.00kW  
Energy capacity: 80.4kJ  
Internal resistance: 175mΩ  
Chemistry: Nickel-cadmium  
Full at 53.0 V, empty at 42.5 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Nickel-Cadmium Battery

<ItemImage id="eln:life_oriented_nickel_cadmium_battery" />

Nominal voltage: 50.0V  
Nominal power: 500W  
Energy capacity: 161KJ  
Internal resistance: 350mΩ  
Chemistry: Nickel-cadmium  
Full at 53.0 V, empty at 42.5 V  
High current, flat voltage, works in the cold.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented Lithium-Ion Battery

<ItemImage id="eln:capacity_oriented_lithium_ion_battery" />

Nominal voltage: 25.0V  
Nominal power: 250W  
Energy capacity: 720KJ  
Internal resistance: 75.0mΩ  
Chemistry: Lithium-ion  
Full at 27.5 V, empty at 21.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Voltage Oriented Lithium-Ion Battery

<ItemImage id="eln:voltage_oriented_lithium_ion_battery" />

Nominal voltage: 100V  
Nominal power: 500W  
Energy capacity: 360KJ  
Internal resistance: 600mΩ  
Chemistry: Lithium-ion  
Full at 110.0 V, empty at 84.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented Lithium-Ion Battery

<ItemImage id="eln:current_oriented_lithium_ion_battery" />

Nominal voltage: 50.0V  
Nominal power: 1.00kW  
Energy capacity: 180KJ  
Internal resistance: 75.0mΩ  
Chemistry: Lithium-ion  
Full at 55.0 V, empty at 42.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented Lithium-Ion Battery

<ItemImage id="eln:life_oriented_lithium_ion_battery" />

Nominal voltage: 50.0V  
Nominal power: 500W  
Energy capacity: 360KJ  
Internal resistance: 150mΩ  
Chemistry: Lithium-ion  
Full at 55.0 V, empty at 42.0 V  
Stores the most; can run away above 80 °C.  
Do not charge below freezing.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Capacity Oriented LiFePO4 Battery

<ItemImage id="eln:capacity_oriented_lifepo4_battery" />

Nominal voltage: 25.0V  
Nominal power: 375W  
Energy capacity: 720KJ  
Internal resistance: 50.0mΩ  
Chemistry: Lithium iron phosphate  
Full at 26.3 V, empty at 22.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Voltage Oriented LiFePO4 Battery

<ItemImage id="eln:voltage_oriented_lifepo4_battery" />

Nominal voltage: 100V  
Nominal power: 750W  
Energy capacity: 360KJ  
Internal resistance: 400mΩ  
Chemistry: Lithium iron phosphate  
Full at 105.0 V, empty at 88.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Current Oriented LiFePO4 Battery

<ItemImage id="eln:current_oriented_lifepo4_battery" />

Nominal voltage: 50.0V  
Nominal power: 1.50kW  
Energy capacity: 180KJ  
Internal resistance: 50.0mΩ  
Chemistry: Lithium iron phosphate  
Full at 52.5 V, empty at 44.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  
Life: 100%  

More: [batteries](batteries.md).

## Life Oriented LiFePO4 Battery

<ItemImage id="eln:life_oriented_lifepo4_battery" />

Nominal voltage: 50.0V  
Nominal power: 750W  
Energy capacity: 360KJ  
Internal resistance: 100mΩ  
Chemistry: Lithium iron phosphate  
Full at 52.5 V, empty at 44.0 V  
Very long life and safe; very flat voltage.  
Actual charge: 50.0%  

More: [batteries](batteries.md).

## Small Solar Panel

<ItemImage id="eln:small_solar_panel" />

Produces power from solar radiation.  
- Max. voltage: 14.8V
- Max. power: 65.0W

Makes power from sunlight, less in the morning and evening, and none when covered. One panel gives up to 14.8 V: put panels in series to add their voltages (four for about 50 V), and strings side by side for more power.

## Small Rotating Solar Panel

<ItemImage id="eln:small_rotating_solar_panel" />

Produces power from solar radiation.  
- Max. voltage: 14.8V
- Max. power: 65.0W
Can be geared towards the sun.  

A solar panel that can turn to face the sun: set it by hand, or put a Solar Tracker in it to follow the sun by itself. Up to 14.8 V; put panels in series for more.

## 2x3 Solar Panel

<ItemImage id="eln:2x3_solar_panel" />

Produces power from solar radiation.  
- Max. voltage: 118V
- Max. power: 520W

## 2x3 Rotating Solar Panel

<ItemImage id="eln:2x3_rotating_solar_panel" />

Produces power from solar radiation.  
- Max. voltage: 118V
- Max. power: 520W
Can be geared towards the sun.  

## Monocrystalline Solar Panel

<ItemImage id="eln:monocrystalline_solar_panel" />

Produces power from solar radiation.  
- Max. voltage: 118V
- Max. power: 598W

More: [renewables](renewables.md).

## Wind Turbine

<ItemImage id="eln:wind_turbine" />

Generates energy from wind.  
Voltage: 59.0V  
Power: 160W  
Wind area:  
- Front: 7
- Up/Down: 2
- Left/Right: 2

Makes power from the wind: up to 160 W, but usually much less, and it varies a lot. Higher is better (the wind is strongest around Y 100), with nothing in front or behind it. It gives more in rain and storms. Its cable connects at the back; a DC-DC converter gives other voltages.

## Permanent-Magnet Wind Turbine

<ItemImage id="eln:permanent_magnet_wind_turbine" />

Generates energy from wind.  
Pitch-controlled rotor with a permanent-magnet generator.  
Rated at 10 m/s; feathers above 25 m/s.  
For 50.0V batteries; an MPPT charge controller gets the most out of it.  
Power: 1.00kW  
Wind area:  
- Front: 7
- Up/Down: 2
- Left/Right: 2

More: [renewables](renewables.md).

## Water Turbine

<ItemImage id="eln:water_turbine" />

Generates energy using water stream.  
Voltage: 50.0V  
Power: 30.0W  

## Small Passive Thermal Dissipator

<ItemImage id="eln:small_passive_thermal_dissipator" />

Used to cool down turbines.  
Max. temperature: 200°C  
Nominal usage:  
- Temperature: 30.0°C
- Cooling power: 250W

Cools what touches its cold side: put it against the cold side (blue) of a heat turbine. Passive ones need no power, but cool slowly.

## Small Active Thermal Dissipator

<ItemImage id="eln:small_active_thermal_dissipator" />

Used to cool down turbines.  
Max. temperature: 130°C  
Nominal usage:  
- Temperature: 30.0°C
- Cooling power: 200W
- Fan voltage: 50.0V
- Fan power consumption: 50.0W
- Fan cooling power: 800W

Cools what touches its cold side with a fan, much faster than a passive one: put it against the cold side (blue) of a heat turbine, and power its fan with 50 V.

## 200V Active Thermal Dissipator

<ItemImage id="eln:200v_active_thermal_dissipator" />

Used to cool down turbines.  
Max. temperature: 130°C  
Nominal usage:  
- Temperature: 30.0°C
- Cooling power: 200W
- Fan voltage: 200V
- Fan power consumption: 60.0W
- Fan cooling power: 1.20kW

Cools what touches its cold side with a fan, much faster than a passive one: put it against the cold side (blue) of a heat turbine, and power its fan with 200 V.

## 50V Fuel Generator

<ItemImage id="eln:50v_fuel_generator" />

Produces electricity using gasoline or diesel.  
- Nominal voltage: 50.0 V
- Nominal power: 1.20k W

Burns liquid fuel for power. It has no screen: fill it with buckets of fuel (it holds 2000 mB), and use it to turn it on and off.

## 200V Fuel Generator

<ItemImage id="eln:200v_fuel_generator" />

Produces electricity using gasoline or diesel.  
- Nominal voltage: 200 V
- Nominal power: 6.00k W

Burns liquid fuel for power. It has no screen: fill it with buckets of fuel, and use it to turn it on and off. Its large output is handy for spinning up turbines.

## Small Diesel Generator

<ItemImage id="eln:small_diesel_generator" />

Nominal voltage: 800V  
Rated power:  10.0kW  
Burns diesel, gasoline or gas, poured in with  
buckets or pipes, or coal and other solid fuel.  
Front: power. Left: start signal.  
Right: running signal.  

More: [renewables](renewables.md).

## Large Diesel Generator

<ItemImage id="eln:large_diesel_generator" />

Nominal voltage: 3.20kV  
Rated power:  60.0kW  
Burns diesel, gasoline or gas, poured in with  
buckets or pipes, or coal and other solid fuel.  
Front: power. Left: start signal.  
Right: running signal.  

More: [renewables](renewables.md).

## Medium Diesel Generator

<ItemImage id="eln:medium_diesel_generator" />

Nominal voltage: 800V  
Rated power:  25.0kW  
Burns diesel, gasoline or gas, poured in with  
buckets or pipes, or coal and other solid fuel.  
Front: power. Left: start signal.  
Right: running signal.  

More: [renewables](renewables.md).

## 200V Hybrid Inverter

<ItemImage id="eln:200v_hybrid_inverter" />

Nominal voltage: 200V  
Rated power:  8.00kW  
Maximum input voltage:  600V  
Solar panels, a battery, the grid and your  
loads in one: it keeps the battery charged,  
runs the loads through an outage, and can  
start a generator when the battery runs low.  
Front: loads. Back: grid. Left: panels. Right: battery.  

More: [renewables](renewables.md).

## 800V Hybrid Inverter

<ItemImage id="eln:800v_hybrid_inverter" />

Nominal voltage: 800V  
Rated power:  40.0kW  
Maximum input voltage:  600V  
Solar panels, a battery, the grid and your  
loads in one: it keeps the battery charged,  
runs the loads through an outage, and can  
start a generator when the battery runs low.  
Front: loads. Back: grid. Left: panels. Right: battery.  

More: [renewables](renewables.md).

## Central Solar Inverter

<ItemImage id="eln:central_solar_inverter" />

Nominal voltage: 3.20kV  
Rated power:  60.0kW  
Maximum input voltage:  600V  
Feeds a solar farm into the grid. Stops  
when the grid is down, and backs off when  
its voltage runs high.  
Front: grid. Left and right: panels.  

More: [renewables](renewables.md).

## 200V Wall Hybrid Inverter

<ItemImage id="eln:200v_wall_hybrid_inverter" />

Nominal voltage: 200V  
Rated power:  8.00kW  
Maximum input voltage:  600V  
Solar panels, a battery, the grid and your  
loads in one: it keeps the battery charged,  
runs the loads through an outage, and can  
start a generator when the battery runs low.  
Mount it with its back to a wall.  
Bottom front: battery. Top: grid.  
Upper left: panels. Upper right: loads.  

More: [renewables](renewables.md).

## 800V Wall Hybrid Inverter

<ItemImage id="eln:800v_wall_hybrid_inverter" />

Nominal voltage: 800V  
Rated power:  40.0kW  
Maximum input voltage:  600V  
Solar panels, a battery, the grid and your  
loads in one: it keeps the battery charged,  
runs the loads through an outage, and can  
start a generator when the battery runs low.  
Mount it with its back to a wall.  
Bottom front: battery. Top: grid.  
Upper left: panels. Upper right: loads.  

More: [renewables](renewables.md).

## String Combiner Box

<ItemImage id="eln:string_combiner_box" />

Three strings of solar panels in, one cable  
out, each string through its own breaker.  
Left, back and right: strings. Front: out.  
Each string:  8.00A  

More: [renewables](renewables.md).

## Recombiner Box

<ItemImage id="eln:recombiner_box" />

Four string combiner boxes in, one busway  
out, each through its own breaker.  
Left and back of its left block, back and  
right of its right block: in. Front of its  
left block: out.  
Each input:  24.0A  

More: [renewables](renewables.md).

## 50V Sub-Main Cabinet

<ItemImage id="eln:50v_sub_main_cabinet" />

A sub-main board: one feeder in through its  
incoming breaker, three ways out, each  
with its own breaker.  
Nominal voltage: 50.0V  
Ways from 20.0 to 160 A, the incomer from 80.0 to 480 A.  
Takes supply cables, heavy supply cables  
and busways; a heavy supply cable feeds a  
breaker box at its full output.  
Trips after the breaker boxes it feeds.  
Fed by a feeder conduit, it takes the line picked in its screen.  
Craft it alone to swap the one block board and the two block cabinet.  
Hangs on a wall, two blocks tall; its cables run along the wall.  
Top: feeder in. Left, right and below its lower block: ways out.  

## 200V Sub-Main Cabinet

<ItemImage id="eln:200v_sub_main_cabinet" />

A sub-main board: one feeder in through its  
incoming breaker, three ways out, each  
with its own breaker.  
Nominal voltage: 200V  
Ways from 10.0 to 80.0 A, the incomer from 40.0 to 240 A.  
Takes supply cables, heavy supply cables  
and busways; a heavy supply cable feeds a  
breaker box at its full output.  
Trips after the breaker boxes it feeds.  
Fed by a feeder conduit, it takes the line picked in its screen.  
Craft it alone to swap the one block board and the two block cabinet.  
Hangs on a wall, two blocks tall; its cables run along the wall.  
Top: feeder in. Left, right and below its lower block: ways out.  

## 800V Sub-Main Cabinet

<ItemImage id="eln:800v_sub_main_cabinet" />

A sub-main board: one feeder in through its  
incoming breaker, three ways out, each  
with its own breaker.  
Nominal voltage: 800V  
Ways from 6.00 to 50.0 A, the incomer from 25.0 to 150 A.  
Takes supply cables, heavy supply cables  
and busways; a heavy supply cable feeds a  
breaker box at its full output.  
Trips after the breaker boxes it feeds.  
Fed by a feeder conduit, it takes the line picked in its screen.  
Craft it alone to swap the one block board and the two block cabinet.  
Hangs on a wall, two blocks tall; its cables run along the wall.  
Top: feeder in. Left, right and below its lower block: ways out.  

## 800V Unit Substation

<ItemImage id="eln:800v_unit_substation" />

A unit substation: a high voltage breaker,  
a transformer and a main board in one,  
3.20k V to 800 V, up to 160 kW.  
Two blocks wide and two tall, on the floor.  
At its foot: 3.20k V in on the left, a busway out in front, a feeder conduit out on the right.  
Its tap changer holds the low side at 800 V.  

## 200V Unit Substation

<ItemImage id="eln:200v_unit_substation" />

A unit substation: a high voltage breaker,  
a transformer and a main board in one,  
800 V to 200 V, up to 64.0 kW.  
Two blocks wide and two tall, on the floor.  
At its foot: 800 V in on the left, a busway out in front, a feeder conduit out on the right.  
Its tap changer holds the low side at 200 V.  

## 50V Unit Substation

<ItemImage id="eln:50v_unit_substation" />

A unit substation: a high voltage breaker,  
a transformer and a main board in one,  
200 V to 50.0 V, up to 32.0 kW.  
Two blocks wide and two tall, on the floor.  
At its foot: 200 V in on the left, a busway out in front, a feeder conduit out on the right.  
Its tap changer holds the low side at 50.0 V.  

## 50V Main Distribution Board

<ItemImage id="eln:50v_main_distribution_board" />

A main board: a busway in through its main  
breaker, four breakers out on the four lines  
of a feeder conduit, a sub-main board each.  
Nominal voltage: 50.0V  
Lines from 20.0 to 160 A, the main breaker from 160 to 640 A.  
Hangs on a wall, two blocks tall; its cables run along the wall.  
Busway in on the left of its lower block, feeder conduit out on the right.  
Trips after the boards it feeds.  

## 200V Main Distribution Board

<ItemImage id="eln:200v_main_distribution_board" />

A main board: a busway in through its main  
breaker, four breakers out on the four lines  
of a feeder conduit, a sub-main board each.  
Nominal voltage: 200V  
Lines from 10.0 to 80.0 A, the main breaker from 80.0 to 320 A.  
Hangs on a wall, two blocks tall; its cables run along the wall.  
Busway in on the left of its lower block, feeder conduit out on the right.  
Trips after the boards it feeds.  

## 800V Main Distribution Board

<ItemImage id="eln:800v_main_distribution_board" />

A main board: a busway in through its main  
breaker, four breakers out on the four lines  
of a feeder conduit, a sub-main board each.  
Nominal voltage: 800V  
Lines from 6.00 to 50.0 A, the main breaker from 50.0 to 200 A.  
Hangs on a wall, two blocks tall; its cables run along the wall.  
Busway in on the left of its lower block, feeder conduit out on the right.  
Trips after the boards it feeds.  

## Overhead Lines

<ItemImage id="eln:overhead_lines" />

Lines strung between poles; see the grid page.  

## Large Rheostat

<ItemImage id="eln:large_rheostat" />

Set resistance with coal dust  
Control resistance with signal  
Dissapates ~4kW of heat passively  

A rheostat for big loads: its cooling fins get rid of about 4 kW, more with dissipators on its heat side. Coal dust sets its resistance, ten times higher for every 12 dust: about 10 Ω with 12, 100 Ω with 24, 1 kΩ with 36 and 10 kΩ with 48. Use it to dump the power of a generator that has nowhere to send it. It glows redder as it heats: disconnect it if it glows dark red. Heat turbines on its heat side can get some of the power back.

## Grid DC-DC Converter

<ItemImage id="eln:grid_dc_dc_converter" />

Joins 51.2 kV transmission lines to 12.8 kV distribution lines, like a distribution substation without breakers.  

## Utility Pole

<ItemImage id="eln:utility_pole" />

A T1 distribution pole: 12.8 kV lines, 20 A. Link poles with high voltage cable.  

More: [grid](grid.md).

## Utility Pole w/DC-DC Converter

<ItemImage id="eln:utility_pole_w_dc_dc_converter" />

A T1 pole with a transformer: takes 12.8 kV lines down to 3.2 kV for a cable at its foot.  

## Transmission Tower

<ItemImage id="eln:transmission_tower" />

A T2 transmission tower: 51.2 kV lines, 40 A, up to 96 blocks apart.  

More: [grid](grid.md).

## Direct Utility Pole

<ItemImage id="eln:direct_utility_pole" />

A T1 pole that joins its line directly to a cable at its foot, at the line voltage.  

## Recloser Pole

<ItemImage id="eln:recloser_pole" />

A utility pole for 12.8 kV lines, rated 20.0 A.  
Link its supply first: later lines are its load.  
Trips on a fault and closes again up to  
three times, then locks out. Use it with an  
empty hand to open it, or to reset it.  

More: [grid](grid.md).

## Fuse Cutout Pole

<ItemImage id="eln:fuse_cutout_pole" />

A utility pole for 12.8 kV lines, rated 20.0 A.  
Link its supply first: later lines are its load.  
Its fuse blows on a fault and hangs open.  
Use a hook stick on it, with a cutout fuse  
in your inventory, to put a new one in.  

More: [grid](grid.md).

## Fault Indicator Pole

<ItemImage id="eln:fault_indicator_pole" />

A utility pole for 12.8 kV lines, rated 20.0 A.  
Link its supply first: later lines are its load.  
Never opens. Its red lamp flashes once a fault  
current has passed it: the fault is beyond the  
last one flashing. It resets when the line has  
been back on for 30 s, or used with an empty hand.  

More: [grid](grid.md).

## Distribution Substation

<ItemImage id="eln:distribution_substation" />

51.2 kV to 12.8 kV, up to 2.00 MW.  
Left: transmission lines (high voltage cable).  
Right: distribution lines (high voltage cable).  
Each side has a protected circuit breaker.  

More: [grid](grid.md).

## Step-Up Substation

<ItemImage id="eln:step_up_substation" />

51.2 kV to 3.20 kV, up to 400m MW.  
Left: transmission lines (high voltage cable).  
Front, at the ground: 3.2 kV supply cables.  
Each side has a protected circuit breaker.  

More: [grid](grid.md).

## Grid Switch

<ItemImage id="eln:grid_switch" />

Opens and closes an overhead line.  

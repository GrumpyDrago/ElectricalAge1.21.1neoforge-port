---
navigation:
  title: Signals and sensors
  parent: items.md
  position: 21
item_ids:
  - eln:computer_probe
  - eln:on_off_regulator_1_percent
  - eln:on_off_regulator_10_percent
  - eln:analogic_regulator
  - eln:signal_cable
  - eln:signal_bus_cable
  - eln:wireless_signal_receiver
  - eln:wireless_signal_transmitter
  - eln:wireless_signal_repeater
  - eln:data_logger
  - eln:modern_data_logger
  - eln:industrial_data_logger
  - eln:signal_trimmer
  - eln:signal_switch
  - eln:signal_button
  - eln:wireless_button
  - eln:wireless_switch
  - eln:signal_diode
  - eln:electrical_probe
  - eln:voltage_probe
  - eln:thermal_probe
  - eln:temperature_probe
  - eln:analog_vumeter
  - eln:led_vumeter
  - eln:multicolor_led_vumeter
  - eln:nuclear_alarm
  - eln:standard_alarm
  - eln:electrical_daylight_sensor
  - eln:electrical_light_sensor
  - eln:electrical_weather_sensor
  - eln:humidity_sensor
  - eln:thermometer_sensor
  - eln:electrical_anemometer_sensor
  - eln:electrical_entity_sensor
  - eln:electrical_fire_detector
  - eln:electrical_fire_buzzer
  - eln:scanner
  - eln:redstone_to_voltage_converter
  - eln:voltage_to_redstone_converter
  - eln:electrical_timer
  - eln:signal_processor
  - eln:mqtt_signal_controller
  - eln:analog_watch
  - eln:digital_watch
  - eln:digital_display
  - eln:not_chip
  - eln:and_chip
  - eln:nand_chip
  - eln:or_chip
  - eln:nor_chip
  - eln:xor_chip
  - eln:xnor_chip
  - eln:pal_chip
  - eln:schmitt_trigger_chip
  - eln:d_flip_flop_chip
  - eln:oscillator_chip
  - eln:jk_flip_flop_chip
  - eln:opamp
  - eln:pid_regulator
  - eln:voltage_controlled_sawtooth_oscillator
  - eln:voltage_controlled_sine_oscillator
  - eln:amplifier
  - eln:voltage_controlled_amplifier
  - eln:nixie_tube
---

# Signals and sensors

Signal cables, sensors, logic and control.

## Eln Computer Probe

<ItemImage id="eln:computer_probe" />

Lets a computer read and write signals.  

Lets a computer (CC: Tweaked) read and write signals, on each of its sides, and wireless channels. Find it with `peripheral.find("ElnProbe")`. Sides are named `XN` (west), `XP` (east), `YN` (down), `YP` (up), `ZN` (north) and `ZP` (south); values are 0 to 1.

- `signalSetDir(side, "in" or "out")`, `signalGetDir(side)`
- `signalGetIn(side)`, `signalSetOut(side, value)`, `signalGetOut(side)`
- `wirelessGet(channel, "bigger" or "smaller")`, `wirelessSet(channel, value)`, `wirelessRemove(channel)`, `wirelessRemoveAll()`

```lua
local probe = peripheral.find("ElnProbe")
probe.signalSetDir("ZN", "in")
probe.signalSetDir("ZP", "out")
-- half the north signal, out of the south side
local half = probe.signalGetIn("ZN") / 2
probe.signalSetOut("ZP", half)
```

See the computers page for reading and switching the other parts of the mod.

## On/off regulator 1%

<ItemImage id="eln:on_off_regulator_1_percent" />

Switches its output on and off to keep its input near a set point, within 1 %.  

Goes in a Stone Heat Furnace: it holds the temperature you set like a thermostat, burning fully or not at all.

## On/off regulator 10%

<ItemImage id="eln:on_off_regulator_10_percent" />

Switches its output on and off to keep its input near a set point, within 10 %.  

Goes in a Stone Heat Furnace: it holds the temperature you set like a thermostat, burning fully or not at all.

## Analogic Regulator

<ItemImage id="eln:analogic_regulator" />

A regulator with a smooth output.  

Goes in a Stone Heat Furnace: it holds the temperature you set on its temperature gauge by working the control gauge itself, smoothly.

## Signal Cable

<ItemImage id="eln:signal_cable" />

Sneak and scroll to pick its colour.  
Cable is adapted to conduct  
electrical signals.  
A signal is electrical information  
which must be between 0V and 5.00V  
Not adapted to transport power.  

Carries a signal: 0 to 5 V, read as 0 to 100 %. Switches and buttons give 0 or 100 %; probes and sensors anything in between. Signal cables do not join power cables, so they are safe next to them, and have no resistance, so length does not matter. Sources on one signal network average out: two switches, one on, give 50 %. If a part does not join a signal cable next to it, turn it with a wrench.

## Signal Bus Cable

<ItemImage id="eln:signal_bus_cable" />

Sneak and scroll to pick its colour.  
Cable is adapted to conduct  
electrical signals.  
A signal is electrical information  
which must be between 0V and 5.00V  
Not adapted to transport power.  

## Wireless Signal Receiver

<ItemImage id="eln:wireless_signal_receiver" />

Receive signal voltage on selected wireless signal channel  

Receives the signal of a wireless channel, set in its screen; its light shows whether it hears one. With several transmitters on the channel it takes the **biggest** (as OR) or the **smallest** (as AND), or **toggles** on each pulse, so several wireless buttons can switch one relay.

## Wireless Signal Transmitter

<ItemImage id="eln:wireless_signal_transmitter" />

Sends signal voltage on selected wireless signal channel  

Sends the signal on its cable over a wireless channel, set in its screen. A repeater carries it further. Lightning nearby can disturb it for a moment.

## Wireless Signal Repeater

<ItemImage id="eln:wireless_signal_repeater" />

Repeats all wireless signals in range  

Repeats the wireless signals around it, to carry them further.

## Data Logger

<ItemImage id="eln:data_logger" />

Measures the voltage of an  
electrical signal and plots  
the data in real time.  
It can store up to 256 points.  

Plots the signal on its input over time. Its screen pauses, runs and resets it, and its configuration sets the unit, the sampling period and the range shown (copy them from a probe with the Config Copy Tool), and can print the plot on paper.

## Modern Data Logger

<ItemImage id="eln:modern_data_logger" />

Measures the voltage of an  
electrical signal and plots  
the data in real time.  
It can store up to 256 points.  

Plots the signal on its input over time. Its screen pauses, runs and resets it, and its configuration sets the unit, the sampling period and the range shown (copy them from a probe with the Config Copy Tool), and can print the plot on paper.

## Industrial Data Logger

<ItemImage id="eln:industrial_data_logger" />

Measures the voltage of an  
electrical signal and plots  
the data in real time.  
It can store up to 256 points.  

Plots the signal on its input over time. Its screen pauses, runs and resets it, and its configuration sets the unit, the sampling period and the range shown (copy them from a probe with the Config Copy Tool), and can print the plot on paper.

## Signal Trimmer

<ItemImage id="eln:signal_trimmer" />

Provides configurable signal  
voltage.  

## Signal Switch

<ItemImage id="eln:signal_switch" />

Acts like a  
toggle switch.  

## Signal Button

<ItemImage id="eln:signal_button" />

Acts like a  
push button.  

Gives a short pulse when used. Held down, it gives a string of pulses, not one long one. Unlike the switch, it does not stay on.

## Wireless Button

<ItemImage id="eln:wireless_button" />

Acts like a  
push button.  

## Wireless Switch

<ItemImage id="eln:wireless_switch" />

Acts like a  
toggle switch.  

## Signal Diode

<ItemImage id="eln:signal_diode" />

Electrical current can only  
flow through the diode  
from anode to cathode  

## Electrical Probe

<ItemImage id="eln:electrical_probe" />

Measures electrical values on cables.  
Can measure Voltage/Power/Current  
Has a signal output.  

Measures the voltage, current or power on its cable and gives it as a signal: set the value for 100 % and the value for 0 %, and the signal follows in between. Setting the 100 % value lower than the 0 % one gives a signal that falls as the value rises: just what a furnace or turbine needs to hold a voltage. See the example builds.

## Voltage Probe

<ItemImage id="eln:voltage_probe" />

Measures voltage on cables.  
Has a signal output.  

## Thermal Probe

<ItemImage id="eln:thermal_probe" />

Measures thermal values on cables.  
Can measure:  
- Temperature/Power conducted
Has a signal output.  

## Temperature Probe

<ItemImage id="eln:temperature_probe" />

Measures temperature of cables.  
Has a signal output.  

## Analog Gauge

<ItemImage id="eln:analog_vumeter" />

Displays the value of a signal.  

## LED vuMeter

<ItemImage id="eln:led_vumeter" />

Displays the value of a signal.  

## Multicolor LED vuMeter

<ItemImage id="eln:multicolor_led_vumeter" />

Displays a color based on the value of a signal  

## Nuclear Alarm

<ItemImage id="eln:nuclear_alarm" />

Emits an acoustic alarm if  
the input signal is high  

Sounds an air raid siren while its signal is above 50 %.

## Standard Alarm

<ItemImage id="eln:standard_alarm" />

Emits an acoustic alarm if  
the input signal is high  

Sounds a rising tone while its signal is above 50 %.

## Electrical Daylight Sensor

<ItemImage id="eln:electrical_daylight_sensor" />

Provides an electrical voltage  
which is proportional to  
the intensity of daylight.  
0V at night, 5.00V at noon.  

Gives the strength of sunlight as a signal: 100 % at noon, 0 % at night. Lamps and torches do not count.

## Electrical Light Sensor

<ItemImage id="eln:electrical_light_sensor" />

Provides an electrical voltage  
in the presence of light.  

Gives the light level on it as a signal, from lamps, torches or the sun.

## Electrical Weather Sensor

<ItemImage id="eln:electrical_weather_sensor" />

Provides an electrical signal  
depending the actual weather.  
Clear: 0V  
Rain: 2.50V  
Storm: 5.00V  

## Humidity Sensor

<ItemImage id="eln:humidity_sensor" />

Provides an electrical signal  
for biome relative humidity.  
Humidity follows day/night  
and rises during rain or snow.  
0%% RH: 0V  
100%% RH: 5.00V  

## Thermometer Sensor

<ItemImage id="eln:thermometer_sensor" />

Provides an electrical signal  
for biome temperature.  
Set min/max values in GUI  
to map temperature to output.  
Default range: -40C to 50C  
0%% output: 0V  
100%% output: 5.00V  

## Electrical Anemometer Sensor

<ItemImage id="eln:electrical_anemometer_sensor" />

Provides an electrical signal  
dependant on wind speed.  
Maximum wind speed is 25.0m/s  

## Electrical Entity Sensor

<ItemImage id="eln:electrical_entity_sensor" />

Output voltage increases  
if entities are moving around.  
Range: 10 blocks  

## Electrical Fire Detector

<ItemImage id="eln:electrical_fire_detector" />

Output voltage increases  
if a fire has been detected.  
Range: 15 blocks  

## Electrical Fire Buzzer

<ItemImage id="eln:electrical_fire_buzzer" />

Battery powered buzzer  
activated in presence of fire.  
Range: 15 blocks  

Buzzes when it sees fire nearby. It runs on a charged portable battery, in its screen.

## Scanner

<ItemImage id="eln:scanner" />

Scans blocks to produce signals.  
- For tanks, outputs fill percentage.  
- For inventories, outputs either total fill or fraction of slots with any items.  
Right-click to change mode.  
Otherwise behaves as a vanilla comparator.  

## Redstone-to-Voltage Converter

<ItemImage id="eln:redstone_to_voltage_converter" />

Converts Redstone signal  
to an electrical voltage.  

## Voltage-to-Redstone Converter

<ItemImage id="eln:voltage_to_redstone_converter" />

Converts electrical voltage  
into a Redstone signal.  

## Electrical Timer

<ItemImage id="eln:electrical_timer" />

Upon application of a high signal,  
the timer maintains the output high for  
a configurable interval. Can be re-triggered.  

## Signal Processor

<ItemImage id="eln:signal_processor" />

Calculates an output signal from  
3 inputs (A, B, C) using an equation.  

Works out a formula of its inputs **A**, **B** and **C** (marked by coloured spots) and gives the result on its black side. Inputs read as 0 to 1 (a 50 % signal is 0.5), and the output is held between 0 and 1, but inside the formula numbers can be anything. It needs redstone in its screen for the formula, more for a longer one.

- Arithmetic `+ - * /` and `mod(a, b)`, comparisons `<` and `>` (1 or 0), and logic `& | ^ = !`, which read anything above 0.5 as true.
- `if(a, b, c)`: b if a is above 0.5, else c. `min`, `max`, `abs`, `pow`, `sqrt`, `sin`, `cos`, `clamp`, `scale(x, in0, in1, out0, out1)`, and more.
- With memory: `ramp(period)`, `rs(reset, set)`, `integrate(value, reset)`, `derivate(value)`, `rc(tau, value)` (smoothed, with a time constant of tau seconds), and `pid(target, actual, p, i, d)`.
- `batteryCharge(v)`: the charge of a battery from its voltage, as a fraction of its nominal voltage.

Multiplying signals is the easy way to combine limits: `A*B*C` is a throttle allowed by voltage, by current and by an on/off switch. See the gas turbine example.

## MQTT Signal Controller

<ItemImage id="eln:mqtt_signal_controller" />

Exchanges signals with an MQTT server.  

## Analog Watch

<ItemImage id="eln:analog_watch" />

Tells the time.  
Requires batteries for operation.  

## Digital Watch

<ItemImage id="eln:digital_watch" />

Tells the time.  
Requires batteries for operation.  

Tells the time of day. It runs on a portable battery.

## Digital Display

<ItemImage id="eln:digital_display" />

Displays signal value.  

Shows the value of a signal as a number, more precisely than a data logger: set the number shown at 0 % and at 100 % (0 to 1000 by default), up to 9999. Its input is at the bottom. A signal of at least 50 % on its sides blanks it, for flashing; displays side by side share it. The top input lights its dots and colons: the signal × 256 is a number whose bits, from the right, light the five dots right to left and then the three colons. Copy the range from a probe with the Config Copy Tool.

## NOT Chip

<ItemImage id="eln:not_chip" />

Inverts the input signal.  
Outputs a voltage representing the  
opposite logic-level to its input.  

Its output is the opposite of its input. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## AND Chip

<ItemImage id="eln:and_chip" />

Implements logical conjunction.  
A 1 (high) output results only if all of  
the three inputs to the AND gate are 1 (high).  

Its output is 1 only if all its inputs are 1. An input with nothing connected reads as 1, so the gate works the same with two inputs or three. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## NAND Chip

<ItemImage id="eln:nand_chip" />

Its output is complement (inverted)  
to that of the AND gate.  

Its output is 0 only if all its inputs are 1, the opposite of AND. Any logic can be built from NAND gates alone. An input with nothing connected reads as 1, so the gate works the same with two inputs or three. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## OR Chip

<ItemImage id="eln:or_chip" />

Implements logical disjunction.  
A 1 (high) output results if at least  
one input to the gate is 1 (high).  

Its output is 1 if any input is 1. An input with nothing connected reads as 0, so the gate works the same with two inputs or three. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## NOR Chip

<ItemImage id="eln:nor_chip" />

Its output is complement (inverted)  
to that of the OR gate.  

Its output is 1 only if all its inputs are 0, the opposite of OR. An input with nothing connected reads as 0, so the gate works the same with two inputs or three. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## XOR Chip

<ItemImage id="eln:xor_chip" />

Implements an exclusive or.  
An output of 1 (high) results if one or  
all three inputs to the gate are 1 (high).  

Its output is 1 if an odd number of inputs are 1. An input with nothing connected reads as 0, so the gate works the same with two inputs or three. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## XNOR Chip

<ItemImage id="eln:xnor_chip" />

Its output is complement (inverted)  
to that of the XOR gate.  

Its output is 1 if an even number of inputs are 1. An input with nothing connected reads as 0, so the gate works the same with two inputs or three. Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is undefined and flickers at random.

## PAL Chip

<ItemImage id="eln:pal_chip" />

A Programmable Array Logic (PAL) is a programmable  
logic device semiconductors used to  implement any logic  
function in only one digital circuit. The function is  
stateless, which means that no intermediate state is saved.  

A programmable logic chip: its three inputs pick a square of a map, and the value you put in that square is the output. Any logic function of three inputs in one chip.

## Schmitt Trigger Chip

<ItemImage id="eln:schmitt_trigger_chip" />

If the input voltage is lower than 10V, the  
output is 0 (low), if the input is bigger or  
equal to 30V, the output will be 1 (high). For  
all voltages in between, the output does not change.  

Cleans up a noisy or slow signal: its output goes to 1 when the input reaches 60 %, and back to 0 only when it falls to 20 %; in between it stays as it was. Put one before a logic gate fed by an analog signal, so the gate does not flicker.

## D Flip Flop Chip

<ItemImage id="eln:d_flip_flop_chip" />

The D flip-flop captures the value  
of the D-input at a rising edge  
portion of the clock cycle.  

A one-bit memory: on each rising edge of its clock input, it stores its D input and gives it on its output until the next edge.

## Oscillator Chip

<ItemImage id="eln:oscillator_chip" />

Outputs a rectangular signal which's frequency  
depends to the input voltage. The higher the  
input voltage - the higher the frequency.  

Gives a square wave: the higher its input, the higher the frequency.

## JK Flip Flop Chip

<ItemImage id="eln:jk_flip_flop_chip" />

If the input J is 1 (high) and K is 0 (low)  
during a clock pulse, the output becomes 1 (high).  
If J is 0 (low) and K is 1 (high) during the pulse,  
the output becomes 0 (low). If both inputs are 0 (low)  
during the clock pulse, the state is maintained. If both  
inputs are 1 (high) the input is toggled if a rising edge  
was detected at the clock input.  

A one-bit memory with a clock: on a rising clock edge, J sets it to 1, K resets it to 0, both toggle it, and neither keeps it. Unconnected, J and K read as 1, so it toggles on each clock.

## OpAmp

<ItemImage id="eln:opamp" />

Operational Amplifier - DC coupled  
high-gain voltage amplifier with  
differential input. Can be used to  
compare voltages or as configurable amplifier.  

Compares its two inputs: the output is 100 % if the + input is higher than the - input, and 0 % if lower.

## PID Regulator

<ItemImage id="eln:pid_regulator" />

Proportional–integral–derivative controller. A PID  
controller continuously calculates an error value as  
the difference between a desired setpoint and a measured  
process variable and applies a correction based on  
proportional, integral, and derivative terms.  

Drives its output so the measured value matches the set point. Kp, Ki and Kd are set in its screen; if you are new to PID, start with Kp alone and leave Ki and Kd at 0.

## Voltage controlled sawtooth oscillator

<ItemImage id="eln:voltage_controlled_sawtooth_oscillator" />

A voltage-controlled oscillator or VCO is  
an electronic oscillator whose oscillation  
frequency is controlled by a voltage input.  

Gives a sawtooth wave whose frequency its input sets.

## Voltage controlled sine oscillator

<ItemImage id="eln:voltage_controlled_sine_oscillator" />

A voltage-controlled oscillator or VCO is  
an electronic oscillator whose oscillation  
frequency is controlled by a voltage input.  

Gives a sine wave whose frequency its input sets.

## Amplifier

<ItemImage id="eln:amplifier" />

An amplifier increases the voltage  
of an input signal by a configurable  
gain and outputs that voltage.  

Multiplies a signal by a gain set in its screen. The output cannot go above 100 %, however big the gain.

## Voltage controlled amplifier

<ItemImage id="eln:voltage_controlled_amplifier" />

A voltage-controlled amplifier (VCA)  
is an electronic amplifier that varies  
its gain depending on the control voltage.  

Multiplies a signal by its control input: at 0 % it gives nothing, at 100 % the signal unchanged, and in between that share of it. Unconnected, the control passes the signal unchanged.

## Oscilloscope

<ItemImage id="eln:oscilloscope" />

Plots two voltages over time on its screen.  
Probe power or signal cables; for a current,  
probe the output of a current sensor.  
Front: channel 1 (yellow). Back: channel 2 (blue).  
Samples at the rate of the simulation.  

More: [instruments](instruments.md).

## Panel Voltmeter

<ItemImage id="eln:panel_voltmeter" />

Measures the voltage of the cable  
at its front, from ground.  
Use it with an empty hand to change its range.  

More: [instruments](instruments.md).

## Panel Ammeter

<ItemImage id="eln:panel_ammeter" />

Measures the current through it:  
front in, back out.  
Use it with an empty hand to change its range.  

More: [instruments](instruments.md).

## Battery Shunt Monitor

<ItemImage id="eln:battery_shunt_monitor" />

Goes in a battery bank's + or - line:  
the batteries at its front, everything else  
at its back. It shows the bank's charge,  
current, time left and energy today.  
Left: state of charge signal.  
Use it with an empty hand for a reading.  

More: [batteries](batteries.md).

## SCADA Monitor

<ItemImage id="eln:scada_monitor" />

A control room screen: readings, alarms and  
breaker switches of the devices linked to it  
with a SCADA linker, or reported by SCADA  
transmitters on its channel.  

More: [scada](scada.md).

## SCADA Transmitter

<ItemImage id="eln:scada_transmitter" />

Reports the devices within 2 blocks to  
SCADA monitors on its channel, wirelessly.  

More: [scada](scada.md).

## Nixie Tube

<ItemImage id="eln:nixie_tube" />

Displays a single glowing digit.  

Shows a digit from 0 to 9, set by the signal on its back.

"""Longer descriptions for the item pages of the guidebook, adapted from the old Electrical Age wiki
(wiki.electrical-age.net) and checked against this version: signals here are 0 to 5 V, so signal levels are given
in percent, and shaft speeds are a quarter of the wiki's.

Keys are item names as the game shows them; values are Markdown, put under the item's tooltip by guide_pages.py.
"""

# Signal levels of the logic chips: at most 20 % is low, at least 60 % is high, in between is undefined.
_LEVELS = ('Signals at or below 20 % read as 0 (low), at or above 60 % as 1 (high); in between, the input is '
           'undefined and flickers at random.')
_PULL_UP = 'An input with nothing connected reads as 1, so the gate works the same with two inputs or three.'
_PULL_DOWN = 'An input with nothing connected reads as 0, so the gate works the same with two inputs or three.'

_MACHINE_POWER = ('Keep its voltage bar in the green: too low and it is slow, much too high and it burns. '
                  'Machine Boosters make it faster but draw more power; with several boosted machines on one cable, '
                  'check the cable can carry them all.')

_RELAY = ('Opens or closes its line by signal: it switches on when the signal rises above 70 %, and off again only '
          'when it falls below 30 %, so a noisy signal does not make it chatter. In its screen you can choose '
          'whether it is closed or open without a signal. It has the same voltage and current limits as its '
          'cable.')

_SWITCH = 'Breaks the circuit: use it to turn it on and off. It has the same limits as the cable it is made from.'

_CABLE = ('Place it on any side of a solid block, even upside down on a ceiling; cables on faces that meet join by '
          'themselves, unless a solid block is in the way. Painted cables only join cables of their colour, and a '
          'Hub joins exactly the ones you choose. Players walk through cables.\n\n'
          'Every cable has a resistance, so it loses power as heat: the loss grows with the square of the current, '
          'which is why high voltages carry power further. Two cables side by side between the same points share '
          'the current and lose less. Above its voltage or current limit a cable burns: an Electrical Breaker '
          'prevents that.')

_BULB = ('Goes in a lamp socket. Incandescent bulbs are cheap but short lived, carbon ones even more so; economic '
         'bulbs and LEDs use less power and last much longer. The voltage on the name is the voltage it wants: '
         'more burns it out quickly, less makes it dim.')

_SOCKET = ('A lamp socket: put a bulb in it, and power it with a cable or, set in its screen, wirelessly from a '
           'Lamp Supply. Each kind of socket throws its light a different distance; facing a block closer than that, '
           'some of the light comes back on the socket itself.')

_DRILL = ('A drill head for the Auto Miner. Faster drills dig quicker but use more power; the Auto Miner shows what '
          'it is doing on its screen.')

_HEATING = ('A heating element for the Electrical Furnace. Its voltage must match the furnace\'s supply; small '
            'elements give less heat, tungsten ones stand higher temperatures.')

_BATTERY_LIFE = ('Like real batteries, it wears with use, faster when charged or discharged too hard or pushed above '
                 'its voltage. See the batteries page.')

_LOGGER = ('Plots the signal on its input over time. Its screen pauses, runs and resets it, and its configuration '
           'sets the unit, the sampling period and the range shown (copy them from a probe with the Config Copy '
           'Tool), and can print the plot on paper.')

WIKI = {
    # Power
    'Hub': ('Routes cables: in its screen, click the paths between its sides on or off, to cross cables, or make a '
            'T or Y. Each of its four sides has its own cable slot, and a side connects only with a cable in it. '
            'That cable sets the side\'s limits, whatever cable meets it, so mind the voltages: a low voltage cable '
            'in a side on a high voltage line burns.'),
    'Low Voltage Cable': _CABLE,
    'Medium Voltage Cable': _CABLE,
    'High Voltage Cable': _CABLE,
    'Very High Voltage Cable': _CABLE,
    'Copper Thermal Cable': ('Carries heat, as a cable carries power: between heat furnaces, turbines and '
                             'dissipators. It stands up to 980 °C, hotter than the furnaces themselves.'),
    'Low Voltage Relay': _RELAY,
    'Medium Voltage Relay': _RELAY,
    'High Voltage Relay': _RELAY,
    'Very High Voltage Relay': _RELAY,
    'Signal Relay': _RELAY,
    'Low Voltage Switch': _SWITCH,
    'Medium Voltage Switch': _SWITCH,
    'High Voltage Switch': _SWITCH,
    'Very High Voltage Switch': _SWITCH,
    'Electrical Breaker': ('Opens the line before a cable burns: when the current is more than its cable carries, '
                           'or the voltage leaves the range you set. Its button opens and closes it by hand; '
                           'closing it while the line is outside its limits trips it again.\n\n'
                           'The cable in its slot is what it measures by, not what it connects to: put in the '
                           'cable of the line it protects. A high voltage cable in a breaker on a heavy low '
                           'voltage line trips it (and can burn) even though the line itself is fine.'),
    'Power Capacitor': ('Stores a little energy in an electric field, and gives it back as fast as it is taken: it '
                        'smooths the voltage of a line and bridges short gaps, as when one generator takes over from '
                        'another. Redstone sets its capacitance, and dielectrics its voltage: each dielectric raises '
                        'its voltage but lowers its capacitance, so use no more than the line needs. It stores '
                        'C × V² ÷ 2 joules.\n\n'
                        'Connect it between the line and ground: it charges while the line is high and discharges '
                        'when it sags. In series, capacitors add their voltages; side by side, their capacitance.'),
    'Power Inductor': ('Keeps a current flowing: it stores energy in a magnetic field while current flows, and '
                       'gives it back when the current drops. Bare copper cables set its inductance, up to 19 '
                       'cables for 100 H, and the core how much it wastes. It stores L × I² ÷ 2 joules, so it '
                       'stores the most at a high current and low voltage. With nowhere for its current to go, its '
                       'energy is lost.'),
    'Power Resistor': ('Limits the current: by Ohm\'s law, current = voltage ÷ resistance, so 50 V across 50 Ω '
                       'gives 1 A. Coal dust sets its resistance. The power it takes becomes heat, and too much '
                       'burns it.'),
    'Rheostat': ('A resistor whose resistance a signal sets: at 100 % it is the resistance set with coal dust; at '
                 'less, it resists less.'),
    'Large Rheostat': ('A rheostat for big loads: its cooling fins get rid of about 4 kW, more with dissipators on '
                       'its heat side. Coal dust sets its resistance, ten times higher for every 12 dust: about '
                       '10 Ω with 12, 100 Ω with 24, 1 kΩ with 36 and 10 kΩ with 48. Use it to dump the power of a '
                       'generator that has nowhere to send it. It glows redder as it heats: disconnect it if it '
                       'glows dark red. Heat turbines on its heat side can get some of the power back.'),
    'Weak 50V Battery Charger': ('Charges portable batteries and capacitors, flashlights, the portable drill and '
                                 'axe, the X-Ray scanner and E-Coal armor. Machine Boosters make it charge faster.'),
    '50V Battery Charger': ('Charges portable batteries and capacitors, flashlights, the portable drill and axe, '
                            'the X-Ray scanner and E-Coal armor. Machine Boosters make it charge faster.'),
    '200V Battery Charger': ('Charges portable batteries and capacitors, flashlights, the portable drill and axe, '
                             'the X-Ray scanner and E-Coal armor. Machine Boosters make it charge faster.'),
    'DC-DC Converter': ('Changes one voltage into another. Put cables in its two windings and a ferromagnetic core '
                        'in the middle: output voltage = input voltage × output cables ÷ input cables. One Low '
                        'Voltage Cable on a 50 V side and four Medium Voltage Cables on the other give 200 V. Either '
                        'side can be the input. Do not change the cables while it is powered.'),
    '50V Turbine': ('Makes power from the difference in temperature between its hot side (red) and its cold side '
                    '(blue): a Stone Heat Furnace on the hot side, dissipators on the cold side. The bigger the '
                    'difference, the more power, and the higher its pitch. It passes heat through as the load asks '
                    'for power. The hotter the hot side compared with the cold side, the larger the share of the '
                    'heat it turns into power. Turbines in a line, front to back, share their power. Spin it up too hard and it fails. See the 50 V starter build.'),
    '200V Turbine': ('Makes power from the difference in temperature between its hot side (red) and its cold side '
                     '(blue), as the 50V Turbine, at 200 V. See the 200 V build.'),
    'Generator': ('Turns the rotation of a shaft into power, and back: fed power, it spins the shaft up, which is '
                  'how gas turbines are started. That way round it is less efficient, so do not let power flow '
                  'back into it unless you mean to. Its voltage follows the shaft speed: 3.2 kV at 200 rad/s. Its '
                  'lights show red while it draws power, green while it gives power. See the turbine examples.'),
    'Steam Turbine': ('Turns steam into rotation; put a Generator on its shaft for power. It starts on steam '
                      'alone, slowly; for a quicker start, spin it up with the generator. See the steam turbine '
                      'example.'),
    'Gas Turbine': ('Turns fuel into rotation; put a Generator on its shaft for power. It burns light fuels '
                    '(gasoline, diesel, ethanol and the like) and burnable gases. It cannot start itself: spin it '
                    'past about 160 rad/s with its generator first, then throttle it by signal, or it speeds up '
                    'until the shaft breaks. See the gas turbine example.'),
    'Flywheel': 'Stores energy in its spin, so the shaft speed changes more slowly: steadier, but slower to start.',
    'Tachometer': ('Gives a shaft\'s speed as a signal. Set the speed for 100 % and the speed for 0 %; in between, '
                   'the signal follows the speed, and beyond them it stays at the end. Set the 100 % speed below '
                   'the 0 % one for a signal that falls as the shaft speeds up: 100 % at 100 rad/s and 0 % at '
                   '150 rad/s gives 50 % at 125 rad/s.'),
    'Small Solar Panel': ('Makes power from sunlight, less in the morning and evening, and none when covered. One '
                          'panel gives up to 14.8 V: put panels in series to add their voltages (four for about '
                          '50 V), and strings side by side for more power.'),
    'Small Rotating Solar Panel': ('A solar panel that can turn to face the sun: set it by hand, or put a Solar '
                                   'Tracker in it to follow the sun by itself. Up to 14.8 V; put panels in series '
                                   'for more.'),
    'Solar Tracker': ('Goes in a rotating solar panel so it follows the sun all day by itself, which gives much '
                      'more power than a fixed panel.'),
    'Wind Turbine': ('Makes power from the wind: up to 160 W, but usually much less, and it varies a lot. Higher is '
                     'better (the wind is strongest around Y 100), with nothing in front or behind it. It gives '
                     'more in rain and storms. Its cable connects at the back; a DC-DC converter gives other '
                     'voltages.'),
    'Small Passive Thermal Dissipator': ('Cools what touches its cold side: put it against the cold side (blue) of '
                                         'a heat turbine. Passive ones need no power, but cool slowly.'),
    'Small Active Thermal Dissipator': ('Cools what touches its cold side with a fan, much faster than a passive '
                                        'one: put it against the cold side (blue) of a heat turbine, and power its '
                                        'fan with 50 V.'),
    '200V Active Thermal Dissipator': ('Cools what touches its cold side with a fan, much faster than a passive '
                                       'one: put it against the cold side (blue) of a heat turbine, and power its '
                                       'fan with 200 V.'),
    '50V Fuel Generator': ('Burns liquid fuel for power. It has no screen: fill it with buckets of fuel (it holds '
                           '2000 mB), and use it to turn it on and off.'),
    '200V Fuel Generator': ('Burns liquid fuel for power. It has no screen: fill it with buckets of fuel, and use '
                            'it to turn it on and off. Its large output is handy for spinning up turbines.'),
    'Energy Exporter': ('Only one way: power from other mods cannot be turned into Electrical Age power. Burn their '
                        'fuels in the generators instead, or their steam in the steam turbine.'),
    'Low Power Transmitter Antenna': ('Beams power through the air to a receiver antenna facing it, less of it the '
                                      'further away. Its control input sets how much it sends (nothing at 0 %); '
                                      'its signal input gets what the receiver sends back, so the receiver can '
                                      'throttle it before it is overloaded. Strong transmitters can set things on '
                                      'fire.'),
    'Medium Power Transmitter Antenna': ('Beams power through the air to a receiver antenna facing it; see the Low '
                                         'Power Transmitter Antenna.'),
    'High Power Transmitter Antenna': ('Beams power through the air to a receiver antenna facing it; see the Low '
                                       'Power Transmitter Antenna.'),
    'Low Power Receiver Antenna': ('Catches the power of a transmitter antenna facing it. A signal on its signal '
                                   'input goes back to the transmitter, to throttle it: a receiver given more '
                                   'power than it handles fails.'),
    'Medium Power Receiver Antenna': 'Catches the power of a transmitter antenna facing it; see the Low Power Receiver Antenna.',
    'High Power Receiver Antenna': 'Catches the power of a transmitter antenna facing it; see the Low Power Receiver Antenna.',
    'Cost Oriented Battery': 'The cheapest rechargeable battery, from lead. ' + _BATTERY_LIFE,
    'Capacity Oriented Battery': 'Holds the most energy, at a lower voltage. ' + _BATTERY_LIFE,
    'Voltage Oriented Battery': 'A 200 V battery, where most are 50 V. ' + _BATTERY_LIFE,
    'Current Oriented Battery': 'Gives and takes large currents without harm: fast to charge and discharge. ' + _BATTERY_LIFE,
    'Life Oriented Battery': 'Lasts much longer than the others, for gold. ' + _BATTERY_LIFE,
    'Single-use Battery': ('Comes fully charged and cannot be recharged; it holds a little more than the others. '
                           'Made with coal or charcoal.'),

    # Machines
    'Stone Heat Furnace': ('Burns fuel for heat, to a heat turbine against it or through Copper Thermal Cable: '
                           '4 kW at full burn, and 500 W more for each Combustion Chamber in it, up to eight.\n\n'
                           '- **Control gauge**: how hard it burns, from 10 % up.\n'
                           '- **Temperature gauge**: with a regulator in its slot, the temperature it holds. The '
                           'Analogic Regulator finds the right burn rate smoothly; the on/off regulators work like '
                           'a thermostat.\n'
                           '- **Internal / External control**: on external, a signal on its side sets the control '
                           'gauge; below 10 % it stops taking fuel. Furnaces side by side share the signal.\n'
                           '- **Take fuel**: turned off, it burns nothing.\n\n'
                           'It burns what a furnace burns. See the 50 V starter build.'),
    'Electrical Furnace': 'Smelts as a vanilla furnace does, with power: put a heating element in it.',
    '50V Macerator': ('Grinds: a metal ore gives two dusts, an ingot one, so it doubles your ores from the start. '
                      'Coal ore gives three coal. Also sand to silicon dust, coal or charcoal to coal dust, '
                      'cobblestone to gravel, gravel to flint and dirt to sand. ' + _MACHINE_POWER),
    '200V Macerator': 'A faster macerator, at 200 V; see the 50V Macerator. ' + _MACHINE_POWER,
    '50V Compressor': ('Squeezes: four coal dust into a coal plate, four coal plates into a graphite rod, '
                       '4x Graphite Rods into a synthetic diamond, sand into dielectric, and oak logs into tree resin. ' + _MACHINE_POWER),
    '200V Compressor': 'A faster compressor, at 200 V; see the 50V Compressor. ' + _MACHINE_POWER,
    '50V Magnetizer': ('Two iron ingots into a Basic Magnet, two alloy ingots into an Advanced Magnet (for the '
                       'Advanced Electrical Motor, and so the 200 V machines), three Basic Magnets into an Optimal '
                       'Ferromagnetic Core, and copper dust into redstone. ' +
                       _MACHINE_POWER),
    '200V Magnetizer': 'A faster magnetizer, at 200 V; see the 50V Magnetizer. ' + _MACHINE_POWER,
    '50V Plate Machine': ('Hammers ingots into plates: copper, lead, alloy, iron and gold, and four silicon '
                          'ingots into a silicon plate. ' +
                          _MACHINE_POWER),
    '200V Plate Machine': 'A faster plate machine, at 200 V; see the 50V Plate Machine. ' + _MACHINE_POWER,
    'Machine Booster': ('Goes in a machine\'s booster slot: each one makes it faster, and draws more power, more '
                        'than in proportion. A 50 V macerator takes about 4 A without boosters and nearly 20 A with '
                        'five, more than a Low Voltage Cable carries, so take turns with boosted machines.'),
    '50V Egg Incubator': ('Hatches eggs: put eggs in its slot, keep its voltage bar in the green, and chickens '
                          'appear on top of it now and then.'),
    'Auto Miner': ('Mines ore only: it digs a narrow shaft down to bedrock and takes the ore from a cone that widens '
                   'to 10 blocks around it, leaving the landscape alone. Give it 800 V at one of its legs with the '
                   'lightning symbol, a chest at its back between its rear legs, and a drill and Mining Pipe in its '
                   'screen. Its screen shows the hole and what it is doing, and says what is wrong if the chest or '
                   'pipe is missing.\n\n'
                   'Take the drill out and it pulls its pipe back up. Silk touch mode digs as a silk touch pickaxe '
                   'does, using three times the power and taking twice as long. See the auto miner example.'),
    'Cheap Electrical Drill': _DRILL,
    'Average Electrical Drill': _DRILL,
    'Fast Electrical Drill': _DRILL,
    'Turbo Electrical Drill': _DRILL,
    'Irresponsible Electrical Drill': _DRILL + ' This one needs a power station behind it.',
    'Mining Pipe': 'The Auto Miner lowers it into its shaft as it digs, and pulls it up again when done.',
    'Tree Resin Collector': ('Usually the first thing you make: place it on the side of a log, and it fills with '
                             'tree resin over time. Smelt the resin into rubber.'),
    'Experimental Transporter': ('Sends players and creatures to another transporter, by name, in the same '
                                 'dimension. Give it 800 V, enter the name of the other one in its screen, and press start: '
                                 'the first creature to walk in is sent once the door closes and it has drawn '
                                 'enough power. Further takes more. If its voltage sags below 80 % on the way, it '
                                 'drops you somewhere random, up to 1000 blocks away: send something unimportant '
                                 'first.'),
    'Small 50V Copper Heating Element': _HEATING,
    '50V Copper Heating Element': _HEATING,
    'Small 200V Copper Heating Element': _HEATING,
    '200V Copper Heating Element': _HEATING,
    'Small 50V Iron Heating Element': _HEATING,
    '50V Iron Heating Element': _HEATING,
    'Small 200V Iron Heating Element': _HEATING,
    '200V Iron Heating Element': _HEATING,
    'Small 50V Tungsten Heating Element': _HEATING,
    '50V Tungsten Heating Element': _HEATING,
    'Small 200V Tungsten Heating Element': _HEATING,
    '200V Tungsten Heating Element': _HEATING,
    'Small 800V Tungsten Heating Element': _HEATING,
    '800V Tungsten Heating Element': _HEATING,
    'Small 3.2kV Tungsten Heating Element': _HEATING,
    '3.2kV Tungsten Heating Element': _HEATING,

    # Signals
    'Signal Cable': ('Carries a signal: 0 to 5 V, read as 0 to 100 %. Switches and buttons give 0 or 100 %; probes '
                     'and sensors anything in between. Signal cables do not join power cables, so they are safe '
                     'next to them, and have no resistance, so length does not matter. Sources on one signal '
                     'network average out: two switches, one on, give 50 %. If a part does not join a signal cable '
                     'next to it, turn it with a wrench.'),
    'Analogic Regulator': ('Goes in a Stone Heat Furnace: it holds the temperature you set on its temperature gauge '
                           'by working the control gauge itself, smoothly.'),
    'On/off regulator 1%': ('Goes in a Stone Heat Furnace: it holds the temperature you set like a thermostat, '
                            'burning fully or not at all.'),
    'On/off regulator 10%': ('Goes in a Stone Heat Furnace: it holds the temperature you set like a thermostat, '
                             'burning fully or not at all.'),
    'Wireless Signal Receiver': ('Receives the signal of a wireless channel, set in its screen; its light shows '
                                 'whether it hears one. With several transmitters on the channel it takes the '
                                 '**biggest** (as OR) or the **smallest** (as AND), or **toggles** on each pulse, so '
                                 'several wireless buttons can switch one relay.'),
    'Wireless Signal Transmitter': ('Sends the signal on its cable over a wireless channel, set in its screen. A '
                                    'repeater carries it further. Lightning nearby can disturb it for a moment.'),
    'Wireless Signal Repeater': 'Repeats the wireless signals around it, to carry them further.',
    'Data Logger': _LOGGER,
    'Modern Data Logger': _LOGGER,
    'Industrial Data Logger': _LOGGER,
    'Signal Button': ('Gives a short pulse when used. Held down, it gives a string of pulses, not one long one. '
                      'Unlike the switch, it does not stay on.'),
    'Electrical Probe': ('Measures the voltage, current or power on its cable and gives it as a signal: set the '
                         'value for 100 % and the value for 0 %, and the signal follows in between. Setting the '
                         '100 % value lower than the 0 % one gives a signal that falls as the value rises: just '
                         'what a furnace or turbine needs to hold a voltage. See the example builds.'),
    'Nuclear Alarm': 'Sounds an air raid siren while its signal is above 50 %.',
    'Standard Alarm': 'Sounds a rising tone while its signal is above 50 %.',
    'Electrical Daylight Sensor': 'Gives the strength of sunlight as a signal: 100 % at noon, 0 % at night. Lamps and torches do not count.',
    'Electrical Light Sensor': 'Gives the light level on it as a signal, from lamps, torches or the sun.',
    'Electrical Fire Buzzer': ('Buzzes when it sees fire nearby. It runs on a charged portable battery, in its '
                               'screen.'),
    'Signal Processor': ('Works out a formula of its inputs **A**, **B** and **C** (marked by coloured spots) and '
                         'gives the result on its black side. Inputs read as 0 to 1 (a 50 % signal is 0.5), and the '
                         'output is held between 0 and 1, but inside the formula numbers can be anything. It needs '
                         'redstone in its screen for the formula, more for a longer one.\n\n'
                         '- Arithmetic `+ - * /` and `mod(a, b)`, comparisons `<` and `>` (1 or 0), and logic '
                         '`& | ^ = !`, which read anything above 0.5 as true.\n'
                         '- `if(a, b, c)`: b if a is above 0.5, else c. `min`, `max`, `abs`, `pow`, `sqrt`, '
                         '`sin`, `cos`, `clamp`, `scale(x, in0, in1, out0, out1)`, and more.\n'
                         '- With memory: `ramp(period)`, `rs(reset, set)`, `integrate(value, reset)`, '
                         '`derivate(value)`, `rc(tau, value)` (smoothed, with a time constant of tau seconds), and '
                         '`pid(target, actual, p, i, d)`.\n'
                         '- `batteryCharge(v)`: the charge of a battery from its voltage, as a fraction of its '
                         'nominal voltage.\n\n'
                         'Multiplying signals is the easy way to combine limits: `A*B*C` is a throttle allowed by '
                         'voltage, by current and by an on/off switch. See the gas turbine example.'),
    'PID Regulator': ('Drives its output so the measured value matches the set point. Kp, Ki and Kd are set in its '
                      'screen; if you are new to PID, start with Kp alone and leave Ki and Kd at 0.'),
    'Digital Display': ('Shows the value of a signal as a number, more precisely than a data logger: set the number '
                        'shown at 0 % and at 100 % (0 to 1000 by default), up to 9999. Its input is at the bottom. A '
                        'signal of at least 50 % on its sides blanks it, for flashing; displays side by side share '
                        'it. The top input lights its dots and colons: the signal × 256 is a number whose bits, from '
                        'the right, light the five dots right to left and then the three colons. Copy the range from '
                        'a probe with the Config Copy Tool.'),
    'Digital Watch': 'Tells the time of day. It runs on a portable battery.',
    'Nixie Tube': 'Shows a digit from 0 to 9, set by the signal on its back.',
    'NOT Chip': 'Its output is the opposite of its input. ' + _LEVELS,
    'AND Chip': 'Its output is 1 only if all its inputs are 1. ' + _PULL_UP + ' ' + _LEVELS,
    'NAND Chip': ('Its output is 0 only if all its inputs are 1, the opposite of AND. Any logic can be built from '
                  'NAND gates alone. ' + _PULL_UP + ' ' + _LEVELS),
    'OR Chip': 'Its output is 1 if any input is 1. ' + _PULL_DOWN + ' ' + _LEVELS,
    'NOR Chip': 'Its output is 1 only if all its inputs are 0, the opposite of OR. ' + _PULL_DOWN + ' ' + _LEVELS,
    'XOR Chip': 'Its output is 1 if an odd number of inputs are 1. ' + _PULL_DOWN + ' ' + _LEVELS,
    'XNOR Chip': 'Its output is 1 if an even number of inputs are 1. ' + _PULL_DOWN + ' ' + _LEVELS,
    'PAL Chip': ('A programmable logic chip: its three inputs pick a square of a map, and the value you put in that '
                 'square is the output. Any logic function of three inputs in one chip.'),
    'Schmitt Trigger Chip': ('Cleans up a noisy or slow signal: its output goes to 1 when the input reaches 60 %, '
                             'and back to 0 only when it falls to 20 %; in between it stays as it was. Put one '
                             'before a logic gate fed by an analog signal, so the gate does not flicker.'),
    'D Flip Flop Chip': ('A one-bit memory: on each rising edge of its clock input, it stores its D input and '
                         'gives it on its output until the next edge.'),
    'JK Flip Flop Chip': ('A one-bit memory with a clock: on a rising clock edge, J sets it to 1, K resets it to 0, '
                          'both toggle it, and neither keeps it. Unconnected, J and K read as 1, so it toggles on '
                          'each clock.'),
    'Oscillator Chip': 'Gives a square wave: the higher its input, the higher the frequency.',
    'OpAmp': ('Compares its two inputs: the output is 100 % if the + input is higher than the - input, and 0 % if '
              'lower.'),
    'Voltage controlled sine oscillator': 'Gives a sine wave whose frequency its input sets.',
    'Voltage controlled sawtooth oscillator': 'Gives a sawtooth wave whose frequency its input sets.',
    'Amplifier': ('Multiplies a signal by a gain set in its screen. The output cannot go above 100 %, however big '
                  'the gain.'),
    'Voltage controlled amplifier': ('Multiplies a signal by its control input: at 0 % it gives nothing, at 100 % '
                                     'the signal unchanged, and in between that share of it. Unconnected, the control '
                                     'passes the signal unchanged.'),
    'Configurable summing unit': ('Adds its inputs, each multiplied by its own gain set in its screen (1 by '
                                  'default). A negative gain subtracts that input.'),
    'Eln Computer Probe': ('Lets a computer (CC: Tweaked) read and write signals, on each of its sides, and wireless '
                           'channels. Find it with `peripheral.find("ElnProbe")`. Sides are named `XN` (west), `XP` '
                           '(east), `YN` (down), `YP` (up), `ZN` (north) and `ZP` (south); values are 0 to 1.\n\n'
                           '- `signalSetDir(side, "in" or "out")`, `signalGetDir(side)`\n'
                           '- `signalGetIn(side)`, `signalSetOut(side, value)`, `signalGetOut(side)`\n'
                           '- `wirelessGet(channel, "bigger" or "smaller")`, `wirelessSet(channel, value)`, '
                           '`wirelessRemove(channel)`, `wirelessRemoveAll()`\n\n'
                           '```lua\n'
                           'local probe = peripheral.find("ElnProbe")\n'
                           'probe.signalSetDir("ZN", "in")\n'
                           'probe.signalSetDir("ZP", "out")\n'
                           '-- half the north signal, out of the south side\n'
                           'local half = probe.signalGetIn("ZN") / 2\n'
                           'probe.signalSetOut("ZP", half)\n'
                           '```\n\n'
                           'See the computers page for reading and switching the other parts of the mod.'),

    # Lighting
    'Lamp Supply': ('Powers lamps wirelessly, so you need not run cables to each one. It has three sections, each '
                    'for its own group of lamps: the power channel on the left, which a lamp socket sets to join '
                    'it, and a control channel on the right, which turns the group on and off by a wireless switch, '
                    'button or transmitter. With several on that channel it follows the **biggest** (any switch '
                    'on), the **smallest** (all switches on), or **toggles** on each press.\n\n'
                    'Put a cable in its slot to connect it: with one it reaches lamps 32 blocks away, and each '
                    'further cable adds a block.'),
    'Lamp Socket A': _SOCKET + ' Throws light about 4 blocks.',
    'Lamp Socket B Projector': _SOCKET + ' Points its light one way, about 10 blocks: good for high ceilings and the walls of buildings.',
    'Robust Lamp Socket': _SOCKET + ' Throws light about 3 blocks; it suits basements and industry.',
    'Flat Lamp Socket': _SOCKET + ' Throws light about 3 blocks. Set in a floor under glass, it makes a light panel.',
    'Simple Lamp Socket': _SOCKET + ' Throws light about 3 blocks: a ceiling light for homes.',
    'Fluorescent Lamp Socket': _SOCKET + ' Throws light about 4 blocks, for taller ceilings.',
    'Suspended Lamp Socket': _SOCKET + ' Hangs from a ceiling and sways as players pass and in the rain.',
    'Long Suspended Lamp Socket': _SOCKET + ' Hangs a block lower from a ceiling, for tall rooms.',
    'Street Light': 'Stands on the ground and lights the ground below it.',
    'Small 50V Incandescent Light Bulb': _BULB,
    '50V Incandescent Light Bulb': _BULB,
    '200V Incandescent Light Bulb': _BULB,
    'Small 50V Carbon Incandescent Light Bulb': _BULB,
    '50V Carbon Incandescent Light Bulb': _BULB,
    'Small 50V Economic Light Bulb': _BULB,
    '50V Economic Light Bulb': _BULB,
    '200V Economic Light Bulb': _BULB,
    '50V LED Bulb': _BULB,
    '200V LED Bulb': _BULB,
    '50V Farming Lamp': 'A bright bulb that makes crops grow, as sunlight does. ' + _BULB,
    '200V Farming Lamp': 'A bright bulb that makes crops grow, as sunlight does. ' + _BULB,

    # Tools
    'Config Copy Tool': ('Sneak-use it on a part to copy its settings (a low then high beep), then use it on '
                         'another to paste them (high then low). Two low beeps: that part cannot be copied or '
                         'pasted. It keeps the settings, so you can paste them as often as you like, and hand the '
                         'tool to someone else.\n\n'
                         'It is clever about different parts: copying a probe onto a data logger or digital display '
                         'sets its range and unit; onto another probe, its cable too. It also sets capacitors, '
                         'inductors and converters, taking the items they need from your inventory.'),
    'Wrench': ('Turns small parts on walls, such as chips and sensors, so their sides face the way you need. On a '
               'cable, it switches whether it joins only cables of its own colour or any colour.'),
    'Portable Battery': ('Stores energy for portable things such as the watch and the X-Ray scanner, and charges '
                         'them in your inventory. Recharge it in a battery charger. A pack holds four times as '
                         'much.'),
    'Portable Battery Pack': 'Four times the energy and power of a portable battery.',
    'Portable Capacitor': ('Like a portable battery, it charges portable things, but holds less and gives it much '
                           'faster. Recharge it in a battery charger.'),
    'Portable Capacitor Pack': 'Four times the energy and power of a portable capacitor.',
    'Small Flashlight': 'Lights the way ahead while held, using its charge. Recharge it in a battery charger.',
    'Improved Flashlight': 'Lights the way ahead while held, using its charge. Recharge it in a battery charger.',
    'Portable Electrical Mining Drill': ('Mines what a diamond pickaxe mines, as fast, on charge instead of '
                                         'durability. Recharge it in a battery charger. It cannot be enchanted.'),
    'X-Ray Scanner': ('Shows the ores in front of you, through the ground. It runs on its charge: recharge it in '
                      'a battery charger, or from charged portable batteries in your inventory. Breaking blocks '
                      'with it cracks its screen, until it stops working.'),
    'Copper Helmet': 'Copper armor protects about as well as iron.',
    'Copper Chestplate': 'Copper armor protects about as well as iron.',
    'Copper Leggings': 'Copper armor protects about as well as iron.',
    'Copper Boots': 'Copper armor protects about as well as iron.',
    'E-Coal Helmet': ('E-Coal armor stops damage with stored energy: the harder the hit, the more it takes. Empty, '
                      'it gives no protection at all, not even its plain armor. Charged batteries and capacitors in '
                      'your inventory recharge it: batteries slowly for a long time, capacitors at once.'),
    'E-Coal Chestplate': 'E-Coal armor stops damage with stored energy; see the E-Coal Helmet.',
    'E-Coal Leggings': 'E-Coal armor stops damage with stored energy; see the E-Coal Helmet.',
    'E-Coal Boots': 'E-Coal armor stops damage with stored energy; see the E-Coal Helmet.',

    # Materials
    'Combustion Chamber': 'Each one in a Stone Heat Furnace adds 500 W to its heat, up to eight.',
    'Cheap Ferromagnetic Core': ('The core of a DC-DC converter or inductor. A cheap core wastes the most: a hundred '
                                 'times the resistance of an optimal one.'),
    'Average Ferromagnetic Core': ('The core of a DC-DC converter or inductor. An average core has fifty times the '
                                   'resistance of an optimal one.'),
    'Optimal Ferromagnetic Core': ('The core of a DC-DC converter or inductor, with the least loss. Three Basic '
                                   'Magnets make one in a magnetizer.'),
    'Coal Dust': ('From coal or charcoal in a macerator. It sets the resistance of resistors and rheostats; four '
                  'compressed make a coal plate.'),
    'Alloy Dust': 'Smelt it into alloy ingots.',
    'Alloy Ingot': 'For Very High Voltage Cable and the 200 V machines. Smelted from alloy dust.',
    'Silicon Dust': 'From sand in a macerator. Smelt it into silicon ingots, for chips and solar panels.',
    'Silicon Ingot': 'For chips, and pressed into plates for solar panels.',
    'Tree Resin': 'From a Tree Resin Collector, or oak logs in a compressor. Smelt it into rubber.',
    'Rubber': ('The insulation of cables: rubber and copper cable make a Low Voltage Cable, and each further rubber '
               'the next voltage up.'),
    'Copper Ingot': 'For cables, tools and armor. Copper tools wear faster than iron, but work faster.',
    'Dielectric': 'From sand in a compressor. Sets the voltage of a capacitor.',
    'Cheap Chip': 'A part used in a great many recipes.',
    'Electrical Motor': 'A part for machines, wind and water turbines.',
    'Basic Magnet': 'From two iron ingots in a magnetizer. Three make an Optimal Ferromagnetic Core there.',
    'Advanced Magnet': 'From two alloy ingots in a magnetizer; for the Advanced Electrical Motor.',
    'Replicator Spawn Egg': ('Replicators come out in thunderstorms and feed on power: they look for live lines, the '
                             'higher the voltage the further they notice it, and drain them. Fed well, they bud off '
                             'new replicators; unfed, they starve. They attack players, and drop a dust when they '
                             'die: redstone, glowstone, iron, copper or gold. A live line just out of reach makes a '
                             'trap, and keeps them off your others.'),

    # Creative
    'Ground Cable': ('A connection to ground, 0 V: the other side of batteries and capacitors. Never put it on a '
                     'live line without a resistance between: the current would burn the cable. A relay to ground '
                     'through a resistor, closed by a probe, is a safe way to discharge a line.'),
    'Voltage Source': ('Holds its cable at the voltage you set, with nearly unlimited power: for testing and '
                       'learning. Only the cable or part on it limits the current.'),
    'Signal Source': ('Gives a signal you set in its screen, for testing. Its light is on above 50 %.'),
}

# Expansion parts (testing)

These parts are on the `expansion-testing` branch and in the `2.0.0-testing` builds. They aim at a more realistic
power system: protection that behaves like real relays, batteries with real chemistries, generators that need their
load matched, and instruments that show what the simulation is doing.

They are new items with new ids, so worlds keep working, but they are still being tested: balance and recipes may
change. Back up worlds you care about.

## Protection and switching

All three are wall or floor parts. Like the electrical breaker, they take a cable in their slot, which sets the
resistance of their contacts and the current they are made for.

### Overcurrent Protection Relay

A breaker driven by a protection relay, as used on feeders and power lines.

- **Inverse-time curves** (IEC 60255): standard, very and extremely inverse, or a definite time. The more the current is
  above the pickup, the sooner it trips; twice the pickup on the standard curve with a time multiplier of 0.1 trips in
  about a second, ten times in 0.3 seconds. Below the pickup it never trips, and the timer runs back as an induction disc
  would.
- **Instantaneous trip** at a set multiple of the pickup (8 by default), for short circuits.
- **Auto-reclose**: after a trip it can close again by itself up to three times, after the reclose delay. If the fault
  is still there it trips again, and after the last try it locks out until someone resets it. Thirty seconds without a
  trip and the count starts over, so passing faults (a branch in the line) clear themselves.
- Pins: front and back are the line. **Left** gives a signal: 1 closed, 0.5 waiting to reclose, 0 open or locked out.
  **Right** takes a signal: high trips it and keeps it open, for interlocks and remote control.
- Pickup 0 means "the current the cable is made for".
- The LEDs show closed (green), waiting to reclose (blinking amber) and locked out (red, with the orange flag in the
  window).

### Battery Management System

A battery addon: it goes in the addon slot of any battery's GUI (the battery containers have one built in). The
battery then manages its cells by itself, with no wiring:

- It cuts the cells off when they are flat (below 5 %) and discharging, and when they are full and charging.
- It opens on a short circuit (over three times the rated current).
- While cut off, every two seconds it closes for a moment to see which way the current would go, and stays closed if
  that is allowed: a charger brings a flat battery back, a load a full one.

It can no longer be placed as a part. The ones already placed in older worlds keep working as before.

### Automatic Transfer Switch

Feeds a load (front) from the mains (back), and from a backup source (left) when the mains fail.

- The mains have to be out of range (15 % by default) for the transfer delay (0.5 s) before it switches, so short dips
  are ridden through.
- It returns to the mains once they have been good for the return delay (10 s), or at once if the backup fails.
- It opens one contact before closing the other, so the two sources are never connected together.
- The modes are automatic, mains only, backup only and off. The right pin gives 1 while on the backup.

**A UPS**: mains → battery charger → battery → *backup* side of the transfer switch, and mains → *mains* side. Add a
battery management system in the battery's addon slot to keep it from running flat.

### Breaker boxes, power bundle cables and supply cables

A consumer unit, as in a house: one supply in, eight circuits out, each with its own breaker, all in one cable.

| | 50 V | 200 V | 800 V |
| --- | --- | --- | --- |
| Breaker box | light, green strip | grey | dark, orange strip |
| Power bundle cable | green jacket | black jacket | orange jacket |
| Each line, like the cable of its voltage | 20 A, 1 kW | 10 A, 2 kW | 6.25 A, 5 kW |
| Breaker ratings | 2 to 20 A | 1 to 10 A | 1 to 6 A |
| Whole box, and its supply cable | 160 A, 8 kW | 80 A, 16 kW | 50 A, 40 kW |

- **Breaker box**: the supply on the front, a power bundle cable on the back. Feed it with the **supply cable** of its
  voltage, which carries what all eight lines can take; an ordinary cable carries only one line's worth. Each box
  burns out when fed more than 1.3 times its voltage, and so does a bundle.
- Open its screen to switch breakers on and off and to set their ratings (click to raise, shift-click to lower). A
  tripped breaker shows a red light; switch it on to reset it.
- Each breaker trips much like a real (type B) one, only faster: never up to 1.13 times its rating, within five
  seconds on any overload above that (about 3.4 s at twice its rating, 1.9 s at three times), and at once from five
  times its rating, on a short circuit.
- **Power bundle cable**: eight insulated lines in one cable, which join line for line from one bundle to the next. It
  does not connect to machines. Run a power cable out of it instead: the lines are **black** (unpainted cables),
  **red, orange, yellow, green, blue, purple and white**; paint a cable with a brush to pick its line. Cables of other
  colors do not join.
- **Fed by a breaker box**, whose breakers keep every line within its rating, a bundle does not heat up. **Used as a
  plain multi-core cable**, without a box, its eight lines share one jacket and its heat: it carries about six lines at
  their full current, or all eight at a lighter load, and burns up beyond that. Jade shows the lines in use and
  whether a breaker box feeds it.

### Lockout/tagout

Before working on a circuit, lock its switch open with a **Lockout Padlock**: use it on an electrical breaker, an
electrical switch, a protection relay, a battery management system, a transfer switch or a breaker box (which then
cuts all eight lines). It opens at once, and nobody can close it, by hand, by signal or by computer, until every lock
is off. Each player can only take their own lock off, by using a padlock on it again; Jade shows whose locks are on.
In creative mode, sneaking with a padlock cuts every lock off.

## The grid: transmission, substations and distribution

Power travels in three tiers, as on a real grid:

| Tier | Voltage | Carried by | Each line |
| --- | --- | --- | --- |
| Transmission | 51.2 kV | T2 transmission towers | 40 A, about 2 MW |
| Distribution | 12.8 kV | T1 utility poles | 20 A, about 250 kW |
| Local | 3.2 kV, then 800/200/50 V | the pole transformer, then cables and transformers | as the cables |

Lines are strung with high voltage cable as before, but carry far more than an 800 V cable: they are cooled by the
air. A pole or tower overheats above its current and burns out above 1.3 times its voltage, so a 51.2 kV line run into
utility poles burns them: step it down with a substation first.

**Existing worlds**: utility poles used to take 51.2 kV. Lines run above about 16.6 kV on utility poles now burn them;
use transmission towers and a distribution substation for those.

### Substations

Three blocks wide, deep and high. Link lines to them with high voltage cable, as with poles: click anywhere on them,
and each line goes to the side of its voltage by itself. Linking two different voltages directly is refused.

- **Step-Up Substation**: power station to grid. 3.2 kV supply cables at the front, at the ground, and 51.2 kV
  transmission lines on the left face. Up to 1 MW. A **3200V Supply Cable** carries about 120 kW; use several.
- **Distribution Substation**: 51.2 kV transmission lines on the left face, 12.8 kV distribution lines on the right
  face. Up to 2 MW.
- Each side has a **circuit breaker with a protection relay**: it trips on overcurrent (sooner the bigger, at once on
  a short circuit), closes again once by itself after five seconds to clear a passing fault, and then stays open
  until someone closes it in the substation's screen. Breaking a fault at these voltages makes a big arc flash.
- The **transformer** heats with its load (its oil is 50 °C above ambient at full load) and trips both breakers above
  75 °C, or on overvoltage, instead of exploding. Close them again once it has cooled.
- A **lockout padlock** opens both breakers and keeps them open. Computers can read it and open or close the
  breakers. The lamps on the cabinets show green while closed and red when tripped.

The Grid DC-DC Converter does the same as a distribution substation, without breakers; it now takes 51.2 kV too.

## Arc flash

When a breaker, switch or relay opens, the current keeps flowing for a moment as an arc between its contacts.

- Opening within its rating, it puts the arc out at once: a few sparks.
- Opening on a fault, over twice its rating and with more than 5 kW in the arc (breaking a short circuit), it
  **flashes**: a blast of light, molten metal and smoke that burns and sets fire to whoever is close, and blinds them
  for a moment when it is big. The higher the voltage and current, the bigger it is, up to 5 blocks across.
- So stand back from breakers on circuits that may be shorted, and switch big loads off before working on them.
- `gameplay.hazards.arcFlashEnabled` in the config turns it off.

## Batteries

Four batteries of real chemistries. They work like the other batteries, with these differences:

| | Lead-acid | Nickel-cadmium | Lithium-ion | LiFePO4 |
| --- | --- | --- | --- | --- |
| Voltage curve | sloping | very flat | sloping | flattest |
| Power | 1.5× | 2× | 2× | 3× |
| Energy | 1.8× | 1.3× | 3× | 3× |
| Efficiency | 90 % | 93 % | 97 % | 97 % |
| Life | 1.5× | 4× | 2× | 6× |
| Explodes above | 60 °C | 70 °C | 130 °C | 90 °C |
| Internal resistance at −20 °C | 3× | 1.5× | 4× | 5× |

Multiples are of the cost oriented battery.

Each chemistry also comes in the four variants of the classic batteries, made from it with lead, iron cable, copper or
gold: **capacity oriented** (half the voltage, twice the energy), **voltage oriented** (twice the voltage),
**current oriented** (twice the power, half the energy) and **life oriented** (does not wear out). Their icons carry a blue, yellow, red or green band.

- Like the other batteries, they wear only with use, slowly and more so at high current. A battery that sits unused
  keeps its life. The rest changes how fast use wears them:
- **Heat**: wear doubles for every 10 °C above 25 °C.
- **Lead-acid** sulphates when used nearly flat.
- **Lithium-ion** wears faster when used near full, is damaged by charging below freezing, and **runs away thermally** above
  80 °C. The cells then heat themselves faster and faster until they explode, so keep them cool.
- **LiFePO4** is also damaged by charging below freezing, but does not run away.
- The cold raises the internal resistance, so batteries give less power in a cold biome or in winter.
- Jade shows the chemistry and the cell temperature. Ambient temperature comes from the biome and the depth, so batteries
  deep underground run warmer.
- All batteries, these and the old ones, are made to work at full power in up to 35 °C ambient.

### Overheating: venting

No battery explodes any more. Overheated (or overcharged), it **vents**: it cuts itself off, glows red and smokes,
and loses a tenth of its life. It stays off until it is cooled with a **bucket of water** (use the bucket on it), or
broken and replaced. Before that, a battery near its limit turns reddish and smokes a little, as a warning.

## Generation

### Monocrystalline Solar Panel

A 2x3 panel that follows the current–voltage curve of a real silicon panel, instead of giving its power at any voltage.
It gives its full power only near 80 % of its open-circuit voltage (118 V). Connected straight to a 50 V battery it
works on the flat part of its curve and gives about half its rating. Use an MPPT charge controller to get the rest.

### Permanent-Magnet Wind Turbine

Simulates its rotor:

- The power of the wind grows with the cube of its speed. The blades turn it into torque by a power coefficient that
  peaks at 0.48 (below the Betz limit of 0.59) when the blade tips move 8 times faster than the wind.
- The generator's voltage rises with the rotor speed, and the current it delivers brakes the rotor. A load that takes
  too much stalls it; one that takes too little lets it run away from its best speed.
- Above the rated speed the blades pitch to shed power. Above 25 m/s they feather and the rotor brakes.
- Rated at 1 kW at 10 m/s (scaled by the wind turbine power factor in the settings). Jade shows wind, rotor speed and
  blade pitch.

It charges a 50 V battery directly once its voltage gets above the battery's, but an MPPT charge controller lets the
rotor run at its best speed.

### MPPT Charge Controller

Front: the + of the panels or turbine. Back: the + of the battery. **Right: the common negative**: wire the − of the
panels and of the battery here, as on a real charge controller. Eln batteries are not grounded, so without it no
current can flow. (It is grounded inside, so panels and batteries that are grounded elsewhere work too.) Left: a
signal of the power it delivers.

**Charge voltage**: 0, the default, is automatic. It finds how many 50 V batteries are in series, from 1 up, by their
voltage at rest (or a single 25 V capacity oriented battery), and charges each to 1.08 times its voltage (54 V), which fills every chemistry to over 90 % without overcharging
any. A bank that is nearly flat may be taken for one battery fewer and not charge; set the voltage by hand then, or
charge it a little first. Jade shows what it found.

Every tenth of a second it changes the load it puts on its input a little, and keeps going while the power rises
(perturb and observe). That holds solar panels at their maximum power point through clouds, and wind turbines at
their best tip speed. It converts the power to the battery's voltage at 97.5 % efficiency, up to 300 V in (two
monocrystalline panels in series) and 60 A out.

It stops at the charge voltage and at the current limit, both set in its screen.

## Computers (CC: Tweaked)

Every block of the mod is an `eln` peripheral. A block holds one machine, or up to six parts on its faces, named
`down`, `up`, `north`, `south`, `west` and `east`:

- `getParts()`: the parts, as `{face = name}`.
- `getInfo([face])`: what Jade shows, as text, for any part.
- `getValues([face])`: numbers and flags, for batteries, breaker boxes, breakers, switches, protection relays,
  battery management systems, transfer switches and MPPT controllers.
- `getActions([face])` and `call([face,] action, ...)`: switch breakers and breaker box lines, trip or close a
  relay, set a transfer switch's mode. Locked-out devices refuse to close.

```lua
local box = peripheral.find("eln")
for _, b in ipairs(box.getValues("down").breakers) do print(b.color, b.state, b.current) end
box.call("down", "setBreaker", 2, false)
```

## SCADA

A control room screen for a whole power system.

- **SCADA Monitor** (wall part): lists up to 16 devices with their readings. Devices in trouble (a trip, a vented
  battery, an overheated or overvoltage substation) show in red and blink its alarm lamp. Breakers, switches, relays
  and substations get open/close buttons; locked-out devices refuse to close.
- **SCADA Linker** (item): use it on devices to collect them, then on a monitor to add them. Linked devices have an
  **x** to remove them.
- **SCADA Transmitter** (wall part): reports every device within 2 blocks, wirelessly, to monitors on the same channel
  within 256 blocks. Both default to the channel `SCADA`.

## Guidebook

With GuideME installed, craft the **Electrical Age Guide** from a book and a copper ingot. It covers the basics and
all of these parts, and lists every item of the mod by creative tab; hold the guide key over any item to open its
page. Without GuideME the mod works as before.

The item pages are made by `script/guide_pages.py` from a list the game writes: run the game tests with
`JAVA_TOOL_OPTIONS=-Deln.dumpGuide=<file>`, then `python script/guide_pages.py <file>`. Do it again after adding
items. Longer descriptions, adapted from the old wiki, are in `script/guide_wiki.py` by item name; edit them there,
not in the generated pages.

## Instruments

### Oscilloscope

Plots two voltages over time on its screen: channel 1 (yellow) on the front, channel 2 (blue) on the back. Probe power
or signal cables. For a current, probe the output of a current sensor.

- Times across the screen from 6 seconds to 5 minutes. It samples at the rate of the simulation (20 times a second by
  default), so it shows how things change over seconds: a relay tripping, a battery sagging, a turbine spinning up.
- The vertical scale follows the signal (1, 2, 5, 10, ...) and is shown in its screen. **Hold** freezes the picture.

### Thermal Camera

Hold it to see how hot the parts within 24 blocks are, cables included. They are tinted from dark blue (ambient)
through red and yellow to white (hottest), and the hottest is outlined. The scale on the right runs from the ambient
temperature to at least 40 °C above it. Hot spots show long before anything burns.

## Models

The models and textures are made by `script/expansion_models.py`, in plain Python. They can be replaced by Blender
exports with the same part names; see the script for the parts each one needs.

To remake one in Blender (4.0 or newer):

1. Import its `.obj` with **forward Y, up X** (`bpy.ops.wm.obj_import(filepath=..., forward_axis='Y', up_axis='X')`),
   so it comes in the way the export puts it back. Each part is an object, named as the code asks for it.
2. Remodel it, keeping the object names, and save the `.blend` next to the `.obj` (`model/<folder>/<folder>.blend`).
3. Export it: `blender --background --python script/blender_export.py -- src/main/resources/assets/eln/model/<folder>/<folder>.blend`.
   This writes the `.obj` and `.mtl` and adds the folder to `script/approved_models.txt`.

`expansion_models.py` never overwrites what `script/approved_models.txt` lists, nor a model folder with a `.blend` in
it, and says which files it kept. Approve or release models and files by hand with `--approve`, `--unapprove` and
`--list-approved`. `blender_export.py -- --output-dir DIR <blend>` writes an export elsewhere to compare it first.

Models remade this way so far:

- **Breaker boxes** (`breakerbox`, `breakerbox50`, `breakerbox800`): built by `script/blender_models/breakerbox.py`
  (see its docstring for the steps), one mesh for the three with their voltage on the door and the cover. Laid out as
  they hang on a wall, where the code faces six-node parts so that the model's -z is up and +y is to the left: the
  breakers run along y, line 1 on the left, the handles turn about y (up is on) and the door about z, hinged on the
  left. The smoke test mounts all three on a wall (`exp_breaker_boxes_wall`, `exp_breaker_box_wall_200v`, `_open`).
- **Power conduits** (`powerconduit`, `powerconduitlv`, `powerconduithv`): parts built by
  `script/blender_models/powerconduit.py` (pipe, voltage band, sleeve, junction box, hub, collar), placed by
  `PowerConduitRender` along each connected side, as far as a cable would reach there: a sleeve at the middle of a
  straight run, a box with a hub per side anywhere else, the collar tinted in the line's colour on a side joining a
  machine. Without the model a conduit is drawn as a cable from its sprite, as before. The smoke test runs one along
  the wall under the 200 V box (`exp_power_conduit_wall`).
- **Busways** (`busway50`, `busway200`, `busway800`, `busway3200`): parts built by `script/blender_models/busway.py` (duct with a
  stripe in the voltage's colour, joint pack, junction box and its voltage plate), placed by `BuswayRender` in
  `sixnode/electricalcable/Busway.kt`: the duct along each connected side, a joint pack at the end of each arm (two
  busways meeting make one; a machine's end gets a flange), and a box with its plate anywhere but a straight run.
  `CableArms` works out how far each arm reaches, for conduits and busways alike. Without the model a busway is drawn
  as a cable from its sprite. The smoke test lays busway runs on the floor before the wall (`exp_busways`).

- **Sub-main boards** (`smdb`, `smdb50`, `smdb800`, and the cabinets `smdbtall`, `smdbtall50`, `smdbtall800`): built by `script/blender_models/smdb.py` with the breaker box
  builder's helpers, laid out on a wall as the breaker boxes are: the `case` (a deep enclosure, the name and voltage
  plates, three moulded-case breakers, the glands: the feeder in at the top, the ways out left, bottom and right), the
  `isolator` lever (the incoming breaker) and `handle0..2`, turned about y at the pivots in the `.txt` (up is on), and
  `led0..2`. The cabinets (`build_tall`) have the same parts, built on the wall and turned into the frame of a machine
  on the floor (front -x, the wall at x = 0.5), so their handles turn about z; they wear their boards' textures.
- **Main boards** (`mdb`, `mdb50`, `mdb800`): `build_mdb` in the same script, a cabinet two blocks tall like the
  sub-main cabinet with an "MDB" plate, a big main breaker (its handle is the `isolator` part), and four lines'
  breakers (`handle0..3`, `led0..3`) with the conduit's line colours under them.
- **Feeder conduits** (`feederconduit`, `feederconduit50`, `feederconduit800`): built by
  `script/blender_models/feederconduit.py` with the busway builder's helpers, the parts of a busway (duct, joint, box,
  boxlabel): a flat wide trunking with its four lines' colours on the lid and its voltage's along the sides.
- **Feeder crossover** (`feedercrossover`): built by `script/blender_models/feedercrossover.py` with the busway
  builder's helpers: the `housing` where the lines cross, a square box over the busway's duct with a raised bridge across
  its top carrying the down-up line over the left-right one (hazard stripes on its ends), and the `plate` on the bridge
  with the crossover symbol of a wiring diagram. `FeederCrossoverRender` draws the lines' ducts or cables out to their
  sides and the housing in the middle, smaller when only supply cables cross.
- **Energy exporter** (an OBJ block model for NeoForge's OBJ loader, `models/block/energy_exporter.obj` and `.mtl`,
  coloured from `textures/block/energy_exporter_palette.png`): `export('tank')` of
  `script/blender_models/energyexporter.py` in Blender, which also holds the other styles that were looked at
  (`gallery()`, `gallery('modern')`, `gallery('industrial')`, each in a scene of its own). An oil cooled transformer
  of the industrial age, on the block's pixel grid and flat shaded: an iron tank on a skid, cooling tubes down its
  sides, three white bushings with brass caps on its lid, a copper input plate on the front face and an iron output
  plate with a brass framed amber window on the back face. The model faces north; the block state turns it to the
  block's `facing` (its front), any of the six. The glowing material has
  a white ambient colour, which the loader lights (`emissive_ambient`). The block draws its neighbours' faces against
  it (`noOcclusion`).
- **Unit substations** (`unitsubstation`, `unitsubstation200`, `unitsubstation50`): `build_unit` in
  script/blender_models/smdb.py, a kiosk two blocks wide and two tall, closed all round, its plates in the colours of its
  two voltages: the high voltage door (3200V plate, louvres, the switch's lever `hvhandle`) and the low voltage door (the
  main board's parts, and the `lamp` lit while its low side is live).

- **Generator sets** (`gensetsmall`, `gensetlarge`): built by `script/blender_models/genset.py`: a skid with the fuel
  tank, a canopy with doors and louvres, the radiator at the back, the exhaust on the roof (two stacks on the large
  one), and a control panel at the front with the run lamp (`lamp`) and a display (`screen`, dark). The screen's face
  is in each model's `.txt` (`screenX`, `screenY0`/`Y1`, `screenZ0`/`Z1`, facing -x, up +y, right +z), ready for code
  to draw the state, power and fuel on.
- **Battery container** (`batterycontainer`, all 16 variants): built by `script/blender_models/batterycontainer.py`, a
  type B battery model: an ISO-style container (corrugated walls set in a flush frame, forklift pockets), doors with
  locking bars, a display (`screen`, dark) in the left door with the chemistry's lamp under it, placards on the right
  door, an HVAC unit on the back wall, terminal boxes with `plugPlus` and `plugMinus`, and a `battery_*` band per
  chemistry. `BatteryDescriptor` draws the `screen` of any type B model that has one; the screen's face is in the
  `.txt`, as for the generator sets. The smoke test photographs the containers and the generator sets close up
  (`exp_battery_containers_close`, `exp_generator_sets_close`).

- **Inverters** (`hybridinverter`, `hybridinverterlarge`, `wallinverter`, `wallinverterlarge`, `centralinverter`):
  built by `script/blender_models/inverters.py`: hybrid cabinets with side heatsinks, a DC isolator and a terminal
  cover; wall units on a bracket with the conduit and ports as before; a double-door central inverter with roof fans.
  Each has the two lamps and a display (`screen`, dark) whose face is in its `.txt`, for code to draw the state, the
  panels' power, the output and the battery on.

- **String combiner box** (`stringcombiner`): built by `script/blender_models/stringcombiner.py` (with the inverter
  builder's helpers): a box on a plinth with a rain hood, a "PV DC" strip, the three DC breakers in a recess with a
  lamp each, a DC isolator and glands. Each breaker's handle (`handle0`..`2`) is turned about z at its pivot (in the
  `.txt`) by `StringCombinerDescriptor.draw`: up when closed, down when tripped or open. The smoke test opens string 3
  and photographs it (`exp_string_combiner_close`).

- **SCADA monitor and transmitter** (`scadamonitor`, `scadatransmitter`): built by `script/blender_models/scada.py`
  (with the inverter builder's helpers): a slim display on a wall arm with a one-line diagram, an alarm strip, its
  lamps and buttons; an RTU box with a display, its lamp and an antenna on a coil spring base. Same parts as before.

- **Pole devices** (`polerecloser`, `polecutout`, `polefaultindicator`): built by
  `script/blender_models/poledevices.py`, in the utility pole's frame (drawn after it by `SectionalizerDescriptor`):
  the recloser's tank and bushings on a bracket with its control cabinet and lamps lower on the pole, the cutout's
  shedded insulator and fuse tube on a bracket arm (the tube still drops on its hinge, from the `.txt`), the fault
  indicator hung under the crossarm. The bands round the pole follow its twelve-sided shaft. The smoke test looks up
  at them from the ground (`exp_pole_devices_close`).

- **Panel voltmeter and ammeter** (`panelvoltmeter`, `panelammeter`): built by `script/blender_models/panelmeters.py`
  (with the inverter builder's helpers): a flange with screws and a zero adjust, a raised rim, and a dial with green
  and red zones, ticks and its unit letter. The needle (slim, red tipped, with a counterweight and cap) turns about x
  at its pivot in the `.txt`, from the left end of the scale at zero to the right at full scale.

- **Battery shunt monitor** (`batteryshunt`): built by `script/blender_models/batteryshunt.py`: brass terminal blocks
  with bolts and bronze shunt strips on an insulating base, and the monitor above them with an LCD ("SOC 87%", a
  battery and a bar), two buttons and a lamp. One part, `case`, as before.

- **Substations** (`substation`, `substationstepup`): built by `script/blender_models/substations.py` (with the
  inverter builder's helpers): a gravel pad, a fence with a gate and danger signs, the transformer on a skid with
  lifting lugs, a nameplate, a tap changer box, radiator banks and the conservator, ribbed bushings with surge
  arresters on the high voltage side, two breaker cabinets with their lamps, and the control panel with a screen
  area and the label. The bushing tips (`p0`, `g0`, `p1`, `g1`) and the lamps are where they were, so the grid lines
  hang from the same points; the step-up keeps its feeder bay terminals. About 3,300 triangles each, from 4,700.

- **DIN rail switchgear and the oscilloscope** (`protectionrelay`, `transferswitch`, `mpptcontroller`,
  `solarinverter`, `solarinverteroffgrid`, `oscilloscope`): built by `script/blender_models/switchgear.py` (with the
  inverter builder's helpers). Each switchgear part is a DIN rail with modules clipped on it: stepped bodies with a
  terminal screw a pole top and bottom, the printed front on the raised middle. Part names, lugs and port tabs are as
  before.
  - The protection relay is a three pole breaker (C63) and the relay head (an LCD with the trip curve, the three
    LEDs). Its toggle (`lever`) flips about z, up when closed (`OvercurrentRelayDescriptor.draw`); the trip flag shows
    in a window on the breaker. On a wall the relay no longer inverts its front, so it hangs upright like the others
    (it still does on a floor, so the supply faces away from the player).
  - The transfer switch is a changeover switch with a rotary handle on a yellow disc, pointing at I (+45, at the left),
    0 or II (-45), and an AUTO controller with the I and II LEDs.
  - The MPPT controller is a blue five module unit with a heatsink along its top, an LCD with a power curve and its
    peak, and its three LEDs; the solar inverters are the same in white, with an orange (grid-tie) or green
    (off-grid) band and their back tab in their port's colour.
  - The oscilloscope has its screen on the left as it hangs and the knobs and probe jacks on the right. The screen's
    corners are `Oscilloscope.kt`'s `SCREEN_*`, and the newest sample is drawn at its right edge.

**Working screens**: `misc/ModelScreen.kt` writes on a model's flat display, facing -x or +x: rows of text (shrunk to
fit its width) and bars, glowing. The machines' screens are dark in their textures, and their corners are in the
model's `.txt` (`screenX`, `screenY0`/`Y1`, `screenZ0`/`Z1` on the part `screen`; `ModelScreen.fromObj` reads them);
the small LCDs' corners are constants in their renders. Each descriptor makes its display lazily, on first use by the
render, so a dedicated server never loads it. What they show, from what the renders already get:

- Generator sets: running, starting, stopped, standby, locked out or tripped; the voltage, the power, the fuel and a
  fuel bar (amber under 15 %).
- Battery container: the charge in big figures and a bar, charging, discharging, idle, cut off (BMS) or vented, the
  power, and "Hot" past half its heat limit.
- Inverters: on grid, backing off, outage, off or no grid; the solar power, the output, the battery's power (hybrids:
  + charging) and the energy made today.
- Substations: each side's voltage, green while its breaker is closed and red when open or tripped, the power, the tap
  (and whether it is automatic) and the oil temperature rise, amber near the trip and red when tripped.
- Battery shunt monitor: the bank's state of charge and its power (+ into it); it now publishes every two seconds.
- MPPT controller and solar inverters: the output power and what it is doing; they now send the output power and
  publish every two seconds.
- Transfer switch: its mode (Auto, by hand to I or II, or off).

**Wall-mounted parts**: on a wall a six-node part's front is `SixNodeDescriptor.wallFront`, LRDU.Up by default,
which turns its model so that the model's -z is up. The parts made with their top at +y set it to Left: the
protection relay, transfer switch, MPPT controller and solar inverters, oscilloscope, battery shunt monitor and both
SCADA parts; the panel meters set it to Down. The model, its moving parts and its ports all go by the front, so they
turn together. Parts already on walls keep their saved front: the wrench turns them. The smoke test mounts them all
on a second wall (`exp_wall_parts_0` to `_2`).

The builders keep each part's name in the object's `part` property: Blender renames a part that another model in the
same file already uses (`box.001`), and `save_blend` gives the right names back while it writes the `.blend`.

The `.blend` files of the original models are from Blender 2.6: newer Blenders lose their textures on opening them,
and many no longer match their `.obj`, so `blender_export.py` skips them unless given `--force`.

## Generator sets (2.0.0-testing.6)

`transparentnode/genset/GeneratorSet.kt`. The output is a `ChargerSource` (the MPPT's `PowerSource` that also gives
the Thevenin voltage and resistance of what it feeds, without itself) whose `maxVoltage` ramps from 0 to the target
voltage after the 3 s crank. Its power is limited to 1.3 times the rating for 5 s, then to the rating until the load
has been below 95 % of it long enough to recover the peak; past that the voltage sags. It trips (FAULT, alarm
`overload`) when the voltage collapses: below 85 % of nominal for 5 s ("Overload") or below 30 % for 0.5 s ("Short
circuit").

The controller is automatic by default. Once a second it looks for a battery on its circuit:
`BatteryCellSource.onCircuitOf` searches its subsystem and the ones joined to it (up to 16) for a battery's cells
(`BatteryElement.voltageSource` is a `BatteryCellSource`), so another generator or the grid is not taken for a
battery. With one there, and a rest voltage above 30 % and a rest resistance under 1 kΩ, it aims for 1.08 times
nominal (`MpptLogic.AUTO_CHARGE_RATIO`); else for nominal. A run that charged a battery stops (STOPPED, `standby`)
after 30 s under 5 % of the rating; bursts under 0.5 s (BMS probes) do not reset that. Standing by, it starts when the
battery's rest voltage is between 30 and 97 % of nominal for 3 steps in a row (a BMS that has cut a flat battery off
shows it for 4 steps every 2 s). Signal-started runs never stop by themselves. `setVoltage` (or the - and + buttons)
sets it by hand, 90 to 110 %; `setAuto` or the mode button puts it back. Before testing.12 it tripped on power above
1.1 times the rating, so a battery below its voltage, which takes everything, tripped it in 5 s; and a battery above
its voltage (a LiFePO4 container half charged is at 804 V) took nothing.

Fuel is held as heat in joules: fluids by `FuelRegistry` heat per mB (buckets or pipes), solid
fuel by burn time × 15 kJ. Pins: power at the front, a rising edge on the left starts it, the right is high while
running. Lockable; computers and SCADA use `setRunning`. A `PowerSource` holds its voltage up to its power limit, so
there is no dip-and-recover when a load is switched on; a governor model would come with grid frequency.

## Battery cooling and the battery container (2.0.0-testing.6)

Every 2 s a battery counts the water and ice blocks beside it (water +1, ice +2, packed +3, blue +4, on top of the
descriptor's `builtInCooling`) and divides its thermal resistance by that. The Battery Container (battery subId 28)
has `builtInCooling = 6` and `builtInBms = true`: the BMS opens the battery (high impedance) when it is flat and
discharging, full and charging, or over `IMax`, and every 2 s closes it for 4 steps to look at the current direction.
The battery's own heater is not run while it is open or vented (the current through 1e9 Ω would otherwise heat it).

## Solar inverters (2.0.0-testing.6)

`MpptController` with `inverterVoltage`: it tracks the panels as before, and regulates its output to that voltage
(×1.04 for a grid-tie inverter, so it pushes power in). A grid-tie inverter only runs while its output sees a grid
(rest voltage within 0.85-1.1 of nominal through less than 1 kΩ): anti-islanding.

## Reclosers and fuse cutouts (2.0.0-testing.6)

`gridnode/sectionalizer/Sectionalizer.kt`: utility poles with a contact between a supply side and a load side. The
first link goes to the supply side, the others to the load side. The recloser uses `OvercurrentRelayLogic` (three
recloses 3 s apart, instantaneous at 6×); the cutout has a fuse (I²t, 20 A) that a hook stick and a cutout fuse
replace. Both raise alarms and take `setClosed` from computers and SCADA.

## Alarms (2.0.0-testing.6)

`node/ElnAlarms.kt` is a bus: relays, breaker boxes, substations, batteries, generator sets, reclosers and cutouts
call `ElnAlarms.raise(element, kind, detail)`. The CC: Tweaked integration listens and queues `eln_alarm` events on the
computers attached to that block.

## Grid map and cable router (2.0.0-testing.6)

The grid map item asks the server (`packetGridMap`) for the grid elements within 512 blocks and their links, and draws
them in `client/GridMapScreen.kt`. The cable router (`item/CableRouter.kt`) lays an L-shaped run (x, then z) of up to
64 cables between two clicked block tops at the same height, taking the cable from the off hand or the inventory.

## Performance (2.0.0-testing.6)

`-Deln.stress=100 -Deln.stressJfr=<file>` on `runGameTestServer` builds about 5,400 nodes and records a JFR profile.
Before this batch two things grew with the square of the world: every power bundle cable searched its whole network
each period to find a breaker box (now one search per network per period marks them all), and every SCADA monitor
scanned all loaded nodes for transmitters (now transmitters register in a live set, and look their neighbours up by
coordinate). With those gone the profile is flat: 4.1 ms average tick, 2.6 ms median, 14.8 ms at the 99th percentile,
mostly the matrix solver.

## Dedicated servers (2.0.0-testing.6)

The game tests run on a dedicated-server distribution, so every part of the expansion loads and runs without client
classes. Client-only code (renders, screens, the grid map screen, sounds) is behind `FMLEnvironment.dist` checks, and
packets are not sent to players whose client lacks the mod's channel. Not tested yet: two real clients on one server
(`runServer` needs the Minecraft EULA accepted by the user).

## Hybrid and central inverters (2.0.0-testing.7)

`transparentnode/inverter/PowerInverter.kt`. Each panel input has its own `MpptLogic` and input resistor. The output
is a `ChargerSource` on the front load; a hybrid inverter adds a `ChargerSource` charging the battery, a resistor
drawing from it, a resistor drawing from the grid (to charge in backup mode), and a `ResistorSwitch` between the grid
(back) and the loads (front).

The grid is judged from the Thevenin voltage the output source sees without itself, so the inverter's own output
never makes a dead line look alive: when it leaves 85-110 % of nominal the contact opens (islanded) and the output
holds the nominal voltage; the contact closes again after 5 s of steady grid. The battery's state is read from its
rest voltage (flat about 0.84, full about 1.1 of nominal). Power flows are set each step from the previous step's
measured output and charge (the loads' demand is output + import through the contact), per mode: backup keeps the
battery full, self-use covers the loads from sun then battery, export sells sun and battery down to half.

A hybrid inverter is an `IWirelessSignalTx` on its generator channel: 1 while the battery is low with no grid, until
it is full. Grid-tie inverters (these and the six-node ones) scale their output from 1 at 102 % grid voltage to 0 at
108 % (volt-watt), take `setExporting` from SCADA and computers, and count the energy produced each Minecraft day.

## Cell packs (2.0.0-testing.7)

Shared items in group 18, crafting parts only: nine batteries (3x3) make one, three make a battery container.

Hybrid inverters are two blocks high (a ghost above), their cables on the bottom block. The wall ones have their back
to a wall: they take the panels and battery on the floor at their left and right (LRDU towards `YN`), and the grid
and the loads from cables on the wall beside them (LRDU towards their back), so all four fit on two sides.

## Ghost ports (2.0.0-testing.7)

A machine can take cables on its ghost blocks: `TransparentNodeElement.ghostPortOffsets()` lists them and
`ghostPort(dx, dy, dz, side, lrdu)` maps a cable on a face of one to a (side, LRDU) key of the element, which
`getElectricalLoad` and `getConnectionMask` then see like any other. Pick keys no cable reaches on the node block,
such as the face towards the ghost. The node connects them in `TransparentNode.connectGhostPorts()`; a six-node
placed beside a ghost later connects through `NodeBase.connectToGhostPort()`. The wall hybrid inverter uses
(`YP`, Left/Right/Up) for its top block's panels, loads and grid.

## Power conduits (2.0.0-testing.7)

`sixnode/electricalcable/PowerConduit.kt`: a `PowerBundle` of eight lines with the mask power | bundle | 1 << 14
(conduit). Another conduit, a bundle or a breaker box joins it line for line (line 0 through the connection,
`PowerBundle.connectOtherLines` the rest); anything else (a machine, a cable) joins the line set for that side
(`sideLine`, -1 for off, which leaves only the conduit bit in its mask). The screen sets the lines; the render draws a
band in the line's colour on each side that joins a machine. Bundles are hidden from the creative tab and craft into
conduits.

## Port labels (2.0.0-testing.7)

`misc/PortLabels.kt` adds a Jade line per port (where, what, connected or free) in the port colour code; the models
from `script/expansion_models.py` have tabs in the same colours (`PORT_COLOURS`, painted on the fourth swatch row).

## Energy exporter, other mods (2.0.0-testing.8)

`simplenode/energyconverter`: the exporter follows the demand of the FE machines beside it (`FeExportControl`): the
energy taken is eased over half a second into a demand, and it draws that plus what refills a buffer of half a second
of demand, never more than its limit (`min(screen limit, integrations.energyExporter.maxPowerWatts)`). It pushes at
most its limit a tick to the neighbour on its back with an FE capability that receives (since after testing.15 it
takes the mod's power on its front alone and gives FE out of its back alone, the capability too); AE2's energy acceptor
and controller and Refined Storage's controller are such neighbours, so no compile dependency is needed. The screen
shows the mods it feeds, by the namespace of the blocks beside it.

## Placement preview (2.0.0-testing.8)

`client/PlacementPreview.kt`, on `RenderLevelStageEvent`: for a held transparent node item with a ghost group, the
same position, front and `checkCanPlace` as `TransparentNodeItem.placeBlockAt`, on the client world (`Coordinate`
copies now keep their client world). Outlines in green, or red with the reason in the action bar.

## Cable router (2.0.0-testing.8)

A breadth-first search over cable places (an air block and the face it lies on), each leading to the next the three
ways six-node cables join: straight on along the surface, into the wall in the way (same block), or round the edge of
the block it lies on (the diagonal connection). Up to 64 places.

## Animated switchgear, hum, panel meters (2.0.0-testing.8)

Breaker box handles are one part each, turned about their base (+35 on, 0 tripped, -35 off) by a slew limiter; the
door turns on its hinge in real time in `draw()`, as a screen pauses a single player game and its ticks. `sound/Hum`
sets the volume (an idle hum when energised, rising with load) and pitch of transformer sounds. Panel meters
(`sixnode/panelmeter`) publish the needle fraction when it moves by 0.4 %; the render eases the needle.

## Quality of life (2.0.0-testing.9)

- Labels: `label` on `SixNodeElement` and `TransparentNodeElement`, saved by their nodes (`elnLabel`), set by
  the label gun (`item/LabelGun`; its text comes from the client's screen as `packetLabelGunText`), shown by `NodeInfo` (Jade), `ScadaDevices.name` and the grid map.
- `WorldTools.use` runs for every part and machine before the element sees a click (with the padlock and the SCADA
  linker): the label gun, the wire cutter on grid elements, and the circuit highlight (`CircuitHighlight`, a search over
  node connections with electrical connections and grid links, up to 1024 nodes, sent to the client as
  `packetHighlight`).
- Wiring overlay (`client/WiringOverlay`): descriptors that are `PortLayout`s list their ports (side from the front,
  kind, upper block); the client finds them in the 3 by 3 chunks around the player twice a second while a cable is held.
- Bulk config: `bulk` in the config copy tool's tag; `NodeBase.bulkApply` pastes to the parts and machines of the same
  descriptor within 8 blocks.
- Notifications: `NodeBase.placedBy` (saved as `elnOwner`); `AlarmNotifications` is an `ElnAlarms` listener, at most
  one message every 2 s a player, off with the `elnNotifyOff` flag of the player's persistent data.
- `PowerHistory`: 30 samples, every 2 s on the slow tick, drawn with block characters.
- Breaker box: `names`, `onHour`, `offHour` per circuit; the slow tick switches them when the hour changes.

## Wind farms (2.0.0-testing.9)

`WindProcess.heading` wanders by a random walk (up to 1.5 degrees a second). `WindFarm`: turbines yaw at 4 degrees a
second towards the wind; the wind on the rotor is multiplied by the cosine of the yaw error and by the wake factor,
1 - sqrt(sum of deficits squared), each deficit (1 - sqrt(1 - Ct)) (r / (r + k x))^2 (Jensen, Ct 0.8, k 0.075) for
the turbines upwind whose wake reaches it, up to 15 rotor diameters. Each turbine looks every 2 s; turbines register
in `WindFarm.live`.

## String combiner box (2.0.0-testing.9)

`transparentnode/combiner`: three string loads joined to the output by a resistor each (a supply cable's, or open). A
string trips after 1 s above 1.35 times its 40 A rating, or below -2 A (current back into the string).

## Sounds and self-check (2.0.0-testing.9)

New sound events in `sounds.json` (breaker box, relay, BMS, transfer switch, recloser, cutout, substation, combiner),
tuned from the mod's breaker sounds; resource packs can replace each. `server/SelfCheck` runs at server start (fixing)
and from `/eln check [fix]`, on loaded chunks only.

## Cable colours, achievements, perf, offline devices (2.0.0-testing.10)

- Cable colours: `item/CableColour` keeps the colour on the stack (`elnColor`); `client/CableColourScroll` takes the
  mouse wheel while sneaking with a paintable cable (not bundles or conduits) and sends it as `packetCableColour`.
  `SixNodeElement.onPlacedFrom(stack)` runs on placement, before the part connects; the cable takes its colour there.
- Achievements: advancements in `data/eln/advancement`, a root (any low voltage cable) and children with one `done`
  criterion (`minecraft:impossible`), given by `misc/Achievements` from placement, alarms (an `ElnAlarms` listener),
  the label gun, the router, arc flashes, generator sets started on a dead line, islanded hybrid inverters and 100 kWh
  inverters. Titles and descriptions are translatable (`eln.advancement.*`) with English fallbacks.
- `/eln perf` (`server/PerfReport`): the simulator keeps the last second's tick times; each subsystem counts its matrix
  rebuilds and their time since the last report.
- Offline devices: `DeviceRef.loaded()`; the monitor keeps linked devices and those a transmitter reported in the last
  5 minutes, showing them offline (not loaded) or missing (loaded, gone). `NodeBase.loadedAt` is set when a node is read
  from the save; `ElnAlarms.raise` ignores alarms in the 5 s after.


## Ratings audit (testing.10)

Every battery, generator set, inverter and combiner box must have a cable of its voltage tier that carries its rated
current; `everyMachineHasACableForItsCurrent` checks it. Cable limits (maximum current, 1.2x nominal):

| Tier | Supply cable | Busway |
| --- | --- | --- |
| 50 V | 192 A (8 kW) | |
| 200 V | 96 A (16 kW) | 300 A (50 kW) |
| 800 V | 60 A (40 kW) | 375 A (250 kW) |
| 3.2 kV | 45 A (120 kW) | 375 A (1 MW) |

What the audit found and how it was fixed: the battery containers (62.5 to 250 A at 800 V), the 800V hybrid inverters
(62.5 A), the panel inputs of the 800V and central inverters (170 and 180 A) and the combiner box's output (120 A) went
past every supply cable of their voltage, so busways were added. Panels are floating (+ and - apart from ground) and
go in series: strings of up to 300 V reach every inverter's rating at its panel current, so the test checks panel
inputs against cables rated for 300 V.

Known and left: the step-up substation takes its 1 MW through nine feeder bays or a 3200V busway.

## Rebalance (testing.10)

From a check of every recipe and rating, in iron-ingot equivalents: containers gave about ten times the energy of their
cells and now give three times, from four cell packs (power and time from the cells, times 72); lithium-ion and LiFePO4 cells take an
advanced chip, so lead-acid is the cheap chemistry; the 200V hybrid inverter cost as much as the 800V one; the
monocrystalline panel was cheaper than the 2x3 panel it beats; substations cost little for megawatts. Diesel
generators give half the power at half the fuel a second (the same energy a bucket).

Supply cables and busways carry `maskHeavyFeeder`; machines that only use power (`Feeders.refuses`) add
`maskRefusesFeeder` to their connection masks, and the two never connect. Motors are left out: they can be big loads.

## Fault indicators, shunt monitor, tap changers, Jade (testing.12)

- **Fault Indicator Pole** (`0x7B`/13): a third kind of `SectionalizerElement` (`indicator = true`), whose contact never
  opens. A current past twice its 20 A rating latches `faultSeen` at once (alarm `fault_passed`); it resets after the
  supply side has been above 80 % of 12.8 kV without a fault for 30 s, by hand (empty hand) or by computer (`reset`).
  Its computer `state` is `fault` while flagged, which the grid map (`GridMap.Kind.INDICATOR`) shows blinking. Model
  `polefaultindicator` (parts `body`, `lens`, `lamp`) from `script/expansion_models.py`.
- **Battery Shunt Monitor** (`0x56`/2, `sixnode/panelmeter/BatteryShunt.kt`): a 1 mΩ shunt front to back, a state of
  charge signal on the left. Every 2 s it finds its bank with `BatteryCellSource.cellsOnCircuitOf` (each cell source
  now knows its `BatteryProcess`); state of charge is Σ Q·Q_nominal over Σ life·Q_nominal (coulombs, not energy), the
  power is the bank's own Σ u·I (so it is right in either line), and it counts energy in and out per game day.
- **On-load tap changers** (`SubstationElement`): ±8 taps of 1.25 %; the ratio is nominal × (1 + 1.25 % tap) for a
  distribution substation and nominal ÷ it for a step-up one, so a tap up always raises the side fed. Automatic (the
  default) moves a tap every 5 s while that side is outside ±1.5 % of nominal, only with both breakers closed and the
  side above half its voltage. GUI and computer (`setTap`, `setTapAuto`) set it by hand. Saved as `tap`, `tapAuto`.
- **Why is this off** (`integration/WhyOff.kt`): elements register their components and loads in `SimOwners` when
  they connect. From a part without a source of its own it walks its circuit (closed components, up to 4000 states):
  a running source (a voltage or current source whose owner gives no `OffReason`) means it is on; else it names the
  first open component (≥ 1 MΩ) with a live far side, or a stopped source, by name, place and reason (`OffReason`, or
  the element's Jade "State" line). An open `ElectricalConnection` is blamed on the side with the higher series
  resistance (a vented battery, a BMS). Voltage alone does not tell: a line beyond an open breaker with nothing on it
  floats at the live side's voltage.
- **Voltage drop** (`integration/VoltageDrop.kt`): on power cables, the drop below the system voltage the line is
  within -30 %/+15 % of (50, 200, 800, 3200, 12.8k, 51.2k), and I·2Rs a block; orange past 5 %.
- Removed: the Jade power graph (`PowerHistory`). Battery containers have no addon slot (their inventory is empty);
  their screen still says the BMS is built in.

## Cable spools

`CableSpoolDescriptor` (`item/CableSpool.kt`) is shared item 121:16 in `sharedItemStackOne`: one to a stack, since what
it holds is on the stack (custom data `cable`, the cable's item id, and `metres`; its paint under `CableColour.KEY`).
Placed cable is the ordinary cable, so nothing in a world depends on spools. The descriptor hooks added to
`GenericItemUsingDamageDescriptor` (`displayName`, `barWidth`, `clickedOnSlot`, `clickedWith`) are forwarded by
`SharedDescriptorItem` and work like the bundle's. `CableSpool.onPickup` (an `ItemEntityPickupEvent.Pre` handler)
winds picked-up cable onto spools of its kind; `Player.totalItemsCarried` and `removeMultipleItems` count spools, so
poles take lines from them. Machine slots still take loose cable: transformer windings count cables as turns.

## Cable sizes and feeders

Every power cable is a multiple of the cable of its voltage, in copper, current and cost, at the same drop at its
rating (`electricalNominalPowerDropFactor`), so its resistance is the cable's divided by the multiple: light 1/2,
heavy 2 (`ElectricalCableDescriptor.size` -1 and 1; six-node cables 32:5-6, 9-10, 13-14 and 17-18), supply cables
`SixNodeRegistration.SUPPLY_FACTOR` (4) and busways `BUSWAY_FACTOR` (32). Their recipes take as many cables
(`feedersCostTheirCopper` checks it). `Feeders.refuses` keeps heavy feeders off machines that only use power and off
plain power cables, current cables, bundles and conduits (any `ElectricalCableElement` that is not a feeder or a signal
cable); anything else joins them. Substations smooth the current their relays and oil model see over
`SubstationElement.INRUSH_FILTER` (0.1 s), so energising a line does not trip them.

## Machine rebalance

Every machine's ports are sized to a cable class (see the cable sizes above), and `everyMachineHasACableForItsCurrent`
checks the panel inputs of the MPPT controller and solar inverters too.

- Battery containers: `TransparentNodeRegistration` gives each the energy of 27 cells times 1.1 (`bank`), over a time
  at full power set by chemistry: nickel-cadmium 6 minutes, LiFePO4 10, lithium-ion 16, lead-acid 20
  (`containersDischargeByChemistry`).
- Solar: panel inputs up to 600 V (the 50 V MPPT controller 300 V), with about 1.2 times the output in panels at
  their working voltage (`panelInputsReachTheirOutput` checks every inverter can reach its output from strings of
  monocrystalline panels at their maximum power point); string combiner boxes 8 A a string. The central inverter is
  60 kW, two inputs of 77 A.
- Recombiner box (73:6): a `StringCombinerDescriptor` with four inputs and `wide`, two blocks wide (a ghost block to
  its right). Inputs 1 and 2 are the left and back of its block; inputs 3 and 4 the back and right of the ghost block,
  as ghost ports keyed (right, Down) and (right, Left), which no cable reaches on its own block. Out on an 800V busway
  at its front. Model built by `script/blender_models/recombiner.py`; its icon is `textures/block/recombinerbox.png`.
- Generator sets: `GeneratorSetDescriptor.efficiency` multiplies the electricity from fuel (small 1, medium 13/12,
  large 7/6). The medium set (72:2) uses `model/gensetmedium`, the small set's model with a blue case and a 25 kW plate.
- Step-up substation: 400 kW.


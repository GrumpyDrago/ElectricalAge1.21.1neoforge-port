## Unreleased (after 2.0.0-testing.15)

- Sub-main cabinets and main distribution boards hang on a wall (placed on its face, or from the floor in front of
  it), at any height, no floor needed, and take their cables along the wall: the sub-main cabinet its feeder down onto
  its top and its ways left, right and down from its bottom; the main board its busway on the left and its feeder
  conduit on the right. Their glands are where those cables meet them. On the floor, a cable used to end beside them
- Unit substations: their glands at the floor, across the middle of each side, where a cable on the floor meets them;
  the corners no longer show through (the body is closed behind its doors)
- Hybrid inverters on a generator: they draw from the grid side as a resistance set for the nominal voltage, so they
  take less as a generator's voltage sags instead of more, and cut back at once to what the generator gives. A
  medium diesel set (25 kW) on an 800 V inverter no longer climbs to its peak and drops into an outage after ten
  seconds
- Hybrid inverters charge their battery no faster than the batteries on their battery side are rated for (Jade shows
  the charge limit), as their cells wear with the square of the current past it: an 800 V inverter charged a
  lead-acid container (5.3 kW) at up to 40 kW, wearing it some fifty times as fast as it should
- Breaker ratings: no breaker goes past what it feeds can take. A sub-main board's incomer goes up to its three ways
  together (240 A at 200 V, was 320 A), a main board's main breaker to its four lines (a busway's), and a unit
  substation's high voltage breaker to its rated power at its high voltage (80 A on the 200 V one, was 125 A; 50 A and
  160 A on the others). Boards placed in testing.15 may come back with their incoming breakers at another setting
- Batteries with a BMS (the containers, and batteries with the BMS addon) limit their own charging current to their
  rating, whatever charges them: a generator wired straight to a container, an inverter or the grid. Jade shows when
  the BMS is limiting
- The energy exporter has a direction: it takes Electrical Age power on its front (the face towards you when you
  place it) and gives FE out of its back to the machine there, and nowhere else. Placed against a machine, it feeds it.
  Exporters already in a world keep the front they were placed with
- The energy exporter has a model of its own, an oil cooled transformer of the industrial age: an iron tank on a skid
  with cooling tubes down its sides, white bushings with brass caps on its lid, a copper input plate on its front and
  an iron output plate with a lit amber window on its back. It can face any of the six directions

## 2.0.0-testing.15

- Solar panels keep the way they are placed: the 2x3 panels lie along their footprint facing any way (they were drawn
  facing one way whatever their footprint), and the 2x3 rotating panel is no longer always placed facing north. With
  a solar tracker every rotating panel follows the sun from east to west, whichever way it faces
- Busways show their paint on their joint packs and junction boxes, and painted cables say their colour in Jade
- Hybrid inverters charge their battery from a generator smaller than themselves: charging from the grid side starts
  from nothing and backs off while the voltage sags, instead of pulling the generator down until it tripped and the
  inverter dropped it as a dead grid. Jade shows what it charges from the grid
- Feeder crossover: two supply cables or busways, of any voltages, on one block without touching, straight across or
  each turning a corner. The Hub no longer takes supply cables or busways (feeders reached machines through it); in
  existing worlds a Hub holding one keeps it as a feeder's side, joined to no plain cable's
- 50V busway (32 kW), and heavy supply cables for 50, 200 and 800 V: twice a supply cable (8, 16 and 40 kW), two
  supply cables and a rubber, enough for a breaker box at its full output
- Sub-main boards for 50, 200 and 800 V: a feeder in through an incoming breaker (from a supply cable's current to a
  busway's; a padlock locks it off), three ways out, each with a breaker set up to a heavy supply cable's current.
  Their ways wait a moment on a short circuit and trip later on an overload than a breaker box's, the incomer later
  still, so a fault trips the breaker nearest it and leaves the others closed. Each comes hung on a wall (one block:
  the feeder in at the top, the ways out left, bottom and right) or as a cabinet two blocks tall standing against a
  wall (the feeder in on top, the ways out at its foot, leaving its upper block's sides free); crafted alone, one
  becomes the other
- Feeder conduits for 50, 200 and 800 V: four lines in one trunking, each a heavy supply cable's worth, the four a
  busway's (eight supply cables and a rubber). They join only other feeder conduits, main boards and sub-main boards;
  a sub-main board fed by one takes the line picked in its screen (Conduit line), so several boards share one run
- Main distribution boards for 50, 200 and 800 V: a cabinet two blocks tall against a wall, a busway in at its foot on
  the left through its main breaker (up to a busway's current), four breakers out on the four lines of a feeder conduit
  at its foot on the right. Its breakers are the slowest of all (lines 0.3 s on a short circuit, the main breaker 0.4 s),
  so the sub-main boards and breaker boxes below trip first
- Unit substations, one for each step down the ladder, named for their low side: 800V (3.2 kV to 800 V, 160 kW), 200V
  (800 to 200 V, 64 kW) and 50V (200 to 50 V, 32 kW). Two blocks wide and two tall, each is a high voltage breaker, a
  transformer whose tap changer holds its low voltage, and a main board of that voltage in one. At its foot, its high
  voltage in on the left (a busway or supply cable of that voltage), a busway out in front (from its low voltage bus,
  behind its main breaker) and a feeder conduit out on the right. Its oil heats with the load and trips the high
  voltage breaker when too hot

## 2.0.0-testing.14

- Battery containers give their energy at a rate set by their chemistry, as grid batteries are built; their energy is
  unchanged. Nickel-cadmium 13 kW for 6 minutes (short bursts, backup), LiFePO4 18 kW for 10 minutes, lithium-ion
  11 kW for 16 minutes (long storage), lead-acid 5.3 kW for 20 minutes (cheap, slow). Were 15, 22, 15 and 11 kW. The
  variants keep their multiples; the current oriented LiFePO4 and nickel-cadmium containers need a busway
- Solar: panel inputs take strings of up to 600 V (five monocrystalline panels in series; were 300 V), and every
  inverter can reach its output from its panels, with about 1.2 times it in panels at their working voltage, sized to
  the cables: the 200V grid-tie and off-grid inverters 4 kW from 10 A (were 5 kW from 40 A at 300 V), the 800V
  grid-tie one 10 kW from 25 A (were 6 kW), the 200V hybrid inverters 8 kW from 20 A (were 10 kW), the 800V ones 40 kW
  from 100 A (were 50 kW from 170 A). The MPPT charge controller takes 20 A at up to 300 V (was 40 A). String combiner
  boxes take one string per breaker, 8 A each (were 40 A), and give 24 A: a supply cable's worth. **In existing
  worlds, a combiner box carrying several strings per input now trips: give each string its own input or box**
- The central solar inverter gives 60 kW (was 100 kW, which took about 200 panels), from two inputs of 77 A at up to
  600 V: 120 panels in strings of five. Its 3.2 kV output fits a 3200V supply cable into a step-up substation
- Recombiner box: two blocks wide, four string combiner boxes in (24 A each, through their own breakers), one 800V
  busway out (up to 96 A), to bring a big solar farm into a central inverter's input
- Medium diesel generator set: 25 kW at 800 V, between the small and the large one, with a blue case. Each size gets
  more out of its fuel than the one below: the medium 8 % more than the small, the large 17 % more. The large set is
  now made from two medium ones
- The step-up substation is rated 400 kW, so a single 3200V busway carries all of it; up to five load a distribution
  substation (2 MW)
- Cable sizes: each voltage has a light cable (half the copper and current, twice the loss per block) and a heavy one
  (twice), next to the cable. A cable splits into two light ones and two light ones make one; two cables and a rubber
  make a heavy one. Tooltips show a cable's conductor size
- Rebalance of supply cables and busways: every cable now costs copper in proportion to what it carries, and loses
  the same share of its voltage at its rating, so a bigger cable is only more compact, not better. Supply cables
  carry four times the cable of their voltage (4, 8, 20 and 60 kW, were 8, 16, 40 and 120 kW) and cost four cables and
  a rubber (were two). Busways carry eight supply cables' worth (64, 160 and 480 kW, were 50 kW, 250 kW and 1 MW) and
  cost eight supply cables and an iron plate. **In existing worlds, check machines on supply cables and busways: one
  carrying more than its new rating (1.2 times it) overheats.** The central solar inverter's output now
  needs a busway; a breaker box's supply cable carries half of all its lines at full load
- Supply cables and busways are feeders: they no longer join plain cables (nor current cables, bundles or conduits),
  only batteries, generators, inverters, transformers, substations, breaker boxes, switchgear, ground cables and each
  other. **In existing worlds, a supply cable or busway that ran into a plain cable is cut off there: put a breaker
  box, breaker, relay or switch between them**
- Substations' protection ignores the surge of switching a line or transformer on (inrush restraint), so a lightly
  rated one no longer trips or overheats as it is energised
- Wire cutter: has its icon (it showed a barrier)
- Machines, cables and parts can be placed against any full, solid face: top and double slabs, upside-down stairs and
  glass too (were full opaque blocks only). Not bottom slabs, which they would float over
- The diesel generator sets, hybrid and central inverters and string combiner box are in the Power Electronics tab, and
  the panel meters and battery shunt monitor in Signal Processing (they were among the ores and materials)
- Cable spool: holds 256 m of one cable in a slot. Click cable onto it to wind it on (an empty spool takes any
  cable), right-click it onto an empty slot to take a stack off, and use it to lay its cable a metre a block. The
  cable router lays from a spool in the other hand, poles take their lines from spools and the wire cutter winds
  cut lines back on. Cable of its kind that the player picks up winds back onto it, the rest goes in the inventory.
  Its colour is picked as for cable (sneak and scroll). Crafted from two planks and an iron ingot
- Rebalance: cell packs are nine batteries in a 3x3 (were six), and battery containers take three (were four), so
  they are made of 27 cells and worth them and a tenth more (were three times): the LiFePO4 one 22 kW and 3 kWh (was
  54 kW and 7.2 kWh), lead-acid 11 kW, nickel-cadmium and lithium-ion 15 kW. Only the current oriented LiFePO4
  container still needs a busway

## 2.0.0-testing.13

- New models for the expansion's parts and machines: breaker boxes (with their voltage on the door), power conduits,
  busways, generator sets, the battery container, the inverters, the string combiner box, the SCADA monitor and
  transmitter, the recloser, fuse cutout and fault indicator poles, the panel voltmeter and ammeter, the battery
  shunt monitor and the substations
- The protection relay, transfer switch, MPPT charge controller and solar inverters look like DIN rail switchgear:
  the relay's breaker toggle flips up when closed, the transfer switch's handle points at I, 0 or II
- Working screens: generator sets show their state, voltage, power and fuel; the battery container its charge, what
  it is doing and its power; the inverters the grid, the sun, their output, the battery and today's energy; the
  substations each side's voltage, the power, the tap and the oil temperature. The battery shunt monitor shows the
  bank's charge and power, the MPPT controller and solar inverters their output, the transfer switch its mode
- Wall-mounted parts hang the right way up; the protection relay was upside down on walls
- The oscilloscope's screen is on its left, its knobs and probe jacks on its right, and its trace runs to the right

## 2.0.0-testing.12

- Guide: the wiki's example builds, from the 50 V starter build to a turbine power station, auto miner, power lines
  and a renewable power station, with their numbers fitted to this version
- Guide: longer descriptions from the wiki for about 190 of the older items, from cables and relays to logic chips,
  the signal processor and the computer probe
- Fault indicator pole: flashes once a fault current has passed it, so the fault is beyond the last one flashing;
  shown on the grid map, reset by itself once the line is back on, or by hand
- Battery shunt monitor: in a bank's + or - line, it shows the state of charge, current, power, time to empty or full
  and energy in and out today, and gives the state of charge as a signal
- Substations have on-load tap changers: ±10 % in 16 taps, holding the voltage they feed within 1.5 % by themselves,
  or set by hand in their screen or by computer
- Jade says why a part or machine is off: the open breaker, switch, fuse or relay between it and a live line, or the
  stopped generator or battery, with where it is
- Jade shows the voltage drop on cables, below their system voltage and per block, in orange past 5 %
- Removed the little power graph from Jade
- Battery containers no longer show an addon slot: their screen says their BMS is built in
- Diesel generator sets charge batteries: asked for more than their rating (as a battery below their voltage asks),
  they give 130 % for five seconds and then their rating, instead of tripping after five seconds. They trip when the
  voltage collapses: below 85 % for five seconds, or a short circuit within half a second (a dead short used to hold
  them at a few volts forever)
- Generator sets have an automatic controller (the default): with a battery on their line they charge it, at their
  rating up to 108 % of their voltage and then holding that; when it is full they stop and stand by, and when it runs
  low they start again. Without a battery they hold their voltage. Set by hand (90 to 110 %) in their screen or by
  computer (`setVoltage`, `setAuto`), they hold what they are set to
- Jade says when a battery is wired on one side only: batteries float, so their - side needs a ground cable for a
  generator to charge them

## 2.0.0-testing.11

- Life oriented batteries (the classic one and every chemistry and container variant) no longer wear out: the usual
  battery aging ignored that they should not, and venting took life from them too. Worn ones in older worlds get
  their life back when loaded
- The battery management system is now a battery addon: put it in the new addon slot of a battery's GUI and the
  battery cuts itself off when flat, stops charging when full and opens on a short circuit, by itself. It can no
  longer be placed as a part; ones already placed keep working
- Parts that may only go in some places (the wind sensor on walls, the tree resin collector on logs, ...) were only
  checked on the client, so a server still placed them anywhere; the server checks them too now

## 2.0.0-testing.10

- Rebalance: battery containers take four cell packs, one for each block, and are worth three times their cells (the
  LiFePO4 one 54 kW and 7.2 kWh, was 100 kW and 20 kWh); lithium-ion and LiFePO4 batteries take an advanced chip; the 200V hybrid inverter takes one grid-tie
  inverter, the 800V one alloy plates and a second machine block; the monocrystalline panel is an upgrade of a 2x3
  panel; substations take arc metal and machine blocks; diesel generators give half the power (10 and 60 kW) and burn
  half the fuel
- Supply cables and busways no longer join machines that only use power (furnaces, macerators, lamps, sockets...)
- Battery containers: capacity, current and life oriented variants of lead-acid, nickel-cadmium and lithium-ion too,
  with their cell packs
- Busways (200V, 800V and 3200V: 50 kW, 250 kW and 1 MW) for what a supply cable cannot carry: battery containers,
  the 800V hybrid inverters, the panel strings of the big inverters and combiner outputs
- A game test checks that every battery, generator set and inverter has a cable for its rated current
- Step-up substations have nine feeder bays for 3200V supply cables (the front and both sides), so they reach their
  1 MW; before, one cable limited them to about 120 kW
- Conduits: the colour band of a side no longer flickers against the cable joining there; shift-click in the
  conduit screen goes back a colour
- Cable colours: sneak and scroll with cables in hand to pick the colour they are placed in
- Achievements: an Electrical Age advancement tab (wired house, first trip, black start, off the grid, grid storage,
  long distance, control room, solar farm, safety third and more)
- `/eln perf`: tick times, the heaviest circuits (matrix size and rebuilds a second, and where), the most common
  machines and the busiest chunks, for pack admins
- JEI: how-to pages for the label gun, cable router, wire cutter, grid map, cell packs, hybrid and wall inverters,
  combiner box, conduits, generator sets and panel meters; JEI is now loaded in the development runs
- Chunk-safe: SCADA monitors show devices in unloaded chunks as offline, not stale or gone; alarms of machines just
  loaded from the save are held back for 5 seconds, so loading a world does not set them off

## 2.0.0-testing.9

- Label gun: type a label (use it in the air), print it on any part or machine for a sheet of paper; shown in Jade,
  SCADA and the grid map
- Wiring overlay: holding a cable, the ports nearby light up in their colours
- Circuit highlight: sneak and use a cable with an empty hand to outline its whole circuit
- Wire cutter: cuts a grid line (or all of a pole's) without breaking the poles, and gives the cable back
- Cable router: sneak and use it in the air to take back its last run
- Config copy tool: bulk mode (sneak, use in the air) pastes to every part of the same kind within 8 blocks; breaker
  boxes, relays, inverters, charge controllers and panel meters can be copied
- Breaker boxes: circuits can be named, and switch themselves on and off at set hours
- Notifications of the trips and alarms of what you placed (`/eln notify on|off`)
- Jade: a graph of the last minute of power for batteries, generators and inverters
- Wind farms: turbines turn into the wind, which now has a direction that wanders; turbines downwind lose wind in the
  wakes of those upwind
- String combiner box for solar farms: three strings in, one out, a breaker each, tripping on overcurrent or reverse
  current
- Distinct sounds for breaker boxes, relays, BMS, transfer switches, reclosers, cutouts, substations and combiner boxes
- Self-check at start, and `/eln check [fix]`: lost ghost blocks put back, left-over ghost blocks removed, overfull
  stacks fixed
- `/eln` commands that need no permission (like `notify`) work for every player

## 2.0.0-testing.8

- Energy exporter: draws only what the machines it feeds take (an AE2 network, a Refined Storage controller, anything
  with FE), within a power limit set in its screen, which shows what it draws and feeds; config for its most and its
  starting limit
- Load hum: transformers, substations and DC/DC converters hum as soon as they are energised, louder and higher with
  load; inverters whine
- Animated breaker boxes: handles swing (and drop to the middle when tripped), and a door opens while the box is used
- Placement preview: an outline of the blocks a big machine will take, green if it fits, red with the reason if not
- Cable router: finds the shortest way along surfaces, up and down walls, round corners and over obstacles
- Panel voltmeter and ammeter, with swinging needles and five ranges each

## 2.0.0-testing.7

- Fixed: machines lost their output every second item (electrical furnace, macerator, compressor, plate machine,
  magnetizer, arc furnace and the rolling shaft machines; the auto miner its pipes). Old code grew a stack with a
  negative "decrease", which on 1.21 emptied the slot; inventories now grow the stack, and a stack used up in place
  counts as an empty slot
- Fixed: machine outputs respect the item's own stack size, and the stack machine no longer writes to the log every
  tick
- Battery containers for lead-acid, nickel-cadmium and lithium-ion, and capacity, current and life oriented LiFePO4
  ones, all at 800 V
- Every battery and container is checked to stay under its limit at its rated power without cooling; Jade suggests
  water or ice when one runs warm
- The grid map can be found again: it had taken the Wireless Analyser's id, and was hidden by it
- Two items on the same id now stop the game at start, instead of one hiding the other
- Battery containers are expensive: six batteries make a cell pack (a crafting part), three cell packs a container
- Hybrid inverters, 200 V 10 kW and 800 V 50 kW: panels, a battery, the grid and the loads in one block, with backup,
  self-use and export modes; they run the loads through an outage on their own, and ask for a generator over a
  wireless channel when the battery runs low
- Hybrid inverters stand two blocks high; wall hybrid inverters hang on a wall: battery at the front of the bottom
  block, grid on top, panels and loads at the sides of the top block
- Diesel generator sets burn their fuel several times faster: their tank held many times what it said, and solid fuel
  gave 300 times what the mod's furnaces get from it (`machines.generatorSet.fuelConsumptionFactor` in the config)
- Power conduits (50, 200 and 800 V) replace the power bundle cables: eight lines in one pipe, and where it meets a
  machine or a cable, its screen picks the line that side joins; bundles craft into conduits
- Machines and parts with several cables have coloured port tabs, the same colours everywhere, and Jade lists their
  ports and whether each has a cable
- Machines can take cables on their ghost blocks (the wall hybrid inverter's top block)
- Central solar inverter: two panel inputs, 100 kW into 3.2 kV, for solar farms
- Grid-tie inverters back off as the grid voltage rises (volt-watt), can be stopped from SCADA (Export) and computers,
  and count what they produced today

## 2.0.0-testing.6

- Diesel generator sets, 800 V 20 kW and 3.2 kV 120 kW: liquid or solid fuel, start by hand, signal, SCADA or
  computer, overload trip; for standby power and black starts
- Battery container: an 800 V, 100 kW LiFePO4 bank with liquid cooling and a battery management system built in
- Batteries cool faster with water or ice next to them
- Grid-tie solar inverters (200 and 800 V, with anti-islanding) and an off-grid one (200 V)
- Recloser and fuse cutout poles for distribution lines, with a hook stick and spare fuses
- Grid map: the grid within 512 blocks from above, with what has tripped
- Cable router: lays a run of cable along the floor in one go
- Warning signs: high voltage, arc flash, authorized personnel only, lockout
- CC: Tweaked: `eln_alarm` events for trips, blown fuses, vented batteries and overloads; SCADA starts and stops
  generators
- Guide: example builds, and pages for all of these
- Faster with big grids: bundle cables and SCADA transmitters no longer search the whole world or network over and
  over
- A cut-off battery (vented, or by a BMS) no longer heats itself absurdly for a moment

## 2.0.0-testing.5

- SCADA: a monitor that shows up to 16 devices with their readings and alarms and switches their breakers, a linker to
  put devices on it, and wireless transmitters that report the devices near them on a channel
- Guidebook, with GuideME installed (optional): the basics, batteries, protection, breaker boxes, the grid, solar and
  wind, instruments, computers and SCADA. Crafted from a book and a copper ingot.
- Padlocks now also work on substations
- The guidebook lists every item of the mod, by creative tab, with its picture and description
- Capacity (half the voltage, twice the energy), voltage (twice the voltage), current (twice the power, half the
  energy) and life oriented (no wear) variants of the four chemistry batteries; the MPPT controller recognises a
  single 25 V capacity oriented battery
- Battery life shows two decimals (##.##%), in the battery's screen too; on the SCADA monitor a battery shows its life and charge on one line,
  and its temperature, instead of its chemistry, which its name already gives
- Grid lines are easier to link: click anywhere on a pole, tower, substation or converter; each line goes to the side
  of its voltage by itself, and linking two different voltages (a tower to a utility pole) is refused with a hint

## 2.0.0-testing.4

- Batteries no longer explode: overheated or overcharged, they vent, cutting themselves off, glowing red and smoking,
  and lose a tenth of their life. A bucket of water used on one cools it and brings it back.
- Breaker boxes have eight circuits instead of sixteen; their lines are black, red, orange, yellow, green, blue, purple
  and white
- The 600 V breaker box and bundle are now for 800 V, the voltage of the machines; the others are named 50V and 200V
- Each line is made for what the cable of its voltage carries (20 A at 50 V, 10 A at 200 V, 6.25 A at 800 V), and the
  breaker ratings follow
- Supply cables for 50, 200 and 800 V, which carry a whole breaker box
- Lockout padlock: locks breakers, switches, protection devices and breaker boxes open until every lock is off
- CC: Tweaked: every block is an `eln` peripheral; read any part, and switch breakers, relays and transfer switches
- Grid tiers: T2 transmission towers carry 40 A at 51.2 kV (about 2 MW), T1 utility poles 20 A at 12.8 kV. Utility
  poles used to take 51.2 kV: lines above about 16.6 kV on them now burn them.
- Substations: step-up (3.2 kV to 51.2 kV, 1 MW) and distribution (51.2 kV to 12.8 kV, 2 MW), with protected breakers
  on both sides, transformer overheat and overvoltage trips, lockout and computer control
- 3200V supply cable, for the step-up substation
- The Grid DC-DC Converter takes 51.2 kV, as the towers do, instead of 120 kV
- A sound or update reaching a player without the mod (a fake player of another mod) no longer crashes the server

## 2.0.0-testing.3

- Breaker box: sixteen circuit breakers (type B, 2 to 20 A) feeding the sixteen lines of a power bundle cable
- Breakers of the breaker box trip within five seconds on any overload
- 50 V and 600 V breaker boxes, with 50 V and 600 V power bundle cables
- Power bundle cable: sixteen circuits in one cable; painted power cables join the line of their color, and machines
  do not connect to it. Fed by a breaker box it does not overheat; used without one, its lines share their heat
- Arc flash: breakers, switches and relays that open on a short circuit flash, burning and blinding those close by.
  Within their rating they only spark. It can be turned off in the config.
- Batteries no longer overheat and explode near their rated power. Their heat limits counted from 0 °C while the
  ambient temperature of the biome is added on top; they are now made to work at full power in up to 35 °C ambient.
- `/eln icons symbols` showed the items instead of the symbols, and `/eln icons items` the symbols

## 2.0.0-testing.2

- The MPPT charge controller now charges real batteries. Its right side is a common negative for the − of the panels
  and the battery; before, the controller had nowhere to take the current back from batteries that are not grounded.
- Its charge voltage is automatic by default: it finds how many 50 V batteries are in series and charges each to 54 V.
  Before, it stopped at 52.5 V, which was too low for anything but a single battery. It also takes up to 300 V in, so
  two monocrystalline panels can be put in series.
- Batteries of the new chemistries no longer age while unused. Like the other batteries, they wear only with use; heat
  and the state of charge make use wear them faster.

## 2.0.0-testing.1

A test build of new parts, on the `expansion-testing` branch. See [expansion-testing.md](expansion-testing.md) for how
they work. They are new items, so worlds from 2.0.0-alpha.6 keep working. They are still being tested, though, so back
up worlds you care about.

- Overcurrent protection relay with IEC inverse-time curves, an instantaneous trip and auto-reclose
- Battery management system: low and high voltage cutoffs and overcurrent protection
- Automatic transfer switch for backup power; with a battery and a charger it makes a UPS
- Lead-acid, nickel-cadmium, lithium-ion and LiFePO4 batteries, with their own voltage curves, temperature effects and
  wear, and thermal runaway for lithium-ion
- Monocrystalline solar panel with a real current-voltage curve
- Permanent-magnet wind turbine with rotor aerodynamics and blade pitch control
- MPPT charge controller, which finds the maximum power point of panels and turbines
- Two-channel oscilloscope
- Thermal camera, which shows how hot nearby parts are

## 2.0.0-alpha.6

Now made from release 1.24.8 of Electrical Age (commit 46ab422d). The earlier alphas were made from newer, unfinished code.

**Back up your worlds:** in worlds from earlier alphas, AWG cables, wire machines, the 12 to 480 V machines and the other parts listed below disappear, and some placed parts may turn into others.

- Not in this version: AWG cables and the wire machines, turbine blades, the 12 to 480 V machines, regulator chips, the Falstad importer and other things from after 1.24.8
- Has what the alphas brought for 1.21.1: Jade, JEI, CC: Tweaked, fuels and tags of other mods, raw ores, pipes taking tree resin, and the recipes of the fabricator, weather sensor, polarized machines, electric minecart and overhead lines
- Keeps later fixes: the clutch, meters on blocks without readings, large turbines breaking when a world is loaded
- Fixes lamps and solar panels at negative coordinates, which looked at the block next to the right one
- Settings are kept apart from those of the 2.0.0 alphas, in `config/eln/eln-1.24.json`
- Poles, transmission towers, the grid DC-DC converter, clutch plates and the clutch pin have names in every language
- Heat watchdogs look the ambient temperature up once a second unless they are close to their limits; with 10,000 parts a tick takes about a third less time
- Lamps that stay dark no longer look for where their light goes every tick
- Bulbs wear out once a second instead of every tick, so their stacks are not sent to players all the time

## 2.0.0-alpha.5

- Adds recipes for the wire roller, insulator and combiner, the roller wheels and wire snips. Without them nothing that needs AWG wire could be made in survival: breakers, fuses, relays, switches, small solar panels, the wind turbine and battery chargers
- Adds recipes for the fabricator, silicon wafers, the electrical weather sensor, the polarized shaft motor and generator, the electric minecart and overhead lines
- Hoppers, item pipes and importers of other mods take tree resin out of the collector, in whole pieces as a right click does
- Jade shows what components and machines are, instead of "Electrical Component", "Electrical Machine" and "Machine Part"
- Jade shows how much tree resin is in the collector, and no more lines without a value
- Picking a covered component picks the cover where there is nothing behind it

## 2.0.0-alpha.4

- Engines, turbines and the fuel heat furnace take the fuels of all mods: the same fuel from several mods, and fuels known by tags such as `c:diesel` or by other names
- Gas turbines, fuel generators and the radial motor take refined diesel fuels
- Pipes can fill fuel generators
- Fixes fuel generators that only took more fuel when empty, after the world was loaded again
- Canisters that hold more than a bucket keep the rest when filling a fuel generator

## 2.0.0-alpha.3

- JEI shows what the machines can do: macerators, plate machines, compressors, magnetizers, the arc furnace, the fabricator and the wire machines
- JEI lists the electrical furnace with the smelting recipes and the stone heat furnace with the fuels; clicking the progress arrow of a machine shows its recipes
- Fixes the macerator and the arc furnace taking one ore for another, such as iron ore for coal ore
- Macerators and the arc furnace take raw copper, iron, gold and lead, and make the same of them as of the ores; the macerator also takes raw cinnabar
- Looks for updates every time a world is loaded or a server joined, not just the first time after starting the game

## 2.0.0-alpha.2

Fixes since 2.0.0-alpha.1:

- Fixes item icons that were invisible in inventories, the hotbar and the creative tabs with AcceleratedRendering (as in All the Mods 10)
- Icons are ordinary item models now, so mods that change how items are drawn treat them like any other item; cable lengths, breaker ratings and charge bars are drawn on top as decorations
- What Electrical Age still draws itself in inventories can no longer be painted over by things drawn later
- Fixes the icons of the wire roller, combiner and insulator, which were about one pixel big
- Fixes the icons of the old power capacitor and power inductor blocks, which were empty
- Brush icons can be drawn when no world is loaded

## 2.0.0-alpha.1

- Ported to Minecraft 1.21.1 and NeoForge, see [neoforge-port.md](neoforge-port.md)
- Every component is an item of its own
- IC2 and OpenComputers support removed, Waila replaced by Jade, RF replaced by FE
- Fixes the solver: current sources, solar panels and capacitors that share a node no longer overwrite each other
- Fixes current sources that kept feeding a circuit after they were removed
- Fixes a crash with cables that end at ground, and one with brushes that were not crafted
- Fixes contents being duplicated by breaking something while its GUI is open
- Nodes can only be controlled by players next to them
- Much less work for the server in big bases, and for the client where there are big models

## 1.16.14

- Fixes the steam generation taking place when the temperature is not high enough for steam
- Fixes power being misinterpreted by cables

## 1.16.13

- Fixes negative thermal power not causing negative temperatures
- Adds tooltip to thermal cables, showing minimum temperature

## 1.16.12

- Heat exchanger crafting
- Creative current sources
- other bugs fixed

## 1.16.11

### Adds:

- Alternative recipe to make iron cables when your mods conflict

### Changes:

- Less explody poles by reducing current inrushes (protip: aparently buggy)

## 1.16.10

### Adds:

- Thermal Heat Exchanger

### Changes:

- DC/DC now uses copper cables, and reverse bug is fixed
- Performance imporvements in the MNA
- Slight thermal system changes

The thermal heat exchanger can be currently used for two things:

- Convert back and forth between ic2hotcoolant and ic2coolant and Eln heat
- Convert water into (ic2)steam (10x steam per water)

The thermal heat exchanger requires a signal input on the far side from the heat input. The fluids must flow from bottom to top of the exchanger.

The exchanger must be placed on the ground before the bottom pipes are connected. The exchanger will not move fluids on it's own, so you will need to pull the fluids out of the internal tank at the top.

## 1.16.9

### Adds:

- Rotary motor has an item texture now!

### Changes:

- vDC/DC has new textures in GUI and on device
- DC/DC code rewritten in Kotlin, expect less bugs
- en_US language file has updated
- DC/DC no longer accepts rubber based cables, and doesn't have voltage limits anymore!

## 1.16.8

### Fixes:

- Lighting bug with lamp supplies and such

## 1.16.7

### Fixes:

- T1 power poles can now handle 51.2kV like the T2 poles (since why not)

### Added:

- Rotary motor - takes 24mB/t of fuel

It is best to let the rotary motor start up to full speed (you can use a shaft motor to speed this up) and then use a clutch to slowly introduce power into flywheels or an entire shaft network. It can provide a little over 50kW of power sustained, but it's not really designed for base power. Use steam turbines for best fuel efficiency.

Efficiency curve of the Rotary Motor:

![](https://user-images.githubusercontent.com/14130505/93027986-bc5d5700-f5de-11ea-8546-8da08c380b06.png)

Placement of the rotary motor is a little wonky due to the shaft location. Place a single block, and then place it on top of that block. Then, remove that block and profit. Signal input accepted on the front edge of the shaft motor, next to where the shaft is.

1[](https://user-images.githubusercontent.com/14130505/93028053-41487080-f5df-11ea-9fe8-beefbcd13141.png)

## 1.16.6

### Fixes:

- Lamps now properly connect to wires and lamp supplies
- Lamps no longer consume infinite current
- Lamps no longer cause certain lighting bugs
- Bulb life actually works now and ranges from 4 to 512 real-life hours
- `mod()` operator in the sigproc: takes two args and runs mod on them

## 1.16.5

### Fixes:

- The variable DC/DC converters no longer corrupt the world AND it now attempts to try and fix corrupted worlds. Neato!
- Null item stacks in devices that accepts items no longer crash the client and server (as accidentally introduced last version)

## 1.16.4

### Added:

- Christmas Trees
- Holiday Candles
- String lights
- Grinch mode
- Non-swinging variants of suspended lamps

### Fixes:

- Tooltip fixes on machines

### Bugs:

- The vDC/DC's *cannot* be placed next to one another or it will corrupt your world. If this happens, contact a developer to get your world fixed.

## 1.15.11

### Changed:

- vDC/DC converter now allows basic uninsulated copper cables to be used in the coils
- Haxorian balance patches...
    - Batteries last 1/4 of the time they used to
    - Machines can draw more power (and do things faster!)
    - Recycling old batteries is now less

## 1.15.8

### Adds:

- Variable DC/DC Converter - allows for much more flexible control over the voltage output.

You can boost or buck based on the orientation of the vDC/DC on the ground. One can use this block to create a stable output voltage on one side with some control circuitry.

The ratio range is from 1.0 to 0.1, the input signal is clamped to prevent too high of a voltage output.

Crafting the device is the same as a DC/DC except that there's a cheap chip between the copper cables.

## 1.15.7

Clutches don't allow NaN as an input anymore.

## 1.15.6

It says that we fixed NaN's around shafts, but that's a lie.

## 1.15.5

It apparently didn't fix anything.

## 1.15.4

### Changes:

- Mining pipes and alloy dust are a bit less grindy
- Updated version checker to include stat feature

### Bugfixes:

- Added matrix debugging information to WAILA
- Fixed autominer to use full chest
- Fixed creative flywheel throwing bug
- Cached important shaft variables

## 1.15.3 (LLv11.1)

### Added:

- Ability to cancel grid connections!

### Changed:

- Rebalancing of clutches and clutch plates

### Bugfixes:

- Datalogger rotations

## 1.15.2 (LLv11)

### Added:

- HV and VHV furnace heating cores for the electric furnace
- New Shaft objects!
    - Fixed shaft: does not rotate, can be used for additional braking power
    - Clutch: engage and disengages shafts at will!
- MNA state exporter for debugging
- Power sockets now work
- New build tools
- Updated version checker
- Much more build information
- `/eln version` command for build information ingame!
- You can now craft Nixie Tubes and Digital Displays!
- Haxorian Changes:
    - Arc furnace, arc clay, arc metal, creative cables, etc.
- Config copy tool: copies configs and items in and out of devices. Use shift right click to copy and right click to paste. Very useful!

### Changed:

- Various motor balance changes
- Shaft Hubs now do vertical!
- Turrets ignore invulnerability timer
- Updated developer list
- Modifications to Travis CI build system
- Updated contribution guide
- You can color displays and outlets
- Many crafting recipies modified

### Bugfixes:

- Msc fixes from upstream for build tools
- Single use batteries are now actually single use
- Texture fixes with thermal probe chip
- Wire ID fix from bad Haxorian changes

## -1.14.6 (LLv10)

### Added:

- microfarad support (and micro support for most other units)
- Portable capacitors and capacitor packs
- Nixie Tubes!
- Digital Displays!
- Dataloggers now support the "No Unit" `Unit` type, which shows just the numbers.

### Changed:

- Updatesd were made to the language files
- German language file
- Motor behavior is modified, less noise from shaft motors!
- The "Haxorian Balance Patch", which modifies the balance of armor, tools, and portable batteries.
- Electrical meter information about batteries on the ground is more useful

### Bugfixes:

- Fixed render glitches with biome colored blocks (grass, leaves) on SixNode
- Fixed Quartz not being able to be placed on SixNode as a cover (as well as other blocks)
- Rendering bugs with the printouts of displays are now fixed.

## -1.14.5 (LLv9)

### Added:

- Shaft motor: Create shaft power efficiently!
- Signal Bus Cable: Combine up to 16 signals in a single signal cable! Breakout of colors required, colored Signal Bus cables are NOT supported.

### Changed:

- Updates were made to the language file. Spelling mistakes, clarifications, and other fixes included

### Bugfixes:

- Brushes (for coloring wires) are fixed in Multiplayer servers
- Sound bug has been resolved, and a configruation option added. A value of 16 is generally good enough but some installations may need it as low as 6.
- Fixes to initial rendering bugs of Signal Bus cables in LLv8

### Removed:

- We removed the broken language file helper

## 1.14.2

### Bugfixes

- Fixed a world-destroying bug in the saving code, which only affected Windows.

  If you've been affected, see
  https://github.com/Electrical-Age/ElectricalAge/issues/673 for a possible
  recovery method.
  
- Typing /eln without a parameter will now list the commands.

## 1.14.1

### Features

- IC2 steam should now work in the steam turbine. You won't get distilled water back, mind you.

### Bugfixes

- Some debug-prints were not marked as debug, and could spam players under certain circumstances.

- The Sample-and-Hold chip had a single global sample across all chips.

## 1.14.0

![Fuel Heat Furnace](https://i.imgur.com/BaaoHiY.png)

This time you get a lot of small features, plus bugfixes.

Did you know? Heat turbines get dramatically less efficient if you don't run
them at prcisely the right temperature and voltage. This means that, although
they aren't bad when optimally used, actually doing so requires clever signal
processing. You should attempt to use the minimum number of heat turbines
possible at any given time.

But I know that most of us will keep building banks like this one.

You can find the download
[at Curseforge](https://minecraft.curseforge.com/projects/electrical-age), as
usual.

### Community spotlight

Nesze is [building a digital computer](https://puu.sh/tL65Y/ed5af7c4ee.png)
using signal processors...

We're looking forward to seeing the result.

---

There is an ongoing series of tutorials, to be found
[on the wiki](https://wiki.electrical-age.net/index.php?title=Examples), and
which now includes an embryonic power-pole tutorial.

As always, we will grant wiki editing access to anyone who shows up
[in gitter](https://gitter.im/Electrical-Age/Support) or
[on irc](https://qchat.rizon.net/?channels=electricalage) and asks.

### Features in this release

- WAILA support has been expanded to (nearly) all blocks. Enjoy!

- The transformer has been renamed and re-modelled. It's now called the DC-DC
  converter. This should reduce confusion.
  
- Added a NOT function to the signal processor.
  Use it as such, for example: "!(B*C)"

- Added a Fuel Heat Furnace.

  This works like the normal heat furnace, but can produce up to 25kW of
  heat. It burns heavy oils and gasolines, but not gases. If you're using a mod
  such as Immersive Engineering to fractionate your oil, then this is a great
  option for making the diesel oil useful.
  
  For gasoline, unless you're extremely careful, this will not be nearly as
  efficient as burning it in the gas turbine. Even if you *are* extremely
  careful, it still won't be quite as good. It is, however, excellent for
  running a bank of starter turbines.
  
- Completely rewrote the way we loop sounds.

  You'll notice this the moment you step into a turbine hall. Sounds are now
  looped client-side, which should prevent glitches from server lag, and
  pitch/volume are adjusted appropriately.
  
  There's a high chance of bugs in this code, though we think we've squashed the
  worst ones. If you notice anything broken, please tell us.
  
  We've also replaced some of the sound files.
  
- Added sound to the gas turbine, steam turbine and generators.

  Whooosh!
  
- Rebalanced the heating value of the various liquid fuels.

  In general they're all slightly increased, but some are far more so than
  others. You'll find that one bucket of gasoline lasts far longer than one
  bucket of ethanol, and additionally the power output of the gas turbine is
  capped by maximum *fluid throughput*, not kilowatt output. This means you'll
  need more gas turbines if you're burning a lesser fuel.
  
  The values used match real life, but the game-balance intent is to encourage
  using non-renewable fuel. Install Buildcraft! Make use of those oil wells! Two
  thousand buckets will last a while, almost certainly.
  
- Rebalanced the gas turbine efficiency curve.

  To make up for the above, the gas turbine must now be spun up to 650 rads/s
  before it will start working. The efficiency curve is tighter in general;
  you'll see about 85% efficiency at 900 rads/s, hopefully encouraging more
  complex builds.
  
  Mind you, 85% is still likely better than what you got before the fuel value
  rebalancing.
  
- You are now able to burn a few more fuel variants...

  Anything not already on the list is due to oversights. Take a look at
  [FuelRegistry.kt](https://github.com/Electrical-Age/ElectricalAge/blob/3e7db53eac084b4f2770139949630d01f72a8767/src/main/java/mods/eln/fluid/FuelRegistry.kt),
  check if your preferred fuel is there, and if not consider opening an issue or
  filing a pull request.
  
- Many items can now be auto-inserted into blocks by right-clicking them.

  Try it!

- New config option for oredicting chips. This is mostly useful for GregTech players.

- Added 2x3 solar panels.

  These panels have a footprint of 2x3 blocks, but a maximum power output of 8
  smaller panels, and a voltage of 100V. They exist in rotating and non-rotating
  variants. The overall intent is to encourage using them above the smaller
  panels, as server load is proportional to number of panels.
  
  We also replaced the solar panel icons. IMO the new ones should be easy to
  recognise.

- Changed the plate machine to take 1 ingot per plate, not 4.

  This is primarily because *that's what every single other mod does*. We added
  a config option in case you prefer the old behaviour, but why would you?
  
- Added a Sample and Hold chip.

  This has one analog and one digital input. It latches the analog input when
  given a signal on the digital input, outputting it until the next time it gets
  such a signal.
  
- Added recipes for the various analog chips.

  ...oops?
  
- The Auto-Miner can now output to any inventory, not just vanilla chests.

  Is this a bugfix or a feature?


### Known bugs

- The generators sometimes fail to pull very much power, preventing them from
  spinning up.
  
  We're on it. A workaround is to add a transformer between it and its power
  source, *set to "Isolated" mode*.
  
### Bugfixes

- Breaking the electrical power exporters by hand no longer destroys the block.

- Fixed a graphical glitch in the industrial data logger.

- Street lamps can no longer be placed on top of each other.

- Fixed a crash bug in the utility-pole code.

- Fixed a memory leak when Eln is run on (some) empty servers.

- Fixed the redstone-to-voltage converter not always updating when it should.

- Fixed thermal probes connecting to non-thermal cables.

- Fixed battery tooltip showing as J instead of kJ.

- Fixed middle-click not working for SixNode multiblocks.

- Also fixed WAILA not working properly, ditto.

- Steam turbines can now be built with iron instead of aluminum, if aluminum doesn't exist. This makes no sense.

- Machines now lose all progress if you change what they're doing. No more quick-compressed diamonds.

- Fixed fuses blowing simply from connecting them.

- Fixed NPE in the WAILA code for fire buzzers.

- Misc. typo fixes.

- Fixed the probable cause of Minecraft crashes sometimes destroying all placed Eln items.

  We still recommend taking backups, but I feel good about this one.

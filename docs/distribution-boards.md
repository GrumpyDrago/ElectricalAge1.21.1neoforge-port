# Main and sub-main distribution boards, and crossing busways

See "The agreed plan" at the end for what is being built and how far it has got. What follows it is the first
overview: how a main distribution board (MDB) and sub-main distribution boards (SMDBs) would
fit the cabling the mod has now, what already works, what is missing, and the options for crossing busways.

## What the cabling is today

| Tier | Part | Carries | Joins |
|---|---|---|---|
| Bulk feeder | Busway (200 V, 800 V, 3200 V) | 32 times the plain cable of its voltage (`BUSWAY_FACTOR`) | other feeders, and anything that does not refuse a feeder |
| Feeder | Supply cable (50 V to 3200 V) | 4 times the plain cable (`SUPPLY_FACTOR`) | the same |
| Final circuits | Breaker box (50, 200, 800 V) | one supply cable in, 8 lines out on a bundle or conduit, each line with a type B breaker (`BreakerBoxLogic`) | supply at the front, bundle at the back |
| | Power bundle / power conduit | 8 lines, each like the plain cable | breaker boxes, other bundles and conduits, and plain cables by colour (bundle) or by the line picked (conduit) |
| | Plain cables | 1 line | loads |

The rule that holds this together is in `Feeders.kt`: supply cables and busways carry `maskHeavyFeeder`, and machines
that only use power carry `maskRefusesFeeder`, so `NodeBase.compareConnectionMask` never joins a feeder straight to a
load. Power has to go through something that protects or switches it.

The sizes already line up as a hierarchy: **one busway carries exactly eight supply cables' worth**, and one supply
cable feeds a breaker box whose eight lines add up to twice what it carries (a 2:1 diversity, as real boards have).

What is missing is the step between them. Today a busway can only end in a single machine (a transformer, an inverter,
a battery) or split, by plain tees, into more busway or into supply cables with **no protection at the split**. The
only breakers are the breaker box's (sized for final circuits) and the string combiner's (for solar strings).

## The MDB

The board right after the transformer or the inverter bank.

- **In:** one busway (the incomer), through a main breaker (an air circuit breaker in real life).
- **Out:** up to eight feeders, each through its own moulded-case breaker (MCCB), on supply cables, or on busways for
  big outgoing feeds.
- **Size:** it needs about nine connections, and a transparent node only has one face per side, so it would be a
  multiblock: 2 wide by 2 tall against a wall, with `GhostPowerNode`s for the extra connection points. The solar panels
  (`groundNode`) and the recombiner box (a four-input ghost layout) already do this. The recombiner box is in fact an
  MDB run backwards: four inputs, each with a breaker, into one busway.
- **Simulation:** a bus load, and one `Resistor` per outgoing feeder that is closed (contact resistance) or open
  (very high), as the breaker box does now. That is nine or ten loads per board, which is no burden on the MNA solver.
- **Breakers:** `BreakerBoxLogic` already has a thermal curve, a magnetic trip and settable ratings. An MCCB needs:
  - ratings in the range of a supply cable (and of a busway for the incomer);
  - a **short-time delay** on the magnetic trip (0 to 0.4 s, settable), so that on a fault downstream the breaker
    box's breaker trips first and the MDB holds. This is *discrimination*, the main reason real MDBs exist, and the
    only real change to the logic. Without it a short on a final circuit trips everything up to the incomer at once;
  - trip, reset and lockout from the screen; `ArcFlash` is already used by the breaker box.
- **Feeder rule:** the incomer and outgoing sides should only take feeders. `getElectricalLoad(side, lrdu, mask)`
  sees the other side's mask, so the board can return `null` when `mask and maskHeavyFeeder == 0`. No change to
  `compareConnectionMask` is needed.
- **Extras that come almost for free:** `ComputerControllable` (open or close a feeder, read currents, as the breaker
  box and combiner do), `ElnAlarms` on a trip, a Waila line per feeder, and the Lockout Sign.

## The SMDB

The board at the far end of a feeder, in a building or on a floor, that feeds its breaker boxes.

- **In:** one supply cable or one busway. **Out:** four supply cables, each with an MCCB, to breaker boxes.
- One block with four outgoing sides plus the incomer fits without ghost blocks (back in, left, right, up and front
  out), so it is the simpler of the two.
- The breaker box stays as it is: it is the final distribution board. With the SMDB, the chain becomes
  **transformer, busway, MDB, supply cable, SMDB, supply cable, breaker box, bundle or conduit, load**, with a breaker
  at each step, each sized below the one upstream.

### Another way: a busway tap-off unit

Real plants often skip the SMDB and fit **plug-in tap-off units** along a busway run: a box on the duct with one MCCB
and one supply cable out. In the mod it would be a six node part placed on a busway's block (as the PowerConduit's
side pick works), or a busway variant with a tap. It is cheaper to build than an SMDB and suits long runs along a
factory, but it needs a busway in each place it is used.

### What does not work today, and why boards are needed

- A plain tee in a busway or supply cable has no protection: a fault on any branch is fed by the whole run.
- **The Hub got around the feeder rule (fixed).** Its slots took supply cables, and its sides carried no feeder bit,
  so supply cable, Hub, machine joined. Now its slots refuse feeders, a side with a plain cable refuses feeders as the
  plain cable does, and in worlds where a Hub already holds a supply cable that side is a feeder's side, and the Hub
  does not join it to a plain cable's side.
- Breaker box ratings stop at final circuit sizes, so a breaker box cannot stand in for an MDB.

### Ids

New parts must use free sub-ids, and must not move existing ones (`docs/id-mappings.md`). The MDB would sit with the
combiner boxes in `registerPowerInverters`, where sub-ids 0 to 6 are taken. The SMDB and
tap-off unit fit with the six node switchgear (`registerSwitchgear`, where 0 to 5 are taken).

## Crossing busways

### What works now

Cables on the six faces of one block join each other only across neighbouring faces (floor and wall, wall and wall)
and only when their colours match (`SixNode.connectJob`, then `compareConnectionMask`'s colour check). Opposite faces
(floor and ceiling, or two opposite walls) never touch.

1. **Floor and ceiling:** a busway on the floor of a block and one on its ceiling (the underside of the block above)
   pass through the same block without joining, at any colour. This needs a block above.
2. **Painted runs side by side:** since this change, a busway's paint shows on its joint packs and junction boxes, and
   in Waila. Two runs of different colours on neighbouring blocks, or on a floor and wall in the same block, do not
   join. The ones you want to join should share a colour.

### The Feeder Crossover (built)

Two feeders cannot share a face of one block, so the **Feeder Crossover** (`FeederCrossover.kt`, six node group
`0x53`, sub-id 13) carries two: a slot per line, each taking a supply cable or a busway of any voltage. A button in
its screen sets the routing: straight across (line 0 left to right, line 1 down to up), or each line turning 90
degrees (left to down and right to up, or left to up and right to down), kept in its NBT as `routing`. Each line has the resistance, heating and voltage rating of its feeder, and its sides
carry the feeder bit, with no colour care. It is drawn with the busway's duct for a busway and as a cable for a supply
cable, around its own housing (`feedercrossover` model): a box with a bridge carrying one line over the other and the
crossover symbol on it, smaller with only supply cables.

### Options

| Option | How | For | Against |
|---|---|---|---|
| **A. Busway crossover** (recommended) | A six node part per voltage: left and right is one line, down and up another, two loads with the busway's resistance, heating and voltage watchdog, and the feeder mask on all four sides. Drawn as one duct passing over the other in a raised bridge. | Same face, one block, looks right, keeps the feeder rule, can be painted per run | A new part with a model (Blender) and three new sub-ids |
| **B. Let the Hub take busways** | Add `BuswayDescriptor` to the Hub's slot classes | One line of code | The Hub draws thin cables, has no current or heat limit (its watchdog is commented out), and carries no feeder bit, so a busway through a Hub would feed machines. Not advisable unless the Hub is fixed first. |
| **C. Riser and drop** | Elbow pieces to take a run up a wall, across the ceiling and back down | Real practice | Possible today with plain busway on wall and ceiling faces; only needs nicer elbows |
| **D. Feeder Hub** | A Hub variant that only takes supply cables and busways, with the feeder mask and current limits | Covers mixed crossings (busway over supply cable) and reconnecting lines too | Has the Hub's screen and plain look; more work than A for the plain crossing |

Built: option A, taking supply cables as well as busways, so it covers mixed crossings (D) too, with one item.

## The agreed plan

One rule sizes everything: a **feeder conduit line** carries 8 plain cables' worth (a heavy supply cable), enough for a
breaker box at full output, and **four lines make one busway** of that voltage.

| Voltage | Supply cable | Heavy supply cable / conduit line | Breaker box at full output | Busway (4 lines) |
|---|---|---|---|---|
| 50 V | 4 kW | 8 kW (160 A) | 8 kW | 32 kW |
| 200 V | 8 kW | 16 kW (80 A) | 16 kW | 64 kW |
| 800 V | 20 kW | 40 kW (50 A) | 38.4 kW | 160 kW |

The chain: source, busway, MDB (main breaker, four outgoing breakers), feeder conduit (four lines), SMDB (one line
each), supply cable or heavy supply cable, breaker box. 3200 V stays a bulk tier, into a unit substation.

### Phase 1 (built)

- **50V Busway**: group `0x53`, sub-id 14. Model `busway50` (script/blender_models/busway.py).
- **Heavy supply cables** for 50, 200 and 800 V: `0x53`, sub-ids 18 to 20 (15 to 17 are kept for the feeder
  conduits). 8 times the plain cable, two supply cables and a rubber.
- **Sub-main boards** for 50, 200 and 800 V (`SubMainBoard.kt`), in two forms with the same logic
  (`SubMainBoardCore`), screen and settings (`SubMainBoards.spec`), crafted into each other by putting one alone in
  the grid:
  - **Hung on a wall**: six-node group `0x50`, sub-ids 6 to 8, models `smdb50`, `smdb`, `smdb800`. The feeder in at
    the top, three ways out on the left, at the bottom and on the right as you face it.
  - **Cabinet** two blocks tall, hung on a wall at any height (a wall behind it, no floor): transparent-node group
    `0x49`, sub-ids 7 to 9, models `smdbtall50`, `smdbtall`, `smdbtall800`. Its cables run along the wall: the feeder
    down onto the top of its upper block, the ways out of its lower block on the left and right and down from its
    bottom (cables on the wall's face in the blocks beside it, `alongWall`); its upper block's sides stay free.
  - The feeder comes in through an **incoming breaker**, settable from a supply cable's current to a busway's (set for
    a heavy supply cable's), padlockable; each way has a breaker set up to a heavy supply cable's current. All ports are
    feeders' sides.
  - Discrimination: `BreakerBoxLogic` takes an `instantDelay` and a `tripTimeScale`. The ways wait 0.1 s on a short
    circuit and their overload curve is twice as slow as a breaker box's; the incomer waits 0.2 s, three times as slow.

### Ratings

No breaker goes past what it feeds: a sub-main board's incomer up to its three ways' greatest together, a main
board's main breaker up to its four lines' (a busway), a unit substation's high voltage breaker up to its rated power
at its high voltage, its LV main breaker to it at its low voltage. The game test `boardRatingsAddUp` checks it.

| Board | Ways or lines, each | Incomer or main, up to | High voltage breaker, up to |
|---|---|---|---|
| 50 / 200 / 800 V sub-main | 160 / 80 / 50 A | 480 / 240 / 150 A | |
| 50 / 200 / 800 V main | 160 / 80 / 50 A | 640 / 320 / 200 A | |
| 50 / 200 / 800 V unit substation | 160 / 80 / 50 A | 640 / 320 / 200 A | 160 A at 200 V / 80 A at 800 V / 50 A at 3.2 kV |

### Phase 2 (built)

- **Feeder conduit** for 50, 200 and 800 V (`FeederConduit.kt`; `0x53`, sub-ids 15 to 17; models `feederconduit50`,
  `feederconduit`, `feederconduit800` from script/blender_models/feederconduit.py): four lines of a heavy supply cable
  each, drawn as a busway is. It joins only feeder conduits, MDBs and SMDBs, through a connection bit of its own
  (`FeederConduits.MASK`, bit 15). A connection joins line 1; the conduit joins lines 2 to 4 itself
  (`FeederConduits.connectOtherLines`) to the conduit or MDB at the other end. An SMDB taps one line: its feeder side
  carries `FeederConduits.TAP` (bit 23) and its line in the colour bits, which the conduit reads to hand it that line.
  The feeder rule (`Feeders`) does not count a conduit as a plain cable.
- **SMDB**: a conduit can feed it (wall board or cabinet); its screen's "Conduit line" button picks line 1 to 4.
- **MDB** for 50, 200 and 800 V (`MainBoard.kt`; transparent-node group `0x49`, sub-ids 10 to 12; models `mdb50`,
  `mdb`, `mdb800`): a cabinet two blocks tall hung on a wall, the same board core as the SMDB with four ways (the
  conduit's lines). A busway in along the wall on the left of its lower block through the main breaker (up to a
  busway's current), the feeder conduit out along the wall on the right. Delays are fixed, not settable as first planned: the lines wait 0.3 s on
  a short circuit with an overload curve four times as slow as a breaker box's, the main breaker 0.4 s and five times.
  The tripping order is breaker box, SMDB way, SMDB incomer, MDB line, MDB main breaker.

### Phase 3 (built)

- **Unit substations** (`UnitSubstation.kt`; transparent-node group `0x49`, sub-ids 13 to 15 for 800V, 200V and 50V;
  models `unitsubstation`, `unitsubstation200`, `unitsubstation50`, from `build_unit` in script/blender_models/smdb.py):
  one per step down the ladder (`UnitSubstationSpec`), named for its low side: 3200 to 800 V at 160 kW, 800 to 200 V
  at 64 kW, 200 to 50 V at 32 kW, each a busway of its low side. Two blocks wide (a ghost block to its right) and two
  tall, closed all round, so it may stand away from a wall. At its foot: a busway or supply cable of its high voltage in
  on the left of its left block; a busway of its low voltage out in front of it, straight from the low voltage bus behind the main breaker; the main board's four lines out on a feeder
  conduit on the right of its right block (a ghost port, as the recombiner box's). Inside: a high voltage breaker
  (`BreakerBoxLogic`, set for its rated current, 0.5 s and six times as slow: the last to trip), a 4:1 transformer
  (`TransformerInterSystemProcess`) with the step-up substation's tap changer (8 taps of 1.25 % either way, a tap every
  5 s while the low side is more than 1.5 % off its voltage) and oil heating (50 degrees above ambient at rated load, a trip
  of the high voltage breaker at 75, closed again under 40), then the main board's core of its low voltage
  (`MainBoards.spec`), its main breaker called the LV main breaker.

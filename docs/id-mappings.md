# ID Mappings

This document records the top-level registration group mappings used by the main item families.

For `sharedItem`, `sixNodeItem`, and `transparentNodeItem`, the final damage/identifier is:

```text
(group_id << 6) | sub_id
```

Since 1.21.1 every entry is registered as an item of its own, and the identifier is only used inside the mod: in saved nodes, in packets, and to look descriptors up.

The tables below are keyed by hexadecimal `group_id`. The first column and first row are hexadecimal lookups so a save/debug value can be located quickly.

`--` means the group is currently unused in that registry.

## Shared Item Groups

| Hex | `0` | `1` | `2` | `3` | `4` | `5` | `6` | `7` | `8` | `9` | `A` | `B` | `C` | `D` | `E` | `F` |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `0x0_` | `--` | Heating elements | `--` | Regulators | Lamps / bulbs | Protection items | Combustion chamber | Ferromagnetic cores | Ingots | Dusts | Electrical motors | Solar tracker | `--` | `--` | Meters | Electrical drills |
| `0x1_` | Ore scanner | Mining pipe | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x2_` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x3_` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x4_` | Tree resin / rubber | Raw cable materials | `--` | `--` | `--` | Arc materials | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x5_` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x6_` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | Brushes | Misc items | Electrical tools | Portable items | Fuel burner items | `--` | `--` | Basic items | Electric minecart items / wire tools |
| `0x7_` | `--` | `--` | `--` | `--` | `--` | `--` | Wire machine items | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |

## Six-Node Groups

| Hex | `0` | `1` | `2` | `3` | `4` | `5` | `6` | `7` | `8` | `9` | `A` | `B` | `C` | `D` | `E` | `F` |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `0x0_` | `--` | `--` | Ground | Electrical source | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x1_` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x2_` | Electrical cable | Current cable | Utility cables A | Utility cables B | Utility cables C | Utility cables D | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x3_` | Thermal cable | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x4_` | Lamp socket | Lamp supply | Battery charger | Power socket | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x5_` | Switchgear | MPPT charge controller | Oscilloscope | Power bundle cable | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | Wireless signal | Data logger | Electrical relay | Electrical gate source |
| `0x6_` | Passive components | Switches | Electrical manager | `--` | Electrical sensors | Thermal sensors | VU meters | Alarms | Environmental sensors | `--` | `--` | `--` | Electrical redstone | Electrical gates | `--` | `--` |
| `0x7_` | `--` | `--` | `--` | `--` | Tree resin collector | Six-node misc | Logic gates | `--` | `--` | `--` | `--` | `--` | Analog chips | Portable NaN | Current relays | `--` |

Notes:

- `0x22` through `0x25` are consumed by the utility cable allocator.
- `0x7E` is current relays.
- `0x7F` is the conduit/dev slot.

## Transparent-Node Groups

| Hex | `0` | `1` | `2` | `3` | `4` | `5` | `6` | `7` | `8` | `9` | `A` | `B` | `C` | `D` | `E` | `F` |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `0x0_` | `--` | Power components | Transformers | Heat furnace | Turbines | `--` | `--` | Electrical antenna | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x1_` | Batteries | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x2_` | `--` | `--` | Electrical furnace | Macerator | Arc furnace | Compressor | Magnetizer | Plate machine | `--` | `--` | `--` | Egg incubator | Auto miner | `--` | `--` | `--` |
| `0x3_` | Solar panel | Wind turbine | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x4_` | Thermal dissipators | Transparent misc | Turret | Fuel generator | Floodlight | Festive devices | Fabrication machines | Railroad | Wire processing machines | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x5_` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x6_` | Large rheostat (special registration) | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` | `--` |
| `0x7_` | `--` | `--` | `--` | `--` | `--` | Nixie tube (special registration) | `--` | `--` | `--` | `--` | `--` | Grid devices | `--` | `--` | `--` | `--` |

Notes:

- `0x60` (`96`) is used by `registerLargeRheostat()`.
- `0x75` (`117`) is used by `registerNixieTube()`.
- `0x7B` (`123`) is used by grid devices.

## Added on the expansion-testing branch

New sub ids only; no existing id moved.

| Registry | Group | Sub id | Item |
| --- | --- | --- | --- |
| `sharedItem` | `0x0E` meters | 3 | Thermal Camera |
| `sharedItem` | `0x0E` meters | 4 | Lockout Padlock |
| `sharedItem` | `0x0E` meters | 5 | SCADA Linker |
| `sharedItem` | `0x0E` meters | 6 | Hook Stick |
| `sharedItem` | `0x0E` meters | 7 | Cutout Fuse |
| `sharedItem` | `0x0E` meters | 10 | Grid Map (8 is the Wireless Analyser) |
| `sharedItem` | `0x0E` meters | 9 | Cable Router |
| `sharedItem` | `0x0E` meters | 11 | Wire Cutter |
| `sharedItem` | `0x0E` meters | 12 | Label Gun |
| `sixNodeItem` | `0x50` switchgear | 0 | Overcurrent Protection Relay |
| `sixNodeItem` | `0x50` switchgear | 1 | Battery Management System |
| `sixNodeItem` | `0x50` switchgear | 2 | Automatic Transfer Switch |
| `sixNodeItem` | `0x50` switchgear | 3 | 200V Breaker Box |
| `sixNodeItem` | `0x50` switchgear | 4 | 50V Breaker Box |
| `sixNodeItem` | `0x50` switchgear | 5 | 800V Breaker Box |
| `sixNodeItem` | `0x51` | 0 | MPPT Charge Controller |
| `sixNodeItem` | `0x51` | 1-3 | 200V Grid-Tie, 800V Grid-Tie and 200V Off-Grid Solar Inverters |
| `sixNodeItem` | `0x52` | 0 | Oscilloscope |
| `sixNodeItem` | `0x53` | 0 | 200V Power Bundle Cable |
| `sixNodeItem` | `0x53` | 1 | 800V Power Bundle Cable |
| `sixNodeItem` | `0x53` | 2 | 50V Power Bundle Cable |
| `sixNodeItem` | `0x53` | 3 | 50V Supply Cable |
| `sixNodeItem` | `0x53` | 4 | 200V Supply Cable |
| `sixNodeItem` | `0x53` | 5 | 800V Supply Cable |
| `sixNodeItem` | `0x53` | 6 | 3200V Supply Cable |
| `sixNodeItem` | `0x54` | 0 | SCADA Monitor |
| `sixNodeItem` | `0x54` | 1 | SCADA Transmitter |
| `sixNodeItem` | `0x55` | 0-3 | High Voltage, Arc Flash, Authorized Personnel Only and Lockout Signs |
| `transparentNodeItem` | `0x10` batteries | 28 | Battery Container |
| `transparentNodeItem` | `0x10` batteries | 29-31 | Lead-Acid, Nickel-Cadmium and Lithium-Ion Battery Containers |
| `transparentNodeItem` | `0x10` batteries | 32-34 | Capacity, Current and Life Oriented Battery Containers |
| `transparentNodeItem` | `0x10` batteries | 35-43 | Capacity, Current and Life Oriented Lead-Acid, Nickel-Cadmium and Lithium-Ion Battery Containers |
| `transparentNodeItem` | `0x48` | 0-1 | Small and Large Diesel Generators |
| `transparentNodeItem` | `0x48` | 2 | Medium Diesel Generator |
| `transparentNodeItem` | `0x49` | 0-2 | 200V and 800V Hybrid Inverters, Central Solar Inverter |
| `transparentNodeItem` | `0x49` | 3-4 | 200V and 800V Wall Hybrid Inverters |
| `transparentNodeItem` | `0x49` | 5 | String Combiner Box |
| `transparentNodeItem` | `0x49` | 6 | Recombiner Box |
| `sixNodeItem` | `0x53` | 7-9 | 50V, 200V and 800V Power Conduits |
| `sixNodeItem` | `0x53` | 10-12 | 200V, 800V and 3200V Busways |
| `sixNodeItem` | `0x20` cables | 5-6 | Light and Heavy Low Voltage Cables (4 is the Low Voltage Cable) |
| `sixNodeItem` | `0x20` cables | 9-10 | Light and Heavy Medium Voltage Cables |
| `sixNodeItem` | `0x20` cables | 13-14 | Light and Heavy High Voltage Cables |
| `sixNodeItem` | `0x20` cables | 17-18 | Light and Heavy Very High Voltage Cables |
| `sharedItemStackOne` | `0x79` electrical tools | 16 | Cable Spool |
| `sixNodeItem` | `0x56` | 0-1 | Panel Voltmeter, Panel Ammeter |
| `sixNodeItem` | `0x56` | 2 | Battery Shunt Monitor |
| `sharedItem` | `0x12` cell packs | 0-6 | LiFePO4, Lead-Acid, Nickel-Cadmium, Lithium-Ion, Capacity, Current and Life Oriented LiFePO4 Cell Packs |
| `sharedItem` | `0x12` cell packs | 7-15 | Capacity, Current and Life Oriented Lead-Acid, Nickel-Cadmium and Lithium-Ion Cell Packs |
| `transparentNodeItem` | `0x7B` grid devices | 11-12 | Recloser Pole, Fuse Cutout Pole |
| `transparentNodeItem` | `0x7B` grid devices | 13 | Fault Indicator Pole |
| `transparentNodeItem` | `0x7B` grid devices | 9 | Distribution Substation |
| `transparentNodeItem` | `0x7B` grid devices | 10 | Step-Up Substation |
| `transparentNodeItem` | `0x10` batteries | 8 | Lead-Acid Battery |
| `transparentNodeItem` | `0x10` batteries | 9 | Nickel-Cadmium Battery |
| `transparentNodeItem` | `0x10` batteries | 10 | Lithium-Ion Battery |
| `transparentNodeItem` | `0x10` batteries | 11 | LiFePO4 Battery |
| `transparentNodeItem` | `0x10` batteries | 12-27 | Capacity, Voltage, Current and Life Oriented variants of the Lead-Acid, Nickel-Cadmium, Lithium-Ion and LiFePO4 batteries, in that order |
| `transparentNodeItem` | `0x30` solar panels | 8 | Monocrystalline Solar Panel |
| `transparentNodeItem` | `0x31` wind turbines | 4 | Permanent-Magnet Wind Turbine |

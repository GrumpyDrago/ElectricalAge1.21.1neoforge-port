---
navigation:
  title: Computers
  position: 8
---

# Computers

With CC: Tweaked, every block of the mod is an `eln` peripheral. A block holds one machine, or up to six parts on
its faces, named `down`, `up`, `north`, `south`, `west` and `east`.

| Method | Gives |
| --- | --- |
| `getParts()` | the parts of the block, as `{face = name}` |
| `getInfo([face])` | what Jade shows, as text, for any part |
| `getValues([face])` | numbers and flags of batteries, breakers, breaker boxes, relays, substations and more |
| `getActions([face])` | what `call` can do with the part |
| `call([face,] action, ...)` | switches a breaker, a breaker box line, a relay, a substation breaker |

A locked-out device refuses to close, whatever the computer says.

```lua
local box = peripheral.find("eln")
for _, b in ipairs(box.getValues("down").breakers) do
  print(b.color, b.state, b.current)
end
box.call("down", "setBreaker", 2, false)
```

Generator sets answer `call("setRunning", true)` to start and `false` to stop. `call("setVoltage", volts)` sets the
voltage they hold by hand (90 to 110 % of their nominal one), and `call("setAuto", true)` puts them back on automatic
(charging a battery, standing by when it is full). Inverters take `setExporting`, and
hybrid and central inverters `setExportLimit(fraction)`; hybrid ones `setMode("backup" | "self_use" | "export")` and
`setChannel(name)`. Their values include what they produced today (`energyToday`, in J).

## Alarms

When something goes wrong, the computers attached to the block hear it at once as an `eln_alarm` event, with the name
of the peripheral, the face of the part (or `block`), what happened (`tripped`, `blown`, `vented`, `overheated`,
`overvoltage`, `overload`, `out_of_fuel`) and a description:

```lua
while true do
  local _, side, face, kind, detail = os.pullEvent("eln_alarm")
  print(kind .. ": " .. detail)
end
```

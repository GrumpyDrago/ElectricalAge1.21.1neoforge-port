package mods.eln.registration

import mods.eln.compat.*

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
import mods.eln.generic.GenericItemBlockUsingDamageDescriptor
import mods.eln.ghost.GhostGroup
import mods.eln.i18n.I18N
import mods.eln.item.ElectricalFuseDescriptor
import mods.eln.item.ElectricalFuseDescriptor.Companion.BlownFuse
import mods.eln.misc.Direction
import mods.eln.misc.FunctionTableYProtect
import mods.eln.misc.IFunction
import mods.eln.misc.SeriesFunction.Companion.newE12
import mods.eln.misc.SeriesFunction.Companion.newE6
import mods.eln.sixnode.signalinductor.SignalInductorDescriptor
import mods.eln.sixnode.*
import mods.eln.sixnode.TreeResinCollector.TreeResinCollectorDescriptor
import mods.eln.sixnode.batterycharger.BatteryChargerDescriptor
import mods.eln.sixnode.currentcable.CurrentCableDescriptor
import mods.eln.sixnode.currentrelay.CurrentRelayDescriptor
import mods.eln.sixnode.diode.DiodeDescriptor
import mods.eln.sixnode.electricalalarm.ElectricalAlarmDescriptor
import mods.eln.sixnode.electricalbreaker.ElectricalBreakerDescriptor
import mods.eln.sixnode.mppt.MpptControllerDescriptor
import mods.eln.sixnode.oscilloscope.OscilloscopeDescriptor
import mods.eln.sixnode.protection.BatteryManagementDescriptor
import mods.eln.sixnode.protection.OvercurrentRelayDescriptor
import mods.eln.sixnode.protection.TransferSwitchDescriptor
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.electricalcable.ElectricalSignalBusCableElement
import mods.eln.sixnode.electricalcable.PowerBundleCableDescriptor
import mods.eln.sixnode.breakerbox.BreakerBoxDescriptor
import mods.eln.sixnode.electricaldatalogger.ElectricalDataLoggerDescriptor
import mods.eln.sixnode.electricaldigitaldisplay.ElectricalDigitalDisplayDescriptor
import mods.eln.sixnode.electricalentitysensor.ElectricalEntitySensorDescriptor
import mods.eln.sixnode.electricalfiredetector.ElectricalFireDetectorDescriptor
import mods.eln.sixnode.electricalgatesource.ElectricalGateSourceDescriptor
import mods.eln.sixnode.electricalgatesource.ElectricalGateSourceRenderObj
import mods.eln.sixnode.electricalhumiditysensor.ElectricalHumiditySensorDescriptor
import mods.eln.sixnode.electricallightsensor.ElectricalLightSensorDescriptor
import mods.eln.sixnode.electricalmath.ElectricalMathDescriptor
import mods.eln.sixnode.electricalredstoneinput.ElectricalRedstoneInputDescriptor
import mods.eln.sixnode.electricalredstoneoutput.ElectricalRedstoneOutputDescriptor
import mods.eln.sixnode.electricalrelay.ElectricalRelayDescriptor
import mods.eln.sixnode.electricalsensor.ElectricalSensorDescriptor
import mods.eln.sixnode.electricalsource.ElectricalSourceDescriptor
import mods.eln.sixnode.electricalswitch.ElectricalSwitchDescriptor
import mods.eln.sixnode.electricaltimeout.ElectricalTimeoutDescriptor
import mods.eln.sixnode.electricalwatch.ElectricalWatchDescriptor
import mods.eln.sixnode.electricalweathersensor.ElectricalWeatherSensorDescriptor
import mods.eln.sixnode.electricalwindsensor.ElectricalWindSensorDescriptor
import mods.eln.sixnode.energymeter.EnergyMeterDescriptor
import mods.eln.sixnode.mqttmeter.MqttEnergyMeterElement
import mods.eln.sixnode.mqttmeter.MqttEnergyMeterRender
import mods.eln.sixnode.mqttsignal.MqttSignalControllerDescriptor
import mods.eln.sixnode.groundcable.GroundCableDescriptor
import mods.eln.sixnode.hub.HubDescriptor
import mods.eln.sixnode.lampsocket.LampSocketDescriptor
import mods.eln.sixnode.lampsocket.LampSocketStandardObjRender
import mods.eln.sixnode.lampsocket.LampSocketSuspendedObjRender
import mods.eln.sixnode.lampsocket.LampSocketType
import mods.eln.sixnode.lampsupply.LampSupplyDescriptor
import mods.eln.sixnode.logicgate.*
import mods.eln.sixnode.modbusrtu.ModbusRtuDescriptor
import mods.eln.sixnode.powersocket.PowerSocketDescriptor
import mods.eln.sixnode.resistor.ResistorDescriptor
import mods.eln.sixnode.thermalcable.ThermalCableDescriptor
import mods.eln.sixnode.thermalsensor.ThermalSensorDescriptor
import mods.eln.sixnode.thermometersensor.ThermometerSensorDescriptor
import mods.eln.sixnode.tutorialsign.TutorialSignDescriptor
import mods.eln.sixnode.wirelesssignal.repeater.WirelessSignalRepeaterDescriptor
import mods.eln.sixnode.wirelesssignal.rx.WirelessSignalRxDescriptor
import mods.eln.sixnode.wirelesssignal.source.WirelessSignalSourceDescriptor
import mods.eln.sixnode.wirelesssignal.tx.WirelessSignalTxDescriptor
import mods.eln.generic.GenericCreativeTab

object SixNodeRegistration {

    private fun <T : GenericItemBlockUsingDamageDescriptor> T.inTab(tab: GenericCreativeTab) = apply {
        setCreativeTab(tab)
    }

    private fun <T : GenericItemBlockUsingDamageDescriptor> T.power() = inTab(Eln.creativeTabPowerElectronics)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.signal() = inTab(Eln.creativeTabSignalProcessing)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.lighting() = inTab(Eln.creativeTabLighting)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.tools() = inTab(Eln.creativeTabToolsArmor)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.materials() = inTab(Eln.creativeTabOresMaterials)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.machines() = inTab(Eln.creativeTabMachines)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.creative() = inTab(Eln.creativeTabCreative)
    private fun <T : GenericItemBlockUsingDamageDescriptor> T.other() = inTab(Eln.creativeTabOther)

    fun registerSix() {
        Eln.sixNodeItem.setCreativeTabForGroup(2, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(3, Eln.creativeTabCreative)
        Eln.sixNodeItem.setCreativeTabForGroup(32, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(33, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(48, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(126, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(127, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(64, Eln.creativeTabLighting)
        Eln.sixNodeItem.setCreativeTabForGroup(67, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(65, Eln.creativeTabLighting)
        Eln.sixNodeItem.setCreativeTabForGroup(92, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(93, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(94, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(95, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(96, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(97, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(98, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(100, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(101, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(102, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(103, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(104, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(108, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(109, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(117, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(118, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(124, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.setCreativeTabForGroup(66, Eln.creativeTabPowerElectronics)
        Eln.sixNodeItem.setCreativeTabForGroup(116, Eln.creativeTabMachines)
        Eln.sixNodeItem.setCreativeTabForGroup(125, Eln.creativeTabToolsArmor)
        registerGround(2)
        registerElectricalSource(3)
        registerElectricalCable(32)
        registerCurrentCables(33)
        registerThermalCable(48)
        registerCurrentRelays(126)
        if (Eln.instance.isDevelopmentRun) {
            registerConduit(127)
        }
        registerLampSocket(64)
        registerPowerSocket(67)
        registerLampSupply(65)

        registerWirelessSignal(92)
        registerElectricalDataLogger(93)
        registerElectricalRelay(94)
        registerElectricalGateSource(95)
        registerPassiveComponent(96)
        registerSwitch(97)
        registerElectricalManager(98)
        registerElectricalSensor(100)
        registerThermalSensor(101)
        registerElectricalVuMeter(102)
        registerElectricalAlarm(103)
        registerElectricalEnvironmentalSensor(104)
        registerElectricalRedstone(108)
        registerElectricalGate(109)
        registerSixNodeMisc(117)
        registerLogicalGates(118)
        registerAnalogChips(124)
        registerBatteryCharger(66)

        registerTreeResinCollector(116)
        registerPortableNaN() // 125

        // Added on the expansion-testing branch.
        Eln.sixNodeItem.setCreativeTabForGroup(80, Eln.creativeTabPowerElectronics)
        registerSwitchgear(80)
        Eln.sixNodeItem.setCreativeTabForGroup(81, Eln.creativeTabPowerElectronics)
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "MPPT Charge Controller")
            Eln.sixNodeItem.addDescriptor(0 + (81 shl 6), MpptControllerDescriptor(
                name, Eln.obj.getObj("MpptController"), 300.0, 20.0, 60.0, Eln.LVU * 1.05
            ))
        }
        // Solar inverters: the MPPT controller's tracking, feeding a fixed voltage instead of a battery.
        Eln.sixNodeItem.addDescriptor(1 + (81 shl 6), MpptControllerDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "200V Grid-Tie Solar Inverter"), Eln.obj.getObj("SolarInverter"),
            600.0, 10.0, 20.0, Eln.MVU, Eln.MVU, true
        ))
        Eln.sixNodeItem.addDescriptor(2 + (81 shl 6), MpptControllerDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "800V Grid-Tie Solar Inverter"), Eln.obj.getObj("SolarInverter"),
            600.0, 25.0, 12.5, Eln.HVU, Eln.HVU, true
        ))
        Eln.sixNodeItem.addDescriptor(3 + (81 shl 6), MpptControllerDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "200V Off-Grid Solar Inverter"), Eln.obj.getObj("SolarInverterOffGrid"),
            600.0, 10.0, 20.0, Eln.MVU, Eln.MVU, false
        ))
        Eln.sixNodeItem.setCreativeTabForGroup(82, Eln.creativeTabSignalProcessing)
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "Oscilloscope")
            Eln.sixNodeItem.addDescriptor(0 + (82 shl 6), OscilloscopeDescriptor(name, Eln.obj.getObj("Oscilloscope")))
        }
        Eln.sixNodeItem.setCreativeTabForGroup(83, Eln.creativeTabPowerElectronics)
        registerPowerBundleCable(83)
        Eln.sixNodeItem.setCreativeTabForGroup(85, Eln.creativeTabLighting)
        for ((sub, sign) in listOf(
            0 to (I18N.TR_NAME(I18N.Type.NONE, "High Voltage Sign") to "highvoltage"),
            1 to (I18N.TR_NAME(I18N.Type.NONE, "Arc Flash Sign") to "arcflash"),
            2 to (I18N.TR_NAME(I18N.Type.NONE, "Authorized Personnel Only Sign") to "noentry"),
            3 to (I18N.TR_NAME(I18N.Type.NONE, "Lockout Sign") to "lockout"),
        )) {
            Eln.sixNodeItem.addDescriptor(sub + (85 shl 6), mods.eln.sixnode.sign.WarningSignDescriptor(
                sign.first, Eln.obj.getObj("WarningSign"), sign.second, mods.eln.sixnode.sign.WarningSigns.meaning(sign.second)))
        }
        // Panel meters, added on the expansion-testing branch. Their tab first: items take it as they are added.
        Eln.sixNodeItem.setCreativeTabForGroup(86, Eln.creativeTabSignalProcessing)
        Eln.sixNodeItem.addDescriptor(0 + (86 shl 6), mods.eln.sixnode.panelmeter.PanelMeterDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "Panel Voltmeter"), Eln.obj.getObj("PanelVoltmeter"), false))
        Eln.sixNodeItem.addDescriptor(1 + (86 shl 6), mods.eln.sixnode.panelmeter.PanelMeterDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "Panel Ammeter"), Eln.obj.getObj("PanelAmmeter"), true))
        Eln.sixNodeItem.addDescriptor(2 + (86 shl 6), mods.eln.sixnode.panelmeter.BatteryShuntDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "Battery Shunt Monitor"), Eln.obj.getObj("BatteryShunt")))
        Eln.sixNodeItem.setCreativeTabForGroup(84, Eln.creativeTabSignalProcessing)
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "SCADA Monitor")
            Eln.sixNodeItem.addDescriptor(0 + (84 shl 6), mods.eln.sixnode.scada.ScadaMonitorDescriptor(name, Eln.obj.getObj("ScadaMonitor")))
        }
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "SCADA Transmitter")
            Eln.sixNodeItem.addDescriptor(1 + (84 shl 6), mods.eln.sixnode.scada.ScadaTransmitterDescriptor(name, Eln.obj.getObj("ScadaTransmitter")))
        }
    }

    private fun registerSwitchgear(id: Int) {
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "Overcurrent Protection Relay")
            Eln.sixNodeItem.addDescriptor(0 + (id shl 6), OvercurrentRelayDescriptor(name, Eln.obj.getObj("ProtectionRelay")))
        }
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "Battery Management System")
            Eln.sixNodeItem.addDescriptor(1 + (id shl 6), BatteryManagementDescriptor(name, Eln.obj.getObj("Bms")))
        }
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "Automatic Transfer Switch")
            Eln.sixNodeItem.addDescriptor(2 + (id shl 6), TransferSwitchDescriptor(name, Eln.obj.getObj("TransferSwitch")))
        }
        // Breaker boxes for 200 V (the first), 50 V and 800 V. The cable of their voltage sets the resistance of
        // their contacts and what their lines are made for; above 1.3 times their voltage they burn out. Their supply
        // cable carries all eight lines.
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "200V Breaker Box")
            Eln.sixNodeItem.addDescriptor(3 + (id shl 6), BreakerBoxDescriptor(name, Eln.obj.getObj("BreakerBox"), Eln.MVU,
                { Eln.instance.meduimVoltageCableDescriptor }, { Eln.instance.powerBundleCableDescriptor },
                { Eln.instance.mediumVoltageSupplyCableDescriptor }, doubleArrayOf(1.0, 2.0, 4.0, 6.0, 8.0, 10.0), 8.0))
        }
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "50V Breaker Box")
            Eln.sixNodeItem.addDescriptor(4 + (id shl 6), BreakerBoxDescriptor(name, Eln.obj.getObj("BreakerBox50"), Eln.LVU,
                { Eln.instance.lowVoltageCableDescriptor }, { Eln.instance.lowVoltagePowerBundleCableDescriptor },
                { Eln.instance.lowVoltageSupplyCableDescriptor }, doubleArrayOf(2.0, 4.0, 6.0, 10.0, 13.0, 16.0, 20.0), 16.0))
        }
        run {
            val name = I18N.TR_NAME(I18N.Type.NONE, "800V Breaker Box")
            Eln.sixNodeItem.addDescriptor(5 + (id shl 6), BreakerBoxDescriptor(name, Eln.obj.getObj("BreakerBox800"), Eln.HVU,
                { Eln.instance.highVoltageCableDescriptor }, { Eln.instance.highVoltagePowerBundleCableDescriptor },
                { Eln.instance.highVoltageSupplyCableDescriptor }, doubleArrayOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0), 5.0))
        }
        // Sub-main boards for 50, 200 and 800 V, hung on a wall (SubMainBoard.kt; the same boards stand on the floor as
        // cabinets, among the inverters).
        for ((sub, v, name) in listOf(Triple(6, "50V", I18N.TR_NAME(I18N.Type.NONE, "50V Sub-Main Board")),
            Triple(7, "200V", I18N.TR_NAME(I18N.Type.NONE, "200V Sub-Main Board")),
            Triple(8, "800V", I18N.TR_NAME(I18N.Type.NONE, "800V Sub-Main Board")))) {
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), mods.eln.sixnode.breakerbox.SubMainBoardDescriptor(
                name, Eln.obj.getObj(mods.eln.sixnode.breakerbox.SubMainBoards.wallModel(v)), mods.eln.sixnode.breakerbox.SubMainBoards.spec(v)))
        }
    }

    /**
     * Eight power lines in one cable, for 50, 200 and 800 V: each line like the cable of its voltage. And the feeders:
     * supply cables, which carry four times what the cable of their voltage does and cost four of them, and busways,
     * which carry eight supply cables' worth and cost eight. Each loses what the cables it is made of would, so it is no
     * better than those cables, only more compact.
     */
    /** A supply cable carries this many of the cable of its voltage; a busway this many. Each costs as many. */
    const val SUPPLY_FACTOR = 4.0
    const val HEAVY_SUPPLY_FACTOR = 8.0
    const val BUSWAY_FACTOR = 32.0

    private fun registerPowerBundleCable(id: Int) {
        fun bundle(sub: Int, name: String, sprite: String, voltage: Double, power: Double, drop: Double): PowerBundleCableDescriptor {
            val desc = PowerBundleCableDescriptor(name, CableRenderDescriptor("eln", "sprites/$sprite.png", 3.95f, 1.95f))
            desc.setPhysicalConstantLikeNormalCable(
                voltage, power, drop, voltage * 1.3, power * 1.2, 30.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), desc)
            return desc
        }
        Eln.instance.powerBundleCableDescriptor = bundle(0, I18N.TR_NAME(I18N.Type.NONE, "200V Power Bundle Cable"),
            "powerbundle", Eln.MVU, Eln.instance.MVP(), 0.10 / 20)
        Eln.instance.highVoltagePowerBundleCableDescriptor = bundle(1, I18N.TR_NAME(I18N.Type.NONE, "800V Power Bundle Cable"),
            "powerbundlehv", Eln.HVU, Eln.instance.HVP(), 0.025 * 5 / 4 / 20)
        Eln.instance.lowVoltagePowerBundleCableDescriptor = bundle(2, I18N.TR_NAME(I18N.Type.NONE, "50V Power Bundle Cable"),
            "powerbundlelv", Eln.LVU, Eln.instance.LVP(), 0.2 / 20)

        fun supply(sub: Int, name: String, voltage: Double, power: Double, drop: Double,
                   width: Float = 4.95f, height: Float = 2.45f,
                   description: String = "A heavy cable for the supply of a breaker box."): ElectricalCableDescriptor {
            val desc = ElectricalCableDescriptor(name, CableRenderDescriptor("eln", "sprites/cable.png", width, height),
                description, false).power()
            desc.heavyFeeder = true
            desc.setPhysicalConstantLikeNormalCable(
                voltage, power, drop, voltage * 1.3, power * 1.2, 30.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), desc)
            return desc
        }
        Eln.instance.lowVoltageSupplyCableDescriptor = supply(3, I18N.TR_NAME(I18N.Type.NONE, "50V Supply Cable"),
            Eln.LVU, Eln.instance.LVP() * SUPPLY_FACTOR, 0.2 / 20)
        Eln.instance.mediumVoltageSupplyCableDescriptor = supply(4, I18N.TR_NAME(I18N.Type.NONE, "200V Supply Cable"),
            Eln.MVU, Eln.instance.MVP() * SUPPLY_FACTOR, 0.10 / 20)
        Eln.instance.highVoltageSupplyCableDescriptor = supply(5, I18N.TR_NAME(I18N.Type.NONE, "800V Supply Cable"),
            Eln.HVU, Eln.instance.HVP() * SUPPLY_FACTOR, 0.025 * 5 / 4 / 20)
        // Power conduits, which take over from the bundles: eight lines, and one picked for each machine on them.
        fun conduit(sub: Int, name: String, sprite: String, voltage: Double, power: Double, drop: Double) {
            // Drawn from its model (model/<sprite>/: a pipe and fittings), or as a cable from the sprite without one.
            val desc = mods.eln.sixnode.electricalcable.PowerConduitDescriptor(name,
                CableRenderDescriptor("eln", "sprites/$sprite.png", 4.95f, 2.45f), Eln.obj.getObj(sprite))
            desc.setPhysicalConstantLikeNormalCable(
                voltage, power, drop, voltage * 1.3, power * 1.2, 30.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), desc)
        }
        conduit(7, I18N.TR_NAME(I18N.Type.NONE, "50V Power Conduit"), "powerconduitlv", Eln.LVU, Eln.instance.LVP(), 0.2 / 20)
        conduit(8, I18N.TR_NAME(I18N.Type.NONE, "200V Power Conduit"), "powerconduit", Eln.MVU, Eln.instance.MVP(), 0.10 / 20)
        conduit(9, I18N.TR_NAME(I18N.Type.NONE, "800V Power Conduit"), "powerconduithv", Eln.HVU, Eln.instance.HVP(), 0.025 * 5 / 4 / 20)
        // Busways: bus duct, the heavy copper bars of power stations, for batteries, generators and inverters bigger
        // than a supply cable carries. Short runs; costly.
        fun busway(sub: Int, name: String, sprite: String, voltage: Double, power: Double, drop: Double) {
            // Drawn from its model (model/<sprite>/: a duct and fittings), or as a cable from the sprite without one.
            val desc = mods.eln.sixnode.electricalcable.BuswayDescriptor(name,
                CableRenderDescriptor("eln", "sprites/$sprite.png", 6.95f, 3.45f),
                "Bus duct: heavy copper bars in a steel case, for the largest machines.", Eln.obj.getObj(sprite)).power()
            desc.heavyFeeder = true
            desc.setPhysicalConstantLikeNormalCable(
                voltage, power, drop, voltage * 1.3, power * 1.2, 30.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), desc)
        }
        busway(10, I18N.TR_NAME(I18N.Type.NONE, "200V Busway"), "busway200", Eln.MVU, Eln.instance.MVP() * BUSWAY_FACTOR, 0.10 / 20)
        busway(11, I18N.TR_NAME(I18N.Type.NONE, "800V Busway"), "busway800", Eln.HVU, Eln.instance.HVP() * BUSWAY_FACTOR, 0.025 * 5 / 4 / 20)
        busway(12, I18N.TR_NAME(I18N.Type.NONE, "3200V Busway"), "busway3200", Eln.VVU, Eln.instance.VVP() * BUSWAY_FACTOR, 0.025 * 5 / 4 / 20 / 8)
        // A 50 V busway, for big 50 V battery banks and their sub-main boards, as the 48 V busbars of telecom sites.
        busway(14, I18N.TR_NAME(I18N.Type.NONE, "50V Busway"), "busway50", Eln.LVU, Eln.instance.LVP() * BUSWAY_FACTOR, 0.2 / 20)
        // Heavy supply cables: twice a supply cable, enough for a breaker box at full output, from a sub-main board.
        // Sub-ids 15 to 17 are kept for the feeder conduits.
        val heavySupply = "A supply cable of twice the copper: enough for a breaker box at full output."
        supply(18, I18N.TR_NAME(I18N.Type.NONE, "50V Heavy Supply Cable"), Eln.LVU, Eln.instance.LVP() * HEAVY_SUPPLY_FACTOR,
            0.2 / 20, 5.95f, 2.95f, heavySupply)
        supply(19, I18N.TR_NAME(I18N.Type.NONE, "200V Heavy Supply Cable"), Eln.MVU, Eln.instance.MVP() * HEAVY_SUPPLY_FACTOR,
            0.10 / 20, 5.95f, 2.95f, heavySupply)
        supply(20, I18N.TR_NAME(I18N.Type.NONE, "800V Heavy Supply Cable"), Eln.HVU, Eln.instance.HVP() * HEAVY_SUPPLY_FACTOR,
            0.025 * 5 / 4 / 20, 5.95f, 2.95f, heavySupply)
        // Feeder conduits: four lines of a heavy supply cable each, from a main board to its sub-main boards.
        fun feederConduit(sub: Int, name: String, model: String, sprite: String, voltage: Double, power: Double, drop: Double) {
            val desc = mods.eln.sixnode.electricalcable.FeederConduitDescriptor(name,
                CableRenderDescriptor("eln", "sprites/$sprite.png", 7.95f, 2.45f), Eln.obj.getObj(model)).power()
            desc.setPhysicalConstantLikeNormalCable(
                voltage, power, drop, voltage * 1.3, power * 1.2, 30.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), desc)
        }
        feederConduit(15, I18N.TR_NAME(I18N.Type.NONE, "50V Feeder Conduit"), "feederconduit50", "busway50", Eln.LVU,
            Eln.instance.LVP() * HEAVY_SUPPLY_FACTOR, 0.2 / 20)
        feederConduit(16, I18N.TR_NAME(I18N.Type.NONE, "200V Feeder Conduit"), "feederconduit", "busway200", Eln.MVU,
            Eln.instance.MVP() * HEAVY_SUPPLY_FACTOR, 0.10 / 20)
        feederConduit(17, I18N.TR_NAME(I18N.Type.NONE, "800V Feeder Conduit"), "feederconduit800", "busway800", Eln.HVU,
            Eln.instance.HVP() * HEAVY_SUPPLY_FACTOR, 0.025 * 5 / 4 / 20)
        // Two feeders crossing on one block, as the Hub does for plain cables (which takes no feeder).
        Eln.sixNodeItem.addDescriptor(13 + (id shl 6), mods.eln.sixnode.electricalcable.FeederCrossoverDescriptor(
            I18N.TR_NAME(I18N.Type.NONE, "Feeder Crossover")).power())
        // The bundles stay for the worlds that have them, but conduits replace them: no longer in the creative tab.
        for (b in listOf(Eln.instance.powerBundleCableDescriptor, Eln.instance.highVoltagePowerBundleCableDescriptor,
            Eln.instance.lowVoltagePowerBundleCableDescriptor)) b?.hideFromCreative()
        // For the low voltage side of a step-up substation.
        Eln.instance.veryHighVoltageSupplyCableDescriptor = supply(6, I18N.TR_NAME(I18N.Type.NONE, "3200V Supply Cable"),
            Eln.VVU, Eln.instance.VVP() * SUPPLY_FACTOR, 0.025 * 5 / 4 / 20 / 8)
    }

    private fun registerGround(id: Int) {
        var subId: Int

        run {
            subId = 0
            val name = I18N.TR_NAME(I18N.Type.NONE, "Ground Cable")
            val desc = GroundCableDescriptor(name, Eln.obj.getObj("groundcable")).creative()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 8
            val name = I18N.TR_NAME(I18N.Type.NONE, "Hub")
            val desc = HubDescriptor(name, Eln.obj.getObj("hub")).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalSource(id: Int) {
        var subId: Int

        run {
            subId = 0
            val name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Source")
            val desc = ElectricalSourceDescriptor(name, Eln.obj.getObj("voltagesource"), false).creative()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 1
            val name = I18N.TR_NAME(I18N.Type.NONE, "Signal Source")
            val desc =
                ElectricalSourceDescriptor(name, Eln.obj.getObj("signalsource"), true).creative()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 2
            val name = I18N.TR_NAME(I18N.Type.NONE, "Current Source")
            val desc = CurrentSourceDescriptor(name, Eln.obj.getObj("currentsource")).creative()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalCable(id: Int) {
        var subId: Int
        var name: String?

        var desc: ElectricalCableDescriptor
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Cable")
            Eln.instance.stdCableRenderSignal = CableRenderDescriptor("eln", "sprites/cable.png", 0.95f, 0.95f)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRenderSignal, "For signal transmission.", true).signal()
            Eln.instance.signalCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.SVU, Eln.SVP, 0.02 / 50 * Eln.gateOutputCurrent / Eln.SVII, Eln.SVU * 1.3,
                Eln.SVP * 1.2, 0.5, Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime, 1.0
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Low Voltage Cable")
            Eln.instance.stdCableRender50V = CableRenderDescriptor("eln", "sprites/cable.png", 1.95f, 0.95f)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRender50V, "For low voltage with high current.", false).power()
            Eln.instance.lowVoltageCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.LVU, Eln.instance.LVP(), 0.2 / 20, Eln.LVU * 1.3, Eln.instance.LVP() * 1.2, 20.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRender50V, "For low voltage with high current.", false)
            desc.setPhysicalConstantLikeNormalCable(
                Eln.LVU, Eln.instance.LVP() / 4, 0.2 / 20, Eln.LVU * 1.3, Eln.instance.LVP() * 1.2, 20.0,
                Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
        }

        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Medium Voltage Cable")
            Eln.instance.stdCableRender200V = CableRenderDescriptor("eln", "sprites/cable.png", 2.95f, 0.95f)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRender200V, "miaou", false).power()
            Eln.instance.meduimVoltageCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.MVU, Eln.instance.MVP(), 0.10 / 20, Eln.MVU * 1.3, Eln.instance.MVP() * 1.2, 30.0, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 12
            name = I18N.TR_NAME(I18N.Type.NONE, "High Voltage Cable")
            Eln.instance.stdCableRender800V = CableRenderDescriptor("eln", "sprites/cable.png", 3.95f, 1.95f)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRender800V, "miaou2", false).power()
            Eln.instance.highVoltageCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.HVU, Eln.instance.HVP(), 0.025 * 5 / 4 / 20, Eln.HVU * 1.3, Eln.instance.HVP() * 1.2, 40.0,
                Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }


        run {
            subId = 16
            name = I18N.TR_NAME(I18N.Type.NONE, "Very High Voltage Cable")
            Eln.instance.stdCableRender3200V = CableRenderDescriptor("eln", "sprites/cableVHV.png", 3.95f, 1.95f)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRender3200V, "miaou2", false).power()
            Eln.instance.veryHighVoltageCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.VVU, Eln.instance.VVP(), 0.025 * 5 / 4 / 20 / 8, Eln.VVU * 1.3, Eln.instance.VVP() * 1.2, 40.0,
                Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 24
            name = I18N.TR_NAME(I18N.Type.NONE, "Creative Cable")
            Eln.instance.stdCableRenderCreative = CableRenderDescriptor("eln", "sprites/cablecreative.png", 8.0f, 4.0f)
            desc = ElectricalCableDescriptor(
                name, Eln.instance.stdCableRenderCreative, "Experience the power of " +
                        "Microresistance", false
            ).creative()
            Eln.instance.creativeCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.VVU * 16, Eln.VVU * 16 * Eln.instance.VVP(), 1e-9,  //what!?
                Eln.VVU * 16 * 1.3, Eln.VVU * 16 * Eln.instance.VVP() * 1.2, 40.0, Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime,
                Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 20
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Bus Cable")
            Eln.instance.stdCableRenderSignalBus = CableRenderDescriptor("eln", "sprites/cable.png", 3.95f, 3.95f)
            desc = ElectricalCableDescriptor(name, Eln.instance.stdCableRenderSignalBus, "For transmitting many signals.", true).signal()
            Eln.instance.signalBusCableDescriptor = desc
            desc.setPhysicalConstantLikeNormalCable(
                Eln.SVU, Eln.SVP, 0.02 / 50 * Eln.gateOutputCurrent / Eln.SVII, Eln.SVU * 1.3,
                Eln.SVP * 1.2, 0.5, Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime, 1.0
            )
            desc.ElementClass = ElectricalSignalBusCableElement::class.java
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        // Light and heavy cables, added on the expansion-testing branch: half and twice the copper of the cable of
        // their voltage, so half and twice its current, at the same loss for their rating (twice and half its
        // resistance). Each next to the cable of its voltage.
        fun sized(sub: Int, name: String, render: CableRenderDescriptor, voltage: Double, power: Double, drop: Double,
                  thermal: Double, description: String, size: Int) {
            val d = ElectricalCableDescriptor(name, render, description, false).power()
            d.size = size
            d.setPhysicalConstantLikeNormalCable(
                voltage, power, drop, voltage * 1.3, power * 1.2, thermal, Eln.cableWarmLimit,
                -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao
            )
            Eln.sixNodeItem.addDescriptor(sub + (id shl 6), d)
        }
        val light = "Half the copper: half the current, twice the loss per block."
        val heavy = "Twice the copper: twice the current, half the loss per block."
        sized(5, I18N.TR_NAME(I18N.Type.NONE, "Light Low Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cable.png", 1.45f, 0.7f), Eln.LVU, Eln.instance.LVP() / 2, 0.2 / 20, 20.0, light, -1)
        sized(6, I18N.TR_NAME(I18N.Type.NONE, "Heavy Low Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cable.png", 2.45f, 1.2f), Eln.LVU, Eln.instance.LVP() * 2, 0.2 / 20, 20.0, heavy, 1)
        sized(9, I18N.TR_NAME(I18N.Type.NONE, "Light Medium Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cable.png", 2.2f, 0.75f), Eln.MVU, Eln.instance.MVP() / 2, 0.10 / 20, 30.0, light, -1)
        sized(10, I18N.TR_NAME(I18N.Type.NONE, "Heavy Medium Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cable.png", 3.45f, 1.2f), Eln.MVU, Eln.instance.MVP() * 2, 0.10 / 20, 30.0, heavy, 1)
        sized(13, I18N.TR_NAME(I18N.Type.NONE, "Light High Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cable.png", 2.95f, 1.45f), Eln.HVU, Eln.instance.HVP() / 2, 0.025 * 5 / 4 / 20, 40.0, light, -1)
        sized(14, I18N.TR_NAME(I18N.Type.NONE, "Heavy High Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cable.png", 4.45f, 2.2f), Eln.HVU, Eln.instance.HVP() * 2, 0.025 * 5 / 4 / 20, 40.0, heavy, 1)
        sized(17, I18N.TR_NAME(I18N.Type.NONE, "Light Very High Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cableVHV.png", 2.95f, 1.45f), Eln.VVU, Eln.instance.VVP() / 2, 0.025 * 5 / 4 / 20 / 8, 40.0, light, -1)
        sized(18, I18N.TR_NAME(I18N.Type.NONE, "Heavy Very High Voltage Cable"),
            CableRenderDescriptor("eln", "sprites/cableVHV.png", 4.45f, 2.2f), Eln.VVU, Eln.instance.VVP() * 2, 0.025 * 5 / 4 / 20 / 8, 40.0, heavy, 1)
    }

    private fun registerCurrentCables(id: Int) {
        var subId: Int
        var name: String?
        var desc: CurrentCableDescriptor
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Low Current Cable")
            Eln.instance.lowCurrentCableRender = CableRenderDescriptor("eln", "sprites/currentcable.png", 1.9f, 0.9f)
            desc = CurrentCableDescriptor(name, Eln.instance.lowCurrentCableRender, "Current based electrical cable").power()
            desc.setPhysicalConstantLikeNormalCable(5.0)
            Eln.instance.lowCurrentCableDescriptor = desc
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Medium Current Cable")
            Eln.instance.mediumCurrentCableRender = CableRenderDescriptor("eln", "sprites/currentcable.png", 2.9f, 1.9f)
            desc = CurrentCableDescriptor(name, Eln.instance.mediumCurrentCableRender, "Current based electrical cable").power()
            desc.setPhysicalConstantLikeNormalCable(20.0)
            Eln.instance.mediumCurrentCableDescriptor = desc
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 2
            name = I18N.TR_NAME(I18N.Type.NONE, "High Current Cable")
            Eln.instance.highCurrentCableRender = CableRenderDescriptor("eln", "sprites/currentcable.png", 3.9f, 1.9f)
            desc = CurrentCableDescriptor(name, Eln.instance.highCurrentCableRender, "Current based electrical cable").power()
            desc.setPhysicalConstantLikeNormalCable(100.0)
            Eln.instance.highCurrentCableDescriptor = desc
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerCurrentRelays(id: Int) {
        var subId: Int
        var name: String?
        var desc: CurrentRelayDescriptor
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Low Current Relay")
            desc = CurrentRelayDescriptor(name, Eln.obj.getObj("RelayBig"), Eln.instance.lowCurrentCableDescriptor).power()
            desc.setPhysicalConstantLikeNormalCable(5.0)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Medium Current Relay")
            desc = CurrentRelayDescriptor(name, Eln.obj.getObj("relay800"), Eln.instance.mediumCurrentCableDescriptor).power()
            desc.setPhysicalConstantLikeNormalCable(20.0)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 2
            name = I18N.TR_NAME(I18N.Type.NONE, "High Current Relay")
            desc = CurrentRelayDescriptor(name, Eln.obj.getObj("relay800"), Eln.instance.highCurrentCableDescriptor).power()
            desc.setPhysicalConstantLikeNormalCable(100.0)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerConduit(id: Int) {
        val subId = 0
        val name = I18N.TR_NAME(I18N.Type.NONE, "Conduit")
        val desc = ConduitCableDescriptor(name, CableRenderDescriptor("eln", "sprites/conduit.png", 4f, 4f)).power()
        desc.hideFromCreative()
        Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
    }

    private fun registerThermalCable(id: Int) {
        var subId: Int
        var name: String?

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Removed from mod Copper Thermal Cable")
            val desc = ThermalCableDescriptor(
                name, (1000 - 20).toDouble(), -200.0, 500.0, 2000.0, 2.0, 400.0, 0.1,
                CableRenderDescriptor("eln", "sprites/tex_thermalcablebase.png", 4f, 4f), "Miaou !"
            )
            desc.addToData(false)
            desc.setDefaultIcon("empty-texture")
            Eln.sixNodeItem.addWithoutRegistry(subId + (id shl 6), desc)
        }

        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Copper Thermal Cable")
            val desc = ThermalCableDescriptor(
                name, (1000 - 20).toDouble(), -200.0, 500.0, 2000.0, 2.0, 10.0, 0.1,
                CableRenderDescriptor("eln", "sprites/tex_thermalcablebase.png", 4f, 4f), "Miaou !"
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerLampSocket(id: Int) {
        var subId: Int
        var name: String?

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Lamp Socket A")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "ClassicLampSocket"
                    ), false
                ), LampSocketType.Douille, false, 4, 0f, 0f, 0f
            ).lighting()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Lamp Socket B Projector")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "ClassicLampSocket"
                    ), false
                ), LampSocketType.Douille, false, 10, -90f, 90f, 0f
            ).lighting()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Robust Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "RobustLamp"
                    ), true
                ), LampSocketType.Douille, false, 3, 0f, 0f, 0f
            ).lighting()
            desc.setInitialOrientation(-90f)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 5
            name = I18N.TR_NAME(I18N.Type.NONE, "Flat Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "FlatLamp"
                    ), true
                ), LampSocketType.Douille, false, 3, 0f, 0f, 0f
            ).lighting()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 6
            name = I18N.TR_NAME(I18N.Type.NONE, "Simple Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "SimpleLamp"
                    ), true
                ), LampSocketType.Douille, false, 3, 0f, 0f, 0f
            ).lighting()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 7
            name = I18N.TR_NAME(I18N.Type.NONE, "Fluorescent Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "FluorescentLamp"
                    ), true
                ), LampSocketType.Douille, false, 4, 0f, 0f, 0f
            ).lighting()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc.cableLeft = false
            desc.cableRight = false
        }
        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Street Light")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "StreetLight"
                    ), true
                ), LampSocketType.Douille, false, 0, 0f, 0f, 0f
            ).lighting()
            desc.setPlaceDirection(Direction.YN)
            val g = GhostGroup()
            g.addElement(1, 0, 0)
            g.addElement(2, 0, 0)
            desc.ghostGroup = g
            desc.renderIconInHand = true
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc.cameraOpt = false
            desc.extendedRenderBounds = true
        }
        run {
            subId = 9
            name = I18N.TR_NAME(I18N.Type.NONE, "Sconce Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketStandardObjRender(
                    Eln.obj.getObj(
                        "SconceLamp"
                    ), true
                ), LampSocketType.Douille, true, 3, 0f, 0f, 0f
            ).lighting()
            desc.setPlaceDirection(
                arrayOf(
                    Direction.XP,
                    Direction.XN,
                    Direction.ZP,
                    Direction.ZN
                )
            )
            desc.setInitialOrientation(-90f)
            desc.setUserRotationLibertyDegrees(true)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 12
            name = I18N.TR_NAME(I18N.Type.NONE, "Suspended Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketSuspendedObjRender(
                    Eln.obj.getObj(
                        "RobustLampSuspended"
                    ), true, 3
                ), LampSocketType.Douille,  // LampSocketType
                false, 3, 0f, 0f, 0f
            )
            desc.setPlaceDirection(Direction.YP)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc.cameraOpt = false
        }
        run {
            subId = 13
            name = I18N.TR_NAME(I18N.Type.NONE, "Long Suspended Lamp Socket")
            val desc = LampSocketDescriptor(
                name, LampSocketSuspendedObjRender(
                    Eln.obj.getObj(
                        "RobustLampSuspended"
                    ), true, 7
                ), LampSocketType.Douille, false, 4, 0f, 0f, 0f
            )
            desc.setPlaceDirection(Direction.YP)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc.cameraOpt = false
        }
        Eln.sixNodeItem.addDescriptor(
            15 + (id shl 6), EmergencyLampDescriptor(
                I18N.TR_NAME(
                    I18N.Type.NONE,
                    "50V Emergency Lamp"
                ), Eln.instance.lowVoltageCableDescriptor, (10 * 60 * 10).toDouble(), 10.0, 5.0, 6,
                Eln.obj.getObj("EmergencyExitLighting")
            )
        )
        Eln.sixNodeItem.addDescriptor(
            16 + (id shl 6), EmergencyLampDescriptor(
                I18N.TR_NAME(
                    I18N.Type.NONE, "200V Emergency " +
                            "Lamp"
                ),
                Eln.instance.meduimVoltageCableDescriptor,
                (10 * 60 * 20).toDouble(),
                25.0,
                10.0,
                8,
                Eln.obj.getObj("EmergencyExitLighting")
            )
        )

        run {
            subId = 17
            name = I18N.TR_NAME(I18N.Type.NONE, "Suspended Lamp Socket (No Swing)")
            val desc = LampSocketDescriptor(
                name, LampSocketSuspendedObjRender(
                    Eln.obj.getObj(
                        "RobustLampSuspended"
                    ), true, 3, false
                ), LampSocketType.Douille, false, 3, 0f, 0f, 0f
            )
            desc.setPlaceDirection(Direction.YP)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc.cameraOpt = false
        }
        run {
            subId = 18
            name = I18N.TR_NAME(I18N.Type.NONE, "Long Suspended Lamp Socket (No Swing)")
            val desc = LampSocketDescriptor(
                name, LampSocketSuspendedObjRender(
                    Eln.obj.getObj(
                        "RobustLampSuspended"
                    ), true, 7, false
                ), LampSocketType.Douille, false, 4, 0f, 0f, 0f
            )
            desc.setPlaceDirection(Direction.YP)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            desc.cameraOpt = false
        }
    }

    private fun registerLampSupply(id: Int) {
        var subId: Int

        run {
            subId = 0
            val name = I18N.TR_NAME(I18N.Type.NONE, "Lamp Supply")
            val desc = LampSupplyDescriptor(name, Eln.obj.getObj("DistributionBoard"), 32).lighting()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerPowerSocket(id: Int) {
        var subId: Int
        var desc: PowerSocketDescriptor
        run {
            subId = 1
            val name = I18N.TR_NAME(I18N.Type.NONE, "Type J Socket")
            desc = PowerSocketDescriptor(subId, name, Eln.obj.getObj("PowerSocket")).power()
            desc.setPlaceDirection(
                arrayOf(
                    Direction.XP,
                    Direction.XN,
                    Direction.ZP,
                    Direction.ZN
                )
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 2
            val name = I18N.TR_NAME(I18N.Type.NONE, "Type E Socket")
            desc = PowerSocketDescriptor(subId, name, Eln.obj.getObj("PowerSocket")).power()
            desc.setPlaceDirection(
                arrayOf(
                    Direction.XP,
                    Direction.XN,
                    Direction.ZP,
                    Direction.ZN
                )
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerPassiveComponent(id: Int) {
        var subId: Int
        var name: String
        var function: IFunction
        val baseFunction = FunctionTableYProtect(
            doubleArrayOf(
                0.0, 0.01, 0.03, 0.1, 0.2, 0.4,
                0.8, 1.2
            ), 1.0, 0.0, 5.0
        )

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "10A Diode")
            function = FunctionTableYProtect(doubleArrayOf(0.0, 0.1, 0.3, 1.0, 2.0, 4.0, 8.0, 12.0), 1.0, 0.0, 100.0)
            val desc = DiodeDescriptor(
                name,
                function,
                10.0,
                1.0,
                10.0,
                Eln.sixNodeThermalLoadInitializer.copy(),
                Eln.instance.lowVoltageCableDescriptor,
                Eln.obj.getObj("PowerElectricPrimitives")
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "25A Diode")
            function = FunctionTableYProtect(
                doubleArrayOf(0.0, 0.25, 0.75, 2.5, 5.0, 10.0, 20.0, 30.0), 1.0, 0.0,
                100.0
            )
            val desc = DiodeDescriptor(
                name,
                function,
                25.0,
                1.0,
                25.0,
                Eln.sixNodeThermalLoadInitializer.copy(),
                Eln.instance.lowVoltageCableDescriptor,
                Eln.obj.getObj("PowerElectricPrimitives")
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Diode")
            function = baseFunction.duplicate(1.0, 0.1)
            val desc = DiodeDescriptor(
                name,
                function,
                0.1,
                1.0,
                0.1,
                Eln.sixNodeThermalLoadInitializer.copy(),
                Eln.instance.signalCableDescriptor,
                Eln.obj.getObj("PowerElectricPrimitives")
            ).signal()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 16
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal 20H inductor")
            val desc = SignalInductorDescriptor(name, 20.0, Eln.instance.lowVoltageCableDescriptor).signal()
            desc.setDefaultIcon("empty-texture")
            Eln.sixNodeItem.addWithoutRegistry(subId + (id shl 6), desc)
        }

        run {
            subId = 32
            name = I18N.TR_NAME(I18N.Type.NONE, "Power Capacitor")
            val desc = PowerCapacitorSixDescriptor(
                name, Eln.obj.getObj(
                    "PowerElectricPrimitives"
                ), newE6(-1.0), (60 * 2000).toDouble()
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 34
            name = I18N.TR_NAME(I18N.Type.NONE, "Power Inductor")
            val desc = PowerInductorSixDescriptor(
                name, Eln.obj.getObj(
                    "PowerElectricPrimitives"
                ), newE6(-1.0)
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 35
            name = I18N.TR_NAME(I18N.Type.NONE, "Variable inductor")
            val desc = VariableInductorSixDescriptor(
                name,
                Eln.obj.getObj("PowerElectricPrimitives"),
                newE6(-1.0),
                PowerInductorSixContainer.cableStackLimit
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 36
            name = I18N.TR_NAME(I18N.Type.NONE, "Power Resistor")
            val desc = ResistorDescriptor(
                name, Eln.obj.getObj("PowerElectricPrimitives"),
                newE12(-2.0), 0.0, false
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 37
            name = I18N.TR_NAME(I18N.Type.NONE, "Rheostat")
            val desc = ResistorDescriptor(
                name, Eln.obj.getObj("PowerElectricPrimitives"),
                newE12(-2.0), 0.0, true
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 38
            name = I18N.TR_NAME(I18N.Type.NONE, "Thermistor")
            val desc = ResistorDescriptor(
                name, Eln.obj.getObj("PowerElectricPrimitives"),
                newE12(-2.0), -0.01, false
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }



    private fun registerSwitch(id: Int) {
        var subId: Int
        var name: String?
        var desc: ElectricalSwitchDescriptor

        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Very High Voltage Switch")
            desc = ElectricalSwitchDescriptor(
                name, Eln.instance.stdCableRender3200V, Eln.obj.getObj("HighVoltageSwitch"), Eln.VVU,
                Eln.instance.VVP(), Eln.instance.veryHighVoltageCableDescriptor.electricalRs * 2, Eln.VVU * 1.5, Eln.instance.VVP() * 1.2,
                Eln.cableThermalLoadInitializer.copy(), false
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "High Voltage Switch")
            desc = ElectricalSwitchDescriptor(
                name, Eln.instance.stdCableRender800V, Eln.obj.getObj("HighVoltageSwitch"), Eln.HVU,
                Eln.instance.HVP(), Eln.instance.highVoltageCableDescriptor.electricalRs * 2, Eln.HVU * 1.5, Eln.instance.HVP() * 1.2,
                Eln.cableThermalLoadInitializer.copy(), false
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Low Voltage Switch")
            desc = ElectricalSwitchDescriptor(
                name,
                Eln.instance.stdCableRender50V,
                Eln.obj.getObj("LowVoltageSwitch"),
                Eln.LVU,
                Eln.instance.LVP(),
                Eln.instance.lowVoltageCableDescriptor.electricalRs * 2,
                Eln.LVU * 1.5,
                Eln.instance.LVP() * 1.2,
                Eln.cableThermalLoadInitializer.copy(),
                false
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 2
            name = I18N.TR_NAME(I18N.Type.NONE, "Medium Voltage Switch")
            desc = ElectricalSwitchDescriptor(
                name, Eln.instance.stdCableRender200V, Eln.obj.getObj("LowVoltageSwitch"), Eln.MVU,
                Eln.instance.MVP(), Eln.instance.meduimVoltageCableDescriptor.electricalRs * 2, Eln.MVU * 1.5, Eln.instance.MVP() * 1.2,
                Eln.cableThermalLoadInitializer.copy(), false
            ).power()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 3
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Switch")
            desc = ElectricalSwitchDescriptor(
                name, Eln.instance.stdCableRenderSignal, Eln.obj.getObj("LowVoltageSwitch"), Eln.SVU,
                Eln.SVP, 0.02, Eln.SVU * 1.5, Eln.SVP * 1.2, Eln.cableThermalLoadInitializer.copy(), true
            ).signal()
            Eln.sixNodeItem.addWithoutRegistry(subId + (id shl 6), desc)
        }
        // 4 taken
        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Switch with LED")
            desc = ElectricalSwitchDescriptor(
                name, Eln.instance.stdCableRenderSignal, Eln.obj.getObj("ledswitch"), Eln.SVU, Eln.SVP, 0.02,
                Eln.SVU * 1.5, Eln.SVP * 1.2, Eln.cableThermalLoadInitializer.copy(), true
            ).signal()
            Eln.sixNodeItem.addWithoutRegistry(subId + (id shl 6), desc)
        }
    }

    private fun registerSixNodeMisc(id: Int) {
        var subId: Int
        var name: String
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Modbus RTU")
            val desc = ModbusRtuDescriptor(
                name, Eln.obj.getObj("RTU")

            )
            if (Eln.modbusEnable) {
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            } else {
                Eln.sixNodeItem.addWithoutRegistry(subId + (id shl 6), desc)
            }
        }

        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Analog Watch")
            val desc = ElectricalWatchDescriptor(
                name, Eln.obj.getObj("WallClock"),
                20000.0 / (3600 * 40)
            ).signal()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 5
            name = I18N.TR_NAME(I18N.Type.NONE, "Digital Watch")
            val desc = ElectricalWatchDescriptor(
                name, Eln.obj.getObj("DigitalWallClock"),
                20000.0 / (3600 * 15)
            ).signal()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 6
            name = I18N.TR_NAME(I18N.Type.NONE, "Digital Display")
            val desc = ElectricalDigitalDisplayDescriptor(
                name, Eln.obj.getObj(
                    "DigitalDisplay"
                )
            ).signal()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }



        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Tutorial Sign")
            val desc = TutorialSignDescriptor(name, Eln.obj.getObj("TutoPlate")).other()
            desc.hideFromCreative()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalManager(id: Int) {
        var subId: Int
        var name: String

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Breaker")
            val desc = ElectricalBreakerDescriptor(name, Eln.obj.getObj("ElectricalBreaker"))
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Energy Meter")
            val desc = EnergyMeterDescriptor(name, Eln.obj.getObj("EnergyMeter"), 8, 0)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 5
            name = I18N.TR_NAME(I18N.Type.NONE, "Advanced Energy Meter")
            val desc = EnergyMeterDescriptor(name, Eln.obj.getObj("AdvancedEnergyMeter"), 7, 8)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 12
            name = I18N.TR_NAME(I18N.Type.NONE, "MQTT Energy Meter")
            val desc = EnergyMeterDescriptor(
                name,
                Eln.obj.getObj("MqttEnergyMeter"),
                8,
                0,
                MqttEnergyMeterElement::class.java,
                MqttEnergyMeterRender::class.java
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 6
            name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Fuse Holder")
            val desc = ElectricalFuseHolderDescriptor(
                name, Eln.obj.getObj(
                    "ElectricalFuse"
                )
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 7
            name = I18N.TR_NAME(I18N.Type.NONE, "Lead Fuse for low voltage cables")
            val desc = ElectricalFuseDescriptor(
                name, Eln.instance.lowVoltageCableDescriptor, Eln.obj.getObj(
                    "ElectricalFuse"
                )
            )
            Eln.sharedItem.addElement(subId + (id shl 6), desc)
        }
        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Lead Fuse for medium voltage cables")
            val desc = ElectricalFuseDescriptor(
                name, Eln.instance.meduimVoltageCableDescriptor,
                Eln.obj.getObj("ElectricalFuse")
            )
            Eln.sharedItem.addElement(subId + (id shl 6), desc)
        }
        run {
            subId = 9
            name = I18N.TR_NAME(I18N.Type.NONE, "Lead Fuse for high voltage cables")
            val desc = ElectricalFuseDescriptor(
                name, Eln.instance.highVoltageCableDescriptor,
                Eln.obj.getObj("ElectricalFuse")
            )
            Eln.sharedItem.addElement(subId + (id shl 6), desc)
        }
        run {
            subId = 10
            name = I18N.TR_NAME(I18N.Type.NONE, "Lead Fuse for very high voltage cables")
            val desc = ElectricalFuseDescriptor(
                name, Eln.instance.veryHighVoltageCableDescriptor,
                Eln.obj.getObj("ElectricalFuse")
            )
            Eln.sharedItem.addElement(subId + (id shl 6), desc)
        }
        run {
            subId = 11
            name = I18N.TR_NAME(I18N.Type.NONE, "Blown Lead Fuse")
            val desc = ElectricalFuseDescriptor(name, null, Eln.obj.getObj("ElectricalFuse"))
            BlownFuse = desc
            Eln.sharedItem.addWithoutRegistry(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalSensor(id: Int) {
        var subId: Int
        var name: String?
        var desc: ElectricalSensorDescriptor

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Probe")
            desc = ElectricalSensorDescriptor(name, "electricalsensor", false)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Voltage Probe")
            desc = ElectricalSensorDescriptor(name, "voltagesensor", true)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerThermalSensor(id: Int) {
        var subId: Int
        var name: String?
        var desc: ThermalSensorDescriptor

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Thermal Probe")
            desc = ThermalSensorDescriptor(name, Eln.obj.getObj("thermalsensor"), false)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Temperature Probe")
            desc = ThermalSensorDescriptor(name, Eln.obj.getObj("temperaturesensor"), true)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalVuMeter(id: Int) {
        var subId: Int
        var name: String
        var desc: ElectricalVuMeterDescriptor
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Analog vuMeter")
            desc = ElectricalVuMeterDescriptor(name, "Vumeter", false)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "LED vuMeter")
            desc = ElectricalVuMeterDescriptor(name, "Led", true)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 9
            name = I18N.TR_NAME(I18N.Type.NONE, "Multicolor LED vuMeter")
            desc = ElectricalVuMeterDescriptor(name, "Led", false)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalAlarm(id: Int) {
        var subId: Int
        var name: String?
        var desc: ElectricalAlarmDescriptor
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Nuclear Alarm")
            desc = ElectricalAlarmDescriptor(name, Eln.obj.getObj("alarmmedium"), 7, "eln:alarma", 11.0, 1f)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Standard Alarm")
            desc = ElectricalAlarmDescriptor(
                name, Eln.obj.getObj("alarmmedium"), 7, "eln:smallalarm_critical", 1.2,
                2f
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalEnvironmentalSensor(id: Int) {
        var subId: Int
        var name: String
        run {
            var desc: ElectricalLightSensorDescriptor
            run {
                subId = 0
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Daylight Sensor")
                desc = ElectricalLightSensorDescriptor(name, Eln.obj.getObj("daylightsensor"), true)
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
            run {
                subId = 1
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Light Sensor")
                desc = ElectricalLightSensorDescriptor(name, Eln.obj.getObj("lightsensor"), false)
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ElectricalWeatherSensorDescriptor
            run {
                subId = 4
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Weather Sensor")
                desc = ElectricalWeatherSensorDescriptor(name, Eln.obj.getObj("electricalweathersensor"))
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ElectricalHumiditySensorDescriptor
            run {
                subId = 5
                name = I18N.TR_NAME(I18N.Type.NONE, "Humidity Sensor")
                desc = ElectricalHumiditySensorDescriptor(name, Eln.obj.getObj("electricalweathersensor"))
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ThermometerSensorDescriptor
            run {
                subId = 6
                name = I18N.TR_NAME(I18N.Type.NONE, "Thermometer Sensor")
                desc = ThermometerSensorDescriptor(name, Eln.obj.getObj("electricalweathersensor"))
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ElectricalWindSensorDescriptor
            run {
                subId = 8
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Anemometer Sensor")
                desc = ElectricalWindSensorDescriptor(name, Eln.obj.getObj("Anemometer"), 25.0)
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ElectricalEntitySensorDescriptor
            run {
                subId = 12
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Entity Sensor")
                desc = ElectricalEntitySensorDescriptor(name, Eln.obj.getObj("ProximitySensor"), 10.0)
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ElectricalFireDetectorDescriptor
            run {
                subId = 13
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Fire Detector")
                desc = ElectricalFireDetectorDescriptor(name, Eln.obj.getObj("FireDetector"), 15.0, false)
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ElectricalFireDetectorDescriptor
            run {
                subId = 14
                name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Fire Buzzer")
                desc = ElectricalFireDetectorDescriptor(name, Eln.obj.getObj("FireDetector"), 15.0, true)
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
        run {
            var desc: ScannerDescriptor
            run {
                subId = 15
                name = I18N.TR_NAME(I18N.Type.NONE, "Scanner")
                desc = ScannerDescriptor(name, Eln.obj.getObj("scanner"))
                Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
            }
        }
    }

    private fun registerElectricalRedstone(id: Int) {
        var subId: Int
        var name: String?
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Redstone-to-Voltage Converter")
            val desc = ElectricalRedstoneInputDescriptor(name, Eln.obj.getObj("redtoele"))
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Voltage-to-Redstone Converter")
            val desc = ElectricalRedstoneOutputDescriptor(name, Eln.obj.getObj("eletored"))
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalGate(id: Int) {
        var subId: Int
        var name: String?
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Electrical Timer")
            val desc = ElectricalTimeoutDescriptor(name, Eln.obj.getObj("electricaltimer"))
            desc.setTickSound("eln:timer", 0.01f)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Processor")
            val desc = ElectricalMathDescriptor(name, Eln.obj.getObj("PLC"))
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 5
            name = I18N.TR_NAME(I18N.Type.NONE, "MQTT Signal Controller")
            val desc = MqttSignalControllerDescriptor(name, Eln.obj.getObj("MqttSignalController"))
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerWirelessSignal(id: Int) {
        var subId: Int
        var name: String?

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Wireless Signal Receiver")
            val desc = WirelessSignalRxDescriptor(name, Eln.obj.getObj("wirelesssignalrx"))
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Wireless Signal Transmitter")
            val desc =
                WirelessSignalTxDescriptor(name, Eln.obj.getObj("wirelesssignaltx"), Eln.wirelessTxRange)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 16
            name = I18N.TR_NAME(I18N.Type.NONE, "Wireless Signal Repeater")
            val desc =
                WirelessSignalRepeaterDescriptor(name, Eln.obj.getObj("wirelesssignalrepeater"), Eln.wirelessTxRange)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalDataLogger(id: Int) {
        var subId: Int
        var name: String?
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Data Logger")
            val desc =
                ElectricalDataLoggerDescriptor(name, true, "DataloggerCRTFloor", 1f, 0.5f, 0f, "§6")
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Modern Data Logger")
            val desc =
                ElectricalDataLoggerDescriptor(name, true, "FlatScreenMonitor", 0.0f, 1f, 0.0f, "§a")
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 2
            name = I18N.TR_NAME(I18N.Type.NONE, "Industrial Data Logger")
            val desc =
                ElectricalDataLoggerDescriptor(name, false, "IndustrialPanel", 0.25f, 0.5f, 1f, "§f")
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalRelay(id: Int) {
        var subId: Int
        var name: String?
        var desc: ElectricalRelayDescriptor

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Low Voltage Relay")
            desc = ElectricalRelayDescriptor(name, Eln.obj.getObj("RelayBig"), Eln.instance.lowVoltageCableDescriptor)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Medium Voltage Relay")
            desc = ElectricalRelayDescriptor(name, Eln.obj.getObj("RelayBig"), Eln.instance.meduimVoltageCableDescriptor)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 2
            name = I18N.TR_NAME(I18N.Type.NONE, "High Voltage Relay")
            desc = ElectricalRelayDescriptor(name, Eln.obj.getObj("relay800"), Eln.instance.highVoltageCableDescriptor)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 3
            name = I18N.TR_NAME(I18N.Type.NONE, "Very High Voltage Relay")
            desc = ElectricalRelayDescriptor(name, Eln.obj.getObj("relay800"), Eln.instance.veryHighVoltageCableDescriptor)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }

        run {
            subId = 4
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Relay")
            desc = ElectricalRelayDescriptor(name, Eln.obj.getObj("RelaySmall"), Eln.instance.signalCableDescriptor)
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerElectricalGateSource(id: Int) {
        var subId: Int
        var name: String?

        val signalsourcepot = ElectricalGateSourceRenderObj(
            Eln.obj.getObj(
                "signalsourcepot"
            )
        )
        val ledswitch = ElectricalGateSourceRenderObj(Eln.obj.getObj("ledswitch"))

        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Trimmer")
            val desc = ElectricalGateSourceDescriptor(
                name, signalsourcepot, false,
                "trimmer"
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 1
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Switch")
            val desc = ElectricalGateSourceDescriptor(
                name, ledswitch, true,
                if (Eln.noSymbols) "signalswitch" else "switch"
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 8
            name = I18N.TR_NAME(I18N.Type.NONE, "Signal Button")
            val desc = ElectricalGateSourceDescriptor(name, ledswitch, true, "button")
            desc.setWithAutoReset()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 12
            name = I18N.TR_NAME(I18N.Type.NONE, "Wireless Button")
            val desc = WirelessSignalSourceDescriptor(
                name, ledswitch, Eln.wirelessTxRange,
                true
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
        run {
            subId = 16
            name = I18N.TR_NAME(I18N.Type.NONE, "Wireless Switch")
            val desc = WirelessSignalSourceDescriptor(
                name, ledswitch, Eln.wirelessTxRange,
                false
            )
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), desc)
        }
    }

    private fun registerLogicalGates(id: Int) {
        val model = Eln.obj.getObj("LogicGates")
        Eln.sixNodeItem.addDescriptor(
            0 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "NOT Chip"), model, "NOT",
                Not::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            1 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "AND Chip"), model, "AND",
                And::class.java
            )
        )
        Eln.sixNodeItem.addDescriptor(
            2 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "NAND Chip"), model,
                "NAND",
                Nand::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            3 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "OR Chip"), model, "OR",
                Or::class.java
            )
        )
        Eln.sixNodeItem.addDescriptor(
            4 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "NOR Chip"), model, "NOR",
                Nor::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            5 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "XOR Chip"), model, "XOR",
                Xor::class.java
            )
        )
        Eln.sixNodeItem.addDescriptor(
            6 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "XNOR Chip"), model,
                "XNOR",
                XNor::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(7 + (id shl 6), PalDescriptor(I18N.TR_NAME(I18N.Type.NONE, "PAL Chip"), model))

        Eln.sixNodeItem.addDescriptor(
            8 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Schmitt Trigger Chip"),
                model, "SCHMITT", SchmittTrigger::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            9 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "D Flip Flop Chip"),
                model, "DFF", DFlipFlop::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            10 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Oscillator Chip"),
                model, "OSC", Oscillator::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            11 + (id shl 6), LogicGateDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "JK Flip Flop Chip"),
                model, "JKFF", JKFlipFlop::class.java
            )
        )
    }

    private fun registerAnalogChips(id: Int) {
        val baseId = id shl 6
        // TODO: Breaking change! These should be using a subId; the numbers here are not being shifted properly and might overlap.

        val model = Eln.obj.getObj("AnalogChips")
        Eln.sixNodeItem.addDescriptor(
            baseId + 0, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "OpAmp"), model, "OP",
                OpAmp::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            baseId + 1, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "PID Regulator"), model, "PID",
                PIDRegulator::class.java,
                PIDRegulatorElement::class.java,
                PIDRegulatorRender::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            baseId + 2, AnalogChipDescriptor(
                I18N.TR_NAME(
                    I18N.Type.NONE, "Voltage controlled sawtooth " +
                            "oscillator"
                ), model, "VCO-SAW", VoltageControlledSawtoothOscillator::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            baseId + 3, AnalogChipDescriptor(
                I18N.TR_NAME(
                    I18N.Type.NONE, "Voltage controlled sine " +
                            "oscillator"
                ), model, "VCO-SIN", VoltageControlledSineOscillator::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            baseId + 4, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Amplifier"), model, "AMP",
                Amplifier::class.java,
                AmplifierElement::class.java,
                AmplifierRender::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            baseId + 5, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Voltage controlled amplifier"),
                model, "VCA", VoltageControlledAmplifier::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            id + 6, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Configurable summing unit"),
                model, "SUM", SummingUnit::class.java, SummingUnitElement::class.java, SummingUnitRender::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            id + 7, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Sample and hold"), model, "SAH",
                SampleAndHold::class.java
            )
        )

        Eln.sixNodeItem.addDescriptor(
            id + 8, AnalogChipDescriptor(
                I18N.TR_NAME(I18N.Type.NONE, "Lowpass filter"), model, "LPF",
                Filter::class.java,
                FilterElement::class.java,
                FilterRender::class.java
            )
        )
    }

    private fun registerBatteryCharger(id: Int) {
        var subId: Int
        var completId: Int
        var name: String?

        var descriptor: BatteryChargerDescriptor
        run {
            subId = 0
            completId = subId + (id shl 6)
            name = I18N.TR_NAME(I18N.Type.NONE, "Weak 50V Battery Charger")
            descriptor = BatteryChargerDescriptor(
                name, Eln.obj.getObj("batterychargera"), Eln.instance.lowVoltageCableDescriptor,
                Eln.LVU, 200.0
            )
            Eln.sixNodeItem.addDescriptor(completId, descriptor)
        }
        run {
            subId = 1
            completId = subId + (id shl 6)
            name = I18N.TR_NAME(I18N.Type.NONE, "50V Battery Charger")
            descriptor = BatteryChargerDescriptor(
                name, Eln.obj.getObj("batterychargera"), Eln.instance.lowVoltageCableDescriptor,
                Eln.LVU, 400.0
            )
            Eln.sixNodeItem.addDescriptor(completId, descriptor)
        }
        run {
            subId = 4
            completId = subId + (id shl 6)
            name = I18N.TR_NAME(I18N.Type.NONE, "200V Battery Charger")
            descriptor = BatteryChargerDescriptor(
                name, Eln.obj.getObj("batterychargera"),
                Eln.instance.meduimVoltageCableDescriptor, Eln.MVU, 1000.0
            )
            Eln.sixNodeItem.addDescriptor(completId, descriptor)
        }
    }

    private fun registerTreeResinCollector(id: Int) {
        var subId: Int
        var completId: Int
        var name: String?

        var descriptor: TreeResinCollectorDescriptor
        run {
            subId = 0
            completId = subId + (id shl 6)
            name = I18N.TR_NAME(I18N.Type.NONE, "Tree Resin Collector")
            descriptor = TreeResinCollectorDescriptor(name, Eln.obj.getObj("treeresincolector")).machines()
            Eln.sixNodeItem.addDescriptor(completId, descriptor)
        }
    }

    fun registerPortableNaN() {
        var subId: Int
        var name: String
        val id = 125
        run {
            subId = 0
            name = I18N.TR_NAME(I18N.Type.NONE, "Portable NaN")
            Eln.stdPortableNaN = CableRenderDescriptor("eln", "sprites/nan.png", 3.95f, 0.95f)
            Eln.portableNaNDescriptor = PortableNaNDescriptor(name, Eln.stdPortableNaN).creative()
            Eln.sixNodeItem.addDescriptor(subId + (id shl 6), Eln.portableNaNDescriptor)
        }
    }
}

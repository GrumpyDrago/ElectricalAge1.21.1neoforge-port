package mods.eln.gridnode.transformer

import mods.eln.compat.*

import mods.eln.gridnode.GridRender
import mods.eln.misc.SlewLimiter
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sound.LoopedSound
import net.minecraft.client.resources.sounds.SoundInstance
import java.io.DataInputStream

class GridTransformerRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) : GridRender(entity, descriptor) {
    val desc = descriptor as GridTransformerDescriptor
    private var load = SlewLimiter(0.5f)

    init {
        addLoopedSound(object : LoopedSound("eln:Transformer", coordinate(), SoundInstance.Attenuation.LINEAR) {
            override fun getVolume() = mods.eln.sound.Hum.volume(energised, load.position)
            override fun getPitch() = mods.eln.sound.Hum.pitch(load.position)
        })
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        load.target = Math.abs(stream.readFloat())
        energised = stream.readBoolean()
    }

    /** Whether it has a voltage on it, so it hums even with no load. */
    private var energised = false

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        load.step(deltaT)
    }
}

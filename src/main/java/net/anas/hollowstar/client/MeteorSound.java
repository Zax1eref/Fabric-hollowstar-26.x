package net.anas.hollowstar.client;

import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Meteor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The roar of a falling meteor. It gets louder on the way down and can be heard from much further than other sounds. */
class MeteorSound extends AbstractTickableSoundInstance {
    private static final double RANGE = 260;

    private final Meteor meteor;

    MeteorSound(Meteor meteor) {
        super(ModSounds.METEOR_FALL, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.meteor = meteor;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.pitch = 1;
        this.follow();
    }

    @Override
    public void tick() {
        if (this.meteor.isRemoved()) {
            this.stop();
        } else {
            this.follow();
        }
    }

    /** Far sounds would be silent, so this one plays close to the listener on the side where the meteor is. */
    private void follow() {
        Vec3 ear = Minecraft.getInstance().gameRenderer.mainCamera().position();
        Vec3 way = this.meteor.position().subtract(ear);
        this.volume = Mth.clamp((float) (1.15 - way.length() / RANGE), 0.05F, 1);
        Vec3 near = ear.add(way.normalize().scale(4));
        this.x = near.x;
        this.y = near.y;
        this.z = near.z;
    }
}

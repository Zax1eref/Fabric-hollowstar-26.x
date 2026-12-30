package net.anas.hollowstar;

import net.anas.hollowstar.infection.PlayerInfection;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** What medicine leaves behind in the blood. {@link PlayerInfection} looks at both. */
public final class ModEffects {
    /** The infection grows slowly and its symptoms are one step milder. */
    public static final Holder<MobEffect> SUPPRESSED = effect("suppressed", 0x4f8fe0);
    /** Nothing new gets in. */
    public static final Holder<MobEffect> VACCINATED = effect("vaccinated", 0xe8b84a);

    /** Parasites take the player for one of their own, until the player strikes. */
    public static final Holder<MobEffect> KIN = effect("kin", 0x2a48c0);

    private ModEffects() {
    }

    static void register() {
        // Loading the class registers everything above.
    }

    private static Holder<MobEffect> effect(String name, int colour) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, HollowStar.id(name), new MobEffect(MobEffectCategory.BENEFICIAL, colour) {
        });
    }
}

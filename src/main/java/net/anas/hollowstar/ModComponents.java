package net.anas.hollowstar;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;

/** What items of this mod remember. */
public final class ModComponents {
    /** Ticks of fire left in a flamethrower. */
    public static final DataComponentType<Integer> FUEL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HollowStar.id("fuel"),
            DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Something grows in this food or block. */
    public static final DataComponentType<Unit> ROTTEN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HollowStar.id("rotten"),
            DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).build());

    private ModComponents() {
    }

    static void register() {
        // Loading the class registers everything above.
    }
}

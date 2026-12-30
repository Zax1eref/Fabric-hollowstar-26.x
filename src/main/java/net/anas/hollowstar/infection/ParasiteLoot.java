package net.anas.hollowstar.infection;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModItems;
import net.anas.hollowstar.food.Rot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** What grew inside a parasite. It drops on top of the things its host always dropped. The tables are written by tools/data/build.py. */
public final class ParasiteLoot {
    private static final ResourceKey<LootTable> HEALTHY = table("healthy_carcass");
    /** Killing one slime means killing up to 16 small ones, and only those drop anything. */
    private static final float CUBE_SHARE = 0.2F;

    private ParasiteLoot() {
    }

    private static ResourceKey<LootTable> table(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, HollowStar.id("parasite/" + name));
    }

    /** Called when something dies and is allowed to drop loot. */
    public static void drop(ServerLevel level, LivingEntity dead, DamageSource cause, boolean byPlayer) {
        roll(level, dead, cause, byPlayer, item -> dead.spawnAtLocation(level, item));
    }

    /** Meat that a parasite lived in is not food for long. At first it still looks a little like it. */
    public static ItemStack spoil(LivingEntity dead, ItemStack drop) {
        if (Infection.stage(dead) <= 1 && Rot.infect(drop)) {
            return drop;
        }
        return drop.has(DataComponents.FOOD) ? new ItemStack(ModItems.INFECTED_TISSUE, drop.getCount()) : drop;
    }

    /** What is still inside the body for somebody with a knife. */
    static List<ItemStack> remains(ServerLevel level, LivingEntity dead, DamageSource cause) {
        List<ItemStack> remains = new ArrayList<>();
        if (Infection.isParasite(dead)) {
            roll(level, dead, cause, false, remains::add);
        } else {
            dead.dropFromLootTable(level, cause, false, HEALTHY, remains::add);
        }
        return remains;
    }

    private static void roll(ServerLevel level, LivingEntity dead, DamageSource cause, boolean byPlayer, Consumer<ItemStack> to) {
        if (Infection.stage(dead) == 0 || Infection.isLarva(dead)) {
            return; // larvae and hearts have a loot table of their own
        }
        if (dead instanceof AbstractCubeMob cube && (!cube.isTiny() || dead.getRandom().nextFloat() > CUBE_SHARE)) {
            return;
        }
        dead.dropFromLootTable(level, cause, byPlayer, table("stage_" + Infection.stage(dead)), to);
    }

    /** Whoever grew for longer teaches more. */
    public static int experience(Entity dead, int usual) {
        int stage = Infection.stage(dead);
        return stage == 0 || Infection.isLarva(dead) ? usual : Math.max(usual, 3 + 4 * stage);
    }
}

package net.anas.hollowstar;

import net.anas.hollowstar.food.Rot;
import net.anas.hollowstar.apex.Ascent;
import net.anas.hollowstar.hive.Hives;
import net.anas.hollowstar.infection.InfectionEvents;
import net.anas.hollowstar.meteor.Meteors;
import net.anas.hollowstar.mind.Descent;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.taint.Taint;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class HollowStar implements ModInitializer {
    public static final String MOD_ID = "hollowstar";

    @Override
    public void onInitialize() {
        ModSounds.register();
        ModParticles.register();
        ModEffects.register();
        ModComponents.register();
        ModEntities.register();
        ModBlocks.register();
        Taint.register();
        Hives.register();
        Ascent.register();
        Descent.register();
        ModItems.register();
        Rot.register();
        InfectionEvents.register();
        Meteors.register();
        Outbreak.register();
        HollowStarCommand.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

package net.anas.hollowstar.client;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.client.taint.TaintClient;
import net.anas.hollowstar.entity.Meteor;
import net.anas.hollowstar.item.JournalItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class HollowStarClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModEntities.PARASITES.forEach((kind, type) -> EntityRenderers.register(type, context -> new ParasiteRenderer(context, kind)));
        EntityRenderers.register(ModEntities.CARCASS, CarcassRenderer::new);
        EntityRenderers.register(ModEntities.METEOR, MeteorRenderer::new);
        EntityRenderers.register(ModEntities.RISEN_PLAYER, RisenRenderer::new);
        EntityRenderers.register(ModEntities.SHOT, ShotRenderer::new);
        EntityRenderers.register(ModEntities.BLIGHT, BlightRenderer::new);
        EntityRenderers.register(ModEntities.HIVE_HEART, HeartRenderer::new);
        EntityRenderers.register(ModEntities.CHRYSALIS, ChrysalisRenderer::new);
        ModEntities.APEXES.forEach((kind, type) -> EntityRenderers.register(type, context -> new ApexRenderer(context, kind)));
        ModEntities.BROODS.forEach((kind, type) -> EntityRenderers.register(type, context -> new BroodRenderer(context, kind)));
        EntityRenderers.register(ModEntities.HIVE_MIND, HiveMindRenderer::new);
        EntityRenderers.register(ModEntities.PURGE_GRENADE, ThrownItemRenderer::new);
        EntityRenderers.register(ModEntities.INFERNO, NoopRenderer::new);
        JournalItem.opener = JournalScreen::open;
        TaintClient.register();
        Mote.register();
        SickSight.register();
        SecondFace.register();
        HollowStarSky.register();
        ClientTickEvents.END_CLIENT_TICK.register(HeldView::tick);
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Meteor meteor) {
                Minecraft.getInstance().getSoundManager().play(new MeteorSound(meteor));
            }
        });
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, layers, context) -> {
            if (!(renderer instanceof ParasiteRenderer) && !(renderer instanceof WholeRenderer)) {
                add(layers, renderer);
            }
        });
    }

    /** The callback does not know which render state and model belong together, but the renderer guarantees that they do. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(LivingEntityRenderLayerRegistrationCallback.RegistrationHelper layers, LivingEntityRenderer renderer) {
        layers.register(new InfectedLayer(renderer));
    }
}

package net.anas.hollowstar.client;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;

/** Not an avatar state on purpose: the game draws everything that has one with the renderer for living players. */
final class RisenRenderState extends HumanoidRenderState {
    PlayerSkin skin = DefaultPlayerSkin.getDefaultSkin();
    int seed;
    /** 1 on the ground, 0 on its feet. */
    float lying;
    /** 1 with the arms raised for a fight. */
    float hunting;
}

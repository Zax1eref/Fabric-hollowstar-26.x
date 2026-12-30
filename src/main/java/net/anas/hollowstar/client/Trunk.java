package net.anas.hollowstar.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/**
 * What else the trunk does on its springs.
 *
 * @param rise    up, in heights of the body
 * @param back    back, in widths of the body
 * @param rear    up on the hind legs, in radians
 * @param stretch taller and thinner, or flatter below 0
 * @param grow    larger
 */
record Trunk(float rise, float back, float rear, float stretch, float grow) {
    static final RenderStateDataKey<Trunk> KEY = RenderStateDataKey.create(() -> "hollowstar:trunk");
    static final Trunk STILL = new Trunk(0, 0, 0, 0, 0);
}

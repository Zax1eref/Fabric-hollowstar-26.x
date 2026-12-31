package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.anas.hollowstar.apex.Apex;
import net.anas.hollowstar.apex.ApexKind;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** How a taken body carries itself. The trunk leans, rolls and dips over its legs, which stay under it, see {@link Limb}. */
public enum Gait {
    /** On two legs: drags itself from one leg to the other. Bends down at the hips to eat. */
    SHAMBLE(true, 44, 10),
    /** Heavy, on four legs: rolls from side to side. */
    LUMBER(true, 17, 7),
    /** Low and long: the back snakes. */
    PROWL(true, 17, 8),
    /** On many legs: quick, close to the ground, up and down. */
    SCUTTLE(true, 14, 8),
    /** Jumps, or walks like a bird. */
    HOP(true, 16, 8),
    /** Hangs in the air. */
    FLOAT(false, 28, 11),
    /** Winds through the water. */
    SWIM(false, 24, 10),
    /** Has no bones. */
    SQUIRM(false, 15, 9),
    /** Weighs as much as a house. Leans over one side, lets itself fall on it, and the ground takes the blow. */
    HEAVE(true, 12, 4);

    private static final Map<String, Gait> OF = new HashMap<>();
    private static final Map<EntityType<?>, Gait> FOUND = new HashMap<>();
    /** Models of the game whose legs run faster than {@link Momentum#STEP} for the same way: at a run they were only a blur. */
    private static final Map<String, Float> RATES = Map.of("warden", 0.8662F, "hoglin", 1F, "zoglin", 1F, "spider", 1.3324F, "cave_spider", 1.3324F, "infected_spider", 1.3324F,
            "sniffer", 1.41F, "strider", 1.5F, "armadillo", 3.55F, "turtle", 5F);
    private static final Map<ModelPart, Float> HIPS = new WeakHashMap<>();
    /** For each stage how far one step goes, in blocks of the model, and which part of a step of its trunk that is: 0 if it rolls. */
    private static final Map<ApexKind, float[]> STRIDES = new EnumMap<>(ApexKind.class);

    static {
        put(SHAMBLE, "zombie husk drowned giant zombie_villager zombified_piglin skeleton stray bogged parched wither_skeleton piglin piglin_brute villager wandering_trader evoker vindicator"
                + " pillager illusioner witch enderman iron_golem copper_golem snow_golem creaking warden risen_player strider infected_zombie stalker healer spitter screamer");
        put(LUMBER, "cow mooshroom pig sheep goat horse donkey mule skeleton_horse zombie_horse camel camel_husk llama trader_llama panda polar_bear sniffer ravager hoglin zoglin creeper"
                + " infected_cow infected_pig bulwark bloater");
        put(PROWL, "wolf cat ocelot fox axolotl");
        put(SCUTTLE, "spider cave_spider silverfish endermite armadillo turtle infected_spider larva parasite_larva hugger burrower queen");
        put(HOP, "rabbit frog chicken");
        put(FLOAT, "parrot bat bee allay vex phantom ghast happy_ghast blaze breeze wither ender_dragon apex_wings flyer hive_mind");
        put(SWIM, "cod salmon tropical_fish pufferfish squid glow_squid dolphin nautilus zombie_nautilus guardian elder_guardian tadpole");
        put(SQUIRM, "slime magma_cube sulfur_cube shulker tendril sunface ribtrap lungbloom");
        put(HEAVE, "apex_people apex_beasts apex_water apex_nether apex_things");
        stride(ApexKind.PEOPLE, 2.4F, 1, 0.8F, 1, 0.72F, 0.5F);
        stride(ApexKind.BEASTS, 1, 0, 2.4F, 1, 0.3F, 0.25F);
        stride(ApexKind.WINGS, 1.6F, 1, 1.6F, 1, 1.6F, 1);
        stride(ApexKind.WATER, 1.7F, 1, 2, 1, 0.27F, 0.25F);
        stride(ApexKind.NETHER, 3, 1, 1.3F, 1, 0.26F, 0.25F);
        stride(ApexKind.THINGS, 2.5F, 1, 2.4F, 1, 2.8F, 1);
    }

    /** The legs stand on the ground. */
    final boolean stands;
    /** Whether they can run, and whether the front legs go together and the hind legs too when they do. */
    final boolean runs = !this.name().equals("HEAVE");
    final boolean gallops = this.name().equals("LUMBER") || this.name().equals("PROWL");
    private final float bend;
    private final float peck;

    Gait(boolean stands, float bend, float peck) {
        this.stands = stands;
        this.bend = bend;
        this.peck = peck;
    }

    private static void put(Gait gait, String mobs) {
        for (String mob : mobs.split(" ")) {
            OF.put(mob, gait);
        }
    }

    private static void stride(ApexKind kind, float... legsAndTreads) {
        STRIDES.put(kind, legsAndTreads);
    }

    static float rate(EntityType<?> type) {
        return RATES.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), Momentum.STEP);
    }

    static Gait of(EntityType<?> type) {
        return FOUND.computeIfAbsent(type, t -> OF.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath(), t.getHeight() > t.getWidth() * 1.8F ? SHAMBLE : LUMBER));
    }

    /** Moves the trunk of this mob. `h` is the height of its body before it is scaled. */
    public static void sway(PoseStack pose, ParasiteRenderState motion, LivingEntityRenderState state, ModelPart root, float h) {
        of(state.entityType).sway(pose, motion, state.boundingBoxWidth / state.scale, h, hips(state.entityType, root, h));
    }

    static float hips(EntityType<?> type, ModelPart root, float h) {
        float hips = of(type).stands ? HIPS.computeIfAbsent(root, Sculpt::hips) : 0;
        return hips > 0 ? hips : h * 0.45F;
    }

    /** How long the legs of this mob are, in blocks. */
    static float leg(LivingEntity entity, LivingEntityRenderState state, ParasiteRenderState motion, ModelPart root) {
        if (entity instanceof Apex apex) {
            float[] strides = STRIDES.get(apex.kind());
            int i = 2 * (apex.stage() - Apex.FIRST);
            motion.tread = strides[i + 1];
            return strides[i] * state.scale;
        }
        return Math.max(0.15F, hips(state.entityType, root, state.boundingBoxHeight / state.scale) * state.scale);
    }

    /**
     * Moves the trunk. The origin is at the feet, up is y and the front is -z.
     *
     * @param w   the width of the body
     * @param h   its height
     * @param hip how high the legs are, in the same blocks
     */
    private void sway(PoseStack pose, ParasiteRenderState s, float w, float h, float hip) {
        float g = s.gait;
        float go = s.stride;
        float still = 1 - 0.6F * go;
        float f = s.flow;
        float eat = s.eat;
        float nod = ParasiteRenderState.nod(s.bites);
        float limp = (s.seed & 1) == 0 ? 1 : -1; // one leg is always worse than the other
        float own = 0.85F + (s.seed * 0x9E3779B9 >>> 24) / 255F * 0.35F;

        float run = s.run * s.ease;

        float pitch = (this.bend + this.peck * nod) * eat;
        float roll = 5 * Mth.sin(Mth.PI * s.bites) * eat;
        float yaw = 8 * Mth.sin(Mth.PI * s.bites + 0.8F) * eat;
        float up = 0;
        float back = 0;
        float stretch = 0;
        switch (this) {
            case SHAMBLE -> {
                float weak = Math.max(0, limp * Mth.sin(g));
                roll += own * ((9 * Mth.sin(g) + 3 * limp * weak) * go + 4 * Mth.sin(f * 0.047F) * still);
                yaw += own * (13 * Mth.cos(g) * go + 5 * Mth.sin(f * 0.029F) * still);
                pitch += own * ((8 + 4.5F * Mth.sin(2 * g + 0.8F) + 9 * weak) * go + 3 * Mth.sin(f * 0.061F) * still);
                up = (0.035F * Mth.cos(g) * Mth.cos(g) - 0.035F * weak) * go + 0.006F * Mth.sin(f * 0.061F);
                back = 0.3F * eat;
                pitch += 15 * s.run + 4 * run * Mth.sin(2 * g + 0.8F); // falls forward from one step into the next
                yaw += 7 * run * Mth.cos(g);
                up += 0.045F * run * Mth.cos(g) * Mth.cos(g);
            }
            case LUMBER -> {
                roll += own * (7 * Mth.sin(g) * go + 2.6F * Mth.sin(f * 0.041F) * still);
                yaw += own * (6.5F * Mth.cos(g) * go + 2.6F * Mth.sin(f * 0.027F) * still);
                pitch += own * ((2 + 4.5F * Mth.sin(2 * g)) * go + 2.3F * Mth.sin(f * 0.053F) * still);
                up = 0.034F * Mth.cos(g) * Mth.cos(g) * go + 0.01F * Mth.sin(f * 0.053F) - 0.04F * eat;
                pitch += 7 * run * Mth.sin(g); // comes down on its front legs and throws itself up from the hind ones
                up += 0.05F * run * (1 + Mth.cos(g));
            }
            case PROWL -> {
                roll += own * (6 * Mth.sin(g) * go + 2.4F * Mth.sin(f * 0.043F) * still);
                yaw += own * (10 * Mth.cos(g) * go + 4 * Mth.sin(f * 0.033F) * still);
                pitch += own * (4 * Mth.sin(2 * g) * go + 2.6F * Mth.sin(f * 0.057F) * still) - 4 * s.rage * (1 - eat);
                up = 0.03F * Mth.cos(g) * Mth.cos(g) * go - 0.05F * s.rage + 0.01F * Mth.sin(f * 0.057F) - 0.04F * eat;
                pitch += 9 * run * Mth.sin(g);
                up += 0.07F * run * (1 + Mth.cos(g));
            }
            case SCUTTLE -> {
                roll += own * (5 * Mth.sin(g) * go + 3.2F * Mth.sin(f * 0.059F) * still);
                yaw += own * (8 * Mth.sin(g * 0.5F) * go + 5 * Mth.sin(f * 0.037F) * still);
                pitch += own * (3 * Mth.sin(g + 1) * go + 4 * Mth.sin(f * 0.048F + 1) * still);
                up = 0.035F * Mth.sin(g) * Mth.sin(g) * go + 0.05F * Mth.sin(f * 0.055F) * still;
                pitch += 6 * s.run;
                yaw += 7 * run * Mth.sin(g * 0.5F);
                up += 0.05F * run * Mth.sin(g) * Mth.sin(g);
            }
            case HOP -> {
                roll += own * (4.5F * Mth.sin(g) * go + 2.6F * Mth.sin(f * 0.049F) * still);
                yaw += own * (5 * Mth.cos(g) * go + 3 * Mth.sin(f * 0.031F) * still);
                pitch += own * (3.4F * Mth.sin(2 * g) * go + 2 * Mth.sin(f * 0.063F) * still) - 26 * s.heave;
                pitch += 12 * s.run;
                up = (0.04F * go + 0.08F * run) * Mth.cos(g) * Mth.cos(g);
                stretch = 0.12F * s.heave;
            }
            case FLOAT -> {
                roll += own * 5.5F * Mth.sin(f * 0.043F);
                yaw += own * 5 * Mth.sin(f * 0.031F);
                pitch += own * 4 * Mth.sin(f * 0.051F + 1) + 24 * s.trail;
                up = 0.05F * Mth.sin(f * 0.067F);
            }
            case SWIM -> {
                yaw += own * 8 * Mth.sin(f * 0.13F) * (0.45F + 0.55F * go);
                roll += own * 7 * Mth.sin(f * 0.061F);
                pitch += own * 4.5F * Mth.sin(f * 0.047F) - 20 * s.heave;
                up = 0.03F * Mth.sin(f * 0.071F);
            }
            case SQUIRM -> {
                roll += own * 4 * Mth.sin(f * 0.07F);
                pitch += own * 4 * Mth.sin(f * 0.053F + 1) + 10 * s.trail;
                yaw += own * 4 * Mth.sin(f * 0.037F);
                stretch = 0.045F * Mth.sin(f * 0.091F) + 0.05F * nod * eat;
            }
            case HEAVE -> {
                float t = g * s.tread;
                float walks = s.tread == 0 ? 0 : s.tread < 1 ? 0.55F * go : go; // what lies on the ground cannot lean as far
                float c = t / Mth.PI - (float) Math.floor(t / Mth.PI); // 0 when a foot comes down
                float thud = (float) Math.exp(-5 * c) * Mth.sin(11 * c);
                roll += 4.2F * Mth.sin(t) * walks + 1.5F * Mth.sin(f * 0.031F) * still;
                yaw += 3.6F * Mth.cos(t) * walks + 1.6F * Mth.sin(f * 0.023F) * still;
                pitch += (2 + 2.2F * Mth.sin(2 * t + 0.6F) + 2.4F * thud) * walks + 1.4F * Mth.sin(f * 0.037F) * still;
                up = (0.026F * Mth.sin(Mth.PI * (float) Math.pow(c, 1.6)) - 0.012F * thud) * walks - 0.03F * eat;
                stretch = 0.011F * Mth.sin(f * 0.043F);
            }
        }
        s.pitch = (s.pitch + pitch * Mth.DEG_TO_RAD) * s.loose;
        s.roll = (s.roll + roll * Mth.DEG_TO_RAD) * s.loose;
        s.yaw = (s.yaw + yaw * Mth.DEG_TO_RAD) * s.loose;
        if (s.loose == 0) {
            return;
        }
        Trunk trunk = s.getDataOrDefault(Trunk.KEY, Trunk.STILL);
        pose.translate(0, (up + trunk.rise()) * h * s.loose, (back + trunk.back()) * w * s.loose);
        if (Mth.abs(trunk.rear()) > 1.0E-3F) { // up on its hind legs
            pose.translate(0, 0, w * 0.4F);
            pose.rotateDegrees(Axis.XP, trunk.rear() * Mth.RAD_TO_DEG);
            pose.translate(0, 0, w * -0.4F);
        }
        stretch += trunk.stretch();
        float wide = (1 + trunk.grow()) * (1 - 0.45F * stretch);
        pose.scale(wide, (1 + trunk.grow()) * (1 + stretch), wide);
        float middle = this.stands ? hip : this == SQUIRM ? 0 : h * 0.5F;
        pose.translate(0, middle, 0);
        pose.rotateDegrees(Axis.YP, -s.yaw * Mth.RAD_TO_DEG);
        pose.rotateDegrees(Axis.ZP, s.roll * Mth.RAD_TO_DEG);
        pose.rotateDegrees(Axis.XP, -s.pitch * Mth.RAD_TO_DEG);
        pose.translate(0, -middle, 0);
        if (!this.stands) {
            s.pitch = s.roll = s.yaw = 0; // legs that hang go with the body
        }
    }

    /** A player with a larva inside: bends over as if they had to be sick, and loses their balance. Mobs do more than that, see {@link Turning}. */
    public static void retch(PoseStack pose, InfectedLook look) {
        float a = ParasiteRenderState.smooth(look.turning() * 1.3F);
        float t = look.time();
        float heave = Math.max(0, Mth.sin(t * 0.14F)) * Math.max(0, Mth.sin(t * 0.031F + look.seed()) + 0.4F);
        pose.rotateDegrees(Axis.YP, 9 * a * Mth.sin(t * 0.047F));
        pose.rotateDegrees(Axis.ZP, 7 * a * Mth.sin(t * 0.073F));
        pose.rotateDegrees(Axis.XP, a * (3 * Mth.sin(t * 0.053F) - 13 * heave));
        pose.scale(1 + 0.05F * a * heave, 1 - 0.07F * a * heave, 1 + 0.05F * a * heave);
    }
}

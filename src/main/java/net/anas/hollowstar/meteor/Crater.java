package net.anas.hollowstar.meteor;

import net.anas.hollowstar.HollowStar;
import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.block.MeteoriteBlock;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.anas.hollowstar.brood.BroodKind;
import net.anas.hollowstar.entity.Meteor;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Pace;
import net.anas.hollowstar.outbreak.Phase;
import net.anas.hollowstar.taint.Creep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything that happens where a meteor hits the ground. */
public final class Crater {
    public static final ResourceKey<DamageType> METEOR_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, HollowStar.id("meteor"));

    private static final int QUIET = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;
    private static final double RIM = 2.2;
    private static final double SCORCH = 5;
    private static final float PURE = 0.4F;

    private final ServerLevel level;
    private final RandomSource random;
    private final BlockPos hit;
    private final int size;
    private final double radius;
    /** Slow waves around the edge, so that no crater is a perfect circle. */
    private final double wave;

    private Crater(ServerLevel level, BlockPos hit, int size) {
        this.level = level;
        this.random = level.getRandom();
        this.hit = hit;
        this.size = size;
        this.radius = radius(size);
        this.wave = this.random.nextDouble() * Math.PI * 2;
    }

    public static double radius(int size) {
        return 3.5 + 1.5 * size;
    }

    public static void strike(ServerLevel level, Meteor meteor, BlockPos hit, int size, int eggs, int larvae) {
        Crater crater = new Crater(level, hit, size);
        crater.blast(meteor);
        boolean dig = level.getGameRules().get(GameRules.MOB_GRIEFING);
        if (dig) {
            crater.dig();
        }
        crater.placeBody(dig);
        if (dig) {
            crater.taint();
        }
        List<BlockPos> spots = crater.spots();
        for (BlockPos pos : spots.subList(0, Math.min(eggs, spots.size()))) {
            // some have ripened on the long way here
            level.setBlock(pos, ModBlocks.PARASITE_EGG.defaultBlockState().setValue(ParasiteEggBlock.HATCH, crater.random.nextInt(3) == 0 ? 1 : 0), Block.UPDATE_ALL);
        }
        List<BlockPos> nests = new ArrayList<>();
        for (int i = 0; i < larvae && !spots.isEmpty(); i++) {
            nests.add(spots.get((eggs + i) % spots.size()));
        }
        if (dig) {
            crater.light(nests);
        }
        if (level.getDifficulty() != Difficulty.PEACEFUL) {
            Phase phase = Outbreak.phase(level);
            for (BlockPos pos : nests) { // not everything that comes from up there needs a host
                BroodKind pure = crater.random.nextFloat() * Pace.slower(level) < PURE ? BroodKind.any(phase, crater.random, kind -> true) : null;
                if (pure == null || Hunts.brood(level, pure, pos) == null) {
                    ParasiteEggBlock.release(level, pos, 1);
                }
            }
        }
    }

    // ------------------------------------------------------------ the blow

    private void blast(Meteor meteor) {
        double x = this.hit.getX() + 0.5;
        double y = this.hit.getY() + 1.5;
        double z = this.hit.getZ() + 0.5;
        DamageSource source = new DamageSource(this.level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(METEOR_DAMAGE), meteor);
        this.level.explode(meteor, source, null, x, y, z, (float) this.radius, false, Level.ExplosionInteraction.NONE);
        // on a slope the middle of the explosion can be inside the hill, which would shelter everything. Nothing shelters from this.
        double crushed = this.radius * 0.6;
        double bottom = this.hit.getY() - this.depth();
        for (LivingEntity living : this.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(new Vec3(x, y, z), crushed * 2, crushed * 2, crushed * 2).expandTowards(0, bottom - y, 0))) {
            double near = 1 - Math.sqrt(living.distanceToSqr(x, Math.clamp(living.getY(), bottom, y), z)) / crushed; // all the way down to where the hole will be
            if (near > 0 && living.isAlive()) {
                living.hurtServer(this.level, source, (float) (10 + (30 + 15 * this.size) * near)); // only what exceeds the explosion counts
            }
        }
        // the explosion itself is only sent to players within 64 blocks
        this.level.playSound(null, x, y, z, ModSounds.METEOR_IMPACT, SoundSource.HOSTILE, 14, 1);
        this.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, x, y, z, 4 * this.size, this.radius * 0.4, 1, this.radius * 0.4, 0);
        this.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, x, y + 1, z, 40 * this.size, this.radius * 0.5, 1.5, this.radius * 0.5, 0.05);
        this.level.sendParticles(ParticleTypes.LAVA, true, true, x, y, z, 40 * this.size, this.radius * 0.3, 0.5, this.radius * 0.3, 0);
        this.level.sendParticles(ParticleTypes.FLAME, true, true, x, y, z, 60 * this.size, this.radius * 0.3, 0.5, this.radius * 0.3, 0.25);
    }

    // ------------------------------------------------------------ the hole

    private double depth() {
        return 1.8 + 0.9 * this.size;
    }

    private double distance(int dx, int dz) {
        double angle = Math.atan2(dz, dx);
        double bend = 0.5 * Math.sin(3 * angle + this.wave) + 0.35 * Math.sin(5 * angle - 2 * this.wave);
        return Math.hypot(dx, dz) + bend * Math.min(1, Math.hypot(dx, dz) / this.radius);
    }

    private int bowl(double distance) {
        return Mth.floor(this.hit.getY() + 0.5 - this.depth() * (1 - Mth.square(distance / this.radius)));
    }

    private void dig() {
        int reach = Mth.ceil(this.radius + SCORCH) + 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double d = this.distance(dx, dz);
                if (d >= this.radius + SCORCH) {
                    continue;
                }
                int x = this.hit.getX() + dx;
                int z = this.hit.getZ() + dz;
                int ground = ground(this.level, x, z);
                if (ground < this.level.getMinY()) {
                    continue;
                }
                // trees and plants first, from the top, so that nothing is left in the air
                boolean trees = d < this.radius + RIM + 1;
                for (int y = this.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1; y > ground; y--) {
                    BlockState state = this.level.getBlockState(pos.set(x, y, z));
                    if (state.getFluidState().isEmpty() && (trees || !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS))) {
                        this.remove(pos);
                    }
                }
                if (d < this.radius) {
                    this.hollow(pos, x, z, d, ground);
                } else {
                    this.edge(pos, x, z, d - this.radius, ground);
                }
            }
        }
    }

    private void hollow(BlockPos.MutableBlockPos pos, int x, int z, double d, int ground) {
        int floor = Math.min(this.bowl(d), ground);
        for (int y = ground; y > floor; y--) {
            this.remove(pos.set(x, y, z));
        }
        for (int y = floor; y > floor - 2; y--) {
            pos.set(x, y, z);
            boolean roof = y == floor && d < this.radius * 0.6; // closes caves under the crater, or the eggs fall in
            if (roof || Meteor.isGround(this.level, pos)) {
                this.replace(pos, this.lining(d / this.radius, y == floor));
            }
        }
    }

    private BlockState lining(double d, boolean top) {
        float roll = this.random.nextFloat();
        if (roll < 0.75 - d) {
            int heat = !top || d > 0.55 ? 1 : 1 + this.random.nextInt(2);
            return ModBlocks.METEORITE_ROCK.defaultBlockState().setValue(MeteoriteBlock.HEAT, heat);
        }
        return roll > 0.94 ? Blocks.BLACKSTONE.defaultBlockState() : ModBlocks.SCORCHED_EARTH.defaultBlockState();
    }

    /** The earth that was thrown out, and the burnt ring around it. */
    private void edge(BlockPos.MutableBlockPos pos, int x, int z, double out, int ground) {
        pos.set(x, ground, z);
        BlockState soil = this.level.getBlockState(pos);
        boolean loose = soil.is(BlockTags.DIRT) || soil.is(BlockTags.SAND) || soil.is(BlockTags.GRASS_BLOCKS) || soil.is(BlockTags.SNOW);
        if (loose && this.random.nextFloat() < 1.15 - out / SCORCH) {
            this.replace(pos, ModBlocks.SCORCHED_EARTH.defaultBlockState());
        }
        if (out < RIM && Math.abs(ground - this.hit.getY()) < 4 && this.level.getFluidState(pos.set(x, ground + 1, z)).isEmpty()) {
            long height = Math.round(1.7 * (1 - out / RIM) + (this.random.nextDouble() - 0.5) * 0.9);
            for (int i = 1; i <= height; i++) {
                this.replace(pos.set(x, ground + i, z), (this.random.nextInt(5) == 0 ? Blocks.COARSE_DIRT : ModBlocks.SCORCHED_EARTH).defaultBlockState());
            }
        }
    }

    /** Something was in the rock, and now it is in the ground around the burnt ring. */
    private void taint() {
        List<BlockPos> ring = new ArrayList<>();
        double reach = this.radius + SCORCH - 1;
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2 * i / 48;
            int x = this.hit.getX() + Mth.floor(Math.cos(angle) * reach);
            int z = this.hit.getZ() + Mth.floor(Math.sin(angle) * reach);
            int y = ground(this.level, x, z);
            if (Math.abs(y - this.hit.getY()) < 12) {
                ring.add(new BlockPos(x, y, z));
            }
        }
        Creep.soak(this.level, ring, 90 + 50 * this.size);
    }

    // ------------------------------------------------------------ what came with it

    private void placeBody(boolean dug) {
        float radius = Meteor.radius(this.size);
        BlockPos center = (dug ? this.hit.atY(this.bowl(0)) : this.hit).above((this.size + 1) / 2);
        int reach = Mth.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            if (Math.sqrt(pos.distSqr(center)) > radius - 0.35 + this.random.nextDouble() * 0.45 || !dug && !this.level.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            int heat = this.random.nextInt(4) == 0 ? MeteoriteBlock.HOTTEST - 1 : MeteoriteBlock.HOTTEST;
            this.replace(pos, ModBlocks.METEORITE_ROCK.defaultBlockState().setValue(MeteoriteBlock.HEAT, heat));
        }
        this.replace(center, ModBlocks.METEORITE_CORE.defaultBlockState().setValue(MeteoriteBlock.HEAT, MeteoriteBlock.HOTTEST));
    }

    /** Free places on the floor of the crater, in random order. */
    private List<BlockPos> spots() {
        List<BlockPos> spots = new ArrayList<>();
        int reach = Mth.floor(this.radius * 0.8);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (Math.hypot(dx, dz) > reach) {
                    continue;
                }
                BlockPos.MutableBlockPos pos = this.hit.offset(dx, 6, dz).mutable();
                while (pos.getY() > this.hit.getY() - 8 && this.level.getBlockState(pos).isAir()) {
                    pos.move(Direction.DOWN);
                }
                BlockPos above = pos.above();
                if (this.level.getBlockState(pos).isFaceSturdy(this.level, pos, Direction.UP) && this.level.getBlockState(above).isAir()) {
                    spots.add(above);
                }
            }
        }
        for (int i = spots.size(); i > 1; i--) {
            Collections.swap(spots, i - 1, this.random.nextInt(i));
        }
        return spots;
    }

    /** A few fires on the rim. The plants around them are gone, so they burn out without taking the forest with them. */
    private void light(List<BlockPos> nests) {
        for (int i = 0; i < 6 + 5 * this.size; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2;
            double d = this.radius * (0.75 + 0.35 * this.random.nextDouble());
            int x = this.hit.getX() + Mth.floor(Math.cos(angle) * d);
            int z = this.hit.getZ() + Mth.floor(Math.sin(angle) * d);
            BlockPos pos = new BlockPos(x, ground(this.level, x, z) + 1, z);
            boolean eggs = BlockPos.betweenClosedStream(pos.offset(-2, -5, -2), pos.offset(2, 2, 2)).anyMatch(near -> this.level.getBlockState(near).is(ModBlocks.PARASITE_EGG));
            boolean larvae = nests.stream().anyMatch(nest -> nest.distManhattan(pos) < 4);
            if (!eggs && !larvae && this.level.getBlockState(pos).isAir() && BaseFireBlock.canBePlacedAt(this.level, pos, Direction.UP)) {
                this.level.setBlock(pos, BaseFireBlock.getState(this.level, pos), Block.UPDATE_ALL);
            }
        }
    }

    // ------------------------------------------------------------ blocks

    /** Height of the ground without trees, plants and water, or something below the world where there is none. */
    public static int ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        while (pos.getY() >= level.getMinY() && !Meteor.isGround(level, pos)) {
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    private boolean stays(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return state.hasBlockEntity() || state.getDestroySpeed(this.level, pos) < 0;
    }

    private void remove(BlockPos pos) {
        if (!this.level.getBlockState(pos).isAir() && !this.stays(pos)) {
            this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
        }
    }

    private void replace(BlockPos pos, BlockState state) {
        if (!this.stays(pos)) {
            this.level.setBlock(pos, state, QUIET);
        }
    }
}

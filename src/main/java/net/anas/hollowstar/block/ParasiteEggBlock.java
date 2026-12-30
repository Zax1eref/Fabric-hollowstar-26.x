package net.anas.hollowstar.block;

import net.anas.hollowstar.ModEntities;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.entity.Parasite;
import net.anas.hollowstar.entity.ParasiteKind;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.outbreak.Outbreak;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ripens within a few minutes, then waits for something warm to come close. Breaking a ripe one lets the larva out, burning it does not. */
public class ParasiteEggBlock extends Block {
    public static final IntegerProperty HATCH = BlockStateProperties.HATCH;
    public static final int RIPE = 2;

    private static final int CHECK = 20;
    /** Average number of checks for each of the two steps of ripening, and for a ripe egg that nobody visits. */
    private static final int STEP = 50;
    private static final double REACH = 4;
    private static final int CROWD = 16;
    private static final VoxelShape SHAPE = Block.column(12, 0, 14);

    public ParasiteEggBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HATCH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HATCH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    // ------------------------------------------------------------ ripening and hatching

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, CHECK);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, CHECK);
        int hatch = state.getValue(HATCH);
        if (hatch == RIPE) {
            if (random.nextInt(STEP) == 0 || hostNear(level, pos)) {
                hatch(level, pos);
            }
        } else if (random.nextInt(STEP) == 0) {
            level.setBlock(pos, state.setValue(HATCH, hatch + 1), UPDATE_CLIENTS);
            level.playSound(null, pos, ModSounds.EGG_CRACK, SoundSource.HOSTILE, 1, 0.9F);
        }
    }

    /** Sneaking players are not noticed. */
    private static boolean hostNear(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(REACH, 2, REACH), entity -> entity instanceof Player player
                ? !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown() && player.isAlive()
                : Infection.canTake(entity)).isEmpty();
    }

    private static void hatch(ServerLevel level, BlockPos pos) {
        boolean crowded = level.getEntitiesOfClass(Parasite.class, new AABB(pos).inflate(48), Infection::isLarva).size() >= CROWD;
        if (crowded || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        level.playSound(null, pos, ModSounds.EGG_HATCH, SoundSource.HOSTILE, 1, 0.9F);
        level.destroyBlock(pos, false);
        release(level, pos, level.getRandom().nextInt(3) == 0 ? 2 : 1);
    }

    /** These wait for a host as long as it takes, they do not despawn. */
    public static void release(ServerLevel level, BlockPos pos, int larvae) {
        for (int i = 0; i < larvae; i++) {
            Parasite larva = ModEntities.PARASITES.get(ParasiteKind.LARVA).create(level, EntitySpawnReason.BREEDING);
            if (larva != null) {
                RandomSource random = level.getRandom();
                larva.snapTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, random.nextFloat() * 360, 0);
                larva.setDeltaMovement((random.nextDouble() - 0.5) * 0.3, 0.32, (random.nextDouble() - 0.5) * 0.3);
                larva.setPersistenceRequired();
                level.addFreshEntity(larva);
                Infection.burst(larva, 14);
            }
        }
    }

    // ------------------------------------------------------------ getting rid of it

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        Outbreak.press(level, Outbreak.EGG_DESTROYED);
        if (state.getValue(HATCH) == RIPE && level.getDifficulty() != Difficulty.PEACEFUL) {
            release(level, pos, 1);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack item, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean flint = item.is(Items.FLINT_AND_STEEL);
        if (!flint && !item.is(Items.FIRE_CHARGE)) {
            return super.useItemOn(item, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server) {
            level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, 1);
            burn(server, pos);
            if (flint) {
                item.hurtAndBreak(1, player, hand);
            } else {
                item.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (projectile.isOnFire() && level instanceof ServerLevel server) {
            burn(server, hit.getBlockPos());
        }
    }

    public static void burn(ServerLevel level, BlockPos pos) {
        Outbreak.press(level, Outbreak.EGG_DESTROYED);
        level.removeBlock(pos, false);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 30, 0.25, 0.3, 0.25, 0.04);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 16, 0.25, 0.3, 0.25, 0.02);
        level.playSound(null, pos, ModSounds.BURN, SoundSource.HOSTILE, 1, 1);
        level.playSound(null, pos, ModSounds.voice(ModEntities.PARASITES.get(ParasiteKind.LARVA)).death(), SoundSource.HOSTILE, 1, 1.1F);
    }
}

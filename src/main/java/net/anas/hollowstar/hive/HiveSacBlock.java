package net.anas.hollowstar.hive;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.block.ParasiteEggBlock;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.outbreak.Hunts;
import net.anas.hollowstar.outbreak.Outbreak;
import net.anas.hollowstar.outbreak.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A womb. It bursts when something warm comes close, and fills again as long as the heart beats. */
public class HiveSacBlock extends Block {
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    private static final VoxelShape ROUND = Block.column(14, 0, 16);
    private static final VoxelShape FLAT = Block.column(14, 0, 6);
    private static final int CHECK = 20;
    private static final double REACH = 4.5;
    /** Average number of checks until it is full again. */
    private static final int REFILL = 260;

    public HiveSacBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FULL, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FULL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FULL) ? ROUND : FLAT;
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

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, CHECK);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, CHECK);
        if (state.getValue(FULL)) {
            LivingEntity warm = warm(level, pos);
            if (warm != null) {
                open(level, pos, state, warm);
            }
        } else if (random.nextInt(REFILL) == 0) {
            if (Hives.isFed(level, pos)) {
                level.setBlock(pos, state.setValue(FULL, true), UPDATE_CLIENTS);
                level.playSound(null, pos, ModSounds.STRUGGLE, SoundSource.HOSTILE, 1, 0.6F);
            } else {
                level.destroyBlock(pos, false);
            }
        }
    }

    /** Sneaking players are not noticed. */
    private static @Nullable LivingEntity warm(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(REACH, 2, REACH), entity -> entity instanceof Player player
                ? !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown() && player.isAlive()
                : Infection.canTake(entity)).stream().findAny().orElse(null);
    }

    /** It tears from the inside. */
    static void open(ServerLevel level, BlockPos pos, BlockState state, @Nullable LivingEntity prey) {
        Phase phase = Outbreak.phase(level);
        if (level.getDifficulty() == Difficulty.PEACEFUL || Hunts.crowd(level, new AABB(pos)) >= phase.crowd) {
            return;
        }
        level.setBlock(pos, state.setValue(FULL, false), UPDATE_CLIENTS);
        level.playSound(null, pos, ModSounds.HATCH, SoundSource.HOSTILE, 1.2F, 0.8F + level.getRandom().nextFloat() * 0.2F);
        level.sendParticles(ModParticles.BLOOD, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 50, 0.35, 0.35, 0.35, 0.14);
        level.sendParticles(Infection.crumbs(), pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 40, 0.3, 0.3, 0.3, 0.1);
        Mob born = Hunts.birth(level, pos, phase);
        if (born == null) {
            ParasiteEggBlock.release(level, pos, 2);
            return;
        }
        born.setPersistenceRequired();
        if (prey != null && Infection.isPrey(born, prey)) {
            Vec3 way = prey.position().subtract(born.position()).multiply(1, 0, 1).normalize();
            born.setDeltaMovement(way.x * 0.35, 0.4, way.z * 0.35);
            born.setTarget(prey);
        }
    }

    /** Cut open too early, it is only half finished. */
    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        if (state.getValue(FULL) && level.getDifficulty() != Difficulty.PEACEFUL) {
            ParasiteEggBlock.release(level, pos, 1);
        }
    }
}

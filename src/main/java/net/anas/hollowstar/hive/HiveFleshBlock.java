package net.anas.hollowstar.hive;

import net.anas.hollowstar.ModParticles;
import net.anas.hollowstar.ModSounds;
import net.anas.hollowstar.ModTags;
import net.anas.hollowstar.infection.Infection;
import net.anas.hollowstar.infection.PlayerInfection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Holds on to feet, and gets in through the skin. The hive feels every cut. */
public class HiveFleshBlock extends Block {
    private static final double HOLD = 0.62;
    /** Percent for every second that a player stands on it. */
    private static final float SEEPS = 0.2F;
    private static final int MOB_TAKEN = 1200;
    private static final int NOTICED = 3;

    public HiveFleshBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity living && !Infection.isParasite(entity) && !living.getItemBySlot(EquipmentSlot.FEET).is(ModTags.CHITIN_ARMOR)) {
            if (Math.abs(entity.getDeltaMovement().y) < 0.1) {
                entity.setDeltaMovement(entity.getDeltaMovement().multiply(HOLD, 1, HOLD));
            }
            if (entity instanceof ServerPlayer player && player.tickCount % 20 == 0) {
                PlayerInfection.expose(player, SEEPS);
            } else if (entity instanceof Mob mob && !level.isClientSide() && level.getRandom().nextInt(MOB_TAKEN) == 0) {
                Infection.infect(mob);
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        level.sendParticles(ModParticles.BLOOD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.08);
        HiveHeart heart = level.getRandom().nextInt(NOTICED) == 0 ? Hives.heart(level, pos) : null;
        if (heart != null) {
            heart.disturbed(level, player);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!Hives.isFed(level, pos)) {
            HiveBlocks.dry(level, pos, state);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(90) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(random.nextInt(3) == 0 ? ModParticles.SHADE : ModParticles.FLIES, pos.getX() + random.nextDouble(), pos.getY() + 1.1, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        } else if (random.nextInt(60) == 0 && level.getBlockState(pos.below()).isAir()) {
            level.addParticle(ModParticles.BLOOD, pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0, -0.1, 0);
        } else if (random.nextInt(900) == 0) {
            level.playLocalSound(pos, ModSounds.STRUGGLE, SoundSource.BLOCKS, 0.35F, 0.6F + random.nextFloat() * 0.3F, false);
        }
    }
}

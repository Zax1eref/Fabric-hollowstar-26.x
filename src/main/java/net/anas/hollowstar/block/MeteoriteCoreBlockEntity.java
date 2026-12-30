package net.anas.hollowstar.block;

import net.anas.hollowstar.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MeteoriteCoreBlockEntity extends BlockEntity {
    /** How much rock can lie on top of the core before the smoke does not get out any more. */
    private static final int COVER = 5;

    public MeteoriteCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CORE_ENTITY, pos, state);
    }

    static void smoke(Level level, BlockPos pos, BlockState state, BlockEntity core) {
        RandomSource random = level.getRandom();
        if (random.nextInt(8) >= 1 + state.getValue(MeteoriteBlock.HEAT)) {
            return;
        }
        for (int up = 1; up <= COVER; up++) {
            if (level.getBlockState(pos.above(up)).isAir()) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true,
                        pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.4, pos.getY() + up + random.nextDouble(), pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.4,
                        0, 0.08, 0);
                return;
            }
        }
    }
}

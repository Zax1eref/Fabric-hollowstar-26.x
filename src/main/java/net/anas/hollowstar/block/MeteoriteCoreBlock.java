package net.anas.hollowstar.block;

import net.anas.hollowstar.ModBlocks;
import net.anas.hollowstar.outbreak.Outbreak;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Has a block entity only so that its smoke can be seen from far away. */
public class MeteoriteCoreBlock extends MeteoriteBlock implements EntityBlock {
    public MeteoriteCoreBlock(int slowness, Properties properties) {
        super(slowness, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MeteoriteCoreBlockEntity(pos, state);
    }

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        Outbreak.press(level, Outbreak.CORE_DESTROYED);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && type == ModBlocks.CORE_ENTITY && state.getValue(HEAT) > 0 ? MeteoriteCoreBlockEntity::smoke : null;
    }
}

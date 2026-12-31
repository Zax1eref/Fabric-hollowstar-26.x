package net.anas.hollowstar.client.taint;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Puts the shapes of infected plants into the world. */
final class PlantShapes {
    private static final Direction[] AROUND = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private PlantShapes() {
    }

    static boolean isUpper(BlockState state) {
        return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
    }

    /** Where the plant stands: that of a tall one is its lower half. */
    static BlockPos root(Plants.Rule rule, BlockPos pos, BlockState state) {
        return rule.tall() && isUpper(state) ? pos.below() : pos;
    }

    /** A number that is always the same for this place. */
    private static int dice(BlockPos pos, int salt) {
        long n = Mth.getSeed(pos.getX() + 31 * salt, pos.getY() - 17 * salt, pos.getZ() + 101 * salt);
        n = (n ^ n >>> 29) * 0x9E3779B97F4A7C15L;
        return (int) (n >>> 40);
    }

    /** In the first stage a plant still is what it was, but it hangs its head. */
    static QuadTransform droop(Plants.Rule rule, BlockPos pos, BlockState state) {
        BlockPos root = root(rule, pos, state);
        float height = rule.tall() ? 2 : 1;
        float base = root.equals(pos) ? 0 : 1;
        float turn = dice(root, 1) % 360 * Mth.DEG_TO_RAD;
        float dx = Mth.cos(turn) * 0.42F * height;
        float dz = Mth.sin(turn) * 0.42F * height;
        return quad -> {
            for (int i = 0; i < 4; i++) {
                float y = quad.y(i) + base;
                float bend = Mth.square(Math.max(y, 0) / height);
                quad.pos(i, quad.x(i) + dx * bend, y - bend * 0.24F * height - base, quad.z(i) + dz * bend);
            }
            return true;
        };
    }

    /** What stands instead of the healthy plant. `stage` is 2 or 3. */
    static void emit(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, Plants.Rule rule, int stage) {
        if (!root(rule, pos, state).equals(pos)) {
            return; // the lower half draws both
        }
        Pen pen = new Pen(out, rule.shape(), 0);
        int step = rule.step(state);
        int look = rule.look(dice(pos, 2));
        switch (rule.kind()) {
            case GROUND -> pen.turned(dice(pos, 3) % 24 * 15 * Mth.DEG_TO_RAD, 1, 0).draw(stage, step, look);
            case FACING -> {
                Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
                pen.on(facing.getOpposite(), Direction.UP, 0.5F, 0, 0.5F).draw(stage, step, look);
            }
            case COLUMN, HANG -> {
                boolean up = rule.kind() == Plants.Kind.COLUMN;
                Plants.Rule next = Plants.of(level.getBlockState(up ? pos.above() : pos.below()).getBlock());
                boolean end = next == null || next.shape() != rule.shape();
                Direction front = AROUND[dice(new BlockPos(pos.getX(), 0, pos.getZ()), 3) % 4]; // all pieces look the same way
                pen.on(front, Direction.UP, 0.5F, 0, 0.5F).draw(stage, step * 2 + (end ? 1 : 0), look);
            }
            case CLING -> {
                for (Direction wall : Direction.values()) {
                    var there = PipeBlock.PROPERTY_BY_DIRECTION.get(wall);
                    if (state.hasProperty(there) && state.getValue(there)) {
                        pen.at(wall, wall.getOpposite(), wall.getAxis().isHorizontal() ? Direction.DOWN : Direction.SOUTH).draw(stage, step, rule.look(dice(pos, 4 + wall.ordinal())));
                    }
                }
            }
            case JOINT -> {
                pen.turned(0, 1, 0).draw(stage, 0, look);
                for (Direction way : Direction.values()) {
                    var there = PipeBlock.PROPERTY_BY_DIRECTION.get(way);
                    if (state.hasProperty(there) && state.getValue(there)) {
                        pen.at(way.getOpposite(), way, way.getAxis().isHorizontal() ? Direction.DOWN : Direction.SOUTH).draw(stage, 1, look);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** A plant in a pot is smaller. */
    static void potted(QuadEmitter out, BlockPos pos, Plants.Rule rule, int stage) {
        if (rule.kind() == Plants.Kind.GROUND || rule.kind() == Plants.Kind.COLUMN) {
            new Pen(out, rule.shape(), 0).turned(dice(pos, 3) % 24 * 15 * Mth.DEG_TO_RAD, rule.kind() == Plants.Kind.COLUMN ? 0.42F : 0.66F, 0.25F)
                    .draw(stage, rule.kind() == Plants.Kind.COLUMN ? 1 : 0, rule.look(dice(pos, 2)));
        }
    }

    /** The whole plant on its own, as large as it gets. Returns its texture. */
    static TextureAtlasSprite item(QuadEmitter out, Plants.Rule rule, BlockState state) {
        Pen pen = new Pen(out, rule.shape(), 0);
        int last = rule.kind() == Plants.Kind.JOINT ? 0 : rule.kind() == Plants.Kind.GROUND && rule.by() != null ? rule.step(state) : rule.shape().steps - 1;
        pen.on(Direction.SOUTH, Direction.UP, 0.5F, 0, 0.5F).draw(3, last, rule.look(0));
        if (rule.kind() == Plants.Kind.JOINT) {
            for (Direction way : AROUND) {
                pen.at(way.getOpposite(), way, Direction.DOWN).draw(3, 1, rule.look(0));
            }
        }
        return pen.sprite;
    }

    /** What grows out of the free sides of trunks, leaves and fruit. */
    static void grow(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, Plants.Rule rule, int stage) {
        Direction.Axis trunk = state.hasProperty(BlockStateProperties.AXIS) ? state.getValue(BlockStateProperties.AXIS) : null;
        Plants.Shape shape = rule.shape();
        for (Direction side : Direction.values()) {
            if (side.getAxis() == trunk || side == Direction.DOWN && shape.steps == 1 && trunk == null) {
                continue;
            }
            if (dice(pos, 10 + side.ordinal()) % 1000 >= rule.chance()[stage - 2] * 1000) {
                continue;
            }
            BlockPos beside = pos.relative(side);
            BlockState neighbour = level.getBlockState(beside);
            if (neighbour.is(state.getBlock()) || neighbour.canOcclude() || neighbour.getBlock() instanceof LeavesBlock || Block.isFaceFull(neighbour.getOcclusionShape(), side.getOpposite())) {
                continue;
            }
            Direction down = trunk != null && trunk.isHorizontal() ? Direction.fromAxisAndDirection(trunk, dice(pos, 20) % 2 == 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE)
                    : side.getAxis().isHorizontal() ? Direction.DOWN : AROUND[dice(pos, 21) % 4];
            int step = shape.steps == 1 || side.getAxis().isHorizontal() ? 0 : side == Direction.DOWN ? 1 : 2;
            new Pen(out, shape, LightCoordsUtil.getLightCoords(level, beside)).at(side, side, down).draw(stage, step, rule.look(dice(pos, 30 + side.ordinal())));
        }
    }

    /** Draws a shape after turning it: the columns are where its x, y and z go. */
    private static final class Pen {
        private final QuadEmitter out;
        private final Plants.Shape shape;
        private final TextureAtlasSprite sprite;
        private final int light;
        private float xx;
        private float xy;
        private float xz;
        private float yx;
        private float yy;
        private float yz;
        private float zx;
        private float zy;
        private float zz;
        private float ox;
        private float oy;
        private float oz;

        Pen(QuadEmitter out, Plants.Shape shape, int light) {
            this.out = out;
            this.shape = shape;
            this.light = light;
            this.sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(shape.texture);
        }

        Pen turned(float angle, float size, float height) {
            float c = Mth.cos(angle) * size;
            float s = Mth.sin(angle) * size;
            xx = c;
            xy = 0;
            xz = -s;
            yx = 0;
            yy = size;
            yz = 0;
            zx = s;
            zy = 0;
            zz = c;
            ox = 0.5F;
            oy = height;
            oz = 0.5F;
            return this;
        }

        /** Its back looks to `back`, its top to `top`. */
        Pen on(Direction back, Direction top, float x, float y, float z) {
            yx = top.getStepX();
            yy = top.getStepY();
            yz = top.getStepZ();
            zx = back.getStepX();
            zy = back.getStepY();
            zz = back.getStepZ();
            xx = yy * zz - yz * zy;
            xy = yz * zx - yx * zz;
            xz = yx * zy - yy * zx;
            ox = x;
            oy = y;
            oz = z;
            return this;
        }

        /** Stands on the side `side` of the block, or on the wall there. */
        Pen at(Direction side, Direction top, Direction down) {
            return on(down, top, 0.5F + 0.5F * side.getStepX(), 0.5F + 0.5F * side.getStepY(), 0.5F + 0.5F * side.getStepZ());
        }

        void draw(int stage, int step, int look) {
            float[] f = shape.faces(stage, step, look);
            for (int i = 0; i < f.length; i += 13) {
                float px = f[i] - 0.5F;
                float py = f[i + 1];
                float pz = f[i + 2] - 0.5F;
                float ax = ox + px * xx + py * yx + pz * zx;
                float ay = oy + px * xy + py * yy + pz * zy;
                float az = oz + px * xz + py * yz + pz * zz;
                float ux = f[i + 3] * xx + f[i + 4] * yx + f[i + 5] * zx;
                float uy = f[i + 3] * xy + f[i + 4] * yy + f[i + 5] * zy;
                float uz = f[i + 3] * xz + f[i + 4] * yz + f[i + 5] * zz;
                float vx = f[i + 6] * xx + f[i + 7] * yx + f[i + 8] * zx;
                float vy = f[i + 6] * xy + f[i + 7] * yy + f[i + 8] * zy;
                float vz = f[i + 6] * xz + f[i + 7] * yz + f[i + 8] * zz;
                float u0 = sprite.getU(f[i + 9]);
                float v0 = sprite.getV(f[i + 10]);
                float u1 = sprite.getU(f[i + 9] + f[i + 11]);
                float v1 = sprite.getV(f[i + 10] + f[i + 12]);
                out.pos(0, ax, ay, az).uv(0, u0, v0);
                out.pos(1, ax + vx, ay + vy, az + vz).uv(1, u0, v1);
                out.pos(2, ax + vx + ux, ay + vy + uy, az + vz + uz).uv(2, u1, v1);
                out.pos(3, ax + ux, ay + uy, az + uz).uv(3, u1, v0);
                out.color(-1, -1, -1, -1);
                out.cullFace(null);
                out.nominalFace(Direction.getApproximateNearest(vy * uz - vz * uy, vz * ux - vx * uz, vx * uy - vy * ux));
                out.tintIndex(-1);
                out.ambientOcclusion(TriState.FALSE);
                out.chunkLayer(shape.holes ? ChunkSectionLayer.CUTOUT : ChunkSectionLayer.SOLID);
                if (light != 0) {
                    out.minLightmap(light);
                }
                out.emit();
            }
        }
    }
}

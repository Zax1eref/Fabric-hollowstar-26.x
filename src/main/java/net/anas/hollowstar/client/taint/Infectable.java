package net.anas.hollowstar.client.taint;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Every sprite knows what it looks like when it is taken. */
public interface Infectable {
    Taken NONE = new Taken(null, null);

    record Taken(InfectedSprites.Look look, TextureAtlasSprite[][] sprites) {
        TextureAtlasSprite at(int stage, BlockPos pos) {
            TextureAtlasSprite[] all = sprites[stage - 1];
            return all[all.length == 1 ? 0 : (int) Math.floorMod(Mth.getSeed(pos.getX() * 7, pos.getY() * 5, pos.getZ() * 3) >> 9, (long) all.length)];
        }
    }

    Taken hollowstar$taken();

    static Taken find(TextureAtlasSprite healthy) {
        Identifier name = healthy.contents().name();
        InfectedSprites.Look look = InfectedSprites.look(name);
        if (look == null) {
            return NONE;
        }
        TextureAtlas[] atlas = new TextureAtlas[1];
        Minecraft.getInstance().getAtlasManager().forEach((id, one) -> {
            if (one.location().equals(healthy.atlasLocation())) {
                atlas[0] = one;
            }
        });
        if (atlas[0] == null) {
            return NONE;
        }
        TextureAtlasSprite[][] sprites = new TextureAtlasSprite[3][look.count()];
        for (int stage = 0; stage < 3; stage++) {
            TextureAtlasSprite sheet = atlas[0].getSprite(InfectedSprites.name(name, look.sheets() == 1 ? 0 : stage));
            if (sheet == atlas[0].missingSprite()) {
                return NONE;
            }
            for (int i = 0; i < look.count(); i++) {
                sprites[stage][i] = new Cell(sheet, i, look.count(), look.sheets() == 1 ? stage : 0, look.rows());
            }
        }
        return new Taken(look, sprites);
    }

    /** One look out of a sheet. To everything that draws, it is a sprite of its own. */
    final class Cell extends TextureAtlasSprite {
        private final float u0;
        private final float u1;
        private final float v0;
        private final float v1;

        private Cell(TextureAtlasSprite sheet, int column, int columns, int row, int rows) {
            super(sheet.atlasLocation(), sheet.contents(), 1, 1, sheet.getX(), sheet.getY(), 0);
            u0 = sheet.getU((float) column / columns);
            u1 = sheet.getU((column + 1f) / columns);
            v0 = sheet.getV((float) row / rows);
            v1 = sheet.getV((row + 1f) / rows);
        }

        @Override
        public float getU0() {
            return u0;
        }

        @Override
        public float getU1() {
            return u1;
        }

        @Override
        public float getV0() {
            return v0;
        }

        @Override
        public float getV1() {
            return v1;
        }

        @Override
        public float getU(float part) {
            return u0 + (u1 - u0) * part;
        }

        @Override
        public float getV(float part) {
            return v0 + (v1 - v0) * part;
        }

        @Override
        public void close() {
            // the sheet belongs to the atlas
        }
    }

    /** What this looks like here, or the same if it cannot be taken. */
    static TextureAtlasSprite swap(TextureAtlasSprite healthy, int stage, BlockPos pos) {
        Taken taken = ((Infectable) healthy).hollowstar$taken();
        return taken == NONE ? healthy : taken.at(stage, pos);
    }
}

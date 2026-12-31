package perekup;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class City {
    static void box(ServerLevel w, BlockPos o, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (BlockPos pos : BlockPos.betweenClosed(o.offset(x1, y1, z1), o.offset(x2, y2, z2)))
            w.setBlock(pos, b.defaultBlockState(), 2);
    }
    static void house(ServerLevel w, BlockPos o, int x, int z, int h, Block wall) {
        box(w, o, x, 0, z, x + 8, h, z + 8, wall);
        box(w, o, x + 1, 0, z + 1, x + 7, h - 1, z + 7, Blocks.AIR);
        for (int y = 2; y < h; y += 4) {
            box(w, o, x + 2, y, z, x + 6, y, z, Blocks.GLASS);
            box(w, o, x + 2, y, z + 8, x + 6, y, z + 8, Blocks.GLASS);
        }
        box(w, o, x + 4, 0, z + 8, x + 4, 1, z + 8, Blocks.AIR);
        box(w, o, x + 4, 0, z + 4, x + 4, 0, z + 4, Blocks.LANTERN);
    }
    static void build(ServerLevel w, BlockPos o, Data data) {
        box(w, o, -30, 0, -30, 30, 45, 30, Blocks.AIR);
        box(w, o, -30, -1, -30, 30, -1, 30, Blocks.SMOOTH_STONE);
        box(w, o, -3, -1, -30, 3, -1, 30, Blocks.BLACK_CONCRETE);
        box(w, o, -30, -1, -3, 30, -1, 3, Blocks.BLACK_CONCRETE);
        house(w, o, -24, -24, 12, Blocks.BRICKS);
        house(w, o, -24, 12, 8, Blocks.LIGHT_GRAY_CONCRETE);
        for (int x = 8; x <= 20; x += 6) {
            box(w, o, x, 0, 8, x + 3, 0, 8, Blocks.BARREL);
            box(w, o, x, 3, 8, x + 3, 3, 11, Blocks.RED_WOOL);
            box(w, o, x, 0, 11, x, 2, 11, Blocks.OAK_PLANKS);
            box(w, o, x + 3, 0, 11, x + 3, 2, 11, Blocks.OAK_PLANKS);
        }
        box(w, o, 14, -1, 16, 14, -1, 16, Blocks.GOLD_BLOCK);
        house(w, o, 12, -22, 40, Blocks.QUARTZ_BLOCK);
        box(w, o, 13, 32, -21, 19, 32, -15, Blocks.DARK_OAK_PLANKS);
        box(w, o, 14, 33, -20, 14, 33, -20, Blocks.SEA_LANTERN);
        data.root.putLong("meet", o.offset(14, 0, 16).asLong());
        data.root.putLong("home", o.offset(16, 33, -18).asLong());
        data.setDirty();
    }
}

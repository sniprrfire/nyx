package dev.nyx.util;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** 1×1 blast-proof hole detection shared by HoleESP, HoleFiller and Anchor. */
public final class HoleUtil {
    private HoleUtil() {}

    /** 0 = no hole, 1 = obsidian, 2 = mixed, 3 = bedrock. Needs 2 air blocks (headroom) unless headroom is false. */
    public static int holeType(BlockPos pos, boolean needHeadroom3) {
        var w = MinecraftClient.getInstance().world;
        if (!w.getBlockState(pos).isAir() || !w.getBlockState(pos.up()).isAir()) return 0;
        if (needHeadroom3 && !w.getBlockState(pos.up(2)).isAir()) return 0;
        int b = kind(w.getBlockState(pos.down()));
        if (b == 0) return 0;
        int bedrock = b == 2 ? 1 : 0;
        for (Direction d : Direction.Type.HORIZONTAL) {
            int k = kind(w.getBlockState(pos.offset(d)));
            if (k == 0) return 0;
            if (k == 2) bedrock++;
        }
        return bedrock == 5 ? 3 : bedrock == 0 ? 1 : 2;
    }

    /** 0 = not blast proof, 1 = obsidian-like, 2 = bedrock. */
    public static int kind(BlockState s) {
        if (s.isOf(Blocks.BEDROCK)) return 2;
        if (s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.CRYING_OBSIDIAN) || s.isOf(Blocks.RESPAWN_ANCHOR)
                || s.isOf(Blocks.ENDER_CHEST) || s.isOf(Blocks.NETHERITE_BLOCK) || s.isOf(Blocks.REINFORCED_DEEPSLATE)) return 1;
        return 0;
    }
}

package com.sk89q.worldguard.bukkit.util;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Chest;

import java.util.List;
import javax.annotation.Nullable;

public final class Blocks {

    public static List<Block> getConnected(Block block) {
        Block connected = getConnectedBlock(block);
        return connected == null ? List.of() : List.of(connected);
    }

    @Nullable
    public static Block getConnectedBlock(Block block) {
        Material type = block.getType();
        if (!BlockInteractions.isChest(type) && !Materials.isBed(type)) {
            return null;
        }
        BlockData data = block.getBlockData();

        if (data instanceof Bed bed) {
            return block.getRelative(bed.getPart() == Bed.Part.FOOT
                    ? bed.getFacing() : bed.getFacing().getOppositeFace());
        } else if (data instanceof Chest chest) {
            Chest.Type chestType = chest.getType();
            if (chestType == Chest.Type.SINGLE) {
                return null;
            }
            BlockFace facing = chest.getFacing();
            int direction = chestType == Chest.Type.LEFT ? -1 : 1;
            return block.getRelative(direction * facing.getModZ(), 0, -direction * facing.getModX());
        } else {
            return null;
        }
    }

}

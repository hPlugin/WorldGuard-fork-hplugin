package com.sk89q.worldguard.bukkit.util;

import org.bukkit.Material;
import org.bukkit.Tag;

final class BlockInteractions {
    static boolean isChest(Material type) {
        return type == Material.CHEST || type == Material.TRAPPED_CHEST || type.name().endsWith("COPPER_CHEST");
    }

    static boolean inventory(Material type) {
        if (isChest(type) || type.name().endsWith("_SHELF")) return true;
        return switch (type) {
            case JUKEBOX, DISPENSER, FURNACE, BREWING_STAND, HOPPER, DROPPER, BARREL,
                    BLAST_FURNACE, SMOKER, CHISELED_BOOKSHELF, CRAFTER, DECORATED_POT -> true;
            default -> Tag.ITEMS_CHEST_BOATS.isTagged(type) || Tag.SHULKER_BOXES.isTagged(type);
        };
    }

    static boolean modified(Material type, boolean rightClick) {
        if (type == Material.DRAGON_EGG || type == Material.STRUCTURE_BLOCK
                || type == Material.CAMPFIRE || type == Material.JIGSAW) return true;
        if (!rightClick) return false;
        if (type.isInteractable() || inventory(type) || Materials.isBed(type)
                || Materials.isUseFlagApplicable(type) || Materials.isConsideredBuildingIfUsed(type)) return true;
        return switch (type) {
            case NOTE_BLOCK, TNT, BOOKSHELF, SPAWNER, REDSTONE_WIRE, COMMAND_BLOCK, BEACON,
                    ANVIL, CHIPPED_ANVIL, DAMAGED_ANVIL, DAYLIGHT_DETECTOR, REPEATING_COMMAND_BLOCK,
                    CHAIN_COMMAND_BLOCK, COMPOSTER, SWEET_BERRY_BUSH, BEEHIVE, BEE_NEST,
                    RESPAWN_ANCHOR, SOUL_CAMPFIRE, LIGHT, CAVE_VINES, CAVE_VINES_PLANT -> true;
            default -> Tag.CAULDRONS.isTagged(type) || type.name().equals("TEST_BLOCK")
                    || type.name().equals("TEST_INSTANCE_BLOCK");
        };
    }

    static boolean tool(Material item, Material block) {
        String name = item.name();
        if (name.endsWith("_HOE")) {
            return switch (block) {
                case GRASS_BLOCK, DIRT, DIRT_PATH, ROOTED_DIRT, COARSE_DIRT -> true;
                default -> false;
            };
        }
        if (name.endsWith("_SHOVEL")) {
            return switch (block) {
                case GRASS_BLOCK, CAMPFIRE, SOUL_CAMPFIRE, DIRT, COARSE_DIRT, PODZOL,
                        ROOTED_DIRT, MYCELIUM -> true;
                default -> false;
            };
        }
        if (name.endsWith("_AXE")) {
            return waxed(block) || oxidized(block) || Tag.LOGS.isTagged(block)
                    || block == Material.BAMBOO_BLOCK;
        }
        if (name.endsWith("_DYE") || item == Material.GLOW_INK_SAC || item == Material.INK_SAC) {
            return Tag.ALL_SIGNS.isTagged(block);
        }
        return switch (item) {
            case SHEARS -> switch (block) {
                case PUMPKIN, BEE_NEST, BEEHIVE, CAVE_VINES, TWISTING_VINES, WEEPING_VINES, KELP -> true;
                default -> false;
            };
            case HONEYCOMB -> unwaxed(block) || Tag.ALL_SIGNS.isTagged(block);
            case BRUSH -> block == Material.SUSPICIOUS_GRAVEL || block == Material.SUSPICIOUS_SAND;
            case WRITTEN_BOOK, WRITABLE_BOOK -> block == Material.LECTERN;
            default -> false;
        };
    }

    static boolean waxed(Material type) {
        return type.name().startsWith("WAXED_");
    }

    static boolean unwaxed(Material type) {
        String name = type.name();
        if (waxed(type)) return false;
        if (name.endsWith("LIGHTNING_ROD")) return true;
        if (!name.contains("COPPER") || !type.isBlock() || name.startsWith("RAW_")) return false;
        return !name.endsWith("_ORE") && !name.endsWith("_TORCH");
    }

    private static boolean oxidized(Material type) {
        String name = type.name();
        return name.startsWith("EXPOSED_") || name.startsWith("WEATHERED_") || name.startsWith("OXIDIZED_");
    }

    static boolean isUseFlagApplicable(Material material) {
        if (Tag.BUTTONS.isTagged(material)
                || Tag.DOORS.isTagged(material)
                || Tag.TRAPDOORS.isTagged(material)
                || Tag.FENCE_GATES.isTagged(material)
                || Tag.PRESSURE_PLATES.isTagged(material)) {
            return true;
        }
        return switch (material) {
            case LEVER, LECTERN, ENCHANTING_TABLE, BELL, LOOM,
                    CARTOGRAPHY_TABLE, STONECUTTER, GRINDSTONE, VAULT, CRAFTING_TABLE, SMITHING_TABLE -> true;
            default -> false;
        };
    }

    static boolean isConsideredBuildingIfUsed(Material type) {
        return type.name().endsWith("COPPER_GOLEM_STATUE")
            || type == Material.REPEATER
            || type == Material.COMPARATOR
            || type == Material.CAKE
            || type == Material.DRAGON_EGG
            || Tag.FLOWER_POTS.isTagged(type)
            || Tag.CANDLES.isTagged(type)
            || Tag.CANDLE_CAKES.isTagged(type)
            || Tag.ALL_SIGNS.isTagged(type);
    }

    static boolean isArmor(Material type) {
        if (Tag.ITEMS_HEAD_ARMOR.isTagged(type) || Tag.ITEMS_CHEST_ARMOR.isTagged(type) ||
                Tag.ITEMS_LEG_ARMOR.isTagged(type) || Tag.ITEMS_FOOT_ARMOR.isTagged(type) ||
                Tag.ITEMS_SKULLS.isTagged(type)) {
            return true;
        }
        return switch (type) {
            case CARVED_PUMPKIN, ELYTRA -> true;
            default -> false;
        };
    }
}

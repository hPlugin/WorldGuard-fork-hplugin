package com.sk89q.worldguard.bukkit.util;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionEffect;

import javax.annotation.Nullable;
import java.util.Collection;

public final class Materials {

    @Nullable
    public static Material getRelatedMaterial(EntityType type) {
        return EntityItems.item(type);
    }

    @Nullable
    public static EntityType getRelatedEntity(Material material) {
        return EntityItems.type(material);
    }

    public static Material getBucketBlockMaterial(Material type) {
        return switch (type) {
            case LAVA_BUCKET -> Material.LAVA;
            case POWDER_SNOW_BUCKET -> Material.POWDER_SNOW;
            default -> Material.WATER;
        };
    }

    public static boolean isMushroom(Material material) {
        return material == Material.RED_MUSHROOM || material == Material.BROWN_MUSHROOM;
    }

    public static boolean isLeaf(Material material) {
        return Tag.LEAVES.isTagged(material);
    }

    public static boolean isLiquid(Material material) {
        return isWater(material) || isLava(material);
    }

    public static boolean isWater(Material material) {
        return material == Material.WATER || material == Material.BUBBLE_COLUMN
            || material == Material.KELP || material == Material.KELP_PLANT
                || material == Material.SEAGRASS || material == Material.TALL_SEAGRASS;
    }

    public static boolean isLava(Material material) {
        return material == Material.LAVA;
    }

    public static boolean isPortal(Material material) {
        return material == Material.NETHER_PORTAL || material == Material.END_PORTAL;
    }

    public static boolean isRailBlock(Material material) {
        return Tag.RAILS.isTagged(material);
    }

    public static boolean isPistonBlock(Material material) {
        return material == Material.PISTON
                || material == Material.STICKY_PISTON
                || material == Material.MOVING_PISTON;
    }

    public static boolean isMinecart(Material material) {
        return material == Material.MINECART || material.name().endsWith("_MINECART");
    }

    public static boolean isBoat(Material material) {
        return Tag.ITEMS_BOATS.isTagged(material);
    }

    public static boolean isShulkerBox(Material material) {
        return Tag.SHULKER_BOXES.isTagged(material);
    }

    public static boolean isInventoryBlock(Material material) {
        return BlockInteractions.inventory(material);
    }

    public static boolean isSpawnEgg(Material material) {
        return getEntitySpawnEgg(material) != null;
    }

    @Nullable
    public static EntityType getEntitySpawnEgg(Material material) {
        return EntityItems.egg(material);
    }

    @Nullable
    public static EntityType getBucketEntity(Material material) {
        return EntityItems.bucket(material);
    }

    public static boolean isBed(Material material) {
        return material.name().equals("STRAW_BED") || Tag.BEDS.isTagged(material);
    }

    public static boolean isAnvil(Material material) {
        return Tag.ANVIL.isTagged(material);
    }

    public static boolean isCoral(Material material) {
        return Tag.CORAL_BLOCKS.isTagged(material) ||
                Tag.CORAL_PLANTS.isTagged(material) ||
                Tag.CORALS.isTagged(material) ||
                Tag.WALL_CORALS.isTagged(material);
    }

    public static boolean isCrop(Material type) {
        if (Tag.CROPS.isTagged(type)) return true;

        return switch (type) {
            case PUMPKIN, MELON, CACTUS, SUGAR_CANE, BAMBOO, BAMBOO_SAPLING,
                 SWEET_BERRY_BUSH, NETHER_WART, CAVE_VINES, CAVE_VINES_PLANT, COCOA ->
                    true;
            default -> false;
        };
    }

    public static boolean isVine(Material newType) {
        return newType == Material.VINE ||
                newType == Material.KELP ||
                newType == Material.TWISTING_VINES ||
                newType == Material.WEEPING_VINES ||
                Tag.CAVE_VINES.isTagged(newType);
    }

    public static boolean isUseFlagApplicable(Material material) {
        return BlockInteractions.isUseFlagApplicable(material);
    }

    public static boolean isBlockModifiedOnClick(Material material, boolean rightClick) {
        return BlockInteractions.modified(material, rightClick);
    }

    public static boolean isItemAppliedToBlock(Material item, Material block) {
        return item == Material.BONE_MEAL || isToolApplicable(item, block);
    }

    public static boolean isConsideredBuildingIfUsed(Material type) {
        return BlockInteractions.isConsideredBuildingIfUsed(type);
    }

    public static boolean hasDamageEffect(Collection<PotionEffect> effects) {
        for (PotionEffect effect : effects) {
            if (HarmfulEffects.TYPES.contains(effect.getType())) return true;
        }
        return false;
    }

    public static boolean isArmor(Material type) {
        return BlockInteractions.isArmor(type);
    }

    public static boolean isToolApplicable(Material toolMaterial, Material targetMaterial) {
        return BlockInteractions.tool(toolMaterial, targetMaterial);
    }

    public static boolean isFire(Material type) {
        return type == Material.FIRE || type == Material.SOUL_FIRE;
    }

    public static boolean isWaxedCopper(Material type) {
        return BlockInteractions.waxed(type);
    }

    public static boolean isUnwaxedCopper(Material type) {
        return BlockInteractions.unwaxed(type);
    }

    public static boolean isAmethystGrowth(Material mat) {
        return mat == Material.BUDDING_AMETHYST
                || mat == Material.AMETHYST_CLUSTER
                || mat == Material.LARGE_AMETHYST_BUD
                || mat == Material.MEDIUM_AMETHYST_BUD
                || mat == Material.SMALL_AMETHYST_BUD;
    }

    public static boolean isSculkGrowth(Material mat) {
        return mat == Material.SCULK || mat == Material.SCULK_VEIN;
    }
}

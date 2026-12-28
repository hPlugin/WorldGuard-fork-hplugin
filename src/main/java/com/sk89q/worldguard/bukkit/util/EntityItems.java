package com.sk89q.worldguard.bukkit.util;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;

import java.util.EnumMap;
import java.util.Map;

final class EntityItems {
    private static final Map<EntityType, Material> ITEMS = new EnumMap<>(EntityType.class);
    private static final Map<Material, EntityType> TYPES = new EnumMap<>(Material.class);
    private static final Map<Material, EntityType> EGGS = new EnumMap<>(Material.class);
    private static final Map<Material, EntityType> BUCKETS = new EnumMap<>(Material.class);

    static {
        for (EntityType type : EntityType.values()) {
            if (!type.name().equals("UNKNOWN")) register(type);
        }
        registerGenericBoats();
    }

    private static void register(EntityType type) {
        String name = type.name();
        Material egg = Material.getMaterial(name + "_SPAWN_EGG");
        if (egg != null) EGGS.put(egg, type);
        Material bucket = Material.getMaterial(name + "_BUCKET");
        if (bucket != null) BUCKETS.put(bucket, type);
        if (name.equals("CUSHION")) {
            registerCushions(type);
            return;
        }
        var entityClass = type.getEntityClass();
        if (type != EntityType.ARMOR_STAND && entityClass != null && LivingEntity.class.isAssignableFrom(entityClass)) {
            return;
        }
        Material item = Material.getMaterial(itemName(name));
        if (item == null) return;
        ITEMS.put(type, item);
        TYPES.put(item, type);
    }

    private static String itemName(String name) {
        return switch (name) {
            case "BOAT" -> "OAK_BOAT";
            case "CHEST_BOAT" -> "OAK_CHEST_BOAT";
            case "POTION" -> "SPLASH_POTION";
            case "FIREBALL" -> "FIRE_CHARGE";
            case "LEASH_KNOT" -> "LEAD";
            default -> name;
        };
    }

    private static void registerCushions(EntityType type) {
        for (Material item : Material.values()) {
            if (item.name().endsWith("_CUSHION")) TYPES.put(item, type);
        }
    }

    private static void registerGenericBoats() {
        EntityType boat = TYPES.get(Material.OAK_BOAT);
        if (boat == null || !boat.name().equals("BOAT")) return;
        EntityType chestBoat = TYPES.get(Material.OAK_CHEST_BOAT);
        for (Material item : Material.values()) {
            String name = item.name();
            if (name.endsWith("_BOAT") || name.endsWith("_RAFT")) {
                TYPES.put(item, name.contains("_CHEST_") ? chestBoat : boat);
            }
        }
    }

    static Material item(EntityType type) {
        return ITEMS.get(type);
    }

    static EntityType type(Material item) {
        return TYPES.get(item);
    }

    static EntityType egg(Material item) {
        return EGGS.get(item);
    }

    static EntityType bucket(Material item) {
        return BUCKETS.get(item);
    }
}

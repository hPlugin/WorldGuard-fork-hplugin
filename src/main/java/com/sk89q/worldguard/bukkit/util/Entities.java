package com.sk89q.worldguard.bukkit.util;

import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Ambient;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.BreezeWindCharge;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.NPC;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.SpectralArrow;
import org.bukkit.entity.Steerable;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vehicle;
import org.bukkit.entity.WindCharge;
import org.bukkit.entity.Wither;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.projectiles.ProjectileSource;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public final class Entities {
    private static final boolean[] BOAT_TYPES = boatTypes();

    public static boolean isTamed(@Nullable Entity entity) {
        return entity instanceof Tameable tameable && tameable.isTamed();
    }

    public static boolean isTNTBased(Entity entity) {
        return entity instanceof TNTPrimed || entity instanceof ExplosiveMinecart;
    }

    public static boolean isFireball(EntityType type) {
        return type == EntityType.FIREBALL || type == EntityType.SMALL_FIREBALL;
    }

    public static boolean isRiddenOnUse(Entity entity) {
        if (entity instanceof Steerable steerable) return steerable.hasSaddle();
        return entity instanceof Vehicle && !(entity instanceof Mob);
    }

    public static boolean isVehicle(EntityType type) {
        return isBoat(type) || isMinecart(type);
    }

    public static boolean isBoat(EntityType type) {
        return BOAT_TYPES[type.ordinal()];
    }

    private static boolean[] boatTypes() {
        EntityType[] types = EntityType.values();
        boolean[] boats = new boolean[types.length];
        for (EntityType type : types) {
            String name = type.name();
            boats[type.ordinal()] = name.equals("BOAT") || name.equals("CHEST_BOAT")
                    || name.endsWith("_BOAT") || name.endsWith("_RAFT");
        }
        return boats;
    }

    public static boolean isMinecart(EntityType type) {
        return switch(type) {
            case MINECART, CHEST_MINECART, COMMAND_BLOCK_MINECART, FURNACE_MINECART,
                 HOPPER_MINECART, SPAWNER_MINECART, TNT_MINECART -> true;
            default -> false;
        };
    }

    public static Entity getShooter(Entity entity) {

        while (entity instanceof Projectile projectile) {
            ProjectileSource remover = projectile.getShooter();
            if (remover instanceof Entity source && remover != entity) {
                entity = source;
            } else {
                return entity;
            }
        }

        return entity;
    }

    public static boolean isHostile(Entity entity) {
        return entity instanceof Enemy || entity instanceof EnderDragon;
    }

    public static boolean isNonHostile(Entity entity) {
        return entity instanceof Mob && !isHostile(entity) && !isAmbient(entity);
    }

    public static boolean isAmbient(Entity entity) {
        return entity instanceof Ambient;
    }

    public static boolean isNPC(Entity entity) {
        return entity instanceof NPC || entity.hasMetadata("NPC");
    }

    public static boolean isNonPlayerCreature(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof Player);
    }

    public static boolean isConsideredBuildingIfUsed(Entity entity) {
        return entity instanceof Hanging
                || entity.getType() != null && isDecoration(entity.getType())
                || entity instanceof ArmorStand
                || entity instanceof EnderCrystal
                || entity instanceof Allay
                || entity instanceof Minecart && entity instanceof InventoryHolder;
    }

    public static boolean isDecoration(EntityType type) {
        return switch (type.name()) {
            case "CUSHION", "MANNEQUIN", "BLOCK_DISPLAY", "ITEM_DISPLAY", "TEXT_DISPLAY", "INTERACTION" -> true;
            default -> false;
        };
    }

    public static boolean isPotionArrow(Entity entity) {
        return entity instanceof Arrow || entity instanceof SpectralArrow;
    }

    public static boolean isAoECloud(EntityType type) {
        return type == EntityType.AREA_EFFECT_CLOUD;
    }

    public static boolean isPluginSpawning(CreatureSpawnEvent.SpawnReason spawnReason) {
        return spawnReason == CreatureSpawnEvent.SpawnReason.CUSTOM
                || spawnReason == CreatureSpawnEvent.SpawnReason.COMMAND;
    }

    public static @Nonnull StateFlag getExplosionFlag(Entity entity) {
        return switch (entity) {
            case BreezeWindCharge breezeWindCharge -> Flags.BREEZE_WIND_CHARGE;
            case WindCharge windCharge -> Flags.WIND_CHARGE_BURST;
            case Firework firework -> Flags.FIREWORK_DAMAGE;
            case Fireball fireball -> Flags.GHAST_FIREBALL;
            case Wither wither -> Flags.WITHER_DAMAGE;
            case Creeper creeper -> Flags.CREEPER_EXPLOSION;
            case TNTPrimed tnt -> Flags.TNT;
            case ExplosiveMinecart minecart -> Flags.TNT;
            case EnderDragon dragon -> Flags.ENDERDRAGON_BLOCK_DAMAGE;
            case null, default -> Flags.OTHER_EXPLOSION;
        };
    }
}

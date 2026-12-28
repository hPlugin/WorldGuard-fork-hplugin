package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.AbstractListener.isRegionSupportEnabled;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.isWhitelisted;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.tellErrorMessage;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.testBuild;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.event.entity.DestroyEntityEvent;
import com.sk89q.worldguard.bukkit.event.entity.SpawnEntityEvent;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.event.Event.Result;

final class RegionEntityChanges {
    static void onSpawnEntity(RegionProtectionListener listener, SpawnEntityEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        if (isWhitelisted(event.getCause(), event.getWorld(), false)) return;

        Location target = event.getTarget();
        EntityType type = event.getEffectiveType();

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        RegionAssociable associable = listener.createRegionAssociable(event.getCause());

        boolean canSpawn;
        String what;

        if (Entities.isVehicle(type)) {
            canSpawn = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.PLACE_VEHICLE);
            what = "@wg:protectionActionPlaceVehicles@";

        } else if (event.getEntity() instanceof Item) {
            canSpawn = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.ITEM_DROP);
            what = "@wg:protectionActionDropItems@";

        } else if (type == EntityType.EXPERIENCE_ORB) {
            canSpawn = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.EXP_DROPS);
            what = "@wg:protectionActionDropXp@";

        } else if (Entities.isAoECloud(type)) {
            canSpawn = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.POTION_SPLASH);
            what = "@wg:protectionActionUseLingeringPotions@";

        } else {
            canSpawn = testBuild(query, BukkitAdapter.adapt(target), associable, event);
            what = "@wg:protectionActionPlaceThings@";
        }

        if (!canSpawn) {
            tellErrorMessage(event, event.getCause(), target, what);
            event.setCancelled(true);
        }
    }

    static void onDestroyEntity(RegionProtectionListener listener, DestroyEntityEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        if (isWhitelisted(event.getCause(), event.getWorld(), false)) return;

        Location target = event.getTarget();
        EntityType type = event.getEntity().getType();
        RegionAssociable associable = listener.createRegionAssociable(event.getCause());

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        boolean canDestroy;
        String what;

        if (Entities.isVehicle(type)) {
            canDestroy = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.DESTROY_VEHICLE);
            what = "@wg:protectionActionBreakVehicles@";

        } else if (event.getEntity() instanceof Item || event.getEntity() instanceof ExperienceOrb) {
            canDestroy = testBuild(query, BukkitAdapter.adapt(target), associable, event, Flags.ITEM_PICKUP);
            what = "@wg:protectionActionPickupItems@";

        } else {
            canDestroy = testBuild(query, BukkitAdapter.adapt(target), associable, event);
            what = "@wg:protectionActionBreakThings@";
        }

        if (!canDestroy) {
            tellErrorMessage(event, event.getCause(), target, what);
            event.setCancelled(true);
        }
    }
}

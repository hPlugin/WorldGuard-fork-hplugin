package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.cause.Cause;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.bukkit.projectiles.ProjectileSource;

import javax.annotation.Nullable;

public class WorldGuardHangingListener extends AbstractListener {

    public WorldGuardHangingListener(WorldGuardPlugin plugin) {
        super(plugin);
    }

    @Override
    public void registerEvents() {
        super.registerEvents();
        new EntityPlacementListener().register(getPlugin());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakEvent event) {
        Hanging hanging = event.getEntity();
        WorldConfiguration wcfg = getWorldConfig(hanging.getWorld());

        boolean blocked = event instanceof HangingBreakByEntityEvent entityEvent
                ? isEntityBreakBlocked(hanging, entityEvent.getRemover(), wcfg)
                : isExplosionBreakBlocked(hanging, event.getCause(), wcfg);
        if (blocked) {
            event.setCancelled(true);
        }
    }

    private boolean isEntityBreakBlocked(
            Hanging hanging, @Nullable Entity eventRemover, WorldConfiguration wcfg) {
        Entity remover = resolveRemover(eventRemover);
        if (remover instanceof Player) {
            return false;
        }
        if (remover instanceof Creeper && isCreeperBreakBlocked(hanging, remover, wcfg)) {
            return true;
        }
        return isProtectedHangingBreakBlocked(hanging, remover, wcfg);
    }

    @Nullable
    private Entity resolveRemover(@Nullable Entity remover) {
        if (!(remover instanceof Projectile projectile)) {
            return remover;
        }
        ProjectileSource shooter = projectile.getShooter();
        return shooter instanceof LivingEntity livingEntity ? livingEntity : null;
    }

    private boolean isCreeperBreakBlocked(
            Hanging hanging, Entity remover, WorldConfiguration wcfg) {
        Cause cause = Cause.create(remover);
        return blocksMechanic(wcfg.blockCreeperBlockDamage, wcfg.blockCreeperBlockDamageSetting, hanging.getLocation(), cause)
                || blocksMechanic(wcfg.blockCreeperExplosions, wcfg.blockCreeperExplosionsSetting, hanging.getLocation(), cause)
                || regionsDeny(hanging, wcfg, Flags.CREEPER_EXPLOSION);
    }

    private boolean isProtectedHangingBreakBlocked(
            Hanging hanging, @Nullable Entity remover, WorldConfiguration wcfg) {
        Cause cause = Cause.create(remover);
        if (hanging instanceof Painting) {
            return blocksMechanic(wcfg.blockEntityPaintingDestroy, wcfg.blockEntityPaintingDestroySetting, hanging.getLocation(), cause)
                    || regionsDeny(hanging, wcfg, Flags.ENTITY_PAINTING_DESTROY);
        }
        if (hanging instanceof ItemFrame) {
            return blocksMechanic(wcfg.blockEntityItemFrameDestroy, wcfg.blockEntityItemFrameDestroySetting, hanging.getLocation(), cause)
                    || regionsDeny(hanging, wcfg, Flags.ENTITY_ITEM_FRAME_DESTROY);
        }
        return false;
    }

    private boolean regionsDeny(Hanging hanging, WorldConfiguration wcfg, StateFlag flag) {
        return wcfg.useRegions && !StateFlag.test(WorldGuard.getInstance().getPlatform()
                .getRegionContainer().createQuery().queryState(
                        BukkitAdapter.adapt(hanging.getLocation()),
                        (RegionAssociable) null,
                        flag));
    }

    private boolean isExplosionBreakBlocked(
            Hanging hanging, RemoveCause cause, WorldConfiguration wcfg) {
        if (cause != RemoveCause.EXPLOSION) {
            return false;
        }
        if (hanging instanceof Painting) {
            return blocksMechanic(wcfg.blockEntityPaintingDestroy, wcfg.blockEntityPaintingDestroySetting, hanging.getLocation());
        }
        return hanging instanceof ItemFrame
                && blocksMechanic(wcfg.blockEntityItemFrameDestroy, wcfg.blockEntityItemFrameDestroySetting, hanging.getLocation());
    }

}

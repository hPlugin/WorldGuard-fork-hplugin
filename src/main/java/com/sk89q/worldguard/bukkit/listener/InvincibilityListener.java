package com.sk89q.worldguard.bukkit.listener;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.session.Session;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;

public class InvincibilityListener extends AbstractListener {

    public InvincibilityListener(WorldGuardPlugin plugin) {
        super(plugin);
    }

    private boolean isInvincible(Player player) {
        RegionManager manager = getRegionManager(player.getWorld());
        boolean regionInvincibility = manager != null && manager.hasState(Flags.INVINCIBILITY, State.ALLOW);
        var sessions = WorldGuard.getInstance().getPlatform().getSessionManager();
        if (!regionInvincibility && !sessions.customHandlersRegistered()) return false;
        if (Entities.isNPC(player)) return false;
        LocalPlayer localPlayer = getPlugin().wrapPlayer(player);
        Session session = sessions.get(localPlayer);
        return (regionInvincibility || session.hasInvincibilityHandlers()) && session.isInvincible(localPlayer);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        Entity victim = event.getEntity();
        if (!(victim instanceof Player player)) return;
        if (isInvincible(player)) {
            player.setFireTicks(0);
            event.setCancelled(true);

            if (event instanceof EntityDamageByEntityEvent byEntityEvent) {
                Entity attacker = byEntityEvent.getDamager();

                if (attacker instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
                    attacker = shooter;
                }

                if (getWorldConfig(player.getWorld()).regionInvinciblityRemovesMobs
                        && attacker instanceof LivingEntity && !(attacker instanceof Player)
                        && !(attacker instanceof Tameable tameable && tameable.isTamed())) {
                    attacker.remove();
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityCombust(EntityCombustEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Player player)) return;
        if (isInvincible(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getFoodLevel() < player.getFoodLevel() && isInvincible(player)) {
            event.setCancelled(true);
        }
    }

}

package com.sk89q.worldguard.bukkit.listener;

import static com.sk89q.worldguard.bukkit.listener.AbstractListener.isRegionSupportEnabled;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.isWhitelisted;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.queryState;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.tellErrorMessage;
import static com.sk89q.worldguard.bukkit.listener.RegionProtectionChecks.testBuild;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.bukkit.event.entity.DamageEntityEvent;
import com.sk89q.worldguard.bukkit.protection.events.DisallowedPVPEvent;
import com.sk89q.worldguard.bukkit.util.Entities;
import com.sk89q.worldguard.bukkit.util.Events;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.EntityEquipment;

import javax.annotation.Nullable;

final class RegionEntityDamage {
    static void onDamageEntity(RegionProtectionListener listener, DamageEntityEvent event) {
        if (event.getResult() == Result.ALLOW) return;
        if (!isRegionSupportEnabled(event.getWorld())) return;
        Location target = BukkitAdapter.adapt(event.getTarget());
        RegionAssociable associable = listener.createRegionAssociable(event.getCause());
        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        Player playerAttacker = event.getCause().getFirstPlayer();
        boolean pvp = event.getEntity() instanceof Player && playerAttacker != null && !playerAttacker.equals(event.getEntity());
        if (isWhitelisted(event.getCause(), event.getWorld(), pvp)) return;

        String deniedAction = deniedMaceAction(event, target, associable, query);
        if (deniedAction == null) {
            deniedAction = deniedDamageAction(event, target, associable, query, playerAttacker, pvp);
        }
        if (deniedAction != null) {
            tellErrorMessage(event, event.getCause(), event.getTarget(), deniedAction);
            event.setCancelled(true);
        }
    }

    @Nullable
    private static String deniedMaceAction(
            DamageEntityEvent event,
            Location target,
            RegionAssociable associable,
            RegionQuery query) {
        if (!(event.getOriginalEvent() instanceof EntityDamageByEntityEvent damage)) return null;
        if (damage.getCause() != DamageCause.ENTITY_ATTACK && damage.getCause() != DamageCause.ENTITY_SWEEP_ATTACK) return null;
        if (!(damage.getDamager() instanceof LivingEntity attacker)) return null;
        EntityEquipment equipment = attacker.getEquipment();
        if (equipment == null || equipment.getItemInMainHand().getType() != Material.MACE) return null;
        boolean allowed = query.testState(target, associable, Flags.MACE)
                && query.testState(BukkitAdapter.adapt(attacker.getLocation()), associable, Flags.MACE);
        return allowed ? null : "@wg:protectionActionMace@";
    }

    @Nullable
    private static String deniedDamageAction(
            DamageEntityEvent event,
            Location target,
            RegionAssociable associable,
            RegionQuery query,
            @Nullable Player playerAttacker,
            boolean pvp) {
        if (Entities.isHostile(event.getEntity()) || Entities.isAmbient(event.getEntity())) {
            boolean allowed = !event.hasRelevantFlags()
                    || queryState(query, target, associable, event) != State.DENY;
            return allowed ? null : "@wg:protectionActionHit@";
        }
        if (Entities.isVehicle(event.getEntity().getType())) {
            boolean allowed = testBuild(query, target, associable, event, Flags.DESTROY_VEHICLE);
            return allowed ? null : "@wg:protectionActionChange@";
        }
        if (Entities.isConsideredBuildingIfUsed(event.getEntity())) {
            boolean allowed = testBuild(query, target, associable, event);
            return allowed ? null : "@wg:protectionActionChange@";
        }
        if (pvp) return deniedPvpAction(event, target, associable, query, playerAttacker);
        if (event.getEntity() instanceof Player) {
            boolean allowed = !event.hasRelevantFlags()
                    || queryState(query, target, associable, event) != State.DENY;
            return allowed ? null : "@wg:protectionActionDamage@";
        }
        if (Entities.isNonHostile(event.getEntity())) {
            boolean allowed = testBuild(query, target, associable, event, Flags.DAMAGE_ANIMALS);
            return allowed ? null : "@wg:protectionActionHarm@";
        }
        boolean allowed = testBuild(query, target, associable, event, Flags.INTERACT);
        return allowed ? null : "@wg:protectionActionHit@";
    }

    @Nullable
    private static String deniedPvpAction(
            DamageEntityEvent event,
            Location target,
            RegionAssociable associable,
            RegionQuery query,
            Player playerAttacker) {
        Player defender = (Player) event.getEntity();
        if (Entities.isNPC(defender)) return null;
        LocalPlayer localAttacker = WorldGuardPlugin.inst().wrapPlayer(playerAttacker);
        boolean allowed = testBuild(query, target, associable, event, Flags.PVP)
                && queryState(query, localAttacker.getLocation(), localAttacker, event, Flags.PVP) != State.DENY
                && queryState(query, target, localAttacker, event, Flags.PVP) != State.DENY;
        if (!allowed && Events.fireAndTestCancel(new DisallowedPVPEvent(
                playerAttacker, defender, event.getOriginalEvent()))) return null;
        return allowed ? null : "@wg:protectionActionPvp@";
    }
}

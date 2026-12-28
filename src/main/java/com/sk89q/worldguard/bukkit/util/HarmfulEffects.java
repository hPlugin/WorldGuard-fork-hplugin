package com.sk89q.worldguard.bukkit.util;

import org.bukkit.potion.PotionEffectType;

import java.util.Set;

final class HarmfulEffects {
    static final Set<PotionEffectType> TYPES = Set.of(
            PotionEffectType.SLOWNESS,
            PotionEffectType.MINING_FATIGUE,
            PotionEffectType.INSTANT_DAMAGE,
            PotionEffectType.NAUSEA,
            PotionEffectType.BLINDNESS,
            PotionEffectType.HUNGER,
            PotionEffectType.WEAKNESS,
            PotionEffectType.POISON,
            PotionEffectType.WITHER,
            PotionEffectType.GLOWING,
            PotionEffectType.LEVITATION,
            PotionEffectType.UNLUCK,
            PotionEffectType.BAD_OMEN,
            PotionEffectType.DARKNESS,
            PotionEffectType.TRIAL_OMEN,
            PotionEffectType.WIND_CHARGED,
            PotionEffectType.WEAVING,
            PotionEffectType.OOZING,
            PotionEffectType.INFESTED);
}

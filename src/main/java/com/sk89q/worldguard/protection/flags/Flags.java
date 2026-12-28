package com.sk89q.worldguard.protection.flags;

import com.sk89q.worldedit.world.entity.EntityType;
import com.sk89q.worldedit.world.gamemode.GameMode;
import com.sk89q.worldedit.world.weather.WeatherType;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;

import java.util.List;

import static com.sk89q.worldguard.protection.flags.BuiltinRegistration.register;

public final class Flags {
    public static final List<String> INBUILT_FLAGS = BuiltinRegistration.BUILTINS;

    public static final StateFlag PASSTHROUGH = register(new StateFlag("passthrough", false));
    public static final SetFlag<String> NONPLAYER_PROTECTION_DOMAINS = register(new SetFlag<>("nonplayer-protection-domains", null, new StringFlag(null)));

    public static final StateFlag BUILD = register(new BuildFlag("build", true));

    public static final StateFlag BLOCK_BREAK = register(new StateFlag("block-break", false));
    public static final StateFlag BLOCK_PLACE = register(new StateFlag("block-place", false));
    public static final StateFlag USE = register(new StateFlag("use", false));
    public static final StateFlag INTERACT = register(new StateFlag("interact", false));
    public static final StateFlag DAMAGE_ANIMALS = register(new StateFlag("damage-animals", false));
    public static final StateFlag PVP = register(new StateFlag("pvp", false));
    public static final StateFlag SLEEP = register(new StateFlag("sleep", false));
    public static final StateFlag RESPAWN_ANCHORS = register(new StateFlag("respawn-anchors", false));
    public static final StateFlag TNT = register(new StateFlag("tnt", false));
    public static final StateFlag CHEST_ACCESS = register(new StateFlag("chest-access", false));
    public static final StateFlag PLACE_VEHICLE = register(new StateFlag("vehicle-place", false));
    public static final StateFlag DESTROY_VEHICLE = register(new StateFlag("vehicle-destroy", false));
    public static final StateFlag LIGHTER = register(new StateFlag("lighter", false));
    public static final StateFlag RIDE = register(new StateFlag("ride", false));
    public static final StateFlag POTION_SPLASH = register(new StateFlag("potion-splash", false));
    public static final StateFlag ITEM_FRAME_ROTATE = register(new StateFlag("item-frame-rotation", false));
    public static final StateFlag TRAMPLE_BLOCKS = register(new StateFlag("block-trampling", false));
    public static final StateFlag FIREWORK_DAMAGE = register(new StateFlag("firework-damage", false));
    public static final StateFlag USE_ANVIL = register(new StateFlag("use-anvil", false));
    public static final StateFlag USE_DRIPLEAF = register(new StateFlag("use-dripleaf", false));
    public static final StateFlag WIND_CHARGE_BURST = register(new StateFlag("wind-charge-burst", false));

    public static final StateFlag ITEM_PICKUP = register(new StateFlag("item-pickup", true));
    public static final StateFlag ITEM_DROP = register(new StateFlag("item-drop", true));
    public static final StateFlag EXP_DROPS = register(new StateFlag("exp-drops", true));
    public static final StateFlag FISHING_HOOK = register(new StateFlag("fishing-hook", true));
    public static final StateFlag HOPPER_MINECART_ACCESS = register(new StateFlag("hopper-minecart-access", true));

    public static final StateFlag MOB_DAMAGE = register(new StateFlag("mob-damage", true));
    public static final StateFlag CREEPER_EXPLOSION = register(new StateFlag("creeper-explosion", true));
    public static final StateFlag ENDERDRAGON_BLOCK_DAMAGE = register(new StateFlag("enderdragon-block-damage", true));
    public static final StateFlag GHAST_FIREBALL = register(new StateFlag("ghast-fireball", true));
    public static final StateFlag OTHER_EXPLOSION = register(new StateFlag("other-explosion", true));
    public static final StateFlag BREEZE_WIND_CHARGE = register(new StateFlag("breeze-charge-explosion", true));
    public static final StateFlag WITHER_DAMAGE = register(new StateFlag("wither-damage", true));
    public static final StateFlag ENDER_BUILD = register(new StateFlag("enderman-grief", true));
    public static final StateFlag SNOWMAN_TRAILS = register(new StateFlag("snowman-trails", true));
    public static final StateFlag RAVAGER_RAVAGE = register(new StateFlag("ravager-grief", true));
    public static final StateFlag ENTITY_PAINTING_DESTROY = register(new StateFlag("entity-painting-destroy", true));
    public static final StateFlag ENTITY_ITEM_FRAME_DESTROY = register(new StateFlag("entity-item-frame-destroy", true));

    public static final StateFlag MOB_SPAWNING = register(new StateFlag("mob-spawning", true));
    public static final SetFlag<EntityType> DENY_SPAWN = register(new SetFlag<>("deny-spawn", new RegistryFlag<>(null, EntityType.REGISTRY)));

    public static final StateFlag PISTONS = register(new StateFlag("pistons", true));
    public static final StateFlag FIRE_SPREAD = register(new StateFlag("fire-spread", true));
    public static final StateFlag LAVA_FIRE = register(new StateFlag("lava-fire", true));
    public static final StateFlag LIGHTNING = register(new StateFlag("lightning", true));
    public static final StateFlag SNOW_FALL = register(new StateFlag("snow-fall", true));
    public static final StateFlag SNOW_MELT = register(new StateFlag("snow-melt", true));
    public static final StateFlag ICE_FORM = register(new StateFlag("ice-form", true));
    public static final StateFlag ICE_MELT = register(new StateFlag("ice-melt", true));
    public static final StateFlag FROSTED_ICE_MELT = register(new StateFlag("frosted-ice-melt", true));
    public static final StateFlag FROSTED_ICE_FORM = register(new StateFlag("frosted-ice-form", false));
    public static final StateFlag MUSHROOMS = register(new StateFlag("mushroom-growth", true));
    public static final StateFlag LEAF_DECAY = register(new StateFlag("leaf-decay", true));
    public static final StateFlag GRASS_SPREAD = register(new StateFlag("grass-growth", true));
    public static final StateFlag MYCELIUM_SPREAD = register(new StateFlag("mycelium-spread", true));
    public static final StateFlag VINE_GROWTH = register(new StateFlag("vine-growth", true));
    public static final StateFlag ROCK_GROWTH = register(new StateFlag("rock-growth", true));
    public static final StateFlag SCULK_GROWTH = register (new StateFlag("sculk-growth", true));
    public static final StateFlag CROP_GROWTH = register(new StateFlag("crop-growth", true));
    public static final StateFlag SOIL_DRY = register(new StateFlag("soil-dry", true));
    public static final StateFlag CORAL_FADE = register(new StateFlag("coral-fade", true));
    public static final StateFlag COPPER_FADE = register(new StateFlag("copper-fade", true));
    public static final StateFlag WATER_FLOW = register(new StateFlag("water-flow", true));
    public static final StateFlag LAVA_FLOW = register(new StateFlag("lava-flow", true));
    public static final StateFlag MOISTURE_CHANGE = register(new StateFlag("moisture-change", true));

    public static final RegistryFlag<WeatherType> WEATHER_LOCK = register(new RegistryFlag<>("weather-lock", WeatherType.REGISTRY));
    public static final StringFlag TIME_LOCK = register(new StringFlag("time-lock"));

    public static final SetFlag<String> BLOCKED_CMDS = register(new SetFlag<>("blocked-cmds", new CommandStringFlag(null)));
    public static final SetFlag<String> ALLOWED_CMDS = register(new SetFlag<>("allowed-cmds", new CommandStringFlag(null)));
    public static final MapFlag<String, String> BLOCKED_CMDS_MESSAGES = register(new MapFlag<>(
            "blocked-cmds-messages",
            RegionGroup.NON_MEMBERS,
            new CommandStringFlag(null),
            new StringFlag(null)));

    public static final LocationFlag TELE_LOC = register(new LocationFlag("teleport"));
    public static final LocationFlag SPAWN_LOC = register(new LocationFlag("spawn", RegionGroup.MEMBERS));

    @Deprecated
    public static final StringFlag TELE_MESSAGE = register(new StringFlag("teleport-message",
            "<light_purple>Teleported you to the region '%id%'."));

    public static final StateFlag INVINCIBILITY = register(new StateFlag("invincible", false));
    public static final StateFlag FALL_DAMAGE = register(new StateFlag("fall-damage", true));
    public static final StateFlag FLY = register(new StateFlag("fly", true));
    public static final StateFlag ELYTRA = register(new StateFlag("elytra", true));
    public static final StateFlag MACE = register(new StateFlag("mace", true));
    public static final StateFlag HEALTH_REGEN = register(new StateFlag("natural-health-regen", true));
    public static final StateFlag HUNGER_DRAIN = register(new StateFlag("natural-hunger-drain", true));

    public static final StateFlag ENTRY = register(new StateFlag("entry", true, RegionGroup.NON_MEMBERS));
    public static final StateFlag EXIT = register(new StateFlag("exit", true, RegionGroup.NON_MEMBERS));
    public static final BooleanFlag EXIT_OVERRIDE = register(new BooleanFlag("exit-override"));
    public static final StringFlag ENTRY_COMMAND = register(new StringFlag("entry-command"));
    public static final StringFlag EXIT_COMMAND = register(new StringFlag("exit-command"));
    public static final StringFlag ENTRY_CONSOLE_COMMAND = register(new StringFlag("entry-console-command"));
    public static final StringFlag EXIT_CONSOLE_COMMAND = register(new StringFlag("exit-console-command"));
    public static final StateFlag EXIT_VIA_TELEPORT = register(new StateFlag("exit-via-teleport", true));

    public static final StateFlag ENDERPEARL = register(new StateFlag("enderpearl", true));
    public static final StateFlag CHORUS_TELEPORT = register(new StateFlag("chorus-fruit-teleport", true));

    @Deprecated
    public static final StringFlag GREET_MESSAGE = register(new StringFlag("greeting"));

    @Deprecated
    public static final StringFlag FAREWELL_MESSAGE = register(new StringFlag("farewell"));

    @Deprecated
    public static final StringFlag GREET_TITLE = register(new StringFlag("greeting-title"));

    @Deprecated
    public static final StringFlag FAREWELL_TITLE = register(new StringFlag("farewell-title"));

    public static final RegistryFlag<GameMode> GAME_MODE = register(new RegistryFlag<>("game-mode", GameMode.REGISTRY));

    private static final Number[] DELAY_VALUES = {0, 1, 5};
    private static final Number[] VITALS_VALUES = {0, 5, 10, 20};
    private static final Number[] VITALS_MINS = {0, 10};
    private static final Number[] VITALS_MAXS = {10, 20};
    public static final IntegerFlag HEAL_DELAY = register(new IntegerFlag("heal-delay"), f -> f.setSuggestedValues(DELAY_VALUES));
    public static final IntegerFlag HEAL_AMOUNT = register(new IntegerFlag("heal-amount"), f -> f.setSuggestedValues(VITALS_VALUES));
    public static final DoubleFlag MIN_HEAL = register(new DoubleFlag("heal-min-health"), f -> f.setSuggestedValues(VITALS_MINS));
    public static final DoubleFlag MAX_HEAL = register(new DoubleFlag("heal-max-health"), f -> f.setSuggestedValues(VITALS_MAXS));
    public static final IntegerFlag FEED_DELAY = register(new IntegerFlag("feed-delay"), f -> f.setSuggestedValues(DELAY_VALUES));
    public static final IntegerFlag FEED_AMOUNT = register(new IntegerFlag("feed-amount"), f -> f.setSuggestedValues(VITALS_VALUES));
    public static final IntegerFlag MIN_FOOD = register(new IntegerFlag("feed-min-hunger"), f -> f.setSuggestedValues(VITALS_MINS));
    public static final IntegerFlag MAX_FOOD = register(new IntegerFlag("feed-max-hunger"), f -> f.setSuggestedValues(VITALS_MAXS));

    @Deprecated
    public static final StringFlag DENY_MESSAGE = register(new StringFlag("deny-message",
            "@wg:protectionDeniedUse@"));

    public static final StateFlag SEND_CHAT = register(new StateFlag("send-chat", true));
    public static final StateFlag RECEIVE_CHAT = register(new StateFlag("receive-chat", true));
    public static final BooleanFlag NOTIFY_ENTER = register(new BooleanFlag("notify-enter"));
    public static final BooleanFlag NOTIFY_LEAVE = register(new BooleanFlag("notify-leave"));

    @Deprecated
    public static final StringFlag ENTRY_DENY_MESSAGE = register(new StringFlag("entry-deny-message",
            "@wg:entryDenied@"));

    @Deprecated
    public static final StringFlag EXIT_DENY_MESSAGE = register(new StringFlag("exit-deny-message",
            "@wg:exitDenied@"));

    public static final StateFlag REDSTONE = register(new StateFlag("redstone", true));
    public static final StateFlag SPEAR = register(new StateFlag("spear", true));
    public static final StateFlag WIND_CHARGE = register(new StateFlag("wind-charge", true));
    public static final StateFlag TOTEM = register(new StateFlag("totem", true));
    public static final StateFlag ENDER_CHEST = register(new StateFlag("ender-chest", true));
    public static final StateFlag BUCKET_ENTITIES = register(new StateFlag("bucket-entities", true));
    public static final StateFlag COPPER_GOLEM = register(new StateFlag("copper-golem", true));
    public static final StateFlag KEEP_INVENTORY = register(new StateFlag("keep-inventory", false));
    public static final StateFlag KEEP_EXPERIENCE = register(new StateFlag("keep-experience", false));

    public static final IntegerFlag MOB_LIMIT = register(new LimitFlag("mob-limit"));
    public static final IntegerFlag ENTITY_LIMIT = register(new LimitFlag("entity-limit"));
    public static final IntegerFlag HOPPER_LIMIT = register(new LimitFlag("hopper-limit"));

    public static Flag<?> fuzzyMatchFlag(FlagRegistry flagRegistry, String id) {
        return BuiltinRegistration.fuzzyMatchFlag(flagRegistry, id);
    }

    public static void registerAll() {
    }
}

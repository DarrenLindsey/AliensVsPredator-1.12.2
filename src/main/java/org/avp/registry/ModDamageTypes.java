package org.avp.registry;

import org.avp.AliensVsPredator;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Damage types. Each one is a data file (data/avp/damage_type/*.json) that sets the
 * death message; this class only names them for the code.
 */
public final class ModDamageTypes
{
    /** Tesla coils and (later) other electrical hazards. */
    public static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "electricity"));

    /** Sentry turret rounds. */
    /** A firearm round (player guns). */
    public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(org.avp.AliensVsPredator.MOD_ID, "bullet"));

    public static final ResourceKey<DamageType> SENTRY = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "sentry"));

    public static DamageSource sentry(Level level)
    {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SENTRY));
    }

    /** Armour-piercing sentry rounds (in the minecraft:bypasses_armor damage type tag). */
    public static final ResourceKey<DamageType> SENTRY_AP = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "sentry_ap"));

    public static DamageSource sentryArmorPiercing(Level level)
    {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SENTRY_AP));
    }

    /** Xenomorph acid blood. */
    public static final ResourceKey<DamageType> ACID = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "acid"));
    /** Something bursting out of your chest. */
    public static final ResourceKey<DamageType> CHESTBURSTER = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "chestburster"));

    /** Giving a Shell Constructor your DNA (Sync: "shellConstruct"). */
    public static final ResourceKey<DamageType> SHELL_CONSTRUCT = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "shell_construct"));
    /** Syncing into a shell that was destroyed mid-transfer (Sync: "syncFail"). */
    public static final ResourceKey<DamageType> SYNC_FAIL = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "sync_fail"));

    /** Touching a Containment Field without access. */
    public static final ResourceKey<DamageType> FIELD_SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "field_shock"));

    public static DamageSource of(Level level, ResourceKey<DamageType> key)
    {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    public static DamageSource electricity(Level level)
    {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRICITY));
    }

    private ModDamageTypes()
    {
    }
}

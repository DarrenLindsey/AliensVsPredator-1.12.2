package org.avp.entity.joe;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.entity.joe.net.JoeFormPayload;
import org.avp.sync.ShellMachineBlockEntity;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A player wearing a Working Joe's body, after syncing into a Seegson Joe Storage. The Joe (as
 * {@link WorkingJoeEntity#pack()} wrote it) lives in the player's NeoForge data under
 * {@link ShellMachineBlockEntity#BODY_FORM}, so it travels with the body through Sync and is lost when the body dies.
 * While worn: the Joe's health, armour, strength, knockback resistance and step height, its plating and servo
 * upgrades, no need to breathe or eat, and its battery in place of hunger.
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class JoeForm
{
    /** A Joe's cargo hold (its inventory size). */
    public static final int CARGO_SLOTS = 27;

    private static final ResourceLocation HEALTH = id("joe_form_health"), ARMOR = id("joe_form_armor"), ATTACK = id("joe_form_attack"),
            KNOCKBACK = id("joe_form_knockback"), STEP = id("joe_form_step"), SERVOS = id("joe_form_servos"), FLAT = id("joe_form_flat_battery");

    /** Players whose clients were last told they are a Joe. */
    private static final Set<UUID> SHOWN = new HashSet<>();

    private JoeForm()
    {
    }

    private static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, path);
    }

    /** The worn Joe, or null if the player is in their own body. */
    @Nullable
    public static CompoundTag form(Player player)
    {
        CompoundTag data = player.getPersistentData();
        return data.contains(ShellMachineBlockEntity.BODY_FORM, Tag.TAG_COMPOUND) ? data.getCompound(ShellMachineBlockEntity.BODY_FORM) : null;
    }

    public static boolean isJoe(Player player)
    {
        return form(player) != null;
    }

    static boolean hasUpgrade(CompoundTag form, String upgrade)
    {
        return upgradeCount(form, upgrade) > 0;
    }

    static int upgradeCount(CompoundTag form, String upgrade)
    {
        int count = 0;
        for (Tag tag : form.getList("Upgrades", Tag.TAG_STRING))
        {
            if (tag.getAsString().equals(upgrade))
            {
                count++;
            }
        }
        return count;
    }

    /** Battery size, with its battery modules (as {@link WorkingJoeEntity#maxCharge()}). */
    public static int maxCharge(CompoundTag form)
    {
        return WorkingJoeEntity.batteryCapacity(upgradeCount(form, "battery"));
    }

    /** Charge in tenths of a percent, for the battery bar. */
    static int chargePermille(CompoundTag form)
    {
        return (int) Math.min(1000L, 1000L * form.getInt("Charge") / Math.max(1, maxCharge(form)));
    }

    public static int chargePercent(CompoundTag form)
    {
        return Math.round(100F * form.getInt("Charge") / Math.max(1, maxCharge(form)));
    }

    /** The player puts on this Joe's body, at the Joe's health. */
    static void become(ServerPlayer player, CompoundTag form)
    {
        player.getPersistentData().put(ShellMachineBlockEntity.BODY_FORM, form);
        applyStats(player, form);
        float health = form.contains("Health") ? form.getFloat("Health") : player.getMaxHealth();
        player.setHealth(Math.max(1F, Math.min(health, player.getMaxHealth())));
        player.setAirSupply(player.getMaxAirSupply());
        tellClients(player, true);
    }

    // ------------------------------------------------------------------ stats

    /** Brings the player's attributes in line with the body they wear (done every second anyway). */
    static void refresh(Player player)
    {
        applyStats(player, form(player));
    }

    private static void applyStats(Player player, @Nullable CompoundTag form)
    {
        boolean joe = form != null;
        boolean plating = joe && hasUpgrade(form, "plating");
        set(player, Attributes.MAX_HEALTH, HEALTH, joe ? 20 + (plating ? 20 : 0) : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ARMOR, ARMOR, joe ? 6 + (plating ? 10 : 0) : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, ATTACK, joe ? 6 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, joe ? 0.7 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.STEP_HEIGHT, STEP, joe ? 0.4 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, SERVOS, joe && hasUpgrade(form, "servos") ? 0.35 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        boolean flat = joe && AvpConfig.server(AvpConfig.SERVER.joeNeedsPower) && form.getInt("Charge") <= 0;
        set(player, Attributes.MOVEMENT_SPEED, FLAT, flat ? -0.8 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (player.getHealth() > player.getMaxHealth())
        {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** Permanent modifiers, so a Joe body's health survives saving; reconciled every second either way. */
    private static void set(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation)
    {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null)
        {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (amount == 0)
        {
            if (current != null)
            {
                instance.removeModifier(id);
            }
            return;
        }
        if (current == null || current.amount() != amount || current.operation() != operation)
        {
            instance.removeModifier(id);
            instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player))
        {
            return;
        }
        CompoundTag form = form(player);
        if (form != null)
        {
            // a machine: no air or food to worry about
            player.setAirSupply(player.getMaxAirSupply());
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5F);
            if (AvpConfig.server(AvpConfig.SERVER.joeNeedsPower) && !player.isCreative() && !player.isSpectator())
            {
                int before = form.getInt("Charge");
                int draw = 1 + (player.isSprinting() ? 3 : 0) + (player.swinging ? 4 : 0);
                int after = Math.max(0, before - draw);
                form.putInt("Charge", after);
                int max = maxCharge(form);
                if (before > 0 && after == 0)
                {
                    player.displayClientMessage(Component.translatable("message.avp.joe_form.flat"), true);
                    applyStats(player, form);
                }
                else if (before * 4 >= max && after * 4 < max)
                {
                    player.displayClientMessage(Component.translatable("message.avp.joe_form.low", chargePercent(form)), true);
                }
                else if (before == 0 && after == 0 && player.tickCount % 200 == 0)
                {
                    player.displayClientMessage(Component.translatable("message.avp.joe_form.flat"), true);
                }
            }
        }
        if (player.tickCount % 20 == 0)
        {
            applyStats(player, form);
        }
        if (SHOWN.contains(player.getUUID()) != (form != null))
        {
            tellClients(player, form != null);
        }
        else if (form != null && player.tickCount % 10 == 0)
        {
            // the battery bar on the player's own HUD
            PacketDistributor.sendToPlayer(player, new JoeFormPayload(player.getUUID(), true, chargePermille(form)));
        }
    }

    /** Hit Joes bleed their white fluid. */
    @SubscribeEvent
    public static void hurt(LivingDamageEvent.Post event)
    {
        if (event.getEntity() instanceof ServerPlayer player && isJoe(player) && player.level() instanceof ServerLevel server)
        {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.MILK_BUCKET)), player.getX(), player.getY() + 1.2,
                    player.getZ(), 6, 0.2, 0.3, 0.2, 0.05);
        }
    }

    /** A Joe body that dies is destroyed: the respawned player is human. */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event)
    {
        if (event.isWasDeath())
        {
            event.getEntity().getPersistentData().remove(ShellMachineBlockEntity.BODY_FORM);
        }
    }

    /** Someone new can see this player: tell them what body they're in. */
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event)
    {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer && isJoe(target))
        {
            PacketDistributor.sendToPlayer(viewer, new JoeFormPayload(target.getUUID(), true, 0));
        }
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event)
    {
        SHOWN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event)
    {
        SHOWN.remove(event.getEntity().getUUID());
    }

    private static void tellClients(ServerPlayer player, boolean joe)
    {
        if (joe)
        {
            SHOWN.add(player.getUUID());
        }
        else
        {
            SHOWN.remove(player.getUUID());
        }
        CompoundTag form = form(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new JoeFormPayload(player.getUUID(), joe, 0));
        if (joe && form != null)
        {
            PacketDistributor.sendToPlayer(player, new JoeFormPayload(player.getUUID(), true, chargePermille(form)));
        }
    }
}

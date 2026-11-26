package org.avp.cloning;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class CloneRespawn
{
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event)
    {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || !AvpConfig.server(AvpConfig.SERVER.cloneDeathRecovery))
        {
            return;
        }
        player.getLastDeathLocation().ifPresent(death -> {
            var level = player.serverLevel().getServer().getLevel(death.dimension());
            if (level != null)
            {
                CloneMachineBlockEntity.recoverAfterDeath(player, level, death.pos());
            }
        });
    }

    private CloneRespawn()
    {
    }
}

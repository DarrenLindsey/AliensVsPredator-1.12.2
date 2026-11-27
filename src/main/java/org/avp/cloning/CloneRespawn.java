package org.avp.cloning;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;

import net.minecraft.server.TickTask;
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
        var server = player.serverLevel().getServer();
        player.getLastDeathLocation().ifPresent(death -> server.tell(new TickTask(server.getTickCount(), () -> {
            // Vanilla still finalizes the normal respawn and its packets after firing this event.
            if (server.getPlayerList().getPlayer(player.getUUID()) == player && player.isAlive() && !player.isSpectator())
            {
                var level = server.getLevel(death.dimension());
                if (level != null)
                {
                    CloneMachineBlockEntity.recoverAfterDeath(player, level, death.pos());
                }
            }
        })));
    }

    private CloneRespawn()
    {
    }
}

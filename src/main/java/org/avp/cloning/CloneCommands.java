package org.avp.cloning;

import org.avp.AliensVsPredator;

import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class CloneCommands
{
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event)
    {
        event.getDispatcher().register(Commands.literal("avpclones").then(Commands.literal("switch")
                .then(Commands.argument("source", BlockPosArgument.blockPos())
                        .then(Commands.argument("destination", BlockPosArgument.blockPos())
                                .executes(context -> CloneMachineBlockEntity.switchBody(context.getSource().getPlayerOrException(),
                                        BlockPosArgument.getBlockPos(context, "source"),
                                        BlockPosArgument.getBlockPos(context, "destination")))))));
    }

    private CloneCommands()
    {
    }
}

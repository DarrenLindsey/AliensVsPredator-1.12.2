package org.avp.registry;

import org.avp.AliensVsPredator;
import org.avp.block.StorageBlock;
import org.avp.block.entity.StorageBlockEntity;

import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * "Capabilities" are NeoForge's shared way for blocks to say "I have an
 * inventory / energy / fluid tank". Hoppers, pipes, Applied Energistics 2 and
 * Create all look for these, so registering them here is all the compatibility
 * those mods need for basic item transfer.
 */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModCapabilities
{
    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event)
    {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new org.avp.entity.joe.PackedJoeBattery(stack), ModItems.WORKING_JOE.get());
        // Lockers and crates: any side gives access to the 64 slots.
        // Registered on the block (not just the block entity) so the top half of a locker works too.
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) ->
        {
            var invPos = state.getBlock() instanceof StorageBlock storage && storage.isTall()
                    && state.getValue(StorageBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            return level.getBlockEntity(invPos) instanceof StorageBlockEntity storageBe ? storageBe.getItems() : null;
        }, ModBlocks.storageBlocks());
    }

    /** Energy (FE): cables and generators from any mod can power lights and machines. */
    @SubscribeEvent
    public static void registerEnergy(RegisterCapabilitiesEvent event)
    {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.POWERED.get(), (be, side) -> be.getEnergy());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.SHELL_CONSTRUCTOR.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.SHELL_STORAGE.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.JOE_STORAGE.get(), (be, side) -> be.joeEnergy);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.TREADMILL.get(), (be, side) -> be.energy);
        // blast doors: any piece accepts power for the whole door
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) ->
                state.getBlock() instanceof org.avp.block.BlastDoorBlock door && door.controller(level, state, pos) != null
                        ? door.controller(level, state, pos).getEnergy() : null,
                ModBlocks.BLASTDOOR.get(), ModBlocks.BLASTDOOR_SEVASTOPOL.get());
    }

    /** The power network: powerlines pass FE along; generators, cells and machines store it. */
    @SubscribeEvent
    public static void registerPowerNetwork(RegisterCapabilitiesEvent event)
    {
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) ->
                        org.avp.power.PowerNetwork.isConductor(state) ? new org.avp.power.PowerNetwork.ConductorEnergy(level, pos, side) : null,
                ModBlocks.POWERLINE.get(), ModBlocks.REDSTONESENSOR.get(), ModBlocks.BREAKER.get());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.FUSION_REACTOR.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ATMOSPHERE_PROCESSOR.get(), (be, side) -> be.energyFor());
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) -> {
            var chamber = org.avp.entity.joe.JoeFabricationBlock.chamberAt(level, pos, state);
            return chamber != null ? chamber.energyFor() : null;
        }, ModBlocks.JOE_FABRICATION.get());
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) -> {
            var chamber = org.avp.entity.joe.JoeFabricationBlock.chamberAt(level, pos, state);
            return chamber != null ? chamber.ports() : null;
        }, ModBlocks.JOE_FABRICATION.get());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.JOE_CHARGER.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.SEEGSON_TERMINAL.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CONVEYOR.get(), (be, side) -> be.input);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.CONVEYOR.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BELT_ANCHOR.get(), (be, side) -> be.input);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.XENO_LAB.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.XENO_LAB.get(), (be, side) -> be.items);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.QUEEN_CELL.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.QUEEN_CELL.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.XENO_REACTOR.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.XENO_REACTOR.get(), (be, side) -> be.fuel);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.HOSE_ANCHOR.get(), (be, side) -> be.tank);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.REFINERY.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PNEUMATIC_STATION.get(), (be, side) -> be.automation);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.COMPRESSOR.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.APOLLO_CORE.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.SEISMIC_DRILL.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.FIELD_PROJECTOR.get(), (be, side) -> be.energyFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.SEISMIC_DRILL.get(), (be, side) -> be.output());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.APOLLO_CORE.get(), (be, side) -> be.handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.REFINERY.get(), (be, side) -> be.itemsFor(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.REFINERY.get(), (be, side) -> be.fluidsFor());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.FUSION_REACTOR.get(), (be, side) -> be.fuelInput);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.POWER_MACHINE.get(), (be, side) -> be.energyFor(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ASSEMBLER.get(), (be, side) -> be.energyFor());
        // automation (AE2 pattern providers, Create, hoppers): materials in, results out
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ASSEMBLER.get(), (be, side) -> be.automation());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.TURRET.get(), (be, side) -> be.energyFor());
        // hoppers and pipes can load sentry ammo
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.TURRET.get(), (be, side) -> be.ammoInput());
        // cryostasis tube: hoppers can collect harvested royal jelly
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) ->
                be instanceof org.avp.block.entity.PoweredBlockEntity tube ? tube.jellyOutput() : null, ModBlocks.CRYOSTASISTUBE.get());
        // the Universal Generator's fuel slot: hoppers and pipes can feed it
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.POWER_MACHINE.get(),
                (be, side) -> be.kind() == org.avp.block.PowerMachineBlock.Kind.GENERATOR ? be.getFuel() : null);
    }

    private ModCapabilities()
    {
    }
}

package org.avp.world.hive;

import org.avp.AliensVsPredator;
import org.avp.config.AvpConfig;
import org.avp.entity.parasite.FacehuggerEntity;
import org.avp.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** One hidden royal egg in selected generated villages, seeded on the server thread. */
@EventBusSubscriber(modid = AliensVsPredator.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class VillageHiveOrigins
{
    private VillageHiveOrigins()
    {
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event)
    {
        if (!(event.getEntity() instanceof Villager villager) || !(villager.level() instanceof ServerLevel level)
                || !level.dimension().equals(Level.OVERWORLD) || !villager.isAlive() || villager.isBaby()
                || Math.floorMod(villager.tickCount + villager.getId(), 200) != 0
                || !AvpConfig.server(AvpConfig.SERVER.hives))
        {
            return;
        }
        int chance = AvpConfig.server(AvpConfig.SERVER.villageRoyalEggChance);
        if (chance == 0)
        {
            return;
        }
        BlockPos at = villager.blockPosition();
        var chunk = level.getChunkSource().getChunkNow(villager.chunkPosition().x, villager.chunkPosition().z);
        if (chunk == null || chunk.getAllReferences().isEmpty())
        {
            return;
        }
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var reference : chunk.getAllReferences().entrySet())
        {
            var id = registry.getKey(reference.getKey());
            if (id == null || !registry.getHolder(ResourceKey.create(Registries.STRUCTURE, id))
                    .map(holder -> holder.is(StructureTags.VILLAGE)).orElse(false))
            {
                continue;
            }
            for (long village : reference.getValue())
            {
                if (!selected(level.getSeed(), village, chance))
                {
                    continue;
                }
                ChunkPos origin = new ChunkPos(village);
                var startChunk = level.getChunkSource().getChunkNow(origin.x, origin.z);
                StructureStart start = startChunk == null ? null : startChunk.getStartForStructure(reference.getKey());
                if (start != null && start.isValid() && start.getBoundingBox().isInside(at))
                {
                    trySeed(level, villager, village, start.getBoundingBox());
                }
            }
        }
    }

    static boolean selected(long worldSeed, long village, int chance)
    {
        return RandomSource.create(worldSeed ^ Long.rotateLeft(village, 17) ^ 0x8BF0ED9A2B67E213L).nextInt(100) < chance;
    }

    static boolean trySeed(ServerLevel level, Villager villager, long village, BoundingBox bounds)
    {
        HiveData data = HiveData.get(level);
        BlockPos at = villager.blockPosition();
        if (data.hasVillageEgg(village) || data.nearest(at, HiveData.spacing()).isPresent()
                || !FacehuggerEntity.isValidHost(villager))
        {
            return false;
        }
        var spot = BlockPos.findClosestMatch(at, 6, 2, pos -> bounds.isInside(pos)
                && pos.distSqr(at) >= 4 && hiddenFloor(level, villager, pos));
        if (spot.isEmpty())
        {
            return false;
        }
        var egg = ModEntities.OVAMORPH.get().create(level);
        if (egg == null)
        {
            return false;
        }
        Vec3 start = Vec3.atBottomCenterOf(spot.get());
        egg.setFoundingEgg();
        egg.setPersistenceRequired();
        egg.moveTo(start.x, start.y, start.z, level.random.nextFloat() * 360F, 0F);
        if (!level.noCollision(egg) || !level.addFreshEntity(egg))
        {
            return false;
        }
        data.recordVillageEgg(village);
        return true;
    }

    private static boolean hiddenFloor(ServerLevel level, Villager villager, BlockPos pos)
    {
        if (!level.isLoaded(pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())
                || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                || level.canSeeSky(pos))
        {
            return false;
        }
        Vec3 egg = Vec3.atBottomCenterOf(pos).add(0, 0.8, 0);
        for (var player : level.players())
        {
            double distance = player.distanceToSqr(egg);
            if (distance < 8 * 8)
            {
                return false;
            }
            if (distance <= 96 * 96)
            {
                var hit = level.clip(new ClipContext(player.getEyePosition(), egg,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, villager));
                if (hit.getType() == HitResult.Type.MISS
                        || !level.getBlockState(hit.getBlockPos()).isSolidRender(level, hit.getBlockPos()))
                {
                    return false; // Glass or an open window does not conceal an egg.
                }
            }
        }
        return true;
    }
}

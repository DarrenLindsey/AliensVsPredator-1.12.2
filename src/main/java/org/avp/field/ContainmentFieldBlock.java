package org.avp.field;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.avp.config.AvpConfig;
import org.avp.registry.ModDamageTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a Containment Field. It can't be mined or blown up: hits cost its Field Projector power instead. The
 * projector's owner, trusted players and their Joes and bonded Xenos walk through; everyone else is stopped, and with
 * shock on, hurt. A block whose projector is gone or off removes itself on a random tick.
 */
public class ContainmentFieldBlock extends Block
{
    public static final BooleanProperty SHOCK = BooleanProperty.create("shock");
    /** With shock on, the solid part is inset a little so whatever pushes against it is "inside" and gets hurt. */
    private static final VoxelShape SHOCK_SHAPE = Block.box(1, 1, 1, 15, 15, 15);
    /** Explosions ask each block's resistance along many rays; charge once per block per explosion. */
    private static final Map<Explosion, Set<Long>> EXPLODED = new WeakHashMap<>();

    public ContainmentFieldBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SHOCK, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(SHOCK);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context)
    {
        if (context instanceof EntityCollisionContext ec && ec.getEntity() instanceof Entity entity && getter instanceof Level level)
        {
            if (entity.isSpectator())
            {
                return Shapes.empty();
            }
            FieldProjectorBlockEntity projector = FieldAccess.projectorFor(level, pos);
            boolean access = entity instanceof Player player && player.isCreative()
                    || projector != null && FieldAccess.allows(projector, entity);
            if (access)
            {
                // "Solid to owner" on the projector, or field boots worn while standing on top (sneak to drop through)
                if (projector != null && projector.solidToTrusted()
                        || FieldAccess.wearsFieldBoots(entity) && !context.isDescending() && context.isAbove(Shapes.block(), pos, false))
                {
                    return Shapes.block();
                }
                return Shapes.empty();
            }
        }
        return state.getValue(SHOCK) ? SHOCK_SHAPE : Shapes.block();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context)
    {
        return Shapes.empty();
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction)
    {
        return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter getter, BlockPos pos)
    {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter getter, BlockPos pos)
    {
        return true;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity)
    {
        if (level.isClientSide || !state.getValue(SHOCK) || !(entity instanceof LivingEntity living))
        {
            return;
        }
        FieldProjectorBlockEntity projector = FieldAccess.projectorFor(level, pos);
        if (projector == null || FieldAccess.allows(projector, entity))
        {
            return;
        }
        if (living.hurt(ModDamageTypes.of(level, ModDamageTypes.FIELD_SHOCK), 4.0F))
        {
            projector.drain(AvpConfig.server(AvpConfig.SERVER.fieldShockCost));
            level.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 0.6F, 1.8F);
        }
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player)
    {
        if (level.isClientSide)
        {
            return;
        }
        FieldProjectorBlockEntity projector = FieldAccess.projectorFor(level, pos);
        if (projector == null)
        {
            return;
        }
        if (FieldAccess.allows(projector, player))
        {
            // someone with access: three quick punches open a 2 x 2 doorway for 2 seconds
            projector.punch(player, pos);
            return;
        }
        projector.drain(AvpConfig.server(AvpConfig.SERVER.fieldHitCost));
        if (state.getValue(SHOCK) && !FieldAccess.allows(projector, player)
                && player.hurt(ModDamageTypes.of(level, ModDamageTypes.FIELD_SHOCK), 4.0F))
        {
            projector.drain(AvpConfig.server(AvpConfig.SERVER.fieldShockCost));
            player.displayClientMessage(Component.translatable("message.avp.field_shock"), true);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player)
    {
        // only creative players can break it (hardness -1); that's free, and the projector puts it straight back
        if (!level.isClientSide && FieldAccess.projectorFor(level, pos) instanceof FieldProjectorBlockEntity projector)
        {
            projector.replace(pos, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter getter, BlockPos pos, Explosion explosion)
    {
        if (getter instanceof ServerLevel level)
        {
            boolean first;
            synchronized (EXPLODED)
            {
                first = EXPLODED.computeIfAbsent(explosion, e -> new HashSet<>()).add(pos.asLong());
            }
            if (first && FieldAccess.projectorFor(level, pos) instanceof FieldProjectorBlockEntity projector)
            {
                projector.drain(AvpConfig.server(AvpConfig.SERVER.fieldExplosionCost));
            }
        }
        return 3_600_000F;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
    {
        FieldOwnership ownership = FieldOwnership.get(level);
        BlockPos owner = ownership.owner(pos);
        if (owner != null && level.isLoaded(owner))
        {
            if (level.getBlockEntity(owner) instanceof FieldProjectorBlockEntity projector && projector.isUp())
            {
                return;
            }
            if (!(level.getBlockEntity(owner) instanceof FieldProjectorBlockEntity))
            {
                ownership.release(pos); // the projector is gone for good
            }
        }
        // an orphan, a projector that's off, or one that isn't loaded (it puts the block back when it loads)
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state)
    {
        return ItemStack.EMPTY;
    }
}

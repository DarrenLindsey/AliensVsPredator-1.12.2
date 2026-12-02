package org.avp.entity.joe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

/** A walk-on, single-berth charger for a Working Joe. */
public final class JoeServicePodBlock extends JoeChargerBlock
{
    public static final MapCodec<JoeServicePodBlock> CODEC = simpleCodec(JoeServicePodBlock::new);
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    public JoeServicePodBlock(Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends JoeChargerBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(OCCUPIED);
    }

    static Vec3 berth(BlockPos pos)
    {
        return Vec3.atBottomCenterOf(pos).add(0, PAD_HEIGHT, 0);
    }

    static boolean isDocked(WorkingJoeEntity joe, BlockPos pos)
    {
        Vec3 feet = joe.position();
        Vec3 berth = berth(pos);
        return joe.onGround() && Math.abs(feet.y - berth.y) < 0.08
                && Math.abs(feet.x - berth.x) < 0.45 && Math.abs(feet.z - berth.z) < 0.45;
    }

    @Override
    protected String statusMessage()
    {
        return "message.avp.joe_service_pod";
    }
}


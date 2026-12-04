package org.avp.entity.joe;

import org.avp.entity.joe.JoeProgram.Instr;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class SwitchTask implements JoeTask
{
    private final WorkingJoeEntity joe;

    private final Instr instr;
    private final Walker walker;

    SwitchTask(WorkingJoeEntity joe, Instr instr)
    {
        this.joe = joe;
        this.walker = new Walker(joe);
        this.instr = instr;
    }

    @Override
    public boolean tick()
    {
        if (!walker.reached(instr.a, 2.8))
        {
            return false;
        }
        Level level = joe.level();
        BlockState state = level.getBlockState(instr.a);
        switch (instr.op)
        {
            case LEVER ->
            {
                if (state.getBlock() instanceof LeverBlock lever)
                {
                    if (state.getValue(LeverBlock.POWERED) != instr.flag)
                    {
                        lever.pull(state, level, instr.a, null);
                    }
                }
                else
                {
                    joe.report("There is no lever at " + WorkingJoeEntity.where(instr.a) + ".");
                }
            }
            case PRESS ->
            {
                if (state.getBlock() instanceof ButtonBlock button)
                {
                    if (!state.getValue(ButtonBlock.POWERED))
                    {
                        button.press(state, level, instr.a, null);
                        level.playSound(null, instr.a, SoundEvents.STONE_BUTTON_CLICK_ON, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 1F);
                    }
                }
                else
                {
                    joe.report("There is no button at " + WorkingJoeEntity.where(instr.a) + ".");
                }
            }
            default ->
            {
                boolean open = instr.op == JoeProgram.Op.OPEN;
                if (state.getBlock() instanceof DoorBlock door)
                {
                    door.setOpen(joe, level, state, instr.a, open);
                }
                else if (state.hasProperty(BlockStateProperties.OPEN))
                {
                    level.setBlock(instr.a, state.setValue(BlockStateProperties.OPEN, open), 10);
                }
                else
                {
                    joe.report("There is no door at " + WorkingJoeEntity.where(instr.a) + ".");
                }
            }
        }
        joe.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    @Override
    public String describe()
    {
        return instr.op.name().toLowerCase(java.util.Locale.ROOT) + " at " + WorkingJoeEntity.where(instr.a);
    }
}

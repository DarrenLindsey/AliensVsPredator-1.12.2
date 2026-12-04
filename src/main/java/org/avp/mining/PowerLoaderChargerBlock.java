package org.avp.mining;

import org.avp.entity.joe.JoeChargerBlock;

import com.mojang.serialization.MapCodec;

import net.minecraft.world.level.block.BaseEntityBlock;

/**
 * A low charging pad for Power Loaders: wire it to the power network and park a loader on or next to it. It shares the
 * Joe charging pad's FE buffer and block entity, but charges only loaders.
 */
public final class PowerLoaderChargerBlock extends JoeChargerBlock
{
    public static final MapCodec<PowerLoaderChargerBlock> CODEC = simpleCodec(PowerLoaderChargerBlock::new);

    public PowerLoaderChargerBlock(Properties properties)
    {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected String statusMessage()
    {
        return "message.avp.power_loader_charger";
    }
}

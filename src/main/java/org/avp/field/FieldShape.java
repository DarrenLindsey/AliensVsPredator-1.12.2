package org.avp.field;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/**
 * The shapes a Field Projector can raise. Each is worked out in the projector's own frame (forward is the way it
 * faces, right is clockwise from that), then turned into world positions. The near face of the shape is
 * {@code offset + 1} blocks in front of the projector, so the projector is never inside its own field.
 */
public enum FieldShape
{
    WALL, BOX, DOME;

    public static FieldShape byIndex(int i)
    {
        FieldShape[] all = values();
        return all[Math.floorMod(i, all.length)];
    }

    /** The shell of the shape: the positions that become field blocks. */
    public Set<BlockPos> positions(BlockPos origin, Direction facing, int width, int height, int depth, int offset)
    {
        Set<BlockPos> out = new LinkedHashSet<>();
        int left = -(width / 2);
        int near = offset + 1;
        switch (this)
        {
            case WALL ->
            {
                for (int x = left; x < left + width; x++)
                {
                    for (int y = 0; y < height; y++)
                    {
                        out.add(local(origin, facing, x, y, near));
                    }
                }
            }
            case BOX ->
            {
                int far = near + depth - 1;
                for (int x = left; x < left + width; x++)
                {
                    for (int y = 0; y < height; y++)
                    {
                        for (int z = near; z <= far; z++)
                        {
                            boolean shell = x == left || x == left + width - 1 || y == 0 || y == height - 1 || z == near || z == far;
                            if (shell)
                            {
                                out.add(local(origin, facing, x, y, z));
                            }
                        }
                    }
                }
            }
            case DOME ->
            {
                double rx = Math.max(1, width / 2.0), ry = Math.max(1, height), rz = Math.max(1, depth / 2.0);
                double cx = left + width / 2.0, cz = near + depth / 2.0;
                for (int x = left; x < left + width; x++)
                {
                    for (int y = 0; y < height; y++)
                    {
                        for (int z = near; z < near + depth; z++)
                        {
                            if (inDome(x, y, z, rx, ry, rz, cx, cz)
                                    && (!inDome(x + 1, y, z, rx, ry, rz, cx, cz) || !inDome(x - 1, y, z, rx, ry, rz, cx, cz)
                                    || !inDome(x, y + 1, z, rx, ry, rz, cx, cz)
                                    || !inDome(x, y, z + 1, rx, ry, rz, cx, cz) || !inDome(x, y, z - 1, rx, ry, rz, cx, cz)))
                            {
                                out.add(local(origin, facing, x, y, z));
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    /** A box around every position the shape could take (used on the client to decide who passes). */
    public static AABB bounds(BlockPos origin, Direction facing, int width, int height, int depth, int offset, FieldShape shape)
    {
        int left = -(width / 2);
        int near = offset + 1;
        int far = shape == WALL ? near : near + depth - 1;
        BlockPos a = local(origin, facing, left, 0, near);
        BlockPos b = local(origin, facing, left + width - 1, height - 1, far);
        return AABB.encapsulatingFullBlocks(a, b);
    }

    private static boolean inDome(int x, int y, int z, double rx, double ry, double rz, double cx, double cz)
    {
        if (y < 0)
        {
            return true; // the floor: never part of the shell
        }
        double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5) / ry, dz = (z + 0.5 - cz) / rz;
        return dx * dx + dy * dy + dz * dz <= 1.0;
    }

    private static BlockPos local(BlockPos origin, Direction facing, int right, int up, int forward)
    {
        Direction side = facing.getClockWise();
        return origin.offset(facing.getStepX() * forward + side.getStepX() * right, up,
                facing.getStepZ() * forward + side.getStepZ() * right);
    }
}

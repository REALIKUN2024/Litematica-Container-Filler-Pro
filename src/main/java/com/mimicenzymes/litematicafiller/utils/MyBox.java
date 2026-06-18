package com.mimicenzymes.litematicafiller.utils;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.util.Iterator;

public class MyBox extends Box implements Iterable<BlockPos> {
    public boolean yIncrement = true;
    public boolean xIncrement = true;
    public boolean zIncrement = true;

    public MyBox(double x1, double y1, double z1, double x2, double y2, double z2) {
        super(x1, y1, z1, x2, y2, z2);
    }

    public MyBox(fi.dy.masa.litematica.selection.Box box) {
        this(Vec3d.of(box.getPos1()), Vec3d.of(box.getPos2()));
    }

    public MyBox(BlockPos pos) {
        this(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
    }

    public MyBox(Vec3d pos1, Vec3d pos2) {
        this(pos1.x, pos1.y, pos1.z, pos2.x, pos2.y, pos2.z);
    }

    @Override
    public boolean contains(double x, double y, double z) {
        return x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
    }

    @Override
    public MyBox expand(double x, double y, double z) {
        double d = this.minX - x;
        double e = this.minY - y;
        double f = this.minZ - z;
        double g = this.maxX + x;
        double h = this.maxY + y;
        double i = this.maxZ + z;
        return new MyBox(d, e, f, g, h, i);
    }

    @Override
    public MyBox expand(double value) {
        return this.expand(value, value, value);
    }

    @Override
    public @NotNull Iterator<BlockPos> iterator() {
        return new Iterator<>() {
            private BlockPos currPos;

            @Override
            public boolean hasNext() {
                if (currPos == null) return true;
                int x = currPos.getX();
                int y = currPos.getY();
                int z = currPos.getZ();
                int targetX = xIncrement ? (int) maxX : (int) minX;
                int targetY = yIncrement ? (int) maxY : (int) minY;
                int targetZ = zIncrement ? (int) maxZ : (int) minZ;
                return !(x == targetX && y == targetY && z == targetZ);
            }

            @Override
            public BlockPos next() {
                if (currPos == null) {
                    currPos = new BlockPos(
                            (int) (xIncrement ? minX : maxX),
                            (int) (yIncrement ? minY : maxY),
                            (int) (zIncrement ? minZ : maxZ)
                    );
                    return currPos;
                }

                int x = currPos.getX();
                int y = currPos.getY();
                int z = currPos.getZ();

                // XZY iteration order
                x += xIncrement ? 1 : -1;
                if (xIncrement ? x > maxX : x < minX) {
                    x = (int) (xIncrement ? minX : maxX);
                    z += zIncrement ? 1 : -1;
                    if (zIncrement ? z > maxZ : z < minZ) {
                        z = (int) (zIncrement ? minZ : maxZ);
                        y += yIncrement ? 1 : -1;
                    }
                }

                currPos = new BlockPos(x, y, z);
                return currPos;
            }
        };
    }
}

package me.alexdevs.classicPeripherals.utils;

import net.minecraft.core.BlockPos;

import java.util.Objects;

public record Point2i(int x, int z) {
    public static Point2i of(BlockPos pos) {
        return new Point2i(pos.getX(), pos.getZ());
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Point2i(int x1, int z1))) return false;
        return x == x1 && z == z1;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, z);
    }
}

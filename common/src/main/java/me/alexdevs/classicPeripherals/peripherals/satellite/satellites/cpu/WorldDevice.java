package me.alexdevs.classicPeripherals.peripherals.satellite.satellites.cpu;

import me.alexdevs.classicPeripherals.core.orbit.OrbitDevice;
import me.alexdevs.classicPeripherals.core.orbit.OrbitFunction;
import me.alexdevs.classicPeripherals.core.orbit.OrbitSystem;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.peripherals.satellite.satellites.CpuSatellite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;

public class WorldDevice extends OrbitDevice {
    private final CpuSatellite satellite;

    public WorldDevice(CpuSatellite satellite, int deviceId, OrbitSystem machine) {
        super("world", deviceId, machine);
        this.satellite = satellite;
    }

    @OrbitFunction(1)
    private int getWorldTime(Machine machine, int[] args) {
        return (int) satellite.getLevel().getDayTime();
    }

    @OrbitFunction(2)
    private int getX(Machine machine, int[] args) {
        return satellite.getBlockPos().getX();
    }

    @OrbitFunction(3)
    private int getY(Machine machine, int[] args) {
        return satellite.getBlockPos().getY();
    }

    @OrbitFunction(4)
    private int getZ(Machine machine, int[] args) {
        return satellite.getBlockPos().getZ();
    }

    @OrbitFunction(5)
    private int isRaining(Machine machine, int[] args) {
        return satellite.getLevel().isRaining() ? 1 : 0;
    }

    @OrbitFunction(6)
    private int isThundering(Machine machine, int[] args) {
        return satellite.getLevel().isThundering() ? 1 : 0;
    }

    @OrbitFunction(7)
    private int countPlayers(Machine machine, int[] args) {
        var level = satellite.getLevel();
        var pos = satellite.getBlockPos();
        var top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        var range = satellite.getRange();
        var surfacePlayers = level.getPlayers(player -> {
            var playerPos = player.position();
            var blockPos = new BlockPos((int) playerPos.x(), (int) playerPos.y(), (int) playerPos.z()).above();
            return player.distanceToSqr(top.getCenter()) <= range * range && level.canSeeSky(blockPos);
        });

        return surfacePlayers.size();
    }
}

package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.core.riscv.Machine;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.SatelliteLauncherBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;

public class Satellite extends SatelliteDevice {
    public static final int MAX_DATA_QUEUE_SIZE = 255;
    private final static RandomSource random = RandomSource.create();

    public enum RuntimeType {
        relay("relay", true),
        gps("gps", false),
        cpu("cpu", true),
        ;

        public final String name;
        public final boolean canReceive;

        RuntimeType(String name, boolean canReceive) {
            this.name = name;
            this.canReceive = canReceive;
        }
    }

    private final Queue<String> dataQueue = new ArrayDeque<>(20);
    private final RuntimeType runtimeType;
    private final UUID uuid;
    private BlockPos position;
    private final ServerLevel level;
    private boolean destructionPending = false;
    private boolean destroyed = false;
    private int destructionTime = 0;
    private Object destructionSource = null;
    private boolean running = true;
    private Machine machine = null;

    public Satellite(SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level,
            RuntimeType runtimeType) {
        super(network, SatelliteType.SATELLITE);

        this.runtimeType = runtimeType;
        this.uuid = uuid;
        this.position = position;
        this.level = level;
    }

    private String serializeBlockPos() {
        return String.format("%d;%d;%d", position.getX(), position.getY(), position.getZ());
    }

    public UUID getUUID() {
        return uuid;
    }

    public RuntimeType getRuntimeType() {
        return runtimeType;
    }

    @Override
    public void tick(ServerLevel level) {
        if (destroyed || !running) {
            return;
        }

        if (destructionPending) {
            if (destructionTime <= 0) {
                destroyNow();
            }
            destructionTime--;
            return;
        }

        switch (runtimeType) {
            case relay:
                while (!dataQueue.isEmpty()) {
                    var data = dataQueue.poll();
                    broadcast(data);
                }

                break;
            case gps:
                var gameTime = level.getGameTime();
                // every 20 ticks (1 second) broadcast GPS coordinates of the satellite.
                if (gameTime % 20 == 0) {
                    broadcast(serializeBlockPos());
                }

                break;
            case cpu:
                if (machine != null) {
                    machine.run(ClassicPeripherals.CONFIG.satelliteCpuCycles / 20);
                } else {
                    loadCpu();
                }

                break;
        }
    }

    @Override
    public void onDataReceived(String data, SatelliteDevice source) {
        if (destroyed || !running) {
            return;
        }

        if (runtimeType.canReceive) {
            if (dataQueue.size() < MAX_DATA_QUEUE_SIZE) {
                dataQueue.add(data);
            }
        }
    }

    @Override
    public int getRange() {
        return ClassicPeripherals.CONFIG.satelliteRange;
    }

    @Override
    public Vec3 getPosition() {
        return position.getCenter();
    }

    public BlockPos getBlockPos() {
        return position;
    }

    public void setPosition(BlockPos pos) {
        position = pos;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    @Override
    public ServerLevel getLevel() {
        return level;
    }

    public void destroy(Object source, boolean instant) {
        destructionPending = true;
        if (instant) {
            destructionTime = 0;
            return;
        }

        destructionSource = source;
        // funny sound calculation or something
        var altitude = position.getY();
        var speedSound = 343f;

        destructionTime = (int) (altitude / speedSound * 20);
    }

    public void destroyNow() {
        destroyed = true;
        network.removeSatellite(this);
        level.playSound(null, position, ModRegistry.Sounds.SATELLITE_DESTROY.get(), SoundSource.BLOCKS, 10000.0F,
                0.5F + random.nextFloat() * 0.2F);

        if (destructionSource instanceof SatelliteLauncherBlockEntity be) {
            var chance = Math.random() <= ClassicPeripherals.CONFIG.satelliteCalamityChance;
            if (chance) {
                var pos = be.getBlockPos();
                Player player = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 128, false);
                if (player != null && level.canSeeSky(pos.above())) {
                    explode(player.getX(), player.getEyeY() + 0.1, player.getZ());
                }
            }
        }
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Satellite other && position.equals(other.position) && level.equals(other.level)
                && uuid.equals(other.uuid);
    }

    public void loadCpu() {
        if (machine == null) {
            machine = new Machine();
        }
    }

    private void explode(double x, double y, double z) {
        var damageSource = new DamageSource(level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ModRegistry.DamageTypes.SATELLITE));

        level.explode(
                null,
                damageSource,
                new ExplosionCalculator(),
                x, y, z,
                4.0F,
                false,
                Level.ExplosionInteraction.MOB);
    }

    private static class ExplosionCalculator extends ExplosionDamageCalculator {
        @Override
        public boolean shouldBlockExplode(Explosion explosion, BlockGetter reader, BlockPos pos, BlockState state, float power) {
            return false;
        }

        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return entity instanceof Player;
        }
    }
}

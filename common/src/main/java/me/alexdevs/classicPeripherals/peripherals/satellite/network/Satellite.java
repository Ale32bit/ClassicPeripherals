package me.alexdevs.classicPeripherals.peripherals.satellite.network;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.api.SatelliteType;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.SatelliteLauncherBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.ArrayDeque;
import java.util.LinkedList;
import java.util.Queue;
import java.util.UUID;
import java.util.function.Supplier;

public abstract class Satellite extends SatelliteDevice implements DataComponentHolder {
    public static final int MAX_DATA_QUEUE_SIZE = 255;
    public final static int MIN_HEIGHT = 3000;
    public final static int MAX_HEIGHT = 6000;
    protected final static RandomSource random = RandomSource.create();

    protected final Queue<MessageData> dataQueue = new ArrayDeque<>(20);
    protected final Supplier<? extends SatelliteType<? extends Satellite>> type;
    protected final UUID uuid;
    protected BlockPos position;
    protected final ServerLevel level;
    protected boolean destructionPending = false;
    protected boolean destroyed = false;
    protected int destructionTime = 0;
    protected Object destructionSource = null;
    protected boolean running = true;
    protected final PatchedDataComponentMap components;
    protected final LinkedList<Long> tickTimes = new LinkedList<>();

    public Satellite(Supplier<? extends SatelliteType<? extends Satellite>> type, SatelliteNetwork network, UUID uuid, BlockPos position, ServerLevel level) {
        super(network, SatelliteDeviceType.SATELLITE);

        this.type = type;
        this.uuid = uuid;
        this.position = position;
        this.level = level;

        components = new PatchedDataComponentMap(DataComponentMap.EMPTY);
        SatelliteStateLoader.loadState(this);
    }

    public UUID getUUID() {
        return uuid;
    }

    public SatelliteType<? extends Satellite> getType() {
        return type.get();
    }

    @Override
    public @NonNull DataComponentMap getComponents() {
        return components;
    }

    public <T> void set(DataComponentType<T> component, T value) {
        components.set(component, value);
    }

    public <T> void remove(DataComponentType<T> component) {
        components.remove(component);
    }

    @Override
    public boolean shouldTick() {
        if (destroyed || !running) {
            return false;
        }

        if (destructionPending) {
            if (destructionTime <= 0) {
                destroyNow();
            }
            destructionTime--;
            return false;
        }

        return true;
    }

    @Override
    public void tick(ServerLevel level) {
        var startTime = System.nanoTime();
        update(level);
        tickTimes.add(System.nanoTime() - startTime);
        if (tickTimes.size() > 20) {
            tickTimes.removeFirst();
        }
    }

    public abstract void update(ServerLevel level);

    @Override
    public void onDataReceived(MessageData data) {
        if (destroyed || !running) {
            return;
        }

        if (getType().canReceive()) {
            if (dataQueue.size() < MAX_DATA_QUEUE_SIZE) {
                dataQueue.add(data);
            }
        }
    }

    @Override
    public int getRange() {
        var relAltitude = (position.getY() - MIN_HEIGHT) / (double) (MAX_HEIGHT - MIN_HEIGHT);
        var offRangeMax = ClassicPeripherals.CONFIG.satelliteHighRange - ClassicPeripherals.CONFIG.satelliteLowRange;
        return (int) (relAltitude * offRangeMax + ClassicPeripherals.CONFIG.satelliteLowRange);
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

    public void saveState() {
        SatelliteStateLoader.saveState(this);
    }

    public Object[] getStatus() {
        return new Object[]{running};
    }

    public double getTickTime() {
        if (tickTimes.isEmpty())
            return 0;

        return tickTimes.peekLast() / 1_000_000d;
    }

    public double getAverageTickTime() {
        if (tickTimes.isEmpty())
            return 0;

        var total = 0L;
        for (var tickTime : tickTimes) {
            total += tickTime;
        }
        return (total / (double) tickTimes.size()) / 1_000_000d;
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
            tryStrike(be.getBlockPos(), false);
        } else if (destructionSource == this) {
            var pos = getBlockPos();
            var top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
            tryStrike(top, true); // complaints speedrun any%
        }
    }

    private void tryStrike(BlockPos pos, boolean doAnyway) {
        var chance = Math.random() <= ClassicPeripherals.CONFIG.satelliteCalamityChance;
        if (chance || doAnyway) {
            Player player = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 128, false);
            if (player != null && level.canSeeSky(pos.above())) {
                explode(player.getX(), player.getEyeY() + 0.1, player.getZ());
            }
        }
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Satellite other && position.equals(other.position) && level.equals(other.level)
                && uuid.equals(other.uuid);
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

    public void restart() {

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

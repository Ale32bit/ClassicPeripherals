package me.alexdevs.classicPeripherals.peripherals.satellite.launcher;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.core.satellite.Satellite;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.SatelliteLauncherMenu;
import me.alexdevs.classicPeripherals.utils.Point2i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class SatelliteLauncherBlockEntity extends BlockEntity implements MenuProvider, Container {
    public final static int MIN_HEIGHT = 3000;
    public final static int MAX_HEIGHT = 6000;

    public final static int MAX_ROCKET_POWER = 3;

    private final SatelliteLauncherPeripheral peripheral = new SatelliteLauncherPeripheral(this);

    public int time = 0;

    private Satellite.RuntimeType runtimeType = Satellite.RuntimeType.relay;
    private int channel = 0;

    // gunpowder
    private ItemStack fuelStack = ItemStack.EMPTY;

    // firework rocket
    private ItemStack rocketStack = ItemStack.EMPTY;

    // satellite item
    private ItemStack satelliteStack = ItemStack.EMPTY;

    public SatelliteLauncherBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModRegistry.TileEntities.SATELLITE_LAUNCHER.get(), pos, blockState);
    }

    public SatelliteLauncherPeripheral peripheral() {
        return peripheral;
    }

    public static void satelliteAnimationTick(Level level, BlockPos pos, BlockState state, SatelliteLauncherBlockEntity be) {
        be.time++;
    }

    private float getFuelPercentage() {
        return (float) fuelStack.getCount() / (float) fuelStack.getMaxStackSize();
    }

    private float getRocketPowerPercentage() {
        var firework = rocketStack.getComponents().getOrDefault(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
        var flightDuration = (float) firework.flightDuration();

        return Math.clamp(flightDuration / MAX_ROCKET_POWER, 0f, 1f);
    }

    private int getMajorY() {
        var power = getRocketPowerPercentage();
        var range = MAX_HEIGHT - MIN_HEIGHT;
        return (int) (range * power + MIN_HEIGHT);
    }

    private int getMinorY() {
        var fuel = getFuelPercentage();
        var range = (MAX_HEIGHT - MIN_HEIGHT) / MAX_ROCKET_POWER;
        return (int) (range * fuel);
    }

    private int getTargetY() {
        var range = 100;
        var deviation = (int) (Math.random() * range) - (range / 2);
        return getMajorY() + getMinorY() + deviation;
    }

    public Optional<UUID> launch() {
        if (this.getLevel().isClientSide()) {
            return Optional.empty();
        }

        if (!isReady()) {
            return Optional.empty();
        }

        var x = this.getBlockPos().getX();
        var y = getTargetY();
        var z = this.getBlockPos().getZ();

        var uuid = UUID.randomUUID();

        var network = ClassicPeripherals.getSatelliteNetwork();
        var satellite = new Satellite(network, uuid, new BlockPos(x, y, z), (ServerLevel) this.getLevel(), runtimeType);
        satellite.setChannel(channel);
        network.addSatellite(satellite);

        return Optional.of(uuid);
    }

    public boolean isReady() {
        if (getLevel().isClientSide()) {
            return false;
        }

        if (satelliteStack.isEmpty()) {
            //return false;
        }

        if (getRocketPowerPercentage() == 0 || getFuelPercentage() == 0) {
            return false;
        }

        if (!this.getLevel().canSeeSky(this.getBlockPos().above())) {
            return false;
        }

        var network = ClassicPeripherals.getSatelliteNetwork();

        if (network.hasSatellite((ServerLevel) getLevel(), Point2i.of(this.getBlockPos()))) {
            return false;
        }

        var satsInRange = network.getSatellitesInRange((ServerLevel) getLevel(), Point2i.of(this.getBlockPos()), 8);

        return satsInRange.isEmpty();
    }

    public void setMode(Satellite.RuntimeType type) {
        runtimeType = type;
    }

    public Satellite.RuntimeType getMode() {
        return runtimeType;
    }

    public void setChannel(int channel) {
        this.channel = channel;
    }

    public int getChannel() {
        return channel;
    }

    public boolean destroy(UUID id) {
        var level = getLevel();
        var network = ClassicPeripherals.getSatelliteNetwork();
        Objects.requireNonNull(network);
        var satellite = network.getSatellite((ServerLevel) level, id);

        if (satellite.isEmpty()) {
            return false;
        }

        var satChunk = new ChunkPos(satellite.get().getBlockPos());
        var thisChunk = new ChunkPos(this.getBlockPos());

        if (satChunk.x != thisChunk.x || satChunk.z != thisChunk.z) {
            return false;
        }

        network.removeSatellite(satellite.get());
        level.playSound(null, satellite.get().getBlockPos(), ModRegistry.Sounds.SATELLITE_DESTROY.get(), SoundSource.BLOCKS, 10000.0F, 0.5F + level.random.nextFloat() * 0.2F);

        return true;

    }

    @Override
    public @NonNull Component getDisplayName() {
        return Component.translatable("block.classicperipherals.satellite_launcher");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        return new SatelliteLauncherMenu(i, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean isEmpty() {
        return fuelStack.isEmpty() || satelliteStack.isEmpty() || rocketStack.isEmpty();
    }

    @Override
    public @NonNull ItemStack getItem(int slot) {
        return switch (slot) {
            case 0 -> fuelStack;
            case 1 -> satelliteStack;
            case 2 -> rocketStack;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public @NonNull ItemStack removeItem(int slot, int amount) {
        var stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        var result = stack.split(amount);
        if (stack.isEmpty()) {
            setItem(slot, ItemStack.EMPTY);
        }
        setChanged();
        return result;
    }

    @Override
    public @NonNull ItemStack removeItemNoUpdate(int slot) {
        var stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, @NonNull ItemStack stack) {
        switch (slot) {
            case 0 -> fuelStack = stack;
            case 1 -> satelliteStack = stack;
            case 2 -> rocketStack = stack;
        }
    }

    @Override
    public boolean stillValid(@NonNull Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        fuelStack = ItemStack.EMPTY;
        satelliteStack = ItemStack.EMPTY;
        rocketStack = ItemStack.EMPTY;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        //updateState();
    }

    @Override
    protected void saveAdditional(@NonNull CompoundTag nbt, HolderLookup.@NonNull Provider registries) {
        super.saveAdditional(nbt, registries);
        if (!fuelStack.isEmpty()) {
            nbt.put("FuelItem", fuelStack.save(registries));
        }

        if (!satelliteStack.isEmpty()) {
            nbt.put("SatelliteItem", satelliteStack.save(registries));
        }

        if (!rocketStack.isEmpty()) {
            nbt.put("RocketItem", rocketStack.save(registries));
        }
    }

    @Override
    protected void loadAdditional(@NonNull CompoundTag nbt, HolderLookup.@NonNull Provider registries) {
        super.loadAdditional(nbt, registries);

        fuelStack = ItemStack.parse(registries, nbt.getCompound("FuelItem")).orElse(ItemStack.EMPTY);
        satelliteStack = ItemStack.parse(registries, nbt.getCompound("SatelliteItem")).orElse(ItemStack.EMPTY);
        rocketStack = ItemStack.parse(registries, nbt.getCompound("RocketItem")).orElse(ItemStack.EMPTY);
    }
}

package me.alexdevs.classicPeripherals.peripherals.satellite.launcher;

import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.ModRegistry;
import me.alexdevs.classicPeripherals.api.SatelliteType;
import me.alexdevs.classicPeripherals.core.Crypto;
import me.alexdevs.classicPeripherals.integrations.SableIntegration;
import me.alexdevs.classicPeripherals.peripherals.satellite.SatelliteItem;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.screen.SatelliteLauncherMenu;
import me.alexdevs.classicPeripherals.peripherals.satellite.network.Satellite;
import me.alexdevs.classicPeripherals.utils.Point2i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class SatelliteLauncherBlockEntity extends BlockEntity implements MenuProvider, Container {
    public enum ReadyResult {
        CLIENT_SIDE("client_side"),
        LAUNCHING("launching"),
        EMPTY("empty"),
        NO_FIRMWARE("no_firmware"),
        NO_FUEL("no_fuel"),
        OBSTRUCTED("obstructed"),
        OCCUPIED("occupied"),
        CROWDED("crowded"),
        READY("ready"),
        ;

        public final String code;

        ReadyResult(String code) {
            this.code = code;
        }
    }

    public final static int MAX_ROCKET_POWER = 3;

    private final SatelliteLauncherPeripheral peripheral = new SatelliteLauncherPeripheral(this);

    public int time = 0;

    private int channel = 0;

    // gunpowder
    private ItemStack fuelStack = ItemStack.EMPTY;

    // firework rocket
    private ItemStack rocketStack = ItemStack.EMPTY;

    // satellite item
    private ItemStack satelliteStack = ItemStack.EMPTY;

    private boolean launching = false;
    public int launchTime = 0;
    public ResourceLocation satelliteType = null;
    private Satellite launchingSat = null;

    public SatelliteLauncherBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModRegistry.TileEntities.SATELLITE_LAUNCHER.get(), pos, blockState);
    }

    public SatelliteLauncherPeripheral peripheral() {
        return peripheral;
    }

    public static void satelliteAnimationTick(Level level, BlockPos pos, BlockState state, SatelliteLauncherBlockEntity be) {
        be.time++;

        if (be.launching) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + getRocketY(be.launchTime / 20d) - 0.5, pos.getZ() + 0.5, 0, -1, 0);
            level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + getRocketY(be.launchTime / 20d) - 0.5, pos.getZ() + 0.5, 0, 0, 0);

            if (be.launchTime / 20d > 0.95) {
                level.addParticle(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + getRocketY(be.launchTime / 20d) - 0.5, pos.getZ() + 0.5, 0, 0, 0);
            }


            be.launchTime++;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SatelliteLauncherBlockEntity be) {
        if (be.getBlockState().getValue(SatelliteLauncherBlock.STATE) == SatelliteLauncherBlock.LauncherState.LAUNCHING && !be.launching) {
            be.updateState();
        }

        if (be.launching) {
            if (be.launchingSat == null) {
                be.launching = false;
                return;
            }

            if (be.launchTime > 20 * 10) {
                be.launchingSat.setRunning(true);
                be.launching = false;
                be.launchingSat = null;
                be.updateState();
            } else {
                be.markUpdated();
            }

            be.launchTime++;
        }
    }

    public static double getRocketY(double time) {
        var boom = 0.95d;

        if (time <= boom) {
            return Math.sin(0.9 * Math.PI * time) * 2;
        } else {
            return 64 * time - 64 * boom + 0.879;
        }

//        var y = Math.sin(0.9 * Math.PI * time) * 2;
//        if (time >= boom) {
//            return y + Math.pow(8, time) - 1;
//        }
//        return y;
        //return Math.pow(2, 1.1 * (time / 20f)) - 1;
    }


    public boolean isLaunching() {
        return launching && launchingSat != null;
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
        var range = Satellite.MAX_HEIGHT - Satellite.MIN_HEIGHT;
        return (int) (range * power + Satellite.MIN_HEIGHT);
    }

    private int getMinorY() {
        var fuel = getFuelPercentage();
        var range = (Satellite.MAX_HEIGHT - Satellite.MIN_HEIGHT) / MAX_ROCKET_POWER;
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

        if (isReady() != ReadyResult.READY) {
            return Optional.empty();
        }

        BlockPos pos = SableIntegration.getTranslatedPos(getLevel(), this.getBlockPos());

        var x = pos.getX();
        var y = getTargetY();
        var z = pos.getZ();

        if (!(satelliteStack.getItem() instanceof SatelliteItem satItem)) {
            return Optional.empty();
        }

        var network = ClassicPeripherals.getSatelliteNetwork();
        var uuid = UUID.randomUUID();
        var satellite = satItem.getType().build(network, uuid, new BlockPos(x, y, z), (ServerLevel) this.getLevel());
        satellite.setChannel(channel);
        satellite.setRunning(false);

        if (satellite.getType().supportsFirmware()) {
            if (satelliteStack.has(ModRegistry.DataComponents.FIRMWARE.get())) {
                var firmware = satelliteStack.get(ModRegistry.DataComponents.FIRMWARE.get());
                satellite.set(ModRegistry.DataComponents.FIRMWARE.get(), firmware);
            } else {
                return Optional.empty();
            }
        }

        fuelStack.setCount(0);
        rocketStack.shrink(1);
        satelliteStack.shrink(1);

        network.addSatellite(satellite);
        launchingSat = satellite;

        launching = true;
        launchTime = 0;
        markUpdated();

        level.playSound(null, pos.above(), ModRegistry.Sounds.SATELLITE_LAUNCH.get(), SoundSource.BLOCKS, 1, 1);

        return Optional.of(uuid);
    }

    public ReadyResult isReady() {
        if (getLevel().isClientSide()) {
            return ReadyResult.CLIENT_SIDE;
        }

        if (launching) {
            return ReadyResult.LAUNCHING;
        }

        var type = getSatelliteType();
        if (type.isEmpty()) {
            return ReadyResult.EMPTY;
        }

        if (type.get().supportsFirmware()) {
            if (!satelliteStack.has(ModRegistry.DataComponents.FIRMWARE.get())) {
                return ReadyResult.NO_FIRMWARE;
            }
        }

        if (getRocketPowerPercentage() == 0 || getFuelPercentage() == 0) {
            return ReadyResult.NO_FUEL;
        }

        BlockPos pos = SableIntegration.getTranslatedPos(getLevel(), this.getBlockPos());

        if (!this.getLevel().canSeeSky(pos.above())) {
            return ReadyResult.OBSTRUCTED;
        }

        var network = ClassicPeripherals.getSatelliteNetwork();

        if (network.hasSatellite((ServerLevel) getLevel(), Point2i.of(pos))) {
            return ReadyResult.OCCUPIED;
        }

        var satsInRange = network.getSatellitesInRange((ServerLevel) getLevel(), Point2i.of(pos), 8);

        if (!satsInRange.isEmpty()) {
            return ReadyResult.CROWDED;
        }

        return ReadyResult.READY;
    }

    public Optional<SatelliteType<? extends Satellite>> getSatelliteType() {
        if (satelliteStack.isEmpty()) {
            return Optional.empty();
        }

        if (!(satelliteStack.getItem() instanceof SatelliteItem sat)) {
            return Optional.empty();
        }

        return Optional.of(sat.getType());
    }

    public void setChannel(int channel) {
        this.channel = channel;
    }

    public int getChannel() {
        return channel;
    }

    public void flashFirmware(String firmware, @Nullable String label) {
        var type = getSatelliteType();
        if (type.isEmpty()) {
            return;
        }

        if (type.get().supportsFirmware()) {
            if (label != null) {
                satelliteStack.set(DataComponents.CUSTOM_NAME, Component.literal(label));
            }

            var data = Crypto.encodeBase64(firmware);
            satelliteStack.set(ModRegistry.DataComponents.FIRMWARE.get(), data);
        }
    }

    // OTA firmware flashing
    public boolean updateFirmware(UUID uuid, String firmware) {
        var bin = firmware.getBytes(StandardCharsets.ISO_8859_1);
        var satellite = getSatellite(uuid);
        if (satellite.isEmpty()) {
            return false;
        }

        if (!satellite.get().getType().supportsFirmware()) {
            return false;
        }

        satellite.get().set(ModRegistry.DataComponents.FIRMWARE.get(), Crypto.encodeBase64(bin));

        return true;
    }

    public void restart(UUID uuid) {
        var satellite = getSatellite(uuid);
        if (satellite.isEmpty()) {
            return;
        }

        satellite.get().restart();
    }

    public boolean destroy(UUID uuid) {
        var satellite = getSatellite(uuid);

        if (satellite.isEmpty()) {
            return false;
        }

        satellite.get().destroy(this, false);

        return true;
    }

    public Object[] getStatus(UUID uuid) {
        var satellite = getSatellite(uuid);

        if (satellite.isEmpty()) {
            return new Object[]{false};
        }

        return satellite.get().getStatus();
    }

    private Optional<Satellite> getSatellite(UUID uuid) {
        var level = getLevel();
        var network = ClassicPeripherals.getSatelliteNetwork();
        if (network == null) {
            return Optional.empty();
        }
        var satellite = network.getSatellite((ServerLevel) level, uuid);

        if (satellite.isEmpty()) {
            return Optional.empty();
        }

        var satChunk = new ChunkPos(satellite.get().getBlockPos());
        var thisChunk = new ChunkPos(SableIntegration.getTranslatedPos(level, this.getBlockPos()));

        if (satChunk.x != thisChunk.x || satChunk.z != thisChunk.z) {
            return Optional.empty();
        }

        return satellite;
    }

    private void markUpdated() {
        setChanged();
        getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
    }

    private void updateState() {
        var state = getBlockState();

        if (launching) {
            state = state.setValue(SatelliteLauncherBlock.STATE, SatelliteLauncherBlock.LauncherState.LAUNCHING);
        } else if (!satelliteStack.isEmpty()) {
            state = state.setValue(SatelliteLauncherBlock.STATE, SatelliteLauncherBlock.LauncherState.LOADED);
        } else {
            state = state.setValue(SatelliteLauncherBlock.STATE, SatelliteLauncherBlock.LauncherState.EMPTY);
        }

        getLevel().setBlockAndUpdate(getBlockPos(), state);
    }

    @Override
    public void setChanged() {
        if (getLevel() != null && !getLevel().isClientSide) {
            updateState();
        }

        super.setChanged();
    }

    private CompoundTag getUpdateData() {
        var nbt = new CompoundTag();
        nbt.putBoolean("Launching", launching);
        nbt.putInt("LaunchTime", launchTime);
        getSatelliteType().ifPresent(runtimeType -> nbt.putString("SatelliteType", runtimeType.getId().toString()));
        return nbt;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this, ((be, registry) -> getUpdateData()));
    }

    @Override
    public @NonNull CompoundTag getUpdateTag(HolderLookup.@NonNull Provider registries) {
        return getUpdateData();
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
        setChanged();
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
        if (nbt.contains("FuelItem")) {
            fuelStack = ItemStack.parse(registries, nbt.getCompound("FuelItem")).orElse(ItemStack.EMPTY);
        }

        if (nbt.contains("SatelliteItem")) {
            satelliteStack = ItemStack.parse(registries, nbt.getCompound("SatelliteItem")).orElse(ItemStack.EMPTY);
        }

        if (nbt.contains("RocketItem")) {
            rocketStack = ItemStack.parse(registries, nbt.getCompound("RocketItem")).orElse(ItemStack.EMPTY);
        }

        if (nbt.contains("Launching")) {
            launching = nbt.getBoolean("Launching");
            launchTime = nbt.getInt("LaunchTime");
        }

        if (nbt.contains("SatelliteType")) {
            var type = nbt.getString("SatelliteType");
            satelliteType = ResourceLocation.tryParse(type);
        }
    }
}

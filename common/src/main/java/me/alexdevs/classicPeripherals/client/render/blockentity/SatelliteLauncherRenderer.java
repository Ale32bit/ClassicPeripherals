package me.alexdevs.classicPeripherals.client.render.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.client.render.blockentity.model.SatelliteModel;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.SatelliteLauncherBlock;
import me.alexdevs.classicPeripherals.peripherals.satellite.launcher.SatelliteLauncherBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.NonNull;

public class SatelliteLauncherRenderer implements BlockEntityRenderer<SatelliteLauncherBlockEntity> {
    private static final RandomSource random = RandomSource.create();
    private static final ResourceLocation DEFAULT_TEXTURE = ResourceLocation.fromNamespaceAndPath(ClassicPeripherals.MOD_ID, "textures/entity/satellite.png");
    private final SatelliteModel model;

    public SatelliteLauncherRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new SatelliteModel(context.bakeLayer(SatelliteModel.LAYER_LOCATION));
    }

    @Override
    public void render(@NonNull SatelliteLauncherBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        var isLoaded = be.getBlockState().getValue(SatelliteLauncherBlock.STATE) == SatelliteLauncherBlock.LauncherState.LOADED;
        var isLaunching = be.getBlockState().getValue(SatelliteLauncherBlock.STATE) == SatelliteLauncherBlock.LauncherState.LAUNCHING;
        if ((isLoaded || isLaunching)) {
            poseStack.pushPose();

            float time = (be.time + partialTick); // 20 seconds = full rotation
            float launchTime = be.launchTime + partialTick;
            float s = launchTime / 20f;

            var y = 1.25 + (Mth.sin((time / (20 * 2)) * Mth.PI * 2) * 0.1);
            var x = 0d;
            var z = 0d;
            var scale = 0.5f;

            if (isLaunching) {
                scale += Math.max(s / 0.95f, 1);

                y += SatelliteLauncherBlockEntity.getRocketY(s);
                x += 0.4 + random.nextDouble() * 0.2;
                z += 0.4 + random.nextDouble() * 0.2;
            } else {
                x = z = 0.5;
            }

            var rot = time / (20f * 20f) * Mth.PI * 2;

            poseStack.translate(x, y, z);
            poseStack.scale(scale, scale, scale);

            poseStack.mulPose(Axis.YP.rotation(-rot));
            poseStack.mulPose(Axis.ZP.rotation(Mth.PI));

            var light = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
            var consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(getTexture(be.satelliteType)));
            this.model.renderToBuffer(poseStack, consumer, light, packedOverlay, 0xFFFFFFFF);

            poseStack.popPose();
        }
    }

    private static ResourceLocation getTexture(ResourceLocation type) {
        if (type == null) {
            return DEFAULT_TEXTURE;
        }
        return ResourceLocation.fromNamespaceAndPath(type.getNamespace(), "textures/satellite/" + type.getPath() + ".png");
    }
}

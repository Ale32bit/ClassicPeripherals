package me.alexdevs.classicPeripherals.client.render.blockentity.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.NonNull;

public class SatelliteModel extends Model {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ClassicPeripherals.MOD_ID, "satellite"), "main");
    private final ModelPart root;

    public SatelliteModel(ModelPart root) {
        super(RenderType::entitySolid);
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition main = partdefinition.addOrReplaceChild("main", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-3.0F, -2.0F, -4.0F, 6.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))

                        .texOffs(0, 11)
                        .addBox(-12.0F, -1.0F, -3.0F, 9.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))

                        .texOffs(0, 18)
                        .addBox(3.0F, -1.0F, -3.0F, 9.0F, 1.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public void renderToBuffer(@NonNull PoseStack poseStack, @NonNull VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.root.getChild("main").render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}

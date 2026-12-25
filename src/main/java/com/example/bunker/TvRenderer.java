package com.example.bunker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Draws the glowing picture on the front of a switched-on TV. */
public class TvRenderer implements BlockEntityRenderer<TvBlockEntity, TvRenderer.State> {
    public static class State extends BlockEntityRenderState {
        Identifier picture;
        float turn;
        float scale = 1.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TvBlockEntity tv, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(tv, state, breaking);
        WireView.register(tv);
        boolean on = tv.getBlockState().getBlock() instanceof TvBlock && tv.getBlockState().getValue(TvBlock.ON);
        state.picture = on ? TvScreens.texture(tv) : null;
        Direction facing = on ? tv.getBlockState().getValue(TvBlock.FACING) : Direction.NORTH;
        state.scale = tv.getBlockState().getBlock() instanceof TvBlock tvBlock ? tvBlock.scale : 1.0F;
        state.turn = 180.0F - facing.toYRot();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.picture == null) return;   // switched off: just the dark glass of the model
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        // Minecraft 26.3 PoseStack accepts a Matrix4fc, not a Quaternionf.
        poseStack.mulPose(new Matrix4f().rotationY((float) Math.toRadians(state.turn)));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.picture), (pose, buffer) -> {
            float k = state.scale;
            float left = 0.5F + (13 / 16F - 0.5F) * k, right = 0.5F + (5 / 16F - 0.5F) * k;
            float bottom = 2 / 16F * k, top = 10 / 16F * k, z = 0.5F + (1.95F / 16F - 0.5F) * k;
            vertex(buffer, pose, left, top, z, 0, 0);
            vertex(buffer, pose, left, bottom, z, 0, 1);
            vertex(buffer, pose, right, bottom, z, 1, 1);
            vertex(buffer, pose, right, top, z, 1, 0);
        });
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
    }
}

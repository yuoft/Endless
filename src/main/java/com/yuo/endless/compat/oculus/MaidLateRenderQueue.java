package com.yuo.endless.compat.oculus;

import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.GeckoEntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.yuo.endless.client.model.InfinityArmorModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class MaidLateRenderQueue {
    private static final List<StandardMaidEntry> STANDARD_QUEUE = new ArrayList<>();
    private static final List<GeoMaidEntry> GEO_QUEUE = new ArrayList<>();
    private static final List<WingEntry> WING_QUEUE = new ArrayList<>();
    private static boolean deferThisFrame;

    private MaidLateRenderQueue() {}

    public static void beginFrame(RenderFrameState.Snapshot snapshot) {
        STANDARD_QUEUE.clear();
        GEO_QUEUE.clear();
        WING_QUEUE.clear();
        deferThisFrame = snapshot.worldRenderActive() && snapshot.shaderPackActive();
    }

    public static boolean shouldDefer() {
        return deferThisFrame;
    }

    // --- 入队方法 ---
    public static void enqueueStandard(BedrockModel<Mob> model, PoseStack poseStack, EntityMaid entity, int packedLight) {
        if (!deferThisFrame || RenderFrameState.isShadowPass()) return;
        PoseStack.Pose pose = poseStack.last();
        STANDARD_QUEUE.add(new StandardMaidEntry(model, entity,
                new Matrix4f(pose.pose()), new Matrix3f(pose.normal()),
                new Matrix4f(RenderSystem.getModelViewMatrix()), new Matrix4f(RenderSystem.getProjectionMatrix()),
                packedLight));
    }

    public static <T extends Mob> void enqueueGeo(GeckoEntityMaidRenderer<T> renderer, AnimatedGeoModel model, T entity, float partialTick, PoseStack poseStack, int packedLight) {
        if (!deferThisFrame || RenderFrameState.isShadowPass()) return;
        PoseStack.Pose pose = poseStack.last();
        GEO_QUEUE.add(new GeoMaidEntry(renderer, model, entity, partialTick,
                new Matrix4f(pose.pose()), new Matrix3f(pose.normal()),
                new Matrix4f(RenderSystem.getModelViewMatrix()), new Matrix4f(RenderSystem.getProjectionMatrix()),
                packedLight));
    }

    public static void enqueueWing(InfinityArmorModel model, EntityMaid entity, PoseStack poseStack, int packedLight) {
        if (!deferThisFrame || RenderFrameState.isShadowPass()) return;
        PoseStack.Pose pose = poseStack.last();
        WING_QUEUE.add(new WingEntry(model, entity,
                new Matrix4f(pose.pose()), new Matrix3f(pose.normal()),
                new Matrix4f(RenderSystem.getModelViewMatrix()), new Matrix4f(RenderSystem.getProjectionMatrix()),
                packedLight));
    }

    // --- 渲染方法 ---
    public static void renderAfterLevel() {
        if (!deferThisFrame || (STANDARD_QUEUE.isEmpty() && GEO_QUEUE.isEmpty() && WING_QUEUE.isEmpty())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { endFrame(); return; }

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Matrix4f previousProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();

        try {
            LatePassState.prepare();

            // 1. 渲染标准女仆
            for (StandardMaidEntry entry : STANDARD_QUEUE) {
                if (entry.entity.isRemoved()) continue;
                setupMatrix(modelViewStack, entry.modelView, entry.projection);
                entry.model.renderToBuffer(createPoseStack(entry.pose, entry.normal),
                        InfinityArmorModel.material(InfinityArmorModel.MASK_INV).buffer(buffers, ignored -> LateRenderTypes.COSMIC_ENTITY),
                        entry.packedLight, OverlayTexture.NO_OVERLAY, 0.84f, 1.0f, 0.95f, 0.2f);
                buffers.endBatch(LateRenderTypes.COSMIC_ENTITY);
            }

            // 2. 渲染 GeckoLib 女仆
            for (GeoMaidEntry entry : GEO_QUEUE) {
                if (entry.entity.isRemoved()) continue;
                setupMatrix(modelViewStack, entry.modelView, entry.projection);
                
                PoseStack localStack = createPoseStack(entry.pose, entry.normal);
                entry.renderer.render(entry.model, entry.entity, entry.partialTick,
                        LateRenderTypes.COSMIC_ENTITY, localStack, buffers,
                        InfinityArmorModel.material(InfinityArmorModel.MASK).buffer(buffers, ignored -> LateRenderTypes.COSMIC_ENTITY),
                        entry.packedLight, OverlayTexture.NO_OVERLAY, 0.42f, 0.5f, 0.48f, 0.05f);
                
                buffers.endBatch(LateRenderTypes.COSMIC_ENTITY);
            }

            // 3. 渲染翅膀星空层
            for (WingEntry entry : WING_QUEUE) {
                if (entry.entity.isRemoved()) continue;
                setupMatrix(modelViewStack, entry.modelView, entry.projection);
                
                PoseStack localStack = createPoseStack(entry.pose, entry.normal);
                VertexConsumer cosmicBuffer = InfinityArmorModel.material(InfinityArmorModel.WING).buffer(buffers, ignored -> LateRenderTypes.COSMIC_ENTITY);
                entry.model.renderToBufferWing(localStack, cosmicBuffer, entry.packedLight, OverlayTexture.NO_OVERLAY, 0.84f, 1.0f, 0.95f, 0.5f);
                buffers.endBatch(LateRenderTypes.COSMIC_ENTITY);
            }

        } finally {
            RenderSystem.setProjectionMatrix(previousProjection, VertexSorting.DISTANCE_TO_ORIGIN);
            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();
            LatePassState.finish();
            endFrame();
        }
    }

    private static void setupMatrix(PoseStack modelViewStack, Matrix4f modelView, Matrix4f projection) {
        modelViewStack.last().pose().set(modelView);
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(projection), VertexSorting.DISTANCE_TO_ORIGIN);
    }

    private static PoseStack createPoseStack(Matrix4f pose, Matrix3f normal) {
        PoseStack stack = new PoseStack();
        stack.last().pose().set(pose);
        stack.last().normal().set(normal);
        return stack;
    }

    public static void endFrame() {
        STANDARD_QUEUE.clear();
        GEO_QUEUE.clear();
        WING_QUEUE.clear();
        deferThisFrame = false;
    }

    private record StandardMaidEntry(BedrockModel<Mob> model, EntityMaid entity, Matrix4f pose, Matrix3f normal, Matrix4f modelView, Matrix4f projection, int packedLight) {}
    private record GeoMaidEntry(GeckoEntityMaidRenderer renderer, AnimatedGeoModel model, Mob entity, float partialTick, Matrix4f pose, Matrix3f normal, Matrix4f modelView, Matrix4f projection, int packedLight) {}
    private record WingEntry(InfinityArmorModel model, EntityMaid entity, Matrix4f pose, Matrix3f normal, Matrix4f modelView, Matrix4f projection, int packedLight) {}
}
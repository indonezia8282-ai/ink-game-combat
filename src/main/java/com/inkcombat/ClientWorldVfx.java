package com.inkcombat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.*;

@Mod.EventBusSubscriber(modid = InkCombatMod.MODID, value = Dist.CLIENT)
public class ClientWorldVfx {

    private static class VfxInstance {
        double x, y, z;
        float yaw;
        int type;
        int age = 0;
        int maxAge;

        VfxInstance(double x, double y, double z, float yaw, int type, int maxAge) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.type = type;
            this.maxAge = maxAge;
        }
    }

    private static class ClientEntityState {
        CombatState state;
        int ticks;
        ClientEntityState(CombatState s, int t) { this.state = s; this.ticks = t; }
    }

    private static final List<VfxInstance> ACTIVE_VFX = new ArrayList<>();
    private static final Map<Integer, ClientEntityState> ENTITY_STATES = new HashMap<>();

    public static void spawnVfx(double x, double y, double z, float yaw, int type) {
        ACTIVE_VFX.add(new VfxInstance(x, y, z, yaw, type, type == 1 ? 10 : 7));
    }

    public static void setEntityState(int entityId, CombatState state, int ticks) {
        if (state == CombatState.IDLE) {
            ENTITY_STATES.remove(entityId);
        } else {
            ENTITY_STATES.put(entityId, new ClientEntityState(state, ticks));
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ACTIVE_VFX.removeIf(vfx -> {
            vfx.age++;
            return vfx.age >= vfx.maxAge;
        });
        ENTITY_STATES.entrySet().removeIf(entry -> {
            entry.getValue().ticks--;
            return entry.getValue().ticks <= 0;
        });
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<LivingEntity, ?> event) {
        LivingEntity entity = event.getEntity();
        ClientEntityState ces = ENTITY_STATES.get(entity.getId());
        CombatState state = ces != null ? ces.state : CombatState.IDLE;

        if (state == CombatState.KNOCKDOWN) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(0.0, 0.22, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(-88.0f));
            pose.mulPose(Axis.ZP.rotationDegrees(15.0f));
            if (event.getRenderer().getModel() instanceof HumanoidModel<?> model) {
                model.rightLeg.xRot = -0.55f;
                model.leftLeg.xRot = -0.35f;
                model.rightArm.zRot = 0.65f;
                model.leftArm.zRot = -0.65f;
            }
        } else if (state == CombatState.GETUP) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            float p = ces.ticks / 12.0f;
            pose.translate(0.0, 0.22 * p, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(-88.0f * p));
        } else if (event.getRenderer().getModel() instanceof HumanoidModel<?> model && CombatEvents.isKnife(entity.getMainHandItem())) {
            model.body.yRot = 0.35f;
            model.rightArm.xRot = -0.95f;
            model.rightArm.yRot = -0.25f;
            model.leftArm.xRot = -0.55f;
            model.leftArm.yRot = 0.35f;
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<LivingEntity, ?> event) {
        ClientEntityState ces = ENTITY_STATES.get(event.getEntity().getId());
        if (ces != null && (ces.state == CombatState.KNOCKDOWN || ces.state == CombatState.GETUP)) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE_VFX.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();

        for (VfxInstance vfx : ACTIVE_VFX) {
            float progress = (float) vfx.age / (float) vfx.maxAge;
            float alpha = (1.0f - progress) * 0.8f;

            poseStack.pushPose();
            poseStack.translate(vfx.x - cam.x, vfx.y - cam.y, vfx.z - cam.z);

            if (vfx.type == 1) {
                float innerR = 0.35f + progress * 1.45f;
                float outerR = innerR + 0.22f * (1.0f - progress * 0.5f);
                Matrix4f mat = poseStack.last().pose();

                buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
                int segments = 32;
                for (int i = 0; i <= segments; i++) {
                    double angle = (2.0 * Math.PI * i) / segments;
                    float cos = (float) Math.cos(angle);
                    float sin = (float) Math.sin(angle);
                    buffer.vertex(mat, cos * innerR, 0.06f, sin * innerR).color(1.0f, 1.0f, 1.0f, alpha).endVertex();
                    buffer.vertex(mat, cos * outerR, 0.06f, sin * outerR).color(1.0f, 1.0f, 1.0f, 0.0f).endVertex();
                }
                tesselator.end();
            } else if (vfx.type == 2) {
                poseStack.translate(0.0, 1.25, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(-vfx.yaw));
                poseStack.mulPose(Axis.ZP.rotationDegrees(14.0f));
                Matrix4f mat = poseStack.last().pose();

                buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
                int arcSegs = 20;
                float startDeg = -75.0f;
                float endDeg = 75.0f;
                for (int i = 0; i <= arcSegs; i++) {
                    float t = (float) i / arcSegs;
                    double rad = Math.toRadians(startDeg + (endDeg - startDeg) * t);
                    float width = (float) Math.sin(t * Math.PI) * 0.42f;
                    float rInner = 0.95f;
                    float rOuter = rInner + width;

                    float xIn = (float) (-Math.sin(rad) * rInner);
                    float zIn = (float) (Math.cos(rad) * rInner);
                    float xOut = (float) (-Math.sin(rad) * rOuter);
                    float zOut = (float) (Math.cos(rad) * rOuter);

                    buffer.vertex(mat, xIn, 0.0f, zIn).color(1.0f, 1.0f, 1.0f, alpha * 0.25f).endVertex();
                    buffer.vertex(mat, xOut, 0.0f, zOut).color(1.0f, 1.0f, 1.0f, alpha).endVertex();
                }
                tesselator.end();
            }

            poseStack.popPose();
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}

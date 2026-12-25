package com.timestop.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.timestop.client.renderer.CrystalRedBuffer;
import com.timestop.config.TimeStopConfig;
import com.timestop.core.ClientTimeStopManager;
import com.timestop.core.TimeMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void timestop$beginHead(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light,
                                   org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        pose.pushPose();
        com.timestop.client.RewindMobAnimation.transform(entity, pose, partialTick);
        if (com.timestop.client.DeadEyeClient.clientAiming)
            com.timestop.client.DeadEyeHeadGeometry.begin(entity, model, pose);
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("RETURN"))
    private void timestop$endHead(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light,
                                 org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (!timestop$crystalBufferStack.isEmpty()) {
            timestop$crystalBufferStack.remove(timestop$crystalBufferStack.size() - 1);
        }
        com.timestop.client.DeadEyeHeadGeometry.end();
        pose.popPose();
    }

    @Shadow
    protected M model;

    @Unique
    private final List<CrystalRedBuffer> timestop$crystalBufferStack = new ArrayList<>();

    @Unique
    private static boolean timestop$isPreservedLayer(RenderLayer<?, ?> layer) {
        return layer instanceof ItemInHandLayer
                || layer instanceof EyesLayer
                || layer instanceof CustomHeadLayer
                || layer instanceof ElytraLayer
                || layer instanceof HumanoidArmorLayer;
    }

    private static final ResourceLocation CRYSTAL_RED_TEXTURE = ResourceLocation.fromNamespaceAndPath("timestop", "textures/entity/superhot_crystal_red.png");

    private static boolean isHostileEntity(LivingEntity entity) {
        if (entity instanceof Enemy) {
            return true;
        }
        if (entity instanceof NeutralMob neutral && neutral.isAngry()) {
            return true;
        }
        return false;
    }

    private static boolean matchesTargetFilter(LivingEntity entity, String filter) {
        if ("ALL".equalsIgnoreCase(filter)) {
            return true;
        }
        if ("PASSIVE".equalsIgnoreCase(filter)) {
            return !isHostileEntity(entity);
        }
        // Default: HOSTILE
        return isHostileEntity(entity);
    }

    private boolean shouldEntityBeCrystalRed(LivingEntity entity) {
        if (entity == Minecraft.getInstance().player) {
            return false;
        }

        if (!TimeStopConfig.CLIENT.enableShaders.get()) {
            return false;
        }

        String filter = TimeStopConfig.CLIENT.superhotMobTarget.get();
        if (!matchesTargetFilter(entity, filter)) {
            return false;
        }

        if (com.timestop.core.ClientBubbleManager.hasActiveBubbles()) {
            com.timestop.core.ClientBubbleManager.ClientBubble b = com.timestop.core.ClientBubbleManager.getDominantBubble(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ());
            if (b != null && b.mode == TimeMode.SUPERHOT) {
                return !b.canEntityAct(entity);
            }
            return false;
        }

        if (ClientTimeStopManager.isGlobalTimeStopActive() && ClientTimeStopManager.getCurrentMode() == TimeMode.SUPERHOT) {
            return !ClientTimeStopManager.isEntityExempt(entity);
        }

        return false;
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void onGetRenderType(T entity, boolean bodyVisible, boolean translucent, boolean outline, CallbackInfoReturnable<RenderType> cir) {
        if (shouldEntityBeCrystalRed(entity)) {
            // 100% solid opaque render type with zero cull
            cir.setReturnValue(RenderType.entityCutoutNoCull(CRYSTAL_RED_TEXTURE));
        }
    }

    @ModifyVariable(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private int boostEnemyLightInSuperhot(int packedLight, LivingEntity entity) {
        if (shouldEntityBeCrystalRed(entity)) {
            // Full bright light level (15728880 = LightTexture.pack(15, 15)) so crystal red enemies glow
            return 15728880;
        }
        return packedLight;
    }

    // Wrap MultiBufferSource instead of @Redirecting RenderLayer.render so other mods (e.g. Justify API)
    // that redirect or wrap RenderLayer.render remain compatible.
    @ModifyVariable(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private MultiBufferSource timestop$wrapCrystalBuffer(MultiBufferSource buffer, LivingEntity entity) {
        if (shouldEntityBeCrystalRed(entity)) {
            CrystalRedBuffer wrapped = new CrystalRedBuffer(buffer, CRYSTAL_RED_TEXTURE);
            timestop$crystalBufferStack.add(wrapped);
            return wrapped;
        }
        timestop$crystalBufferStack.add(null);
        return buffer;
    }

    @ModifyVariable(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("STORE"),
            ordinal = 0
    )
    private RenderLayer<T, M> timestop$selectLayerBuffer(RenderLayer<T, M> layer) {
        if (!timestop$crystalBufferStack.isEmpty()) {
            CrystalRedBuffer active = timestop$crystalBufferStack.get(timestop$crystalBufferStack.size() - 1);
            if (active != null) {
                active.wrap = !timestop$isPreservedLayer(layer);
            }
        }
        return layer;
    }

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V")
    )
    private void timestop$resetCrystalBuffer(CallbackInfo ci) {
        if (!timestop$crystalBufferStack.isEmpty()) {
            CrystalRedBuffer active = timestop$crystalBufferStack.get(timestop$crystalBufferStack.size() - 1);
            if (active != null) {
                active.wrap = false;
            }
        }
    }
}

package com.timestop.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Per-draw {@link MultiBufferSource} wrapper used during SUPERHOT rendering so body feature layers
 * can be redirected to the crystal-red texture without using a mutually exclusive Mixin {@code @Redirect}
 * on {@code RenderLayer.render}.
 */
public final class CrystalRedBuffer implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final RenderType crystalRenderType;
    public boolean wrap;

    public CrystalRedBuffer(MultiBufferSource delegate, ResourceLocation crystalTexture) {
        this.delegate = delegate;
        this.crystalRenderType = RenderType.entityCutoutNoCull(crystalTexture);
    }

    @Override
    public VertexConsumer getBuffer(RenderType renderType) {
        return delegate.getBuffer(wrap ? crystalRenderType : renderType);
    }
}

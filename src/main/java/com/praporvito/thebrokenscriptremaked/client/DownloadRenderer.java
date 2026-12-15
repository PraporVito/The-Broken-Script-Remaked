package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.DownloadEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DownloadRenderer extends GeoEntityRenderer<DownloadEntity> {
    public DownloadRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new DownloadModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(DownloadEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        // Отключаем отсечение задних граней (NoCull), так как модель плоская 2D
        return RenderType.entityCutoutNoCull(texture);
    }
}

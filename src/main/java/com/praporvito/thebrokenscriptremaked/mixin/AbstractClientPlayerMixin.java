package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {

    // Сюда потом вставишь настоящий UUID Михаила (с лицензии или с пиратки)
    private static final UUID MIKHAIL_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final String MIKHAIL_NAME = "MNUUA_KOPOCT";

    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void forceCustomSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;

        // Проверяем UUID и никнейм (чтобы работало и на пиратке, и на лицензии)
        boolean isMikhail = player.getUUID().equals(MIKHAIL_UUID)
                || player.getGameProfile().getName().equalsIgnoreCase(MIKHAIL_NAME);

        if (isMikhail) {
            cir.setReturnValue(new PlayerSkin(
                    // Путь к уникальному скину Михаила
                    ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "textures/entity/mikhail_skin.png"),
                    null,
                    null,
                    null,
                    PlayerSkin.Model.WIDE,
                    false
            ));
        } else {
            // Для всех остальных оставляем твой старый скин
            cir.setReturnValue(new PlayerSkin(
                    ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "textures/entity/steve_skin.png"),
                    null,
                    null,
                    null,
                    PlayerSkin.Model.WIDE,
                    false
            ));
        }
    }
}
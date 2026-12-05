package com.praporvito.thebrokenscriptremaked.mixin;

import com.praporvito.thebrokenscriptremaked.world.MoonPhaseManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelTimeAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

@Mixin(LevelTimeAccess.class)
public interface LevelTimeAccessMixin {

    @Inject(method = "getMoonPhase", at = @At("HEAD"), cancellable = true)
    default void tbs$overrideMoonPhase(CallbackInfoReturnable<Integer> cir) {
        if (!((Object) this instanceof Level level)) return;
        long currentDay = level.getDayTime() / 24000L;
        if (MoonPhaseManager.isCorrupted(currentDay)) {
            cir.setReturnValue(MoonPhaseManager.getCustomMoonPhase(currentDay));
        }
    }

    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    default void tbs$forceEternalNight(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Level level)) return;
        long currentDay = level.getDayTime() / 24000L;
        if (!MoonPhaseManager.isEternalNight(currentDay)) return;
        long phase = Math.floorMod(level.getDayTime(), MoonPhaseManager.TBS_NIGHT_LENGTH);
        long nightTicks = MoonPhaseManager.TBS_NIGHT_START + phase;
        cir.setReturnValue(level.dimensionType().timeOfDay(nightTicks));
    }
}

// =====================================================================
// СЕРВЕРНАЯ ЧАСТЬ: Включает doDaylightCycle false и ставит полночь
// =====================================================================
@Mixin(ServerLevel.class)
abstract class ServerLevelMoonFreezeMixin {
    @Unique
    private static final int TBS_LAST_PHASE = 7; // 8-я фаза по счету (индексы от 0 до 7)

    @Inject(method = "tick", at = @At("HEAD"))
    private void tbs$freezeServerTime(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;

        if (level.getMoonPhase() == TBS_LAST_PHASE) {
            // Принудительно ставим doDaylightCycle false
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());

            // Ставим время на 18000 (полночь, луна в зените)
            long day = level.getDayTime() / 24000L;
            long target = day * 24000L + 18000L;
            if (level.getDayTime() != target) {
                level.setDayTime(target);
            }
        } else {
            // Если фаза сменилась, включаем время обратно
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, level.getServer());
        }
    }
}

// =====================================================================
// КЛИЕНТСКАЯ ЧАСТЬ: Останавливает небо, чтобы не было дерганья 20 тиков
// =====================================================================
@Mixin(ClientLevel.class)
abstract class ClientLevelMoonFreezeMixin {
    @Unique
    private static final int TBS_LAST_PHASE = 7;

    @Inject(method = "tickTime", at = @At("HEAD"), cancellable = true)
    private void tbs$freezeClientSky(CallbackInfo ci) {
        ClientLevel level = (ClientLevel) (Object) this;

        // Если фаза последняя — просто отменяем тик времени на клиенте.
        // Небо и луна замрут, так как клиент перестанет обновлять dayTime.
        if (level.getMoonPhase() == TBS_LAST_PHASE) {
            ci.cancel();
        }
    }
}
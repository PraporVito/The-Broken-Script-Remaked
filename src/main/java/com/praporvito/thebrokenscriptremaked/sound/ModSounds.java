package com.praporvito.thebrokenscriptremaked.sound;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModSounds {
   public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, "thebrokenscriptremaked");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOBICK_SPAWN = register("bobick_spawn");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOBICK_CHASE_LOOP = register("bobick_chase_loop");
   public static final DeferredHolder<SoundEvent, SoundEvent> INTEGRITY_CRUNCH = register("integrity_crunch");
   public static final DeferredHolder<SoundEvent, SoundEvent> INTEGRITY_CHASE = register("integritychase");
   public static final DeferredHolder<SoundEvent, SoundEvent> INTEGRITY_SPEECH = register("integrity_speech");
   public static final DeferredHolder<SoundEvent, SoundEvent> TSE_SPAWN = register("tse_spawn");
   public static final DeferredHolder<SoundEvent, SoundEvent> THE_END_IS_NEAR = register("the_end_is_near");
   public static final DeferredHolder<SoundEvent, SoundEvent> TSE_CHASE = register("tse_chase");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_INTRO = register("boss_intro");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P1 = register("boss_p1");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P1_BRIDGE = register("boss_p1_bridge");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P2 = register("boss_p2");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P2_BRIDGE = register("boss_p2_bridge");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P3_1 = register("boss_p3_1");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P3_1_BRIDGE = register("boss_p3_1_bridge");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P3_2 = register("boss_p3_2");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_P3_2_LOOP = register("boss_p3_2_loop");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_END = register("boss_end");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_INTRO = register("weak_intro");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_P1 = register("weak_phase1");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_P1_TRANS = register("weak_phase1_transition");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_P2 = register("weak_phase2");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_P2_TRANS = register("weak_phase2_transition");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_P3 = register("weak_phase3");
   public static final DeferredHolder<SoundEvent, SoundEvent> WEAK_END = register("weak_end");
   public static final DeferredHolder<SoundEvent, SoundEvent> MENU_MUSIC = register("menu_music");
   public static final DeferredHolder<SoundEvent, SoundEvent> CREDITS_MUSIC = register("credits_music");
   public static final DeferredHolder<SoundEvent, SoundEvent> DISTURB_CHASE = register("disturb_chase");

   private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
      return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", name)));
   }
}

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
   public static final DeferredHolder<SoundEvent, SoundEvent> DISTURB_CHASE = register("disturb_chase");

   // Integrity boss fight — each phase plays its own track, in order:
   // 00 intro -> 01 transition -> 02 phase 1 -> 03 transition -> 04 phase 2 ->
   // 05 transition -> 06 phase 3 -> 07 transition -> 08 phase 4 -> 09 outro.
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_INTRO = register("boss_intro");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_TRANSITION_1 = register("boss_transition_1");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_PHASE_1 = register("boss_phase_1");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_TRANSITION_2 = register("boss_transition_2");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_PHASE_2 = register("boss_phase_2");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_TRANSITION_3 = register("boss_transition_3");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_PHASE_3 = register("boss_phase_3");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_TRANSITION_4 = register("boss_transition_4");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_PHASE_4 = register("boss_phase_4");
   public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_OUTRO = register("boss_outro");

   public static final DeferredHolder<SoundEvent, SoundEvent> MENU_MUSIC = register("menu_music");
   public static final DeferredHolder<SoundEvent, SoundEvent> CREDITS_MUSIC = register("credits_music");

   private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
      return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", name)));
   }
}

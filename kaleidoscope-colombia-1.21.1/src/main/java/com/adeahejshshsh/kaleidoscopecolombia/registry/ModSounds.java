package com.adeahejshshsh.kaleidoscopecolombia.registry;

import com.adeahejshshsh.kaleidoscopecolombia.KaleidoscopeColombia;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sound events registered by the mod. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, KaleidoscopeColombia.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> EXPRIMIR_LIMON = SOUND_EVENTS.register(
            "exprimir_limon",
            () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(KaleidoscopeColombia.MODID, "exprimir_limon")));

    private ModSounds() {
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}

package dev.montymod.addon.audio;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class MontySounds {
    public static final SoundEvent RETARD_CALLOUT = SoundEvent.createVariableRangeEvent(
        Identifier.fromNamespaceAndPath("monty-mod", "retard_callout")
    );

    private MontySounds() {
    }
}

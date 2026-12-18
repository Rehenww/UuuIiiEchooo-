package io.github.rehenww.echoui.mixin;

import io.github.rehenww.echoui.sound.EchoSounds;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Menangkap suara UI vanilla yang tidak lewat widget (klik di daftar dunia, toast notifikasi, dll)
 * hanya untuk ui.button.click dan ui.toast.in. Semua suara vanilla lain tidak disentuh.
 */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V",
            at = @At("HEAD"), cancellable = true)
    private void echoui$replaceUiSounds(SoundInstance sound, CallbackInfo ci) {
        if (EchoSounds.interceptVanillaSound(sound.getId())) {
            ci.cancel();
        }
    }
}

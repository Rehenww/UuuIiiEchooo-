package io.github.rehenww.echoui.mixin;

import io.github.rehenww.echoui.sound.EchoSounds;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Deteksi tombol Minecraft otomatis: semua widget (tombol, checkbox, tombol siklus, slider)
 * memanggil playDownSound saat ditekan. Jika EchoUI aktif untuk menu tersebut, bunyi klik vanilla
 * dibatalkan dan diganti suara EchoUI, sehingga tidak ada suara klik yang bertumpuk.
 */
@Mixin(ClickableWidget.class)
public abstract class ClickableWidgetMixin {
    @Inject(method = "playDownSound(Lnet/minecraft/client/sound/SoundManager;)V",
            at = @At("HEAD"), cancellable = true)
    private void echoui$replaceClick(SoundManager soundManager, CallbackInfo ci) {
        if (EchoSounds.interceptWidgetClick((ClickableWidget) (Object) this)) {
            ci.cancel();
        }
    }
}

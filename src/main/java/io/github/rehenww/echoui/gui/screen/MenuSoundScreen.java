package io.github.rehenww.echoui.gui.screen;

import io.github.rehenww.echoui.config.EchoConfig;
import io.github.rehenww.echoui.gui.EchoScreen;
import io.github.rehenww.echoui.gui.widget.EchoCycleRow;
import io.github.rehenww.echoui.gui.widget.EchoLabel;
import io.github.rehenww.echoui.gui.widget.EchoScrollList;
import io.github.rehenww.echoui.gui.widget.EchoSliderRow;
import io.github.rehenww.echoui.gui.widget.EchoToggleRow;
import io.github.rehenww.echoui.sound.MenuCategory;
import io.github.rehenww.echoui.sound.SoundProfile;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Per-Menu Sound: aktif/nonaktif, profil, dan volume untuk tiap jenis menu. */
public class MenuSoundScreen extends EchoScreen {
    private static final List<String> PROFILE_CHOICES = List.of(
            EchoConfig.GLOBAL,
            SoundProfile.MODERN.name(),
            SoundProfile.SOFT.name(),
            SoundProfile.FUTURISTIC.name(),
            SoundProfile.VANILLA.name());

    public MenuSoundScreen(Screen parent) {
        super(Text.translatable("echoui.title.menus"), parent);
    }

    @Override
    protected void buildRows(EchoScrollList list) {
        for (MenuCategory category : MenuCategory.values()) {
            list.addRow(new EchoLabel.Section(t(category.langKey())));
            list.addRow(new EchoToggleRow(t("echoui.menu.enabled"),
                    () -> cfg().menu(category).enabled,
                    v -> {
                        cfg().menu(category).enabled = v;
                        cfg().markDirty();
                    }));
            list.addRow(new EchoCycleRow<>(t("echoui.menu.profile"), PROFILE_CHOICES,
                    () -> cfg().menu(category).profile,
                    p -> {
                        cfg().menu(category).profile = p;
                        cfg().markDirty();
                    },
                    p -> EchoConfig.GLOBAL.equals(p)
                            ? t("echoui.profile.global")
                            : t(SoundProfile.byName(p, SoundProfile.MODERN).langKey())));
            list.addRow(new EchoSliderRow(t("echoui.menu.volume"), 0, 100,
                    () -> cfg().menu(category).volume,
                    v -> {
                        cfg().menu(category).volume = v;
                        cfg().markDirty();
                    }));
        }
    }
}

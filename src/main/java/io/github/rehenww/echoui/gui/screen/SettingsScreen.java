package io.github.rehenww.echoui.gui.screen;

import io.github.rehenww.echoui.config.EchoConfig;
import io.github.rehenww.echoui.gui.EchoScreen;
import io.github.rehenww.echoui.gui.widget.EchoButton;
import io.github.rehenww.echoui.gui.widget.EchoCycleRow;
import io.github.rehenww.echoui.gui.widget.EchoLabel;
import io.github.rehenww.echoui.gui.widget.EchoScrollList;
import io.github.rehenww.echoui.gui.widget.EchoSliderRow;
import io.github.rehenww.echoui.gui.widget.EchoToggleRow;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.MenuCategory;
import io.github.rehenww.echoui.sound.SoundProfile;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Modern Settings Screen: master ON/OFF, volume 0-100%, profil suara, toggle per-suara, reset. */
public class SettingsScreen extends EchoScreen {
    private long resetArmedUntil;

    public SettingsScreen(Screen parent) {
        super(Text.translatable("echoui.title.settings"), parent);
    }

    @Override
    protected void buildRows(EchoScrollList list) {
        list.addRow(new EchoLabel.Section(t("echoui.section.general")));
        list.addRow(new EchoToggleRow(t("echoui.setting.master"),
                () -> cfg().masterEnabled,
                v -> {
                    cfg().masterEnabled = v;
                    cfg().markDirty();
                    if (!v) {
                        EchoSounds.silenceAll();
                    }
                }));
        list.addRow(new EchoSliderRow(t("echoui.setting.volume"), 0, 100,
                () -> cfg().volume,
                v -> {
                    cfg().volume = v;
                    cfg().markDirty();
                }));
        list.addRow(new EchoCycleRow<>(t("echoui.setting.profile"), List.of(SoundProfile.values()),
                () -> cfg().globalProfile(),
                p -> cfg().setGlobalProfile(p),
                p -> t(p.langKey())));
        list.addRow(new EchoToggleRow(t("echoui.setting.animations"),
                () -> cfg().smoothAnimations,
                v -> {
                    cfg().smoothAnimations = v;
                    cfg().markDirty();
                }));
        list.addRow(new EchoToggleRow(t("echoui.setting.chat_notify"),
                () -> cfg().chatNotifications,
                v -> {
                    cfg().chatNotifications = v;
                    cfg().markDirty();
                }));

        list.addRow(new EchoLabel.Section(t("echoui.section.sounds")));
        for (SoundType type : SoundType.DISPLAY_ORDER) {
            list.addRow(new EchoToggleRow(t(type.langKey()),
                    () -> cfg().isEnabled(type),
                    v -> cfg().setEnabled(type, v)));
        }

        list.addRow(new EchoLabel.Section(t("echoui.section.tools")));
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.preview"),
                b -> navigate(() -> new PreviewScreen(this))).playIcon());
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.menus"),
                b -> navigate(() -> new MenuSoundScreen(this))));
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.reset"), b -> {
            long now = System.currentTimeMillis();
            if (now < resetArmedUntil) {
                resetArmedUntil = 0L;
                EchoConfig.reset();
                EchoSounds.play(SoundType.NOTIFICATION, MenuCategory.ECHOUI);
            } else {
                resetArmedUntil = now + 3000L;
            }
        }).style(EchoButton.Style.DANGER)
                .label(() -> t(System.currentTimeMillis() < resetArmedUntil
                        ? "echoui.button.reset_confirm" : "echoui.button.reset")));
    }
}

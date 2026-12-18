package io.github.rehenww.echoui.gui.screen;

import io.github.rehenww.echoui.gui.EchoScreen;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.gui.widget.EchoButton;
import io.github.rehenww.echoui.gui.widget.EchoCycleRow;
import io.github.rehenww.echoui.gui.widget.EchoLabel;
import io.github.rehenww.echoui.gui.widget.EchoScrollList;
import io.github.rehenww.echoui.gui.widget.EchoSliderRow;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.SoundProfile;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.List;

/** Sound Preview: dengarkan setiap suara pada profil mana pun, atau putar semuanya berurutan. */
public class PreviewScreen extends EchoScreen {
    private static final int DEMO_GAP_TICKS = 8;

    private SoundProfile previewProfile = cfg().globalProfile();
    private final ArrayDeque<SoundType> demoQueue = new ArrayDeque<>();
    private int demoCountdown;

    public PreviewScreen(Screen parent) {
        super(Text.translatable("echoui.title.preview"), parent);
    }

    private void play(SoundType type) {
        EchoSounds.preview(type, previewProfile, 1.0f);
    }

    @Override
    protected void buildRows(EchoScrollList list) {
        list.addRow(new EchoLabel.Info(t("echoui.preview.status"),
                () -> t(cfg().masterEnabled ? "echoui.on" : "echoui.preview.master_off"),
                () -> cfg().masterEnabled ? EchoTheme.OK : EchoTheme.BAD));
        list.addRow(new EchoSliderRow(t("echoui.setting.volume"), 0, 100,
                () -> cfg().volume,
                v -> {
                    cfg().volume = v;
                    cfg().markDirty();
                }));
        list.addRow(new EchoCycleRow<>(t("echoui.preview.profile"), List.of(SoundProfile.values()),
                () -> previewProfile,
                p -> previewProfile = p,
                p -> t(p.langKey())));

        list.addRow(new EchoLabel.Section(t("echoui.section.play")));
        for (SoundType type : SoundType.DISPLAY_ORDER) {
            list.addRow(new EchoButton(0, 0, 100, 20, t(type.langKey()), b -> play(type)).playIcon().silent());
        }
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.play_all"), b -> {
            demoQueue.clear();
            for (SoundType type : SoundType.DISPLAY_ORDER) {
                demoQueue.add(type);
            }
            demoCountdown = 0;
        }).style(EchoButton.Style.PRIMARY).playIcon().silent());
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.use_profile"), b -> cfg().setGlobalProfile(previewProfile))
                .label(() -> t(cfg().globalProfile() == previewProfile
                        ? "echoui.button.use_profile_done" : "echoui.button.use_profile")));
    }

    @Override
    public void tick() {
        super.tick();
        if (!demoQueue.isEmpty()) {
            if (demoCountdown > 0) {
                demoCountdown--;
            } else {
                play(demoQueue.poll());
                demoCountdown = DEMO_GAP_TICKS;
            }
        }
    }
}

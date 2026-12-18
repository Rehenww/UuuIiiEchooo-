package io.github.rehenww.echoui.gui.screen;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoScreen;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.gui.widget.EchoButton;
import io.github.rehenww.echoui.gui.widget.EchoCycleRow;
import io.github.rehenww.echoui.gui.widget.EchoLabel;
import io.github.rehenww.echoui.gui.widget.EchoScrollList;
import io.github.rehenww.echoui.gui.widget.EchoSliderRow;
import io.github.rehenww.echoui.gui.widget.EchoToggleRow;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.MenuCategory;
import io.github.rehenww.echoui.sound.SoundProfile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** EchoUI Dashboard: ringkasan status, kontrol cepat, dan pintu ke layar lain. */
public class DashboardScreen extends EchoScreen {
    private static final String VERSION = FabricLoader.getInstance().getModContainer("echoui")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("1.0.0");

    public DashboardScreen(Screen parent) {
        super(Text.translatable("echoui.title.dashboard"), parent);
    }

    @Override
    protected int headerHeight() {
        return 40;
    }

    @Override
    protected void buildRows(EchoScrollList list) {
        list.addRow(new EchoLabel.Section(t("echoui.section.status")));
        list.addRow(new EchoLabel.Info(t("echoui.dash.master"),
                () -> t(cfg().masterEnabled ? "echoui.on" : "echoui.off"),
                () -> cfg().masterEnabled ? EchoTheme.OK : EchoTheme.BAD));
        list.addRow(new EchoLabel.Info(t("echoui.dash.profile"),
                () -> t(cfg().globalProfile().langKey()), () -> EchoTheme.ACCENT_LIGHT));
        list.addRow(new EchoLabel.Info(t("echoui.dash.volume"),
                () -> Text.literal(cfg().volume + "%"), () -> EchoTheme.TEXT));
        list.addRow(new EchoLabel.Info(t("echoui.dash.menus"),
                () -> Text.literal(cfg().enabledMenuCount() + "/" + MenuCategory.values().length), () -> EchoTheme.TEXT));
        list.addRow(new EchoLabel.Info(t("echoui.dash.played"),
                () -> Text.literal(Long.toString(EchoSounds.playedCount)), () -> EchoTheme.TEXT));
        list.addRow(new EchoLabel.Info(t("echoui.dash.prevented"),
                () -> Text.literal(Long.toString(EchoSounds.droppedCount)), () -> EchoTheme.WARN));
        list.addRow(new EchoLabel.Info(t("echoui.dash.last"),
                () -> Text.literal(EchoSounds.lastSound), () -> EchoTheme.MUTED));

        list.addRow(new EchoLabel.Section(t("echoui.section.quick")));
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

        list.addRow(new EchoLabel.Section(t("echoui.section.navigate")));
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.settings"),
                b -> navigate(() -> new SettingsScreen(this))).style(EchoButton.Style.PRIMARY));
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.preview"),
                b -> navigate(() -> new PreviewScreen(this))).playIcon());
        list.addRow(new EchoButton(0, 0, 100, 20, t("echoui.button.menus"),
                b -> navigate(() -> new MenuSoundScreen(this))));
    }

    /** Header dengan logo "gelombang echo" beranimasi. */
    @Override
    protected void renderHeader(DrawContext ctx, int mouseX, int mouseY) {
        int hh = headerHeight();
        int cx = panelX + 26;
        int cy = panelY + hh / 2;
        float time = (System.nanoTime() / 1.0e9f) * (cfg().smoothAnimations ? 1f : 0f);

        for (int i = 0; i < 3; i++) {
            float phase = (time * 0.7f + i / 3f) % 1f;
            float radius = 4f + phase * 14f;
            float fade = (1f - phase) * (1f - phase);
            EchoDraw.ring(ctx, cx, cy, radius, radius - 1.6f, EchoTheme.withAlpha(EchoTheme.ACCENT_LIGHT, fade * 0.9f));
        }
        EchoDraw.disc(ctx, cx, cy, 3.5f, 0xFFF3EBFF);

        EchoDraw.text(ctx, textRenderer, Text.literal("EchoUI"), panelX + 52, panelY + 9, EchoTheme.TEXT, true);
        EchoDraw.text(ctx, textRenderer, Text.literal("v" + VERSION), panelX + 52 + textRenderer.getWidth("EchoUI") + 5,
                panelY + 9, EchoTheme.ACCENT_LIGHT, false);
        EchoDraw.text(ctx, textRenderer, Text.translatable("echoui.dash.subtitle"), panelX + 52, panelY + 22,
                EchoTheme.MUTED, false);
    }
}

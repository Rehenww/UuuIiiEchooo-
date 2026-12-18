package io.github.rehenww.echoui.gui;

import io.github.rehenww.echoui.config.EchoConfig;
import io.github.rehenww.echoui.gui.widget.EchoButton;
import io.github.rehenww.echoui.gui.widget.EchoScrollList;
import io.github.rehenww.echoui.gui.widget.EchoWidget;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Dasar layar EchoUI: panel dark purple, header, daftar scroll, footer, serta animasi
 * Fade In / Fade Out dan transisi menu yang halus (slide + fade).
 * Latar belakang tidak memakai blur sehingga ringan di FPS.
 */
public abstract class EchoScreen extends Screen {
    private static final float OPEN_MS = 220f;
    private static final float CLOSE_MS = 160f;
    protected static final int FOOTER_H = 30;

    protected final Screen parent;
    protected EchoScrollList list;
    protected final List<EchoWidget> footerWidgets = new ArrayList<>();

    protected int panelX;
    protected int panelY;
    protected int panelW;
    protected int panelH;

    private boolean initialized;
    private long openNanos = System.nanoTime();
    private boolean closing;
    private long closeNanos;
    private Runnable afterClose;
    private float savedScroll;

    protected EchoScreen(Text title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    // ------------------------------------------------------- hook subclass

    /** Isi daftar scroll. */
    protected abstract void buildRows(EchoScrollList list);

    protected int headerHeight() {
        return 28;
    }

    protected int maxPanelWidth() {
        return 330;
    }

    protected int maxPanelHeight() {
        return 250;
    }

    /** Tombol footer; default: satu tombol kembali di kanan. */
    protected void buildFooter() {
        addFooter(new EchoButton(panelX + panelW - 10 - 96, footerY(), 96, 20,
                Text.translatable(parent == null ? "echoui.button.close" : "echoui.button.back"),
                b -> close()).style(EchoButton.Style.PRIMARY));
    }

    /** Gambar tambahan di header (mis. logo). */
    protected void renderHeader(DrawContext ctx, int mouseX, int mouseY) {
        EchoDraw.textCentered(ctx, textRenderer, title, panelX + panelW / 2, panelY + (headerHeight() - 8) / 2 + 1,
                EchoTheme.TEXT, true);
    }

    protected static EchoConfig cfg() {
        return EchoConfig.get();
    }

    protected static Text t(String key, Object... args) {
        return Text.translatable(key, args);
    }

    // ----------------------------------------------------------------- init

    @Override
    protected void init() {
        if (!initialized) {
            initialized = true;
            openNanos = System.nanoTime();
        } else if (list != null) {
            savedScroll = list.getScroll();
        }
        footerWidgets.clear();
        panelW = Math.max(150, Math.min(width - 12, maxPanelWidth()));
        panelH = Math.max(110, Math.min(height - 10, maxPanelHeight()));
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        int hh = headerHeight();
        list = new EchoScrollList(panelX + 6, panelY + hh + 2, panelW - 12, panelH - hh - FOOTER_H - 2);
        buildRows(list);
        list.setScroll(savedScroll);
        addSelectableChild(list);
        buildFooter();
    }

    protected int footerY() {
        return panelY + panelH - FOOTER_H + 5;
    }

    protected void addFooter(EchoWidget widget) {
        footerWidgets.add(widget);
        addSelectableChild(widget);
    }

    // ------------------------------------------------------------ animation

    private float visibility() {
        if (!cfg().smoothAnimations) {
            return closing ? 0f : 1f;
        }
        long now = System.nanoTime();
        if (closing) {
            return 1f - EchoTheme.ease((now - closeNanos) / (CLOSE_MS * 1.0e6f));
        }
        return EchoTheme.ease((now - openNanos) / (OPEN_MS * 1.0e6f));
    }

    /** Fade out lalu jalankan aksi (mis. pindah layar). */
    public void closeWith(Runnable action) {
        if (closing) {
            return;
        }
        if (!cfg().smoothAnimations) {
            action.run();
            return;
        }
        closing = true;
        closeNanos = System.nanoTime();
        afterClose = action;
    }

    /** Transisi halus ke layar lain: layar ini memudar, layar baru muncul dengan fade in. */
    public void navigate(Supplier<Screen> next) {
        closeWith(() -> client.setScreen(next.get()));
    }

    @Override
    public void close() {
        closeWith(() -> client.setScreen(parent));
    }

    @Override
    public void tick() {
        if (closing && afterClose != null && System.nanoTime() - closeNanos >= (long) (CLOSE_MS * 1.0e6f)) {
            Runnable action = afterClose;
            afterClose = null;
            action.run();
        }
    }

    @Override
    public boolean shouldPause() {
        return parent != null && parent.shouldPause();
    }

    @Override
    public void removed() {
        EchoTheme.alpha = 1f;
    }

    // --------------------------------------------------------------- render

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float vis = visibility();
        EchoTheme.alpha = vis;

        if (client != null && client.world == null) {
            super.renderBackground(ctx, mouseX, mouseY, delta); // panorama menu utama
        }
        EchoDraw.gradientV(ctx, 0, 0, width, height, EchoTheme.BG_TOP, EchoTheme.BG_BOTTOM);

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(0f, (1f - vis) * 10f, 0f);
        drawPanel(ctx);
        renderHeader(ctx, mouseX, mouseY);
        list.render(ctx, mouseX, mouseY, delta);
        for (EchoWidget w : footerWidgets) {
            w.render(ctx, mouseX, mouseY, delta);
        }
        drawAutoSaveInfo(ctx);
        m.pop();

        EchoTheme.alpha = 1f;
    }

    private void drawPanel(DrawContext ctx) {
        int hh = headerHeight();
        EchoDraw.rounded(ctx, panelX - 2, panelY - 2, panelW + 4, panelH + 4, 7, 0x34000000);
        EchoDraw.frame(ctx, panelX, panelY, panelW, panelH, 6, EchoTheme.PANEL_BORDER, EchoTheme.PANEL);
        EchoDraw.gradientV(ctx, panelX + 2, panelY + 2, panelW - 4, hh - 2, EchoTheme.HEADER_TOP, EchoTheme.HEADER_BOTTOM);
        EchoDraw.rect(ctx, panelX + 8, panelY + hh, panelW - 16, 1, EchoTheme.withAlpha(EchoTheme.ACCENT, 0.55f));
        EchoDraw.rect(ctx, panelX + 8, panelY + panelH - FOOTER_H, panelW - 16, 1, EchoTheme.withAlpha(EchoTheme.PANEL_BORDER, 0.9f));
    }

    private void drawAutoSaveInfo(DrawContext ctx) {
        if (panelW < 270) {
            return;
        }
        EchoConfig c = cfg();
        boolean saved = c.recentlySaved() || c.hasPendingChanges();
        Text text = t(saved ? "echoui.autosave.saved" : "echoui.autosave.on");
        int color = saved ? EchoTheme.OK : EchoTheme.MUTED;
        int y = panelY + panelH - FOOTER_H + 11;
        EchoDraw.disc(ctx, panelX + 13, y + 4, 2.5f, color);
        EchoDraw.text(ctx, textRenderer, text, panelX + 20, y, color, false);
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        EchoWidget.keyboardNav = false;
        return closing || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        EchoWidget.keyboardNav = false;
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (closing) {
            return true;
        }
        EchoWidget.keyboardNav = true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}

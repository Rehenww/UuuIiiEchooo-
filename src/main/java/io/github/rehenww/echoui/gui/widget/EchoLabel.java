package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Widget non-interaktif: judul seksi dan baris informasi. */
public final class EchoLabel {
    private EchoLabel() {
    }

    /** Judul seksi dengan garis tipis. */
    public static class Section extends EchoWidget {
        public Section(Text title) {
            super(0, 0, 100, 16, title);
            this.active = false;
        }

        @Override
        protected boolean hoverSound() {
            return false;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return false;
        }

        @Override
        protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
            int x = getX();
            int y = getY();
            int cy = y + getHeight() / 2 + 1;
            EchoDraw.rect(ctx, x + 2, cy - 4, 2, 8, EchoTheme.ACCENT);
            Text title = getMessage();
            EchoDraw.text(ctx, font(), title, x + 8, cy - 4, EchoTheme.ACCENT_LIGHT, false);
            int lineX = x + 12 + font().getWidth(title);
            EchoDraw.rect(ctx, lineX, cy, Math.max(0, x + getWidth() - lineX - 2), 1, EchoTheme.withAlpha(EchoTheme.PANEL_BORDER, 0.9f));
        }
    }

    /** Baris informasi: label kiri, nilai dinamis kanan. */
    public static class Info extends EchoWidget {
        private final Supplier<Text> value;
        private final IntSupplier color;

        public Info(Text label, Supplier<Text> value, IntSupplier color) {
            super(0, 0, 100, 18, label);
            this.value = value;
            this.color = color;
            this.active = false;
        }

        @Override
        protected boolean hoverSound() {
            return false;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            return false;
        }

        @Override
        protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            EchoDraw.rounded(ctx, x, y, w, h, 3, EchoTheme.withAlpha(EchoTheme.ROW, 0.85f));
            Text v = value.get();
            int vw = font().getWidth(v);
            EchoDraw.textRight(ctx, font(), v, x + w - 8, y + (h - 8) / 2, color.getAsInt(), true);
            EchoDraw.text(ctx, font(), EchoDraw.fit(font(), getMessage(), w - vw - 24), x + 8, y + (h - 8) / 2,
                    EchoTheme.MUTED, false);
        }
    }
}

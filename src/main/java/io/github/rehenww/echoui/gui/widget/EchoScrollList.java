package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Daftar baris yang bisa di-scroll dengan animasi halus, scrollbar yang bisa di-drag,
 * dan pemotongan (scissor) agar baris tidak keluar area. Hanya baris yang terlihat yang digambar.
 */
public class EchoScrollList extends EchoWidget {
    private static final int PAD = 4;
    private static final int GAP = 3;
    private static final int BAR_W = 4;

    private final List<EchoWidget> rows = new ArrayList<>();
    private float scroll;
    private float target;
    private int contentHeight;
    private EchoWidget captured;
    private boolean draggingBar;

    public EchoScrollList(int x, int y, int width, int height) {
        super(x, y, width, height, Text.empty());
    }

    public void addRow(EchoWidget row) {
        rows.add(row);
    }

    public float getScroll() {
        return target;
    }

    public void setScroll(float value) {
        target = clampScroll(value);
        scroll = target;
    }

    @Override
    protected boolean hoverSound() {
        return false;
    }

    @Override
    protected boolean showFocusRing() {
        return false;
    }

    private float maxScroll() {
        return Math.max(0, contentHeight - getHeight());
    }

    private float clampScroll(float v) {
        return Math.max(0f, Math.min(maxScroll(), v));
    }

    private boolean hasBar() {
        return contentHeight > getHeight();
    }

    private void layout() {
        int total = PAD;
        for (EchoWidget r : rows) {
            total += r.getHeight() + GAP;
        }
        contentHeight = total - GAP + PAD;
        int rowW = getWidth() - PAD * 2 - (hasBar() ? BAR_W + 3 : 0);
        int cy = getY() + PAD - Math.round(scroll);
        int top = getY();
        int bottom = getY() + getHeight();
        for (EchoWidget r : rows) {
            r.setX(getX() + PAD);
            r.setY(cy);
            r.setWidth(rowW);
            r.visible = cy + r.getHeight() > top && cy < bottom;
            cy += r.getHeight() + GAP;
        }
        target = clampScroll(target);
    }

    private int barX() {
        return getX() + getWidth() - BAR_W - 2;
    }

    private int thumbHeight() {
        return Math.max(16, Math.round(getHeight() * (getHeight() / (float) contentHeight)));
    }

    private void dragBarTo(double mouseY) {
        int th = thumbHeight();
        float range = Math.max(1, getHeight() - th);
        float ratio = EchoTheme.clamp01((float) ((mouseY - getY() - th / 2.0) / range));
        setScroll(ratio * maxScroll());
    }

    // ---------------------------------------------------------------- render

    @Override
    protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
        layout();
        if (cfg().smoothAnimations) {
            scroll += (target - scroll) * (1f - (float) Math.exp(-dt * 18f));
            if (Math.abs(target - scroll) < 0.3f) {
                scroll = target;
            }
        } else {
            scroll = target;
        }
        layout();

        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean inView = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int mx = inView ? mouseX : -9999;
        int my = inView ? mouseY : -9999;

        ctx.enableScissor(x, y, x + w, y + h);
        for (EchoWidget r : rows) {
            if (r.visible) {
                r.render(ctx, mx, my, 0f);
            }
        }
        ctx.disableScissor();

        if (scroll > 1f) {
            EchoDraw.gradientV(ctx, x, y, w, 8, 0xF2150F26, 0x00150F26);
        }
        if (scroll < maxScroll() - 1f) {
            EchoDraw.gradientV(ctx, x, y + h - 8, w, 8, 0x00150F26, 0xF2150F26);
        }
        if (hasBar()) {
            int th = thumbHeight();
            float ratio = maxScroll() <= 0 ? 0f : scroll / maxScroll();
            int ty = y + Math.round((h - th) * ratio);
            boolean overBar = inView && mouseX >= barX() - 3;
            float lit = (draggingBar || overBar) ? 1f : 0.55f;
            EchoDraw.rounded(ctx, barX(), y + 2, BAR_W, h - 4, 2, EchoTheme.withAlpha(EchoTheme.TRACK, 0.6f));
            EchoDraw.rounded(ctx, barX(), ty, BAR_W, th, 2, EchoTheme.lerp(EchoTheme.TRACK, EchoTheme.ACCENT_LIGHT, lit));
        }
    }

    // ----------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        if (hasBar() && button == 0 && mouseX >= barX() - 3) {
            draggingBar = true;
            dragBarTo(mouseY);
            return true;
        }
        layout();
        for (EchoWidget r : rows) {
            if (r.visible && r.mouseClicked(mouseX, mouseY, button)) {
                captured = r;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingBar) {
            dragBarTo(mouseY);
            return true;
        }
        if (captured != null) {
            return captured.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean handled = false;
        if (draggingBar) {
            draggingBar = false;
            handled = true;
        }
        if (captured != null) {
            handled |= captured.mouseReleased(mouseX, mouseY, button);
            captured = null;
        }
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!active || !visible || !isMouseOver(mouseX, mouseY) || !hasBar()) {
            return false;
        }
        target = clampScroll(target - (float) verticalAmount * 24f);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!hasBar() || !isFocused()) {
            return false;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_DOWN -> target = clampScroll(target + 24f);
            case GLFW.GLFW_KEY_UP -> target = clampScroll(target - 24f);
            case GLFW.GLFW_KEY_PAGE_DOWN -> target = clampScroll(target + getHeight() * 0.8f);
            case GLFW.GLFW_KEY_PAGE_UP -> target = clampScroll(target - getHeight() * 0.8f);
            case GLFW.GLFW_KEY_HOME -> target = 0f;
            case GLFW.GLFW_KEY_END -> target = maxScroll();
            default -> {
                return false;
            }
        }
        return true;
    }
}

package dev.nyx.gui.component;

import dev.nyx.gui.Theme;
import dev.nyx.module.Module;
import dev.nyx.util.KeyHandler;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public class KeybindComponent extends Component {
    private final Module module;
    private boolean listening;

    public KeybindComponent(Module module) { this.module = module; }

    @Override public int height() { return 13; }

    @Override
    protected void draw(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(x, y, x + w, y + height(), Theme.setting());
        String v = listening ? "press a key" : KeyHandler.name(module.getKey());
        if (Theme.glass()) {
            int maxVal = (w - PAD * 2 - 2) / 2;
            int vw = dev.nyx.gui.GuiText.fittedWidth(v, maxVal);
            dev.nyx.gui.RenderUtil.roundRect(ctx, x + w - PAD - vw - 4, y + 1.5f, vw + 8, height() - 3, 3f,
                    listening ? dev.nyx.util.ColorUtil.withAlpha(Theme.accent(y), 70) : 0x24FFFFFF);
        }
        labelAndValue(ctx, "Bind", v, textY(), Theme.TEXT_DIM, listening ? Theme.accent(y) : Theme.TEXT);
    }

    public boolean isListening() { return listening; }
    public void startListening() { listening = true; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hovered(mx, my) && button == 0) { listening = !listening; return true; }
        if (listening) listening = false;
        return false;
    }

    @Override
    public boolean keyPressed(int key) {
        if (!listening) return false;
        module.setKey(key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE ? -1 : key);
        listening = false;
        return true;
    }
}

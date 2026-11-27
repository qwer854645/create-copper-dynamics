package dev.ccd.client;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;
import com.simibubi.create.content.trains.station.NoShadowFontWrapper;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import dev.ccd.content.FluidGaugeBehaviour;
import dev.ccd.mixin.FactoryPanelScreenAccessor;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Exact mB input inside the native panel layout; all settings share the native close/save action. */
public final class FluidGaugeScreen extends FactoryPanelScreen {
    private final FluidGaugeBehaviour panel;
    private final int initialTarget;
    private final int bodyHeight;
    private EditBox target;

    public FluidGaugeScreen(FluidGaugeBehaviour panel) {
        super(panel);
        this.panel = panel;
        initialTarget = panel.count;
        bodyHeight = (panel.panelBE().restocker ? AllGuiTextures.FACTORY_GAUGE_RESTOCK : AllGuiTextures.FACTORY_GAUGE_RECIPE).getHeight();
    }

    @Override protected void init() {
        // Preserve unfinished input when the native screen rebuilds its widgets or the window resizes.
        String pending = target == null ? Integer.toString(initialTarget) : target.getValue();
        super.init();
        target = new EditBox(new NoShadowFontWrapper(font), guiLeft + 138, guiTop + bodyHeight - 18,
            46, 10, Component.translatable("create.factory_panel.target_amount"));
        target.setBordered(false);
        target.setTextColor(0x3D3C48);
        target.setTextColorUneditable(0x3D3C48);
        target.setMaxLength(6);
        target.setFilter(value -> value.isEmpty() || value.matches("[0-9]{1,6}") && Integer.parseInt(value) <= 100_000);
        target.setValue(pending);
        target.setTooltip(Tooltip.create(Component.translatable("ccd.gauge.target_amount.tooltip")));
        addRenderableWidget(target);
    }

    @Override protected void renderWindow(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWindow(graphics, mouseX, mouseY, partialTicks);
        int x = guiLeft + 134;
        int y = guiTop + bodyHeight - 21;
        // Compact inset in the existing wood panel, beside the recipe grid and below the fluid slot.
        graphics.fill(x, y, x + 54, y + 15, 0xFF593D2B);
        graphics.fill(x + 1, y + 1, x + 53, y + 14, 0xFFB28E6D);
        graphics.fill(x + 2, y + 2, x + 52, y + 13, 0xFFD1B495);
        graphics.drawString(font, Component.translatable("ccd.gauge.exact_mb"), x + 2, y - 9, 0x3D3C48, false);
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (target != null && target.isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            setFocused(null);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override public void removed() {
        // A reset must remain a reset; never send the old field value after the native reset packet.
        if (!((FactoryPanelScreenAccessor) this).ccd$isResetting() && target != null && !target.getValue().isEmpty()) {
            int value = Integer.parseInt(target.getValue());
            if (value != initialTarget)
                CatnipServices.NETWORK.sendToServer(new ValueSettingsPacket(panel.getPos(), 0, value,
                    null, null, Direction.UP, false, panel.netId()));
        }
        super.removed();
    }
}

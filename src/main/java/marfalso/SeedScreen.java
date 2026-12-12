package marfalso;

import java.util.OptionalLong;
import java.util.function.LongConsumer;
import marfalso.core.SeedText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pide la semilla del servidor. */
final class SeedScreen extends Screen {
    private final Screen parent;
    private final LongConsumer onAccept;
    private EditBox box;

    SeedScreen(Screen parent, LongConsumer onAccept) {
        super(Component.literal("Semilla del servidor"));
        this.parent = parent;
        this.onAccept = onAccept;
    }

    @Override
    protected void init() {
        box = new EditBox(font, width / 2 - 100, height / 2 - 20, 200, 20, title);
        box.setMaxLength(128);
        box.setResponder(text -> {
            box.setTextColor(0xE0E0E0);
            box.setSuggestion(null);
        });
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("Aceptar"), b -> accept())
            .bounds(width / 2 - 100, height / 2 + 10, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> onClose())
            .bounds(width / 2 + 2, height / 2 + 10, 98, 20).build());
        setInitialFocus(box);
    }

    private void accept() {
        OptionalLong seed = SeedText.parse(box.getValue());
        if (seed.isEmpty()) {
            box.setTextColor(0xFF5555);
            box.setSuggestion("escribe la semilla");
            return;
        }
        onAccept.accept(seed.getAsLong());
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}

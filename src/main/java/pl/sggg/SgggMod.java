package pl.sggg;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class SgggMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                // po lewej stronie, na wysokości pierwszego przycisku (Graj)
                ButtonWidget button = ButtonWidget.builder(
                                Text.literal("SGGG"),
                                b -> client.setScreen(new SgggScreen(screen)))
                        .dimensions(6, scaledHeight / 4 + 48, 60, 20)
                        .tooltip(Tooltip.of(Text.literal("Sprawdź Gdzie Gra Gracz")))
                        .build();
                Screens.getButtons(screen).add(button);
            }
        });
    }
}

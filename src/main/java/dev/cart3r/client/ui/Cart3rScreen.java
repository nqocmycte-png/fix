package dev.cart3r.client.ui;

import dev.cart3r.client.Cart3rClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Path;

public final class Cart3rScreen extends Screen {
    private TextFieldWidget pathField;
    private String notice = "Load a Sponge .schem file from your schematics folder.";

    public Cart3rScreen() { super(Text.literal("CART3R CLIENT")); }

    @Override
    protected void init() {
        int cx = width / 2;
        pathField = new TextFieldWidget(textRenderer, cx - 145, height / 2 - 45, 290, 20,
                Text.literal("Schematic path"));
        pathField.setMaxLength(512);
        pathField.setText("schematics/build.schem");
        addDrawableChild(pathField);

        addDrawableChild(ButtonWidget.builder(Text.literal("LOAD SCHEMATIC"), b -> {
            try {
                Path path = Path.of(pathField.getText());
                BlockPos origin = client.player == null ? BlockPos.ORIGIN : client.player.getBlockPos();
                Cart3rClient.BUILDER.load(path, origin);
                notice = Cart3rClient.BUILDER.status();
            } catch (Exception e) {
                notice = "Load failed: " + e.getMessage();
            }
        }).dimensions(cx - 145, height / 2 - 15, 140, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("START / RESUME"), b -> {
            Cart3rClient.BUILDER.start(); notice = Cart3rClient.BUILDER.status();
        }).dimensions(cx + 5, height / 2 - 15, 140, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("PAUSE"), b -> {
            Cart3rClient.BUILDER.pause(); notice = Cart3rClient.BUILDER.status();
        }).dimensions(cx - 145, height / 2 + 12, 140, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("CLOSE"), b -> close())
                .dimensions(cx + 5, height / 2 + 12, 140, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        context.fill(width / 2 - 170, height / 2 - 105, width / 2 + 170, height / 2 + 85, 0xEE090909);
        context.drawBorder(width / 2 - 170, height / 2 - 105, 340, 190, 0xFFB51F36);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "CART3R CLIENT // SCHEMATIC BUILDER",
                width / 2, height / 2 - 88, 0xFFFF4058);
        context.drawTextWithShadow(textRenderer, notice, width / 2 - 155, height / 2 + 45, 0xFFE6DADD);
        context.drawTextWithShadow(textRenderer,
                "Progress: " + Cart3rClient.BUILDER.placed() + " / " + Cart3rClient.BUILDER.total(),
                width / 2 - 155, height / 2 + 61, 0xFFAAAAAA);
    }

    @Override
    public boolean shouldPause() { return false; }
}

package com.crowsofwar.avatar.client.uitools;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class ComponentLongText extends UiComponent {
    private String text;
    private int maxWidth;
    private int color = 0xFFFFFF;
    private boolean shadow = true;

    public ComponentLongText(String text, int maxWidth) {
        this.text = formatLegacyTags(text);
        this.maxWidth = Math.max(20, maxWidth);
    }

    /**
     * Converts any legacy GoreCore formatting tags ([yellow], [aqua], [gold], [bold], etc.)
     * into standard Minecraft section-sign formatting codes and strips empty tag pairs.
     */
    public static String formatLegacyTags(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String s = raw
                .replace("[yellow][/yellow]", "")
                .replace("[aqua][/aqua]", "")
                .replace("[gold][/gold]", "")
                .replace("[bold][/bold]", "")
                .replace("[italic][/italic]", "")
                .replace("[red][/red]", "")
                .replace("[error][/error]", "")
                .replace("[value][/value]", "")
                .replace("[error_value][/error_value]", "")
                .replace("[yellow]", "\u00A7e").replace("[/yellow]", "\u00A7r")
                .replace("[aqua]", "\u00A7b").replace("[/aqua]", "\u00A7r")
                .replace("[gold]", "\u00A76").replace("[/gold]", "\u00A7r")
                .replace("[bold]", "\u00A7l").replace("[/bold]", "\u00A7r")
                .replace("[italic]", "\u00A7o").replace("[/italic]", "\u00A7r")
                .replace("[red]", "\u00A7c").replace("[/red]", "\u00A7r")
                .replace("[error]", "\u00A7c").replace("[/error]", "\u00A7r")
                .replace("[error_value]", "\u00A74").replace("[/error_value]", "\u00A7r")
                .replace("[value]", "\u00A7e").replace("[/value]", "\u00A7r")
                .replace("\\[", "[");
        return s.replaceAll(" {2,}", " ").trim();
    }

    public void setText(String text) {
        this.text = formatLegacyTags(text);
    }

    public void setMaxWidth(int maxWidth) {
        this.maxWidth = Math.max(20, maxWidth);
    }

    public void setColor(int color) {
        this.color = color;
    }

    @Override
    public float width() {
        return this.maxWidth;
    }

    @Override
    public float height() {
        List<FormattedCharSequence> lines = this.mc.font.split(Component.literal(this.text), this.maxWidth);
        return lines.size() * (this.mc.font.lineHeight + 1);
    }

    @Override
    protected void componentDraw(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = this.mc.font.split(Component.literal(this.text), this.maxWidth);
        int y = 0;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.mc.font, line, 0, y, this.color, this.shadow);
            y += this.mc.font.lineHeight + 1;
        }
    }
}

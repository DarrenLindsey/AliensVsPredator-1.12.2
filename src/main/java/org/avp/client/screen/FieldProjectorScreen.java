package org.avp.client.screen;

import java.util.Map;
import java.util.UUID;

import org.avp.field.FieldProjectorBlockEntity;
import org.avp.field.FieldProjectorMenu;
import org.avp.field.FieldShape;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The Field Projector's panel: Weyland-Yutani gunmetal, a cyan LCD, and the settings buttons. */
public class FieldProjectorScreen extends AbstractContainerScreen<FieldProjectorMenu>
{
    private static final int PLATE = 0xFF3B3F42, PLATE_HI = 0xFF5A5F63, PLATE_LO = 0xFF22262A, WELL = 0xFF16191B, LCD = 0xFF061A1E,
            LCD_TEXT = 0xFF6CF2FF, LCD_DIM = 0xFF2A7A86, HAZARD = 0xFFF2B705;
    private static final String[] MODES = { "OFF", "ON", "REDSTONE" };

    public FieldProjectorScreen(FieldProjectorMenu menu, Inventory inv, Component title)
    {
        super(menu, inv, title);
        imageWidth = 196;
        imageHeight = 182;
    }

    @Override
    protected void init()
    {
        super.init();
        int x = leftPos, y = topPos;
        addRenderableWidget(new SeegsonTerminalScreen.TermButton(x + 8, y + 70, 36, 14, "WALL", () -> press(0), false));
        addRenderableWidget(new SeegsonTerminalScreen.TermButton(x + 46, y + 70, 36, 14, "BOX", () -> press(1), false));
        addRenderableWidget(new SeegsonTerminalScreen.TermButton(x + 84, y + 70, 36, 14, "DOME", () -> press(2), false));
        for (int i = 0; i < 4; i++)
        {
            int bx = x + 8 + i * 46;
            int minus = 3 + i * 2;
            addRenderableWidget(new SeegsonTerminalScreen.TermButton(bx, y + 90, 14, 14, "-", () -> press(minus), false));
            addRenderableWidget(new SeegsonTerminalScreen.TermButton(bx + 28, y + 90, 14, 14, "+", () -> press(minus + 1), false));
        }
        addRenderableWidget(new SeegsonTerminalScreen.TermButton(x + 124, y + 70, 30, 14, "SHOCK", () -> press(11), false));
        addRenderableWidget(new SeegsonTerminalScreen.TermButton(x + 156, y + 70, 32, 14, "MODE", () -> press(12), false));
        addRenderableWidget(new SeegsonTerminalScreen.TermButton(x + 8, y + 162, 56, 14, "SOLID", () -> press(13), false));
    }

    private void press(int id)
    {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my)
    {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, PLATE_LO);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PLATE);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + 2, PLATE_HI);
        for (int i = 0; i < imageWidth - 4; i += 6)
        {
            g.fill(x + 2 + i, y + 2, x + 2 + Math.min(i + 3, imageWidth - 4), y + 5, HAZARD);
        }
        g.fill(x + 8, y + 16, x + imageWidth - 8, y + 64, LCD);
        g.fill(x + 8, y + 110, x + imageWidth - 8, y + 158, LCD);
        g.fill(x + 8, y + 66, x + imageWidth - 8, y + 68, WELL);
        g.fill(x + 8, y + 66, x + 8 + (imageWidth - 16) * menu.data.get(0) / 1000, y + 68, HAZARD);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my)
    {
        g.drawString(font, title, 8, 6, LCD_TEXT, false);
        boolean up = menu.data.get(8) == 1;
        g.drawString(font, up ? "FIELD UP" : "FIELD DOWN", 12, 20, up ? LCD_TEXT : LCD_DIM, false);
        g.drawString(font, "SHAPE " + FieldShape.byIndex(menu.data.get(1)).name() + "   MODE " + MODES[Math.floorMod(menu.data.get(7), 3)],
                12, 30, LCD_TEXT, false);
        g.drawString(font, "SIZE " + menu.data.get(2) + " x " + menu.data.get(3) + " x " + menu.data.get(4) + "   OFFSET " + menu.data.get(5),
                12, 40, LCD_TEXT, false);
        g.drawString(font, "BLOCKS " + menu.data.get(9) + "/" + menu.data.get(10) + "   " + menu.data.get(11) + " FE/s   SHOCK "
                + (menu.data.get(6) == 1 ? "ON" : "OFF"), 12, 50, LCD_TEXT, false);
        String[] labels = { "W", "H", "D", "OFS" };
        for (int i = 0; i < 4; i++)
        {
            g.drawCenteredString(font, labels[i], 8 + i * 46 + 21, 94, LCD_TEXT);
        }
        g.drawString(font, menu.data.get(12) == 1 ? "SOLID TO YOU" : "YOU WALK THROUGH", 68, 166,
                menu.data.get(12) == 1 ? HAZARD : LCD_DIM, false);
        g.drawString(font, "TRUSTED (shift-use a name tag)", 12, 114, LCD_DIM, false);
        int line = 0;
        if (minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof FieldProjectorBlockEntity be)
        {
            for (Map.Entry<UUID, String> e : be.trusted().entrySet())
            {
                if (line >= 4)
                {
                    g.drawString(font, "...", 12, 124 + line * 8, LCD_TEXT, false);
                    break;
                }
                g.drawString(font, e.getValue(), 12, 124 + line * 8, LCD_TEXT, false);
                line++;
            }
        }
        if (line == 0)
        {
            g.drawString(font, "owner only", 12, 124, LCD_TEXT, false);
        }
    }
}

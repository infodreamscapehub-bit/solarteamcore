package ro.solarstudios.flowcity.egk.utility.medical.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import ro.solarstudios.flowcity.fvehicle.compat.EgkUiRenderer;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;

final class MedicalUi {
    static final int BASE = -16050910;
    static final int PANEL = -15720657;
    static final int FIELD = -15456455;
    static final int EDGE = -13415841;
    static final int TEXT = -1379334;
    static final int MUTED = -6244406;
    static final int CYAN = -14098740;
    static final int GREEN = -11478144;
    static final int AMBER = -736170;
    static final ResourceLocation AMBULANCE = new ResourceLocation("egk", "textures/gui/medical/ambulance.png");
    static final ResourceLocation HOSPITAL = new ResourceLocation("egk", "textures/gui/medical/hospital.png");

    static void panel(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        EgkUiRenderer.drawPanel(g, x, y, w, h, 2, fill, border);
    }

    static void text(GuiGraphics g, Font font, String value, int x, int y, int width, float scale, int color, boolean bold) {
        if (width <= 0 || value.isEmpty()) {
            return;
        }
        MedicalUi.drawText(g, font, MedicalUi.clip(font, value, width, scale, bold), x, y, scale, color);
    }

    static FormattedCharSequence clip(Font font, String value, int width, float scale, boolean bold) {
        MutableComponent label = Component.literal((String)value);
        if (bold) {
            label.withStyle(ChatFormatting.BOLD);
        }
        FormattedText shown = font.substrByWidth((FormattedText)label, (int)((float)width / scale));
        return Language.getInstance().getVisualOrder(shown);
    }

    static void drawText(GuiGraphics g, Font font, FormattedCharSequence line, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate((float)x, (float)y, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    static void icon(GuiGraphics g, ResourceLocation icon, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(icon, x, y, size, size, 0.0f, 0.0f, 16, 16, 16, 16);
        RenderSystem.disableBlend();
    }

    static void portrait(GuiGraphics g, UUID id, int x, int y, int size) {
        if (id == null) {
            return;
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo player = connection == null ? null : connection.getPlayerInfo(id);
        PlayerFaceRenderer.draw((GuiGraphics)g, (ResourceLocation)(player == null ? DefaultPlayerSkin.getDefaultSkin((UUID)id) : player.getSkinLocation()), (int)x, (int)y, (int)size);
    }

    static int statusColor(String status) {
        return switch (status) {
            case "In asteptare", "In afara turei" -> -736170;
            case "Disponibil", "In tura" -> -11478144;
            case "Inchis" -> -6244406;
            default -> -14098740;
        };
    }

    private MedicalUi() {
    }

    static final class Control
    extends Button {
        private final Style style;
        private final ResourceLocation image;
        private final MedicalPackets.DirectoryCard card;
        private final boolean table;

        Control(int x, int y, int w, int h, String label, Style style, ResourceLocation image, MedicalPackets.DirectoryCard card, boolean table, Runnable action) {
            super(x, y, w, h, (Component)Component.literal((String)label), b -> action.run(), DEFAULT_NARRATION);
            this.style = style;
            this.image = image;
            this.card = card;
            this.table = table;
        }

        protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            int size;
            Font f = Minecraft.getInstance().font;
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();
            boolean over = this.isHoveredOrFocused();
            boolean row = this.style == Style.ROW || this.style == Style.SELECTED;
            int fill = switch (this.style) {
                case Style.NAV -> -16051683;
                case Style.ACTIVE_NAV, Style.ACTIVE_CASE, Style.BLUE -> -15189919;
                case Style.PRIMARY -> -14626881;
                case Style.DANGER -> -11064522;
                case Style.SELECTED -> -15713213;
                case Style.ROW -> -15720657;
                default -> -15456455;
            };
            int edge = switch (this.style) {
                case Style.ACTIVE_NAV, Style.ACTIVE_CASE, Style.BLUE -> -11035654;
                case Style.PRIMARY, Style.SELECTED -> -14098740;
                case Style.DANGER -> -5417886;
                default -> -13415841;
            };
            MedicalUi.panel(g, x, y, w, h, over ? EgkUiRenderer.interpolateColor(fill, -1379334, 0.1f) : fill, over && this.active ? -14098740 : edge);
            if (this.style == Style.ACTIVE_NAV) {
                g.fill(x, y + 2, x + 2, y + h - 2, -10574849);
            }
            int left = x + 5;
            if (this.image != null) {
                size = Math.min(h - 5, 16);
                MedicalUi.icon(g, this.image, left, y + (h - size) / 2, size);
                left += size + 5;
            }
            if (this.style == Style.CASE || this.style == Style.ACTIVE_CASE) {
                int labelWidth = (int)Math.ceil((float)f.width(this.card.status()) * 0.72f);
                int statusX = x + w - labelWidth - 5;
                int cy = y + h / 2;
                MedicalUi.text(g, f, this.card.name(), left, cy - 4, statusX - left - 11, 0.86f, -1379334, false);
                EgkUiRenderer.drawPill(g, statusX - 8, cy - 2, 5, 5, MedicalUi.statusColor(this.card.status()), MedicalUi.statusColor(this.card.status()));
                MedicalUi.text(g, f, this.card.status(), statusX, cy - 3, labelWidth + 1, 0.72f, -1379334, false);
                return;
            }
            if (this.card != null) {
                size = Math.min(h - 6, 20);
                boolean vehicleColumn = this.image == AMBULANCE && this.table;
                int mid = x + w * 39 / 100;
                int status = x + w * 73 / 100;
                if (vehicleColumn) {
                    MedicalUi.text(g, f, this.card.detail(), left, y + (h - 7) / 2, mid - left - 3, 0.74f, -1379334, true);
                    left = mid;
                }
                if (this.card.portrait() != null) {
                    MedicalUi.portrait(g, this.card.portrait(), left, y + (h - size) / 2, size);
                    left += size + 5;
                }
                if (this.table) {
                    MedicalUi.text(g, f, this.card.name(), left, y + (h - 7) / 2, (vehicleColumn ? status : mid) - left - 3, 0.77f, -1379334, true);
                    if (!vehicleColumn) {
                        MedicalUi.text(g, f, this.card.detail(), mid, y + (h - 7) / 2, status - mid - 3, 0.74f, -6244406, false);
                    }
                    MedicalUi.text(g, f, this.card.status(), status, y + (h - 7) / 2, x + w - status - 3, 0.7f, MedicalUi.statusColor(this.card.status()), false);
                } else {
                    MedicalUi.text(g, f, this.card.name(), left, y + (h - 7) / 2, x + w - left - 4, 0.85f, -1379334, true);
                }
                return;
            }
            boolean toggle = this.style == Style.ON || this.style == Style.OFF;
            String label = this.getMessage().getString();
            float scale = 0.8f;
            int available = x + w - left - (toggle ? 20 : 4);
            if (!(this.image != null || row || toggle || label.isEmpty())) {
                scale = Math.max(0.65f, Math.min(scale, ((float)available - 0.5f) / (float)Math.max(1, f.width(label))));
            }
            boolean alignLeft = this.image != null || row || toggle;
            int labelX = alignLeft ? left : Math.max(left, x + (w - (int)((float)f.width(label) * scale)) / 2);
            MedicalUi.text(g, f, label, labelX, y + (h - 7) / 2, available, scale, !this.active ? -6244406 : (this.style == Style.PRIMARY ? -16050910 : -1379334), false);
            if (toggle) {
                boolean on = this.style == Style.ON;
                EgkUiRenderer.drawPill(g, x + w - 19, y + (h - 8) / 2, 15, 8, on ? -14098740 : -13415841, -13415841);
                int knob = x + w - (on ? 11 : 18);
                EgkUiRenderer.drawPill(g, knob, y + (h - 6) / 2, 6, 6, -1379334, -1379334);
            }
        }
    }

    static enum Style {
        NAV,
        ACTIVE_NAV,
        CASE,
        ACTIVE_CASE,
        BLUE,
        ROW,
        SELECTED,
        ACTION,
        PRIMARY,
        DANGER,
        ON,
        OFF;

    }
}

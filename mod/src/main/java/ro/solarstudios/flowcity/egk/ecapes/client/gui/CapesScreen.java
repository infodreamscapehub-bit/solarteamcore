package ro.solarstudios.flowcity.egk.ecapes.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import ro.solarstudios.flowcity.egk.ecapes.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecapes.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.C2S_EquipCapePacket;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public class CapesScreen
extends Screen {
    private final List<CapeItem> capes = new ArrayList<CapeItem>();
    private final List<CapeItem> filteredCapes = new ArrayList<CapeItem>();
    private String selectedCapeId = null;
    private String activeTab = "all";
    private int scrollIndex = 0;
    private float animatedScrollIndex = 0.0f;
    private float npcYaw = 0.0f;
    private float npcPitch = 0.0f;
    private boolean isDraggingNPC = false;
    private String npcAnimation = "idle";
    private boolean autoRotate = true;
    private String notificationMsg = "";
    private long notificationEndTime = 0L;
    private boolean notificationSuccess = true;
    private long openTime;
    private final Quaternionf q1 = new Quaternionf();
    private final Quaternionf q2 = new Quaternionf();
    private String lastDescriptionCapeId = null;
    private List<String> cachedDescriptionLines = new ArrayList<String>();
    private String lastNotificationMsg = null;
    private List<String> cachedNotificationLines = new ArrayList<String>();

    public CapesScreen() {
        super((Component)Component.literal((String)"eCapes"));
        this.openTime = System.currentTimeMillis();
        this.capes.add(new CapeItem("eleganta", "Capa Eleganta", "standard", "Un model minimalist negru carbune cu margini aurii fine, potrivit pentru ocazii formale.", "Gratuit", -2838729, 13938487, "STANDARD"));
        this.capes.add(new CapeItem("crimson", "Capa Crimson", "standard", "Capa din catifea de un rosu regal intens, inspirata din tinutele nobiliare clasice.", "Gratuit", -50384, 16726832, "STANDARD"));
        this.capes.add(new CapeItem("oceanica", "Capa Oceanica", "standard", "Un degrade spectaculos ce imita valurile si adancimile oceanului albastru.", "Gratuit", -16711681, 65535, "STANDARD"));
        this.capes.add(new CapeItem("militara", "Capa Militara", "standard", "Model clasic de camuflaj in nuante de verde si maro, ideal pentru operatiuni tactice.", "Gratuit", -11740828, 5036388, "STANDARD"));
        this.capes.add(new CapeItem("cyberpunk", "Capa Cyberpunk", "premium", "Design futurist cu linii neon roz si turcoaz care stralucesc puternic in intuneric.", "350 Coins", -65409, 0xFF007F, "PREMIUM"));
        this.capes.add(new CapeItem("galactica", "Capa Galactica", "premium", "O fereastra catre cosmos plina de nebuloase violet si stele stralucitoare.", "500 Coins", -7722014, 9055202, "PREMIUM"));
        this.capes.add(new CapeItem("aurie", "Capa Aurie", "premium", "Fabricata din fir de aur pur, cu blazonul coroanei gravat direct pe spate.", "600 Coins", -10496, 16766720, "PREMIUM"));
        this.capes.add(new CapeItem("plasma", "Capa Plasma", "premium", "Energie solara pura imbracata intr-o capa ce arde in nuante de foc si lumina.", "450 Coins", -27392, 16749824, "PREMIUM"));
        this.capes.add(new CapeItem("void", "Capa Void", "premium", "Intuneric pur extras din vid, strabatut de fisuri de energie violet instabila.", "550 Coins", -3407617, 0xCC00FF, "PREMIUM"));
        this.filteredCapes.addAll(this.capes);
    }

    private float getScale() {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale == 0.0) {
            guiScale = 1.0;
        }
        int winW = mc.getWindow().getWidth();
        int winH = mc.getWindow().getHeight();
        float scaleW = (float)winW / (float)(640.0 * guiScale);
        float scaleH = (float)winH / (float)(360.0 * guiScale);
        float scale = Math.min(scaleW, scaleH);
        return Math.max(0.5f, Math.min(scale, 2.0f));
    }

    private void updateFilteredCapes() {
        this.filteredCapes.clear();
        Iterator<CapeItem> iterator = this.capes.iterator();
        while (true) {
            if (!iterator.hasNext()) {
                this.scrollIndex = 0;
                this.animatedScrollIndex = 0.0f;
                return;
            }
            CapeItem cape = iterator.next();
            if (!this.activeTab.equals("all") && !cape.type.equals(this.activeTab)) continue;
            this.filteredCapes.add(cape);
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (this.autoRotate && !this.isDraggingNPC) {
            this.npcYaw = (this.npcYaw + 0.24f) % 360.0f;
        }
        this.fillGradientVertical(g, 0, 0, this.width, this.height, -16447988, -16250350);
        float scale = this.getScale();
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        int panelW = 540;
        int panelH = 280;
        int x = (640 - panelW) / 2;
        int y = (360 - panelH) / 2;
        this.animatedScrollIndex += ((float)this.scrollIndex - this.animatedScrollIndex) * 0.12f;
        if (Math.abs((float)this.scrollIndex - this.animatedScrollIndex) < 0.001f) {
            this.animatedScrollIndex = this.scrollIndex;
        }
        this.drawRadialGlow(g, 96.0f, 72.0f, 150.0f, 335609855);
        this.drawRadialGlow(g, 544.0f, 288.0f, 180.0f, 344599522);
        g.fill(x, y, x + panelW, y + panelH, -1341188310);
        this.renderThinBorder(g, x, y, panelW, panelH, 0x1AFFFFFF);
        g.fill(x + 180, y, x + 181, y + panelH, 0x10FFFFFF);
        this.renderNPCPanel(g, x, y, panelH, mx, my);
        this.renderSelectionPanel(g, x + 180, y, panelW - 180, panelH, mx, my);
        this.renderNotifications(g);
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderNPCPanel(GuiGraphics g, int x, int y, int h, int mx, int my) {
        int unBorder;
        int unBg;
        boolean hoverUn;
        CapeItem cape;
        CapeItem previewCape;
        String previewId;
        g.pose().pushPose();
        g.pose().translate((float)(x + 90), (float)(y + 16), 0.0f);
        g.pose().scale(1.5f, 1.5f, 1.0f);
        int tw = this.font.width("eCapes");
        g.drawString(this.font, "eCapes", -tw / 2, 0, -16711681, false);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate((float)(x + 90), (float)(y + 32), 0.0f);
        g.pose().scale(0.65f, 0.65f, 1.0f);
        int stw = this.font.width("PERSONALIZARE PERSONAJ");
        g.drawString(this.font, "PERSONALIZARE PERSONAJ", -stw / 2, 0, -7431248, false);
        g.pose().popPose();
        int boxX = x + 15;
        int boxY = y + 45;
        int boxW = 150;
        int boxH = 175;
        g.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0x66000000);
        this.renderThinBorder(g, boxX, boxY, boxW, boxH, 0xDFFFFFF);
        int glowColor = 0x15FFFFFF;
        String equippedCapeId = ClientAccess.activeCapes.getOrDefault(this.minecraft.player.getUUID(), "none");
        String string = previewId = this.selectedCapeId != null ? this.selectedCapeId : equippedCapeId;
        if (!previewId.equals("none") && (previewCape = this.getCapeById(previewId)) != null) {
            glowColor = 0x22000000 | previewCape.colorRGB & 0xFFFFFF;
        }
        this.drawRadialGlow(g, (float)boxX + (float)boxW / 2.0f, (float)(boxY + boxH) - 35.0f, 36.0f, glowColor);
        this.render3DPlayer(g, boxX + boxW / 2, boxY + boxH - 38, 60, this.npcYaw, this.npcPitch);
        int rotW = 80;
        int rotH = 14;
        int rotX = boxX + (boxW - rotW) / 2;
        int rotY = boxY + boxH - 20;
        RenderSystem.disableDepthTest();
        boolean hoverRot = mx >= rotX && mx <= rotX + rotW && my >= rotY && my <= rotY + rotH;
        g.fill(rotX, rotY, rotX + rotW, rotY + rotH, hoverRot ? 0x30FFFFFF : 0x15FFFFFF);
        this.renderThinBorder(g, rotX, rotY, rotW, rotH, hoverRot ? 0x40FFFFFF : 0x15FFFFFF);
        g.pose().pushPose();
        g.pose().translate((float)rotX + (float)rotW / 2.0f, (float)(rotY + 4), 0.0f);
        g.pose().scale(0.65f, 0.65f, 1.0f);
        String rotText = this.autoRotate ? "Rotatie: ON" : "Rotatie: OFF";
        int rtw = this.font.width(rotText);
        g.drawString(this.font, rotText, -rtw / 2, 0, -1, false);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate((float)(x + 90), (float)(y + 230), 0.0f);
        g.pose().scale(0.65f, 0.65f, 1.0f);
        Object equippedText = "Capa Echipata: Niciuna";
        if (!equippedCapeId.equals("none") && (cape = this.getCapeById(equippedCapeId)) != null) {
            equippedText = "Capa Echipata: " + cape.name;
        }
        int eqtw = this.font.width((String)equippedText);
        g.drawString(this.font, (String)equippedText, -eqtw / 2, 0, -7431248, false);
        g.pose().popPose();
        int unX = x + 25;
        int unY = y + 246;
        int unW = 130;
        int unH = 18;
        boolean hasCape = !equippedCapeId.equals("none");
        boolean bl = hoverUn = hasCape && mx >= unX && mx <= unX + unW && my >= unY && my <= unY + unH;
        int n = hasCape ? (hoverUn ? 1090468656 : 452934448) : (unBg = 0x5FFFFFF);
        int n2 = hasCape ? (hoverUn ? -50384 : 1090468656) : (unBorder = 0x10FFFFFF);
        int unTextCol = hasCape ? (hoverUn ? -47814 : -855685830) : 0x33FFFFFF;
        g.fill(unX, unY, unX + unW, unY + unH, unBg);
        this.renderThinBorder(g, unX, unY, unW, unH, unBorder);
        g.pose().pushPose();
        g.pose().translate((float)unX + (float)unW / 2.0f, (float)(unY + 5), 0.0f);
        g.pose().scale(0.75f, 0.75f, 1.0f);
        int untw = this.font.width("Dezechipare Capa");
        g.drawString(this.font, "Dezechipare Capa", -untw / 2, 0, unTextCol, false);
        g.pose().popPose();
        RenderSystem.enableDepthTest();
    }

    private void renderSelectionPanel(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        int rBorder;
        int lBorder;
        int closeW = 55;
        int closeH = 15;
        int closeX = x + w - closeW - 15;
        int closeY = y + 15;
        boolean hoverClose = mx >= closeX && mx <= closeX + closeW && my >= closeY && my <= closeY + closeH;
        int closeBg = hoverClose ? 1090468656 : 0x15FFFFFF;
        int closeBorder = hoverClose ? -50384 : 0x15FFFFFF;
        int closeTextCol = hoverClose ? -47814 : -1996488705;
        g.fill(closeX, closeY, closeX + closeW, closeY + closeH, closeBg);
        this.renderThinBorder(g, closeX, closeY, closeW, closeH, closeBorder);
        g.pose().pushPose();
        g.pose().translate((float)closeX + (float)closeW / 2.0f, (float)(closeY + 4), 0.0f);
        g.pose().scale(0.7f, 0.7f, 1.0f);
        int ctw = this.font.width("INCHIDE");
        g.drawString(this.font, "INCHIDE", -ctw / 2, 0, closeTextCol, false);
        g.pose().popPose();
        int tabContainerX = x + 15;
        int tabContainerY = y + 15;
        int tabContainerW = 220;
        int tabContainerH = 16;
        g.fill(tabContainerX, tabContainerY, tabContainerX + tabContainerW, tabContainerY + tabContainerH, 0x66000000);
        this.renderThinBorder(g, tabContainerX, tabContainerY, tabContainerW, tabContainerH, 0xDFFFFFF);
        String[] tabIds = new String[]{"all", "standard", "premium"};
        String[] tabLabels = new String[]{"Toate", "Standard", "Premium"};
        int tW = tabContainerW / 3;
        for (int i = 0; i < tabIds.length; ++i) {
            boolean hover;
            int tx = tabContainerX + i * tW;
            boolean active = this.activeTab.equals(tabIds[i]);
            boolean bl = hover = mx >= tx && mx <= tx + tW && my >= tabContainerY && my <= tabContainerY + tabContainerH;
            if (active) {
                this.fillGradientHorizontal(g, tx + 1, tabContainerY + 1, tx + tW - 1, tabContainerY + tabContainerH - 1, -16711681, -7722014);
            }
            g.pose().pushPose();
            g.pose().translate((float)tx + (float)tW / 2.0f, (float)(tabContainerY + 5), 0.0f);
            g.pose().scale(0.65f, 0.65f, 1.0f);
            int lw = this.font.width(tabLabels[i]);
            int tCol = active ? -16447988 : (hover ? -1 : -7431248);
            g.drawString(this.font, tabLabels[i], -lw / 2, 0, tCol, false);
            g.pose().popPose();
        }
        int sliderX = x + 15;
        int sliderY = y + 45;
        int sliderW = 330;
        int cardH = 135;
        boolean leftEnabled = this.scrollIndex > 0;
        boolean hoverLeft = leftEnabled && mx >= sliderX && mx <= sliderX + 12 && my >= sliderY && my <= sliderY + cardH;
        int lBg = hoverLeft ? -1290265300 : 1712329500;
        int n = lBorder = hoverLeft ? -16711681 : 0x8FFFFFF;
        int lText = leftEnabled ? (hoverLeft ? -16711681 : -1) : 0x22FFFFFF;
        g.fill(sliderX, sliderY, sliderX + 12, sliderY + cardH, lBg);
        this.renderThinBorder(g, sliderX, sliderY, 12, cardH, lBorder);
        g.drawString(this.font, "<", sliderX + 4, sliderY + cardH / 2 - 4, lText, false);
        boolean rightEnabled = this.scrollIndex < this.filteredCapes.size() - 3;
        boolean hoverRight = rightEnabled && mx >= sliderX + sliderW - 12 && mx <= sliderX + sliderW && my >= sliderY && my <= sliderY + cardH;
        int rBg = hoverRight ? -1290265300 : 1712329500;
        int n2 = rBorder = hoverRight ? -16711681 : 0x8FFFFFF;
        int rText = rightEnabled ? (hoverRight ? -16711681 : -1) : 0x22FFFFFF;
        g.fill(sliderX + sliderW - 12, sliderY, sliderX + sliderW, sliderY + cardH, rBg);
        this.renderThinBorder(g, sliderX + sliderW - 12, sliderY, 12, cardH, rBorder);
        g.drawString(this.font, ">", sliderX + sliderW - 8, sliderY + cardH / 2 - 4, rText, false);
        int viewX = sliderX + 16;
        int viewW = sliderW - 32;
        int cardW = 94;
        int cardGap = 6;
        float scale = this.getScale();
        int scissorX1 = (int)((float)viewX * scale);
        int scissorY1 = (int)((float)(sliderY - 4) * scale);
        int scissorX2 = (int)((float)(viewX + viewW) * scale);
        int scissorY2 = (int)((float)(sliderY + cardH + 4) * scale);
        g.enableScissor(scissorX1, scissorY1, scissorX2, scissorY2);
        String equippedCapeId = ClientAccess.activeCapes.getOrDefault(this.minecraft.player.getUUID(), "none");
        for (int i = 0; i < this.filteredCapes.size(); ++i) {
            int bg;
            int offset;
            CapeItem cape = this.filteredCapes.get(i);
            float cx = (float)viewX + ((float)i - this.animatedScrollIndex) * (float)(cardW + cardGap);
            if (cx + (float)cardW < (float)viewX || cx > (float)(viewX + viewW)) continue;
            boolean selected = this.selectedCapeId != null && this.selectedCapeId.equals(cape.id);
            boolean hover = (float)mx >= cx && (float)mx <= cx + (float)cardW && my >= sliderY && my <= sliderY + cardH;
            int n3 = offset = hover ? -2 : 0;
            int n4 = selected ? -434626506 : (bg = hover ? -1290265300 : 1712329500);
            int border = selected ? cape.color : (hover ? Integer.MIN_VALUE | cape.colorRGB & 0xFFFFFF : 0xDFFFFFF);
            g.fill((int)cx, sliderY + offset, (int)cx + cardW, sliderY + cardH + offset, bg);
            this.renderThinBorder(g, (int)cx, sliderY + offset, cardW, cardH, border);
            g.pose().pushPose();
            g.pose().translate(cx + 4.0f, (float)(sliderY + 4 + offset), 0.0f);
            g.pose().scale(0.55f, 0.55f, 1.0f);
            int badgeBg = cape.type.equals("premium") ? 637468799 : 445553584;
            int badgeBorder = cape.type.equals("premium") ? 1358889087 : 814652336;
            int badgeTextCol = cape.type.equals("premium") ? -65409 : -7431248;
            int bwt = this.font.width(cape.rarity) + 6;
            int bh = cape.type.equals("premium") ? 9 : 11;
            int bY = cape.type.equals("premium") ? 0 : -1;
            int tY = cape.type.equals("premium") ? 1 : 2;
            g.fill(0, bY, bwt, bY + bh, badgeBg);
            this.renderThinBorder(g, 0, bY, bwt, bh, badgeBorder);
            g.drawString(this.font, cape.rarity, 3, tY, badgeTextCol, false);
            g.pose().popPose();
            int mcW = 42;
            int mcH = 64;
            int mcX = (int)cx + cardW / 2 - mcW / 2;
            int mcY = sliderY + 16 + offset;
            this.fillGradientVertical(g, mcX, mcY, mcX + mcW, mcY + mcH, -15855336, cape.color);
            this.renderThinBorder(g, mcX, mcY, mcW, mcH, 0x1AFFFFFF);
            g.fill(mcX + mcW / 2 - 2, mcY + mcH / 2 - 2, mcX + mcW / 2 + 2, mcY + mcH / 2 + 2, cape.color & 0x66FFFFFF);
            g.pose().pushPose();
            g.pose().translate(cx + (float)cardW / 2.0f, (float)(sliderY + 106 + offset), 0.0f);
            g.pose().scale(0.7f, 0.7f, 1.0f);
            int ntw = this.font.width(cape.name);
            g.drawString(this.font, cape.name, -ntw / 2, 0, -1, false);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(cx + (float)cardW / 2.0f, (float)(sliderY + cardH - 12 + offset), 0.0f);
            g.pose().scale(0.6f, 0.6f, 1.0f);
            boolean isEquipped = equippedCapeId.equals(cape.id);
            String cardStatus = isEquipped ? "ECHIPAT" : "ECHIPEAZA";
            int sCol = isEquipped ? cape.color : -7431248;
            int stwt = this.font.width(cardStatus);
            g.drawString(this.font, cardStatus, -stwt / 2, 0, sCol, false);
            g.pose().popPose();
        }
        g.disableScissor();
        int detX = x + 15;
        int detY = y + h - 85;
        int detW = w - 30;
        int detH = 70;
        if (this.selectedCapeId == null) {
            g.fill(detX, detY, detX + detW, detY + detH, 1292504082);
            this.renderThinBorder(g, detX, detY, detW, detH, 0xDFFFFFF);
            g.pose().pushPose();
            g.pose().translate((float)detX + (float)detW / 2.0f, (float)detY + (float)detH / 2.0f - 4.0f, 0.0f);
            g.pose().scale(0.75f, 0.75f, 1.0f);
            int msgw = this.font.width("Selecteaza o capa pentru previzualizare si detalii");
            g.drawString(this.font, "Selecteaza o capa pentru previzualizare si detalii", -msgw / 2, 0, -7431248, false);
            g.pose().popPose();
        } else {
            CapeItem selectedCape = this.getCapeById(this.selectedCapeId);
            if (selectedCape != null) {
                int eqBorder;
                int eqBg;
                boolean hoverEq;
                g.fill(detX, detY, detX + detW, detY + detH, 0x66000000);
                this.renderThinBorder(g, detX, detY, detW, detH, 0x15FFFFFF);
                g.pose().pushPose();
                g.pose().translate((float)(detX + 8), (float)(detY + 8), 0.0f);
                g.pose().scale(0.65f, 0.65f, 1.0f);
                int badgeBg = selectedCape.type.equals("premium") ? 637468799 : 445553584;
                int badgeBorder = selectedCape.type.equals("premium") ? 1358889087 : 814652336;
                int badgeTextCol = selectedCape.type.equals("premium") ? -65409 : -7431248;
                int bwt = this.font.width(selectedCape.rarity) + 8;
                int bh = selectedCape.type.equals("premium") ? 10 : 12;
                int bY = selectedCape.type.equals("premium") ? 0 : -1;
                int tY = selectedCape.type.equals("premium") ? 1 : 2;
                g.fill(0, bY, bwt, bY + bh, badgeBg);
                this.renderThinBorder(g, 0, bY, bwt, bh, badgeBorder);
                g.drawString(this.font, selectedCape.rarity, 4, tY, badgeTextCol, false);
                g.pose().popPose();
                g.pose().pushPose();
                g.pose().translate((float)(detX + 15) + (float)bwt * 0.65f, (float)(detY + 7), 0.0f);
                g.pose().scale(0.9f, 0.9f, 1.0f);
                g.drawString(this.font, selectedCape.name, 0, 0, -1, false);
                g.pose().popPose();
                g.pose().pushPose();
                g.pose().translate((float)(detX + 8), (float)(detY + 22), 0.0f);
                g.pose().scale(0.65f, 0.65f, 1.0f);
                List<String> wrapped = this.getCachedDescription(selectedCape, (int)((float)detW - 24.615385f));
                for (int l = 0; l < Math.min(2, wrapped.size()); ++l) {
                    g.drawString(this.font, wrapped.get(l), 0, l * 10, -7431248, false);
                }
                g.pose().popPose();
                g.pose().pushPose();
                g.pose().translate((float)(detX + 8), (float)(detY + detH - 14), 0.0f);
                g.pose().scale(0.75f, 0.75f, 1.0f);
                String priceStr = selectedCape.type.equals("standard") ? "Standard - Inclus" : "Pret: " + selectedCape.price;
                g.drawString(this.font, priceStr, 0, 0, -16711681, false);
                g.pose().popPose();
                int eqBtnW = 75;
                int eqBtnH = 14;
                int eqBtnX = detX + detW - eqBtnW - 8;
                int eqBtnY = detY + detH - eqBtnH - 8;
                boolean isEquipped = equippedCapeId.equals(selectedCape.id);
                boolean bl = hoverEq = mx >= eqBtnX && mx <= eqBtnX + eqBtnW && my >= eqBtnY && my <= eqBtnY + eqBtnH;
                int n5 = isEquipped ? (hoverEq ? 1090468656 : 369048368) : (eqBg = hoverEq ? -16711681 : 436273151);
                int n6 = isEquipped ? (hoverEq ? -50384 : 1090468656) : (eqBorder = hoverEq ? -16711681 : 0x4000FFFF);
                int eqTextCol = isEquipped ? (hoverEq ? -47814 : -855685830) : (hoverEq ? -16777216 : -16711681);
                g.fill(eqBtnX, eqBtnY, eqBtnX + eqBtnW, eqBtnY + eqBtnH, eqBg & 0x77FFFFFF);
                this.renderThinBorder(g, eqBtnX, eqBtnY, eqBtnW, eqBtnH, eqBorder);
                g.pose().pushPose();
                g.pose().translate((float)eqBtnX + (float)eqBtnW / 2.0f, (float)(eqBtnY + 4), 0.0f);
                g.pose().scale(0.65f, 0.65f, 1.0f);
                String btnText = isEquipped ? "Dezechipeaza" : "Echipeaza";
                int etw = this.font.width(btnText);
                g.drawString(this.font, btnText, -etw / 2, 0, eqTextCol, false);
                g.pose().popPose();
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void render3DPlayer(GuiGraphics g, int x, int y, int scale, float yaw, float pitch) {
        LocalPlayer entity = this.minecraft.player;
        if (entity == null) {
            return;
        }
        float f2 = entity.yBodyRot;
        float f2O = entity.yBodyRotO;
        float f3 = entity.getYRot();
        float f3O = entity.yRotO;
        float f4 = entity.getXRot();
        float f4O = entity.xRotO;
        float f5 = entity.yHeadRotO;
        float f6 = entity.yHeadRot;
        float prevLimbSwing = entity.walkAnimation.position();
        float prevLimbSwingAmount = entity.walkAnimation.speed();
        try {
            entity.yBodyRot = yaw;
            entity.yBodyRotO = yaw;
            entity.setYRot(yaw);
            entity.yRotO = yaw;
            entity.yHeadRot = yaw;
            entity.yHeadRotO = yaw;
            entity.setXRot(pitch);
            entity.xRotO = pitch;
            float limbSwing = 0.0f;
            float limbSwingAmount = 0.0f;
            if (this.npcAnimation.equals("walk")) {
                float time;
                limbSwing = time = (float)((double)System.currentTimeMillis() / 150.0);
                limbSwingAmount = 0.5f;
            }
            entity.walkAnimation.setSpeed(limbSwingAmount);
            entity.walkAnimation.position(limbSwing);
            this.q1.identity().rotateZ((float)Math.PI);
            this.q2.identity().rotateX(pitch * ((float)Math.PI / 180));
            this.q1.mul((Quaternionfc)this.q2);
            InventoryScreen.renderEntityInInventory((GuiGraphics)g, (int)x, (int)y, (int)scale, (Quaternionf)this.q1, null, (LivingEntity)entity);
        }
        finally {
            entity.walkAnimation.setSpeed(prevLimbSwingAmount);
            entity.walkAnimation.position(prevLimbSwing);
            entity.yBodyRot = f2;
            entity.yBodyRotO = f2O;
            entity.setYRot(f3);
            entity.yRotO = f3O;
            entity.setXRot(f4);
            entity.xRotO = f4O;
            entity.yHeadRot = f6;
            entity.yHeadRotO = f5;
        }
    }

    private void renderNotifications(GuiGraphics g) {
        long now = System.currentTimeMillis();
        if (now < this.notificationEndTime) {
            g.pose().pushPose();
            g.pose().translate(0.0f, 0.0f, 200.0f);
            float timeLeft = (float)(this.notificationEndTime - now) / 3000.0f;
            int notifW = 160;
            int notifH = 30;
            float slideX = 0.0f;
            if (timeLeft > 0.85f) {
                float entryRatio = (1.0f - timeLeft) / 0.15f;
                slideX = (1.0f - Mth.sin((float)(entryRatio * (float)Math.PI / 2.0f))) * 180.0f;
            } else if (timeLeft < 0.15f) {
                float exitRatio = timeLeft / 0.15f;
                slideX = (1.0f - Mth.sin((float)(exitRatio * (float)Math.PI / 2.0f))) * 180.0f;
            }
            int nx = (int)((float)(640 - notifW - 15) + slideX);
            int ny = 360 - notifH - 15;
            g.fill(nx, ny, nx + notifW, ny + notifH, -435549162);
            this.renderThinBorder(g, nx, ny, notifW, notifH, 0x1AFFFFFF);
            int sideColor = this.notificationSuccess ? -16711800 : -16711681;
            g.fill(nx, ny, nx + 3, ny + notifH, sideColor);
            g.pose().pushPose();
            g.pose().translate((float)(nx + 8), (float)(ny + 7), 0.0f);
            g.pose().scale(0.65f, 0.65f, 1.0f);
            List<String> wrapped = this.getCachedNotificationLines(this.notificationMsg, (int)((float)notifW - 18.461538f));
            for (int l = 0; l < Math.min(2, wrapped.size()); ++l) {
                g.drawString(this.font, wrapped.get(l), 0, l * 10, -1, false);
            }
            g.pose().popPose();
            g.pose().popPose();
        }
    }

    private void showClientNotification(String msg, boolean isSuccess) {
        this.notificationMsg = msg;
        this.notificationSuccess = isSuccess;
        this.notificationEndTime = System.currentTimeMillis() + 3000L;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = this.getScale();
        double mx = mouseX / (double)scale;
        double my = mouseY / (double)scale;
        int panelW = 540;
        int panelH = 280;
        int x = (640 - panelW) / 2;
        int y = (360 - panelH) / 2;
        if (button == 0) {
            boolean rightEnabled;
            boolean leftEnabled;
            int closeW = 55;
            int closeH = 15;
            int closeX = x + panelW - closeW - 15;
            int closeY = y + 15;
            if (mx >= (double)closeX && mx <= (double)(closeX + closeW) && my >= (double)closeY && my <= (double)(closeY + closeH)) {
                this.playClickSound();
                this.onClose();
                return true;
            }
            int tabContainerX = x + 180 + 15;
            int tabContainerY = y + 15;
            int tabContainerW = 220;
            int tabContainerH = 16;
            int tW = tabContainerW / 3;
            if (mx >= (double)tabContainerX && mx <= (double)(tabContainerX + tabContainerW) && my >= (double)tabContainerY && my <= (double)(tabContainerY + tabContainerH)) {
                int tabIdx = (int)((mx - (double)tabContainerX) / (double)tW);
                String[] tabs = new String[]{"all", "standard", "premium"};
                if (tabIdx >= 0 && tabIdx < 3 && !this.activeTab.equals(tabs[tabIdx])) {
                    this.activeTab = tabs[tabIdx];
                    this.playClickSound();
                    this.updateFilteredCapes();
                }
                return true;
            }
            int sliderX = x + 180 + 15;
            int sliderY = y + 45;
            int sliderW = 330;
            int cardH = 135;
            boolean bl = leftEnabled = this.scrollIndex > 0;
            if (leftEnabled && mx >= (double)sliderX && mx <= (double)(sliderX + 12) && my >= (double)sliderY && my <= (double)(sliderY + cardH)) {
                this.scrollIndex = Math.max(0, this.scrollIndex - 1);
                this.playClickSound();
                return true;
            }
            boolean bl2 = rightEnabled = this.scrollIndex < this.filteredCapes.size() - 3;
            if (rightEnabled && mx >= (double)(sliderX + sliderW - 12) && mx <= (double)(sliderX + sliderW) && my >= (double)sliderY && my <= (double)(sliderY + cardH)) {
                this.scrollIndex = Math.min(this.filteredCapes.size() - 3, this.scrollIndex + 1);
                this.playClickSound();
                return true;
            }
            int viewX = sliderX + 16;
            int viewW = sliderW - 32;
            int cardW = 94;
            int cardGap = 6;
            if (mx >= (double)viewX && mx <= (double)(viewX + viewW) && my >= (double)sliderY && my <= (double)(sliderY + cardH)) {
                for (int i = 0; i < this.filteredCapes.size(); ++i) {
                    float cx = (float)viewX + ((float)i - this.animatedScrollIndex) * (float)(cardW + cardGap);
                    if (cx + (float)cardW < (float)viewX || cx > (float)(viewX + viewW) || !(mx >= (double)cx) || !(mx <= (double)(cx + (float)cardW))) continue;
                    this.selectedCapeId = this.filteredCapes.get((int)i).id;
                    this.playClickSound();
                    return true;
                }
            }
            int detX = x + 180 + 15;
            int detY = y + panelH - 85;
            int detW = panelW - 180 - 30;
            int detH = 70;
            if (this.selectedCapeId != null) {
                int eqBtnW = 75;
                int eqBtnH = 14;
                int eqBtnX = detX + detW - eqBtnW - 8;
                int eqBtnY = detY + detH - eqBtnH - 8;
                if (mx >= (double)eqBtnX && mx <= (double)(eqBtnX + eqBtnW) && my >= (double)eqBtnY && my <= (double)(eqBtnY + eqBtnH)) {
                    this.toggleEquipSelected();
                    return true;
                }
            }
            int boxX = x + 15;
            int boxY = y + 45;
            int boxW = 150;
            int boxH = 175;
            int rotW = 80;
            int rotH = 14;
            int rotX = boxX + (boxW - rotW) / 2;
            int rotY = boxY + boxH - 20;
            if (mx >= (double)rotX && mx <= (double)(rotX + rotW) && my >= (double)rotY && my <= (double)(rotY + rotH)) {
                this.autoRotate = !this.autoRotate;
                this.playClickSound();
                return true;
            }
            if (mx >= (double)boxX && mx <= (double)(boxX + boxW) && my >= (double)boxY && my <= (double)(boxY + boxH - 20)) {
                this.isDraggingNPC = true;
                return true;
            }
            int unX = x + 25;
            int unY = y + 246;
            int unW = 130;
            int unH = 18;
            String equippedCapeId = ClientAccess.activeCapes.getOrDefault(this.minecraft.player.getUUID(), "none");
            if (!equippedCapeId.equals("none") && mx >= (double)unX && mx <= (double)(unX + unW) && my >= (double)unY && my <= (double)(unY + unH)) {
                this.playClickSound();
                this.unequipActiveCape();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.isDraggingNPC = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingNPC && button == 0) {
            this.npcYaw += (float)dragX * 0.6f;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float scale = this.getScale();
        double mx = mouseX / (double)scale;
        double my = mouseY / (double)scale;
        int panelW = 540;
        int panelH = 280;
        int x = (640 - panelW) / 2;
        int y = (360 - panelH) / 2;
        int sliderX = x + 180 + 15;
        int sliderY = y + 45;
        int sliderW = 330;
        int cardH = 135;
        if (mx >= (double)sliderX && mx <= (double)(sliderX + sliderW) && my >= (double)sliderY && my <= (double)(sliderY + cardH)) {
            if (delta > 0.0 && this.scrollIndex > 0) {
                --this.scrollIndex;
                this.playClickSound();
                return true;
            }
            if (delta < 0.0 && this.scrollIndex < this.filteredCapes.size() - 3) {
                ++this.scrollIndex;
                this.playClickSound();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void toggleEquipSelected() {
        if (this.selectedCapeId == null) {
            return;
        }
        UUID uuid = this.minecraft.player.getUUID();
        String currentEquipped = ClientAccess.activeCapes.getOrDefault(uuid, "none");
        if (currentEquipped.equals(this.selectedCapeId)) {
            this.unequipActiveCape();
        } else {
            ModNetwork.sendToServer(new C2S_EquipCapePacket(this.selectedCapeId));
            ClientAccess.setPlayerCape(uuid, this.selectedCapeId);
            CapeItem selected = this.getCapeById(this.selectedCapeId);
            String name = selected != null ? selected.name : "Capa";
            this.showClientNotification("Capa \"" + name + "\" a fost echipata cu succes!", true);
            this.playSuccessSound();
        }
    }

    private void unequipActiveCape() {
        UUID uuid = this.minecraft.player.getUUID();
        String currentEquipped = ClientAccess.activeCapes.getOrDefault(uuid, "none");
        if (currentEquipped.equals("none")) {
            return;
        }
        CapeItem old = this.getCapeById(currentEquipped);
        String oldName = old != null ? old.name : "Capa";
        ModNetwork.sendToServer(new C2S_EquipCapePacket("none"));
        ClientAccess.setPlayerCape(uuid, "none");
        this.showClientNotification("Capa \"" + oldName + "\" a fost dezechipata.", false);
        this.playClickSound();
    }

    private CapeItem getCapeById(String id) {
        CapeItem cape;
        Iterator<CapeItem> iterator = this.capes.iterator();
        do {
            if (!iterator.hasNext()) {
                return null;
            }
            cape = iterator.next();
        } while (!cape.id.equals(id));
        return cape;
    }

    private void renderThinBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawRadialGlow(GuiGraphics g, float cx, float cy, float radius, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = g.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 24;
        int i = 0;
        while (true) {
            if (i > steps) {
                tesselator.end();
                RenderSystem.disableBlend();
                return;
            }
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
            ++i;
        }
    }

    private void fillGradientVertical(GuiGraphics g, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        g.fillGradient(x1, y1, x2, y2, colorTop, colorBottom);
    }

    private void fillGradientHorizontal(GuiGraphics g, int x1, int y1, int x2, int y2, int colorLeft, int colorRight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = g.pose().last().pose();
        float aL = (float)(colorLeft >> 24 & 0xFF) / 255.0f;
        float rL = (float)(colorLeft >> 16 & 0xFF) / 255.0f;
        float gL = (float)(colorLeft >> 8 & 0xFF) / 255.0f;
        float bL = (float)(colorLeft & 0xFF) / 255.0f;
        float aR = (float)(colorRight >> 24 & 0xFF) / 255.0f;
        float rR = (float)(colorRight >> 16 & 0xFF) / 255.0f;
        float gR = (float)(colorRight >> 8 & 0xFF) / 255.0f;
        float bR = (float)(colorRight & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rR, gR, bR, aR).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rR, gR, bR, aR).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private List<String> wrapText(String text, int width) {
        ArrayList<String> list = new ArrayList<String>();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            if (this.font.width(String.valueOf(line) + " " + word) > width) {
                list.add(line.toString());
                line = new StringBuilder(word);
                continue;
            }
            if (line.length() > 0) {
                line.append(" ");
            }
            line.append(word);
        }
        if (line.length() > 0) {
            list.add(line.toString());
        }
        return list;
    }

    private List<String> getCachedDescription(CapeItem selectedCape, int width) {
        if (selectedCape == null) {
            return Collections.emptyList();
        }
        if (!selectedCape.id.equals(this.lastDescriptionCapeId)) {
            this.lastDescriptionCapeId = selectedCape.id;
            this.cachedDescriptionLines = this.wrapText(selectedCape.description, width);
        }
        return this.cachedDescriptionLines;
    }

    private List<String> getCachedNotificationLines(String msg, int width) {
        if (msg == null) {
            return Collections.emptyList();
        }
        if (!msg.equals(this.lastNotificationMsg)) {
            this.lastNotificationMsg = msg;
            this.cachedNotificationLines = this.wrapText(msg, width);
        }
        return this.cachedNotificationLines;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private void playSuccessSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.EXPERIENCE_ORB_PICKUP, (float)1.0f));
    }

    public static class CapeItem {
        public final String id;
        public final String name;
        public final String type;
        public final String description;
        public final String price;
        public final int color;
        public final int colorRGB;
        public final String rarity;

        public CapeItem(String id, String name, String type, String description, String price, int color, int colorRGB, String rarity) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.description = description;
            this.price = price;
            this.color = color;
            this.colorRGB = colorRGB;
            this.rarity = rarity;
        }
    }
}

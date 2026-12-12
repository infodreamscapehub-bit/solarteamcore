package ro.solarstudios.flowcity.egk.jobs.farmer.client.gui;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.cars.TractorEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.FertilizerTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.SeederTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerTeamScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketRequestSpawn;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketRequestTeamSync;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class FarmerScreen
extends Screen {
    private int guiWidth;
    private final int guiHeight = 200;
    private int x;
    private int y;
    private long lastClickTime = 0L;
    private final Matrix4f previewMatrix = new Matrix4f();
    private final Quaternionf previewRotation = new Quaternionf();
    private int sect1X;
    private int sect1W;
    private int sect2X;
    private int sect2W;
    private int btnTractSpawnX;
    private int btnTractSpawnW;
    private int btnTractDespawnX;
    private int btnTractDespawnW;
    private int btnSpawn1X;
    private int btnSpawn1W;
    private int btnSpawn2X;
    private int btnSpawn2W;
    private int btnSpawn3X;
    private int btnSpawn3W;
    private TractorEntity dummyTractor;
    private SeederTrailerEntity dummySeederPlant;
    private SeederTrailerEntity dummySeederHarvest;
    private FertilizerTrailerEntity dummyFertilizer;
    private int lastLevel = -1;
    private int lastXP = -1;
    private int lastXpRequired = -1;
    private String cachedTitle = "";
    private String cachedProgressStr = "";

    public FarmerScreen() {
        super((Component)Component.literal((String)"Meniu Utilaje Fermier"));
    }

    protected void init() {
        if (this.minecraft != null && this.minecraft.level != null) {
            if (this.dummyTractor == null || this.dummyTractor.level() != this.minecraft.level) {
                this.dummyTractor = (TractorEntity)((EntityType)ModEntities.TRACTOR.get()).create((Level)this.minecraft.level);
                if (this.dummyTractor != null) {
                    Item engineItem;
                    Item wheelItem;
                    int jobLevel = ClientAccess.farmerLevel;
                    if (jobLevel < 10) {
                        wheelItem = (Item)ModItems.WHEEL_ORIGINAL.get();
                        engineItem = (Item)ModItems.IRON_LARGE_ENGINE.get();
                    } else if (jobLevel < 30) {
                        wheelItem = (Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get();
                        engineItem = (Item)ModItems.IRON_LARGE_ENGINE.get();
                    } else if (jobLevel < 60) {
                        wheelItem = (Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get();
                        engineItem = (Item)ModItems.IRON_LARGE_ENGINE.get();
                    } else if (jobLevel < 100) {
                        wheelItem = (Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get();
                        engineItem = (Item)ModItems.GOLD_LARGE_ENGINE.get();
                    } else {
                        wheelItem = (Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get();
                        engineItem = (Item)ModItems.GOLD_LARGE_ENGINE.get();
                    }
                    this.dummyTractor.setWheelStack(new ItemStack((ItemLike)wheelItem));
                    this.dummyTractor.setEngineStack(new ItemStack((ItemLike)engineItem));
                }
            }
            if (this.dummySeederPlant == null || this.dummySeederPlant.level() != this.minecraft.level) {
                this.dummySeederPlant = (SeederTrailerEntity)((EntityType)ModEntities.SEEDER.get()).create((Level)this.minecraft.level);
                if (this.dummySeederPlant != null) {
                    this.dummySeederPlant.setColor(3050327);
                }
            }
            if (this.dummySeederHarvest == null || this.dummySeederHarvest.level() != this.minecraft.level) {
                this.dummySeederHarvest = (SeederTrailerEntity)((EntityType)ModEntities.SEEDER.get()).create((Level)this.minecraft.level);
                if (this.dummySeederHarvest != null) {
                    this.dummySeederHarvest.setColor(0xB22222);
                }
            }
            if (this.dummyFertilizer == null || this.dummyFertilizer.level() != this.minecraft.level) {
                this.dummyFertilizer = (FertilizerTrailerEntity)((EntityType)ModEntities.FERTILIZER.get()).create((Level)this.minecraft.level);
                if (this.dummyFertilizer != null) {
                    this.dummyFertilizer.setColor(14329120);
                }
            }
        }
        int strVehW = this.font.width("Vehicule");
        int strTractorW = this.font.width("Tractor Agricol");
        int strStatusW = this.font.width("Status: INACTIV");
        this.btnTractSpawnW = this.font.width("Spawn") + 16;
        this.btnTractDespawnW = this.font.width("Despawn") + 16;
        this.sect1W = Math.max(strVehW, Math.max(strTractorW, strStatusW)) + 20;
        this.sect1W = Math.max(this.sect1W, this.btnTractSpawnW + 5 + this.btnTractDespawnW + 20);
        this.sect1W = Math.max(this.sect1W, this.font.width("Lvl 60-99: Tier 4 (Motor Aur)") + 20);
        this.sect1W = Math.max(this.sect1W, 150);
        this.sect2W = 160;
        this.btnSpawn1W = 50;
        this.btnSpawn2W = 50;
        this.btnSpawn3W = 50;
        this.guiWidth = 15 + this.sect1W + 15 + this.sect2W + 15;
        this.guiWidth = Math.max(this.guiWidth, 240);
        int adjustedGuiHeight = 240;
        this.x = (this.width - this.guiWidth) / 2;
        this.y = (this.height - adjustedGuiHeight) / 2;
        this.sect1X = this.x + 15;
        this.sect2X = this.sect1X + this.sect1W + 15;
        this.btnTractSpawnX = this.sect1X + (this.sect1W - (this.btnTractSpawnW + 5 + this.btnTractDespawnW)) / 2;
        this.btnTractDespawnX = this.btnTractSpawnX + this.btnTractSpawnW + 5;
        this.btnSpawn1X = this.sect2X + this.sect2W - this.btnSpawn1W - 8;
        this.btnSpawn2X = this.sect2X + this.sect2W - this.btnSpawn2W - 8;
        this.btnSpawn3X = this.sect2X + this.sect2W - this.btnSpawn3W - 8;
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        String motorText;
        int adjustedGuiHeight = 240;
        this.renderBackground(graphics);
        this.drawRadialGlow(graphics, this.x + 50, this.y + 50, 150.0f, 168868225);
        this.drawRadialGlow(graphics, this.x + this.guiWidth - 50, this.y + adjustedGuiHeight - 50, 150.0f, 183868939);
        this.fillGradientVertical(graphics, this.x, this.y, this.x + this.guiWidth, this.y + adjustedGuiHeight, -301526512, -100530940);
        this.renderThinBorder(graphics, this.x, this.y, this.guiWidth, adjustedGuiHeight, 571521409);
        graphics.fill(this.x + 1, this.y + 1, this.x + this.guiWidth - 1, this.y + 40, 572401979);
        graphics.fill(this.x, this.y + 40, this.x + this.guiWidth, this.y + 41, 856734081);
        graphics.fill(this.x, this.y + 41, this.x + this.guiWidth, this.y + 42, 352739142);
        int iconFrameX = this.x + 12;
        int iconFrameY = this.y + 6;
        graphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 437303681);
        this.renderThinBorder(graphics, iconFrameX, iconFrameY, 28, 28, 859100057);
        this.drawIcon(graphics, new ResourceLocation("egk", "textures/item/icons/tractor.png"), iconFrameX + 4, iconFrameY + 4, 20);
        this.drawScaledString(graphics, "PANOU UTILAJE FERMIER", this.x + 46, this.y + 10, 0.44f, -15681151);
        this.drawScaledString(graphics, "Meniu Management Utilaje", this.x + 46, this.y + 20, 0.85f, -1);
        int closeBtnSize = 18;
        int closeBtnX = this.x + this.guiWidth - 12 - closeBtnSize;
        int closeBtnY = this.y + (40 - closeBtnSize) / 2;
        boolean hoverClose = mouseX >= closeBtnX && mouseX <= closeBtnX + closeBtnSize && mouseY >= closeBtnY && mouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        graphics.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(graphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        float xScale = 1.15f;
        float xTextX = (float)closeBtnX + ((float)closeBtnSize - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + ((float)closeBtnSize - 9.0f * xScale) / 2.0f;
        this.drawScaledString(graphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int level = ClientAccess.farmerLevel;
        int xpRequired = EconomyConfig.getFarmerXpRequiredForLevel(level);
        float pct = xpRequired <= 0 ? 1.0f : Math.min(1.0f, (float)ClientAccess.farmerXP / (float)xpRequired);
        int barW = this.guiWidth - 40;
        int barH = 10;
        int barX = this.x + 20;
        int barY = this.y + 46;
        graphics.fill(barX, barY, barX + barW, barY + barH, -16644585);
        this.renderThinBorder(graphics, barX, barY, barW, barH, 0x1AFFFFFF);
        if (pct > 0.0f) {
            this.fillGradientHorizontal(graphics, barX + 1, barY + 1, barX + 1 + (int)((float)(barW - 2) * pct), barY + barH - 1, -15681151, -13315175);
        }
        if (ClientAccess.farmerXP != this.lastXP || xpRequired != this.lastXpRequired) {
            this.lastXP = ClientAccess.farmerXP;
            this.lastXpRequired = xpRequired;
            this.cachedProgressStr = xpRequired <= 0 ? "NIVEL MAXIM" : this.lastXP + " / " + xpRequired + " XP";
        }
        this.drawCenteredScaledString(graphics, this.cachedProgressStr, this.x + this.guiWidth / 2, barY + 2, 0.58f, -1);
        int sectY = this.y + 62;
        this.drawScaledString(graphics, "Vehicule", this.sect1X, sectY, 0.65f, -7035976);
        int box1Y = sectY + 10;
        int box1H = 80;
        graphics.fill(this.sect1X, box1Y, this.sect1X + this.sect1W, box1Y + box1H, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.sect1X, box1Y, this.sect1W, box1H, 0xDFFFFFF);
        graphics.fill(this.sect1X, box1Y, this.sect1X + 3, box1Y + box1H, -15681151);
        if (this.dummyTractor != null) {
            int renderX = this.sect1X + 30;
            int renderY = box1Y + 50;
            this.renderVehiclePreview(graphics, renderX, renderY, 15, 202.5f, -10.0f, this.dummyTractor);
        }
        graphics.fill(this.sect1X + 60, box1Y + 5, this.sect1X + 61, box1Y + 51, 0xDFFFFFF);
        this.drawScaledString(graphics, "Tractor", this.sect1X + 66, box1Y + 6, 0.58f, -1906448);
        this.drawScaledString(graphics, "Agricol", this.sect1X + 66, box1Y + 14, 0.58f, -1906448);
        this.drawScaledString(graphics, "Status:", this.sect1X + 66, box1Y + 26, 0.5f, -7035976);
        this.drawScaledString(graphics, ClientAccess.hasTractor ? "ACTIV" : "INACTIV", this.sect1X + 66, box1Y + 34, 0.58f, ClientAccess.hasTractor ? -13315175 : -495247);
        int btnW = 60;
        int btnX = this.sect1X + (this.sect1W - btnW) / 2;
        int btnY = box1Y + 58;
        String btnLabel = ClientAccess.hasTractor ? "Despawn" : "Spawn";
        int btnColor = ClientAccess.hasTractor ? -10871272 : -13805017;
        this.drawButton(graphics, btnX, btnY, btnW, 16, btnLabel, btnColor, mouseX, mouseY);
        int box2Y = sectY + 94;
        int box2H = 58;
        graphics.fill(this.sect1X, box2Y, this.sect1X + this.sect1W, box2Y + box2H, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.sect1X, box2Y, this.sect1W, box2H, 0xDFFFFFF);
        graphics.fill(this.sect1X, box2Y, this.sect1X + 3, box2Y + box2H, -680437);
        int engine = EconomyConfig.getFarmerEngineStageForLevel(level);
        int wheel = EconomyConfig.getFarmerWheelStageForLevel(level);
        String vType = EconomyConfig.getFarmerVehicleTypeForLevel(level);
        Object displayName = vType.contains(":") ? vType.split(":")[1] : vType;
        displayName = ((String)displayName).substring(0, 1).toUpperCase() + ((String)displayName).substring(1);
        String string = motorText = engine == 2 ? "Gold Large" : "Iron Large";
        String wheelText = wheel == 3 ? "Stage 3" : (wheel == 2 ? "Stage 2" : "Stage 1");
        this.drawScaledString(graphics, "Statistici Tractor (Lvl " + level + "):", this.sect1X + 10, box2Y + 4, 0.58f, -680437);
        this.drawScaledString(graphics, "Model: \u00a7b" + (String)displayName, this.sect1X + 10, box2Y + 16, 0.5f, -1);
        this.drawScaledString(graphics, "Motor: \u00a7a" + motorText, this.sect1X + 10, box2Y + 28, 0.5f, -1);
        this.drawScaledString(graphics, "Roti: \u00a7e" + wheelText, this.sect1X + 10, box2Y + 40, 0.5f, -1);
        this.drawScaledString(graphics, "Utilaje", this.sect2X, sectY, 0.65f, -7035976);
        int boxHeight = 36;
        int uBox1Y = sectY + 14;
        int uBox2Y = sectY + 63;
        int uBox3Y = sectY + 112;
        this.drawScaledString(graphics, "Semanatoare", this.sect2X + 5, uBox1Y - 9, 0.5f, -15681151);
        graphics.fill(this.sect2X, uBox1Y, this.sect2X + this.sect2W, uBox1Y + boxHeight, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.sect2X, uBox1Y, this.sect2W, boxHeight, 0xDFFFFFF);
        if (this.dummySeederPlant != null) {
            this.renderVehiclePreview(graphics, this.sect2X + 25, uBox1Y + 25, 10, 202.5f, -10.0f, this.dummySeederPlant);
        }
        String m1Label = ClientAccess.hasSeederPlant ? "Despawn" : "Spawn";
        int m1Color = ClientAccess.hasSeederPlant ? -10871272 : -13726889;
        this.drawButton(graphics, this.btnSpawn1X, uBox1Y + 10, this.btnSpawn1W, 16, m1Label, m1Color, mouseX, mouseY);
        this.drawScaledString(graphics, "Culegator", this.sect2X + 5, uBox2Y - 9, 0.5f, -1096636);
        graphics.fill(this.sect2X, uBox2Y, this.sect2X + this.sect2W, uBox2Y + boxHeight, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.sect2X, uBox2Y, this.sect2W, boxHeight, 0xDFFFFFF);
        if (this.dummySeederHarvest != null) {
            this.renderVehiclePreview(graphics, this.sect2X + 25, uBox2Y + 25, 10, 202.5f, -10.0f, this.dummySeederHarvest);
        }
        String m2Label = ClientAccess.hasSeederHarvest ? "Despawn" : "Spawn";
        int m2Color = ClientAccess.hasSeederHarvest ? -10871272 : -5103070;
        this.drawButton(graphics, this.btnSpawn2X, uBox2Y + 10, this.btnSpawn2W, 16, m2Label, m2Color, mouseX, mouseY);
        this.drawScaledString(graphics, "Fertilizator", this.sect2X + 5, uBox3Y - 9, 0.5f, -278748);
        graphics.fill(this.sect2X, uBox3Y, this.sect2X + this.sect2W, uBox3Y + boxHeight, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.sect2X, uBox3Y, this.sect2W, boxHeight, 0xDFFFFFF);
        if (this.dummyFertilizer != null) {
            this.renderVehiclePreview(graphics, this.sect2X + 25, uBox3Y + 25, 10, 202.5f, -10.0f, this.dummyFertilizer);
        }
        String m3Label = ClientAccess.hasFertilizer ? "Despawn" : "Spawn";
        int m3Color = ClientAccess.hasFertilizer ? -10871272 : -2448096;
        this.drawButton(graphics, this.btnSpawn3X, uBox3Y + 10, this.btnSpawn3W, 16, m3Label, m3Color, mouseX, mouseY);
        int teamBtnW = 120;
        int teamBtnH = 16;
        int teamBtnX = this.x + (this.guiWidth - teamBtnW) / 2;
        int teamBtnY = this.y + adjustedGuiHeight - 22;
        this.drawButton(graphics, teamBtnX, teamBtnY, teamBtnW, teamBtnH, "Echipa & Terenuri", -13726889, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int sectY = this.y + 62;
        int adjustedGuiHeight = 240;
        int teamBtnW = 120;
        int teamBtnH = 16;
        int teamBtnX = this.x + (this.guiWidth - teamBtnW) / 2;
        int teamBtnY = this.y + adjustedGuiHeight - 22;
        if (button == 0) {
            if (this.checkHover(teamBtnX, teamBtnY, teamBtnW, teamBtnH, mouseX, mouseY)) {
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestTeamSync());
                if (this.minecraft != null) {
                    this.minecraft.setScreen((Screen)new FarmerTeamScreen(this));
                }
                return true;
            }
            int closeBtnSize = 18;
            int closeBtnX = this.x + this.guiWidth - 12 - closeBtnSize;
            int closeBtnY = this.y + (40 - closeBtnSize) / 2;
            if (mouseX >= (double)closeBtnX && mouseX <= (double)(closeBtnX + closeBtnSize) && mouseY >= (double)closeBtnY && mouseY <= (double)(closeBtnY + closeBtnSize)) {
                this.playClickSound();
                this.onClose();
                return true;
            }
            int btnW = 60;
            int btnX = this.sect1X + (this.sect1W - btnW) / 2;
            int btnY = sectY + 10 + 58;
            if (this.checkHover(btnX, btnY, btnW, 16, mouseX, mouseY)) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestSpawn("TRACTOR", "", ClientAccess.hasTractor));
                return true;
            }
            int uBox1Y = sectY + 14;
            int uBox2Y = sectY + 63;
            int uBox3Y = sectY + 112;
            if (this.checkHover(this.btnSpawn1X, uBox1Y + 10, this.btnSpawn1W, 16, mouseX, mouseY)) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestSpawn("SEEDER", "PLANT", ClientAccess.hasSeederPlant));
                return true;
            }
            if (this.checkHover(this.btnSpawn2X, uBox2Y + 10, this.btnSpawn2W, 16, mouseX, mouseY)) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestSpawn("SEEDER", "HARVEST", ClientAccess.hasSeederHarvest));
                return true;
            }
            if (this.checkHover(this.btnSpawn3X, uBox3Y + 10, this.btnSpawn3W, 16, mouseX, mouseY)) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestSpawn("FERTILIZER", "", ClientAccess.hasFertilizer));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public void removed() {
        if (this.dummyTractor != null) {
            this.dummyTractor.discard();
            this.dummyTractor = null;
        }
        if (this.dummySeederPlant != null) {
            this.dummySeederPlant.discard();
            this.dummySeederPlant = null;
        }
        if (this.dummySeederHarvest != null) {
            this.dummySeederHarvest.discard();
            this.dummySeederHarvest = null;
        }
        if (this.dummyFertilizer != null) {
            this.dummyFertilizer.discard();
            this.dummyFertilizer = null;
        }
        super.removed();
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawRadialGlow(GuiGraphics gui, float cx, float cy, float radius, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 24;
        for (int i = 0; i <= steps; ++i) {
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aT = (float)(colorTop >> 24 & 0xFF) / 255.0f;
        float rT = (float)(colorTop >> 16 & 0xFF) / 255.0f;
        float gT = (float)(colorTop >> 8 & 0xFF) / 255.0f;
        float bT = (float)(colorTop & 0xFF) / 255.0f;
        float aB = (float)(colorBottom >> 24 & 0xFF) / 255.0f;
        float rB = (float)(colorBottom >> 16 & 0xFF) / 255.0f;
        float gB = (float)(colorBottom >> 8 & 0xFF) / 255.0f;
        float bB = (float)(colorBottom & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientHorizontal(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorLeft, int colorRight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aL = (float)(colorLeft >> 24 & 0xFF) / 255.0f;
        float rL = (float)(colorLeft >> 16 & 0xFF) / 255.0f;
        float gL = (float)(colorLeft >> 8 & 0xFF) / 255.0f;
        float bL = (float)(colorLeft & 0xFF) / 255.0f;
        float aR = (float)(colorRight >> 24 & 0xFF) / 255.0f;
        float rR = (float)(colorRight >> 16 & 0xFF) / 255.0f;
        float gR = (float)(colorRight >> 8 & 0xFF) / 255.0f;
        float bR = (float)(colorRight & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rR, gR, bR, aR).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rR, gR, bR, aR).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void drawIcon(GuiGraphics gui, ResourceLocation loc, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(loc, x, y, 0.0f, 0.0f, size, size, size, size);
        RenderSystem.disableBlend();
    }

    private void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String label, int color, int mx, int my) {
        boolean hover = this.checkHover(bx, by, bw, bh, mx, my);
        int startCol = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        int endCol = hover ? color | 0x333333 : color & Integer.MAX_VALUE | 0x50000000;
        this.fillGradientHorizontal(graphics, bx, by, bx + bw, by + bh, startCol, endCol);
        this.renderThinBorder(graphics, bx, by, bw, bh, hover ? -1 : 0x40FFFFFF);
        float btnScale = 0.52f;
        float btnTextY = (float)by + ((float)bh - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(graphics, label, bx + bw / 2, (int)btnTextY, btnScale, -1);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color) {
        gui.pose().pushPose();
        int width = (int)((float)this.font.width(text) * scale);
        gui.pose().translate((float)cx - (float)width / 2.0f, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void renderVehiclePreview(GuiGraphics graphics, int x, int y, int scale, float yaw, float pitch, Entity entity) {
        PoseStack posestack = graphics.pose();
        posestack.pushPose();
        posestack.translate((double)x, (double)y, 50.0);
        this.previewMatrix.identity().scaling((float)scale, (float)scale, (float)(-scale));
        posestack.mulPoseMatrix(this.previewMatrix);
        this.previewRotation.identity().rotateZ((float)Math.PI).rotateX(pitch * ((float)Math.PI / 180)).rotateY(yaw * ((float)Math.PI / 180));
        posestack.mulPose(this.previewRotation);
        RenderSystem.setShaderLights((Vector3f)new Vector3f(-0.2f, 1.0f, -0.7f), (Vector3f)new Vector3f(0.2f, 1.0f, 0.7f));
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher entityrenderdispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        entityrenderdispatcher.setRenderShadow(false);
        MultiBufferSource.BufferSource buffersource = Minecraft.getInstance().renderBuffers().bufferSource();
        float yawRot = entity.getYRot();
        float pitchRot = entity.getXRot();
        entity.setYRot(0.0f);
        entity.setXRot(0.0f);
        entityrenderdispatcher.render(entity, 0.0, 0.0, 0.0, 0.0f, 1.0f, posestack, (MultiBufferSource)buffersource, 0xF000F0);
        buffersource.endBatch();
        entityrenderdispatcher.setRenderShadow(true);
        entity.setYRot(yawRot);
        entity.setXRot(pitchRot);
        posestack.popPose();
        Lighting.setupFor3DItems();
    }

    private void playClickSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        }
    }
}

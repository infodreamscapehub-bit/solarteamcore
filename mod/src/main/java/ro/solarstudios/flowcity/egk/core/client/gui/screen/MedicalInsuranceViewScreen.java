package ro.solarstudios.flowcity.egk.core.client.gui.screen;

import com.egk.identity.client.EGKIdentityCardViewScreen;
import com.egk.identity.client.SkinHelper;
import com.egk.identity.helper.IdentityCardHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.core.client.idphoto.IdPhotoClientCache;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalInsuranceItem;

@OnlyIn(value=Dist.CLIENT)
public class MedicalInsuranceViewScreen
extends Screen {
    private static final float CARD_TEX_W = 1024.0f;
    private static final float CARD_TEX_H = 687.0f;
    private static final float VIRTUAL_TOTAL_H = 772.0f;
    private static final float FLIP_DURATION_SEC = 0.45f;
    private final String ownerUUID;
    private final String playerUsername;
    private final String ownerName;
    private final String lastName;
    private final String firstName;
    private final String series;
    private final String docNumber;
    private final String cnp;
    private final String gender;
    private final String birthDate;
    private final String bloodGroup;
    private final String address;
    private final String authority;
    private final String issueDate;
    private final String expiryDate;
    private final boolean hasIdPhoto;
    private final boolean activated;
    private final boolean expired;
    private final long daysRemaining;
    private boolean targetVerso = false;
    private float flipProgress = 0.0f;
    private float animStartFlip = 0.0f;
    private float animTargetFlip = 0.0f;
    private float animElapsedSec = 0.45f;
    private int flipDirection = 1;
    private long lastFrameNanos = 0L;
    private boolean isDraggingCard = false;
    private double dragStartMouseX = 0.0;
    private float dragStartFlip = 0.0f;
    private double maxDragDistance = 0.0;
    private float parallaxX = 0.0f;
    private float parallaxY = 0.0f;
    private MedActionButton flipButton;

    public MedicalInsuranceViewScreen(ItemStack stack) {
        super((Component)Component.literal((String)"Asigurare Medicala EGK"));
        CompoundTag tag = stack != null ? stack.getTag() : null;
        LocalDate today = MedicalInsuranceItem.currentDate();
        if (tag != null) {
            this.ownerUUID = tag.hasUUID("OwnerUUID") ? tag.getUUID("OwnerUUID").toString() : tag.getString("ownerUUID");
            this.playerUsername = tag.getString("PlayerUsername");
            this.ownerName = tag.getString("OwnerName");
            this.lastName = IdentityCardHelper.normalizeLastName((String)tag.getString("LastName"), (String)this.ownerName);
            this.firstName = IdentityCardHelper.normalizeFirstName((String)tag.getString("FirstName"), (String)this.ownerName);
            this.series = !tag.getString("Series").isEmpty() ? tag.getString("Series").toUpperCase(Locale.ROOT) : "AS";
            this.docNumber = !tag.getString("DocNumber").isEmpty() ? tag.getString("DocNumber") : "000001";
            this.cnp = !tag.getString("CNP").isEmpty() ? tag.getString("CNP") : "-";
            String rawGender = tag.getString("Gender").trim().toUpperCase(Locale.ROOT);
            this.gender = rawGender.isEmpty() ? "M" : rawGender;
            this.birthDate = !tag.getString("BirthDate").isEmpty() ? IdentityCardHelper.normalizeDate((String)tag.getString("BirthDate"), (String)"22.11.2002") : "-";
            this.bloodGroup = !tag.getString("BloodGroup").isEmpty() ? tag.getString("BloodGroup") : "-";
            this.address = !tag.getString("Address").isEmpty() ? tag.getString("Address") : "Str. Republicii Nr. 24, Sector 1";
            this.authority = !tag.getString("PolicyAuthority").isEmpty() ? tag.getString("PolicyAuthority") : "CNAS EGK DIRECTIA MEDICALA";
            this.activated = tag.getBoolean("Activated");
            this.issueDate = this.activated && !tag.getString("IssueDate").isEmpty() ? tag.getString("IssueDate") : "-";
            LocalDate resolvedExp = MedicalInsuranceItem.resolveExpiryDate(stack);
            this.expiryDate = resolvedExp != null ? resolvedExp.format(MedicalInsuranceItem.DATE_FORMATTER) : (this.activated ? tag.getString("ExpiryDate") : "-");
            this.hasIdPhoto = tag.getBoolean("HasIdPhoto");
            this.expired = this.activated && MedicalInsuranceItem.isExpired(stack, today);
            this.daysRemaining = this.activated && !this.expired ? MedicalInsuranceItem.daysRemaining(stack, today) : 0L;
        } else {
            this.ownerUUID = "";
            this.playerUsername = "";
            this.ownerName = "EGK CETATEAN";
            this.lastName = "EGK";
            this.firstName = "CETATEAN";
            this.series = "AS";
            this.docNumber = "000001";
            this.cnp = "-";
            this.gender = "M";
            this.birthDate = "-";
            this.bloodGroup = "-";
            this.address = "Str. Republicii Nr. 24, Sector 1";
            this.authority = "CNAS EGK DIRECTIA MEDICALA";
            this.activated = false;
            this.issueDate = "-";
            this.expiryDate = "-";
            this.hasIdPhoto = false;
            this.expired = false;
            this.daysRemaining = 0L;
        }
    }

    private float computeUiScale() {
        float availW = Math.max(180.0f, (float)this.width - 36.0f);
        float availH = Math.max(130.0f, (float)this.height - 24.0f);
        float scale = Math.min(availW / 1024.0f, availH / 772.0f);
        return Math.min(scale, 0.54f);
    }

    private void startFlipTo(boolean verso, boolean playSound) {
        Minecraft mc;
        this.targetVerso = verso;
        this.animStartFlip = this.flipProgress;
        this.animTargetFlip = verso ? 1.0f : 0.0f;
        this.flipDirection = this.animTargetFlip >= this.animStartFlip ? 1 : -1;
        float dist = Math.abs(this.animTargetFlip - this.animStartFlip);
        this.animElapsedSec = (1.0f - Mth.clamp((float)dist, (float)0.05f, (float)1.0f)) * 0.45f;
        if (this.flipButton != null) {
            this.flipButton.setMessage((Component)Component.literal((String)(this.targetVerso ? "Arata Fata [Recto \u2022 F]" : "Intoarce Cardul [Verso \u2022 F]")));
        }
        if (playSound && (mc = Minecraft.getInstance()).getSoundManager() != null) {
            mc.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.BOOK_PAGE_TURN, (float)(verso ? 1.16f : 0.96f), (float)0.72f));
        }
    }

    private void toggleFlip() {
        this.startFlipTo(!this.targetVerso, true);
    }

    private static float evaluateFlipCurve(float u) {
        if (u <= 0.0f) {
            return 0.0f;
        }
        if (u >= 1.0f) {
            return 1.0f;
        }
        if (u < 0.45f) {
            float t = u / 0.45f;
            return 0.5f * t * t * (3.0f - 2.0f * t);
        }
        float t = (u - 0.45f) / 0.55f;
        float inv = 1.0f - t;
        float settle = (float)Math.sin((double)t * Math.PI * (double)1.65f) * inv * inv * 0.055f;
        return 0.5f + 0.5f * (1.0f - inv * inv * inv) + settle;
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        float uiScale = this.computeUiScale();
        float totalH = 772.0f * uiScale;
        float topY = ((float)this.height - totalH) * 0.5f;
        float cardH = 687.0f * uiScale;
        int btnY = Math.round(topY + cardH + Math.max(6.0f, 20.0f * uiScale));
        int btnH = Mth.clamp((int)Math.round(48.0f * uiScale), (int)16, (int)24);
        if (btnY + btnH > this.height - 4) {
            btnY = this.height - btnH - 4;
        }
        int closeW = Mth.clamp((int)Math.round(250.0f * uiScale), (int)84, (int)136);
        int flipW = Mth.clamp((int)Math.round(350.0f * uiScale), (int)116, (int)184);
        int gap = Mth.clamp((int)Math.round(28.0f * uiScale), (int)8, (int)16);
        int startX = (this.width - (closeW + gap + flipW)) / 2;
        this.addRenderableWidget((GuiEventListener)new MedActionButton(startX, btnY, closeW, btnH, (Component)Component.literal((String)"Inchide [ESC]"), -13058568, () -> ((MedicalInsuranceViewScreen)this).onClose()));
        this.flipButton = new MedActionButton(startX + closeW + gap, btnY, flipW, btnH, (Component)Component.literal((String)(this.targetVerso ? "Arata Fata [Recto \u2022 F]" : "Intoarce Cardul [Verso \u2022 F]")), -340971, this::toggleFlip);
        this.addRenderableWidget((GuiEventListener)this.flipButton);
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        guiGraphics.fill(0, 0, this.width, this.height, -1878651622);
        long nowNanos = System.nanoTime();
        if (this.lastFrameNanos == 0L) {
            this.lastFrameNanos = nowNanos;
        }
        float dt = Mth.clamp((float)((float)(nowNanos - this.lastFrameNanos) / 1.0E9f), (float)0.0f, (float)0.1f);
        this.lastFrameNanos = nowNanos;
        if (!this.isDraggingCard) {
            if (this.animElapsedSec < 0.45f) {
                this.animElapsedSec = Math.min(0.45f, this.animElapsedSec + dt);
                float u = this.animElapsedSec / 0.45f;
                float curved = MedicalInsuranceViewScreen.evaluateFlipCurve(u);
                this.flipProgress = this.animStartFlip + (this.animTargetFlip - this.animStartFlip) * curved;
            } else {
                this.flipProgress = this.animTargetFlip;
            }
        }
        float uiScale = this.computeUiScale();
        float totalH = 772.0f * uiScale;
        float baseCardTopY = ((float)this.height - totalH) * 0.5f;
        float baseCardCenterX = (float)this.width * 0.5f;
        float baseCardCenterY = baseCardTopY + 687.0f * uiScale * 0.5f;
        float rawNormX = Mth.clamp((float)(((float)mouseX - baseCardCenterX) / (512.0f * uiScale)), (float)-1.0f, (float)1.0f);
        float rawNormY = Mth.clamp((float)(((float)mouseY - baseCardCenterY) / (343.5f * uiScale)), (float)-1.0f, (float)1.0f);
        float parallaxLerp = Mth.clamp((float)(dt * 10.0f), (float)0.0f, (float)1.0f);
        this.parallaxX += (rawNormX - this.parallaxX) * parallaxLerp;
        this.parallaxY += (rawNormY - this.parallaxY) * parallaxLerp;
        double angleRad = (double)this.flipProgress * Math.PI;
        float cosAngle = (float)Math.cos(angleRad);
        float sinAngle = (float)Math.abs(Math.sin(angleRad));
        boolean showVersoFace = cosAngle < 0.0f;
        float horizScale = Math.max(0.018f, Math.abs(cosAngle));
        float liftZoom = 1.0f + 0.085f * sinAngle;
        float activeUiScale = uiScale * liftZoom;
        float cardCenterX = baseCardCenterX + this.parallaxX * 4.5f * uiScale;
        float cardTopY = baseCardTopY - 8.5f * sinAngle * uiScale + this.parallaxY * 3.0f * uiScale;
        int shadowHalfW = Math.round(499.712f * activeUiScale * horizScale + 6.0f * sinAngle * uiScale);
        int shadowCenterX = Math.round(baseCardCenterX - this.parallaxX * 6.0f * uiScale);
        int shadowTop = Math.round(baseCardTopY + (10.0f + 12.0f * sinAngle - this.parallaxY * 4.0f) * uiScale);
        int shadowBot = Math.round((float)shadowTop + 687.0f * activeUiScale);
        int shadowAlpha = Math.round(96.0f - 32.0f * sinAngle);
        int outerShadowAlpha = Math.round(48.0f - 16.0f * sinAngle);
        guiGraphics.fill(shadowCenterX - shadowHalfW - 4, shadowTop - 3, shadowCenterX + shadowHalfW + 4, shadowBot + 4, outerShadowAlpha << 24);
        guiGraphics.fill(shadowCenterX - shadowHalfW, shadowTop, shadowCenterX + shadowHalfW, shadowBot, shadowAlpha << 24);
        if (sinAngle > 0.06f) {
            this.renderCard3dEdge(guiGraphics, cardCenterX, cardTopY, activeUiScale, horizScale, sinAngle, cosAngle * (float)this.flipDirection);
        }
        UUID uuid = this.parseOwnerUuid();
        ResourceLocation skinLoc = SkinHelper.getSkin((UUID)uuid, (String)this.playerUsername, (String)this.ownerName);
        boolean isSlim = SkinHelper.isSlim((UUID)uuid, (String)this.playerUsername, (String)this.ownerName);
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(cardCenterX, cardTopY, 0.0f);
        pose.scale(activeUiScale * horizScale, activeUiScale, 1.0f);
        pose.translate(-512.0f, 0.0f, 0.0f);
        float shade = 0.76f + 0.24f * horizScale;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor((float)shade, (float)shade, (float)shade, (float)1.0f);
        if (!showVersoFace) {
            this.renderRectoFace(guiGraphics, uuid, skinLoc, isSlim, cardCenterX, cardTopY, activeUiScale, horizScale, shade);
        } else {
            this.renderVersoFace(guiGraphics);
        }
        this.renderSpecularGloss(guiGraphics, cardCenterX, cardTopY, activeUiScale, horizScale, sinAngle, showVersoFace);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        pose.popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private UUID parseOwnerUuid() {
        if (this.ownerUUID == null || this.ownerUUID.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(this.ownerUUID);
        }
        catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private void renderCard3dEdge(GuiGraphics guiGraphics, float cardCenterX, float cardTopY, float activeUiScale, float horizScale, float sinAngle, float signedCos) {
        int edgePx = Math.max(2, Math.round(22.0f * sinAngle * activeUiScale));
        int halfCardW = Math.round(512.0f * activeUiScale * horizScale);
        int edgeX1 = signedCos >= 0.0f ? Math.round(cardCenterX) + halfCardW - 1 : Math.round(cardCenterX) - halfCardW - edgePx + 1;
        int edgeX2 = edgeX1 + edgePx;
        int topY = Math.round(cardTopY + 14.0f * activeUiScale);
        int headerBotY = Math.round(cardTopY + 118.0f * activeUiScale);
        int footTopY = Math.round(cardTopY + 566.0f * activeUiScale);
        int botY = Math.round(cardTopY + 673.0f * activeUiScale);
        guiGraphics.fill(edgeX1, topY, edgeX2, headerBotY, -15315300);
        guiGraphics.fill(edgeX1, headerBotY, edgeX2, footTopY, -3418655);
        guiGraphics.fill(edgeX1, footTopY, edgeX2, botY, -15315300);
        int midX = (edgeX1 + edgeX2) / 2;
        guiGraphics.fill(midX, topY, Math.min(edgeX2, midX + 2), botY, 0x66FFFFFF);
    }

    private void renderSpecularGloss(GuiGraphics guiGraphics, float cardCenterX, float cardTopY, float activeUiScale, float horizScale, float sinAngle, boolean isVerso) {
        if (horizScale <= 0.05f) {
            return;
        }
        MedicalInsuranceViewScreen.enableCardScissor(guiGraphics, cardCenterX, cardTopY, activeUiScale, horizScale, 14.0f, 10.0f, 1010.0f, 677.0f);
        float flipSweep = this.flipProgress * 2.0f;
        if (flipSweep > 1.0f) {
            flipSweep = 2.0f - flipSweep;
        }
        float sweepCenter = 180.0f + flipSweep * 664.0f + this.parallaxX * 220.0f - this.parallaxY * 60.0f;
        int flipBoost = Math.round(sinAngle * 72.0f);
        int parallaxBoost = Math.round((Math.abs(this.parallaxX) + Math.abs(this.parallaxY)) * 14.0f);
        int coreAlpha = Mth.clamp((int)(16 + flipBoost + parallaxBoost), (int)14, (int)92);
        int wingAlpha = coreAlpha / 2;
        int coreCol = coreAlpha << 24 | 0xFFFFFF;
        int wingCol = wingAlpha << 24 | 0xBAE6FD;
        int strips = 14;
        float stripH = 687.0f / (float)strips;
        for (int i = 0; i < strips; ++i) {
            int y1 = Math.round((float)i * stripH);
            int y2 = Math.round((float)(i + 1) * stripH);
            float slantOffset = ((float)i - (float)strips * 0.5f) * 18.0f * (isVerso ? -1.0f : 1.0f);
            int cx = Math.round(sweepCenter + slantOffset);
            guiGraphics.fill(cx - 110, y1, cx - 38, y2, wingCol);
            guiGraphics.fill(cx - 38, y1, cx + 38, y2, coreCol);
            guiGraphics.fill(cx + 38, y1, cx + 110, y2, wingCol);
        }
        guiGraphics.flush();
        guiGraphics.disableScissor();
    }

    private void drawMedicalCardShell(GuiGraphics g) {
        g.fill(6, 6, 1018, 681, -15380578);
        g.fill(12, 12, 1012, 675, -13058568);
        g.fillGradient(16, 16, 1008, 671, -722692, -1839882);
        g.fillGradient(16, 16, 1008, 118, -15115083, -15579763);
        g.fill(16, 118, 1008, 124, -13058568);
        g.fill(44, 30, 116, 102, 0x22FFFFFF);
        g.fill(70, 38, 90, 94, -1);
        g.fill(52, 56, 108, 76, -1);
        g.fillGradient(16, 566, 1008, 671, -15247960, -15844742);
        g.fill(16, 562, 1008, 566, -10443270);
        MedicalInsuranceViewScreen.drawEcgWaveform(g, 46, 616, 932, -1050881);
    }

    private static void drawEcgWaveform(GuiGraphics g, int startX, int baseY, int width, int color) {
        int[][] segs;
        int mid = startX + width / 2;
        g.fill(startX, baseY - 2, mid - 95, baseY + 2, color);
        g.fill(mid + 95, baseY - 2, startX + width, baseY + 2, color);
        for (int[] s : segs = new int[][]{{-95, 0, -75, -14}, {-75, -14, -55, 0}, {-55, 0, -38, 16}, {-38, 16, -16, -34}, {-16, -34, 8, 30}, {8, 30, 32, -20}, {32, -20, 52, 0}, {52, 0, 74, -12}, {74, -12, 95, 0}}) {
            MedicalInsuranceViewScreen.drawThickSegment(g, mid + s[0], baseY + s[1], mid + s[2], baseY + s[3], color);
        }
    }

    private static void drawThickSegment(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            g.fill(x0 - 2, y0 - 2, x0 + 2, y0 + 2, color);
            return;
        }
        for (int i = 0; i <= steps; ++i) {
            int x = Math.round((float)x0 + (float)(x1 - x0) * ((float)i / (float)steps));
            int y = Math.round((float)y0 + (float)(y1 - y0) * ((float)i / (float)steps));
            g.fill(x - 2, y - 2, x + 2, y + 2, color);
        }
    }

    private void renderRectoFace(GuiGraphics guiGraphics, UUID ownerUuidParsed, ResourceLocation skinLoc, boolean isSlim, float cardCenterX, float cardTopY, float uiScale, float horizScale, float shade) {
        int statusColor;
        Object statusTxt;
        this.drawMedicalCardShell(guiGraphics);
        this.drawFittedString(guiGraphics, "REPUBLICA EGK  \u2022  CASA NATIONALA DE ASIGURARI DE SANATATE", 136.0f, 32.0f, 1.75f, 830.0f, -4528387, false);
        this.drawFittedString(guiGraphics, "CARD DE ASIGURARE MEDICALA", 136.0f, 62.0f, 3.1f, 830.0f, -1, true);
        float headYawOffset = 3.0f + this.parallaxX * 7.5f;
        float headPitchOffset = this.parallaxY * 4.5f;
        guiGraphics.fill(36, 148, 312, 520, -7035976);
        guiGraphics.fill(40, 152, 308, 516, -2299917);
        if (horizScale > 0.08f) {
            IdPhotoClientCache.CachedPortrait studioPhoto;
            MedicalInsuranceViewScreen.enableCardScissor(guiGraphics, cardCenterX, cardTopY, uiScale, horizScale, 40.0f, 152.0f, 308.0f, 516.0f);
            IdPhotoClientCache.CachedPortrait cachedPortrait = studioPhoto = this.hasIdPhoto && ownerUuidParsed != null ? IdPhotoClientCache.getOrRequest(ownerUuidParsed) : null;
            if (studioPhoto != null) {
                RenderSystem.setShaderColor((float)shade, (float)shade, (float)shade, (float)1.0f);
                guiGraphics.blit(studioPhoto.location(), 40, 152, 268, 364, 0.0f, 0.0f, studioPhoto.width(), studioPhoto.height(), studioPhoto.width(), studioPhoto.height());
            } else {
                EGKIdentityCardViewScreen.renderPlayerBust((GuiGraphics)guiGraphics, (ResourceLocation)skinLoc, (boolean)isSlim, (int)40, (int)152, (int)268, (int)364, (boolean)false, (float)uiScale, (float)headYawOffset, (float)headPitchOffset);
            }
            guiGraphics.flush();
            guiGraphics.disableScissor();
        }
        int labelColor = -12102295;
        int valueColor = -15788246;
        float col1X = 346.0f;
        float col2X = 670.0f;
        float fullMaxW = 630.0f;
        float col1MaxW = 304.0f;
        float col2MaxW = 290.0f;
        this.drawFittedString(guiGraphics, "SERIA " + this.series + "   NR. " + this.docNumber, col1X, 148.0f, 2.0f, 340.0f, -14856488, false);
        this.drawFittedString(guiGraphics, "CEAS \u2022 ROU", 844.0f, 150.0f, 1.65f, 130.0f, -14796150, false);
        this.drawFittedString(guiGraphics, "1. Nume / Surname:", col1X, 186.0f, 1.45f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, this.lastName, col1X, 206.0f, 2.15f, fullMaxW, valueColor, false);
        this.drawFittedString(guiGraphics, "2. Prenume / Given names:", col1X, 248.0f, 1.45f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, this.firstName, col1X, 268.0f, 2.15f, fullMaxW, valueColor, false);
        this.drawFittedString(guiGraphics, "3. Sex:", col1X, 312.0f, 1.45f, 140.0f, labelColor, false);
        this.drawFittedString(guiGraphics, this.gender, col1X, 332.0f, 2.05f, 140.0f, valueColor, false);
        this.drawFittedString(guiGraphics, "4. Data nasterii / Birth date:", 476.0f, 312.0f, 1.45f, 180.0f, labelColor, false);
        this.drawFittedString(guiGraphics, this.birthDate, 476.0f, 332.0f, 2.05f, 180.0f, valueColor, false);
        this.drawFittedString(guiGraphics, "5. Grupa sanguina:", col2X, 312.0f, 1.45f, col2MaxW, labelColor, false);
        guiGraphics.fill(670, 330, 772, 366, -2349530);
        this.drawCenteredFittedString(guiGraphics, this.bloodGroup, 721.0f, 337.0f, 2.1f, 90.0f, -1, false);
        this.drawFittedString(guiGraphics, "6. CNP / Personal ID No.:", col1X, 380.0f, 1.45f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, this.cnp, col1X, 400.0f, 2.15f, fullMaxW, -15783614, false);
        this.drawFittedString(guiGraphics, "7. Valabilitate (30 zile):", col1X, 446.0f, 1.45f, col1MaxW, labelColor, false);
        String validityLine = this.activated ? this.issueDate + " - " + this.expiryDate : "In asteptare (la ridicare)";
        this.drawFittedString(guiGraphics, validityLine, col1X, 466.0f, 1.95f, col1MaxW, this.expired ? -2349530 : valueColor, false);
        this.drawFittedString(guiGraphics, "Statut polita:", col2X, 446.0f, 1.45f, col2MaxW, labelColor, false);
        if (!this.activated) {
            statusTxt = "NEACTIVAT";
            statusColor = -2525434;
        } else if (this.expired) {
            statusTxt = "EXPIRAT";
            statusColor = -2349530;
        } else {
            String daysTxt = this.daysRemaining == 1L ? "1 zi" : this.daysRemaining + " zile";
            statusTxt = "ACTIV (" + daysTxt + ")";
            statusColor = -15368131;
        }
        this.drawFittedString(guiGraphics, (String)statusTxt, col2X, 466.0f, 1.95f, col2MaxW, statusColor, false);
        if (this.expired) {
            int sx1 = 776;
            int sy1 = 166;
            int sx2 = 984;
            int sy2 = 224;
            guiGraphics.fill(sx1 - 3, sy1 - 3, sx2 + 3, sy2 + 3, -862381285);
            guiGraphics.fill(sx1, sy1, sx2, sy2, -421779930);
            guiGraphics.fill(sx1 + 3, sy1 + 3, sx2 - 3, sy2 - 3, -864084707);
            this.drawCenteredFittedString(guiGraphics, "EXPIRAT", (float)(sx1 + sx2) * 0.5f, (float)sy1 + 17.0f, 3.0f, 182.0f, -1, false);
        }
        this.drawCenteredFittedString(guiGraphics, "PERMITE ACCESUL LA SERVICII MEDICALE DECONTATE", 512.0f, 646.0f, 1.75f, 920.0f, -4528387, false);
    }

    private void renderVersoFace(GuiGraphics guiGraphics) {
        String versoStatus;
        this.drawMedicalCardShell(guiGraphics);
        this.drawFittedString(guiGraphics, "CNAS EGK  \u2022  VERSO ASIGURARE MEDICALA", 136.0f, 32.0f, 1.75f, 830.0f, -4528387, false);
        this.drawFittedString(guiGraphics, "DETALII POLITA & DECONTARE", 136.0f, 62.0f, 2.9f, 830.0f, -1, true);
        int labelColor = -12102295;
        int valueColor = -15788246;
        float vTextX = 48.0f;
        float fullMaxW = 680.0f;
        this.drawFittedString(guiGraphics, "Domiciliu / Residence Address:", vTextX, 148.0f, 1.5f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, this.address, vTextX, 170.0f, 2.0f, fullMaxW, valueColor, false);
        this.drawFittedString(guiGraphics, "Autoritatea emitenta / Issuing authority:", vTextX, 224.0f, 1.5f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, this.authority, vTextX, 246.0f, 2.0f, fullMaxW, valueColor, false);
        this.drawFittedString(guiGraphics, "Data emiterii / Issue date:", vTextX, 300.0f, 1.5f, 320.0f, labelColor, false);
        this.drawFittedString(guiGraphics, this.issueDate, vTextX, 322.0f, 2.0f, 320.0f, valueColor, false);
        this.drawFittedString(guiGraphics, "Statut polita / Status:", 400.0f, 300.0f, 1.5f, 330.0f, labelColor, false);
        String string = !this.activated ? "NEACTIVATA - SE ACTIVEAZA LA RIDICARE" : (versoStatus = this.expired ? "EXPIRATA - NECESITA REINNOIRE" : "ACTIVA - SERVICII DECONTATE");
        int versoStatusCol = !this.activated ? -2525434 : (this.expired ? -2349530 : -15368131);
        this.drawFittedString(guiGraphics, versoStatus, 400.0f, 322.0f, 1.85f, 330.0f, versoStatusCol, false);
        this.drawFittedString(guiGraphics, "Servicii incluse / Coverage:", vTextX, 376.0f, 1.5f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, "Consultatii, interventii de urgenta, spitalizare si tratamente decontate.", vTextX, 398.0f, 1.75f, fullMaxW, -14800581, false);
        String shaSeed = !this.ownerUUID.isEmpty() ? this.ownerUUID : this.cnp + "-egk-" + this.docNumber;
        String shaDisplay = "SHA256: " + shaSeed.substring(0, Math.min(28, shaSeed.length())) + "...";
        this.drawFittedString(guiGraphics, "Semnatura electronica certificata / Digital Signature:", vTextX, 452.0f, 1.48f, fullMaxW, labelColor, false);
        this.drawFittedString(guiGraphics, shaDisplay, vTextX, 474.0f, 1.8f, fullMaxW, -13418155, false);
        guiGraphics.fill(768, 168, 976, 488, -2364674);
        guiGraphics.fill(774, 174, 970, 482, -1050881);
        guiGraphics.fill(854, 214, 890, 354, -14856488);
        guiGraphics.fill(802, 266, 942, 302, -14856488);
        this.drawCenteredFittedString(guiGraphics, this.series + "-" + this.docNumber, 872.0f, 392.0f, 2.0f, 180.0f, -14796150, false);
        this.drawCenteredFittedString(guiGraphics, "GRUPA: " + this.bloodGroup, 872.0f, 434.0f, 2.0f, 180.0f, -2349530, false);
        this.drawCenteredFittedString(guiGraphics, "DOCUMENT NOMINAL NETRANSFERABIL  \u2022  VALABIL 30 ZILE DE LA INTRAREA IN INVENTAR", 512.0f, 646.0f, 1.65f, 920.0f, -4528387, false);
    }

    private void drawFittedString(GuiGraphics guiGraphics, String text, float x, float y, float baseScale, float maxWidth, int color, boolean shadow) {
        float actualScale;
        if (text == null || text.isEmpty()) {
            return;
        }
        int rawW = Math.max(1, this.font.width(text));
        if ((float)rawW * (actualScale = baseScale) > maxWidth) {
            actualScale = maxWidth / (float)rawW;
        }
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0f);
        pose.scale(actualScale, actualScale, 1.0f);
        guiGraphics.drawString(this.font, text, 0, 0, color, shadow);
        pose.popPose();
    }

    private void drawCenteredFittedString(GuiGraphics guiGraphics, String text, float centerX, float y, float baseScale, float maxWidth, int color, boolean shadow) {
        float actualScale;
        if (text == null || text.isEmpty()) {
            return;
        }
        int rawW = Math.max(1, this.font.width(text));
        if ((float)rawW * (actualScale = baseScale) > maxWidth) {
            actualScale = maxWidth / (float)rawW;
        }
        float drawX = centerX - (float)rawW * actualScale * 0.5f;
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(drawX, y, 0.0f);
        pose.scale(actualScale, actualScale, 1.0f);
        guiGraphics.drawString(this.font, text, 0, 0, color, shadow);
        pose.popPose();
    }

    private static void enableCardScissor(GuiGraphics guiGraphics, float cardCenterX, float cardTopY, float uiScale, float horizScale, float vx1, float vy1, float vx2, float vy2) {
        int sx1 = Math.round(cardCenterX + (vx1 - 512.0f) * uiScale * horizScale);
        int sx2 = Math.round(cardCenterX + (vx2 - 512.0f) * uiScale * horizScale);
        int sy1 = Math.round(cardTopY + vy1 * uiScale);
        int sy2 = Math.round(cardTopY + vy2 * uiScale);
        guiGraphics.enableScissor(Math.min(sx1, sx2), Math.min(sy1, sy2), Math.max(sx1 + 1, sx2), Math.max(sy1 + 1, sy2));
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            float uiScale = this.computeUiScale();
            float totalH = 772.0f * uiScale;
            float cardTopY = ((float)this.height - totalH) * 0.5f;
            float cardW = 1024.0f * uiScale;
            float cardH = 687.0f * uiScale;
            float cardLeftX = ((float)this.width - cardW) * 0.5f;
            if (mouseX >= (double)cardLeftX && mouseX <= (double)(cardLeftX + cardW) && mouseY >= (double)cardTopY && mouseY <= (double)(cardTopY + cardH)) {
                this.isDraggingCard = true;
                this.dragStartMouseX = mouseX;
                this.dragStartFlip = Mth.clamp((float)this.flipProgress, (float)0.0f, (float)1.0f);
                this.maxDragDistance = 0.0;
                return true;
            }
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingCard && button == 0) {
            double dx = mouseX - this.dragStartMouseX;
            this.maxDragDistance = Math.max(this.maxDragDistance, Math.abs(dx));
            if (this.maxDragDistance > 5.0) {
                float uiScale = this.computeUiScale();
                float dragSpan = Math.max(80.0f, 1024.0f * uiScale * 0.55f);
                float progressDelta = (float)(Math.abs(dx) / (double)dragSpan);
                this.flipDirection = dx >= 0.0 ? 1 : -1;
                this.flipProgress = this.dragStartFlip < 0.5f ? Mth.clamp((float)(this.dragStartFlip + progressDelta), (float)0.0f, (float)1.0f) : Mth.clamp((float)(this.dragStartFlip - progressDelta), (float)0.0f, (float)1.0f);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.isDraggingCard && button == 0) {
            this.isDraggingCard = false;
            if (this.maxDragDistance <= 5.0) {
                this.toggleFlip();
            } else {
                boolean shouldFlip;
                boolean bl = shouldFlip = Math.abs(this.flipProgress - this.dragStartFlip) >= 0.22f;
                boolean nextTarget = shouldFlip ? this.dragStartFlip < 0.5f : this.dragStartFlip >= 0.5f;
                this.startFlipTo(nextTarget, shouldFlip);
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        if (keyCode == 256) {
            this.onClose();
            return true;
        }
        if (keyCode == 32 || keyCode == 70) {
            this.toggleFlip();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static final class MedActionButton
    extends AbstractButton {
        private final int accentColor;
        private final Runnable onPressAction;

        MedActionButton(int x, int y, int width, int height, Component message, int accentColor, Runnable onPressAction) {
            super(x, y, width, height, message);
            this.accentColor = accentColor;
            this.onPressAction = onPressAction;
        }

        public void onPress() {
            if (this.onPressAction != null) {
                this.onPressAction.run();
            }
        }

        protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.isHoveredOrFocused();
            int x1 = this.getX();
            int y1 = this.getY();
            int x2 = x1 + this.width;
            int y2 = y1 + this.height;
            int bgColor = hovered ? -199871122 : -351395254;
            int borderColor = hovered ? this.accentColor : this.accentColor & 0xFFFFFF | 0x99000000;
            guiGraphics.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, borderColor);
            guiGraphics.fill(x1, y1, x2, y2, bgColor);
            guiGraphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, 0x33FFFFFF);
            guiGraphics.fill(x1, y2 - 2, x2, y2, borderColor);
            Font font = Minecraft.getInstance().font;
            String label = this.getMessage().getString();
            int rawW = Math.max(1, font.width(label));
            float maxTextW = Math.max(20.0f, (float)this.width - 12.0f);
            float scale = Math.min(0.92f, maxTextW / (float)rawW);
            float drawX = (float)x1 + ((float)this.width - (float)rawW * scale) * 0.5f;
            float f = y1;
            float f2 = this.height;
            Objects.requireNonNull(font);
            float drawY = f + (f2 - 9.0f * scale) * 0.5f;
            PoseStack pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(drawX, drawY, 0.0f);
            pose.scale(scale, scale, 1.0f);
            guiGraphics.drawString(font, label, 0, 0, hovered ? -1 : -1906448, true);
            pose.popPose();
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}

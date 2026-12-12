package ro.solarstudios.flowcity.fvehicle.client.render.gui;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class ModernSpeedometerRenderer {
    private static float smoothedSpeed = 0.0f;
    private static float smoothedFuel = 1.0f;
    private static long lastFrameTime = 0L;
    private static int lastVehicleId = -1;
    public static final float DESIGN_WIDTH = 200.0f;
    public static final float DESIGN_HEIGHT = 110.0f;
    public static final float EXTENT_LEFT = 100.0f;
    public static final float EXTENT_RIGHT = 100.0f;
    public static final float EXTENT_TOP = 55.0f;
    public static final float EXTENT_BOTTOM = 55.0f;
    private static final float SPEEDO_CX = 20.6f;
    private static final float SPEEDO_CY = 13.24f;
    private static final float SPEEDO_R_OUT = 60.24f;
    private static final float SPEEDO_R_IN = 55.6f;
    private static final float SPEEDO_R_TICK = 51.6f;
    private static final float SPEEDO_R_NUM = 45.6f;
    private static final float SPEEDO_R_INNER_FRAME = 36.8f;
    private static final float SPEEDO_ANGLE_START = 158.85f;
    private static final float SPEEDO_ANGLE_SWEEP = 222.3f;
    private static final float[] SPEED_TICK_COS = new float[21];
    private static final float[] SPEED_TICK_SIN = new float[21];
    private static final float[] SPEED_TICK_DEG = new float[21];
    private static final float[][] MAIN_BEZEL_OUTER;
    private static final float[][] FUEL_POD_OUTER;
    private static final float[][] FUEL_BAR_SEGS;
    private static final int[] FUEL_SEG_COLORS;

    public static void render(GuiGraphics graphics, Minecraft mc, PoweredVehicleEntity vehicle, float centerX, float centerY, float scale) {
        boolean beaconsActive;
        float targetFuel;
        if (vehicle == null) {
            return;
        }
        float rawKph = (float)vehicle.getKilometersPreHour();
        float engineSpeed = Math.abs(vehicle.getSpeed());
        float targetSpeed = Math.max(rawKph, engineSpeed);
        if (!vehicle.requiresFuel()) {
            targetFuel = 1.0f;
        } else {
            float capacity = vehicle.getFuelCapacity();
            float currentFuel = vehicle.getCurrentFuel();
            targetFuel = capacity > 0.0f ? Mth.clamp((float)(currentFuel / capacity), (float)0.0f, (float)1.0f) : 1.0f;
        }
        long now = System.currentTimeMillis();
        if (vehicle.getId() != lastVehicleId || lastFrameTime == 0L || now - lastFrameTime > 1000L) {
            smoothedSpeed = targetSpeed;
            smoothedFuel = targetFuel;
            lastVehicleId = vehicle.getId();
            lastFrameTime = now;
        }
        float dt = (float)(now - lastFrameTime) / 1000.0f;
        lastFrameTime = now;
        dt = Mth.clamp((float)dt, (float)0.001f, (float)0.1f);
        smoothedSpeed += (targetSpeed - smoothedSpeed) * Math.min(1.0f, dt * 14.0f);
        smoothedFuel += (targetFuel - smoothedFuel) * Math.min(1.0f, dt * 5.0f);
        boolean lowFuel = vehicle.requiresFuel() && targetFuel < 0.15f;
        boolean lowFuelFlash = lowFuel && now / 400L % 2L == 0L;
        float vSpeed = vehicle.getSpeed();
        String gearLetter = "P";
        int gearColor = -7823168;
        if (vSpeed > 0.15f || rawKph > 0.8f) {
            gearLetter = "D";
            gearColor = -14326805;
        } else if (vSpeed < -0.15f) {
            gearLetter = "R";
            gearColor = -1096636;
        }
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, centerY, 0.0f);
        if (scale != 1.0f) {
            pose.scale(scale, scale, 1.0f);
        }
        Matrix4f matrix = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        ModernSpeedometerRenderer.renderConvexPolygon(buffer, matrix, MAIN_BEZEL_OUTER, 0.0f, 3.5f, -2012870646);
        ModernSpeedometerRenderer.renderConvexPolygon(buffer, matrix, FUEL_POD_OUTER, 0.0f, 3.5f, -2012870646);
        ModernSpeedometerRenderer.renderConvexPolygon(buffer, matrix, MAIN_BEZEL_OUTER, 0.0f, 0.0f, -14933976);
        ModernSpeedometerRenderer.renderConvexPolygon(buffer, matrix, FUEL_POD_OUTER, 0.0f, 0.0f, -15197406);
        float[][] mainInner = ModernSpeedometerRenderer.scalePolygon(MAIN_BEZEL_OUTER, 20.6f, 13.24f, 0.94f);
        float[][] fuelInner = ModernSpeedometerRenderer.scalePolygon(FUEL_POD_OUTER, -68.0f, 8.0f, 0.92f);
        ModernSpeedometerRenderer.renderBevelStrip(buffer, matrix, MAIN_BEZEL_OUTER, mainInner, -13353910, -14538700);
        ModernSpeedometerRenderer.renderBevelStrip(buffer, matrix, FUEL_POD_OUTER, fuelInner, -13880254, -14801874);
        ModernSpeedometerRenderer.renderConvexPolygon(buffer, matrix, mainInner, 0.0f, 0.0f, -15921388);
        ModernSpeedometerRenderer.renderConvexPolygon(buffer, matrix, fuelInner, 0.0f, 0.0f, -16052975);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -83.2f, -31.0f, -97.2f, -19.0f, 1.0f, -12958634);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -97.2f, -19.0f, -94.0f, 5.0f, 1.0f, -13485238);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -94.0f, 5.0f, -87.2f, 29.0f, 1.0f, -14011840);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -87.2f, 29.0f, -74.8f, 47.0f, 1.0f, -14407114);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -74.8f, 47.0f, -47.2f, 49.0f, 1.0f, -13880254);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -47.2f, 49.0f, -57.2f, 25.0f, 1.2f, -14011838);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, -57.2f, 25.0f, -35.2f, -25.8f, 1.2f, -13353392);
        int activeFuelSegs = Math.round(smoothedFuel * 8.0f);
        if (targetFuel > 0.01f && activeFuelSegs == 0) {
            activeFuelSegs = 1;
        }
        for (int i = 0; i < 8; ++i) {
            boolean isLit;
            float x1 = FUEL_BAR_SEGS[i][0];
            float y1 = FUEL_BAR_SEGS[i][1];
            float x2 = FUEL_BAR_SEGS[i][2];
            float y2 = FUEL_BAR_SEGS[i][3];
            boolean bl = isLit = i < activeFuelSegs;
            int segCol = isLit ? (i == 0 && lowFuel && !lowFuelFlash ? -11202287 : FUEL_SEG_COLORS[i]) : -14538700;
            ModernSpeedometerRenderer.renderSlantedBar(buffer, matrix, x1, y1, x2, y2, 2.2f, segCol);
        }
        ModernSpeedometerRenderer.renderFuelPumpIcon(buffer, matrix, -79.0f, -15.5f);
        float curSpeedClamped = Mth.clamp((float)smoothedSpeed, (float)0.0f, (float)205.0f);
        float curSpeedAngle = 158.85f + curSpeedClamped / 200.0f * 222.3f;
        float whiteEndAngle = 203.31001f;
        float blueEndAngle = 303.345f;
        float redEndAngle = 381.15002f;
        ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 55.6f, 158.85f, whiteEndAngle, -14276044);
        ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 55.6f, whiteEndAngle, blueEndAngle, -15457214);
        ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 55.6f, blueEndAngle, redEndAngle, -12708324);
        if (curSpeedAngle > 158.85f) {
            float fillWhiteEnd = Math.min(curSpeedAngle, whiteEndAngle);
            ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 55.6f, 158.85f, fillWhiteEnd, -1);
            if (curSpeedAngle > whiteEndAngle) {
                float fillBlueEnd = Math.min(curSpeedAngle, blueEndAngle);
                ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 55.6f, whiteEndAngle, fillBlueEnd, -14326805);
                ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 59.04f, whiteEndAngle, fillBlueEnd, -10443270);
            }
            if (curSpeedAngle > blueEndAngle) {
                float fillRedEnd = Math.min(curSpeedAngle, redEndAngle);
                ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 55.6f, blueEndAngle, fillRedEnd, -1096636);
                ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 60.24f, 59.04f, blueEndAngle, fillRedEnd, -495247);
            }
        }
        float beamRad = (float)Math.toRadians(curSpeedAngle);
        float beamCos = Mth.cos((float)beamRad);
        float beamSin = Mth.sin((float)beamRad);
        float bx1 = 20.6f + 53.1f * beamCos;
        float by1 = 13.24f + 53.1f * beamSin;
        float bx2 = 20.6f + 63.24f * beamCos;
        float by2 = 13.24f + 63.24f * beamSin;
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, bx1, by1, bx2, by2, 2.0f, -1);
        for (int i = 0; i <= 20; ++i) {
            float deg = SPEED_TICK_DEG[i];
            float cos = SPEED_TICK_COS[i];
            float sin = SPEED_TICK_SIN[i];
            boolean isMajor = i % 2 == 0;
            float rInner = isMajor ? 51.6f : 52.8f;
            float tickWidth = isMajor ? 1.6f : 1.0f;
            int tickCol = i * 10 >= 140 ? -1096636 : -1;
            ModernSpeedometerRenderer.renderThickLine(buffer, matrix, 20.6f + rInner * cos, 13.24f + rInner * sin, 20.6f + 55.6f * cos, 13.24f + 55.6f * sin, tickWidth, tickCol);
        }
        ModernSpeedometerRenderer.renderArcBand(buffer, matrix, 20.6f, 13.24f, 38.0f, 36.8f, 158.85f, redEndAngle, -14407114);
        ModernSpeedometerRenderer.renderGearBrackets(buffer, matrix, 20.6f, 43.8f, gearColor);
        boolean hasSiren = vehicle.getSirenSound() != null;
        boolean sirenActive = hasSiren && vehicle.getSiren();
        boolean isAmbulance = vehicle instanceof AmbulanceEntity;
        boolean bl = beaconsActive = isAmbulance && ((AmbulanceEntity)vehicle).active(AmbulanceControl.BEACONS);
        if (hasSiren) {
            long flashPhase = now / 180L % 2L;
            float pillCy = -9.5f;
            float halfH = 4.2f;
            if (isAmbulance) {
                int n = beaconsActive ? (flashPhase == 0L ? -10443270 : -14856488) : (ledLeft = -14407114);
                ledRight = beaconsActive ? (flashPhase == 1L ? -10443270 : -14856488) : -14407114;
                ModernSpeedometerRenderer.renderEmergencyIndicatorPill(buffer, matrix, 9.200001f, pillCy, 10.2f, halfH, beaconsActive ? -15852749 : -15460320, ledLeft, ledRight, beaconsActive ? -12877066 : -14407114);
                int sLed = sirenActive ? (flashPhase == 0L ? -13058568 : -495247) : -14407114;
                ModernSpeedometerRenderer.renderEmergencyIndicatorPill(buffer, matrix, 32.0f, pillCy, 9.6f, halfH, sirenActive ? -15196368 : -15460320, sLed, sLed, sirenActive ? -13058568 : -14407114);
            } else {
                int n = sirenActive ? (flashPhase == 0L ? -10443270 : -14856488) : (ledLeft = -14407114);
                ledRight = sirenActive ? (flashPhase == 1L ? -495247 : -6743269) : -14407114;
                ModernSpeedometerRenderer.renderEmergencyIndicatorPill(buffer, matrix, 20.6f, pillCy, 13.5f, halfH, sirenActive ? -15327953 : -15460320, ledLeft, ledRight, sirenActive ? -13058568 : -14407114);
            }
        }
        tesselator.end();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        if (hasSiren) {
            if (isAmbulance) {
                ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "GIROFAR", 9.200001f, -8.5f, 0.45f, beaconsActive ? -2034946 : -9735552);
                ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "SIRENA", 32.0f, -8.5f, 0.45f, sirenActive ? -1 : -9735552);
            } else {
                ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "SIRENA", 20.6f, -8.5f, 0.48f, sirenActive ? -1 : -9735552);
            }
        }
        int displaySpeed = Math.round(smoothedSpeed);
        String speedStr = String.valueOf(displaySpeed);
        pose.pushPose();
        pose.translate(20.6f, 12.24f, 0.0f);
        float digitalScale = 2.1f;
        pose.scale(digitalScale, digitalScale, 1.0f);
        int speedStrWidth = mc.font.width(speedStr);
        Font font = mc.font;
        int n = -speedStrWidth / 2;
        Objects.requireNonNull(mc.font);
        graphics.drawString(font, speedStr, n, -9 / 2, -1, false);
        pose.popPose();
        ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "KM/H", 20.6f, 31.24f, 0.72f, -7431250);
        float numFontScale = 0.56f;
        for (int i = 0; i <= 20; i += 2) {
            int val = i * 10;
            String label = String.valueOf(val);
            float cos = SPEED_TICK_COS[i];
            float sin = SPEED_TICK_SIN[i];
            float nx = 20.6f + cos * 45.6f;
            float ny = 13.24f + sin * 45.6f;
            int col = val >= 140 ? -1096636 : -1;
            ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, label, nx, ny, numFontScale, col);
        }
        ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "F", -66.4f, -15.5f, 0.8f, -1);
        int eCol = lowFuel && lowFuelFlash ? -50384 : -1;
        ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "E", -71.6f, 37.0f, 0.8f, eCol);
        ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "SPEED", -11.4f, 44.0f, 0.62f, -9735552);
        ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, gearLetter, 20.6f, 43.8f, 0.95f, -1);
        ModernSpeedometerRenderer.drawCenteredScaledText(graphics, mc, "KM/H", 52.6f, 44.0f, 0.62f, -9735552);
        pose.popPose();
    }

    private static void renderEmergencyIndicatorPill(BufferBuilder buffer, Matrix4f matrix, float cx, float cy, float halfW, float halfH, int bgColor, int leftLedColor, int rightLedColor, int accentColor) {
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx - halfW, cy - halfH, cx + halfW, cy + halfH, bgColor);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx - halfW + 1.0f, cy - halfH + 0.6f, cx - 0.4f, cy - halfH + 1.7f, leftLedColor);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx + 0.4f, cy - halfH + 0.6f, cx + halfW - 1.0f, cy - halfH + 1.7f, rightLedColor);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx - halfW, cy + halfH - 0.9f, cx + halfW, cy + halfH, accentColor);
    }

    private static void renderGearBrackets(BufferBuilder buffer, Matrix4f matrix, float cx, float cy, int bracketColor) {
        float leftX = cx - 8.0f;
        float rightX = cx + 8.0f;
        float topY = cy - 6.0f;
        float botY = cy + 6.0f;
        float arm = 2.8f;
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, leftX + arm, topY, leftX, topY, 1.2f, bracketColor);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, leftX, topY, leftX, botY, 1.2f, bracketColor);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, leftX, botY, leftX + arm, botY, 1.2f, bracketColor);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, rightX - arm, topY, rightX, topY, 1.2f, bracketColor);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, rightX, topY, rightX, botY, 1.2f, bracketColor);
        ModernSpeedometerRenderer.renderThickLine(buffer, matrix, rightX, botY, rightX - arm, botY, 1.2f, bracketColor);
    }

    private static void renderFuelPumpIcon(BufferBuilder buffer, Matrix4f matrix, float cx, float cy) {
        int white = -1;
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx - 3.2f, cy - 5.0f, cx + 1.6f, cy + 3.4f, white);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx - 2.2f, cy - 3.8f, cx + 0.6f, cy - 1.2f, -15921388);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx - 4.0f, cy + 3.4f, cx + 2.4f, cy + 4.8f, white);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx + 1.6f, cy - 2.8f, cx + 4.2f, cy - 1.7f, white);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx + 3.3f, cy - 2.8f, cx + 4.2f, cy + 1.6f, white);
        ModernSpeedometerRenderer.addRect(buffer, matrix, cx + 2.2f, cy + 1.2f, cx + 4.2f, cy + 2.7f, white);
    }

    private static void renderSlantedBar(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float hw, int argb) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = Mth.sqrt((float)(dx * dx + dy * dy));
        if (len < 0.001f) {
            return;
        }
        float px = -dy / len * hw;
        float py = dx / len * hw;
        ModernSpeedometerRenderer.addQuad(buffer, matrix, x1 - px, y1 - py, x2 - px, y2 - py, x2 + px, y2 + py, x1 + px, y1 + py, argb);
    }

    private static void renderThickLine(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float width, int argb) {
        ModernSpeedometerRenderer.renderSlantedBar(buffer, matrix, x1, y1, x2, y2, width / 2.0f, argb);
    }

    private static void renderBevelStrip(BufferBuilder buffer, Matrix4f matrix, float[][] outer, float[][] inner, int topColor, int botColor) {
        int len = outer.length;
        int i = 0;
        while (i < len) {
            int next = (i + 1) % len;
            float midY = (outer[i][1] + outer[next][1]) / 2.0f;
            int col = midY < 0.0f ? topColor : botColor;
            ModernSpeedometerRenderer.addQuad(buffer, matrix, outer[i][0], outer[i][1], outer[next][0], outer[next][1], inner[next][0], inner[next][1], inner[i][0], inner[i][1], col);
            ++i;
        }
        return;
    }

    private static void renderConvexPolygon(BufferBuilder buffer, Matrix4f matrix, float[][] points, float offX, float offY, int color) {
        int i;
        float cx = 0.0f;
        float cy = 0.0f;
        int len = points.length;
        for (i = 0; i < len; ++i) {
            cx += points[i][0];
            cy += points[i][1];
        }
        cx = cx / (float)len + offX;
        cy = cy / (float)len + offY;
        i = 0;
        while (i < len) {
            int next = (i + 1) % len;
            float x1 = points[i][0] + offX;
            float y1 = points[i][1] + offY;
            float x2 = points[next][0] + offX;
            float y2 = points[next][1] + offY;
            ModernSpeedometerRenderer.addTriangle(buffer, matrix, cx, cy, x1, y1, x2, y2, color);
            ++i;
        }
        return;
    }

    private static float[][] scalePolygon(float[][] pts, float originX, float originY, float factor) {
        float[][] res = new float[pts.length][2];
        int i = 0;
        while (i < pts.length) {
            res[i][0] = originX + (pts[i][0] - originX) * factor;
            res[i][1] = originY + (pts[i][1] - originY) * factor;
            ++i;
        }
        return res;
    }

    private static void renderArcBand(BufferBuilder buffer, Matrix4f matrix, float cx, float cy, float rOut, float rIn, float startDeg, float endDeg, int color) {
        float span = endDeg - startDeg;
        if (span <= 0.01f) {
            return;
        }
        int steps = Math.max(2, (int)Math.ceil(span / 3.0f));
        float stepDeg = span / (float)steps;
        int i = 0;
        while (i < steps) {
            float a1 = (float)Math.toRadians(startDeg + (float)i * stepDeg);
            float a2 = (float)Math.toRadians(startDeg + (float)(i + 1) * stepDeg);
            float in1X = cx + Mth.cos((float)a1) * rIn;
            float in1Y = cy + Mth.sin((float)a1) * rIn;
            float out1X = cx + Mth.cos((float)a1) * rOut;
            float out1Y = cy + Mth.sin((float)a1) * rOut;
            float out2X = cx + Mth.cos((float)a2) * rOut;
            float out2Y = cy + Mth.sin((float)a2) * rOut;
            float in2X = cx + Mth.cos((float)a2) * rIn;
            float in2Y = cy + Mth.sin((float)a2) * rIn;
            ModernSpeedometerRenderer.addQuad(buffer, matrix, in1X, in1Y, out1X, out1Y, out2X, out2Y, in2X, in2Y, color);
            ++i;
        }
        return;
    }

    private static void addTriangle(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float x3, float y3, int argb) {
        float a = (float)(argb >> 24 & 0xFF) / 255.0f;
        float r = (float)(argb >> 16 & 0xFF) / 255.0f;
        float g = (float)(argb >> 8 & 0xFF) / 255.0f;
        float b = (float)(argb & 0xFF) / 255.0f;
        buffer.vertex(matrix, x1, y1, 0.0f).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x2, y2, 0.0f).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x3, y3, 0.0f).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x1, y1, 0.0f).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x3, y3, 0.0f).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x2, y2, 0.0f).color(r, g, b, a).endVertex();
    }

    private static void addQuad(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int argb) {
        ModernSpeedometerRenderer.addTriangle(buffer, matrix, x1, y1, x2, y2, x3, y3, argb);
        ModernSpeedometerRenderer.addTriangle(buffer, matrix, x1, y1, x3, y3, x4, y4, argb);
    }

    private static void addRect(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, int argb) {
        ModernSpeedometerRenderer.addQuad(buffer, matrix, x1, y1, x2, y1, x2, y2, x1, y2, argb);
    }

    private static void drawCenteredScaledText(GuiGraphics graphics, Minecraft mc, String text, float x, float y, float scale, int color) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0.0f);
        pose.scale(scale, scale, 1.0f);
        int width = mc.font.width(text);
        Objects.requireNonNull(mc.font);
        int halfHeight = 9 / 2;
        graphics.drawString(mc.font, text, -width / 2, -halfHeight, color, false);
        pose.popPose();
    }

    static {
        int i = 0;
        while (true) {
            if (i > 20) {
                MAIN_BEZEL_OUTER = new float[][]{{-41.2f, -31.0f}, {-30.0f, -39.0f}, {-9.2f, -49.8f}, {6.8f, -53.4f}, {34.8f, -53.4f}, {50.8f, -50.6f}, {70.8f, -38.6f}, {86.8f, -21.0f}, {96.8f, -1.0f}, {98.4f, 15.0f}, {96.8f, 33.0f}, {90.8f, 46.2f}, {74.8f, 51.8f}, {50.8f, 53.4f}, {-9.2f, 53.4f}, {-34.0f, 51.0f}, {-47.2f, 49.0f}, {-57.2f, 25.0f}, {-35.2f, -25.8f}};
                FUEL_POD_OUTER = new float[][]{{-97.2f, -19.0f}, {-83.2f, -31.0f}, {-41.2f, -31.0f}, {-35.2f, -25.8f}, {-57.2f, 25.0f}, {-47.2f, 49.0f}, {-74.8f, 47.0f}, {-87.2f, 29.0f}, {-94.0f, 5.0f}, {-98.4f, -19.0f}};
                FUEL_BAR_SEGS = new float[][]{{-74.8f, 29.4f, -68.4f, 28.2f}, {-76.0f, 24.2f, -69.6f, 23.0f}, {-77.2f, 19.0f, -70.8f, 17.8f}, {-78.0f, 13.8f, -71.6f, 12.6f}, {-77.2f, 8.6f, -70.4f, 7.4f}, {-74.4f, 3.4f, -67.2f, 2.2f}, {-72.4f, -1.8f, -65.2f, -3.0f}, {-70.0f, -7.0f, -62.8f, -8.2f}};
                FUEL_SEG_COLORS = new int[]{-50384, -12877066, -16612153, -16730920, -16725520, -13058568, -8530948, -2034946};
                return;
            }
            float speedVal = (float)i * 10.0f;
            float deg = 158.85f + speedVal / 200.0f * 222.3f;
            float rad = (float)Math.toRadians(deg);
            ModernSpeedometerRenderer.SPEED_TICK_DEG[i] = deg;
            ModernSpeedometerRenderer.SPEED_TICK_COS[i] = Mth.cos((float)rad);
            ModernSpeedometerRenderer.SPEED_TICK_SIN[i] = Mth.sin((float)rad);
            ++i;
        }
    }
}

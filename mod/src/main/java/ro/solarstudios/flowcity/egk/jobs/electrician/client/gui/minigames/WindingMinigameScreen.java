package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;

public class WindingMinigameScreen
extends BaseElectricianMinigameScreen {
    private int windingTurns = 0;
    private static final int TARGET_WINDS = 120;
    private final List<WindingDot> activeDots = new ArrayList<WindingDot>();
    private int spawnCooldown = 0;
    private boolean layer1Insulated = false;
    private boolean layer2Insulated = false;
    private boolean isPausedForTape = false;

    public WindingMinigameScreen() {
        super("winding");
    }

    @Override
    protected void initGame() {
        this.windingTurns = 0;
        this.layer1Insulated = false;
        this.layer2Insulated = false;
        this.isPausedForTape = false;
        this.activeDots.clear();
        this.spawnCooldown = 0;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        if (this.isPausedForTape) {
            String layerName = !this.layer1Insulated ? "primul" : "al doilea";
            graphics.drawCenteredString(font, "Aplica banda izolatoare peste " + layerName + " strat:", this.x + 167, this.y + 26, -10443270);
            graphics.drawCenteredString(font, "(CLICK PE BOBINA PENTRU BANDA)", this.x + 167, this.y + 38, -6511697);
        } else {
            graphics.drawCenteredString(font, "Trage mouse-ul peste puncte (dreapta -> stanga):", this.x + 167, this.y + 26, -7629666);
            graphics.drawCenteredString(font, "Tinta: 120 spire | Prinde firele!", this.x + 167, this.y + 38, -2525434);
        }
        int coreX = this.x + 147;
        int coreY = this.y + 85;
        int baseY = coreY + 100;
        graphics.fill(coreX, coreY, coreX + 40, coreY + 100, -11840157);
        this.renderOutline(graphics, coreX, coreY, 40, 100, -14735049);
        int fillW = Math.min(this.windingTurns, 120);
        if (fillW > 0) {
            graphics.fill(coreX - 5, baseY - (int)((double)fillW * 0.8), coreX + 45, baseY, -2525434);
            for (int h = baseY - (int)((double)fillW * 0.8); h < baseY; h += 4) {
                graphics.fill(coreX - 5, h, coreX + 45, h + 1, -278748);
            }
        }
        if (this.layer1Insulated) {
            graphics.fill(coreX - 6, coreY + 68, coreX + 46, coreY + 74, -580868614);
            this.renderOutline(graphics, coreX - 6, coreY + 68, 52, 6, -14326805);
        }
        if (this.layer2Insulated) {
            graphics.fill(coreX - 6, coreY + 36, coreX + 46, coreY + 42, -580868614);
            this.renderOutline(graphics, coreX - 6, coreY + 36, 52, 6, -14326805);
        }
        if (!this.isPausedForTape && this.windingTurns < 120) {
            for (WindingDot dot : this.activeDots) {
                if (!dot.active) continue;
                graphics.fill((int)dot.x - 4, (int)dot.y - 4, (int)dot.x + 4, (int)dot.y + 4, -278748);
                this.renderOutline(graphics, (int)dot.x - 4, (int)dot.y - 4, 8, 8, -2525434);
                graphics.fill((int)dot.x + 4, (int)dot.y - 1, (int)dot.x + 10, (int)dot.y + 1, -2130985180);
            }
        }
        graphics.drawCenteredString(font, this.windingTurns + " spire / 120", this.x + 167, this.y + 192, -1);
        if (this.windingTurns >= 120 && this.layer1Insulated && this.layer2Insulated) {
            graphics.drawCenteredString(font, "BOBINARE COMPLETA!", this.x + 167, this.y + 205, -15681151);
        }
    }

    @Override
    protected void tickGame() {
        if (this.isPausedForTape) {
            return;
        }
        int coreY = this.y + 85;
        if (this.windingTurns >= 120) {
            if (this.layer1Insulated && this.layer2Insulated) {
                this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                this.completeMinigame();
            }
            return;
        }
        Iterator<WindingDot> it = this.activeDots.iterator();
        while (it.hasNext()) {
            WindingDot dot = it.next();
            dot.x -= dot.speed;
            if (!(dot.x < (float)(this.x + 100)) && dot.active) continue;
            it.remove();
        }
        if (this.spawnCooldown > 0) {
            --this.spawnCooldown;
        } else {
            float spawnY = (float)(coreY + 90) - (float)this.windingTurns * 0.7f;
            if (spawnY < (float)(coreY + 5)) {
                spawnY = coreY + 5;
            }
            if (spawnY > (float)(coreY + 95)) {
                spawnY = coreY + 95;
            }
            this.activeDots.add(new WindingDot(this.x + 240, spawnY, 2.2f));
            this.spawnCooldown = 15;
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        int coreX = this.x + 147;
        int coreY = this.y + 85;
        if (this.isPausedForTape && this.checkHover(coreX - 6, coreY, 52, 100, mouseX, mouseY)) {
            this.playSound(SoundEvents.WOOL_PLACE, 1.2f);
            this.isPausedForTape = false;
            if (!this.layer1Insulated) {
                this.layer1Insulated = true;
            } else {
                this.layer2Insulated = true;
            }
            this.activeDots.clear();
            this.spawnCooldown = 0;
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        if (this.isPausedForTape || this.windingTurns >= 120) {
            return false;
        }
        for (WindingDot dot : this.activeDots) {
            double dy;
            double dx;
            double distSq;
            if (!dot.active || !((distSq = (dx = (double)((float)mouseX - dot.x)) * dx + (dy = (double)((float)mouseY - dot.y)) * dy) < 144.0)) continue;
            dot.active = false;
            this.windingTurns += 5;
            float pitch = 0.8f + (float)this.windingTurns / 120.0f * 0.8f;
            this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, pitch);
            if (this.windingTurns == 40 && !this.layer1Insulated) {
                this.isPausedForTape = true;
                this.activeDots.clear();
            } else if (this.windingTurns == 80 && !this.layer2Insulated) {
                this.isPausedForTape = true;
                this.activeDots.clear();
            }
            return true;
        }
        return false;
    }

    @Override
    protected String getMinigameTitle() {
        return "Bobinare Transformator Cabina";
    }

    private static class WindingDot {
        float x;
        float y;
        float speed;
        boolean active = true;

        WindingDot(float x, float y, float speed) {
            this.x = x;
            this.y = y;
            this.speed = speed;
        }
    }
}

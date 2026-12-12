package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;

public class GridMinigameScreen
extends BaseElectricianMinigameScreen {
    private final List<GridNode> gridPath = new ArrayList<GridNode>();
    private final boolean[][] obstacles = new boolean[6][8];
    private boolean wireEquipped = false;
    private String feedbackMessage = "";
    private int feedbackTicks = 0;
    private ItemStack cachedWireStack;

    public GridMinigameScreen() {
        super("grid");
    }

    @Override
    protected void initGame() {
        this.gridPath.clear();
        this.wireEquipped = false;
        this.feedbackMessage = "";
        this.feedbackTicks = 0;
        this.generateObstacles();
    }

    private void generateObstacles() {
        Random rand = new Random();
        do {
            for (int r = 0; r < 6; ++r) {
                for (int c = 0; c < 8; ++c) {
                    this.obstacles[r][c] = false;
                }
            }
            int placed = 0;
            while (placed < 10) {
                int r = rand.nextInt(6);
                int c = rand.nextInt(8);
                if (r == 0 && c == 0 || r == 5 && c == 7 || this.obstacles[r][c]) continue;
                this.obstacles[r][c] = true;
                ++placed;
            }
        } while (!this.pathExists());
    }

    private boolean pathExists() {
        boolean[][] visited = new boolean[6][8];
        LinkedList<int[]> queue = new LinkedList<int[]>();
        queue.add(new int[]{0, 0});
        visited[0][0] = true;
        while (!queue.isEmpty()) {
            int[] curr = (int[])queue.poll();
            int r = curr[0];
            int c = curr[1];
            if (r == 5 && c == 7) {
                return true;
            }
            int[] dr = new int[]{-1, 1, 0, 0};
            int[] dc = new int[]{0, 0, -1, 1};
            for (int i = 0; i < 4; ++i) {
                int nr = r + dr[i];
                int nc = c + dc[i];
                if (nr < 0 || nr >= 6 || nc < 0 || nc >= 8 || visited[nr][nc] || this.obstacles[nr][nc]) continue;
                visited[nr][nc] = true;
                queue.add(new int[]{nr, nc});
            }
        }
        return false;
    }

    private boolean isObstacle(int r, int c) {
        if (r < 0 || r >= 6 || c < 0 || c >= 8) {
            return false;
        }
        return this.obstacles[r][c];
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        if (this.feedbackTicks > 0) {
            graphics.drawCenteredString(font, this.feedbackMessage, this.x + 167, this.y + 28, -1096636);
        } else {
            boolean routeComplete = false;
            if (!this.gridPath.isEmpty()) {
                GridNode last = this.gridPath.get(this.gridPath.size() - 1);
                if (last.r == 5 && last.c == 7) {
                    routeComplete = true;
                }
            }
            if (routeComplete && !this.mainPowerOn) {
                graphics.drawCenteredString(font, "Ruta gata! Porneste siguranta generala.", this.x + 167, this.y + 28, -15681151);
            } else {
                graphics.drawCenteredString(font, "Conectare borne (ocoleste bornele defecte):", this.x + 167, this.y + 30, -7629666);
            }
        }
        int gridX = this.x + 79;
        int gridY = this.y + 69;
        int cellSize = 22;
        for (int r = 0; r < 6; ++r) {
            for (int c = 0; c < 8; ++c) {
                int cx = gridX + c * cellSize;
                int cy = gridY + r * cellSize;
                boolean isStart = r == 0 && c == 0;
                boolean isEnd = r == 5 && c == 7;
                boolean isObs = this.isObstacle(r, c);
                int color = isStart || isEnd ? -1096636 : (isObs ? -7192562 : -14735049);
                graphics.fill(cx + 2, cy + 2, cx + cellSize - 2, cy + cellSize - 2, color);
                this.renderOutline(graphics, cx, cy, cellSize, cellSize, isObs ? -680437 : -13156015);
                if (isObs) {
                    graphics.fill(cx + cellSize / 2 - 4, cy + cellSize / 2 - 1, cx + cellSize / 2 + 4, cy + cellSize / 2 + 1, -1096636);
                    continue;
                }
                graphics.fill(cx + cellSize / 2 - 1, cy + cellSize / 2 - 1, cx + cellSize / 2 + 1, cy + cellSize / 2 + 1, 0x40FFFFFF);
            }
        }
        long time = System.currentTimeMillis();
        float pulse = (float)(Math.sin((double)time / 200.0) * 1.5 + 2.5);
        graphics.fill(gridX + cellSize / 2 - (int)pulse, gridY + cellSize / 2 - (int)pulse, gridX + cellSize / 2 + (int)pulse, gridY + cellSize / 2 + (int)pulse, -2131803068);
        graphics.fill(gridX + 7 * cellSize + cellSize / 2 - (int)pulse, gridY + 5 * cellSize + cellSize / 2 - (int)pulse, gridX + 7 * cellSize + cellSize / 2 + (int)pulse, gridY + 5 * cellSize + cellSize / 2 + (int)pulse, -2131803068);
        for (int i = 0; i < this.gridPath.size(); ++i) {
            GridNode node = this.gridPath.get(i);
            int cx = gridX + node.c * cellSize + cellSize / 2;
            int cy = gridY + node.r * cellSize + cellSize / 2;
            graphics.fill(cx - 3, cy - 3, cx + 3, cy + 3, -278748);
            if (i <= 0) continue;
            GridNode prev = this.gridPath.get(i - 1);
            int px = gridX + prev.c * cellSize + cellSize / 2;
            int py = gridY + prev.r * cellSize + cellSize / 2;
            graphics.fill(Math.min(px, cx) - 2, Math.min(py, cy) - 2, Math.max(px, cx) + 2, Math.max(py, cy) + 2, -278748);
            graphics.fill(Math.min(px, cx) - 1, Math.min(py, cy) - 1, Math.max(px, cx) + 1, Math.max(py, cy) + 1, -1045);
        }
        if (this.wireEquipped && !this.gridPath.isEmpty()) {
            GridNode last = this.gridPath.get(this.gridPath.size() - 1);
            int lx = gridX + last.c * cellSize + cellSize / 2;
            int ly = gridY + last.r * cellSize + cellSize / 2;
            for (int r = 0; r < 6; ++r) {
                for (int c = 0; c < 8; ++c) {
                    int cy;
                    int cx;
                    if (Math.abs(last.r - r) + Math.abs(last.c - c) != 1 || !this.checkHover(cx = gridX + c * cellSize, cy = gridY + r * cellSize, cellSize, cellSize, mouseX, mouseY) || this.isObstacle(r, c)) continue;
                    int ncx = cx + cellSize / 2;
                    int ncy = cy + cellSize / 2;
                    graphics.fill(Math.min(lx, ncx) - 2, Math.min(ly, ncy) - 2, Math.max(lx, ncx) + 2, Math.max(ly, ncy) + 2, -2130985180);
                }
            }
        }
        if (this.wireEquipped) {
            if (this.cachedWireStack == null) {
                this.cachedWireStack = new ItemStack((ItemLike)ElectricityRegistry.WIRE.get());
            }
            graphics.renderFakeItem(this.cachedWireStack, mouseX - 8, mouseY - 8);
        }
    }

    @Override
    protected void tickGame() {
        if (this.feedbackTicks > 0) {
            --this.feedbackTicks;
        }
        if (!this.gridPath.isEmpty()) {
            GridNode last = this.gridPath.get(this.gridPath.size() - 1);
            if (last.r == 5 && last.c == 7 && this.mainPowerOn) {
                this.wireEquipped = false;
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()));
                }
                this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                this.completeMinigame();
            }
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        boolean clickedInGrid;
        if (this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
            this.wireEquipped = !this.wireEquipped;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.wireEquipped) {
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, ItemStack.EMPTY);
                }
            } else if (this.sidebarItems.size() > 1) {
                this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()));
            }
            return true;
        }
        int gridX = this.x + 79;
        int gridY = this.y + 69;
        int cellSize = 22;
        clickedInGrid = mouseX >= gridX && mouseX <= gridX + 8 * cellSize && mouseY >= gridY && mouseY <= gridY + 6 * cellSize;
        if (clickedInGrid) {
            if (this.checkElectrocution()) {
                return true;
            }
            if (!this.wireEquipped) {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
                this.feedbackMessage = "Echipeaza firul din dreapta mai intai!";
                this.feedbackMessage = "Echipeaza firul din dreapta mai intai!";
                this.feedbackTicks = 35;
                return true;
            }
            for (int r = 0; r < 6; ++r) {
                for (int c = 0; c < 8; ++c) {
                    int cx = gridX + c * cellSize;
                    int cy = gridY + r * cellSize;
                    if (!this.checkHover(cx, cy, cellSize, cellSize, mouseX, mouseY)) continue;
                    if (this.isObstacle(r, c)) {
                        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.2f);
                        this.gridPath.clear();
                        this.feedbackMessage = "Scurtcircuit! Evita bornele defecte.";
                        this.feedbackTicks = 35;
                        this.triggerErrorShake();
                        return true;
                    }
                    if (this.gridPath.isEmpty()) {
                        if (r == 0 && c == 0) {
                            this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, 0.8f);
                            this.gridPath.add(new GridNode(r, c, 0));
                        }
                    } else {
                        if (r == 0 && c == 0) {
                            this.gridPath.clear();
                            this.playSound(SoundEvents.LEVER_CLICK, 0.5f);
                            return true;
                        }
                        GridNode last = this.gridPath.get(this.gridPath.size() - 1);
                        if (Math.abs(last.r - r) + Math.abs(last.c - c) == 1) {
                            boolean alreadyInPath = false;
                            for (GridNode gn : this.gridPath) {
                                if (gn.r != r || gn.c != c) continue;
                                alreadyInPath = true;
                                break;
                            }
                            if (!alreadyInPath) {
                                float pitch = 0.8f + (float)this.gridPath.size() * 0.05f;
                                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, pitch);
                                this.gridPath.add(new GridNode(r, c, 0));
                                if (r == 5 && c == 7) {
                                    this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, 1.5f);
                                }
                            }
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        boolean inGrid;
        if (!this.wireEquipped) {
            return false;
        }
        int gridX = this.x + 79;
        int gridY = this.y + 69;
        int cellSize = 22;
        inGrid = mouseX >= gridX && mouseX <= gridX + 8 * cellSize && mouseY >= gridY && mouseY <= gridY + 6 * cellSize;
        if (inGrid) {
            if (this.checkElectrocution()) {
                return true;
            }
            for (int r = 0; r < 6; ++r) {
                for (int c = 0; c < 8; ++c) {
                    int cx = gridX + c * cellSize;
                    int cy = gridY + r * cellSize;
                    if (!this.checkHover(cx, cy, cellSize, cellSize, mouseX, mouseY)) continue;
                    if (this.isObstacle(r, c)) {
                        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.2f);
                        this.gridPath.clear();
                        this.feedbackMessage = "Scurtcircuit! Evita bornele defecte.";
                        this.feedbackTicks = 35;
                        this.triggerErrorShake();
                        return true;
                    }
                    if (this.gridPath.isEmpty()) {
                        if (r == 0 && c == 0) {
                            this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, 0.8f);
                            this.gridPath.add(new GridNode(r, c, 0));
                        }
                    } else {
                        if (r == 0 && c == 0) {
                            this.gridPath.clear();
                            this.playSound(SoundEvents.LEVER_CLICK, 0.5f);
                            return true;
                        }
                        GridNode last = this.gridPath.get(this.gridPath.size() - 1);
                        if (Math.abs(last.r - r) + Math.abs(last.c - c) == 1) {
                            boolean alreadyInPath = false;
                            for (GridNode gn : this.gridPath) {
                                if (gn.r != r || gn.c != c) continue;
                                alreadyInPath = true;
                                break;
                            }
                            if (!alreadyInPath) {
                                float pitch = 0.8f + (float)this.gridPath.size() * 0.05f;
                                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, pitch);
                                this.gridPath.add(new GridNode(r, c, 0));
                                if (r == 5 && c == 7) {
                                    this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, 1.5f);
                                }
                            }
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected double getMeasurement(int mouseX, int mouseY, String mode) {
        int gridX = this.x + 79;
        int gridY = this.y + 69;
        int cellSize = 22;
        for (int r = 0; r < 6; ++r) {
            for (int c = 0; c < 8; ++c) {
                int cx = gridX + c * cellSize;
                int cy = gridY + r * cellSize;
                if (!this.checkHover(cx, cy, cellSize, cellSize, mouseX, mouseY)) continue;
                if (this.isObstacle(r, c)) {
                    if (mode.equals("R")) {
                        return 999.9;
                    }
                    return 0.0;
                }
                if (mode.equals("V")) {
                    if (!this.mainPowerOn) {
                        return 0.0;
                    }
                    boolean inPath = false;
                    for (GridNode gn : this.gridPath) {
                        if (gn.r != r || gn.c != c) continue;
                        inPath = true;
                        break;
                    }
                    if (inPath || r == 0 && c == 0) {
                        return 220.0;
                    }
                    return 0.0;
                }
                if (!mode.equals("R")) continue;
                return 0.1;
            }
        }
        return -1.0;
    }

    @Override
    protected String getMinigameTitle() {
        return "Conectare Faze Retea Inalta";
    }

    private static class GridNode {
        final int r;
        final int c;
        final int color;

        GridNode(int r, int c, int color) {
            this.r = r;
            this.c = c;
            this.color = color;
        }
    }
}

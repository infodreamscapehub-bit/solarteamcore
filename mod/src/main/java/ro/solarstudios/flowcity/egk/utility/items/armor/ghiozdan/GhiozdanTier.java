package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

public enum GhiozdanTier {
    SMALL("Ghiozdan Mic", 176, 164, 18, 2, 0, 0, 0),
    MEDIUM("Ghiozdan Mediu", 176, 182, 35, 3, 0, 4, 4),
    LARGE("Ghiozdan Mare", 176, 256, 62, 4, 2, 4, 4);

    public static final int SLOT_SPACING = 18;
    public static final int SIDE_PANEL_HEIGHT = 44;
    private static final int SIDE_PANEL_TRAVEL = 41;
    private static final int SIDE_TOGGLE_WIDTH = 8;
    private static final int LEFT_PANEL_CLOSED_X = -2;
    private static final int RIGHT_PANEL_CLOSED_OFFSET = -42;
    private static final int SIDE_SLOT_INSET = 5;
    public final String displayName;
    public final int guiWidth;
    public final int guiHeight;
    public final int totalContainerSlots;
    public final int mainRows;
    public final int frontRows;
    public final int leftSideSlots;
    public final int rightSideSlots;

    private GhiozdanTier(String displayName, int guiWidth, int guiHeight, int totalContainerSlots, int mainRows, int frontRows, int leftSideSlots, int rightSideSlots) {
        this.displayName = displayName;
        this.guiWidth = guiWidth;
        this.guiHeight = guiHeight;
        this.totalContainerSlots = totalContainerSlots;
        this.mainRows = mainRows;
        this.frontRows = frontRows;
        this.leftSideSlots = leftSideSlots;
        this.rightSideSlots = rightSideSlots;
        int calculatedSlots = this.getMainSlotCount() + this.getFrontSlotCount() + leftSideSlots + rightSideSlots;
        if (calculatedSlots != totalContainerSlots) {
            throw new IllegalArgumentException(displayName + " has an invalid slot count");
        }
    }

    public int getInvY() {
        int mainH = this.mainRows * 18 + 8;
        int frontY = 14 + mainH + 12;
        int frontH = this.frontRows > 0 ? this.frontRows * 18 + 8 : 0;
        return (this.frontRows > 0 ? frontY + frontH : 14 + mainH) + 6;
    }

    public int getSideY() {
        int mainH = this.mainRows * 18 + 8;
        return this.frontRows > 0 ? 14 + mainH + 12 : 32;
    }

    public int getMainSlotCount() {
        return this.mainRows * 9;
    }

    public int getFrontSlotCount() {
        return this.frontRows * 9;
    }

    public int getLeftSideSlotStart() {
        return this.getMainSlotCount() + this.getFrontSlotCount();
    }

    public int getRightSideSlotStart() {
        return this.getLeftSideSlotStart() + this.leftSideSlots;
    }

    public int getSideColumns(int slotCount) {
        return slotCount > 2 ? 2 : 1;
    }

    public int getSidePanelWidth(int slotCount) {
        return slotCount > 2 ? 44 : 26;
    }

    public int getScreenWidth() {
        return this.getLeftExtensionWidth() + this.guiWidth + this.getRightExtensionWidth();
    }

    public int getMainPanelX() {
        return this.getLeftExtensionWidth();
    }

    public int getLeftSidePanelX(float progress) {
        return this.getMainPanelX() + -2 - Math.round(41.0f * GhiozdanTier.clampProgress(progress));
    }

    public int getRightSidePanelX(float progress) {
        return this.getMainPanelX() + this.guiWidth + -42 + Math.round(41.0f * GhiozdanTier.clampProgress(progress));
    }

    public int getLeftSideSlotX(int column) {
        return this.getLeftSidePanelX(1.0f) + 5 + column * 18;
    }

    public int getRightSideSlotX(int column) {
        return this.getRightSidePanelX(1.0f) + 5 + column * 18;
    }

    public int getSideSlotY(int row) {
        return this.getSideY() + 5 + row * 18;
    }

    private int getLeftExtensionWidth() {
        return this.leftSideSlots > 0 ? 51 : 0;
    }

    private int getRightExtensionWidth() {
        return this.rightSideSlots > 0 ? 51 : 0;
    }

    private static float clampProgress(float progress) {
        return Math.max(0.0f, Math.min(1.0f, progress));
    }
}

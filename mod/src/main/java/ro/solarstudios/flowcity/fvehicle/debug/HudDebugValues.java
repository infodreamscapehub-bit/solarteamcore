package ro.solarstudios.flowcity.fvehicle.debug;

public class HudDebugValues {
    public static int speedoX = -75;
    public static int speedoY = -75;
    public static int speedoBgOffX = 0;
    public static int speedoBgOffY = 0;
    public static float speedoScale = 1.0f;
    public static float speedoBgScaleW = 1.0f;
    public static float speedoBgScaleH = 1.0f;
    public static float speedoBgOpacity = 1.0f;
    public static int speedoBgColor = 0x66000000;
    public static int speedoOutlineColor = 0x33FFFFFF;
    public static int fuelX = -115;
    public static int fuelY = -45;
    public static int fuelBgOffX = 0;
    public static int fuelBgOffY = 0;
    public static float fuelScale = 1.0f;
    public static float fuelBgScaleW = 1.0f;
    public static float fuelBgScaleH = 1.0f;
    public static int fuelBgColor = 0x66000000;
    public static int fuelOutlineColor = 0x33FFFFFF;

    public static void reset() {
        speedoX = -75;
        speedoY = -75;
        speedoBgOffX = 0;
        speedoBgOffY = 0;
        speedoScale = 1.0f;
        speedoBgScaleW = 1.0f;
        speedoBgScaleH = 1.0f;
        speedoBgOpacity = 1.0f;
        speedoBgColor = 0x66000000;
        speedoOutlineColor = 0x33FFFFFF;
        fuelX = -115;
        fuelY = -45;
        fuelBgOffX = 0;
        fuelBgOffY = 0;
        fuelScale = 1.0f;
        fuelBgScaleW = 1.0f;
        fuelBgScaleH = 1.0f;
        fuelBgColor = 0x66000000;
        fuelOutlineColor = 0x33FFFFFF;
    }

    public static String getAsCode() {
        return String.format("// Copy these to OverlayHandler.onRenderTick\nint speedometerX = screenWidth + (%d);\nint speedometerY = screenHeight + (%d);\nint speedoBgOffX = %d;\nint speedoBgOffY = %d;\nfloat speedoScale = %.2fF;\nfloat speedoBgScaleW = %.2fF;\nfloat speedoBgScaleH = %.2fF;\nfloat speedoBgOpacity = %.2fF;\nint speedoBgColor = 0x%08X;\nint speedoOutlineColor = 0x%08X;\n\nint fuelGaugeX = screenWidth + (%d);\nint fuelGaugeY = screenHeight + (%d);\nint fuelBgOffX = %d;\nint fuelBgOffY = %d;\nfloat fuelScale = %.2fF;\nfloat fuelBgScaleW = %.2fF;\nfloat fuelBgScaleH = %.2fF;\nint fuelBgColor = 0x%08X;\nint fuelOutlineColor = 0x%08X;", speedoX, speedoY, speedoBgOffX, speedoBgOffY, Float.valueOf(speedoScale), Float.valueOf(speedoBgScaleW), Float.valueOf(speedoBgScaleH), Float.valueOf(speedoBgOpacity), speedoBgColor, speedoOutlineColor, fuelX, fuelY, fuelBgOffX, fuelBgOffY, Float.valueOf(fuelScale), Float.valueOf(fuelBgScaleW), Float.valueOf(fuelBgScaleH), fuelBgColor, fuelOutlineColor);
    }
}

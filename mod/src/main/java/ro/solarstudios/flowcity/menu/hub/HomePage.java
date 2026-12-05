package ro.solarstudios.flowcity.menu.hub;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuSettings;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.content.ContentStore;
import ro.solarstudios.flowcity.menu.content.MenuContent;

/** HOME: logo mare, slogan, PLAY NOW si ultima stire; efecte de lumina doar cu animatiile pornite. */
public final class HomePage extends HubPage {
    private static final ResourceLocation LOGO = new ResourceLocation("flowcitycore", "textures/gui/logo.png");
    private final long born = System.currentTimeMillis();
    private Rect play = new Rect(0, 0, 0, 0);
    private Rect ticker = new Rect(0, 0, 0, 0);
    private float hover;

    public HomePage(Hub hub) {
        super(hub);
    }

    @Override
    public boolean wantsRight() {
        return true;
    }

    @Override
    public void render(GuiGraphics g, Rect a, int mx, int my, float dt) {
        MenuSettings st = MenuSettings.get();
        float t = (System.currentTimeMillis() - born) / 1000f;
        float cx = a.x + a.w / 2f;
        int logoS = Math.max(56, Math.min(112, (int) (a.h * 0.27f)));
        float titleSize = Math.max(22f, Math.min(34f, a.w / 15f));
        float blockH = logoS + 14f + titleSize + 12f + 10f + 26f + 34f;
        float y0 = a.y + Math.max(8f, (a.h - blockH) / 2f - 14f);

        // lumina ambientala: halo in spatele logo-ului + doua raze lente
        float gy = y0 + logoS / 2f;
        Gfx.disc(g, cx, gy, logoS * 1.9f, 0x2438C8E8, 0x0038C8E8, 0, 0);
        if (st.animate()) {
            float s1 = (float) Math.sin(t * 0.35f);
            float s2 = (float) Math.cos(t * 0.27f);
            Gfx.disc(g, cx + s1 * a.w * 0.22f, gy + 30f + s2 * 14f, logoS * 1.5f, 0x185B4FE0, 0x005B4FE0, 0, 0);
            Gfx.disc(g, cx - s2 * a.w * 0.20f, gy + 50f, logoS * 1.2f, 0x1038C8E8, 0x0038C8E8, 0, 0);
        }

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, Gfx.alpha);
        g.blit(LOGO, Math.round(cx - logoS / 2f), Math.round(y0), logoS, logoS, 0f, 0f, 128, 128, 128, 128);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        float ty = y0 + logoS + 14f + titleSize * 0.8f;
        Gfx.text(g, "FLOWCITY", cx, ty, titleSize, MenuUi.TEXT, 1, true, 5f);
        float sy = ty + 18f;
        Gfx.text(g, "YOUR CITY. YOUR STORY.", cx, sy, 7.6f, MenuUi.MUTED, 1, true, 3.6f);
        Gfx.rrect(g, cx - 20f, sy + 8f, 26f, 2f, 0f, MenuUi.CYAN);
        Gfx.rrect(g, cx + 10f, sy + 8f, 10f, 2f, 0f, 0xFF8B7BFF);

        float bw = Math.min(184f, a.w - 20f);
        float by = sy + 26f;
        play = new Rect(Math.round(cx - bw / 2f), Math.round(by), Math.round(bw), 32);
        boolean over = play.contains(mx, my);
        hover += ((over ? 1f : 0f) - hover) * Math.min(1f, dt * 14f);
        float pulse = st.animate() ? 0.5f + 0.5f * (float) Math.sin(t * 2.2f) : 0f;
        cta(g, "PLAY NOW", play.x, play.y, play.w, play.h, hover > 0.5f, pulse);

        // ultima stire (clic = pagina de stiri)
        List<MenuContent.Post> news = ContentStore.get().news;
        if (!news.isEmpty()) {
            MenuContent.Post p = news.get(0);
            MenuContent.Category c = MenuContent.Category.of(p.category);
            float ty2 = by + 32f + 22f;
            float w = Math.min(a.w - 10f, 300f);
            float x = cx - w / 2f;
            ticker = new Rect(Math.round(x), Math.round(ty2 - 12f), Math.round(w), 20);
            boolean tOver = ticker.contains(mx, my);
            Gfx.rrect(g, x, ty2 - 12f, w, 20f, 4f, tOver ? 0x80182A40 : 0x50101C2C);
            Gfx.rrect(g, x, ty2 - 12f, 2f, 20f, 0f, c.color);
            Gfx.text(g, "LATEST", x + 9f, ty2 + 0.8f, 5.4f, c.color, 0, true, 1.2f);
            Gfx.text(g, MenuUi.clip(p.title, 6.8f, true, w - 62f), x + 44f, ty2 + 1.2f, 6.8f, tOver ? 0xFFFFFFFF : MenuUi.TEXT, 0, true, 0.2f);
        } else {
            ticker = new Rect(0, 0, 0, 0);
        }
    }

    @Override
    public boolean click(double mx, double my) {
        if (play.contains(mx, my)) {
            hub.click();
            hub.join();
            return true;
        }
        if (ticker.contains(mx, my)) {
            hub.click();
            hub.openPost(0);
            return true;
        }
        return false;
    }
}

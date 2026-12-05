package ro.solarstudios.flowcity.menu.hub;

import net.minecraft.client.gui.screens.Screen;

/** Ce ofera ecranul principal paginilor: navigare, sunet, linkuri, conectare, ecrane secundare. */
public interface Hub {
    int HOME = 0;
    int PLAY = 1;
    int NEWS = 2;
    int CHANGELOG = 3;
    int SETTINGS = 4;
    int COMMUNITY = 7;

    void go(int page);

    /** Deschide pagina de stiri direct pe o postare. */
    void openPost(int index);

    void click();

    void openUrl(String url);
    void openDiscord();

    /** Porneste intrarea pe server (verificari, regulament, conectare). */
    void join();

    void openScreen(Screen s);

    /** Ecranul principal (parintele ecranelor secundare). */
    Screen self();

    /** Porneste conectarea reala la server (dupa verificari). */
    void connectNow();

    String ip();

    float scale();

    /** Setarile s-au schimbat (animatii, muzica, scara): aplica-le acum. */
    void settingsChanged();

    /** Cere un dialog de confirmare (titlu, text, etichete, actiuni, accent). */
    void confirm(String title, String body, String[] labels, Runnable[] actions, int def, int accent);
}

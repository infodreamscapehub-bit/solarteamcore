package ro.solarstudios.updater;

import java.io.IOException;
import java.nio.file.Path;

/** Descarcare abstracta (HTTPS real in productie, fals in teste). */
public interface Fetcher {
    interface Progress {
        void update(long done, long total);
    }

    /** Descarca url in dest (fisier nou/suprascris). */
    void download(String url, Path dest, Progress p) throws IOException;

    /** Descarca in memorie (manifest/semnatura), maxim max octeti. */
    byte[] fetchBytes(String url, int max) throws IOException;
}

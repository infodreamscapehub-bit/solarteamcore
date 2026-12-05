package ro.solarstudios.flowcity.menu.hub;

/** Derulare verticala cu inertie: rotita, tragerea barei, limite. */
public final class Scroller {
    public float off;
    public float target;
    public float max;
    public float view;
    private boolean dragging;

    public void size(float contentH, float viewH) {
        view = viewH;
        max = Math.max(0f, contentH - viewH);
        target = Math.max(0f, Math.min(max, target));
        off = Math.max(0f, Math.min(max, off));
    }

    public void reset() {
        off = 0f;
        target = 0f;
    }

    public void wheel(double delta) {
        target = Math.max(0f, Math.min(max, target - (float) delta * 26f));
    }

    public void update(float dt) {
        off += (target - off) * Math.min(1f, dt * 16f);
        if (Math.abs(target - off) < 0.1f) off = target;
    }

    /** Pornește tragerea daca (mx,my) e pe bara din dreapta (x..x+8, y..y+h). */
    public boolean press(double mx, double my, float x, float y, float h) {
        if (max <= 0f) return false;
        if (mx >= x - 3 && mx <= x + 8 && my >= y && my <= y + h) {
            dragging = true;
            drag(my, y, h);
            return true;
        }
        return false;
    }

    public boolean drag(double my, float y, float h) {
        if (!dragging) return false;
        float f = (float) ((my - y) / h);
        target = Math.max(0f, Math.min(max, f * max));
        off = target;
        return true;
    }

    public boolean release() {
        boolean d = dragging;
        dragging = false;
        return d;
    }
}

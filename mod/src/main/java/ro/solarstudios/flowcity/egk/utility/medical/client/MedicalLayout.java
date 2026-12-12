package ro.solarstudios.flowcity.egk.utility.medical.client;

import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;

record MedicalLayout(float scale, float left, float top, Rect directory, Rect detail) {
    static final int WIDTH = 640;
    static final int HEIGHT = 360;
    static final int RAIL = 112;
    static final int HEADER = 42;

    static MedicalLayout fit(int width, int height, MedicalPackets.Page page, boolean directoryVisible) {
        int n;
        float scale = Math.max(0.001f, Math.min((float)width / 640.0f, (float)height / 360.0f));
        if (!directoryVisible) {
            n = 0;
        } else {
            switch (page) {
                case CREWS: 
                case STAFF: 
                case WEEK: 
                case PAY: {
                    n = 282;
                    break;
                }
                case RANKS: 
                case CONTROL: {
                    n = 130;
                    break;
                }
                default: {
                    n = 164;
                }
            }
        }
        int directoryWidth = n;
        Rect directory = new Rect(118, 47, directoryWidth, 307);
        int x = directory.right() + (directoryVisible ? 5 : 0);
        return new MedicalLayout(scale, ((float)width - 640.0f * scale) / 2.0f, ((float)height - 360.0f * scale) / 2.0f, directory, new Rect(x, directory.y(), 640 - x - 6, directory.height()));
    }

    double x(double screenX) {
        return (screenX - (double)this.left) / (double)this.scale;
    }

    double y(double screenY) {
        return (screenY - (double)this.top) / (double)this.scale;
    }

    static int clampScroll(int first, int total, int visible) {
        return Math.max(0, Math.min(first, total - visible));
    }

    record Rect(int x, int y, int width, int height) {
        int right() {
            return this.x + this.width;
        }

        int bottom() {
            return this.y + this.height;
        }

        boolean contains(double px, double py) {
            return px >= (double)this.x && px < (double)this.right() && py >= (double)this.y && py < (double)this.bottom();
        }
    }
}

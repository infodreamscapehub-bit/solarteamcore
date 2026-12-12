package ro.solarstudios.flowcity.egk.jobs.core.model;

import java.util.ArrayList;
import java.util.List;

public class Job {
    public String id;
    public String title;
    public String category;
    public int hoursRequired;
    public String salary;
    public String difficulty;
    public String icon;
    public int fromColor;
    public int toColor;
    public String shortDesc;
    public String fullDesc;
    public List<String> tasks;
    public String location;
    public boolean isActive;
    public int parsedSalary;
    public String requiredLicense = "";
    public List<String> onLicenseAddCommands = new ArrayList<String>();
    public List<String> onLicenseRemoveCommands = new ArrayList<String>();
    public boolean hasCustomGps = false;
    public double gpsX = 0.0;
    public double gpsY = 0.0;
    public double gpsZ = 0.0;
    public String gpsWorld = "";

    public Job(String id, String title, String category, int hoursRequired, String salary, String difficulty, String icon, int fromColor, int toColor, String shortDesc, String fullDesc, List<String> tasks, String location, boolean isActive) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.hoursRequired = hoursRequired;
        this.salary = salary;
        this.difficulty = difficulty;
        this.icon = icon;
        this.fromColor = fromColor;
        this.toColor = toColor;
        this.shortDesc = shortDesc;
        this.fullDesc = fullDesc;
        this.tasks = tasks;
        this.location = location;
        this.isActive = isActive;
        int parsed = 0;
        try {
            parsed = Integer.parseInt(salary.replace(",", "").replace(".", ""));
        }
        catch (Exception exception) {
            // empty catch block
        }
        this.parsedSalary = parsed;
    }

    public Job(String id, String title, String category, int hoursRequired, String salary, String difficulty, String icon, int fromColor, int toColor, String shortDesc, String fullDesc, List<String> tasks, String location, boolean isActive, List<String> onLicenseAddCommands, List<String> onLicenseRemoveCommands) {
        this(id, title, category, hoursRequired, salary, difficulty, icon, fromColor, toColor, shortDesc, fullDesc, tasks, location, isActive);
        if (onLicenseAddCommands != null) {
            this.onLicenseAddCommands = onLicenseAddCommands;
        }
        if (onLicenseRemoveCommands != null) {
            this.onLicenseRemoveCommands = onLicenseRemoveCommands;
        }
    }

    public Job(String id, String title, String category, int hoursRequired, String salary, String difficulty, String icon, int fromColor, int toColor, String shortDesc, String fullDesc, List<String> tasks, String location, boolean isActive, List<String> onLicenseAddCommands, List<String> onLicenseRemoveCommands, String requiredLicense) {
        this(id, title, category, hoursRequired, salary, difficulty, icon, fromColor, toColor, shortDesc, fullDesc, tasks, location, isActive, onLicenseAddCommands, onLicenseRemoveCommands);
        this.requiredLicense = requiredLicense != null ? requiredLicense : "";
    }
}

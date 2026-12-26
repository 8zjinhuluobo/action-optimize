package dev.actionopt.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ActionConfig {
    private static ActionConfig instance;

    public boolean enabled = true;
    public boolean firstPerson = true;
    public boolean thirdPerson = true;
    public boolean tpLimbBend = true;
    public boolean particles = true;

    public static ActionConfig get() {
        if (instance == null) {
            instance = new ActionConfig();
            instance.load();
        }
        return instance;
    }

    private Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("action-optimize.properties");
    }

    public void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            firstPerson = Boolean.parseBoolean(p.getProperty("firstPerson", "true"));
            thirdPerson = Boolean.parseBoolean(p.getProperty("thirdPerson", "true"));
            tpLimbBend = Boolean.parseBoolean(p.getProperty("tpLimbBend", "true"));
            particles = Boolean.parseBoolean(p.getProperty("particles", "true"));
        } catch (IOException ignored) {
        }
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("firstPerson", Boolean.toString(firstPerson));
        p.setProperty("thirdPerson", Boolean.toString(thirdPerson));
        p.setProperty("tpLimbBend", Boolean.toString(tpLimbBend));
        p.setProperty("particles", Boolean.toString(particles));
        try {
            Files.createDirectories(file().getParent());
            try (OutputStream out = Files.newOutputStream(file())) {
                p.store(out, "Action Optimize client config");
            }
        } catch (IOException ignored) {
        }
    }
}

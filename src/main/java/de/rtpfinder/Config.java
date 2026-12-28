package de.rtpfinder;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rtpfinder.properties");

    public static String items = "minecraft:elytra";
    public static String timeout = "60";
    public static String nameRegex = "";

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            Properties p = new Properties();
            p.load(r);
            items = p.getProperty("items", items);
            timeout = p.getProperty("timeout", timeout);
            nameRegex = p.getProperty("nameRegex", nameRegex);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("items", items);
        p.setProperty("timeout", timeout);
        p.setProperty("nameRegex", nameRegex);
        try (Writer w = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            p.store(w, "RTP Finder");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

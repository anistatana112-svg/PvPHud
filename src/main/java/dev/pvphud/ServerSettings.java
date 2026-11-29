package dev.pvphud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Opt-in: deliberately disabled until a server admin changes the config and restarts. */
public final class ServerSettings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOG = LoggerFactory.getLogger("PvPHud");
    public boolean shareAppleCounts = false;
    public int intervalTicks = 20;
    public int maxRadiusBlocks = 24;
    public int maxTargetsPerPlayer = 8;

    public static ServerSettings load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("pvphud-server.json");
        ServerSettings result = new ServerSettings();
        try {
            Files.createDirectories(path.getParent());
            if (Files.exists(path)) {
                ServerSettings parsed = JSON.fromJson(Files.readString(path), ServerSettings.class);
                if (parsed != null) result = parsed;
            } else {
                Files.writeString(path, JSON.toJson(result));
            }
        } catch (Exception ex) {
            LOG.warn("Cannot read pvphud-server.json; sharing disabled", ex);
            return new ServerSettings();
        }
        result.intervalTicks = Math.max(10, Math.min(200, result.intervalTicks));
        result.maxRadiusBlocks = Math.max(4, Math.min(64, result.maxRadiusBlocks));
        result.maxTargetsPerPlayer = Math.max(1, Math.min(16, result.maxTargetsPerPlayer));
        return result;
    }
}

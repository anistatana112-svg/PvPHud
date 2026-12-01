package dev.pvphud.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class ClientSettings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    public boolean enabled = true;
    public boolean revealInvisible = false;
    public int chatX=0, chatY=0, scoreboardX=0, scoreboardY=0;
    public float chatScale=1f, scoreboardScale=1f;
    public void resetLayout(){ ClientSettings d=new ClientSettings(); chatX=chatY=scoreboardX=scoreboardY=0; chatScale=scoreboardScale=1f; scale=d.scale; offsetX=d.offsetX; offsetY=d.offsetY; personalScale=d.personalScale; personalX=d.personalX; personalY=d.personalY; cooldownScale=d.cooldownScale; cooldownX=d.cooldownX; cooldownY=d.cooldownY; appleScale=d.appleScale; appleX=d.appleX; appleY=d.appleY; pearlScale=d.pearlScale; pearlX=d.pearlX; pearlY=d.pearlY; }
    public boolean showPersonalHud = true;
    public float personalScale = .75f;
    public float cooldownScale = .75f;
    public int cooldownX = -105, cooldownY = 35;
    public int personalX = -160, personalY = 35;
    public boolean showAppleTimer = true, showPearlTimer = true;
    public float appleScale = 1f, pearlScale = 1f;
    public int appleX = -160, appleY = -65, pearlX = -160, pearlY = -25;
    public boolean showArmor = true;
    public boolean showHands = true;
    public boolean showDurability = true;
    public boolean showApples = true;
    public boolean showUnknownApples = true;
    public float scale = 1.0f;
    public float opacity = 0.96f;
    public int offsetX = 44;
    public int offsetY = -54;

    public static ClientSettings load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("pvphud.json");
        ClientSettings cfg = new ClientSettings();
        try {
            Files.createDirectories(path.getParent());
            if (Files.exists(path)) {
                ClientSettings read = JSON.fromJson(Files.readString(path), ClientSettings.class);
                if (read != null) cfg = read;
            } else {
                Files.writeString(path, JSON.toJson(cfg));
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("PvPHud").warn("Invalid client config, using defaults", e);
        }
        cfg.scale = safe(cfg.scale, .35f, 2f, 1f);
        cfg.opacity = safe(cfg.opacity, .3f, 1f, .88f);
        cfg.offsetX = Math.max(-800, Math.min(800, cfg.offsetX));
        cfg.offsetY = Math.max(-800, Math.min(800, cfg.offsetY));
        return cfg;
    }

    public void save() {
        try { Files.writeString(FabricLoader.getInstance().getConfigDir().resolve("pvphud.json"), JSON.toJson(this)); }
        catch (Exception e) { LoggerFactory.getLogger("PvPHud").warn("Cannot save config", e); }
    }

    private static float safe(float n, float min, float max, float fallback) {
        return Float.isFinite(n) ? Math.min(max, Math.max(min, n)) : fallback;
    }
}

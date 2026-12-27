package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class DebugManager {

    private final PiAuth plugin;
    private boolean enabled = false;

    public DebugManager(PiAuth plugin) {
        this.plugin = plugin;
    }

    public boolean toggle() {
        enabled = !enabled;
        return enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void log(String action, String details) {
        if (!enabled) return;

        Player owner = findOwner();
        if (owner == null) return;

        owner.sendMessage("§8[§6DEBUG§8] §e" + action + " §7» §f" + details);
    }

    private Player findOwner() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (AdminCheck.isOwner(p)) {
                return p;
            }
        }
        return null;
    }
}
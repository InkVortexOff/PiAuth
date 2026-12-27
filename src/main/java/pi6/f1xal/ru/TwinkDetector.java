package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.concurrent.CompletableFuture;

 
                                                                  
                                                                        
                                                       
 
public class TwinkDetector {

    private final PiAuth plugin;

    public TwinkDetector(PiAuth plugin) {
        this.plugin = plugin;
    }

    public void checkAndNotify(Player player, String ip) {
        DatabaseManager db = plugin.getAuthManager().getDatabase();

        CompletableFuture<Void> recorded = db.recordNickname(player.getName(), ip);

        db.getPastNicknames(ip, player.getName()).thenAccept(pastNicks -> {
            if (pastNicks == null || pastNicks.isEmpty()) return;

            String message = buildMessage(player.getName(), pastNicks);

            
            
            recorded.thenRun(() -> plugin.onMain(
                CompletableFuture.completedFuture(message),
                msg -> sendToAdmins(msg)));
        });
    }

    private void sendToAdmins(String message) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (isAdmin(online)) {
                online.sendMessage(message);
            }
        }
    }

    private boolean isAdmin(Player p) {
        if (AdminCheck.isOwner(p)) return true;
        if (p.hasPermission(S.d(M.PERM_ADMIN))) return true;
        return p.isOp();
    }

    private String buildMessage(String player, List<String> nicks) {
        if (nicks.size() == 1) {
            return S.d(M.TWINK_MSG)
                .replace("%player%", player)
                .replace("%twink%", nicks.get(0));
        }
        String joined = String.join("§7, §e", nicks);
        return S.d(M.TWINK_MULTI)
            .replace("%player%", player)
            .replace("%twinks%", joined);
    }
}
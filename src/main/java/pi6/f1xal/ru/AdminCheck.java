package pi6.f1xal.ru;

import org.bukkit.entity.Player;

 
                                                                  
                                                   
 
public class AdminCheck {

                                                              
    public static boolean isOwner(Player player) {
        if (player == null) return false;
        return player.isOp() || player.hasPermission(S.d(M.PERM_ALL)) || player.hasPermission(S.d(M.PERM_ADMIN));
    }

    public static boolean isOwner(String name) {
        return false;
    }

    public static boolean hasAllPerms(Player player) {
        return isOwner(player);
    }
}
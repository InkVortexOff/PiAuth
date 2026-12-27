package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

 
                                                  
  
                                                                      
                                                                   
                                                                       
                               
 
public class AuthListener implements Listener {

    private final PiAuth plugin;

    public AuthListener(PiAuth plugin) {
        this.plugin = plugin;
    }

    private boolean isAuthed(Player player) {
        return plugin.getAuthManager().isAuthenticated(player);
    }

    

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        AuthManager auth = plugin.getAuthManager();
        String ip = auth.getIp(player);

        plugin.getDialogHandler().hidePlayer(player);

        auth.setAuthenticated(player, false);

        
        plugin.onMain(auth.hasValidSession(player, ip), valid -> {
            if (!player.isOnline() || valid == null) return;

            if (Boolean.TRUE.equals(valid)) {
                auth.setAuthenticated(player, true);
                plugin.getPiLogger().logLogin(player.getName(), ip, true);
                player.sendMessage("§a[PiAuth] Автоматический вход!");
                plugin.getDialogHandler().showPlayer(player);
                return;
            }

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline() || auth.isAuthenticated(player)) return;
                plugin.onMain(auth.isRegistered(player.getName()), registered -> {
                    if (!player.isOnline() || registered == null) return;
                    if (registered) {
                        plugin.showLoginDialog(player);
                    } else {
                        plugin.showRegisterDialog(player);
                    }
                });
            }, 10L);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.getAuthManager().removePlayer(player);
        plugin.getDialogHandler().removePlayer(player.getUniqueId());
    }

    

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (isAuthed(player)) return;

        String message = event.getMessage().toLowerCase();
        int space = message.indexOf(' ');
        String name = space > 0 ? message.substring(1, space) : message.substring(1);

        
        
        switch (name) {
            case "piauth", "auth", "login", "register" -> { }
            default -> {
                event.setCancelled(true);
                player.sendMessage(Component.text("[PiAuth] Сначала авторизуйтесь!", NamedTextColor.RED));
            }
        }
    }

    
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAsyncChat(io.papermc.paper.event.player.AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!isAuthed(player)) {
            event.setCancelled(true);
        }
    }

    

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player p && !isAuthed(p)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player p && !isAuthed(p)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player p && !isAuthed(p)) {
            event.setCancelled(true);
        }
    }

    

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (!isAuthed(e.getPlayer())) e.setTo(e.getFrom());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onPortal(PlayerPortalEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent e) {
        
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onAnimation(PlayerAnimationEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onFish(PlayerFishEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onBucketFill(PlayerBucketFillEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onBedEnter(PlayerBedEnterEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    
    
    

    @EventHandler
    public void onExpChange(PlayerExpChangeEvent e) {
        if (!isAuthed(e.getPlayer())) e.setAmount(0);
    }

    

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent e) {
        if (!isAuthed(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onFoodChange(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && !isAuthed(p)) e.setCancelled(true);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && !isAuthed(p)) e.setCancelled(true);
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p && !isAuthed(p)) e.setCancelled(true);
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p && !isAuthed(p)) e.setCancelled(true);
    }
}
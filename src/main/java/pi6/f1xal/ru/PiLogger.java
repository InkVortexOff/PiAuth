package pi6.f1xal.ru;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

public class PiLogger {

    private final PiAuth plugin;

    public PiLogger(PiAuth plugin) {
        this.plugin = plugin;
    }

    public void logRegister(String nickname, String ip) {
        write("REGISTER", nickname + " from " + ip);
    }

    public void logLogin(String nickname, String ip, boolean success) {
        String status = success ? "SUCCESS" : "FAILED";
        write("LOGIN_" + status, nickname + " from " + ip);
    }

    public void logCommand(String nickname, String command) {
        write("COMMAND", nickname + " used " + command);
    }

    public void logAdmin(String admin, String command, String target) {
        write("ADMIN", admin + " used " + command + " on " + target);
    }

    public void logKick(String nickname, String reason) {
        write("KICK", nickname + " reason: " + reason);
    }

    public void logDisconnect(String nickname, String ip) {
        write("DISCONNECT", nickname + " from " + ip);
    }

    public void logSession(String nickname, String ip, long durationMinutes) {
        write("SESSION", nickname + " from " + ip + " duration: " + durationMinutes + "m");
    }

    public void logWarning(String nickname, String message) {
        write("WARNING", nickname + ": " + message);
    }

    public void logError(String context, String message) {
        write("ERROR", context + ": " + message);
    }

    private void write(String type, String message) {
        try {
            File logDir = new File(plugin.getDataFolder(), "logs");
            if (!logDir.exists()) logDir.mkdirs();

            SimpleDateFormat sdf = new SimpleDateFormat("yy-MM-dd");
            String fileName = "log-" + sdf.format(new Date()) + ".txt";
            File logFile = new File(logDir, fileName);

            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
            String timestamp = timeFormat.format(new Date());

            try (PrintWriter writer = new PrintWriter(new FileWriter(logFile, true))) {
                writer.println("[" + timestamp + "] [" + type + "] " + message);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
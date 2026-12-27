package pi6.f1xal.ru;

public class M {

    public static final String CMD_REGISTER = "register";
    public static final String CMD_LOGIN = "login";
    public static final String CMD_CHANGE = "changepassword";
    public static final String CMD_RESET = "resetpassword";
    public static final String CMD_INFO = "info";
    public static final String CMD_ALTNICKS = "altnicks";
    public static final String CMD_DEBUG = "debug";

    public static final String PERM_ADMIN = "piauth.admin";
    public static final String PERM_ALL = "piauth.*";
    public static final String PERM_USE = "piauth.use";
    public static final String PERM_SCORE = "piauth.score";
    public static final String PERM_DEBUG = "piauth.debug";

    public static final String MSG_USAGE = "§6§lPiAuth §8» §7Используйте: /piauth <register|login|changepassword|resetpassword|info|altnicks|debug>";
    public static final String MSG_PLAYERS_ONLY = "§cТолько для игроков!";
    public static final String MSG_NO_CMD = "§c§l[PiAuth] §7Такой команды не существует";
    public static final String MSG_UNKNOWN = "§6§lPiAuth §8» §7Неизвестная команда";
    public static final String MSG_ALREADY_AUTH = "§cВы уже авторизованы!";
    public static final String MSG_ALREADY_REG = "§cВы уже зарегистрированы!";
    public static final String MSG_NOT_REG = "§cИгрок не зарегистрирован!";
    public static final String MSG_FIRST_AUTH = "§cСначала авторизуйтесь!";
    public static final String MSG_REG_OK = "§a§l[PiAuth] §7Регистрация успешна!";
    public static final String MSG_LOGIN_OK = "§a§l[PiAuth] §7Вход выполнен!";
    public static final String MSG_WRONG_PASS = "§c§l[PiAuth] §7Неверный пароль!";
    public static final String MSG_OLD_WRONG = "§cСтарый пароль неверен!";
    public static final String MSG_PASS_CHANGED = "§a§l[PiAuth] §7Пароль изменён!";
    public static final String MSG_RESET_A = "§a§l[PiAuth] §7Пароль игрока ";
    public static final String MSG_RESET_B = " §7сброшен!";
    public static final String MSG_IP_LIMIT = "§cС одного IP разрешено максимум %limit% аккаунта!";
    public static final String MSG_DEBUG_ON = "§a[DEBUG] Режим отладки ВКЛЮЧЕН";
    public static final String MSG_DEBUG_OFF = "§c[DEBUG] Режим отладки ВЫКЛЮЧЕН";
    public static final String MSG_DEBUG_ONLY = "§cЭта команда доступна только владельцу";
    public static final String MSG_CONSOLE_DENY = "§cЭта команда недоступна из консоли";

    public static final String USE_REGISTER = "§c§l[PiAuth] §7Используйте: /piauth register <пароль>";
    public static final String USE_LOGIN = "§c§l[PiAuth] §7Используйте: /piauth login <пароль>";
    public static final String USE_CHANGE = "§c§l[PiAuth] §7Используйте: /piauth changepassword <старый> <новый>";
    public static final String USE_RESET = "§cИспользуйте: /piauth resetpassword <ник> <новый_пароль>";
    public static final String USE_INFO = "§cИспользуйте: /piauth info <ник>";
    public static final String USE_ALTNICKS = "§cИспользуйте: /piauth altnicks <ник>";

    public static final String INFO_HEADER = "§6§l========== PiAuth Info ==========";
    public static final String INFO_FOOTER = "§6§l=================================";
    public static final String INFO_NICK = "§7Ник: §e";
    public static final String INFO_REG = "§7Зарегистрирован: §e";
    public static final String INFO_IP = "§7Последний IP: §e";
    public static final String INFO_IP_NONE = "нет";
    public static final String INFO_LOGINS = "§7Всего входов: §e";
    public static final String INFO_SESSION = "§7Сессия активна: §e";
    public static final String INFO_YES = "да";
    public static final String INFO_NO = "нет";

    public static final String TWINK_MSG = "§6§l[PiAuth] §e%player% §7заходил ранее с ника §e%twink%";
    public static final String TWINK_MULTI = "§6§l[PiAuth] §e%player% §7заходил ранее с ников: §e%twinks%";
    public static final String ALT_HEADER = "§6§l========== AltNicks: %player% ==========";
    public static final String ALT_FOOTER = "§6§l==========================================";
    public static final String ALT_IP_LINE = "§7IP: §e%ip% §8(посл. %date%) §7Ники: §e%nicks%";
    public static final String ALT_NONE = "§cУ игрока нет записей в истории";

    public static final String SQL_IP_HISTORY_GET = "SELECT nickname FROM ip_history WHERE ip = ? ORDER BY last_seen DESC";
    public static final String SQL_IP_HISTORY_UPSERT = "INSERT INTO ip_history (ip, nickname, first_seen, last_seen) VALUES (?, ?, ?, ?) ON CONFLICT(ip, nickname) DO UPDATE SET last_seen = ?";
    public static final String SQL_IP_GET_FOR_NICK = "SELECT DISTINCT ip FROM ip_history WHERE nickname = ?";
    public static final String SQL_IP_GET_ALL_NICKS = "SELECT nickname FROM ip_history WHERE ip = ? ORDER BY last_seen DESC";
    public static final String SQL_IP_GET_LAST_SEEN = "SELECT MAX(last_seen) FROM ip_history WHERE ip = ? AND nickname = ?";
}
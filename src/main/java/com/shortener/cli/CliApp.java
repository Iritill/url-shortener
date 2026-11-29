package com.shortener.cli;

import com.shortener.core.model.AppConfig;
import com.shortener.core.exception.AuthRequiredException;
import com.shortener.core.utils.DurationParser;
import com.shortener.core.model.Link;
import com.shortener.core.service.LinkServiceImpl;
import com.shortener.core.exception.ShortenerException;
import com.shortener.core.opener.UrlOpener;
import com.shortener.core.service.UserServiceImpl;
import com.shortener.core.exception.ValidationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class CliApp {

    private static final Set<String> NO_OPTIONS = Set.of();
    private static final Set<String> LIMIT_AND_TTL = Set.of("limit", "ttl");

    private final LinkServiceImpl links;
    private final UserServiceImpl users;
    private final UrlOpener opener;
    private final AppConfig config;
    private final Clock clock;
    private final BufferedReader in;
    private final PrintStream out;
    private UUID currentUser;

    public CliApp(
            LinkServiceImpl links,
            UserServiceImpl users,
            UrlOpener opener,
            AppConfig config,
            Clock clock,
            InputStream input,
            PrintStream out) {
        this.links = links;
        this.users = users;
        this.opener = opener;
        this.config = config;
        this.clock = clock;
        this.in = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        this.out = out;
    }

    public void run() throws IOException {
        out.println("Сервис коротких ссылок. Введите help, чтобы увидеть список команд.");
        while (true) {
            out.print("> ");
            out.flush();
            String line = in.readLine();
            if (line == null || !execute(line)) {
                break;
            }
        }
        out.println("До свидания!");
    }

    public boolean execute(String line) {
        List<String> tokens = Arrays.stream(line.trim().split("\\s+")).filter(s -> !s.isEmpty()).toList();
        if (tokens.isEmpty()) {
            return true;
        }
        String command = tokens.get(0).toLowerCase(Locale.ROOT);
        List<String> rest = tokens.subList(1, tokens.size());
        try {
            switch (command) {
                case "help" -> printHelp();
                case "exit", "quit" -> {
                    return false;
                }
                case "register" -> register();
                case "login" -> login(rest);
                case "logout" -> logout();
                case "whoami" -> whoami();
                case "create" -> create(rest);
                case "open" -> open(rest);
                case "list" -> list();
                case "info" -> info(rest);
                case "edit" -> edit(rest);
                case "delete" -> delete(rest);
                default -> out.println("Неизвестная команда \"" + command + "\". Введите help.");
            }
        } catch (ShortenerException e) {
            out.println("Ошибка: " + e.getMessage());
        } catch (RuntimeException e) {
            out.println("Внутренняя ошибка: " + e);
        }
        return true;
    }

    private void printHelp() {
        out.println("Команды:");
        out.println("  register                                 создать пользователя и войти (будет выдан UUID)");
        out.println("  login <uuid>                             войти под существующим пользователем");
        out.println("  logout                                   выйти");
        out.println("  whoami                                   показать текущего пользователя");
        out.println("  create <url> [--limit N] [--ttl 2h]      создать короткую ссылку");
        out.println("  open <код | короткая-ссылка>             перейти по ссылке (открывает браузер)");
        out.println("  list                                     мои ссылки");
        out.println("  info <код>                               подробности о моей ссылке");
        out.println("  edit <код> [--limit N] [--ttl 2h]        изменить лимит и/или срок жизни (только владелец)");
        out.println("  delete <код>                             удалить ссылку (только владелец)");
        out.println("  help, exit                               справка, выход");
        out.println("Примеры:");
        out.println("  create https://example.com/page --limit 5 --ttl 30m");
        out.println("  edit aB3dE9x --limit 20");
        out.println("Срок: <число><s|m|h|d>, например 30s, 15m, 2h, 7d. По умолчанию: лимит "
                + config.defaultMaxClicks() + ", срок " + DurationParser.format(config.defaultTtl()) + ".");
    }

    private void register() {
        currentUser = users.register();
        out.println("Создан пользователь. Ваш UUID: " + currentUser);
        out.println("Сохраните его: он нужен для входа (login) и подтверждает права владельца.");
    }

    private void login(List<String> args) {
        String raw = CommandArgs.parse(args, NO_OPTIONS).single("UUID", "login <uuid>");
        UUID id;
        try {
            id = UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Некорректный UUID: " + raw);
        }
        if (!users.exists(id)) {
            throw new ValidationException("Пользователь с таким UUID не найден. Создайте нового: register.");
        }
        currentUser = id;
        out.println("Вы вошли как " + id);
    }

    private void logout() {
        currentUser = null;
        out.println("Вы вышли.");
    }

    private void whoami() {
        out.println(currentUser == null ? "Вы не вошли. Используйте register или login <uuid>."
                : "Вы: " + currentUser);
    }

    private void create(List<String> args) {
        UUID owner = requireUser();
        CommandArgs parsed = CommandArgs.parse(args, LIMIT_AND_TTL);
        String url = parsed.single("URL", "create <url> [--limit N] [--ttl 2h]");
        Integer limit = parsed.intOption("limit");
        Duration ttl = parsed.options().containsKey("ttl") ? DurationParser.parse(parsed.options().get("ttl")) : null;
        Link link = links.create(owner, url, limit, ttl);
        out.println("Ссылка создана: " + config.shortUrl(link.code()));
        printDetails(link);
    }

    private void open(List<String> args) {
        String code = extractCode(CommandArgs.parse(args, NO_OPTIONS).single("код ссылки", "open <код>"));
        String url = links.open(code);
        out.println("Открываю: " + url);
        opener.open(url);
    }

    private void list() {
        UUID owner = requireUser();
        List<Link> mine = links.list(owner);
        if (mine.isEmpty()) {
            out.println("У вас пока нет ссылок. Создайте: create <url>.");
            return;
        }
        for (Link link : mine) {
            out.println(config.shortUrl(link.code()) + " -> " + link.originalUrl()
                    + "  [переходы " + link.clicks() + "/" + link.maxClicks()
                    + ", осталось " + remaining(link) + "]");
        }
    }

    private void info(List<String> args) {
        UUID owner = requireUser();
        String code = extractCode(CommandArgs.parse(args, NO_OPTIONS).single("код ссылки", "info <код>"));
        Link link = links.info(owner, code);
        out.println(config.shortUrl(link.code()) + " -> " + link.originalUrl());
        printDetails(link);
    }

    private void edit(List<String> args) {
        UUID owner = requireUser();
        CommandArgs parsed = CommandArgs.parse(args, LIMIT_AND_TTL);
        String code = extractCode(parsed.single("код ссылки", "edit <код> [--limit N] [--ttl 2h]"));
        Integer limit = parsed.intOption("limit");
        Duration ttl = parsed.options().containsKey("ttl") ? DurationParser.parse(parsed.options().get("ttl")) : null;
        Link link = links.update(owner, code, limit, ttl);
        out.println("Ссылка обновлена: " + config.shortUrl(link.code()));
        printDetails(link);
    }

    private void delete(List<String> args) {
        UUID owner = requireUser();
        String code = extractCode(CommandArgs.parse(args, NO_OPTIONS).single("код ссылки", "delete <код>"));
        links.delete(owner, code);
        out.println("Ссылка " + config.shortUrl(code) + " удалена.");
    }

    private void printDetails(Link link) {
        out.println("  Переходы: " + link.clicks() + "/" + link.maxClicks());
        out.println("  Истекает через: " + remaining(link));
    }

    private String remaining(Link link) {
        return DurationParser.format(Duration.between(clock.instant(), link.expiresAt()));
    }

    private UUID requireUser() {
        if (currentUser == null) {
            throw new AuthRequiredException();
        }
        return currentUser;
    }

    private String extractCode(String value) {
        return value.startsWith(config.baseUrl()) ? value.substring(config.baseUrl().length()) : value;
    }
}

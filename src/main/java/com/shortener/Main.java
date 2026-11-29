package com.shortener;

import com.shortener.cli.CliApp;
import com.shortener.core.model.AppConfig;
import com.shortener.core.service.LinkServiceImpl;
import com.shortener.core.service.UserServiceImpl;
import com.shortener.core.utils.ConfigLoader;
import com.shortener.core.notifier.ConsoleNotifier;
import com.shortener.core.opener.DesktopUrlOpener;
import com.shortener.core.ExpirationScheduler;
import com.shortener.core.dao.InMemoryLinkRepository;
import com.shortener.core.generator.RandomCodeGenerator;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        AppConfig config;
        try {
            config = ConfigLoader.load(resolveConfigPath(args));
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Ошибка конфигурации: " + e.getMessage());
            System.exit(1);
            return;
        }

        Clock clock = Clock.systemUTC();
        LinkServiceImpl linkServiceImpl = new LinkServiceImpl(
                new InMemoryLinkRepository(),
                new RandomCodeGenerator(),
                new ConsoleNotifier(out, config),
                config,
                clock);

        try (ExpirationScheduler scheduler = new ExpirationScheduler(linkServiceImpl, config.cleanupInterval())) {
            scheduler.start();
            new CliApp(linkServiceImpl, new UserServiceImpl(), new DesktopUrlOpener(out), config, clock, System.in, out)
                    .run();
        }
    }

    private static Path resolveConfigPath(String[] args) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals("--config")) {
                return Path.of(args[i + 1]);
            }
        }
        Path local = Path.of("app.properties");
        return Files.isRegularFile(local) ? local : null;
    }
}

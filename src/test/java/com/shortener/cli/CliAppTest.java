package com.shortener.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shortener.core.model.AppConfig;
import com.shortener.core.service.LinkServiceImpl;
import com.shortener.core.TestSupport;
import com.shortener.core.TestSupport.MutableClock;
import com.shortener.core.TestSupport.RecordingOpener;
import com.shortener.core.TestSupport.SequenceCodeGenerator;
import com.shortener.core.service.UserServiceImpl;
import com.shortener.core.notifier.ConsoleNotifier;
import com.shortener.core.dao.InMemoryLinkRepository;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CliAppTest {

    private static final Pattern UUID_PATTERN =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private final AppConfig config = TestSupport.config();
    private final MutableClock clock = new MutableClock();
    private final RecordingOpener opener = new RecordingOpener();
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    private CliApp app;

    @BeforeEach
    void setUp() {
        app = newApp(new ByteArrayInputStream(new byte[0]));
    }

    private CliApp newApp(InputStream input) {
        LinkServiceImpl service = new LinkServiceImpl(new InMemoryLinkRepository(),
                new SequenceCodeGenerator("code001", "code002", "code003"),
                new ConsoleNotifier(out, config), config, clock);
        return new CliApp(service, new UserServiceImpl(), opener, config, clock, input, out);
    }

    private String output() {
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private String lastUuid() {
        Matcher matcher = UUID_PATTERN.matcher(output());
        String last = null;
        while (matcher.find()) {
            last = matcher.group();
        }
        return last;
    }

    private static int countOccurrences(String text, String part) {
        int count = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            count++;
        }
        return count;
    }

    @Test
    void fullScenarioFromScriptedInput() throws IOException {
        String script = String.join("\n",
                "register",
                "create https://example.com/a --limit 2 --ttl 30m",
                "open code001",
                "open https://sho.rt/code001",
                "open code001",
                "list",
                "exit") + "\n";
        app = newApp(new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)));

        app.run();

        assertEquals(2, opener.opened.size());
        assertEquals("https://example.com/a", opener.opened.get(0));
        String text = output();
        assertTrue(text.contains("Ссылка создана: https://sho.rt/code001"));
        assertTrue(text.contains("[УВЕДОМЛЕНИЕ] Лимит переходов исчерпан"));
        assertTrue(text.contains("Лимит переходов (2) по ссылке \"code001\" исчерпан"));
        assertTrue(text.contains("[переходы 2/2"));
        assertTrue(text.contains("До свидания!"));
    }

    @Test
    void helpShowsCommandsAndExamples() {
        assertTrue(app.execute("help"));

        String text = output();
        for (String command : new String[] {"register", "login", "create", "open", "list", "edit", "delete"}) {
            assertTrue(text.contains(command), command);
        }
        assertTrue(text.contains("Примеры"));
    }

    @Test
    void unknownCommandGivesHint() {
        app.execute("fly");

        assertTrue(output().contains("Неизвестная команда"));
        assertTrue(output().contains("help"));
    }

    @Test
    void createRequiresLogin() {
        app.execute("create https://example.com");

        assertTrue(output().contains("Ошибка:"));
        assertTrue(output().contains("register"));
    }

    @Test
    void invalidInputDoesNotCrash() {
        app.execute("register");
        for (String line : new String[] {
            "create", "create not-a-url", "create https://e.com --limit abc", "create https://e.com --limit",
            "create https://e.com --ttl 5x", "create https://e.com --bogus 1", "edit", "edit code001 --limit 5",
            "delete nope", "login not-a-uuid", "open"}) {
            assertTrue(app.execute(line), line);
        }
        assertFalse(output().contains("Внутренняя ошибка"));
        assertTrue(output().contains("Ошибка:"));
    }

    @Test
    void onlyOwnerCanEditAndDelete() {
        app.execute("register");
        String ownerId = lastUuid();
        app.execute("create https://example.com/a --limit 1");

        app.execute("register");
        app.execute("edit code001 --limit 50");
        app.execute("delete code001");
        assertEquals(2, countOccurrences(output(), "принадлежит другому пользователю"));

        app.execute("login " + ownerId);
        app.execute("edit code001 --limit 50");
        app.execute("delete code001");
        assertTrue(output().contains("Ссылка обновлена"));
        assertTrue(output().contains("sho.rt/code001 удалена"));
    }

    @Test
    void usersAreIsolatedAndCanHaveSeveralLinks() {
        app.execute("register");
        String alice = lastUuid();
        app.execute("create https://example.com/1");
        app.execute("create https://example.com/2");
        app.execute("register");
        app.execute("create https://example.com/3");
        buffer.reset();

        app.execute("list");
        String bobList = output();
        assertTrue(bobList.contains("example.com/3"));
        assertFalse(bobList.contains("example.com/1"));

        buffer.reset();
        app.execute("login " + alice);
        app.execute("list");
        String aliceList = output();
        assertTrue(aliceList.contains("example.com/1") && aliceList.contains("example.com/2"));
        assertFalse(aliceList.contains("example.com/3"));
    }

    @Test
    void expiredLinkIsReportedAndRemoved() {
        app.execute("register");
        app.execute("create https://example.com --ttl 1m");
        clock.advance(Duration.ofMinutes(2));

        app.execute("open code001");
        app.execute("open code001");

        String text = output();
        assertTrue(text.contains("[УВЕДОМЛЕНИЕ] Срок жизни ссылки"));
        assertTrue(text.contains("истёк, ссылка удалена"));
        assertTrue(text.contains("не найдена или уже удалена"));
        assertTrue(opener.opened.isEmpty());
    }

    @Test
    void loginWithUnknownUuidIsRejected() {
        app.execute("login 123e4567-e89b-12d3-a456-426614174000");

        assertTrue(output().contains("не найден"));
    }

    @Test
    void exitStopsLoop() {
        assertFalse(app.execute("exit"));
        assertFalse(app.execute("QUIT"));
        assertTrue(app.execute("   "));
    }
}

package com.shortener.core.opener;

import java.awt.Desktop;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;

public class DesktopUrlOpener implements UrlOpener {

    private final PrintStream out;

    public DesktopUrlOpener(PrintStream out) {
        this.out = out;
    }

    @Override
    public void open(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
                return;
            }
        } catch (IOException | RuntimeException e) {
            // переходим к запасному варианту ниже
        }
        out.println("Не удалось открыть браузер автоматически. Перейдите по адресу вручную: " + url);
    }
}

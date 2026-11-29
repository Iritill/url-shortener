package com.shortener.cli;

import com.shortener.core.exception.ValidationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

record CommandArgs(List<String> positional, Map<String, String> options) {

    static CommandArgs parse(List<String> tokens, Set<String> allowedOptions) {
        List<String> positional = new ArrayList<>();
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (!token.startsWith("--")) {
                positional.add(token);
                continue;
            }
            String name = token.substring(2);
            if (!allowedOptions.contains(name)) {
                throw new ValidationException("Неизвестная опция --" + name + " для этой команды.");
            }
            if (i + 1 >= tokens.size() || tokens.get(i + 1).startsWith("--")) {
                throw new ValidationException("Для опции --" + name + " нужно указать значение.");
            }
            options.put(name, tokens.get(++i));
        }
        return new CommandArgs(positional, options);
    }

    String single(String what, String usage) {
        if (positional.size() != 1) {
            throw new ValidationException("Укажите " + what + ". Использование: " + usage);
        }
        return positional.get(0);
    }

    Integer intOption(String name) {
        String value = options.get(name);
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            throw new ValidationException("Опция --" + name + " должна быть целым числом, а не \"" + value + "\".");
        }
    }
}

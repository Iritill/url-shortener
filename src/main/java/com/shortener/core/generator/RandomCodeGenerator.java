package com.shortener.core.generator;

import java.security.SecureRandom;
import java.util.Random;

public class RandomCodeGenerator implements CodeGenerator {

    private static final String ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private final Random random;

    public RandomCodeGenerator() {
        this(new SecureRandom());
    }

    public RandomCodeGenerator(Random random) {
        this.random = random;
    }

    @Override
    public String next(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}

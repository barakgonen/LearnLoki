package com.example.logs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

import java.util.List;
import java.util.UUID;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws InterruptedException {
        String serviceName = System.getenv().getOrDefault("APP_NAME", "unknown-service");
        List<Level> levels = List.of(Level.DEBUG, Level.INFO, Level.WARN, Level.ERROR, Level.TRACE);
        while (true) {
            int levelIndex = getRandomNumber(0, levels.size());

            String value = UUID.randomUUID().toString();
            log.atLevel(levels.get(levelIndex)).log("randomMessage={}", value);
            Thread.sleep(getRandomNumber(10, 1000));
        }
    }

    public static int getRandomNumber(int min, int max) {
        return (int) ((Math.random() * (max - min)) + min);
    }
}
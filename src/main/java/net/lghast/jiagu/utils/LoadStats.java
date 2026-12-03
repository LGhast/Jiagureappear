package net.lghast.jiagu.utils;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class LoadStats {
    private static final Logger LOGGER = LogManager.getLogger();

    private final String name;
    private int loaded;
    private int skipped;

    public LoadStats(String name) {
        this.name = name;
    }

    public void loaded() {
        loaded++;
    }

    public void skip(String source, String key, String reason) {
        skipped++;
        LOGGER.warn("{}: skipped '{}' in {}: {}", name, key, source, reason);
    }

    public void duplicate(String source, String key) {
        skipped++;
        LOGGER.warn("{}: duplicate '{}' in {} ignored", name, key, source);
    }

    public void log() {
        LOGGER.info("{}: loaded {}, skipped {}", name, loaded, skipped);
    }
}

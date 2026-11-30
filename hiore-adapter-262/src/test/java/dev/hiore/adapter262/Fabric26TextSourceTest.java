package dev.hiore.adapter262;

import dev.hiore.components.platform.SimpleText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Fabric26TextSourceTest {
    @Test
    void resolvesMissingTranslationsToKey() {
        Fabric26TextSource source = new Fabric26TextSource();
        assertEquals("hiore.missing.test", source.resolve(new SimpleText("hiore.missing.test", List.of())));
    }
}
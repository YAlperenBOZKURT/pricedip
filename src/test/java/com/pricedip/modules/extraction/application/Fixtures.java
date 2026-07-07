package com.pricedip.modules.extraction.application;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

final class Fixtures {

    private Fixtures() {
    }

    static Document load(String name) {
        String path = "/fixtures/" + name;
        try (InputStream in = Fixtures.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing fixture " + path);
            }
            return Jsoup.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), "https://shop.example.com/p/1");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

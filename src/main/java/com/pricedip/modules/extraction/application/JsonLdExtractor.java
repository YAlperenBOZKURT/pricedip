package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;
import com.pricedip.modules.extraction.domain.PriceExtractor;
import com.pricedip.modules.extraction.domain.PriceParser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Reads schema.org Product data from ld+json blocks: @graph wrappers, offer arrays, AggregateOffer, string prices. */
@Component
@Order(20)
public class JsonLdExtractor implements PriceExtractor {

    private final ObjectMapper objectMapper;

    public JsonLdExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<ExtractedPrice> extract(Document document, ExtractionContext context) {
        for (Element script : document.select("script[type=application/ld+json]")) {
            JsonNode root;
            try {
                root = objectMapper.readTree(script.data());
            } catch (Exception e) {
                continue; // malformed block, try the next one
            }
            for (JsonNode candidate : flatten(root)) {
                // ProductGroup: variant listings (akakce started using this in 2026);
                // the AggregateOffer with lowPrice sits directly on the group node
                if (!hasType(candidate, "Product") && !hasType(candidate, "ProductGroup")) {
                    continue;
                }
                Optional<ExtractedPrice> extracted = fromProduct(candidate);
                if (extracted.isPresent()) {
                    return extracted;
                }
            }
        }
        return Optional.empty();
    }

    private List<JsonNode> flatten(JsonNode root) {
        List<JsonNode> out = new ArrayList<>();
        collect(root, out, 0);
        return out;
    }

    private void collect(JsonNode node, List<JsonNode> out, int depth) {
        if (node == null || depth > 3) {
            return;
        }
        if (node.isArray()) {
            node.forEach(child -> collect(child, out, depth + 1));
            return;
        }
        if (node.isObject()) {
            out.add(node);
            if (node.has("@graph")) {
                collect(node.get("@graph"), out, depth + 1);
            }
        }
    }

    private boolean hasType(JsonNode node, String type) {
        JsonNode typeNode = node.get("@type");
        if (typeNode == null) {
            return false;
        }
        if (typeNode.isTextual()) {
            return matchesType(typeNode.asText(), type);
        }
        if (typeNode.isArray()) {
            for (JsonNode t : typeNode) {
                if (t.isTextual() && matchesType(t.asText(), type)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean matchesType(String actual, String expected) {
        return actual.equals(expected) || actual.endsWith("/" + expected);
    }

    private Optional<ExtractedPrice> fromProduct(JsonNode product) {
        JsonNode offers = product.get("offers");
        if (offers == null) {
            return Optional.empty();
        }
        if (offers.isArray()) {
            for (JsonNode offer : offers) {
                Optional<ExtractedPrice> extracted = fromOffer(offer);
                if (extracted.isPresent()) {
                    return extracted;
                }
            }
            return Optional.empty();
        }
        return fromOffer(offers);
    }

    private Optional<ExtractedPrice> fromOffer(JsonNode offer) {
        if (offer == null || !offer.isObject()) {
            return Optional.empty();
        }
        Optional<BigDecimal> price = parsePriceNode(offer.get("price"))
                .or(() -> parsePriceNode(offer.get("lowPrice")));
        if (price.isEmpty()) {
            return Optional.empty();
        }
        String currency = offer.hasNonNull("priceCurrency") ? offer.get("priceCurrency").asText() : null;
        Boolean inStock = parseAvailability(offer.get("availability"));

        // comparison sites put currency/availability on the nested per-shop
        // offers; the first nested offer is the one matching lowPrice
        JsonNode nested = offer.get("offers");
        if (nested != null && nested.isArray() && !nested.isEmpty()) {
            JsonNode cheapest = nested.get(0);
            if (currency == null && cheapest.hasNonNull("priceCurrency")) {
                currency = cheapest.get("priceCurrency").asText();
            }
            if (inStock == null) {
                inStock = parseAvailability(cheapest.get("availability"));
            }
        }
        return Optional.of(new ExtractedPrice(price.get(), currency, inStock, name()));
    }

    private Optional<BigDecimal> parsePriceNode(JsonNode priceNode) {
        if (priceNode == null || priceNode.isNull()) {
            return Optional.empty();
        }
        if (priceNode.isNumber()) {
            BigDecimal value = priceNode.decimalValue();
            return value.signum() > 0
                    ? Optional.of(value.setScale(2, java.math.RoundingMode.HALF_UP))
                    : Optional.empty();
        }
        return PriceParser.parse(priceNode.asText());
    }

    private Boolean parseAvailability(JsonNode availability) {
        if (availability == null || !availability.isTextual()) {
            return null;
        }
        String value = availability.asText();
        if (value.contains("InStock") || value.contains("LimitedAvailability")) {
            return true;
        }
        if (value.contains("OutOfStock") || value.contains("SoldOut") || value.contains("Discontinued")) {
            return false;
        }
        return null;
    }

    @Override
    public String name() {
        return "json-ld";
    }
}

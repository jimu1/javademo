package com.example.javademo.diagnosis;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.ParserConfig;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Imports partner config produced by the legacy system's Fastjson-based export.
 * The payload is parsed with Fastjson so field names and shape quirks stay
 * compatible, but only ever as plain JSON maps.
 *
 * <p>Security note: the same autoType risk that applies to
 * {@link com.example.javademo.partner.PartnerOrderPreviewService} applies here —
 * a payload carrying an attacker-influenced {@code @type} must never be used to
 * instantiate a class. We parse with a dedicated {@link ParserConfig} that has
 * autoType disabled; a {@code @type} then fails the parse (it is not honored).
 */
@Component
public class PartnerConfigImporter {

    private static final ParserConfig PARSER_CONFIG = new ParserConfig();

    static {
        PARSER_CONFIG.setAutoTypeSupport(false);
    }

    private final PartnerService partnerService;
    private final DiagnosisProperties properties;

    public PartnerConfigImporter(PartnerService partnerService, DiagnosisProperties properties) {
        this.partnerService = partnerService;
        this.properties = properties;
    }

    public ImportResult importConfig(String rawJson) {
        if (rawJson == null || rawJson.getBytes(StandardCharsets.UTF_8).length > properties.getImportMaxBytes()) {
            throw new PartnerValidationException(
                    "Import payload exceeds max size " + properties.getImportMaxBytes() + " bytes");
        }

        Object parsed;
        try {
            parsed = JSON.parse(rawJson, PARSER_CONFIG);
        } catch (JSONException e) {
            throw new PartnerValidationException("Malformed config JSON: " + e.getMessage());
        }

        List<Object> items = extractItems(parsed);
        int imported = 0;
        List<ImportResult.ImportFailure> failed = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            try {
                PartnerFields fields = extractFields(items.get(index));
                partnerService.createPartner(fields.name(), fields.address(), fields.command());
                imported++;
            } catch (PartnerValidationException e) {
                failed.add(new ImportResult.ImportFailure(index, e.getMessage()));
            }
        }
        return new ImportResult(imported, failed);
    }

    /**
     * Accepts the three shapes the legacy export could have produced: a bare
     * array of partners, a single partner object, or an object wrapping the
     * array under a {@code partners} key.
     */
    private static List<Object> extractItems(Object parsed) {
        if (parsed instanceof JSONArray array) {
            return new ArrayList<>(array);
        }
        if (parsed instanceof JSONObject object) {
            JSONArray wrapped = object.getJSONArray("partners");
            if (wrapped != null) {
                return new ArrayList<>(wrapped);
            }
            return List.of(object);
        }
        throw new PartnerValidationException("Config JSON must be an object or an array of partner objects");
    }

    private static PartnerFields extractFields(Object item) {
        if (!(item instanceof JSONObject object)) {
            throw new PartnerValidationException("partner entry is not an object");
        }
        String name = firstNonBlank(object.getString("name"), object.getString("partnerName"));
        String address = firstNonBlank(object.getString("address"),
                object.getString("url"), object.getString("serviceUrl"));
        Object command = object.get("command") != null ? object.get("command") : object.get("healthCheckCommand");
        return new PartnerFields(name, address, command);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private record PartnerFields(String name, String address, Object command) {
    }
}

package com.example.javademo.diagnosis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.javademo.web.AuditLogger;
import java.util.List;
import org.junit.jupiter.api.Test;

class PartnerConfigImporterTest {

    private final PartnerRepository repository = new PartnerRepository();
    private final DiagnosisProperties properties = new DiagnosisProperties();
    private final PartnerService partnerService = new PartnerService(repository, properties, new AuditLogger());
    private final PartnerConfigImporter importer = new PartnerConfigImporter(partnerService, properties);

    @Test
    void importsArrayWithStringAndArrayCommands() {
        String json = """
                [
                  {"name":"A","address":"https://a.example.com","command":"/bin/echo hello"},
                  {"name":"B","serviceUrl":"https://b.example.com","command":["/bin/echo","world"]}
                ]
                """;
        ImportResult result = importer.importConfig(json);
        assertEquals(2, result.imported());
        assertTrue(result.failed().isEmpty());
        Partner a = repository.list().get(0);
        assertEquals("A", a.name());
        assertEquals(List.of("/bin/echo", "hello"), a.command());
        Partner b = repository.list().get(1);
        assertEquals("https://b.example.com", b.address());
        assertEquals(List.of("/bin/echo", "world"), b.command());
    }

    @Test
    void importsSingleObjectWithAliasesAndWrapper() {
        String single = "{\"partnerName\":\"Solo\",\"url\":\"https://solo.example.com\",\"command\":\"/usr/bin/true\"}";
        assertEquals(1, importer.importConfig(single).imported());
        Partner p = repository.list().get(0);
        assertEquals("Solo", p.name());
        assertEquals("https://solo.example.com", p.address());

        String wrapped = "{\"partners\":[{\"name\":\"Wrapped\",\"address\":\"https://w.example.com\",\"command\":\"/bin/echo ok\"}]}";
        ImportResult result = importer.importConfig(wrapped);
        assertEquals(1, result.imported());
        assertEquals("Wrapped", repository.list().get(1).name());
    }

    @Test
    void rejectsTypeWithoutInstantiating() {
        String json = """
                {"@type":"java.lang.Runtime","name":"X","address":"https://x.example.com","command":"/bin/echo hi"}
                """;
        assertThrows(PartnerValidationException.class, () -> importer.importConfig(json));
        assertTrue(repository.list().isEmpty());
    }

    @Test
    void rejectsMalformedJson() {
        assertThrows(PartnerValidationException.class, () -> importer.importConfig("not json"));
    }

    @Test
    void rejectsOversizedPayload() {
        properties.setImportMaxBytes(16);
        String json = "{\"name\":\"A\",\"address\":\"https://a.example.com\",\"command\":\"/bin/echo\"}";
        assertThrows(PartnerValidationException.class, () -> importer.importConfig(json));
    }

    @Test
    void reportsPerItemFailures() {
        String json = """
                [
                  {"name":"Good","address":"https://good.example.com","command":"/bin/echo ok"},
                  {"name":"","address":"https://bad.example.com","command":"/bin/echo"},
                  {"name":"NoAddress","address":"","command":"/bin/echo"}
                ]
                """;
        ImportResult result = importer.importConfig(json);
        assertEquals(1, result.imported());
        assertEquals(2, result.failed().size());
        assertEquals(1, result.failed().get(0).index());
    }

    @Test
    void honorsPartnerLimit() {
        properties.setMaxPartners(1);
        String json = """
                [
                  {"name":"A","address":"https://a.example.com","command":"/bin/echo"},
                  {"name":"B","address":"https://b.example.com","command":"/bin/echo"}
                ]
                """;
        ImportResult result = importer.importConfig(json);
        assertEquals(1, result.imported());
        assertEquals(1, result.failed().size());
        assertTrue(result.failed().get(0).reason().contains("limit"));
    }
}

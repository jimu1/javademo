package com.example.javademo.partnersync;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class PartnerSyncServiceTest {
    private PartnerSyncService service() { return new PartnerSyncService(new PartnerSyncStore(), new ObjectMapper()); }

    @Test void rejectsPrivateCallbackAndInvalidSort() {
        PartnerSyncService service=service();
        assertThrows(PartnerSyncException.class,()->service.create(new SyncTaskRequest("p","http://127.0.0.1/x",Map.of(),1000,0,null)));
        assertThrows(PartnerSyncException.class,()->service.query(null,null,"name;drop","asc",1,10));
    }

    @Test void importsJsonZipAndExportsSafeCsv() throws Exception {
        PartnerSyncService service=service(); ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)) { zip.putNextEntry(new ZipEntry("partners.json"));zip.write("[{\"code\":\"p1\",\"name\":\"Alpha\",\"status\":\"active\"}]".getBytes(StandardCharsets.UTF_8));zip.closeEntry(); }
        assertEquals(Map.of("successCount",1,"failureCount",0),service.importZip(bytes.toByteArray()));
        assertEquals(1,service.query("alp","active","name","asc",1,10).size());
        assertTrue(service.export("weekly.csv",null,null,"code","asc").content().contains("Alpha"));
        assertThrows(PartnerSyncException.class,()->service.export("../secret.csv",null,null,"name","asc"));
    }

    @Test void rejectsTraversalZipEntry() throws Exception {
        PartnerSyncService service=service(); ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)) { zip.putNextEntry(new ZipEntry("../partners.json"));zip.write("[]".getBytes(StandardCharsets.UTF_8));zip.closeEntry(); }
        assertEquals(Map.of("successCount",0,"failureCount",1),service.importZip(bytes.toByteArray()));
    }
}

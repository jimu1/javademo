package com.example.javademo.partnersync;

import java.nio.charset.StandardCharsets;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/admin/partner-sync")
public class PartnerSyncController {
    private final PartnerSyncService service;
    public PartnerSyncController(PartnerSyncService service){this.service=service;}
    @PostMapping("/tasks") public SyncTask create(@RequestBody SyncTaskRequest request){return service.create(request);}
    @GetMapping("/tasks") public Object tasks(){return service.tasks();}
    @PostMapping("/tasks/{id}/trigger") public SyncResult trigger(@PathVariable long id){return service.trigger(id);}
    @GetMapping("/tasks/{id}/webhooks") public Object webhooks(@PathVariable long id){return service.webhooks(id);}
    @PostMapping(value="/imports", consumes=MediaType.APPLICATION_OCTET_STREAM_VALUE) public Object importZip(@RequestBody byte[] zip){return service.importZip(zip);}
    @PostMapping(value="/imports", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public Object importZipFile(@RequestPart("file") MultipartFile file) throws java.io.IOException{return service.importZip(file.getBytes());}
    @GetMapping("/partners") public Object query(@RequestParam(required=false) String name,@RequestParam(required=false) String status,@RequestParam(defaultValue="name") String sortBy,@RequestParam(defaultValue="asc") String sortOrder,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size){return service.query(name,status,sortBy,sortOrder,page,size);}
    @PostMapping("/reports") public SyncReport export(@RequestParam(required=false) String filename,@RequestParam(required=false) String name,@RequestParam(required=false) String status,@RequestParam(defaultValue="name") String sortBy,@RequestParam(defaultValue="asc") String sortOrder){return service.export(filename,name,status,sortBy,sortOrder);}
    @GetMapping("/reports/{filename}") public ResponseEntity<String> download(@PathVariable String filename){SyncReport report=service.report(filename);return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv; charset=UTF-8")).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(filename,StandardCharsets.UTF_8).build().toString()).body(report.content());}
    @GetMapping("/reports/{filename}/preview") public SyncReport preview(@PathVariable String filename){return service.report(filename);}
}

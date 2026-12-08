package com.example.javademo.partnersync;

import com.example.javademo.fetch.UrlValidation;
import com.example.javademo.partnerinfo.PartnerStatus;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.stereotype.Service;

@Service
public class PartnerSyncService {
    private static final int MAX_ARCHIVE = 10 * 1024 * 1024, MAX_ENTRY = 2 * 1024 * 1024;
    private final PartnerSyncStore store;
    private final ObjectMapper mapper;
    public PartnerSyncService(PartnerSyncStore store, ObjectMapper mapper) { this.store=store; this.mapper=mapper; }

    public SyncTask create(SyncTaskRequest request) {
        if (request == null || blank(request.partnerCode()) || blank(request.callbackUrl())) throw new PartnerSyncException("partnerCode and callbackUrl are required");
        validateUrl(request.callbackUrl()); if (!blank(request.notificationUrl())) validateUrl(request.notificationUrl());
        int timeout=request.timeoutMs()==null?5000:request.timeoutMs(), retries=request.retries()==null?0:request.retries();
        if(timeout<100 || timeout>60000 || retries<0 || retries>5) throw new PartnerSyncException("timeoutMs must be 100..60000 and retries 0..5");
        if(request.headers()!=null) for(var h:request.headers().entrySet()) if(blank(h.getKey())||h.getValue()==null||h.getKey().matches("(?i)host|content-length|connection|transfer-encoding")) throw new PartnerSyncException("Invalid request header");
        return store.create(request);
    }
    public List<SyncTask> tasks(){return store.tasks();}

    public SyncResult trigger(long id) {
        SyncTask t=store.task(id); Exception last=null;
        for(int attempt=0;attempt<=t.retries();attempt++) try {
            validateUrl(t.callbackUrl());
            HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofMillis(t.timeoutMs())).followRedirects(HttpClient.Redirect.NEVER).build();
            HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(t.callbackUrl())).timeout(Duration.ofMillis(t.timeoutMs())).GET();
            t.headers().forEach(b::header);
            HttpResponse<String> response=client.send(b.build(),HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if(response.statusCode()<200||response.statusCode()>=300) throw new IOException("Remote HTTP "+response.statusCode());
            List<Map<String,Object>> rows=parseRows(response.body()); store.cache(id,rows);
            SyncResult result=new SyncResult(id,"success",rows.size(),"Synchronized"); notifyAsync(t,result); return result;
        } catch(InterruptedException e){Thread.currentThread().interrupt(); last=e; break;} catch(Exception e){last=e;}
        SyncResult result=new SyncResult(id,"failed",0,last==null?"Sync failed":safeMessage(last)); notifyAsync(t,result); return result;
    }
    private List<Map<String,Object>> parseRows(String json) throws IOException {
        Object parsed=mapper.readValue(json,Object.class); List<?> input=parsed instanceof List<?> l?l:parsed instanceof Map<?,?> m&&m.get("data") instanceof List<?> l?l:null;
        if(input==null) throw new IOException("Expected JSON array or object with data array");
        if(input.size()>10000) throw new IOException("Too many records"); List<Map<String,Object>> rows=new ArrayList<>();
        for(Object o:input){if(!(o instanceof Map<?,?> m))throw new IOException("Each record must be an object"); Map<String,Object> row=new LinkedHashMap<>(); m.forEach((k,v)->row.put(String.valueOf(k),v)); rows.add(row);} return rows;
    }
    private void notifyAsync(SyncTask t, SyncResult result) {
        if(t.notificationUrl()==null)return;
        CompletableFuture.runAsync(()->{
            String status="failed", summary="Notification failed";
            try { validateUrl(t.notificationUrl()); HttpClient c=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
                String payload=mapper.writeValueAsString(result); HttpRequest r=HttpRequest.newBuilder(URI.create(t.notificationUrl())).timeout(Duration.ofSeconds(10)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(payload)).build();
                HttpResponse<String> resp=c.send(r,HttpResponse.BodyHandlers.ofString()); status=resp.statusCode()>=200&&resp.statusCode()<300?"success":"failed"; summary="HTTP "+resp.statusCode()+": "+resp.body().substring(0,Math.min(200,resp.body().length()));
            } catch(Exception e){summary=safeMessage(e);} store.webhook(t.id(),status,summary);
        });
    }
    public Map<String,Integer> importZip(byte[] bytes) {
        if(bytes==null||bytes.length==0||bytes.length>MAX_ARCHIVE)throw new PartnerSyncException("ZIP must be 1 byte to 10 MiB");
        int ok=0, failed=0, expanded=0;
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes),StandardCharsets.UTF_8)){
            ZipEntry e; while((e=zip.getNextEntry())!=null){ if(e.isDirectory())continue; String name=e.getName();
                if(name.contains("..")||name.startsWith("/")||name.contains("\\")) {failed++; continue;}
                String lower=name.toLowerCase(Locale.ROOT); if(!lower.endsWith(".json")&&!lower.endsWith(".csv")){failed++;continue;}
                ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buf=new byte[4096]; int n, size=0;
                while((n=zip.read(buf))!=-1){size+=n;expanded+=n;if(size>MAX_ENTRY||expanded>MAX_ARCHIVE)throw new PartnerSyncException("Expanded ZIP exceeds size limit");out.write(buf,0,n);}
                List<Map<String,Object>> rows=lower.endsWith(".json")?parseRows(new String(out.toByteArray(),StandardCharsets.UTF_8)):parseCsv(out.toString(StandardCharsets.UTF_8));
                for(Map<String,Object> row:rows) try { importRecord(row); ok++; } catch(RuntimeException ex){failed++;}
            }
        } catch(IOException ex){throw new PartnerSyncException("Invalid ZIP or import data");}
        return Map.of("successCount",ok,"failureCount",failed);
    }
    private List<Map<String,Object>> parseCsv(String text) throws IOException {
        String[] lines=text.split("\\R"); if(lines.length<2)throw new IOException("CSV needs header and data"); String[] headers=lines[0].split(",",-1); List<Map<String,Object>> rows=new ArrayList<>();
        for(int i=1;i<lines.length;i++){if(lines[i].isBlank())continue;String[] vals=lines[i].split(",",-1);if(vals.length!=headers.length)throw new IOException("Invalid CSV row");Map<String,Object> r=new LinkedHashMap<>();for(int j=0;j<headers.length;j++)r.put(headers[j].trim(),vals[j].trim());rows.add(r);}return rows;
    }
    private void importRecord(Map<String,Object> row){Object code=row.get("code"),name=row.get("name");if(code==null||name==null||code.toString().isBlank()||name.toString().isBlank())throw new PartnerSyncException("code and name required");store.importPartner(String.valueOf(code),row);}
    public List<Map<String,Object>> query(String name,String status,String sortBy,String sortOrder,int page,int size){
        if(page<1||size<1||size>200)throw new PartnerSyncException("page >= 1 and size 1..200 required");String key=sortBy==null?"name":sortBy; if(!Set.of("name","code","status").contains(key))throw new PartnerSyncException("sortBy must be name, code, or status");boolean desc="desc".equalsIgnoreCase(sortOrder);if(sortOrder!=null&&!Set.of("asc","desc").contains(sortOrder.toLowerCase(Locale.ROOT)))throw new PartnerSyncException("sortOrder must be asc or desc");
        PartnerStatus st=status==null?null:PartnerStatus.from(status);List<Map<String,Object>> found=new ArrayList<>(store.records());found.removeIf(r->name!=null&&!String.valueOf(r.getOrDefault("name","")).toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))||st!=null&&!st.wireValue().equalsIgnoreCase(String.valueOf(r.getOrDefault("status",""))));found.sort(Comparator.comparing(r->String.valueOf(r.getOrDefault(key,"")),String.CASE_INSENSITIVE_ORDER));if(desc)Collections.reverse(found);return found.stream().skip((long)(page-1)*size).limit(size).toList();
    }
    public SyncReport export(String filename,String name,String status,String sortBy,String sortOrder){String safe=filename==null||filename.isBlank()?"partners.csv":filename;if(!safe.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,99}\\.csv")||safe.contains(".."))throw new PartnerSyncException("filename must be a safe .csv filename");List<Map<String,Object>> rows=query(name,status,sortBy,sortOrder,1,200);StringBuilder csv=new StringBuilder("code,name,status\n");for(Map<String,Object> r:rows)csv.append(csvCell(r.get("code"))).append(',').append(csvCell(r.get("name"))).append(',').append(csvCell(r.get("status"))).append('\n');SyncReport report=new SyncReport(safe,csv.toString(),System.currentTimeMillis());store.report(report);return report;}
    public SyncReport report(String filename){return store.report(filename);} public List<WebhookRecord> webhooks(long task){store.task(task);return store.webhooks(task);}
    private String csvCell(Object o){String s=o==null?"":String.valueOf(o);return "\""+s.replace("\"","\"\"")+"\"";}
    private void validateUrl(String raw){try{URI u=URI.create(raw);UrlValidation.validateScheme(u.getScheme());UrlValidation.resolveAndCheck(u,false);}catch(RuntimeException e){throw new PartnerSyncException("Remote URL rejected: "+e.getMessage());}}
    private boolean blank(String s){return s==null||s.isBlank();} private String safeMessage(Exception e){String s=e.getMessage();return s==null?e.getClass().getSimpleName():s.substring(0,Math.min(200,s.length()));}
}

package com.example.javademo.partnersync;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class PartnerSyncStore {
    private final AtomicLong taskIds = new AtomicLong(1), webhookIds = new AtomicLong(1);
    private final Map<Long, SyncTask> tasks = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> partners = new ConcurrentHashMap<>();
    private final Map<Long, List<Map<String, Object>>> cache = new ConcurrentHashMap<>();
    private final Map<String, SyncReport> reports = new ConcurrentHashMap<>();
    private final List<WebhookRecord> webhooks = Collections.synchronizedList(new ArrayList<>());

    public SyncTask create(SyncTaskRequest r) {
        long id = taskIds.getAndIncrement();
        SyncTask task = new SyncTask(id, r.partnerCode().trim(), r.callbackUrl().trim(),
                r.headers() == null ? Map.of() : Map.copyOf(r.headers()), r.timeoutMs() == null ? 5000 : r.timeoutMs(),
                r.retries() == null ? 0 : r.retries(), blankToNull(r.notificationUrl()), System.currentTimeMillis());
        tasks.put(id, task); return task;
    }
    private String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    public SyncTask task(long id) { SyncTask t = tasks.get(id); if (t == null) throw new PartnerSyncException("Sync task not found: " + id); return t; }
    public List<SyncTask> tasks() { return tasks.values().stream().sorted(Comparator.comparingLong(SyncTask::id)).toList(); }
    public void cache(long taskId, List<Map<String,Object>> records) { cache.put(taskId, List.copyOf(records)); records.forEach(r -> { Object code=r.get("code"); if(code!=null) partners.put(String.valueOf(code), immutableCopy(r)); }); }
    public List<Map<String,Object>> records() { return partners.values().stream().map(this::immutableCopy).toList(); }
    public void importPartner(String code, Map<String,Object> record) { if (partners.putIfAbsent(code, immutableCopy(record)) != null) throw new PartnerSyncException("Duplicate code: " + code); }
    private Map<String,Object> immutableCopy(Map<String,Object> record) { return Collections.unmodifiableMap(new LinkedHashMap<>(record)); }
    public void report(SyncReport r) { reports.put(r.fileName(), r); }
    public SyncReport report(String name) { SyncReport r=reports.get(name); if(r==null) throw new PartnerSyncException("Report not found"); return r; }
    public List<SyncReport> reports() { return reports.values().stream().toList(); }
    public void webhook(long task, String status, String summary) { webhooks.add(new WebhookRecord(webhookIds.getAndIncrement(), task, status, summary, System.currentTimeMillis())); }
    public List<WebhookRecord> webhooks(long task) { return webhooks.stream().filter(w -> w.taskId()==task).toList(); }
}

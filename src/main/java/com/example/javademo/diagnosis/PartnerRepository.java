package com.example.javademo.diagnosis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * In-memory store for partners and their diagnosis history. Partners are kept in
 * a concurrent map; each partner's history is a bounded deque that keeps only the
 * latest {@link #HISTORY_LIMIT} records. Mutations take a single lock, which is
 * fine for an admin-only demo store and keeps eviction trivially correct.
 */
@Component
public class PartnerRepository {

    private static final int HISTORY_LIMIT = 20;

    private final ConcurrentMap<Long, Partner> partners = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, Deque<DiagnosisRecord>> history = new ConcurrentHashMap<>();
    private final AtomicLong partnerId = new AtomicLong(1);
    private final AtomicLong diagnosisId = new AtomicLong(1);

    public Partner create(String name, String address, List<String> command) {
        synchronized (this) {
            long id = partnerId.getAndIncrement();
            Partner partner = new Partner(id, name, address, List.copyOf(command), System.currentTimeMillis());
            partners.put(id, partner);
            history.put(id, new ArrayDeque<>());
            return partner;
        }
    }

    public Optional<Partner> findById(long id) {
        return Optional.ofNullable(partners.get(id));
    }

    public List<Partner> list() {
        return partners.values().stream()
                .sorted(java.util.Comparator.comparingLong(Partner::id))
                .toList();
    }

    public Partner update(long id, String name, String address, List<String> command) {
        synchronized (this) {
            Partner existing = partners.get(id);
            if (existing == null) {
                throw new PartnerNotFoundException(id);
            }
            Partner updated = new Partner(id, name, address, List.copyOf(command), existing.createdAt());
            partners.put(id, updated);
            return updated;
        }
    }

    /** Removes the partner and its diagnosis history. Returns false if absent. */
    public boolean delete(long id) {
        synchronized (this) {
            if (partners.remove(id) == null) {
                return false;
            }
            history.remove(id);
            return true;
        }
    }

    public int count() {
        return partners.size();
    }

    /**
     * Records a diagnosis for the partner, evicting the oldest record once the
     * per-partner history exceeds {@link #HISTORY_LIMIT}.
     */
    public DiagnosisRecord addDiagnosis(long partnerId, String status, int exitCode, long durationMs,
                                        String outputSummary) {
        synchronized (this) {
            if (!partners.containsKey(partnerId)) {
                throw new PartnerNotFoundException(partnerId);
            }
            Deque<DiagnosisRecord> deque = history.computeIfAbsent(partnerId, k -> new ArrayDeque<>());
            DiagnosisRecord record = new DiagnosisRecord(diagnosisId.getAndIncrement(), partnerId, status, exitCode,
                    durationMs, outputSummary, System.currentTimeMillis());
            deque.addLast(record);
            while (deque.size() > HISTORY_LIMIT) {
                deque.removeFirst();
            }
            return record;
        }
    }

    /** Returns the partner's diagnosis history, newest first. */
    public List<DiagnosisRecord> listDiagnoses(long partnerId) {
        synchronized (this) {
            if (!partners.containsKey(partnerId)) {
                throw new PartnerNotFoundException(partnerId);
            }
            Deque<DiagnosisRecord> deque = history.get(partnerId);
            if (deque == null) {
                return List.of();
            }
            List<DiagnosisRecord> records = new ArrayList<>(deque);
            Collections.reverse(records);
            return records;
        }
    }
}

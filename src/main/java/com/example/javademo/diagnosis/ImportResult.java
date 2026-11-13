package com.example.javademo.diagnosis;

import java.util.List;

/**
 * Outcome of a legacy config import: how many partners were created and which
 * entries failed validation (by index, with the reason).
 */
public record ImportResult(int imported, List<ImportFailure> failed) {

    public record ImportFailure(int index, String reason) {
    }
}

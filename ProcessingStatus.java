package com.courseqa.model;

/**
 * Lifecycle of an uploaded document. A document may only be searched after it
 * reaches PROCESSED.
 */
public enum ProcessingStatus {
    UPLOADED,
    PROCESSING,
    PROCESSED,
    FAILED
}

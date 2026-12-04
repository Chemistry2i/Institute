package com.server.TIMS.finance.domain;

public enum PaymentProviderEventStatus {
    RECEIVED,
    DUPLICATE,
    PROCESSED,
    FAILED,
    SIGNATURE_INVALID,
    IGNORED
}

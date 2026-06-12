package com.dispatch.common;

public final class RequestStatus {
    public static final String DRAFT = "DRAFT";
    public static final String PENDING_APPROVAL = "PENDING_APPROVAL";
    public static final String REJECTED = "REJECTED";
    public static final String PENDING_DISPATCH = "PENDING_DISPATCH";
    public static final String DISPATCHED = "DISPATCHED";
    public static final String CANCELLED = "CANCELLED";

    private RequestStatus() {}
}

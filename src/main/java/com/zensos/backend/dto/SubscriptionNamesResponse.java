package com.zensos.backend.dto;

import java.util.List;

public class SubscriptionNamesResponse {

    private final boolean success = true;
    private final List<String> names;

    public SubscriptionNamesResponse(List<String> names) {
        this.names = names;
    }

    public boolean isSuccess() {
        return success;
    }

    public List<String> getNames() {
        return names;
    }
}

package com.zensos.backend.dto;

public class AzureSubscriptionsResponse {

    private boolean success;
    private String message;
    private String resultJson;

    public static AzureSubscriptionsResponse ok(String message, String resultJson) {
        AzureSubscriptionsResponse response = new AzureSubscriptionsResponse();
        response.success = true;
        response.message = message;
        response.resultJson = resultJson;
        return response;
    }

    public static AzureSubscriptionsResponse error(String message) {
        AzureSubscriptionsResponse response = new AzureSubscriptionsResponse();
        response.success = false;
        response.message = message;
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }
}
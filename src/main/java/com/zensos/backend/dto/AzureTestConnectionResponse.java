package com.zensos.backend.dto;

import com.zensos.backend.entity.User;

public class AzureTestConnectionResponse {

    private boolean success;
    private String message;
    private String accessToken;
    private User user;

    public static AzureTestConnectionResponse ok(String message, String accessToken, User user) {
        AzureTestConnectionResponse response = new AzureTestConnectionResponse();
        response.success = true;
        response.message = message;
        response.accessToken = accessToken;
        response.user = user;
        return response;
    }

    public static AzureTestConnectionResponse error(String message) {
        AzureTestConnectionResponse response = new AzureTestConnectionResponse();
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

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}
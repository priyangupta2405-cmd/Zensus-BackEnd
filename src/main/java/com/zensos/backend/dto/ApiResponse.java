package com.zensos.backend.dto;

import com.zensos.backend.entity.User;

public class ApiResponse {

    private boolean success;
    private String message;
    private User user;

    public static ApiResponse ok(String message) {
        return ok(message, null);
    }

    public static ApiResponse ok(String message, User user) {
        ApiResponse response = new ApiResponse();
        response.success = true;
        response.message = message;
        response.user = user;
        return response;
    }

    public static ApiResponse error(String message) {
        ApiResponse response = new ApiResponse();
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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}

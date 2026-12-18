package com.zensos.backend.dto;

import java.util.ArrayList;
import java.util.List;

public class OrgListResponse {

    private boolean success;
    private String message;
    private List<MemberResponse> members = new ArrayList<>();
    private List<ProjectAccessResponse> projects = new ArrayList<>();

    public static OrgListResponse ok(String message) {
        OrgListResponse response = new OrgListResponse();
        response.success = true;
        response.message = message;
        return response;
    }

    public static OrgListResponse error(String message) {
        OrgListResponse response = new OrgListResponse();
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

    public List<MemberResponse> getMembers() {
        return members;
    }

    public void setMembers(List<MemberResponse> members) {
        this.members = members;
    }

    public List<ProjectAccessResponse> getProjects() {
        return projects;
    }

    public void setProjects(List<ProjectAccessResponse> projects) {
        this.projects = projects;
    }
}

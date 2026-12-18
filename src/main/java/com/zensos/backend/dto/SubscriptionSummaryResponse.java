package com.zensos.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public class SubscriptionSummaryResponse {

    private String planCode;
    private String planName;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endedAt;

    private Integer seatsAssigned;
    private Integer seatsUsed;

    public String getPlanCode() {
        return planCode;
    }

    public void setPlanCode(String planCode) {
        this.planCode = planCode;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(LocalDateTime endedAt) {
        this.endedAt = endedAt;
    }

    public Integer getSeatsAssigned() {
        return seatsAssigned;
    }

    public void setSeatsAssigned(Integer seatsAssigned) {
        this.seatsAssigned = seatsAssigned;
    }

    public Integer getSeatsUsed() {
        return seatsUsed;
    }

    public void setSeatsUsed(Integer seatsUsed) {
        this.seatsUsed = seatsUsed;
    }
}

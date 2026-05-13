package com.app.dto;

import java.time.LocalDate;

public class ScheduleRequest {
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer duration;

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
}

package com.app.dto;

import java.time.LocalDate;
import java.util.List;

public class ScheduleResponse {
    private LocalDate bestStartDate;
    private LocalDate bestEndDate;
    private List<DayScore> days;

    public static class DayScore {
        private LocalDate date;
        private int score;

        public DayScore(LocalDate date, int score) {
            this.date = date;
            this.score = score;
        }

        public LocalDate getDate() { return date; }
        public int getScore() { return score; }
    }

    public LocalDate getBestStartDate() { return bestStartDate; }
    public void setBestStartDate(LocalDate bestStartDate) { this.bestStartDate = bestStartDate; }
    public LocalDate getBestEndDate() { return bestEndDate; }
    public void setBestEndDate(LocalDate bestEndDate) { this.bestEndDate = bestEndDate; }
    public List<DayScore> getDays() { return days; }
    public void setDays(List<DayScore> days) { this.days = days; }
}

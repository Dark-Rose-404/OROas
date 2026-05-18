package com.app.dto;

import java.time.LocalDate;
import java.util.List;

public class GroupDTO {

    private Long id;
    private Integer groupNumber;
    private Double finalResult;
    private LocalDate createdDate;
    private Long eventId;
    private String eventName;
    private boolean isLeader;
    private List<GroupMemberDTO> members;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getGroupNumber() { return groupNumber; }
    public void setGroupNumber(Integer groupNumber) { this.groupNumber = groupNumber; }

    public Double getFinalResult() { return finalResult; }
    public void setFinalResult(Double finalResult) { this.finalResult = finalResult; }

    public LocalDate getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public boolean isLeader() { return isLeader; }
    public void setLeader(boolean leader) { isLeader = leader; }

    public List<GroupMemberDTO> getMembers() { return members; }
    public void setMembers(List<GroupMemberDTO> members) { this.members = members; }
}

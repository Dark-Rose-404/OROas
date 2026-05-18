//package com.com.app.services;
//
//import com.com.app.dto.EventDTO;
//import com.com.app.dto.GroupDTO;
//import com.com.app.dto.GroupMemberDTO;
//import com.com.app.models.Event;
//import com.com.app.models.Group;
//import com.com.app.models.Task;
//import com.com.app.models.TaskCompletion;
//import com.com.app.repositories.GroupRepository;
//import com.com.app.repositories.OverseerRepository;
//import com.com.app.repositories.TaskCompletionRepository;
//import com.com.app.repositories.TaskRepository;
//import jakarta.transaction.Transactional;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import java.time.LocalDate;
//import java.util.List;
//
//@Service
//public class OverseerService {
//
//    @Autowired private OverseerRepository overseerRepository;
//    @Autowired private TaskRepository     taskRepository;
//    @Autowired private GroupRepository    groupRepository;
//    @Autowired private GroupService       groupService;
//
//    @Autowired private TaskCompletionRepository taskCompletionRepository;
//
//    public List<EventDTO> getSupervisedEvents(Long supervisorId) {
//        // Fetch entities from the updated repository method
//        List<Event> events = overseerRepository.findSupervisedEvents(supervisorId);
//
//        // Map entities to DTOs
//        return events.stream()
//                .map(this::toEventDTO)
//                .toList();
//    }
//
//    // Helper method to convert Event entity to EventDTO
//    private EventDTO toEventDTO(Event event) {
//        EventDTO dto = new EventDTO();
//        dto.setId(event.getId());
//        dto.setName(event.getName());
//        dto.setDescription(event.getDescription());
//        dto.setStartDate(event.getStartDate());
//        dto.setEndDate(event.getEndDate());
//        dto.setStartAddress(event.getStartAddress());
//        dto.setEndAddress(event.getEndAddress());
//
//        // Safely convert Enum to String to avoid the previous constructor error
//        if (event.getStatus() != null) {
//            dto.setStatus(event.getStatus().name());
//        }
//
//        dto.setThumbnail(event.getThumbnail());
//
//        if (event.getOrganizer() != null) {
//            dto.setOrganizerId(event.getOrganizer().getId());
//        }
//
//        return dto;
//    }
//
//    // ----------------------------------------------------------------
//    // Returns tasks belonging to a specific event AND assigned to
//    // this supervisor. Matches steps 11–14 in sequence diagram:
//    //   getEventTasks() → TaskController.getTasksByEvent() → Task.getAll()
//    // ----------------------------------------------------------------
//    public List<Task> getTasksForSupervisorInEvent(Long supervisorId, Long eventId) {
//        return overseerRepository.findTasksBySupervisorAndEvent(supervisorId, eventId);
//    }
//
//    // ----------------------------------------------------------------
//    // Returns all groups for an event. The supervisor can see every
//    // group (not filtered per supervisor), matching steps 15–18:
//    //   getEventGroups() → GroupController.getGroupsByEvent() → Group.getAll()
//    // ----------------------------------------------------------------
//    public List<GroupDTO> getGroupsForEvent(Long supervisorId, Long eventId) {
//        List<Group> groups = groupRepository.findByEventId(eventId);
//        return groups.stream()
//                .map(this::toGroupDTO)
//                .toList();
//    }
//
//    // ----------------------------------------------------------------
//    // Returns detailed info about a single group within an event.
//    // Matches steps 19–24: showSelectedGroupInfo() → getGroup() → group info
//    // ----------------------------------------------------------------
//    public GroupDTO getGroupInfo(Long supervisorId, Long eventId, Long groupId) {
//        Group group = groupRepository.findById(groupId)
//                .orElseThrow(() -> new IllegalArgumentException("Group not found: " + groupId));
//
//        if (!group.getEvent().getId().equals(eventId)) {
//            throw new IllegalArgumentException(
//                    "Group " + groupId + " does not belong to event " + eventId);
//        }
//
//        return toGroupDTO(group);
//    }
//
//    // ----------------------------------------------------------------
//    // Helper: convert Group entity → GroupDTO (reuses GroupService
//    // member mapping so member details are included).
//    // ----------------------------------------------------------------
//    private GroupDTO toGroupDTO(Group group) {
//        List<GroupMemberDTO> members = groupService.getGroupMembers(group.getId());
//
//        GroupDTO dto = new GroupDTO();
//        dto.setId(group.getId());
//        dto.setGroupNumber(group.getGroupNumber());
//        dto.setFinalResult(group.getFinalResult());
//        dto.setCreatedDate(group.getCreatedDate());
//        dto.setEventId(group.getEvent().getId());
//        dto.setMembers(members);
//        return dto;
//    }
//
//    @Transactional
//    public void markGroupArrival(Long groupId, Long taskId) {
//        // 1. Logic for "Pažymėti, kad atvyko"
//        TaskCompletion completion = taskCompletionRepository.findByGroupAndTask(groupId, taskId)
//                .orElse(new TaskCompletion());
//
//        completion.setTask(taskRepository.get(taskId));
//        completion.setArrivalDate(LocalDate.now()); // Step: "Išsaugoti atvykimo laiką"
//        taskCompletionRepository.save(completion);
//
//        // Ensure the completion is linked to the group
//        Group group = groupRepository.findById(groupId).orElseThrow();
//        if (!group.getTaskCompletions().contains(completion)) {
//            group.getTaskCompletions().add(completion);
//            groupRepository.save(group);
//        }
//    }
//
//    @Transactional
//    public void updateTaskStatus(Long groupId, Long taskId, boolean completed) {
//        TaskCompletion completion = taskCompletionRepository.findByGroupAndTask(groupId, taskId)
//                .orElseThrow(() -> new RuntimeException("Group must mark arrival first"));
//
//        // 2. Logic for "Pakeisti būseną"
//        completion.setCompleted(completed); // Step: "atlikta" vs "neatlikta"
//        completion.setDepartureDate(LocalDate.now());
//
//        taskCompletionRepository.save(completion);
//    }
//
//    public TaskCompletion getCompletionStatus(Long groupId, Long taskId) {
//        return taskCompletionRepository.findByGroupAndTask(groupId, taskId).orElse(null);
//    }
//}
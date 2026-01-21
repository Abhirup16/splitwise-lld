package com.collate.expenseSharing.controller;

import com.collate.expenseSharing.dto.ApiResponse;
import com.collate.expenseSharing.entity.Group;
import com.collate.expenseSharing.service.GroupService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("v1/api/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse<String>> createGroup(@RequestBody Group group) {
        Group savedGroup = groupService.createGroup(group);
        return ResponseEntity.ok(ApiResponse.success("Group created successfully", "Group ID: " + savedGroup.getId()));
    }

    @PostMapping("/{groupId}/members/{userId}")
    public ResponseEntity<ApiResponse<Void>> addMember(@PathVariable("groupId") Long groupId, @PathVariable("userId") Long userId) {
        groupService.addMember(groupId, userId);
        return ResponseEntity.ok(ApiResponse.success("Member added to group successfully", null));
    }
}

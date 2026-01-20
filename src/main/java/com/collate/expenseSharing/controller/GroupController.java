package com.collate.expenseSharing.controller;

import com.collate.expenseSharing.entity.Group;
import com.collate.expenseSharing.entity.User;
import com.collate.expenseSharing.repo.GroupRepository;
import com.collate.expenseSharing.repo.UserRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("v1/api/groups")
public class GroupController {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;

    public GroupController(GroupRepository groupRepository, UserRepository userRepository) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
    }

    @PostMapping("/create")
    public Group createGroup(@RequestBody Group group) {
        return groupRepository.save(group);
    }


    @PostMapping("/{groupId}/members/{userId}")
    public Group addMember(@PathVariable Long groupId, @PathVariable Long userId) {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new RuntimeException("Group not found"));
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        
        group.getMembers().add(user);
        return groupRepository.save(group);
    }
}


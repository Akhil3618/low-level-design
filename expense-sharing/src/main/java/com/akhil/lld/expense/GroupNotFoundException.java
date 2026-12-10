package com.akhil.lld.expense;

public class GroupNotFoundException extends RuntimeException {

    public GroupNotFoundException(String groupId) {
        super("Group " + groupId + " does not exist");
    }
}

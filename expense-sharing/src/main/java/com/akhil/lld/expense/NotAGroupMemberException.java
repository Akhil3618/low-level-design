package com.akhil.lld.expense;

import com.akhil.lld.expense.model.User;

public class NotAGroupMemberException extends RuntimeException {

    public NotAGroupMemberException(User user, Group group) {
        super(user + " is not a member of " + group.name());
    }
}

package com.chatapp.conversation;

import jakarta.validation.constraints.NotNull;

public record ChangeMemberRoleRequest(@NotNull MemberRole role) {
}

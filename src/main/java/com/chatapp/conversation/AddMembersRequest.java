package com.chatapp.conversation;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record AddMembersRequest(@NotEmpty @Size(max = 199) List<UUID> userIds) {
}

package com.chatapp.message;

import java.util.List;

public record MessagePageResponse(List<MessageResponse> messages, Long nextBeforeSeq) {
}

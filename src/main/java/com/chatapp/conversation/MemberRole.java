package com.chatapp.conversation;

public enum MemberRole {
	OWNER,
	ADMIN,
	MEMBER;

	public boolean canManageGroup() {
		return this == OWNER || this == ADMIN;
	}
}

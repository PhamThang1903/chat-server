package com.chatapp.admin;

public record AdminMetricsResponse(
		int activeConnections,
		long totalUsers,
		long activeUsers,
		long deletedUsers,
		long messagesLast24h,
		long kafkaLag,
		double redisMemMB,
		int esPrimaryShards,
		double storageUsedGB,
		String uptime) {
}

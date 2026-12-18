package dev.senzifox.chatferry.telegram.api;

record ApiResponse<T>(boolean ok, T result, Integer errorCode, String description, ResponseParameters parameters) {
	record ResponseParameters(Integer retryAfter) {
	}

	Integer retryAfterSeconds() {
		return parameters == null ? null : parameters.retryAfter();
	}
}

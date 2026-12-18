package dev.senzifox.chatferry.telegram.api;

public record User(long id, boolean isBot, String firstName, String lastName, String username, Boolean canReadAllGroupMessages) {
	public String fullName() {
		return lastName == null || lastName.isBlank() ? firstName : firstName + " " + lastName;
	}

	public String handle() {
		return username == null ? fullName() : "@" + username;
	}

	public boolean canReadGroupChat() {
		return !isBot || Boolean.TRUE.equals(canReadAllGroupMessages);
	}
}

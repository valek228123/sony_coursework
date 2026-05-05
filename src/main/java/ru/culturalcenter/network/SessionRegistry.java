package ru.culturalcenter.network;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionRegistry {
    private static final SessionRegistry INSTANCE = new SessionRegistry();
    private final Set<Long> onlineUsers = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private SessionRegistry() {}

    public static SessionRegistry getInstance() { return INSTANCE; }

    public void login(Long userId)  { if (userId != null) onlineUsers.add(userId); }
    public void logout(Long userId) { if (userId != null) onlineUsers.remove(userId); }
    public boolean isOnline(Long userId) { return userId != null && onlineUsers.contains(userId); }
    public Set<Long> getOnlineUsers() { return Collections.unmodifiableSet(onlineUsers); }
}

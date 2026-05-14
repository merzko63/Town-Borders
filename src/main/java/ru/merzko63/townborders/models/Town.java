package ru.merzko63.townborders.models;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Town {
    private int id;
    private String name;
    private UUID owner;
    private Set<String> members;
    private Set<String> chunks;
    private String color;
    private long createdAt;

    public Town(int id, String name, UUID owner, String color) {
        this.id = id;
        this.name = name;
        this.owner = owner;
        this.members = new HashSet<>();
        this.chunks = new HashSet<>();
        this.color = color;
        this.createdAt = System.currentTimeMillis();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public UUID getOwner() { return owner; }
    public void setOwner(UUID owner) { this.owner = owner; }
    public Set<String> getMembers() { return members; }
    public void setMembers(Set<String> members) { this.members = members; }
    public Set<String> getChunks() { return chunks; }
    public void setChunks(Set<String> chunks) { this.chunks = chunks; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public void addChunk(String chunk) { chunks.add(chunk); }
    public void removeChunk(String chunk) { chunks.remove(chunk); }
    public boolean hasChunk(String chunk) { return chunks.contains(chunk); }
    public void addMember(String uuid) { members.add(uuid); }
    public void removeMember(String uuid) { members.remove(uuid); }
    public boolean isMember(String uuid) { return members.contains(uuid); }
}
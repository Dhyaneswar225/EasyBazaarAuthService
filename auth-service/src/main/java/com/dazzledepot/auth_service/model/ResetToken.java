package com.dazzledepot.auth_service.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "reset_tokens")
public class ResetToken {
    @Id
    private String id;
    private String userId;
    private String token;
    private long expiration;

    public ResetToken() {}

    public ResetToken(String userId, String token, long expiration) {
        this.userId = userId;
        this.token = token;
        this.expiration = expiration;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public long getExpiration() { return expiration; }
    public void setExpiration(long expiration) { this.expiration = expiration; }
}

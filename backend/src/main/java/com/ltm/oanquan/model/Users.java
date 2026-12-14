/* Lưu thông tin tài khoản, mật khẩu đã băm, điểm và rating. */

package com.ltm.oanquan.model;

import java.time.Instant;


public class Users {

    private long id;
    private String username;
    private String passwordHash;
    private int points;
    private int rating;
    private Instant createdAt;

    
    public Users() {
    }

    
    public Users(long id, String username, String passwordHash, int points) {
        this(id, username, passwordHash, points, 0);
    }

    
    public Users(long id, String username, String passwordHash, int points, int rating) {
        this(id, username, passwordHash, points, rating, null);
    }

    public Users(long id, String username, String passwordHash, int points,
                 int rating, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.points = points;
        this.rating = rating;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

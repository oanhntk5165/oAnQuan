/**
 * Đối tượng tài khoản dùng chung giữa DAO, service và server; lưu thông tin người
 * chơi đã đọc từ bảng {@code users} hoặc chuẩn bị để các tầng nghiệp vụ xử lý.
 */
package com.ltm.oanquan.model;

import java.time.Instant;

/** Model ánh xạ các cột tài khoản trong {@code users}; luật tính thứ hạng nằm ở package {@code ranking}. */
public class Users {

    private long id;
    private String tenDangNhap;
    private String matKhauBam;
    private int diem;
    private int rating;
    private Instant createdAt;

    /** Constructor rỗng phục vụ các mapper/serializer cần khởi tạo bean. */
    public Users() {
    }

    /** Tạo người dùng không có rating tách biệt; rating mặc định bằng 0. */
    public Users(long id, String tenDangNhap, String matKhauBam, int diem) {
        this(id, tenDangNhap, matKhauBam, diem, 0);
    }

    /** Tạo model đầy đủ từ dữ liệu tài khoản đã đọc hoặc vừa đăng ký. */
    public Users(long id, String tenDangNhap, String matKhauBam, int diem, int rating) {
        this(id, tenDangNhap, matKhauBam, diem, rating, null);
    }

    public Users(long id, String tenDangNhap, String matKhauBam, int diem,
                 int rating, Instant createdAt) {
        this.id = id;
        this.tenDangNhap = tenDangNhap;
        this.matKhauBam = matKhauBam;
        this.diem = diem;
        this.rating = rating;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String tenDangNhap) { this.tenDangNhap = tenDangNhap; }

    public String getMatKhauBam() { return matKhauBam; }
    public void setMatKhauBam(String matKhauBam) { this.matKhauBam = matKhauBam; }

    public int getDiem() { return diem; }
    public void setDiem(int diem) { this.diem = diem; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

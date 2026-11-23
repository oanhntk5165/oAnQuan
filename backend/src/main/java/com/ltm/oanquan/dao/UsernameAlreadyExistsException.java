/**
 * Lỗi riêng cho trường hợp username đã tồn tại. Dịch vụ đăng ký có thể bắt lỗi này
 * và trả thông báo trùng tên thay vì báo lỗi database chung chung.
 */
package com.ltm.oanquan.dao;

/** Lỗi DAO riêng cho username trùng, để service chuyển thành lỗi nghiệp vụ phù hợp. */
public class UsernameAlreadyExistsException extends Exception {

    /** Tạo lỗi có nhắc đến username vừa bị từ chối. */
    public UsernameAlreadyExistsException(String tenDangNhap) {
        super("Ten dang nhap da ton tai: " + tenDangNhap);
    }
}

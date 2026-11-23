/**
 * Bọc lỗi phát sinh khi truy vấn hoặc ghi database. Dịch vụ dùng loại lỗi này để
 * phân biệt sự cố lưu trữ với lỗi quy tắc nghiệp vụ.
 */
package com.ltm.oanquan.dao;

/** Lỗi hạ tầng khi truy cập cơ sở dữ liệu; giữ nguyên nguyên nhân JDBC để phục vụ chẩn đoán. */
public class DaoException extends RuntimeException {

    /** Bọc thông báo tầng DAO cùng exception gốc nếu có. */
    public DaoException(String thongBao, Throwable nguyenNhan) {
        super(thongBao, nguyenNhan);
    }
}

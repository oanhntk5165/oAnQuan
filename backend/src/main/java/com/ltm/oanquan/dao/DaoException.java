/* Định nghĩa ngoại lệ khi thao tác cơ sở dữ liệu gặp lỗi. */

package com.ltm.oanquan.dao;


public class DaoException extends RuntimeException {

    
    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}

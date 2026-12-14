/* Định nghĩa ngoại lệ khi tên đăng nhập đã tồn tại. */

package com.ltm.oanquan.dao;


public class UsernameAlreadyExistsException extends Exception {

    
    public UsernameAlreadyExistsException(String username) {
        super("Ten dang nhap da ton tai: " + username);
    }
}

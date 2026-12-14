/* Định nghĩa ngoại lệ khi yêu cầu vi phạm điều kiện xử lý của hệ thống. */

package com.ltm.oanquan.common;


public class BusinessException extends Exception {

    
    public BusinessException(String message) {
        super(message);
    }
}

/**
 * Đại diện cho lỗi nghiệp vụ dự kiến, chẳng hạn dữ liệu không hợp lệ hoặc thao tác
 * không được phép. Tầng giao thức có thể chuyển lỗi này thành thông báo dễ hiểu.
 */
package com.ltm.oanquan.common;

/** Lỗi quy tắc/nghiệp vụ với thông báo đã được phép gửi lại cho người chơi. */
public class BusinessException extends Exception {

    /** Tạo lỗi nghiệp vụ với thông báo thân thiện dành cho client. */
    public BusinessException(String message) {
        super(message);
    }
}

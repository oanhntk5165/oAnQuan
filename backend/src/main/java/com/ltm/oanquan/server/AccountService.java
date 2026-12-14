/* Xử lý các chức năng liên quan đến tài khoản người chơi. */

package com.ltm.oanquan.server;

import com.ltm.oanquan.common.BusinessException;
import com.ltm.oanquan.common.PasswordHasher;
import com.ltm.oanquan.dao.UserDao;
import com.ltm.oanquan.dao.UsernameAlreadyExistsException;
import com.ltm.oanquan.model.Users;

import java.util.regex.Pattern;


public class AccountService {

    private static final Pattern TEN_HOP_LE = Pattern.compile("[A-Za-z0-9_]{3,20}");
    private static final int DO_DAI_MAT_KHAU_TOI_THIEU = 6;
    private static final int DO_DAI_MAT_KHAU_TOI_DA = 64;

    private final UserDao userDao = new UserDao();

    
    public Users register(String username, String password) throws BusinessException {
        if (username == null || !TEN_HOP_LE.matcher(username).matches()) {
            throw new BusinessException(
                    "Ten dang nhap gom 3-20 ky tu: chu khong dau, so hoac dau gach duoi");
        }
        if (password == null || password.length() < DO_DAI_MAT_KHAU_TOI_THIEU
                || password.length() > DO_DAI_MAT_KHAU_TOI_DA) {
            throw new BusinessException("Mat khau phai tu " + DO_DAI_MAT_KHAU_TOI_THIEU
                    + " den " + DO_DAI_MAT_KHAU_TOI_DA + " ky tu");
        }
        try {
            long id = userDao.insertUser(username, PasswordHasher.hashPassword(password));
            return userDao.findById(id);
        } catch (UsernameAlreadyExistsException e) {
            
            throw new BusinessException("Ten dang nhap da ton tai");
        }
    }

    
    public Users login(String username, String password) throws BusinessException {
        Users user = (username == null) ? null : userDao.findByUsername(username);
        
        if (user == null || !PasswordHasher.verify(password, user.getPasswordHash())) {
            throw new BusinessException("Sai ten dang nhap hoac mat khau");
        }
        return user;
    }
}

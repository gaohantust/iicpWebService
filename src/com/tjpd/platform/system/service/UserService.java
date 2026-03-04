package com.tjpd.platform.system.service;

import com.tjpd.platform.core.ArchiveEntity;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.email.service.EmailService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.exception.LoginException;
import com.tjpd.platform.security.SecurityUserDetail;
import com.tjpd.platform.system.dao.UserDao;
import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.domain.DFile;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.util.EdsUtil;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;

import javax.mail.MessagingException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class UserService extends BaseService<User> {
    @Autowired
    private UserDao userDao;
    @Autowired
    private UserAuthorityService userAuthorityService;
    @Autowired
    private DFileService fileService;
    @Autowired
    private EmailService emailService;
    @Autowired
    private UserRoleService userRoleService;
    @Autowired
    private RoleService roleService;

    @Override
    public BaseDao<User> getDao() {
        return userDao;
    }

    @Override
    public void setDef(User user) {
        if (StringUtils.isEmpty(user.getId())) {
            user.setPassword(StringUtils.encryptMd5(Global.USER_DEF_PASSWORD));
        } else {
            User old = findByID(user.getId());
            user.setPassword(old.getPassword());
        }
    }

    @Override
    protected void validateCode(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = findByCode(entity.getCode());
        } else {
            other = findByCode(entity.getCode(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("code", "用户账号重复，请重新填写！");
        }
    }

    @Override
    protected void validateName(ArchiveEntity entity) {
//		ArchiveEntity other = null;
//		if (entity.isNew()) {
//			other = (ArchiveEntity) findByField("name", entity.getName());
//		} else {
//			other = (ArchiveEntity) findByField("name", entity.getName(), entity.getId());
//		}
//		if (other != null) {
//			throw new BusinessException("code", "姓名重复，请重新填写！");
//		}
    }


    public void updateState(String id, boolean state) {
        findByID(id).setValid(state);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void updatePwd(String pwd, String newPwd) {
        User curUser = getCurrentUser();
        User user = findByID(curUser.getId());
        try {
            pwd = EdsUtil.decryption(pwd, Global.USER_LOGIN_KEY);
            newPwd = EdsUtil.decryption(newPwd, Global.USER_LOGIN_KEY);
        } catch (Exception e) {
            throw new BusinessException("password", "解析密码错误，请联系管理员！");
        }
        pwd = StringUtils.encryptMd5(pwd);
        if (!user.getPassword().equals(pwd)) {
//			throw new BusinessException("password", "密码错误，不能进行密码修改");
            throw new BusinessException("password", "旧密码错误，不能进行密码修改！");
        }
        user.setPassword(StringUtils.encryptMd5(newPwd));
    }

    /**
     * @param @return
     * @return String
     * @throws
     * @Title: getInfo
     * @Description: TODO
     * @author LZ.T
     */
    public String getInfo() {
        User user = getCurrentUser();
        List<DFile> files = fileService.findByEntity(user, "TX");
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("user", findByID(user.getId()));
        map.put("files", files);
        return JSONUtil.getJson(map);
    }

    public String getPhoto(User user) {
        List<DFile> files = fileService.findByEntity(user, "TX");
        if (files.size() == 0) {
            return "images/def.jpg";
        } else {
            return files.get(0).getPreviewImage();
        }
    }

    @Override
    @Transactional(propagation = Propagation.SUPPORTS)
    public User findByID(String id) {
        User user = super.findByID(id);
        String photo = getPhoto(user);
        user.setPhoto(photo);
        return user;
    }

    @Override
    public void save(User entity) {
        super.save(entity);
        super.flush();
    }

    @Override
    public void delete(String id) {
        super.delete(id);
    }

    public SecurityUserDetail doLogin(String code, String password) {
        try {
            code = EdsUtil.decryption(code, Global.USER_LOGIN_KEY);
            password = EdsUtil.decryption(password, Global.USER_LOGIN_KEY);
            password = StringUtils.encryptMd5(password);
        } catch (Exception e) {
            throw new BusinessException("eds", "系统错误");
        }
        User user = findByField("code", code);
        if (user == null || !user.getPassword().equals(password)) {
            throw new LoginException("用户名或者密码错误!");
        }
        return loginMethod(user);
    }

    public SecurityUserDetail loginNotVerify(String code) {
        User user = findByField("code", code);
        if (user == null ) {
            throw new LoginException("用户名不存在!");
        }
        if (!"1".equals(user.getIsNotVerify())) {
            throw new LoginException("当前用户不支持免登录!");
        }
        return loginMethod(user);
    }

    private SecurityUserDetail loginMethod(User user){
        if (!user.getValid())
            throw new LoginException("该用户已被禁用，请联系管理员。");
        SecurityUserDetail userDetails = new SecurityUserDetail(user);
        List<Authority> auths = userAuthorityService.getAuthsByUser(user);
        userDetails.setAuthorities(auths);
        List<Role> roles = roleService.getRoleList(user.getId());
        userDetails.setRoles(roles);
        getSession().setAttribute(Global.CUR_USER, userDetails);
        userDetails.setMonitor_center_url(getParam("monitor_center_url"));
        userDetails.setSys_code(getParam("sys_code"));
        return userDetails;
    }


    /**
     * @param @param  id
     * @param @return
     * @return String
     * @throws
     * @Title: resetPassword
     * @Description: 重置密码
     * @author LZ.T
     */
    public String resetPassword(String id) {
        String password = "123456";
        String passwordMd5 = StringUtils.encryptMd5(password);
        findByID(id).setPassword(passwordMd5);
        Map<String, String> map = new HashMap<String, String>();
        map.put("pwd", password);
        return JSONUtil.getJson(map);
    }

    /**
     * @param @param  user
     * @param @return
     * @return String
     * @throws
     * @Title: retrievePassword
     * @Description: 找回密码
     * @author LZ.T
     */
    public String retrievePassword(@RequestBody User user) {
        User dbUser = findByField("code", user.getCode());
        boolean suc = true;
        String mes = "找回密码成功，新密码已发送到您的邮箱！";
        if (dbUser == null) {
            suc = false;
            mes = "用户不存在!";
        } else if (!user.getEmail().equals(dbUser.getEmail())) {
            suc = false;
            mes = "邮箱验证错误！";
        }
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("suc", suc);
        map.put("mes", mes);
        if (!suc) {
            return JSONUtil.getJson(map);
        }
        String password = getRandomPassword();
        String passwordMd5 = StringUtils.encryptMd5(password);
        dbUser.setPassword(passwordMd5);
        update(dbUser);
        String userName = dbUser.getName();
        String content = "尊敬的" + userName + "：<br>&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;您好，您已经成功重置密码，新密码为：<span style='color:red;font-weight: bold'>"
                + password + " </span>。<br>[系统邮件，请勿回复]。";
        try {
            emailService.sendMail("密码重置成功", content, true, new String[]{dbUser.getEmail()});
        } catch (MessagingException e) {
            e.printStackTrace();
        }
        return JSONUtil.getJson(map);
    }

    public String[] chars = new String[]{"a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n", "p",
            "q", "r", "s", "t", "u", "v", "w", "x", "y", "z", "1", "2", "3", "4", "5", "6", "7", "8", "9", "A", "B",
            "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "P", "Q", "R", "S", "T", "U", "V", "W", "X",
            "Y", "Z", "$", "_", "@", "%"};

    public String getRandomPassword() {
        StringBuffer shortBuffer = new StringBuffer();
        String uuid = UUID.randomUUID().toString().replace("-", "");
        for (int i = 0; i < 8; i++) {
            String str = uuid.substring(i * 4, i * 4 + 4);
            int x = Integer.parseInt(str, 16);
            shortBuffer.append(chars[x % 0x3E]);
        }
        return shortBuffer.toString();
    }

    /**
     * 获取用户是否赋权角色
     *
     * @param userid
     * @return
     * @author hexj
     * @date 2019年11月5日
     */
    public String getUserAuthority(String userid) {
        return userDao.getUserAuthority(userid);
    }
}

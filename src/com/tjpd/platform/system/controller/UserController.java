package com.tjpd.platform.system.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.system.service.UserService;
import com.tjpd.platform.util.json.request.RequestJsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/user")
public class UserController extends BaseController<User> {
    @Autowired
    private UserService userService;

    @Override
    public BaseService<User> getService() {
        return userService;
    }


    @RequestMapping("/changeValidate.do")
    @ResponseBody
    public String changeValidate(@RequestJsonNode("id") String id, @RequestJsonNode("state") boolean state) {
        userService.updateState(id, state);
        return "";
    }

    @RequestMapping("/pwd.do")
    @ResponseBody
    public String pwd(@RequestJsonNode("pwd") String pwd, @RequestJsonNode("new_pwd") String newPwd) {
        userService.updatePwd(pwd, newPwd);
        return "";
    }

    @RequestMapping("/resetpassword.do")
    @ResponseBody
    public String resetPassword(@RequestBody String uid) {
        return userService.resetPassword(uid);
    }

    @RequestMapping("/getInfo.do")
    @ResponseBody
    public String getInfo() {
        return userService.getInfo();
    }

    @RequestMapping("/getCurUser.do")
    @ResponseBody
    public String getCurUser() {
        return userService.getCurrentUserDetail().toJson();
    }

    @RequestMapping("/login.do")
    @ResponseBody
    public String login(HttpServletRequest request) {
        String code = request.getParameter("code");
        String password = request.getParameter("password");
        return userService.doLogin(code, password).toJson();
    }

    @RequestMapping("/retrievepassword.do")
    @ResponseBody
    public String retrievePassword(@RequestBody User user) {
        return userService.retrievePassword(user);
    }

    @RequestMapping("/getUserAuthority.do")
    @ResponseBody
    public String getUserAuthority(@RequestBody String id) {
        return userService.getUserAuthority(id);
    }
}

package com.tjpd.platform.system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.service.AuthorityService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.json.request.RequestJsonNode;

@Controller
@RequestMapping("/auth")
public class AuthorityController extends BaseController<Authority> {
    @Autowired
    private AuthorityService authorityService;

    @Override
    public BaseService<Authority> getService() {
        return authorityService;
    }

    @RequestMapping("/getAuth.do")
    @ResponseBody
    public String getAuth() {
        return JSONUtil.getJson(authorityService.load());
    }

    @RequestMapping("/getMenu.do")
    @ResponseBody
    public String getMenu() {
        return JSONUtil.getJson(authorityService.loadMenu());
    }

    @RequestMapping("/getAuthByRole.do")
    @ResponseBody
    public String getAuthByRole(@RequestBody String roleId) {
        return JSONUtil.getJson(authorityService.findByRoleMap(roleId));
    }

    @RequestMapping("/saveRoleAuth.do")
    @ResponseBody
    public String saveRoleAuth(@RequestJsonNode("roleId") String roleId,
                               @RequestJsonNode("auths") String[] authIds) {
        authorityService.saveRoleAuth(roleId, authIds);
        return "";
    }

    /**
     * 获取删除菜单是否有子菜单
     *
     * @param menuid
     * @return
     * @author hexj
     * @date 2019年10月14日
     */
    @RequestMapping("/getSubmenu.do")
    @ResponseBody
    public String getSubmenu(@RequestBody String id) {
        return authorityService.getSubmenu(id);
    }
}

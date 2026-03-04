package com.tjpd.platform.system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.service.RoleService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.json.request.RequestJsonNode;

@Controller
@RequestMapping("/role")
public class RoleController extends BaseController<Role> {
    @Autowired
    private RoleService roleService;

    @Override
    public BaseService<Role> getService() {
        return roleService;
    }

    @RequestMapping("/getByUser.do")
    @ResponseBody
    public String getByUser(@RequestBody String userId) {
        return JSONUtil.getJson(roleService.getUserRoleInfo(userId));
    }

    @RequestMapping("/saveUserRole.do")
    @ResponseBody
    public String saveUserRole(@RequestJsonNode("userId") String userId,
                               @RequestJsonNode("roles") String[] roles) {
        roleService.saveUserRole(userId, roles);
        return "";
    }

    /**
     * 获取角色是否进行菜单权限分配
     *
     * @param id
     * @return
     * @author hexj
     * @date 2019年12月5日
     */
    @RequestMapping("/getRoleAuthority.do")
    @ResponseBody
    public String getRoleAuthority(@RequestBody String id) {
        return roleService.getRoleAuthority(id);
    }

    /**
     * 获取角色是否有用户使用
     *
     * @param id
     * @return
     * @author hexj
     * @date 2019年12月5日
     */
    @RequestMapping("/getUserRole.do")
    @ResponseBody
    public String getUserRole(@RequestBody String id) {
        return roleService.getUserRole(id);
    }

}

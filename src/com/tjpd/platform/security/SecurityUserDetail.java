package com.tjpd.platform.security;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.util.json.JSONUtil;

/**
 * @ClassName: SecurityUserDetail
 * @Description: TODO 用户安全信息
 * @author LZ.T
 * @date 2017年8月15日 上午10:54:14
 * @version V1.0
 */
public class SecurityUserDetail {

    private User user;
    private Map<String, Authority> authMap = new HashMap<String, Authority>();
    private Map<String, Role> roleMap = new HashMap<String, Role>();
    private String sys_code;
    private String monitor_center_url;

    public String getSys_code() {
        return sys_code;
    }

    public void setSys_code(String sys_code) {
        this.sys_code = sys_code;
    }

    public String getMonitor_center_url() {
        return monitor_center_url;
    }

    public void setMonitor_center_url(String monitor_center_url) {
        this.monitor_center_url = monitor_center_url;
    }

    public SecurityUserDetail() {

    }

    public SecurityUserDetail(User user) {
        this.user = user;
    }

    /**
     * @Title: toJson
     * @Description:转化为JSON
     * @param
     * @author CST-TONGLZ
     * @return String
     * @throws
     */
    public String toJson() {
        String userStr = JSONUtil.getJson(user);
        String authStr = JSONUtil.getJson(authMap.keySet());
        String roleStr = JSONUtil.getJson(roleMap.keySet());
        return "{\"user\":" + userStr + ",\"auths\":" + authStr + " ,\"roles\":" + roleStr + ",\"sys_code\":\"" + getSys_code() +  "\",\"monitor_center_url\":\"" + getMonitor_center_url() + "\"}";
    }

    public User getUser() {
        return user;
    }

    public Map<String, Authority> getAuthMap() {
        return authMap;
    }

    public Map<String, Role> getRoleMap() {
        return roleMap;
    }

    public void setAuthorities(List<Authority> authorities) {
        for (Authority auth : authorities) {
            String key = auth.getCode();
            authMap.put(key, auth);
        }
    }
    public void setRoles(List<Role> roles) {
        for (Role role : roles) {
            String key = role.getCode();
            roleMap.put(key, role);
        }
    }

    public boolean isHasAuth(Authority auth) {
        if (auth == null)
            return true;
        String code = auth.getCode();
        return authMap.containsKey(code);
    }
    public boolean isHasRole(Role role) {
        if (role == null)
            return true;
        String code = role.getCode();
        return roleMap.containsKey(code);
    }

}

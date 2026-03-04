package com.tjpd.platform.system.dao;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.system.domain.UserAuthority;

@Repository
public class UserAuthorityDao extends BaseDao<UserAuthority> {
    /**
     * @param user
     * @return 返回用户对应权限的列表
     */
    public List<Authority> getAuthsByUser(User user) {
        String jpql = " select o from UserAuthority o where o.user=:user";
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("user", user);
        List<UserAuthority> userAuths = findAll(jpql, map);
        List<Authority> authorities = new ArrayList<Authority>();
        for (UserAuthority userAuthority : userAuths) {
            authorities.add(userAuthority.getAuthority());
        }
        return authorities;
    }

    /**
     * @param
     * @return
     * @throws
     * @Title: deleteRoleAuthByUser
     * @Description:根据用户删除角色权限
     * @author CST-TONGLZ
     */
    public int deleteRoleAuthByUser(User user) {
        String jpql = "DELETE FROM UserAuthority ua WHERE ua.from_type='role' AND ua.user=:user";
        Map<String, Object> paraMap = new HashMap<String, Object>();
        paraMap.put("user", user);
        return super.batchDelete(jpql, paraMap);
    }

    /**
     * @param
     * @return
     * @throws
     * @Title: deleteRoleAuthByUser
     * @Description:根据用户删除角色权限
     * @author CST-TONGLZ
     */
    public int deleteUserAuthByUser(User user) {
        String jpql = "DELETE FROM UserAuthority ua WHERE ua.from_type='auth' AND ua.user=:user";
        Map<String, Object> paraMap = new HashMap<String, Object>();
        paraMap.put("user", user);
        return super.batchDelete(jpql, paraMap);
    }

    /**
     * @param
     * @return List<UserAuthority>
     * @throws
     * @Title: getUserAuthByUser
     * @Description:根据User获取权限关系
     * @author CST-TONGLZ
     */
    public List<UserAuthority> getUserAuthByUser(User user) {
        String oql = " select o from UserAuthority o where o.from_type='auth' AND o.user=:user";
        List<UserAuthority> list = em.createQuery(oql, UserAuthority.class)
                .setParameter("user", user).getResultList();
        return list;
    }

    /**
     * @param
     * @return
     * @throws
     * @Title: deleteByRoleId
     * @Description:根据角色ID删除用户权限关系
     * @author CST-TONGLZ
     */
    public int deleteByRoleId(String roleid) {
        String jpql = "DELETE FROM UserAuthority o WHERE o.from_type='role' and o.from_role_id=:role";
        Map<String, Object> paraMap = new HashMap<String, Object>();
        paraMap.put("role", roleid);
        return super.batchDelete(jpql, paraMap);
    }
}

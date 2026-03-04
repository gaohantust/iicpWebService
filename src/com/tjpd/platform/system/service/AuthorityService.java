package com.tjpd.platform.system.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.security.SecurityMetadataSource;
import com.tjpd.platform.system.dao.AuthorityDao;
import com.tjpd.platform.system.domain.Authority;
import com.tjpd.platform.system.domain.Role;
import com.tjpd.platform.system.domain.RoleAuthority;
import com.tjpd.platform.util.StringUtils;

@Service
public class AuthorityService extends BaseService<Authority> {
    @Autowired
    private AuthorityDao authorityDao;
    @Autowired
    private UserAuthorityService userAuthorityService;
    @Autowired
    private RoleAuthorityService roleAuthorityService;

    @Override
    public BaseDao<Authority> getDao() {
        return authorityDao;
    }

    public List<Map<String, Object>> load() {
        return authorityDao.load();
    }

    public List<Map<String, Object>> findNext(String id) {
        return authorityDao.findNext(id);
    }

    @Override
    public void validate(Authority auth) {
        auth.validateModel();
        if (StringUtils.isEmpty(auth.getId())) {
            Authority other = findByField("code", auth.getCode());
            if (other != null) {
                throw new BusinessException("code", "菜单编码重复！");
            }
            Authority other_name = findByField("name", auth.getName());
            if (other_name != null) {
                throw new BusinessException("name", "菜单名称重复！");
            }
        } else {
            Authority other = findByField("code", auth.getCode(), auth.getId());
            if (other != null) {
                throw new BusinessException("code", "菜单编码重复！");
            }
            Authority other_name = findByField("name", auth.getName(), auth.getId());
            if (other_name != null) {
                throw new BusinessException("name", "菜单名称重复！");
            }
        }
//		List<Map<String, Object>> list;
//		if (auth.getParent() == null) {
//			list = findNext(null);
//		} else {
//			if(auth.getParent().getCode().equals(auth.getCode()))
//				throw new BusinessException("code", "主菜单编码与子菜单编码重复，请重新输入！");
//			if(auth.getParent().getName().equals(auth.getName()))
//				throw new BusinessException("code", "主菜单名称与子菜单名称重复，请重新输入！");
//			list = findNext(auth.getParent().getId());
//		}
//		for (Map<String, Object> row : list) {
//			if (row.get("id").equals(auth.getId()))
//				continue;
//			if(auth.getParent()==null){
//				if(auth.getCode().equals(row.get("code"))){
//					throw new BusinessException("code", "主菜单编码重复，请重新输入！");
//				}
//				if(auth.getName().equals(row.get("name"))){
//					throw new BusinessException("name", "主菜单名称重复，请重新输入！");
//				}
//			}else{
//				if(auth.getParent().getId().equals(row.get("parent"))&&auth.getCode().equals(row.get("code"))){
//					throw new BusinessException("code", "子菜单编码重复，请重新输入！");
//				}
//				if(auth.getParent().getId().equals(row.get("parent"))&&auth.getName().equals(row.get("name"))){
//					throw new BusinessException("code", "子菜单名称重复，请重新输入！");
//				}
//			}
//		}
    }

    public Map<String, Object> findByRoleMap(String roleId) {
        List<Map<String, Object>> authRole = roleAuthorityService.findByRoleMap(roleId);
        List<String> authIds = new ArrayList<String>();
        for (Map<String, Object> row : authRole) {
            authIds.add(String.valueOf(row.get("authority")));
        }
        Map<String, Object> returnMap = new HashMap<String, Object>();
        returnMap.put("checked", authIds);
        returnMap.put("auths", authorityDao.load());
        return returnMap;
    }

    @Override
    public void setDef(Authority auth) {
        if (auth.getParent() != null) {
            auth.setLevels(auth.getParent().getLevels() + 1);
        } else {
            auth.setLevels(0);
        }
    }

    public void saveRoleAuth(String roleId, String[] auths) {
        Role role = new Role();
        role.setId(roleId);
        RoleAuthority r;
        Authority au;
        List<RoleAuthority> list = new ArrayList<RoleAuthority>();
        for (String aid : auths) {
            au = new Authority();
            au.setId(aid);
            r = new RoleAuthority();
            r.setAuthority(au);
            r.setRole(role);
            list.add(r);
        }
        roleAuthorityService.savaRoleAuth(list, role);
        flush();
        userAuthorityService.refreshByRole(role);
    }

    @Override
    public void save(Authority entity) {
        super.save(entity);
        super.flush();
        SecurityMetadataSource.loadAuth();
    }

    @Override
    public void delete(String id) {
        super.delete(id);
        super.flush();
        SecurityMetadataSource.loadAuth();
    }

    /**
     * @param @return
     * @return List<Map < String, Object>>
     * @throws
     * @Title: loadMenu
     * @Description: TODO 根据权限加载菜单
     * @author LZ.T
     */
    public List<Map<String, Object>> loadMenu() {
        List<Map<String, Object>> auths = authorityDao.loadAuthMenu(getCurrentUser().getId());
        List<Map<String, Object>> authsTemp = new ArrayList<Map<String, Object>>(auths);
        List<Map<String, Object>> returnList = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : auths) {
            if (row.get("parent") == null) {
                _setNext(row, authsTemp);
                returnList.add(row);
            }
        }
        return returnList;
    }

    /**
     * @param @param row
     * @param @param auths
     * @return void
     * @throws
     * @Title: _setNext
     * @Description: TODO 整理菜单
     * @author LZ.T
     */
    private void _setNext(Map<String, Object> row, List<Map<String, Object>> auths) {
        if (row == null)
            return;
        String id = row.get("id").toString();
        if (StringUtils.isEmpty(id))
            return;
        Map<String, Object> nextRow;
        List<Map<String, Object>> nextList = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < auths.size(); i++) {
            nextRow = auths.get(i);
            Object parent = nextRow.get("parent");
            if (parent == null) {
                auths.remove(i);
                i--;
                continue;
            }
            if (id.equals(parent)) {
                nextList.add(nextRow);
                _setNext(nextRow, auths);
            }
        }
        row.put("list", nextList);
    }


    /**
     * 获取删除菜单是否有子菜单
     *
     * @param menuid
     * @return
     * @author hexj
     * @date 2019年10月14日
     */
    public String getSubmenu(String menuid) {
        return authorityDao.getSubmenu(menuid);
    }
}

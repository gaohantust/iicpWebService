package com.tjpd.platform.system.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.system.dao.DepartmentDao;
import com.tjpd.platform.system.domain.Department;
import com.tjpd.platform.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class DepartmentService extends BaseService<Department> {
    @Autowired
    private DepartmentDao dao;

    @Override
    public BaseDao<Department> getDao() {
        return dao;
    }

    public List<Map<String, Object>> load() {
        return dao.load();
    }

    public List<Map<String, Object>> findNext(String id) {
        return dao.findNext(id);
    }

    @Override
    public void setDef(Department dept) {
        if (dept.getParent() != null) {
            dept.setLevels(dept.getParent().getLevels() + 1);
        } else {
            dept.setLevels(0);
        }
        if (dept.isNew()) {
            dept.setSort_no(dao.getMaxSortNo());
        }
    }

    @Override
    public void validate(Department dept) {
        dept.validateModel();
        if (StringUtils.isEmpty(dept.getId())) {
            Department other = findByField("name", dept.getName());
            if (other != null) {
                throw new BusinessException("code", "部门编码重复！");
            }
        } else {
            Department other = findByField("name", dept.getName(), dept.getId());
            if (other != null) {
                //throw new BusinessException("code", "部门编码重复！");
            }
        }
//		List<Map<String, Object>> list;
//		if (dept.getParent() == null) {
//			list = findNext(null);
//		} else {
//			if(dept.getParent().getCode().equals(dept.getCode()))
//				throw new BusinessException("code", "主部门编码与子部门编码重复，请重新输入！");
//			if(dept.getParent().getName().equals(dept.getName()))
//				throw new BusinessException("code", "主部门名称与子部门名称重复，请重新输入！");
//			list = findNext(dept.getParent().getId());
//		}
//		for (Map<String, Object> row : list) {
//			if (row.get("id").equals(dept.getId()))
//				continue;
//			if(dept.getParent()==null){
//				if(dept.getCode().equals(row.get("code"))){
//					throw new BusinessException("code", "主部门编码重复，请重新输入！");
//				}
//				if(dept.getName().equals(row.get("name"))){
//					throw new BusinessException("name", "主部门名称重复，请重新输入！");
//				}
//			}else{
//				if(dept.getParent().getId().equals(row.get("parent"))&&dept.getCode().equals(row.get("code"))){
//					throw new BusinessException("code", "子部门编码重复，请重新输入！");
//				}
//				if(dept.getParent().getId().equals(row.get("parent"))&&dept.getName().equals(row.get("name"))){
//					throw new BusinessException("code", "子部门名称重复，请重新输入！");
//				}
//			}
//		}
    }

    /**
     * 获取部门下是否有子部门
     *
     * @param depeid
     * @return
     * @author hexj
     * @date 2019年11月5日
     */
    public String getSubDept(String depeid) {
        return dao.getSubDept(depeid);
    }

    public String getCode(String name) {
        return dao.getCode(name);
    }

    public Map<String, Object> getCodes(List<String> names) {
        return dao.getCodes(names);
    }

    public List<String> getMonitoringObject(int level) {

        return dao.getMonitoringObject(level);
    }
}

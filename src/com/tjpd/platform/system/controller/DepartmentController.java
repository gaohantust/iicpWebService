package com.tjpd.platform.system.controller;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.domain.Department;
import com.tjpd.platform.system.service.DepartmentService;
import com.tjpd.platform.util.json.JSONUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/dept")
public class DepartmentController extends BaseController<Department> {
    @Autowired
    private DepartmentService departmentService;

    @Override
    public BaseService<Department> getService() {
        return departmentService;
    }

    @RequestMapping("/getDept.do")
    @ResponseBody
    public String getDept() {
        return JSONUtil.getJson(departmentService.load());
    }

    /**
     * 获取部门下是否有子部门
     *
     * @param id
     * @return
     * @author hexj
     * @date 2019年11月5日
     */
    @RequestMapping("/getSubDept.do")
    @ResponseBody
    public String getSubDept(@RequestBody String id) {
        return departmentService.getSubDept(id);
    }
}

package com.tjpd.matching.structureparts.controller;


import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.matching.structureparts.service.StructurePartsService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author maohaiyang
 * @date 2023/10/23
 */
@Controller
@RequestMapping("/structureParts")
public class StructurePartsController extends BaseController<StructureParts> {
    @Autowired
    private StructurePartsService structurePartsService;

    @Override
    public BaseService<StructureParts> getService() {
        return structurePartsService;
    }

    @RequestMapping("/queryStructurePartPage.do")
    @ResponseBody
    public String queryStructureParts(@RequestBody QueryCondition queryCondition) {
        return structurePartsService.queryStructureParts(queryCondition);
    }
}

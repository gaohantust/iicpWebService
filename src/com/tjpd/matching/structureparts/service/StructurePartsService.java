package com.tjpd.matching.structureparts.service;

import com.tjpd.matching.structureparts.dao.StructurePartsDao;
import com.tjpd.matching.structureparts.domain.StructureParts;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author maohaiyang
 * @date 2023/10/23
 */
@Service
public class StructurePartsService extends BaseService<StructureParts> {
    @Autowired
    private StructurePartsDao structurePartsDao;
    @Override
    public BaseDao<StructureParts> getDao() {
        return structurePartsDao;
    }

    public String queryStructureParts(QueryCondition queryCondition) {
        return structurePartsDao.queryStructureParts(queryCondition);
    }
}

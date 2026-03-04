package com.tjpd.sortingMatching.standardpartattributes.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.standardpartattributes.dao.StandardPartAttributesDao;
import com.tjpd.sortingMatching.standardpartattributes.domain.StandardPartAttributes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author hanyubao
 */
@Service
public class StandardPartAttributesService  extends BaseService<StandardPartAttributes> {
    @Autowired
    private StandardPartAttributesDao standardPartAttributesDao;
    @Override
    public BaseDao<StandardPartAttributes> getDao() {
        return standardPartAttributesDao;
    }
}

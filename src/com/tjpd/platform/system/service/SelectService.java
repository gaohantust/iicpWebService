package com.tjpd.platform.system.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.tjpd.platform.core.ArchiveEntity;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.system.dao.SelectDao;
import com.tjpd.platform.util.json.JSONUtil;

@Service
public class SelectService extends BaseService<ArchiveEntity> {
    @Autowired
    private SelectDao selectDao;

    @Override
    public BaseDao<ArchiveEntity> getDao() {
        return selectDao;
    }

    public String query(String table, String query, List<Filter> filter, String orderby) {
        return JSONUtil.getJson(selectDao.query(query, table, filter, orderby));
    }

}

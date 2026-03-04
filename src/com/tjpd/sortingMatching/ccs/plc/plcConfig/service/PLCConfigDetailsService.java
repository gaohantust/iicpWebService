package com.tjpd.sortingMatching.ccs.plc.plcConfig.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigDetails;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.dao.PLCConfigDetailsDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PLCConfigDetailsService extends BaseService<PLCConfigDetails> {
    @Autowired
    private PLCConfigDetailsDao plcConfigDetailsDao;

    @Override
    public BaseDao<PLCConfigDetails> getDao() {
        return plcConfigDetailsDao;
    }

    public Page<Map<String, Object>> loadPage(QueryCondition condition) {
        Page<Map<String, Object>> page = plcConfigDetailsDao.findPage(condition);
        return page;
    }

    public List<PLCConfigDetails> findByConfigId(String plcId) {
        return plcConfigDetailsDao.findByConfigId(plcId);

    }

    public void deleteByMainId(String plcId) {
        plcConfigDetailsDao.plcConfigDetailsDao(plcId);
    }
}

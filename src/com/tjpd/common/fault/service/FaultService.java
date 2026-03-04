package com.tjpd.common.fault.service;

import com.tjpd.common.fault.damain.Fault;
import com.tjpd.common.fault.dao.FaultDao;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class FaultService extends BaseService<Fault> {

    @Autowired
    private FaultDao faultDao;

    @Override
    public BaseDao<Fault> getDao() {
        return faultDao;
    }

    //清除所有故障表记录
    public void deleteAll() {
        faultDao.deleteAll();
    }
}

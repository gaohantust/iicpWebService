package com.tjpd.common.fault.dao;

import com.tjpd.common.fault.damain.Fault;
import com.tjpd.platform.core.BaseDao;
import org.springframework.stereotype.Repository;

@Repository
public class FaultDao extends BaseDao<Fault> {
    public void deleteAll() {
        String sql = "delete from Fault";
        execteSql(sql,null);
    }
}

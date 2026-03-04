package com.tjpd.common.equipmentInfo.service;

import com.tjpd.common.equipmentInfo.dao.EquipmentInfoDao;
import com.tjpd.common.equipmentInfo.domain.EquipmentInfo;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class EquipmentInfoService extends BaseService<EquipmentInfo> {
    @Autowired
    private EquipmentInfoDao equipmentInfoDao;
    @Override
    public BaseDao<EquipmentInfo> getDao() {
        return equipmentInfoDao;
    }
}

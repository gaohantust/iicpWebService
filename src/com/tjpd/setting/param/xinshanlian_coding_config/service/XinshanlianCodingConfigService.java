package com.tjpd.setting.param.xinshanlian_coding_config.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.setting.param.xinshanlian_coding_config.dao.XinshanlianCodingConfigDao;
import com.tjpd.setting.param.xinshanlian_coding_config.domain.XinshanlianCodingConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * @author hanyubao
 */
@Service
public class XinshanlianCodingConfigService extends BaseService<XinshanlianCodingConfig> {
    @Autowired
    private XinshanlianCodingConfigDao xinshanlianCodingConfigDao;


    public String findModeByLength(Integer length) {
        return xinshanlianCodingConfigDao.findModeByLength(length);
    }

    @Override
    public BaseDao<XinshanlianCodingConfig> getDao() {
        return xinshanlianCodingConfigDao;
    }
}

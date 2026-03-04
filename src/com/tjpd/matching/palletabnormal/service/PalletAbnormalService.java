package com.tjpd.matching.palletabnormal.service;

import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.abnormal.ReportAbnormalService;
import com.tjpd.matching.palletabnormal.dao.PalletAbnormalDao;
import com.tjpd.matching.palletabnormal.domain.PalletAbnormal;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @author hanyubao
 */
@Service
public class PalletAbnormalService extends BaseService<PalletAbnormal> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(PalletAbnormalService.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private PalletAbnormalDao palletAbnormalDao;

    @Override
    public BaseDao<PalletAbnormal> getDao() {
        return palletAbnormalDao;
    }
}

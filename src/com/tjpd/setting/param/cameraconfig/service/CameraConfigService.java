package com.tjpd.setting.param.cameraconfig.service;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.setting.param.cameraconfig.dao.CameraConfigDao;
import com.tjpd.setting.param.cameraconfig.domain.CameraConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author hanyubao
 */
@Service
public class CameraConfigService extends BaseService<CameraConfig> {
    @Autowired
    private CameraConfigDao cameraConfigDao;
    @Override
    public BaseDao<CameraConfig> getDao() {
        return cameraConfigDao;
    }

    public List<CameraConfig> findAllByTime() {
        return cameraConfigDao.findAllByTime();
    }
}

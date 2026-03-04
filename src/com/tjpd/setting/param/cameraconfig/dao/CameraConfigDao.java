package com.tjpd.setting.param.cameraconfig.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.setting.param.cameraconfig.domain.CameraConfig;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author hanyubao
 */
@Repository
public class CameraConfigDao extends BaseDao<CameraConfig> {
    public List<CameraConfig> findAllByTime() {
        String sql = "from CameraConfig order by entity_createdate";
        List<CameraConfig> cameraConfigList = super.findAll(sql, null);
        return cameraConfigList;
    }
}

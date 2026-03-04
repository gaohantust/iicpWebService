package com.tjpd.setting.param.xinshanlian_coding_config.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.param.xinshanlian_coding_config.domain.XinshanlianCodingConfig;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * @author hanyubao
 */
@Repository
public class XinshanlianCodingConfigDao extends BaseDao<XinshanlianCodingConfig> {

    public String findModeByLength(Integer length) {
        String sql = "select mode from xinshanlian_coding_config where code_min_length <= "+length+" and code_max_length >= "+length;
        List<Map<String, Object>> mapList = super.findBySql(sql);
        String model = StringUtils.getStringValue(mapList.get(0).get("mode"));
        return model;
    }
}

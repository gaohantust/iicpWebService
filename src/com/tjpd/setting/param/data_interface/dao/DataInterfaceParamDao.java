package com.tjpd.setting.param.data_interface.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class DataInterfaceParamDao extends BaseDao<DataInterfaceParam> {

    public List<DataInterfaceParam> getParams(String group) {
        String sql = " from DataInterfaceParam where groupNo = '" + group + "'  order by sortNumber ";
        return findAll(sql, null);
    }
    public List<DataInterfaceParam> getGroupParams() {
        String sql = " from DataInterfaceParam where groupNo  is null and status = 1 order by sortNumber ";
        return findAll(sql, null);
    }
    public List<Map<String,Object>> getParamsByGroup(String group) {
        RedisService redisService = BeanUtil.getBean(RedisService.class);
        String sql = " select id,"+(StringUtils.getStringValue(redisService.get(Global.redis_params + "production_environment")).equals("1")?"prod_url":"dev_url")+" url,interface_name from data_interfaces where group_no = '" + group + "' and status = 1 and provider = 1 order by sort_number ";
        return findBySql(sql, null);
    }
    public List<DataInterfaceParam> getAllParams() {
        String sql = " from DataInterfaceParam where status = 1 order by sortNumber ";
        return findAll(sql, null);
    }
}
    
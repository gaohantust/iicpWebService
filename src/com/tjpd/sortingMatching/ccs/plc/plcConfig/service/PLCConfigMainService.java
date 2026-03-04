package com.tjpd.sortingMatching.ccs.plc.plcConfig.service;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigMain;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.dao.PLCConfigMainDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PLCConfigMainService extends BaseService<PLCConfigMain> {
    private final static Logger logger = LoggerFactory.getLogger(PLCConfigMainService.class);
    private LogService logService = new LogService();

    public static volatile Map<Integer, List<Map<String, Object>>> data = new HashMap<>();

    public static volatile Map<String, Map<String, Object>> statusData = new HashMap<>();
    public static volatile Map<String, String> enZhData = new HashMap<>();
    public static volatile Integer plc_type_valid = 1; //启用的PLC类型，默认1。 1:S7,2:Keepserver,3:ModbusTCP,4:Ads

    @Autowired
    private PLCConfigMainDao plcConfigMainDao;

    @Override
    public BaseDao<PLCConfigMain> getDao() {
        return plcConfigMainDao;
    }

    public List<Map<String, Object>> findByInterfaceNanme(String interface_en_nanme) {
        return plcConfigMainDao.findByInterfaceNanme(interface_en_nanme);
    }

    public Page<Map<String, Object>> loadPage(QueryCondition condition) {
        Page<Map<String, Object>> page = plcConfigMainDao.findPage(condition);
        return page;
    }

    public List<Map<String, Object>> getPLCConfigInfo(int plc_type){
        return data.get(plc_type);
    }

    public void updatePLCConfigInfo() {
        data = new HashMap<>();
        statusData = new HashMap<>();
        String sql = "select DISTINCT plc_type from plc_config_main where status =1 order by entity_modifydate desc ";
        List<Map<String, Object>> mapList =  findListBySql(sql, null);
        if(!mapList.isEmpty()){
            plc_type_valid = StringUtils.getIntegerValue(mapList.get(0).get("plc_type"));
            List<Map<String, Object>> datas = plcConfigMainDao.getPLCConfigInfo(plc_type_valid);
            if(!datas.isEmpty()){
                data.put(plc_type_valid,datas);
            }
            for (Map<String,Object> data:datas){
                if ("status".equals(data.get("description"))) {
                    statusData.put(data.get("interface_en_name").toString(),data);
                }
                enZhData.put(data.get("interface_en_name").toString(),data.get("interface_zh_name").toString());
            }
            if(2==plc_type_valid){
                logger.info("=====系统配置了kepserver,加载kepserver连接类=====");
                UtgardToKepserver.connectionKepserver();
            }
        }
    }

    public void updateState(String id, int state) {
        findByID(id).setStatus(state);
    }

}

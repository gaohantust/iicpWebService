package com.tjpd.sortingMatching.ccs.plc.plcConfig.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigMain;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class PLCConfigMainDao extends BaseDao<PLCConfigMain> {

    public List<Map<String, Object>> findByInterfaceNanme(String interface_en_nanme) {
        String sql = "select pm*,pd.* from plc_config_main pm inner join plc_config_details pd " +
                " on pm.id = pt.config_main_id where pd.interface_en_nanme = '" + interface_en_nanme + "'";
        return findBySql(sql);
    }

    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select * from plc_config_main order by entity_createdate";
        condition.setSQL(sql);
        condition.addDicReplace("plc_type", "plc_type", "plc_type_str");
        return super.findPage(condition);
    }


    public List<Map<String, Object>> getPLCConfigInfo(int plc_type) {
        String sql = "SELECT " +
                " pcm.plc_name, " +
                " pcm.plc_type, " +
                " pcm.plc_ip, " +
                " pcm.plc_post, " +
                " pcm.s7_block, " +
                " pcm.rack, " +
                " pcm.sockets, " +
                " pcm.timeout, " +
                " pcm.kep_username, " +
                " pcm.kep_password, " +
                " pcm.kep_clsid, " +
                " pcd.config_main_id, " +
                " pcd.interface_zh_name, " +
                " pcd.interface_en_name, " +
                " pcd.description, " +
                " pcd.origin_address, " +
                " pcd.data_type, " +
                " pcd.reg_numbers, " +
                " pcd.bean_name, " +
                " pcd.interface_type,   " +
                " pcd.id   " +
                "FROM " +
                " plc_config_main pcm " +
                " INNER JOIN plc_config_details pcd ON pcm.id = pcd.config_main_id  " +
                "WHERE " +
                " pcm.plc_type = "+plc_type+" and pcm.status =1";
        return findBySql(sql);
    }
}

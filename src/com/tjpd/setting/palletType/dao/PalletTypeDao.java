package com.tjpd.setting.palletType.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletType.domain.PalletType;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class PalletTypeDao extends BaseDao<PalletType> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select * from pallet_types order by size_type_no";
        condition.setSQL(sql);
        return super.findPage(condition);
    }

    //查询该托盘类型是否存在对应的托盘状态(或者父托盘状态)为已启用或者已码放过工件的托盘
    public List<Map<String, Object>> findStatus(String palletTypeId) {
        String sql = "SELECT  p.pallet_state status  " +
                " FROM " +
                " PALLET_POSITIONS p " +
                " LEFT JOIN PALLET_POSITIONS pp ON p.parent_position_id = pp.id " +
                " LEFT JOIN pallet_basic pb ON p.id = pb.pallet_position_id " +
                " WHERE p.pallet_type_id = '"+palletTypeId+"'   " +
                " AND (IF(pp.id is null,p.pallet_state,0) != 0  or pb.pre_qty > 0 or ifnull(pp.pallet_state,0)!=0 )" ;
        return findBySql(sql, null);
    }

    public List<Map<String, Object>> getByVirtualPallets(String virtualPalletNo){
        String sql = "SELECT" +
                " pt.* " +
                " FROM" +
                " pallet_types pt" +
                " LEFT JOIN pallet_positions pp ON pp.pallet_type_id = pt.id" +
                " LEFT JOIN virtual_pallets vp ON vp.pallet_position_no = pp.pallet_position_no " +
                " WHERE" +
                " vp.id = '" + virtualPalletNo + "'";
        return findBySql(sql, null);
    }
    /**
     * @author maohaiyang
     * @date 2023/10/24
     */
    public List<PalletType> getSizeTypeNoList() {
        return findAll();
    }

    /**
     * 获取停靠位下所有托盘去重后的尺寸类型
     * @param str
     * @return
     */
    public List<Map<String,Object>> getPalletTypes(String str){
        String sql = "select DISTINCT a.size_type_no,a.length,a.width,a.part_types from PALLET_TYPES a LEFT JOIN PALLET_POSITIONS b on a.id=b.pallet_type_id LEFT JOIN STATION_PALLET_RELATIONS c ON b.id= c.pallet_position_id where 1=1 " ;
        if (StringUtils.isNotEmpty(str)) {
            sql +=  " and c.station_id in(" + str+") ";
        }
        sql += "  ORDER BY a.length desc,a.width desc ";
        return findBySql(sql,null);
    }
}

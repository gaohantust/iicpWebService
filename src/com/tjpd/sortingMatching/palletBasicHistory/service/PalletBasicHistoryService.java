package com.tjpd.sortingMatching.palletBasicHistory.service;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.sortingMatching.palletBasicHistory.dao.PalletBasicHistoryDao;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import com.tjpd.sortingMatching.palletHalfBasic.dao.PalletHalfBasicDao;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PalletBasicHistoryService extends BaseService<PalletBasicHistory> {
    @Autowired
    private PalletBasicHistoryDao palletBasicHistoryDao;
    @Autowired
    private PalletHalfBasicDao palletHalfBasicDao;

    @Override

    public BaseDao<PalletBasicHistory> getDao() {
        return palletBasicHistoryDao;
    }

    public Map<String, Object> findInfoByPartModel(String part_model) {
        List<Map<String, Object>> infoByPartModel = palletBasicHistoryDao.findInfoByPartModel(part_model);
        if (!infoByPartModel.isEmpty()) {
            return infoByPartModel.get(0);
        }
        return new HashMap<>();
    }

    /**
     * @author maohaiyang
     * @date 2023/11/3
     */
    public Page<Map<String, Object>> queryAllNx(QueryCondition condition) {
        return palletBasicHistoryDao.queryAllNx(condition);
    }

    /**
     * @author maohaiyang
     * @date 2023/11/3
     */
    public List<Map<String, Object>> getHistoryPalletByPalletId(String palletNo) {
        return palletBasicHistoryDao.getHistoryPalletByPalletId(palletNo);
    }


    /**
     * @author maohaiyang
     * @date 2023/11/3
     */
    public HashMap<String, List<Map<String, Object>>> getRelativedData(String palletNo) {
        return palletBasicHistoryDao.getRelativedData(palletNo);
    }

    /**
     * @author maohaiyang
     * @date 2023/11/15
     */
    public String getPositionIdByPalletId(String palletNo) {
        String positionId = "";
        PalletHalfBasic halfBasic = palletHalfBasicDao.findByField("pallet_no", palletNo);
        if (halfBasic != null && halfBasic.getPallet_position_id() != null) {
            positionId = halfBasic.getPallet_position_id();
        } else {
            PalletBasicHistory basicHistory = palletBasicHistoryDao.findByField("pallet_no", palletNo);
            if (basicHistory != null) {
                positionId = basicHistory.getPallet_position_id();
            }
        }
        return positionId;
    }

    public Page<Map<String, Object>> queryAll(QueryCondition condition) {
        return palletBasicHistoryDao.queryAll(condition);
    }

    public Map<String, List<Map<String, Object>>> getRelativedDataZG(String palletNo) {
        //①　内部托盘编号、中控托盘编号，托盘位置编号：先根据托盘编号从“托盘半托基础信息表”获取数据，
        String sql = "SELECT\n" +
                "\ta.pallet_no,\n" +
                "\ta.ccs_pallet_no,\n" +
                "\ta.pallet_position_id,\n" +
                "\tb.size_type_name,\n" +
                "\tc.palletized_height \n" +
                "FROM\n" +
                "\tpallet_half_basic a\n" +
                "\tINNER JOIN pallet_types b ON a.pallet_type_id = b.id\n" +
                "\tLEFT JOIN ( SELECT MAX( palletized_height ) AS palletized_height, pallet_basic_id FROM " +
                "pallet_half_post_stack_part WHERE pallet_basic_id = '"+palletNo+"' ) c ON c.pallet_basic_id = a.id \n" +
                "WHERE\n" +
                "\ta.pallet_no = '"+palletNo+"'";
        List<Map<String, Object>> list = palletBasicHistoryDao.findBySql(sql,null);
        if (list == null || list.size() == 0) {
            //如果未获取到从“托盘基础信息历史表”获取托盘数据。
            sql = "SELECT\n" +
                    "\ta.pallet_no,\n" +
                    "\ta.ccs_pallet_no,\n" +
                    "\ta.pallet_position_id,\n" +
                    "\tb.size_type_name,\n" +
                    "\tc.palletized_height \n" +
                    "FROM\n" +
                    "\tpallet_basic_history a\n" +
                    "\tINNER JOIN pallet_types b ON a.pallet_type_id = b.id\n" +
                    "\tLEFT JOIN ( SELECT MAX( palletized_height ) AS palletized_height, pallet_basic_id " +
                    "FROM pallet_post_stack_part_history WHERE pallet_basic_id = '"+palletNo+"' ) c " +
                    "ON c.pallet_basic_id = a.id \n" +
                    "WHERE\n" +
                    "\ta.pallet_no = '"+palletNo+"'";
            list = palletBasicHistoryDao.findBySql(sql,null);
        }

        // ②　工件图、工件型号、工艺路线、工件型号数量，需要首先根据托盘编号从“托盘半托基础信息表”、“托盘半托已码放工件信息表”、
        // “生产任务子表”和“标准工件表”中获取托盘数据。如果未获取到需要从“托盘基础信息历史表”、“托盘已码放工件信息历史表”、
        // “生产任务子表”和“标准工件表”中获取托盘数据。注：工艺路线从生产任务子表“others”字段中获取“Technics”属性值。
        String sql1 = "SELECT DISTINCT\n" +
                "\td.image_path,\n" +
                "\td.part_model,\n" +
                "\tc.process_route,\n" +
                "\tc.others,\n" +
                "\ta.palletized_qty,\n" +
                "\ta.palletized_weight,\n" +
                "\tb.onePileNum \n" +
                "FROM\n" +
                "\tpallet_half_basic a\n" +
                "\tLEFT JOIN ( SELECT part_model, sum( palletized_qty ) AS onePileNum, pallet_basic_id " +
                "FROM pallet_half_post_stack_part WHERE pallet_basic_id = '"+palletNo+"' " +
                "GROUP BY part_model ) b ON a.pallet_no = b.pallet_basic_id\n" +
                "\tLEFT JOIN ( SELECT t.part_model, t.process_route, t.others FROM task_parts t " +
                "GROUP BY t.part_model ORDER BY entity_createdate DESC ) AS c ON b.part_model = c.part_model\n" +
                "\tLEFT JOIN standard_parts d ON c.part_model = d.part_model \n" +
                "WHERE\n" +
                "\ta.pallet_no = '"+palletNo+"'";
        List<Map<String, Object>> list1 = palletBasicHistoryDao.findBySql(sql1,null);
        if (null == list1 || list1.size() <= 0) {
            sql1 = "SELECT DISTINCT\n" +
                    "\td.image_path,\n" +
                    "\td.part_model,\n" +
                    "\tc.process_route,\n" +
                    "\tc.others,\n" +
                    "\ta.palletized_qty,\n" +
                    "\ta.palletized_weight,\n" +
                    "\tb.onePileNum \n" +
                    "FROM\n" +
                    "\tpallet_basic_history a\n" +
                    "\tLEFT JOIN ( SELECT part_model, sum( palletized_qty ) AS onePileNum, pallet_basic_id " +
                    "FROM pallet_post_stack_part_history WHERE pallet_basic_id = '"+palletNo+"' GROUP BY" +
                    " part_model ) b ON a.pallet_no = b.pallet_basic_id\n" +
                    "\tLEFT JOIN ( SELECT t.part_model, t.process_route, t.others FROM task_parts t " +
                    "GROUP BY t.part_model ORDER BY entity_createdate DESC ) AS c ON b.part_model = c.part_model\n" +
                    "\tLEFT JOIN standard_parts d ON c.part_model = d.part_model \n" +
                    "WHERE\n" +
                    "\ta.pallet_no = '"+palletNo+"'";
            list1 = palletBasicHistoryDao.findBySql(sql1,null);
        }

        HashMap<String, List<Map<String, Object>>> mapData = new HashMap<>();
        mapData.put("number", list);
        mapData.put("data", list1);
        list1.forEach(item -> {
            Object o = item.get("others");
            if (o != null) {
                item.put("others", JSON.parse(o.toString()));
            }
        });
        list.forEach(item -> {
            Object o = item.get("others");
            if (o != null) {
                item.put("others", JSON.parse(o.toString()));
            }
        });
        return mapData;
    }
}

package com.tjpd.sorting.report;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.excel.Column;
import com.tjpd.platform.util.excel.ExportExcel;
import com.tjpd.platform.util.system.QueryConditionTransformTuple;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.sortingResults.dao.SortingResultPartsDao;
import org.hibernate.SQLQuery;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.persistence.EntityManager;
import javax.persistence.FlushModeType;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * @author hanyubao
 */
@Service
public class SortingStatService extends BaseService<BusinessEntity> {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(SortingStatService.class);
    private final LogService logService = new LogService();

    @Override
    public BaseDao<BusinessEntity> getDao() {
        return null;
    }

    @PersistenceContext(unitName = "entityManagerFactory")
    protected EntityManager em;

    @Autowired
    private StationService stationService;
    @Autowired
    private SortingResultPartsDao sortingResultPartsDao;

    /**
     * 7.11.9.1.	执行分拣明细记录预处理SQL的方法
     * todo 不要轻易改这个方法，改之前最好沟通一下
     *         //type  0工件分拣结果按任务统计  1工件分拣结果按套料图统计 2工件分拣产量统计  3钢板分拣产量统计  4钢板分拣产量按工位统计 5.工件分拣结果查询统计 6工件码盘产量统计 7工件码盘产量统计
     */
    public List<Map<String, Object>> executeSortingDetailsPreprocessSQL(JSONObject jsonObject) {
        //SQL参考脚本见“12_数据库脚本\统计查询.sql”中预处理SQL1。
        QueryCondition queryCondition = jsonObject.getObject("condition", QueryCondition.class);
        List<Filter> filters = queryCondition.getFilters();//条件
        String startTime = null;
        String endTime = null;
        StringBuilder whereSql2 = new StringBuilder();//工件分拣结果按任务查询
       // String whereSql2Str = "";//工件分拣结果按任务查询
        String station_condition = "";
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("start_time".equals(property)) {
                    String startTimeStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(startTimeStr)) {
                        startTime = startTimeStr;
                    }
                } else if ("end_time".equals(property)) {
                    String endTimeStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(endTimeStr)) {
                        endTime = endTimeStr;
                    }
                } else if ("station_no".equals(property)) {
                    String stationNoStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(stationNoStr)) {
                        Station stationByNo = stationService.getStationByNo(stationNoStr);
                        int stationLevel = stationByNo.getStationLevel();
                        if (stationLevel == 1) {
                            whereSql2.append(" and c.station_no = '" + stationNoStr + "'");
                            station_condition = " AND  station_no = '"+stationNoStr+"'";
                        } else if (stationLevel == 2) {
                            whereSql2.append(" and c.station_no2 = '" + stationNoStr + "'");
                            station_condition = " AND  station_no2 = '"+stationNoStr+"'";
                        } else if (stationLevel == 3) {
                            whereSql2.append(" and c.station_no3 = '" + stationNoStr + "'");
                            station_condition = " AND  station_no3 = '"+stationNoStr+"'";
                        }

                    }
                } else if ("casing_model".equals(property)) {
                    String casingModelStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(casingModelStr)) {
                        whereSql2.append(" and a.casing_model like '%" + casingModelStr + "%'");
                    }
                } else if ("task_no".equals(property)) {
                    String taskNoStr = StringUtils.getStringValue(value);
                    if (StringUtils.isNotEmpty(taskNoStr)) {
                        whereSql2.append(" and a.task_no like '%" + taskNoStr + "%'");
                    }
                }
               /* String stringValue = StringUtils.getStringValue(whereSql2);
                if (StringUtils.isNotEmpty(stringValue)) {
                    whereSql2Str = stringValue;////工件分拣结果按任务查询
                }*/
            }
        }
        String sql1 = "drop table if exists temp_sorting_details";
        Query query1 = em.createNativeQuery(sql1).setFlushMode(FlushModeType.COMMIT);
        query1.executeUpdate();
        String sql2 =
                "create table temp_sorting_details\n" +
                        "    engine=MyISAM\n" +
                        "    select a.task_no, a.casing_model,b.task_status,\n" +
                  /*      "        b.station_no as b_station_no, b.station_no2 as b_station_no2, b.start_time as b_start_time, b.end_time as b_end_time, b.qty, b.noneed_grab_qty, b.need_grab_qty,\n" +*/
                        "        c.station_no,d.station_name, c.station_no2, c.station_no3,c.data_type as data_type,\n" +
                        "        date_format(c.start_time, '%Y-%m-%d %H') as work_hour,\n" +
                        "        date_format(c.start_time, '%Y-%m-%d') as work_date,\n" +
                        "        week(c.start_time) as work_week,\n" +
                        "        date_format(c.start_time, '%Y-%m') as work_month,\n" +
                        "        c.start_time, c.end_time, c.sort_number, c.part_model, c.part_no, c.sorted_state,\n" +
                        "        c.size_type_no, c.size_type_id, c.pallet_position_no, c.pallet_no,\n" +
                        "        -- , c.entity_createdate, c.entity_modifydate\n" +
                        "        cast(regexp_replace(c.part_model, '\\\\$\\\\$.*', '') as char(30)) as part_base_model,\n" +
                        "        (case when c.sorted_state=10 then 1 else 0 end) as configured_failed_nums, -- 10_配置端拾器失败\n" +
                        "        (case when c.sorted_state=11 then 1 else 0 end) as noneed_sorting_nums, -- 11_无需分拣\n" +
                        "        (case when c.sorted_state in (5,8) then 1 else 0 end) as succeed_nums, -- 5_自动分拣成功 8_人工分拣成功\n" +
                        "        (case when c.sorted_state in (1,2,4,6,20,3,7,12,9)  then 1 else 0 end) as failed_nums, -- 3_自动分拣失败 9_人工分拣失败 1_无工件 2_未识别 4_无法分拣（超出托盘） 6_托盘无法放置该工件（虚拟托盘剩余空间不足） 7_行程受限无法抓取\n" +
                        "        (case when c.sorted_state in (98,99) then 1 else 0 end) as force_finished_nums, -- 98_自动强制结束 99_手动强制结束\n" +
                        "        (case when c.sorted_state=98 then 1 else 0 end) as auto_finished_nums, -- 98_自动强制结束\n" +
                        "        (case when c.sorted_state=99 then 1 else 0 end) as manual_finished_nums, -- 99_手动强制结束\n" +
                        "        (case when c.sorted_state=-1 then 1 else 0 end) as not_sorting_nums, -- -1_未分拣\n" +
                        "        '-',\n" +
                        "        (case when c.sorted_state=3 then 1 else 0 end) as auto_failed_nums, -- 3_抓取失败 自动分拣失败\n" +
                        "        (case when c.sorted_state=9 then 1 else 0 end) as manual_failed_nums, -- 9_人工分拣失败\n" +
                        "        (case when c.sorted_state=1 then 1 else 0 end) as no_part_nums, -- 1_无工件\n" +

                        "        (case when c.sorted_state in (5,8) and d.station_type in (1101) then 1 else 0 end) as robot_succeed_nums1, -- 机器人分拣工件成功数 1101：机器人分拣到运动传送带 5_自动分拣成功 8_人工分拣成功\n" +
                        "        (case when c.sorted_state in (5,8) and d.station_type in (1102) then 1 else 0 end) as robot_succeed_nums2, -- 机器人分拣码盘工件成功数 1102：机器人分拣到托盘 5_自动分拣成功 8_人工分拣成功\n" +
                        "        (case when c.sorted_state in (1,2,4,6,20,3,7,12,9) and d.station_type in (1101) then 1 else 0 end) as robot_failed_nums1, -- 机器人分拣工件失败数 1101：机器人分拣到运动传送带 1_无工件 2_未识别 4_无法分拣（超出托盘） 6_托盘无法放置该工件（虚拟托盘剩余空间不足） 20叠件无法抓取 3_抓取失败 7_行程受限无法抓取 12码盘失败 9_人工分拣失败\n" +
                        "        (case when c.sorted_state in (1,2,4,6,20,3,7,12,9) and d.station_type in (1102) then 1 else 0 end) as robot_failed_nums2, -- 机器人分拣码盘工件失败数 1102：机器人分拣到托盘 1_无工件 2_未识别 4_无法分拣（超出托盘） 6_托盘无法放置该工件（虚拟托盘剩余空间不足） 20叠件无法抓取 3_抓取失败 7_行程受限无法抓取 12码盘失败 9_人工分拣失败\n" +

                        "        (case when c.sorted_state in (5,8) and d.station_type in (1201,1202) then 1 else 0 end) as truss_succeed_nums1, -- 桁架分拣工件成功数 1201：桁架分拣到静止链板线 1202：桁架分拣到运动链板线 5_自动分拣成功 8_人工分拣成功\n" +
                        "        (case when c.sorted_state in (5,8) and d.station_type in (1203) then 1 else 0 end) as truss_succeed_nums2, -- 桁架分拣码盘工件成功数 1203：桁架分拣到托盘 5_自动分拣成功 8_人工分拣成功\n" +
                        "        (case when c.sorted_state in (1,2,4,6,20,3,7,12,9) and d.station_type in (1201,1202) then 1 else 0 end) as truss_failed_nums1, -- 桁架分拣工件失败数 1201：桁架分拣到静止链板线 1202：桁架分拣到运动链板线 1_无工件 2_未识别 4_无法分拣（超出托盘） 6_托盘无法放置该工件（虚拟托盘剩余空间不足） 20叠件无法抓取 3_抓取失败 7_行程受限无法抓取 12码盘失败 9_人工分拣失败\n" +
                        "        (case when c.sorted_state in (1,2,4,6,20,3,7,12,9) and d.station_type in (1203) then 1 else 0 end) as truss_failed_nums2, -- 桁架分拣码盘工件失败数 1203：桁架分拣到托盘 1_无工件 2_未识别 4_无法分拣（超出托盘） 6_托盘无法放置该工件（虚拟托盘剩余空间不足） 20叠件无法抓取 3_抓取失败 7_行程受限无法抓取 12码盘失败 9_人工分拣失败\n" +

                        "        (case when c.sorted_state=2 then 1 else 0 end) as unidentified_nums, -- 2_未识别\n" +
                        "        (case when c.sorted_state=4 then 1 else 0 end) as over_pallet_nums, -- 4_无法分拣（超出托盘）\n" +
                        "        (case when c.sorted_state=6 then 1 else 0 end) as can_not_put_nums, -- 6_托盘无法放置该工件（虚拟托盘剩余空间不足）\n" +
                        "        (case when c.sorted_state=7 then 1 else 0 end) as route_limited_nums, \n" +
                        "        (case when c.sorted_state=12 then 1 else 0 end) as stock_failed_nums, \n" +
                        "        (case when c.sorted_state=20 then 1 else 0 end) as laminated_nums,dd.qty_new \n" +
                        "    from sorting_results as a\n" +
                      "      inner join TASKS as b on b.id = a.task_no\n" +
                        "    inner join sorting_result_parts as c on c.task_no = a.task_no \n" +
                        "    inner join stations as d on d.station_no=c.station_no" +
                        "    LEFT JOIN (  SELECT  task_no,station_no, COUNT( DISTINCT sort_number ) AS qty_new  FROM " +
                        "    sorting_result_parts  WHERE  (data_type in (1,2) or data_type is null ) and  start_time >= '"+startTime+"' AND ( start_time IS NULL OR start_time <= '"+endTime+"' )  station_condition " +
                        "    GROUP BY task_no,station_no  ) dd ON c.task_no = dd.task_no and  c.station_no=dd.station_no" +
                        "    where sorting_result_station_id !='STOCK' and  c.start_time>='" + startTime + "' and c.start_time<='" + endTime + "' "  + whereSql2.toString();
        sql2 = sql2.replaceAll("station_condition",station_condition);
        Query query2 = em.createNativeQuery(sql2);
        query2.executeUpdate();
        /**
         * 因为上方代码涉及到临时表，因此采取再同一个方法中调用所有方法的方式来返回查询数据
         */
        List<Map<String, Object>> mapList = executeDailySortingTasksPreprocessSQL(jsonObject);//不要轻易动这行代码
        if (mapList == null) {//等于null说明不调用”执行分拣任务按日期统计预处理SQL的方法“
            mapList = sqlFunction(jsonObject);//不要轻易动这行代码
        }
        return mapList;
    }

    /**
     * 7.11.9.2.	执行分拣任务按日期统计预处理SQL的方法
     * * todo 不要轻易改这个方法，改之前最好沟通一下
     *         //type  0工件分拣结果按任务统计  1工件分拣结果按套料图统计 2工件分拣产量统计  3钢板分拣产量统计  4钢板分拣产量按工位统计 5.工件分拣结果查询统计 6工件码盘产量统计
     */
    public List<Map<String, Object>> executeDailySortingTasksPreprocessSQL(JSONObject jsonObject) {
        Integer type = jsonObject.getInteger("type");//type  0工件分拣结果按任务统计  1工件分拣结果按套料图统计 2工件分拣产量统计
        if (type == 2 || type == 3 || type == 4 || type == 7) {
            return null;
        }
        String sql1 = "drop table if exists temp_daily_sorting_tasks";
        Query query1 = em.createNativeQuery(sql1).setFlushMode(FlushModeType.COMMIT);
        query1.executeUpdate();
        String sql2 = "create table temp_daily_sorting_tasks\n" +
                "    engine=MyISAM\n" +
                "    select h.work_date, h.task_no, h.casing_model,h.station_no,h.station_name,\n" +
                "        sum(h.configured_failed_nums)  as configured_failed_nums,\n" +
                "        sum(h.noneed_sorting_nums)  as noneed_sorting_nums,\n" +
                "        sum(h.succeed_nums) as succeed_nums,\n" +
                "        sum(h.failed_nums) as failed_nums,\n" +
                "        sum(h.force_finished_nums) as force_finished_nums,\n" +
                "        sum(h.not_sorting_nums) as not_sorting_nums,\n" +
                "        '-',\n" +
                "        sum(h.auto_failed_nums) as auto_failed_nums,\n" +
                "        sum(h.manual_failed_nums) as manual_failed_nums,\n" +
                "        sum(h.no_part_nums) as no_part_nums,\n" +
                "        sum(h.unidentified_nums) as unidentified_nums,\n" +
                "        sum(h.over_pallet_nums) as over_pallet_nums,\n" +
                "        sum(h.can_not_put_nums) as can_not_put_nums,\n" +
                "        sum(h.route_limited_nums) as route_limited_nums,\n" +
                "        sum(h.laminated_nums) as laminated_nums,\n" +//20_叠件无法抓取
                "        sum(h.stock_failed_nums) as stock_failed_nums,\n" +//12_码盘失败
                "           min(h.start_time) sorting_start_time, "+
                "           max(case when h.task_status = 1 then null  else h.end_time end) sorting_end_time," +
                "           h.qty_new  "+
                "    from temp_sorting_details as h " +
                "    group by h.work_date, h.task_no, h.casing_model,h.station_no,h.station_name " +
                "    order by h.work_date, h.task_no, h.casing_model,h.station_no,h.station_name ";
        Query query2 = em.createNativeQuery(sql2);
        query2.executeUpdate();
        List<Map<String, Object>> mapList = sqlFunction(jsonObject);//不要轻易动这行代码
        return mapList;
    }



    /**
     * todo 不要轻易改这个方法，改之前最好沟通一下
     * @param jsonObject
     * //type  0工件分拣结果按任务统计  1工件分拣结果按套料图统计 2工件分拣产量统计  3钢板分拣产量统计  4钢板分拣产量按工位统计 5.工件分拣结果查询统计 6工件码盘产量统计
     */
    public List<Map<String, Object>> sqlFunction(JSONObject jsonObject) {
        QueryCondition queryCondition = jsonObject.getObject("condition", QueryCondition.class);
        Integer type = jsonObject.getInteger("type");
        List<Filter> filters = queryCondition.getFilters();//条件
        Integer viewType = 0;//0 小时  1天  2周  3月
        if (filters.size() != 0) {
            for (int i = 0; i < filters.size(); i++) {
                Filter filter = filters.get(i);
                String property = filter.getProperty();
                Object value = filter.getValue();
                if ("viewType".equals(property)) {
                    Integer viewTypeInt = Integer.parseInt(StringUtils.getStringValue(value));
                    if (viewTypeInt != null) {
                        viewType = viewTypeInt;
                    }
                }
            }
        }
        String sql = null;
        if (type == 0) {//0工件分拣结果按任务统计
            sql = "select h.work_date as work_date, h.task_no as task_no,DATE_FORMAT(h.sorting_start_time, '%Y-%c-%d %H:%i:%s') sorting_start_time,DATE_FORMAT(h.sorting_end_time, '%Y-%c-%d %H:%i:%s') sorting_end_time, h.casing_model as casing_model,\n" +
                 /*   "    h.configured_failed_nums + h.noneed_sorting_nums + h.succeed_nums + h.failed_nums + h.force_finished_nums + h.not_sorting_nums as part_num,\n" +*/
                    "   h.qty_new as part_num," +
                    "   h.station_no,h.station_name," +
                    "   h.configured_failed_nums as configured_failed_nums,\n" +
                    "    h.noneed_sorting_nums as noneed_sorting_nums,\n" +
                    "    h.succeed_nums as succeed_nums,\n" +
                    "    h.failed_nums as failed_nums,\n" +
                    "    h.force_finished_nums as force_finished_nums,\n" +
                    "    h.not_sorting_nums as not_sorting_nums,\n" +
                    "    h.auto_failed_nums as auto_failed_nums,\n" +
                    "    h.manual_failed_nums as manual_failed_nums,\n" +
                    "    h.no_part_nums as no_part_nums,\n" +
                    "    h.unidentified_nums as unidentified_nums,\n" +
                    "    h.over_pallet_nums as over_pallet_nums,\n" +
                    "    h.can_not_put_nums as can_not_put_nums,\n" +
                    "    h.route_limited_nums as route_limited_nums,\n" +
                    "    h.laminated_nums as laminated_nums,\n" +////20_叠件无法抓取
                    "    h.stock_failed_nums as stock_failed_nums\n" +//12_码盘失败
                    " from temp_daily_sorting_tasks as h\n" +
                    " group by h.task_no,h.station_no,h.station_name " +
                    " order by h.work_date,h.task_no,h.station_no";
        } else if (type == 1) {//  1工件分拣结果按套料图统计
            String whereSql = "";
            if (filters.size() != 0) {
                for (int i = 0; i < filters.size(); i++) {
                    Filter filter = filters.get(i);
                    String property = filter.getProperty();
                    Object value = filter.getValue();
                    if ("casing_model".equals(property)) {
                        String casingModel = StringUtils.getStringValue(value);
                        if (casingModel != null) {
                            whereSql = "and h.casing_model like '%" + casingModel + "%' ";
                        }
                    }
                }
            }
            sql = "select h.work_date as work_date, h.casing_model as casing_model, count(distinct h.task_no) as steel_num,\n" +
                    /*"    sum(h.configured_failed_nums) + sum(h.noneed_sorting_nums) + sum(h.succeed_nums) + sum(h.failed_nums) + sum(h.force_finished_nums) + sum(h.not_sorting_nums) as part_num,\n" +*/
                    "    sum(h.qty_new) as part_num," +
                    "    sum(h.configured_failed_nums) as configured_failed_nums,\n" +
                    "    sum(h.noneed_sorting_nums) as noneed_sorting_nums,\n" +
                    "    sum(h.succeed_nums) as succeed_nums,\n" +
                    "    sum(h.failed_nums) as failed_nums,\n" +
                    "    sum(h.force_finished_nums) force_finished_nums,\n" +
                    "    sum(h.not_sorting_nums) as not_sorting_nums,\n" +
                    "    sum(h.auto_failed_nums) as auto_failed_nums,\n" +
                    "    sum(h.manual_failed_nums) as manual_failed_nums,\n" +
                    "    sum(h.no_part_nums) as no_part_nums,\n" +
                    "    sum(h.unidentified_nums) as unidentified_nums,\n" +
                    "    sum(h.over_pallet_nums) as over_pallet_nums,\n" +
                    "    sum(h.can_not_put_nums) can_not_put_nums,\n" +
                    "    sum(h.route_limited_nums) route_limited_nums,\n" +
                    "    sum(h.stock_failed_nums) stock_failed_nums,\n" +
                    "    sum(h.laminated_nums) laminated_nums\n" +
                    "from temp_daily_sorting_tasks as h\n" + " where 1=1 " + whereSql +
                    "group by h.casing_model\n" +
                    "order by h.work_date";
        } else if (type == 2) {// 2工件分拣产量统计
            String time = null;
            if (viewType == 0) {//viewType 时间类型  0 小时  1天  2周  3月
                time = "work_hour";
            } else if (viewType == 1) {
                time = "work_date";
            } else if (viewType == 2) {
                time = "work_week";
            } else if (viewType == 3) {
                time = "work_month";
            }
            String partModel = "";
            if (filters.size() != 0) {
                for (int i = 0; i < filters.size(); i++) {
                    Filter filter = filters.get(i);
                    String property = filter.getProperty();
                    Object value = filter.getValue();
                    if ("part_model".equals(property)) {
                        partModel = StringUtils.getStringValue(value);
                    }
                }
            }
            String whereSql = "";
            if (StringUtils.isNotEmpty(partModel)) {
                whereSql = "where h.part_base_model like '%" + partModel + "%'\n";
            }
            sql = "select h.work_hour as work_hour,h.work_date as work_date,h.work_week as work_week,h. work_month as work_month, h.part_base_model as part_base_model,\n" +
                  /*  "    sum(h.configured_failed_nums) + sum(h.noneed_sorting_nums) + sum(h.succeed_nums) + sum(h.failed_nums) + sum(h.force_finished_nums) + sum(h.not_sorting_nums) as part_num,\n" +*/
                    "    count(1) as part_num," +
                    "    sum(h.configured_failed_nums) as configured_failed_nums,\n" +
                    "    sum(h.noneed_sorting_nums) as noneed_sorting_nums,\n" +
                    "    sum(h.succeed_nums) as succeed_nums,\n" +
                    "    sum(h.failed_nums) as failed_nums,\n" +
                    "    sum(h.force_finished_nums) force_finished_nums,\n" +
                    "    sum(h.not_sorting_nums) as not_sorting_nums,\n" +
                    "    sum(h.auto_failed_nums) as auto_failed_nums,\n" +
                    "    sum(h.manual_failed_nums) as manual_failed_nums,\n" +
                    "    sum(h.no_part_nums) as no_part_nums,\n" +
                    "    sum(h.unidentified_nums) as unidentified_nums,\n" +
                    "    sum(h.over_pallet_nums) as over_pallet_nums,\n" +
                    "    sum(h.can_not_put_nums) can_not_put_nums,\n" +
                    "    sum(h.route_limited_nums) route_limited_nums,\n" +
                    "    sum(h.stock_failed_nums) stock_failed_nums,\n" +
                    "    sum(h.laminated_nums) laminated_nums\n" +
                    "from temp_sorting_details as h\n" + whereSql +
                    "group by h." + time +
                    " order by h." + time;//type  0工件分拣结果按任务统计  1工件分拣结果按套料图统计 2工件分拣产量统计  3钢板分拣产量统计
        } else if (type == 3) {//钢板分拣产量统计
            //viewType  0时 、1天、 2周 、3月
            String time = null;
            if (viewType == 0) {//viewType 时间类型  0 小时  1天  2周  3月
                time = "work_hour";
            } else if (viewType == 1) {
                time = "work_date";
            } else if (viewType == 2) {
                time = "work_week";
            } else if (viewType == 3) {
                time = "work_month";
            }
            sql = "select h.work_hour as work_hour,h.work_date as work_date,h.work_week as work_week,h. work_month as work_month,count(distinct h.task_no) as  steels,\n" +
                   /* "    sum(h.configured_failed_nums) + sum(h.noneed_sorting_nums) + sum(h.succeed_nums) + sum(h.failed_nums) + sum(h.force_finished_nums) + sum(h.not_sorting_nums) as part_num," +*/
                    "    count(1) as part_num," +
                    " '-',\n" +
                    "    sum(h.configured_failed_nums) as configured_failed_nums,\n" +
                    "    sum(h.noneed_sorting_nums) as noneed_sorting_nums,\n" +
                    "    sum(h.succeed_nums) as succeed_nums,\n" +
                    "    sum(h.failed_nums) as failed_nums,\n" +
                    "    sum(h.force_finished_nums) as force_finished_nums,\n" +
                    "    sum(h.not_sorting_nums) as not_sorting_nums,\n" +
                    "    sum(h.auto_failed_nums) as auto_failed_nums,\n" +
                    "    sum(h.manual_failed_nums) as manual_failed_nums,\n" +
                    "    sum(h.no_part_nums) as no_part_nums,\n" +
                    "    sum(h.unidentified_nums) as unidentified_nums,\n" +
                    "    sum(h.over_pallet_nums) as over_pallet_nums,\n" +
                    "    sum(h.can_not_put_nums) as can_not_put_nums,\n" +
                    "    sum(h.route_limited_nums) as route_limited_nums,\n" +
                    "    sum(h.stock_failed_nums) as stock_failed_nums,\n" +
                    "    sum(h.laminated_nums) as laminated_nums\n" +
                    "from temp_sorting_details as h\n" +
                    "group by h." + time + " " +
                    "order by h." + time;
        } else if (type == 4) {//钢板分拣产量按工位统计
            //viewType  0时 、1天、 2周 、3月
            String time = null;
            if (viewType == 0) {//viewType 时间类型  0 小时  1天  2周  3月
                time = "work_hour";
            } else if (viewType == 1) {
                time = "work_date";
            } else if (viewType == 2) {
                time = "work_week";
            } else if (viewType == 3) {
                time = "work_month";
            }

            sql = "select h.work_hour as work_hour,h.work_date as work_date,h.work_week as work_week,h. work_month as work_month, count(distinct h.task_no) as steels,\n" +
                    /*"    sum(h.configured_failed_nums) + sum(h.noneed_sorting_nums) + sum(h.succeed_nums) + sum(h.failed_nums) + sum(h.force_finished_nums) + sum(h.not_sorting_nums) as part_num, " +*/
                    "    count(1) as part_num," +
                    "   '-',\n" +
                    "    sum(h.configured_failed_nums) as configured_failed_nums,\n" +
                    "    sum(h.noneed_sorting_nums) as noneed_sorting_nums,\n" +
                    "    sum(h.succeed_nums) as succeed_nums,\n" +
                    "    sum(h.failed_nums) as failed_nums,\n" +
                    "    sum(h.force_finished_nums) as force_finished_nums,\n" +
                    "    sum(h.not_sorting_nums) as not_sorting_nums,\n" +
                    "    sum(h.auto_failed_nums) as auto_failed_nums,\n" +
                    "    sum(h.manual_failed_nums) as manual_failed_nums,\n" +
                    "    sum(h.no_part_nums) as no_part_nums,\n" +
                    "    sum(h.unidentified_nums) as unidentified_nums,\n" +
                    "    sum(h.over_pallet_nums) as over_pallet_nums,\n" +
                    "    sum(h.can_not_put_nums) as can_not_put_nums,\n" +
                    "    sum(h.route_limited_nums) as route_limited_nums, \n" +
                    "    sum(h.stock_failed_nums) as stock_failed_nums, \n" +

                    "    sum(h.robot_succeed_nums1) as robot_succeed_nums1, \n" +
                    "    sum(h.robot_succeed_nums2) as robot_succeed_nums2, \n" +
                    "    sum(h.robot_failed_nums1) as robot_failed_nums1, \n" +
                    "    sum(h.robot_failed_nums2) as robot_failed_nums2, \n" +

                    "    sum(h.truss_succeed_nums1) as truss_succeed_nums1, \n" +
                    "    sum(h.truss_succeed_nums2) as truss_succeed_nums2, \n" +
                    "    sum(h.truss_failed_nums1) as truss_failed_nums1, \n" +
                    "    sum(h.truss_failed_nums2) as truss_failed_nums2, \n" +
                    "    sum(h.laminated_nums) as laminated_nums \n" +
                    "from temp_sorting_details as h ";


            String station_no = "";
            for (Filter filter : filters) {
                if (filter.getProperty().equals("station_no") && filter.getValue() != null) {
                    station_no = StringUtils.getStringValue(filter.getValue());
                    break;
                }
            }
            /*if (StringUtils.isNotEmpty(station_no)) {
                sql += " where station_no = '" + station_no + "'";
            }*/
            sql += " group by h." + time +
                    " order by h." + time + ";";
        } else if (type == 7) {
            List<Map<String, Object>> mapList = sortingResultPartsDao.partCodingDiskStatistics(queryCondition);
            return mapList;
        }

        List<Map<String, Object>> resultList = new ArrayList<>();
        Query query = em.createNativeQuery(sql);
        query.unwrap(SQLQuery.class).setResultTransformer(QueryConditionTransformTuple.INSTANCE);
        resultList = query.getResultList();
        return resultList;
    }

    public void export(JSONObject jsonObject, HttpServletResponse response,Integer type) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String successRateAll = jsonObject.getString("successRateAll");//总分拣成功率
        String successRateAll2 = jsonObject.getString("successRateAll2");//总分拣成功率
        HashMap<String, String> percentageMap = new HashMap<>();//百分比map
        percentageMap.put("successRateAll",successRateAll);
        percentageMap.put("successRateAll2",successRateAll2);
        JSONArray jsonArray = jsonObject.getJSONArray("data");
        String time = jsonObject.getString("time");
        try {
            List<Map<String, Object>> rowsList = new ArrayList<>();
            for (Object data : jsonArray) {
                JSONObject jsonObj = JSONObject.parseObject(JSON.toJSONString(data));
                String start_timeStr = jsonObj.getString("start_time");
                String end_timeStr = jsonObj.getString("end_time");
                if (StringUtils.isNotEmpty(start_timeStr)) {
                    OffsetDateTime offsetDateTime = OffsetDateTime.parse(start_timeStr, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                    // 将 OffsetDateTime 转换为 Date 对象
                    Date date = Date.from(offsetDateTime.toInstant());
                    // 使用 SimpleDateFormat 格式化 Date 对象
                    String formattedStartTime = simpleDateFormat.format(date);
                    jsonObj.put("start_time", formattedStartTime);
                }
                if (StringUtils.isNotEmpty(end_timeStr)) {
                    OffsetDateTime offsetDateTime = OffsetDateTime.parse(end_timeStr, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                    // 将 OffsetDateTime 转换为 Date 对象
                    Date date = Date.from(offsetDateTime.toInstant());
                    // 使用 SimpleDateFormat 格式化 Date 对象
                    String formattedStartTime = simpleDateFormat.format(date);
                    jsonObj.put("end_time", formattedStartTime);
                }
                Map<String, Object> map = JSON.parseObject(jsonObj.toJSONString(), Map.class);
                rowsList.add(map);
            }
            List<com.tjpd.platform.util.excel.Column> column = new ArrayList<>();
            column.add(new Column("no", "序号"));
            String title = "";
            Date date = new Date();

            String timeStr = simpleDateFormat.format(date);
            //0工件分拣结果按任务统计  1工件分拣结果按套料图统计  2工件分拣产量统计 3.钢板分拣产量统计 4.钢板分拣产量按工位统计 5.工件分拣结果查询统计
            if (type == 0){
                title="工件分拣结果按任务统计表";
                column.add(new Column("task_no","任务编号"));
                column.add(new Column("casing_model","套料图型号"));
                column.add(new Column("station_name","工位名称"));
                column.add(new Column("sorting_start_time","开始分拣时间"));
                column.add(new Column("sorting_end_time","结束分拣时间"));
                column.add(new Column("part_num","工位工件数"));
                column.add(new Column("configured_failed_nums","配置失败数"));
                column.add(new Column("noneed_sorting_nums","无需分拣数"));
                column.add(new Column("succeed_nums","分拣成功数"));
                column.add(new Column("success_rate","分拣成功率1(工位分拣成功率1 = 分拣成功数 /  (配置失败数 + 分拣成功数 + 分拣失败数 + 强制结束数)  × 100  %)"));
                column.add(new Column("success_rate2","分拣成功率2(工位分拣成功率2 = 分拣成功数 /  (配置失败数 + 分拣成功数 + 分拣失败数 )  × 100  %)"));
                column.add(new Column("failed_nums","分拣失败数"));
                column.add(new Column("force_finished_nums","强制结束数"));
                column.add(new Column("not_sorting_nums","未分拣数"));
                column.add(new Column("no_part_nums","无工件数"));
                column.add(new Column("unidentified_nums","未识别数"));
                column.add(new Column("over_pallet_nums","无法分拣（超出托盘）数"));
                column.add(new Column("can_not_put_nums","托盘无法放置该工件数"));
                column.add(new Column("laminated_nums","叠件无法抓取数"));
                column.add(new Column("auto_failed_nums","抓取失败数"));
                column.add(new Column("route_limited_nums","行程受限无法抓取数"));
                column.add(new Column("stock_failed_nums","码盘失败数"));
                column.add(new Column("manual_failed_nums","人工分拣失败数"));
            }
            if (type == 1){
                title="工件分拣结果按套料图统计表";
                column.add(new Column("casing_model","套料图型号"));
                column.add(new Column("steel_num","分拣钢板数"));
                column.add(new Column("part_num","工件数"));
                column.add(new Column("configured_failed_nums","配置失败数"));
                column.add(new Column("noneed_sorting_nums","无需分拣数"));
                column.add(new Column("succeed_nums","分拣成功数"));
                column.add(new Column("failed_nums","分拣失败数"));
                column.add(new Column("force_finished_nums","强制结束数"));
                column.add(new Column("not_sorting_nums","未分拣数"));
                column.add(new Column("no_part_nums","无工件数"));
                column.add(new Column("unidentified_nums","未识别数"));
                column.add(new Column("over_pallet_nums","无法分拣（超出托盘）数"));
                column.add(new Column("can_not_put_nums","托盘无法放置该工件数"));
                column.add(new Column("laminated_nums","叠件无法抓取数"));
                column.add(new Column("auto_failed_nums","抓取失败数"));
                column.add(new Column("route_limited_nums","行程受限无法抓取数"));
                column.add(new Column("stock_failed_nums","码盘失败数"));
                column.add(new Column("manual_failed_nums","人工分拣失败数"));
            }
            if (type == 2){
                title="工件分拣产量统计表";
                if (StringUtils.isNotEmpty(time)) {
                    column.add(new Column("dateForTable",time));
                }else {
                    column.add(new Column("dateForTable","分拣时间"));
                }
                column.add(new Column("part_num","工件数"));
                column.add(new Column("configured_failed_nums","配置失败数"));
                column.add(new Column("noneed_sorting_nums","无需分拣数"));
                column.add(new Column("succeed_nums","分拣成功数"));
                column.add(new Column("success_rate","分拣成功率1"));
                column.add(new Column("success_rate2","分拣成功率2"));
                column.add(new Column("failed_nums","分拣失败数"));
                column.add(new Column("force_finished_nums","强制结束数"));
                column.add(new Column("not_sorting_nums","未分拣数"));
                column.add(new Column("no_part_nums","无工件数"));
                column.add(new Column("unidentified_nums","未识别数"));
                column.add(new Column("over_pallet_nums","无法分拣（超出托盘）数"));
                column.add(new Column("can_not_put_nums","托盘无法放置该工件数"));
                column.add(new Column("laminated_nums","叠件无法抓取数"));
                column.add(new Column("auto_failed_nums","抓取失败数"));
                column.add(new Column("route_limited_nums","行程受限无法抓取数"));
                column.add(new Column("stock_failed_nums","码盘失败数"));
                column.add(new Column("manual_failed_nums","人工分拣失败数"));
            }
            //3.钢板分拣产量统计 4.钢板分拣产量按工位统计 5.工件分拣结果查询统计
            if (type == 3){
                title="钢板分拣产量统计表";
                if (StringUtils.isNotEmpty(time)) {
                    column.add(new Column("dateForTable",time));
                }else {
                    column.add(new Column("dateForTable","分拣时间"));
                }
                column.add(new Column("steels","分拣钢板数"));
                column.add(new Column("part_num","工件数"));
                column.add(new Column("configured_failed_nums","配置失败数"));
                column.add(new Column("noneed_sorting_nums","无需分拣数"));
                column.add(new Column("succeed_nums","分拣成功数"));
                column.add(new Column("success_rate","分拣成功率1"));
                column.add(new Column("success_rate2","分拣成功率2"));
                column.add(new Column("failed_nums","分拣失败数"));
                column.add(new Column("force_finished_nums","强制结束数"));
                column.add(new Column("not_sorting_nums","未分拣数"));

                column.add(new Column("no_part_nums","无工件数"));
                column.add(new Column("unidentified_nums","未识别数"));
                //column.add(new Column("over_pallet_nums","无法分拣（超出托盘）数"));
                column.add(new Column("can_not_put_nums","托盘无法放置该工件数"));
                column.add(new Column("laminated_nums","叠件无法抓取数"));
                column.add(new Column("auto_failed_nums","抓取失败数"));
                column.add(new Column("route_limited_nums","行程受限无法抓取数"));
                column.add(new Column("stock_failed_nums","码盘失败数"));
                column.add(new Column("manual_failed_nums","人工分拣失败数"));
            }
            if (type == 4) {
                title = "钢板分拣产量按工位统计表";
                if (StringUtils.isNotEmpty(time)) {
                    column.add(new Column("dateForTable", time));
                } else {
                    column.add(new Column("dateForTable", "分拣时间"));
                }
                column.add(new Column("steels", "分拣钢板数"));
                column.add(new Column("part_num", "工件数"));
                column.add(new Column("configured_failed_nums", "配置失败数"));
                column.add(new Column("noneed_sorting_nums", "无需分拣数"));
                column.add(new Column("succeed_nums", "分拣成功数"));
                column.add(new Column("success_rate", "分拣成功率1"));
                column.add(new Column("success_rate2", "分拣成功率2"));
                column.add(new Column("failed_nums", "分拣失败数"));
                column.add(new Column("force_finished_nums", "强制结束数"));
                column.add(new Column("not_sorting_nums", "未分拣数"));
                column.add(new Column("no_part_nums", "无工件数"));
                column.add(new Column("unidentified_nums","未识别数"));
                column.add(new Column("over_pallet_nums", "无法分拣（超出托盘）数"));
                column.add(new Column("can_not_put_nums", "托盘无法放置该工件数"));
                column.add(new Column("laminated_nums","叠件无法抓取数"));
                column.add(new Column("auto_failed_nums","抓取失败数"));
                column.add(new Column("route_limited_nums", "行程受限无法抓取数"));
                column.add(new Column("stock_failed_nums","码盘失败数"));
                column.add(new Column("manual_failed_nums","人工分拣失败数"));
            }

            if (type == 5) {
                for (Map<String, Object> map : rowsList) {
                    Integer qtyNew = StringUtils.getIntegerValue(map.get("qty_new"));
                    Integer needGrabQty = StringUtils.getIntegerValue(map.get("need_grab_qty"));
                    map.put("no_need_grab_qty",qtyNew - needGrabQty);
                }
                //5.工件分拣结果查询统计
                title = "工件分拣结果查询表";
                column.add(new Column("task_no", "任务编号"));
                column.add(new Column("task_no", "子任务编号"));
                column.add(new Column("qty_new", "工件总数量"));
                column.add(new Column("no_need_grab_qty", "无需抓取数量"));
                column.add(new Column("need_grab_qty", "需抓取数量"));
                column.add(new Column("station_name", "工位名称"));
                column.add(new Column("station_no", "一级工位"));
                column.add(new Column("station_no2", "二级工位"));
                column.add(new Column("station_no3", "三级工位"));
                column.add(new Column("casing_model", "套料图型号"));
                column.add(new Column("sort_number", "工件序号"));
                column.add(new Column("part_model", "工件型号"));
                column.add(new Column("part_no", "工件SN"));
                column.add(new Column("size_type_name", "尺寸类型"));
                column.add(new Column("sorted_state_str", "分拣状态"));
                column.add(new Column("start_time", "开始时间"));
                column.add(new Column("end_time", "结束时间"));
            }
            if (type == 6) {
                //6.工件码盘产量统计表
                title = "工件码盘产量统计表";
                if (StringUtils.isNotEmpty(time)) {
                    column.add(new Column("dateForTable",time));
                }else {
                    column.add(new Column("dateForTable","码盘时间"));
                }
                column.add(new Column("sorting_part_num","分拣工件数"));
                column.add(new Column("sorting_succeed_nums","分拣成功数"));
                column.add(new Column("sorting_success_rate","分拣成功率1"));
                column.add(new Column("sorting_success_rate2","分拣成功率2"));
                column.add(new Column("disk_part_num","码盘工件数"));
                column.add(new Column("disk_succeed_nums","码盘成功数"));
                column.add(new Column("disk_success_rate","码盘成功率"));
                column.add(new Column("disk_success_proportion","码盘成功比例"));
                column.add(new Column("disk_failed_nums","码盘失败数"));
                column.add(new Column("no_part_nums","无工件数"));
                column.add(new Column("unidentified_nums","未识别数"));
                column.add(new Column("over_pallet_nums","无法码盘（超出托盘）数"));
                column.add(new Column("can_not_put_nums","托盘无法放置该工件数"));
                column.add(new Column("route_limited_nums","行程受限无法抓取数"));

                column.add(new Column("auto_failed_nums","抓取失败数"));
                column.add(new Column("laminated_nums","叠件无法抓取数"));
                column.add(new Column("stock_failed_nums","自动码盘失败数"));
                column.add(new Column("lost_nums","流件数"));
                column.add(new Column("manual_failed_nums","人工码盘失败数"));
                String diskSuccessRateAll = jsonObject.getString("diskSuccessRateAll");//总分拣成功率
                String diskSuccessProportionAll = jsonObject.getString("diskSuccessProportionAll");//总分拣成功率
                String sortingSuccessRateAll = jsonObject.getString("sortingSuccessRateAll");//总分拣成功率

                percentageMap.put("diskSuccessRateAll",diskSuccessRateAll);
                percentageMap.put("diskSuccessProportionAll",diskSuccessProportionAll);
                percentageMap.put("sortingSuccessRateAll",sortingSuccessRateAll);
                String sortingSuccessRateAll2 = jsonObject.getString("sortingSuccessRateAll2");//总分拣成功率
                percentageMap.put("sortingSuccessRateAll2",sortingSuccessRateAll2);
            }
            ExportExcel excel = new ExportExcel(title, column, rowsList);
            excel.export2(response,percentageMap,type);
        } catch (Exception e) {
            e.printStackTrace();
            String message = e.getMessage();
            HashMap<String, Object> map = new HashMap<>();
            map.put("ERROR",message);
            log.debug(logService.formatMap("表格导出失败","XTJK",JSON.toJSONString(jsonArray), map));
        }
    }


    public List<Map<String, Object>> partCodingDiskStatistics(QueryCondition condition) {
        return sortingResultPartsDao.partCodingDiskStatistics(condition);
    }
}

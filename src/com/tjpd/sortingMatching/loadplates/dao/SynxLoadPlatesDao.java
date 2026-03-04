package com.tjpd.sortingMatching.loadplates.dao;

import com.tjpd.sortingMatching.loadplates.domain.SynxLoadPlates;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Filter;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import org.springframework.stereotype.Repository;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Repository
public class SynxLoadPlatesDao  extends BaseDao<SynxLoadPlates> {

    public List<Map<String,Object>> getByCondition(QueryCondition condition){
        String casingModel = "";
        String viewType = "1";
        String bTime = "";
        String eTime = "";
        List<Filter> filters = condition.getFilters();
        Iterator<Filter> iterator = filters.iterator();
        while(iterator.hasNext()){
            Filter filter = iterator.next();
            String property = filter.getProperty();
            Object value = filter.getValue();
            if("casing_model".equals(property)){
                casingModel = StringUtils.getStringValue(value);
            }else if("viewType".equals(property)){
                viewType = StringUtils.getStringValue(value);
            }else if("start_time".equals(property)){
                bTime = StringUtils.getStringValue(value);
            }else if("end_time".equals(property)){
                eTime = StringUtils.getStringValue(value);
            }
        }

        String titleSql = "SELECT" +
                " a.*,b.task_no AS btask,coalesce(b.bqty,0) AS bqty,c.task_no AS ctask,coalesce(c.cqty,0) AS cqty,d.task_no AS dtask," +
                " coalesce(d.dqty,0) AS dqty," +
                " coalesce(ROUND( dqty * 100 / a.total ),0) AS per " +
                "FROM";

        String allSql = " (" +
                " SELECT start_time,  DAY ( start_time ) AS loadday, WEEK ( start_time ) AS loadweek," +
                "  MONTH ( start_time ) AS loadmonth, YEAR(start_time) AS loadyear, COUNT( 1 ) AS total " +
                " FROM synx_load_plates WHERE 1=1 ";
        if(StringUtils.isNotEmpty(casingModel)){
            allSql += "AND casing_model = '" + casingModel + "'";
        }
        if(StringUtils.isNotEmpty(bTime)){
            allSql += "AND start_time >= '" + bTime + "'";
        }
        if(StringUtils.isNotEmpty(eTime)){
            allSql += "AND start_time < '" + eTime + "'";
        }
        if("1".equals(viewType)){
            allSql += " GROUP BY loadday,loadweek ORDER BY start_time ) a";
        }else if("2".equals(viewType)){
            allSql += " GROUP BY loadweek ORDER BY start_time ) a";
        }else if("3".equals(viewType)){
            allSql += " GROUP BY loadmonth ORDER BY start_time ) a";
        }

        String bSql = " (" +
                " SELECT  task_no, start_time, DAY ( start_time ) AS loadday, WEEK ( start_time ) AS loadweek," +
                "  MONTH ( start_time ) AS loadmonth, COUNT( 1 ) AS bqty " +
                " FROM synx_load_plates " +
                " WHERE task_no = '无钢板' ";
        if(StringUtils.isNotEmpty(casingModel)){
            bSql += "AND casing_model = '" + casingModel + "'";
        }
        if(StringUtils.isNotEmpty(bTime)){
            bSql += "AND start_time >= '" + bTime + "'";
        }
        if(StringUtils.isNotEmpty(eTime)){
            bSql += "AND start_time < '" + eTime + "'";
        }
        if("1".equals(viewType)){
            bSql += " GROUP BY loadday,loadweek ) b";
        }else if("2".equals(viewType)){
            bSql += " GROUP BY loadweek ) b";
        }else if("3".equals(viewType)){
            bSql += " GROUP BY loadmonth ) b";
        }

        String cSql = "(" +
                " SELECT task_no, start_time,  DAY ( start_time ) AS loadday, WEEK ( start_time ) AS loadweek," +
                "  MONTH ( start_time ) AS loadmonth, COUNT( 1 ) AS cqty " +
                " FROM synx_load_plates " +
                " WHERE task_no = '叠料钢板' ";
        if(StringUtils.isNotEmpty(casingModel)){
            cSql += "AND casing_model = '" + casingModel + "'";
        }
        if(StringUtils.isNotEmpty(bTime)){
            cSql += "AND start_time >= '" + bTime + "'";
        }
        if(StringUtils.isNotEmpty(eTime)){
            cSql += "AND start_time < '" + eTime + "'";
        }
        if("1".equals(viewType)){
            cSql += " GROUP BY loadday,loadweek ) c";
        }else if("2".equals(viewType)){
            cSql += " GROUP BY loadweek ) c";
        }else if("3".equals(viewType)){
            cSql += " GROUP BY loadmonth ) c";
        }

        String dSql = "(" +
                " SELECT 'task_no' AS task_no, start_time, DAY ( start_time ) AS loadday, WEEK ( start_time ) AS loadweek," +
                "  MONTH ( start_time ) AS loadmonth, COUNT( 1 ) AS dqty " +
                " FROM synx_load_plates " +
                " WHERE task_no != '叠料钢板' AND task_no != '无钢板' ";
        if(StringUtils.isNotEmpty(casingModel)){
            dSql += "AND casing_model = '" + casingModel + "'";
        }
        if(StringUtils.isNotEmpty(bTime)){
            dSql += "AND start_time >= '" + bTime + "'";
        }
        if(StringUtils.isNotEmpty(eTime)){
            dSql += "AND start_time < '" + eTime + "'";
        }
        if("1".equals(viewType)){
            dSql += " GROUP BY loadday,loadweek ) d";
        }else if("2".equals(viewType)){
            dSql += " GROUP BY loadweek ) d";
        }else if("3".equals(viewType)){
            dSql += " GROUP BY loadmonth ) d";
        }

        String bLeftOnSql = "";
        String cLeftOnSql = "";
        String dLeftOnSql = "";
        if("1".equals(viewType)){
            bLeftOnSql = " ON a.loadweek = b.loadweek AND a.loadday =  b.loadday";
            cLeftOnSql = " ON a.loadweek = c.loadweek AND a.loadday =  c.loadday";
            dLeftOnSql = " ON a.loadweek = d.loadweek AND a.loadday =  d.loadday";
        }else if("2".equals(viewType)){
            bLeftOnSql = " ON a.loadweek = b.loadweek";
            cLeftOnSql = " ON a.loadweek = c.loadweek";
            dLeftOnSql = " ON a.loadweek = d.loadweek";
        }else if("3".equals(viewType)){
            bLeftOnSql = " ON a.loadmonth = b.loadmonth";
            cLeftOnSql = " ON a.loadmonth = c.loadmonth";
            dLeftOnSql = " ON a.loadmonth = d.loadmonth";
        }

        String sql = titleSql + allSql +
                " LEFT JOIN " + bSql + bLeftOnSql +
                " LEFT JOIN " + cSql + cLeftOnSql +
                " LEFT JOIN " + dSql + dLeftOnSql;

        return findBySql(sql);
    }
}

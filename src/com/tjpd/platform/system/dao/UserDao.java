package com.tjpd.platform.system.dao;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.system.domain.User;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
public class UserDao extends BaseDao<User> {
    @Override
    public Page<Map<String, Object>> findPage(QueryCondition condition) {
        String sql = "select id,code,name,valid,email,is_not_verify,entity_createdate from pl_user order by entity_createdate desc";
        condition.setSQL(sql);
        condition.addDicReplace("yes_or_no", "is_not_verify","isNotVerify");
        return super.findPage(condition);
    }

    /**
     * 获取用户是否赋权角色
     *
     * @param userid
     * @return
     * @author hexj
     * @date 2019年11月5日
     */
    public String getUserAuthority(String userid) {
        String sql = "select count(*) cou from pl_userauthority where pl_user='" + userid + "'";
        String cou = super.findBySql(sql, null).get(0).get("cou").toString();
        if ("0".equals(cou)) {
            cou = findBySql("select count(*) cou from pl_userRole where pl_user='" + userid + "'", null).get(0).get("cou").toString();
        }
        return cou;
    }
}

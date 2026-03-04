package com.tjpd.platform.quartz.service;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.quartz.CronExpression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.tjpd.platform.core.ArchiveEntity;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.quartz.QuartzManager;
import com.tjpd.platform.quartz.dao.QuartzDao;
import com.tjpd.platform.quartz.domain.Quartz;

@Service
public class QuartzService extends BaseService<Quartz> {
    @Autowired
    private QuartzDao quartzDao;
    @Autowired
    private QuartzManager quartzManager;

    @Override
    public BaseDao<Quartz> getDao() {
        return quartzDao;
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public String findPageExtend(QueryCondition condition) {
        Page<Map<String, Object>> page = quartzDao.findPageExtend(condition);
        return page.toJson();
    }

    @Override
    public void setDef(Quartz entity) {
//		entity.setValid(true);
        entity.setValid(false);
    }

    @Override
    protected void validateCode(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = findByCode(entity.getCode());
        } else {
            other = findByCode(entity.getCode(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("code", "任务编码重复，请重新填写！");
        }
    }

    @Override
    protected void validateName(ArchiveEntity entity) {
        ArchiveEntity other = null;
        if (entity.isNew()) {
            other = findByField("name", entity.getName());
        } else {
            other = findByField("name", entity.getName(), entity.getId());
        }
        if (other != null) {
            throw new BusinessException("name", "任务名称重复，请重新填写！");
        }
    }

    public void updateState(String id, boolean state) {
        Quartz quartz = findByID(id);
        quartz.setValid(state);
        flush();
        quartzManager.deployJob(quartz);
    }

    public List<Quartz> findUsedQuartz() {
        return quartzDao.findUsedQuartz();
    }

    @Override
    public void delete(String id) {
        Quartz quartz = findByID(id);
        super.delete(id);
        flush();
        quartzManager.removeJob(quartz.getCode());
    }

    @Override
    public void create(Quartz T) {
        String freq = T.getFreq();
        boolean validExpression = false;
        Pattern pattern = Pattern.compile("[0-9]*");
        boolean matches = pattern.matcher(freq).matches();
        if (matches){
            //不需要验证是否是cron表达式 是毫秒整数
            validExpression = true;
            T.setType("1");
        }else {
            //需要验证是否是cron表达式
            validExpression = CronExpression.isValidExpression(freq);
            T.setType("0");
        }
        if (validExpression){
            super.create(T);
            flush();
        }else {
            throw new BusinessException("error","cron表达式格式错误或非纯数字字符");
        }

        quartzManager.deployJob(T);
    }

    @Override
    public void update(Quartz t) {
        String freq = t.getFreq();
        boolean validExpression = false;
        Pattern pattern = Pattern.compile("[0-9]*");
        boolean matches = pattern.matcher(freq).matches();
        if (matches){
            //不需要验证是否是cron表达式 是毫秒整数
            validExpression = true;
            t.setType("1");
        }else {
            //需要验证是否是cron表达式
            validExpression = CronExpression.isValidExpression(freq);
            t.setType("0");
        }
        if (validExpression){
            super.update(t);
            flush();
        }else {
            throw new BusinessException("error","cron表达式格式错误或非纯数字字符");
        }
        quartzManager.deployJob(t);
    }

}

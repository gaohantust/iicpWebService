package com.tjpd.platform.system.service;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.system.dao.DFileDao;
import com.tjpd.platform.system.domain.DFile;
import com.tjpd.platform.util.UUIDGenerator;

@Service
public class DFileService extends BaseService<DFile> {
    private final String ROOT_PATH = "D:\\DWHRS";
    @Autowired
    private DFileDao fileDao;

    @Override
    public BaseDao<DFile> getDao() {
        return fileDao;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(String id) {
        DFile dfile = findByID(id);
        String path = dfile.getPath();
        File file = new File(path);
        if (file.exists())
            file.delete();
        super.delete(id);
    }


    @Transactional(propagation = Propagation.REQUIRED)
    public void deleteByName(String name, String key) {
        //删除记录
        List<Map<String, Object>> findBySql = fileDao.findBySql("select id from pl_file where name= '" + name + "' and entity_key='" + key + "' ", null);
        for (Map<String, Object> map : findBySql) {
            String id = map.get("id").toString();
            DFile dfile = findByID(id);
            String path = dfile.getPath();
            File file = new File(path);
            if (file.exists())
                file.delete();
            super.delete(id);
        }
    }


    public List<DFile> findByEntity(BusinessEntity entity, String key) {
        List<DFile> list = fileDao.getByEntity(entity, key);
        return list;
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public File getFileById(String id) {
        DFile dFile = findByID(id);
        String path = dFile.getPath();
        File file = new File(path);
        if (!file.exists())
            return null;
        return file;
    }

    /**
     * @Title: deleteFileProcess @Description: @param @author CST-TONGLZ @return
     * void @throws
     */
    private void deleteFile(String id) {
        DFile dFile = findByID(id);
        String path = dFile.getPath();
        File file = new File(path);
        if (file.exists())
            file.delete();
        fileDao.delete(id);
    }

    /**
     *
     */
    private String getFileType(MultipartFile file) {
        return file.getContentType();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void deleteByEntity(BusinessEntity entity, String key) {
        List<DFile> list = fileDao.getByEntity(entity, key);
        for (DFile file : list) {
            deleteFile(file.getId());
        }
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public List<DFile> saveFile(MultipartFile[] files, BusinessEntity entity, String key, String datePackage) {
        List<DFile> list = new ArrayList<DFile>();
        for (MultipartFile file : files) {
            list.add(saveFile(file, entity, key, datePackage));
        }
        return list;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public DFile saveFile(MultipartFile file, BusinessEntity entity, String key, String datePackage) {
        String filePath = null;
        String fileName = "";
        try {
            //InputStream inputStream = file.getInputStream();
            StringBuffer path = new StringBuffer(ROOT_PATH);
            path.append("\\").append(datePackage).append("\\");
            path.append(entity.getClass().getSimpleName());
            File saveDir = new File(path.toString());
            if (!saveDir.exists())
                saveDir.mkdirs();
            fileName = file.getOriginalFilename();
            String uuid = UUIDGenerator.getUUID();
            fileName = uuid + fileName.substring(fileName.indexOf("."));
            File newFile = new File(path.toString(), fileName);
            file.transferTo(newFile);
            filePath = path.append("\\").append(fileName).toString();
        } catch (Exception e) {
            e.printStackTrace();
            throw new BusinessException("", "保存文件失败");
        }
        if (filePath == null) {
            throw new BusinessException("", "保存文件失败");
        }
        DFile dFile = new DFile();
        dFile.setName(file.getOriginalFilename());
        dFile.setType(getFileType(file));
        dFile.setEntity_key(key);
        dFile.setEntity_id(entity.getId());
        dFile.setPath(filePath);
        dFile.setFile_size(file.getSize());
        int num = fileName.lastIndexOf(".");
        dFile.setExt(fileName.substring((num + 1), fileName.length()));
        dFile.setLast_modified_date(new Date());
        fileDao.create(dFile);
        return dFile;
    }
    public List<DFile> findListByField(String fieldName, Object fieldValue) {
        return fileDao.findListByField(fieldName,fieldValue);
    }
}

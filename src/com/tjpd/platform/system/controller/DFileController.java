package com.tjpd.platform.system.controller;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.system.domain.DFile;
import com.tjpd.platform.system.service.DFileService;
import com.tjpd.platform.system.service.UserService;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;

@Controller
@RequestMapping("/file")
public class DFileController {
    @Autowired
    private DFileService fileService;
    @Autowired
    private UserService userService;

    @RequestMapping("/get/{id}.do")
    public void get(@PathVariable("id") String id, HttpServletResponse response) {
        DFile file = fileService.findByID(id);
        if (file == null)
            return;
        response.setContentType(file.getType());
        response.setCharacterEncoding("UTF-8");
        InputStream in = null;
        String path = file.getPath();
        try {
            OutputStream outputSream = response.getOutputStream();
            in = new FileInputStream(path);
            int len = 0;
            byte[] buf = new byte[1024];
            while ((len = in.read(buf, 0, 1024)) != -1) {
                outputSream.write(buf, 0, len);
            }
            outputSream.close();
            in.close();
        } catch (IOException e) {
            throw new BusinessException("", "获取文件失败");
        }
    }

    /**
     * 获取本地图片
     *
     * @param url      图片的绝对路径
     * @param response
     */
    @RequestMapping("/{url}/showImg.do")
    public void showImg(@PathVariable("url") String url, HttpServletResponse response) {
    	String absolutePath = SysConfig.getString("absolutePath");
    	url = absolutePath + url.replaceAll("!!", "/"); //图片的绝对路径
        InputStream in = null;
        try {
            OutputStream outputSream = response.getOutputStream();
            in = new FileInputStream(url);
            int len = 0;
            byte[] buf = new byte[1024];
            while ((len = in.read(buf, 0, 1024)) != -1) {
                outputSream.write(buf, 0, len);
            }
            outputSream.close();
            in.close();
        } catch (IOException e) {
            throw new BusinessException("", "获取文件失败");
        }
    }

    /**
     * 获取本地图片
     *
     * @param url      图片的绝对路径
     * @param response
     */
    @RequestMapping("/{url}/showImg3.do")
    public void showImg3(@PathVariable("url") String url, HttpServletResponse response) {
    	String absolutePath = SysConfig.getString("absolutePath");
        url = absolutePath + url.replaceAll("!!", "/"); //图片的绝对路径
        InputStream in = null;
        try {
            OutputStream outputSream = response.getOutputStream();
            in = new FileInputStream(url);
            int len = 0;
            byte[] buf = new byte[1024];
            while ((len = in.read(buf, 0, 1024)) != -1) {
                outputSream.write(buf, 0, len);
            }
            outputSream.close();
            in.close();
        } catch (IOException e) {
            throw new BusinessException("", "获取文件失败");
        }
    }

    /**
     * 获取本地图片-统计查询
     *
     * @param url      图片的绝对路径
     * @param response
     */
    @RequestMapping("/{url}/showImg2.do")
    public void showImg2(@PathVariable("url") String url, HttpServletResponse response) {
        url = url.replaceAll("!!", "/");  //图片的绝对路径
        InputStream in = null;
        try {
            OutputStream outputSream = response.getOutputStream();
            in = new FileInputStream(url);
            int len = 0;
            byte[] buf = new byte[1024];
            while ((len = in.read(buf, 0, 1024)) != -1) {
                outputSream.write(buf, 0, len);
            }
            outputSream.close();
            in.close();
        } catch (IOException e) {
            throw new BusinessException("", "获取文件失败");
        }
    }

    /**
     * 附件上传通用控制器
     *
     * @param file
     * @param request
     * @return
     * @author PanFei
     */
    @RequestMapping("/fileUpload/{key}.do")
    @ResponseBody
    public String fileUpload(@RequestParam("file") MultipartFile file, @PathVariable("key") String key,
                             HttpServletRequest request) {
        // 返回的结果集
        Map<String, String> result = new HashMap<>();
        if (!file.isEmpty()) {
            try {
                String id = request.getParameter("id");
                // 文件名称
                String name = request.getParameter("name");
                // 文件扩展名
                String ext = name.substring(name.lastIndexOf(".") + 1);
                // 当前上传片段（从 0 开始）
                Integer chunk = Integer
                        .parseInt(request.getParameter("chunk") == null ? "0" : request.getParameter("chunk"));
                // 文件总片段数（从 1 开始）
                Integer chunks = Integer
                        .parseInt(request.getParameter("chunks") == null ? "1" : request.getParameter("chunks"));
                
                // 文件真实的存储路径
                String filePath = "";
                
            	// 上传文件的默认路径
                String uploadPath = SysConfig.getString("uploadPath");
            	SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
                String format = sdf.format(new Date());
                uploadPath = uploadPath + "/" + key + "/" + format;
                // 判断存储附件的文件夹是否存在
                File dirFile = new File(uploadPath);
                if (!dirFile.exists()) {
                    dirFile.mkdirs();
                }
                // 文件UUID
                String uuid = UUIDGenerator.getUUID();
               
                if (id.equals("1234567890") || id.equals("1123456789") || id.equals("21123456789")) {
                    filePath = uploadPath + "/" + name;
                } else {
                    filePath = uploadPath + "/" + uuid + name;
                }

                if (chunks.intValue() == 1) { // 总共1片
                    // 文件大小不需要分片，直接转存文件
                    file.transferTo(new File(filePath));
                } else {
                    // 需要分片
                    File tempFile = new File(uploadPath + "/" + userService.getCurrentUser().getId() + "temp");
                    saveChunkFile(file.getInputStream(), tempFile, chunk == 0 ? false : true);
                    if (chunk.intValue() + 1 == chunks.intValue()) { // 最后一片
                        // 重命名目标文件
                        tempFile.renameTo(new File(filePath));
                    }
                }
                	
                // 单片文件和多片文件的最后一片上传时，会执行下面代码
                if (chunk.intValue() + 1 == chunks.intValue()) {
                    // 转存数据库,增加新文件
                    DFile dFile = new DFile();
                    dFile.setEntity_id(id);
                    dFile.setEntity_key(key);
                    dFile.setExt(ext);
                    dFile.setLast_modified_date(new Date());
                    dFile.setFile_size(new File(filePath).length());
                    dFile.setName(name);
                    dFile.setType(ext);
                    dFile.setPath(filePath);
                    fileService.save(dFile);
                    result.put("result", "success");
                    return JSONUtil.getJson(result);
                }
            } catch (Exception e) {
                e.printStackTrace();
                result.put("result", "failed");
                return JSONUtil.getJson(result);
            }
        }
        return "";
    }

    /**
     * 分片文件写入方法
     */
    private void saveChunkFile(InputStream inputStream, File tempFile, boolean flag) throws IOException {
        OutputStream outputStream = null;
        if (flag == false) {// 头部写入
            if (tempFile.exists())
                tempFile.delete();
            outputStream = new BufferedOutputStream(new FileOutputStream(tempFile));
        } else { // 末端写入
            outputStream = new BufferedOutputStream(new FileOutputStream(tempFile, true));
        }
        byte[] bytes = new byte[1024];
        int len = 0;
        while ((len = (inputStream.read(bytes))) > 0) {
            outputStream.write(bytes, 0, len);
        }
        outputStream.close();
        inputStream.close();
    }

    /**
     * 附件下载通用控制器
     *
     * @param file
     * @param request
     * @return
     * @throws Exception
     * @author PanFei
     */
    @RequestMapping("download/{id}.do")
    public void download(@PathVariable("id") String id, HttpServletResponse res) throws Exception {
        DFile file = fileService.findByID(id);
        String path = file.getPath();
        InputStream in = null;
        OutputStream os = null;
        try {
            File downloadFile = new File(path);
            if (!downloadFile.exists()) {
                throw new BusinessException("file", "未找到id:" + id + "文件！");
            }
            os = res.getOutputStream();
            in = new FileInputStream(path);
            res.reset();
            res.setHeader("Content-Disposition",
                    "attachment; filename=" + new String(file.getName().getBytes("gb2312"), "ISO8859-1"));
            res.setContentType("application/octet-stream; charset=utf-8");
            int len = 0;
            byte[] buf = new byte[1024];
            while ((len = in.read(buf, 0, 1024)) != -1) {
                os.write(buf, 0, len);
            }
            os.close();
            in.close();
            os.flush();
        } catch (Exception e) {
            throw e;
        } finally {
            if (os != null) {
                os.close();
            }
        }
    }

    /**
     * 附件删除通用控制器
     *
     * @param file
     * @param request
     * @return
     * @author PanFei
     */
    @RequestMapping("delete/{id}.do")
    @ResponseBody
    public void deleteFile(@PathVariable("id") String id) throws Exception {
        DFile dFile = fileService.findByID(id);
        if (dFile != null) {
            String path = dFile.getPath();
            File file = new File(path);
            file.delete();
            fileService.delete(id);
        }
    }

    /**
     * 附件删除通用控制器
     *
     * @param file
     * @param request
     * @return
     * @author PanFei
     */
    @RequestMapping("deleteByName/{name}/{key}.do")
    @ResponseBody
    public void deleteByName(@PathVariable("name") String name, @PathVariable("key") String key) throws Exception {
        fileService.deleteByName(name, key);
    }


}

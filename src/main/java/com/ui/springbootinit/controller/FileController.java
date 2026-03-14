package com.ui.springbootinit.controller;


import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.COSObjectInputStream;
import com.qcloud.cos.utils.IOUtils;
import com.ui.springbootinit.annotation.AuthCheck;
import com.ui.springbootinit.common.BaseResponse;
import com.ui.springbootinit.common.ResultUtils;
import com.ui.springbootinit.constant.UserConstant;
import com.ui.springbootinit.exception.BusinessException;
import com.ui.springbootinit.exception.ErrorCode;
import com.ui.springbootinit.manager.CosManager;
import java.io.File;
import java.io.IOException;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件接口
 *

 */
@RestController
@RequestMapping("/file")
@Slf4j
public class FileController {


    @Resource
    private CosManager cosManager;

    /**
     * 文件上传
     * @param multipartFile
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/upload")
    public BaseResponse<String> testUploadFile(@RequestPart("file") MultipartFile multipartFile) {
        // 文件目录
        String filename = multipartFile.getOriginalFilename();
        String filepath = String.format("/test/%s", filename);
        File file = null;
        try {
            //上传文件
            file = File.createTempFile(filepath,null);
            multipartFile.transferTo(file);
            cosManager.putObject(filepath, file);
            // 返回可访问的地址
            return ResultUtils.success(filepath);

        }catch (Exception e){
            log.error("file upload error,filepath = {}", filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件上传失败");
        }finally {
            if (file != null) {
                boolean delete = file.delete();
                if (!delete){
                    log.error("file delete error,filepath = {}", filepath);
                }
            }
        }


    }

    /**
     * 文件下载
     * @param filepath
     * @param response
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE )
    @GetMapping("/download")
    public void testDownloadFile(String filepath, HttpServletResponse response) throws IOException {
        // ？  请求参数？
        COSObjectInputStream objectContent = null;
        try {
            COSObject cosobject = cosManager.getObject(filepath);
            objectContent = cosobject.getObjectContent();
            byte[] bytes = IOUtils.toByteArray(objectContent);

            //设置响应头
            response.setContentType("application/octet-stream;charset=utf-8");
            response.setHeader("Content-Disposition", "attachment;filename=" + filepath);
            response.getOutputStream().write(bytes);
            response.getOutputStream().flush();

        }catch (Exception e){
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件下载失败");
        }finally {
            if (objectContent != null){
                objectContent.close();
            }

        }
    }



}

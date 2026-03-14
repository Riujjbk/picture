package com.ui.springbootinit.manager;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.ui.springbootinit.common.ResultUtils;
import com.ui.springbootinit.config.CosClientConfig;
import com.ui.springbootinit.exception.BusinessException;
import com.ui.springbootinit.exception.ErrorCode;
import com.ui.springbootinit.exception.ThrowUtils;
import com.ui.springbootinit.model.dto.file.UploadPictureResult;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 图片的检验，解析，拼接路径，等
 */

@Service
@Slf4j
public class FileManager {

    @Resource
    private CosClientConfig cosClientConfig;

    @Resource
    private CosManager cosManager;

    /**
     *  上传图片
     * @param multipartFile
     * @param upLoadPathPrefix
     * @return
     */
    public UploadPictureResult  uploadPicture(MultipartFile multipartFile,String upLoadPathPrefix) {
        // 校验图片
        validatePicture(multipartFile);

        String uuid = RandomUtil.randomString(16);
        String originalFilename = multipartFile.getOriginalFilename();
        // 拼接文件名
        String uploadFilename = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, FileUtil.getSuffix(originalFilename));
        String uploadPath = String.format("/%s/%s", upLoadPathPrefix, uploadFilename);

        // 上传图片
        File file = null;
        try {
            file = File.createTempFile(uploadPath, null);
            multipartFile.transferTo(file);
            // 这两的区别，需求不同吗?
            // 如果只需要简单存储图片，使用putObject()
            //如果需要获取图片信息或进行图片处理，使用putPictureObject()
            //PutObjectResult putObjectResult = cosManager.putObject(uploadPath, file);
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath,file);
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            UploadPictureResult uploadPictureResult = new UploadPictureResult();
            uploadPictureResult.setUrl(cosClientConfig.getHost() +"/" + uploadPath);
            // 计算宽高
            int height = imageInfo.getHeight();
            int width = imageInfo.getWidth();

            double picScale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();

            /**
             * 对于文件名：setPicName
             * 如果需要不带扩展名的文件名（如用于显示），使用FileUtil.mainName()
             * 如果需要完整文件名（包含扩展名），使用originalFilename
             * 对于文件大小：setPicSize
             * 如果文件已经写入临时文件，使用FileUtil.size(file)更可靠
             * 如果文件还未写入磁盘，使用multipartFile.getSize()
             * 当前代码中文件已经写入临时文件，所以使用FileUtil.size(file)更合适
             */
            uploadPictureResult.setPicName(FileUtil.mainName(originalFilename));
            // uploadPictureResult.setPicName(originalFilename);
            uploadPictureResult.setPicSize(FileUtil.size(file));  //从已保存的临时文件file中获取大小
            // uploadPictureResult.setPicSize(multipartFile.getSize());   直接从MultipartFile对象获取大小   可能比实际文件大小略小
            uploadPictureResult.setPicWidth(imageInfo.getWidth());
            uploadPictureResult.setPicHeight(imageInfo.getHeight());
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicFormat(imageInfo.getFormat());

            // 返回给谁，其它调用方？？
            return  uploadPictureResult;

        }catch (Exception e){
            log.error("上传图片失败",e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR,"上传图片失败");
        }finally {
            if (file != null){
                boolean delete = file.delete();
                if (!delete){
                    log.error("删除临时文件失败");
                }
            }
        }


    }


    /**
     * 校验文件
     *
     */
    private void validatePicture(MultipartFile multipartFile) {
        ThrowUtils.throwIf(multipartFile.isEmpty(), ErrorCode.PARAMS_ERROR,"文件不能为空");

        // 校验文件大小
        long fileSize = multipartFile.getSize();
        final long maxFileSize = 1024 * 1024 ;
        ThrowUtils.throwIf(fileSize > 2 * maxFileSize, ErrorCode.PARAMS_ERROR,"文件大小不能超过2M");

        // 校验文件类型
        String suffix = FileUtil.getSuffix(multipartFile.getOriginalFilename());
        final List<String>  suffixList = Arrays.asList("jpg","png","jpeg","gif");
        ThrowUtils.throwIf(!suffixList.contains(suffix), ErrorCode.PARAMS_ERROR,"文件类型不支持");
    }

}

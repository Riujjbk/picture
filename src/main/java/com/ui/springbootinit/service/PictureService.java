package com.ui.springbootinit.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ui.springbootinit.model.dto.picture.PictureQueryRequest;
import com.ui.springbootinit.model.dto.picture.PictureUploadRequest;
import com.ui.springbootinit.model.entity.Picture;
import com.ui.springbootinit.model.entity.User;
import com.ui.springbootinit.model.vo.PictureVO;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

public interface PictureService extends IService<Picture> {

    /**
     * 校验图片
     */
    void  validatePicture(Picture picture);

    /**
     * 上传图片
     *
     * @param multipartFile          文件输入源
     * @param pictureUploadRequest
     * @param loginUser
     * @return
     */
    PictureVO uploadPicture(MultipartFile multipartFile,
                            PictureUploadRequest pictureUploadRequest
    , User loginUser);


    /**
     * 获取图片包装类
     * @param picture
     * @param request
     * @return
     */

    PictureVO getPictureVo(Picture picture, HttpServletRequest request);



    /**
     * 删除图片
     *
     * @param pictureId
     * @param loginUser
     */
    void deletePicture(long pictureId, User loginUser);





















    /**
     * 获取查询对象
     *
     * @param pictureQueryRequest
     * @return
     */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);





    /**
     * 获取图片包装类（分页）
     *
     * @param picturePage
     * @param request
     * @return
     */
    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request);

}

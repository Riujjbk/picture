package com.ui.springbootinit.controller;


import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ui.springbootinit.annotation.AuthCheck;
import com.ui.springbootinit.common.BaseResponse;
import com.ui.springbootinit.common.DeleteRequest;
import com.ui.springbootinit.common.ResultUtils;
import com.ui.springbootinit.constant.UserConstant;
import com.ui.springbootinit.exception.BusinessException;
import com.ui.springbootinit.exception.ErrorCode;
import com.ui.springbootinit.exception.ThrowUtils;
import com.ui.springbootinit.model.dto.picture.PictureEditRequest;
import com.ui.springbootinit.model.dto.picture.PictureQueryRequest;
import com.ui.springbootinit.model.dto.picture.PictureUpdateRequest;
import com.ui.springbootinit.model.dto.picture.PictureUploadRequest;
import com.ui.springbootinit.model.entity.Picture;
import com.ui.springbootinit.model.entity.User;
import com.ui.springbootinit.model.vo.PictureTagCategory;
import com.ui.springbootinit.model.vo.PictureVO;
import com.ui.springbootinit.service.PictureService;
import com.ui.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/picture")
public class PictureController {

    @Resource
    private UserService userService;

    @Resource
    private PictureService  pictureService;

    @PostMapping("/upload")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<PictureVO> uploadPicture(@RequestParam("file") MultipartFile multipartFile,
            PictureUploadRequest pictureUploadRequest, HttpServletRequest request){

        User loginUser = userService.getLoginUser(request);
        PictureVO pictureVO = pictureService.uploadPicture(multipartFile, pictureUploadRequest, loginUser);
        return ResultUtils.success(pictureVO);
    }

    /**
     * 删除图片
     * @param deleteRequest
     * @param request
     * @return
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deletePicture(@RequestBody DeleteRequest deleteRequest,
                                               HttpServletRequest request){
        if (deleteRequest == null || deleteRequest.getId() <= 0){
            throw new IllegalArgumentException("参数不能为空");
        }

        // 删除啥
        User loginUser = userService.getLoginUser(request);
        Long id = deleteRequest.getId();

        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_LOGIN_ERROR);

        if(!oldPicture.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }

        boolean result = pictureService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);

    }


    /**
     * 更新图片
     * @param pictureUpdateRequest
     * @return
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updatePicture(@RequestBody PictureUpdateRequest pictureUpdateRequest){
        if(pictureUpdateRequest == null || pictureUpdateRequest.getId() < 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }

        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureUpdateRequest, picture);

        picture.setTags(JSONUtil.toJsonStr(pictureUpdateRequest.getTags()));
        // 参数检验的意义？？
        pictureService.validatePicture(picture);
        // 判断是否存在 ？ 原先的吗
        long id = pictureUpdateRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_LOGIN_ERROR);

        //操作数据库
        boolean result = pictureService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }


    /**
     *  根据id获取图片（管理员可用）
     * @param id
     * @param request
     * @return
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Picture>  getPictureById(Long id,HttpServletRequest request){
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        // 查询数据库
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_LOGIN_ERROR);

        // 获取封装类
        return ResultUtils.success(picture);
    }


    /**
     * 根据id获取图片（用户可用）
     * @param id
     * @param request
     * @return
     */
    public BaseResponse<PictureVO>  getPictureVOById(Long id,HttpServletRequest request){
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        // 查询数据库
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_LOGIN_ERROR);

        return ResultUtils.success(pictureService.getPictureVo(picture,request));
    }


    /**
     * 分页查询图片 (管理员可用)
     * @param pictureQueryRequest
     * @return
     */
    public BaseResponse<Page<Picture>> listPictureByPage(@RequestBody PictureQueryRequest pictureQueryRequest){
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        Page<Picture> page = pictureService.page(new Page<>(current, size), pictureService.getQueryWrapper(pictureQueryRequest));
        return ResultUtils.success(page);
    }


    /**
     *  分页查询用户使用
     * @param pictureQueryRequest
     * @param request
     * @return
     */
    public BaseResponse<Page<PictureVO>> listPictureVOByPage(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                             HttpServletRequest request){
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        //  限制爬虫
        ThrowUtils.throwIf(size>20,ErrorCode.PARAMS_ERROR);
        // 查询数据库
        Page<Picture> page = pictureService.page(new Page<>(current, size), pictureService.getQueryWrapper(pictureQueryRequest));

        return  ResultUtils.success(pictureService.getPictureVOPage(page,request));

    }


    /**
     * 编辑图片 （用户使用）
     */
    @GetMapping("/edit")
    public BaseResponse<Boolean> editPicture(@RequestBody PictureEditRequest pictureEditRequest,
                                             HttpServletRequest request){
        if (pictureEditRequest == null || pictureEditRequest.getId() <0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        //进行DTO与实体类的切换
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureEditRequest, picture);

        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        picture.setEditTime(new Date());

        // 数据校验
        pictureService.validatePicture(picture);
        User loginUser = userService.getLoginUser(request);
        // 判断是否存在
        long id = pictureEditRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_LOGIN_ERROR);
        // 用户与管理员可以编辑
        if(!oldPicture.getUserId().equals(loginUser.getId()) && !userService.isAdmin(loginUser)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 操作数据库
        boolean result = pictureService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);

    }



    @GetMapping("/tag_category")
    public BaseResponse<PictureTagCategory> listPictureTagCategory() {
        PictureTagCategory pictureTagCategory = new PictureTagCategory();
        List<String> tagList = Arrays.asList("热门", "搞笑", "生活", "高清", "艺术", "背景", "创意");
        List<String> categoryList = Arrays.asList("模板", "漫画", "表情包", "素材", "海报");
        pictureTagCategory.setTagList(tagList);
        pictureTagCategory.setCategoryList(categoryList);
        return ResultUtils.success(pictureTagCategory);
    }
}

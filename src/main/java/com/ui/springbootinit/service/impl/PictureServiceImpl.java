package com.ui.springbootinit.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ui.springbootinit.exception.ErrorCode;
import com.ui.springbootinit.exception.ThrowUtils;
import com.ui.springbootinit.manager.CosManager;
import com.ui.springbootinit.manager.FileManager;
import com.ui.springbootinit.mapper.PictureMapper;
import com.ui.springbootinit.model.dto.file.UploadPictureResult;
import com.ui.springbootinit.model.dto.picture.PictureQueryRequest;
import com.ui.springbootinit.model.dto.picture.PictureUploadRequest;
import com.ui.springbootinit.model.entity.Picture;
import com.ui.springbootinit.model.entity.User;
import com.ui.springbootinit.model.vo.PictureVO;
import com.ui.springbootinit.model.vo.UserVO;
import com.ui.springbootinit.service.PictureService;
import com.ui.springbootinit.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture> implements PictureService {

    @Resource
    private FileManager fileManager;
    @Resource
    private UserService userService;

    @Autowired
    private CosManager cosManager;


    /**
     * 校验图片
     */
    @Override
    public void validatePicture(Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR);
        // 从对象中取值
        Long id = picture.getId();
        String url = picture.getUrl();
        String introduction = picture.getIntroduction();
        // 修改数据时，id 不能为空，有参数则校验
        ThrowUtils.throwIf(ObjUtil.isNull(id), ErrorCode.PARAMS_ERROR, "id 不能为空");
        // 如果传递了 url，才校验
        if (StrUtil.isNotBlank(url)) {
            ThrowUtils.throwIf(url.length() > 1024, ErrorCode.PARAMS_ERROR, "url 过长");
        }
        if (StrUtil.isNotBlank(introduction)) {
            ThrowUtils.throwIf(introduction.length() > 800, ErrorCode.PARAMS_ERROR, "简介过长");
        }
    }
    /**
     * 上传图片
     * */
    @Override
    public PictureVO uploadPicture(MultipartFile multipartFile, PictureUploadRequest pictureUploadRequest, User loginUser) {
        //校验参数
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        // 判断是更新还是删除？哪来的删除？
        Long pictureId = null;
        if (pictureUploadRequest != null) {
            pictureId = pictureUploadRequest.getId();

        }
        //更新，需要判断图片是否存在
        if(pictureId != null){
            boolean exists = this.lambdaQuery().eq(Picture::getId, pictureId).exists();
            ThrowUtils.throwIf(!exists, ErrorCode.NOT_FOUND_ERROR,"图片不存在");

            /**
             * 直接调用exists()方法判断记录是否存在
             * 更高效：只查询count(1)，不查询完整记录
             * 类型安全：Picture::getId是编译时检查的
             */


            /* QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("id",pictureId);
            Picture picture = this.getOne(queryWrapper);
            ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR,"图片不存在");

            使用传统的QueryWrapper方式
            需要手动编写列名字符串"id"
            效率较低：查询完整记录而非仅判断存在性
            有拼写错误风险（字符串列名）
        */}

          // 上传照片，得到图片信息
          // 按照id 划分目录
          String uploadPathPrefix  = String.format("public/%s",loginUser.getId());
          UploadPictureResult uploadPictureResult = fileManager.uploadPicture(multipartFile, uploadPathPrefix);

          // 处理入库的信息
          Picture picture = new Picture();
          picture.setUrl(uploadPictureResult.getUrl());
          picture.setName(uploadPictureResult.getPicName());
          picture.setPicSize(uploadPictureResult.getPicSize());
          picture.setPicWidth(uploadPictureResult.getPicWidth());
          picture.setPicHeight(uploadPictureResult.getPicHeight());
          picture.setPicScale(uploadPictureResult.getPicScale());
          picture.setPicFormat(uploadPictureResult.getPicFormat());
          picture.setUserId(loginUser.getId());


          if (pictureId != null){
              // 更新 需要补充id和更新时间
              picture.setId(pictureId);
              picture.setEditTime(new Date());
          }
          //操作数据库
            boolean result = this.saveOrUpdate(picture);//智能判断(插入或更新)
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR,"图片上传失败");
            // boolean save = this.save(picture);  只执行插入

            //上传图片，得到图片信息
            return PictureVO.objToVo(picture);
    }


    /**
     * 获取图片包装类（单条）
     *
     * @param picture
     * @param request
     * @return
     */
    @Override
    public PictureVO getPictureVo(Picture picture, HttpServletRequest request) {
        PictureVO pictureVO = PictureVO.objToVo(picture);
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            pictureVO.setUser(userVO);
        }
        return pictureVO;
    }

    /**
     * 删除图片
     *
     * @param pictureId
     * @param loginUser
     */
    @Override
    public void deletePicture(long pictureId, User loginUser) {

    }


    /**
     * 获取图片包装类（分页）
     *
     * @param picturePage
     * @param request
     * @return
     */
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request) {
        // 查询
        List<Picture> records = picturePage.getRecords();
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        if (CollUtil.isEmpty(records)){
            return pictureVOPage;
        }
        // 利用流进行单个转化
        List<PictureVO> pictureVOList = records.stream()
                .map(PictureVO::objToVo)
                .collect(Collectors.toList());

        // 这里与用户信息有关联  这里不用list而用set为何？？  这里一个用户创建多个照片
        // 从 records 提取的 userId 可能有重复，而 Set 会自动去重，避免后续查询重复的用户 ID。
        Set<Long> userIdSet = records.stream().
                map(Picture::getUserId).collect(Collectors.toSet());

        //根据id查询用户返回脱敏信息
        // 将查询到的用户列表按 ID 分组
        Map<Long, List<User>> UserIdMap = userService.listByIds(userIdSet).stream().
                collect(Collectors.groupingBy(User::getId));

        //2. 填充信息
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (UserIdMap.containsKey(userId)) {
                user = UserIdMap.get(userId).get(0);
            }
            pictureVO.setUser(userService.getUserVO(user));
        });
/**
 * 性能上没有差距，风格的问题
 *         for (PictureVO pictureVO : pictureVOList) {
 *             Long userId = pictureVO.getUserId();
 *             User user = null;
 *             if(UserIdMap.containsKey(userId)){
 *                 user = UserIdMap.get(userId).get(0);
 *             }
 *             pictureVO.setUser(userService.getUserVO(user));
 *         }
 */
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;

    }

















    /**
     * 获取查询对象
     *
     * 用于动态生成数据库查询条件（QueryWrapper），
     * 支持对图片（Picture）表的多条件筛选、排序和模糊搜索。主要应用于后端服务中处理前端传入的复杂查询请求，构建灵活的 SQL 查询语句。
     **/
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if(pictureQueryRequest == null){
            return queryWrapper;
        }

        // 从对象中取值
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();

        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();

        String picFormat = pictureQueryRequest.getPicFormat();
        String searchText = pictureQueryRequest.getSearchText();
        Long userId = pictureQueryRequest.getUserId();
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        Long spaceId = pictureQueryRequest.getSpaceId();
        Date startEditTime = pictureQueryRequest.getStartEditTime();
        Date endEditTime = pictureQueryRequest.getEndEditTime();
        boolean nullSpaceId = pictureQueryRequest.isNullSpaceId();
        String sortField = pictureQueryRequest.getSortField();
        String sortOrder = pictureQueryRequest.getSortOrder();

        // 根据那个查询文本进行搜索
        if(StrUtil.isNotBlank(searchText)){
            // 这里可能会跟其它语句 使用and进行拼接    and (name like "%xxx%" or introduction like "%xxx%")
            queryWrapper.and(
                    wq -> wq.like("name",searchText).or()
                            .like("introduction",searchText)
            );
        }

        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId);
        queryWrapper.isNull(nullSpaceId, "spaceId");
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);
        queryWrapper.like(StrUtil.isNotBlank(reviewMessage), "reviewMessage", reviewMessage);
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth);
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight);
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize);
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus), "reviewStatus", reviewStatus);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId), "reviewerId", reviewerId);

        // >= startEditTime
        queryWrapper.ge(ObjUtil.isNotEmpty(startEditTime),"editTime",startEditTime);

        // <= endEditTime  queryWrapper.le??
        queryWrapper.lt(ObjUtil.isNotEmpty(endEditTime),"editTime",endEditTime);

        // JSON 数组查询？？？ 不是 List 吗 这里不涉及转化吗？,使用sql 来解决寻找？
        if (CollUtil.isNotEmpty(tags)){
            /* and (tag like "%\"Java\"%" and like "%\"Python\"%") */
            for (String tag : tags){
                queryWrapper.like("tags","\""+tag+"\"");
            }
        }


        queryWrapper.orderBy(StrUtil.isNotBlank(sortField),sortOrder.equals("ascend"),sortField);
        return queryWrapper;
    }



}

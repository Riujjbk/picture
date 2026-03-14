package com.ui.springbootinit.model.dto.user;

import com.ui.springbootinit.common.PageRequest;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户查询请求
 *
 */
// 在生成 equals 和 hashCode 方法时，包含父类 PageRequest 的字段（如 pageNum 和 pageSize）。
// callSuper = true 的效果  当设置为 true 时，Lombok 会调用父类的 equals 和 hashCode 方法，并将父类的字段纳入比较逻辑。
    //确保父类分页参数参与对象比较，避免因忽略分页条件导致的逻辑错误
@EqualsAndHashCode(callSuper = true)
@Data
public class UserQueryRequest extends PageRequest implements Serializable {
    /**
     * id
     */
    private Long id;


    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 账号
     */
    private String userAccount;

    /**
     * 简介
     */
    private String userProfile;

    /**
     * 用户角色：user/admin/ban
     */
    private String userRole;

    private static final long serialVersionUID = 1L;
}
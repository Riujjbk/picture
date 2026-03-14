package com.ui.springbootinit.model.dto.spaceuser;

import lombok.Data;

import java.io.Serializable;

@Data
public class SpaceUserQueryRequest implements Serializable {


    /**
     * ID
     */
    private Long id;

    /**
     * 空间iD
     */
    private Long spaceId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 空间角色  viewer/editor/admin
     */
    private String spaceRole;

    private static final long serialVersionUID = 1L;


}

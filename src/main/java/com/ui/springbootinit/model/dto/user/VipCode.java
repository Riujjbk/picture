package com.ui.springbootinit.model.dto.user;

import lombok.Data;

/**
 * 兑换码
 */
@Data
public class VipCode {

    private String code;

    // 0: 未使用, 1: 已使用
    private boolean hasUsed;
}

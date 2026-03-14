package com.ui.springbootinit.controller;


import co.elastic.clients.elasticsearch.xpack.usage.Base;
import com.ui.springbootinit.common.BaseResponse;
import com.ui.springbootinit.common.ResultUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/")
public class MainController {


    /**
     * 健康检查
     * @return
     */
    @GetMapping("/health")
    public BaseResponse<String> health(){
        return ResultUtils.success("ok");
    }


}

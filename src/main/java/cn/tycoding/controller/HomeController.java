package cn.tycoding.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页控制器
 *
 * @auther TyCoding
 * @date 2018/9/28
 */
@Controller
public class HomeController {

    // 不再处理根路径请求，让Spring Boot使用静态资源目录下的index.html

    /**
     * 设备监控页面
     * @return
     */
    // Legacy index entry used by older template links.
    @GetMapping("/index")
    public String index() {
        return "forward:/index.html";
    }

    // Legacy URLs now lead to the maintained single-page application.
    @GetMapping("/device")
    public String device() {
        return "redirect:/index#/device-status";
    }

    /**
     * 告警中心页面
     * @return
     */
    @GetMapping("/alert")
    public String alert() {
        return "redirect:/index#/alert";
    }

    /**
     * 智能诊断页面
     * @return
     */
    @GetMapping("/diagnosis")
    public String diagnosis() {
        return "redirect:/index#/fault-diagnosis";
    }

    /**
     * 数据看板页面
     * @return
     */
    @GetMapping("/dashboard")
    public String dashboard() {
        return "redirect:/index#/dashboard";
    }

    /**
     * 图像异常检测页面
     * @return
     */
    @GetMapping("/image-anomaly")
    public String imageAnomaly() {
        return "redirect:/index#/image";
    }

}

package cn.tycoding.controller;

import cn.tycoding.entity.Result;
import cn.tycoding.service.ImageAnomalyDetectionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/image-anomaly")
public class ImageAnomalyController {

    private final ImageAnomalyDetectionService imageAnomalyDetectionService;

    public ImageAnomalyController(ImageAnomalyDetectionService imageAnomalyDetectionService) {
        this.imageAnomalyDetectionService = imageAnomalyDetectionService;
    }

    @PostMapping("/detect")
    public Result detect(@RequestParam(value = "file", required = false) MultipartFile file,
                         @RequestParam(value = "image", required = false) MultipartFile image,
                         @RequestParam(value = "deviceDbId", required = false) Long deviceDbId,
                         @RequestParam(value = "deviceCode", required = false) String deviceCode,
                         @RequestParam(value = "remark", required = false) String remark) throws IOException {
        MultipartFile actualFile = file != null ? file : image;
        Map<String, Object> data = imageAnomalyDetectionService.detect(actualFile, deviceDbId, deviceCode, remark);

        Result result = new Result();
        boolean isAnomaly = Boolean.TRUE.equals(data.get("isAnomaly"));
        boolean invalidImage = Boolean.TRUE.equals(data.get("invalidImage"));
        result.setSuccess(true);
        result.setCode(isAnomaly ? 1 : 0);
        if (invalidImage) {
            result.setMsg("图片未通过工业设备有效性校验");
        } else if (isAnomaly) {
            result.setMsg("检测到疑似异常");
        } else {
            result.setMsg("未发现明显异常");
        }
        result.setData(data);
        return result;
    }
}

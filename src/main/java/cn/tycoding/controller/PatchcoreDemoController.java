package cn.tycoding.controller;

import cn.tycoding.entity.Result;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Same-origin gateway for the local MVTec AD metal_nut model demo. */
@RestController
@RequestMapping("/api/patchcore-demo")
public class PatchcoreDemoController {

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build();
    private final ObjectMapper objectMapper;
    private final String apiUrl;

    public PatchcoreDemoController(ObjectMapper objectMapper,
                                   @Value("${patchcore.api-url:http://127.0.0.1:8010}") String apiUrl) {
        this.objectMapper = objectMapper;
        this.apiUrl = apiUrl.replaceAll("/+$", "");
    }

    @PostMapping("/detect")
    public ResponseEntity<Result> detect(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > 10L * 1024L * 1024L) {
            return failure(HttpStatus.BAD_REQUEST, "请上传不超过 10 MB 的零件图片");
        }
        String contentType = file.getContentType();
        if (!"image/png".equals(contentType) && !"image/jpeg".equals(contentType)) {
            return failure(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "仅支持 PNG 或 JPEG 图片");
        }

        RequestBody imageBody = RequestBody.create(file.getBytes(), MediaType.parse(contentType));
        RequestBody multipart = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", "sample.png", imageBody)
                .build();
        Request request = new Request.Builder().url(apiUrl + "/predict").post(multipart).build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                return failure(HttpStatus.BAD_GATEWAY, "模型服务无法完成检测，请检查图片和服务状态");
            }
            Map<String, Object> prediction = objectMapper.readValue(
                    response.body().string(), new TypeReference<Map<String, Object>>() {});
            Result result = new Result();
            result.setSuccess(true);
            result.setCode(Boolean.TRUE.equals(prediction.get("isAnomaly")) ? 1 : 0);
            result.setMsg(Boolean.TRUE.equals(prediction.get("isAnomaly")) ? "检测到零件表面异常" : "未检测到明显零件表面异常");
            result.setData(prediction);
            return ResponseEntity.ok(result);
        } catch (IOException exception) {
            return failure(HttpStatus.SERVICE_UNAVAILABLE, "本地模型服务未启动或暂时不可用");
        }
    }

    private ResponseEntity<Result> failure(HttpStatus status, String message) {
        Result result = new Result();
        result.setSuccess(false);
        result.setCode(status.value());
        result.setMsg(message);
        return ResponseEntity.status(status).body(result);
    }
}

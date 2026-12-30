package com.example.safety.controller.camera;

import com.example.safety.camera.service.AiAlertService;
import com.example.safety.common.BPage;
import com.example.safety.common.Result;
import com.example.safety.entity.camera.AiAlert;
import com.example.safety.entity.camera.param.AiAlertParam;
import com.example.safety.security.LoginUser;
import com.example.safety.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;

/**
 * 任务 3-3 AI 监测报警接口：
 * POST /aiAlert/selectPage   分页查询报警记录（设备编号/报警类型/状态/时间范围）
 * POST /aiAlert/get/{id}     查询报警详情
 * POST /aiAlert/update       处理报警（记录处置人、处置内容、处置时间、更新人ID）
 * GET  /aiAlert/image/{file} 查看报警重绘图片（也可通过 /ai-image/{file} 静态访问）
 */
@RestController("aiAlertController")
@RequestMapping({"/aiAlert", "/api/aiAlert"})
@RequiredArgsConstructor
public class AiAlertController {
    private final AiAlertService aiAlertService;

    @Value("${app.ai.image-dir:./ai_image}")
    private String imageDir;

    @PostMapping("/selectPage")
    public Result<BPage<AiAlert>> selectPage(@RequestBody(required = false) AiAlertParam query) {
        return Result.ok(aiAlertService.selectPage(query));
    }

    @PostMapping("/get/{id}")
    public Result<AiAlert> get(@PathVariable("id") Integer id) {
        return Result.ok(aiAlertService.getAiAlertById(id));
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody AiAlert aiAlert) {
        if (aiAlert == null || aiAlert.getId() == null) {
            return Result.error(400, "报警ID不能为空");
        }
        AiAlert existing = aiAlertService.getAiAlertById(aiAlert.getId());
        if (existing == null) {
            return Result.error(404, "报警记录不存在");
        }
        Date now = new Date();
        aiAlert.setUpdateTime(now);
        aiAlert.setHandleTime(now);
        try {
            LoginUser user = SecurityUtils.currentUser();
            aiAlert.setUpdateUserId(user.getId());
            if (aiAlert.getHandleBy() == null || aiAlert.getHandleBy().isBlank()) {
                aiAlert.setHandleBy(user.getRealName() == null || user.getRealName().isBlank()
                        ? user.getUsername() : user.getRealName());
            }
        } catch (Exception ignored) {
            // 非 Web 线程调用时 SecurityContext 为空，不阻断处置逻辑
        }
        boolean updated = aiAlertService.updateById(aiAlert);
        if (!updated) {
            return Result.error(500, "报警处置保存失败");
        }
        return Result.ok();
    }

    @GetMapping("/image/{fileName}")
    public ResponseEntity<byte[]> image(@PathVariable("fileName") String fileName) {
        if (fileName == null || !fileName.matches("[A-Za-z0-9_-]+\\.(jpg|jpeg|png)")) {
            return ResponseEntity.badRequest().build();
        }
        Path dir = Paths.get(imageDir == null || imageDir.isBlank() ? "./ai_image" : imageDir);
        if (!dir.isAbsolute()) {
            dir = Paths.get(System.getProperty("user.dir"), imageDir == null || imageDir.isBlank() ? "./ai_image" : imageDir);
        }
        Path file = dir.toAbsolutePath().normalize().resolve(fileName).normalize();
        if (!file.startsWith(dir.toAbsolutePath().normalize()) || !Files.isRegularFile(file)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        try {
            byte[] bytes = Files.readAllBytes(file);
            MediaType type = fileName.toLowerCase().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return ResponseEntity.ok()
                    .contentType(type)
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(bytes);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
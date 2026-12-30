package com.example.safety.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("video_process_task")
public class VideoProcessTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String taskNo;
    private Long cameraId;
    private String jobType;
    private String status;
    private String framePath;
    private String aiResult;
    private String message;
    private LocalDateTime createTime;
    private LocalDateTime finishTime;
}
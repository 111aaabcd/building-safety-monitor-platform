package com.example.safety.entity.camera;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.HashMap;
import java.util.List;

/**
 * 任务 3-3 AI 图片检测统一响应结果。
 * 支持 type 1未带安全帽 2未穿安全衣 3工作现场吸烟 4夜间施工 5工作现场明烟 6工作现场明火。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class AIDetectionResult {
    @JsonProperty("type")
    private Integer type;

    @JsonProperty("total_objects")
    private Integer totalObjects;

    @JsonProperty("valid_count")
    private Integer validCount;

    @JsonProperty("boxes")
    private List<DetectionBox> boxes;

    public String getTypeName() {
        if (type == null) {
            return "未知";
        }
        switch (type) {
            case 1:
                return "未带安全帽";
            case 2:
                return "未穿安全衣";
            case 3:
                return "工作现场吸烟";
            case 4:
                return "夜间施工";
            case 5:
                return "工作现场明烟";
            case 6:
                return "工作现场明火";
            default:
                return "未知";
        }
    }

    /**
     * 坐标及置信度信息。
     */
    @Data
    @EqualsAndHashCode(callSuper = false)
    @Accessors(chain = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DetectionBox {
        @JsonProperty("x1")
        private Double x1;
        @JsonProperty("y1")
        private Double y1;
        @JsonProperty("x2")
        private Double x2;
        @JsonProperty("y2")
        private Double y2;
        @JsonProperty("confidence")
        private Double confidence;

        public Double getX1() {
            return x1;
        }

        public void setX1(Double x1) {
            this.x1 = x1;
        }

        public Double getY1() {
            return y1;
        }

        public void setY1(Double y1) {
            this.y1 = y1;
        }

        public Double getX2() {
            return x2;
        }

        public void setX2(Double x2) {
            this.x2 = x2;
        }

        public Double getY2() {
            return y2;
        }

        public void setY2(Double y2) {
            this.y2 = y2;
        }

        public Double getConfidence() {
            return confidence;
        }

        public void setConfidence(Double confidence) {
            this.confidence = confidence;
        }
    }

    /**
     * 判断检测结果列表中是否存在有效违规目标。
     */
    public static Boolean isValidDetectionResult(List<AIDetectionResult> list) {
        if (list == null || list.isEmpty()) {
            return false;
        }
        for (AIDetectionResult result : list) {
            if (result != null && result.getValidCount() != null && result.getValidCount() > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 报警合并策略：只有出现新的有效目标（新增检测类别，或同一类别的有效违规数量增加）才新建报警。
     * 目标减少或不变时视为同一事件，不重复报警。
     */
    public static Boolean checkDetectionResult(List<AIDetectionResult> oldList, List<AIDetectionResult> newList) {
        if (oldList == null || oldList.isEmpty()) {
            return true;
        }
        if (newList == null) {
            return false;
        }
        if (oldList.size() != newList.size()) {
            return true;
        }
        HashMap<Integer, AIDetectionResult> oldMap = new HashMap<>();
        for (AIDetectionResult result : oldList) {
            if (result != null) {
                oldMap.put(result.getType(), result);
            }
        }
        for (AIDetectionResult result : newList) {
            if (result == null) {
                continue;
            }
            AIDetectionResult oldResult = oldMap.get(result.getType());
            if (oldResult == null) {
                return true;
            }
            int oldValid = oldResult.getValidCount() == null ? 0 : oldResult.getValidCount();
            int newValid = result.getValidCount() == null ? 0 : result.getValidCount();
            if (oldValid < newValid) {
                return true;
            }
        }
        return false;
    }
}
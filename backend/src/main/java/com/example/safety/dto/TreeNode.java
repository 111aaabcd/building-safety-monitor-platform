package com.example.safety.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class TreeNode {
    private Long id;
    private String name;
    private String code;
    private Long parentId;
    private String extra;
    private Integer sortNo;
    private Integer status;
    private List<TreeNode> children = new ArrayList<>();
}
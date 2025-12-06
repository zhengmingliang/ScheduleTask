package com.alianga.scheduletask.service;

import org.springframework.stereotype.Service;

@Service
public class TargetService {
    public String run() {
        System.out.println("TargetService任务执行中...");
        System.out.println("TargetService任务执行完成...");
        return "任务执行成功！";
    }
}

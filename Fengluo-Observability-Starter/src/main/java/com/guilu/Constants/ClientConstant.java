package com.guilu.Constants;

public interface ClientConstant {
    String POINT_HEADER_REQUEST = "POINT_REQUEST";

    /**
     * 任务接口路径。均为完整路径（以 / 开头），客户端与 RequestPoint 共用，
     * 避免类级 @RequestMapping + 方法级完整路径拼接出 /task/task/run。
     */
    interface Task {
        String TASK = "/task";
        String RUN = TASK + "/run";
        String RUNTASKGROUP = TASK+"/run/group";
        String CANCEL = TASK + "/cancel";
        String CANCELTASKGROUP = TASK +"/cancel/group";
        String GETWAITTASK = TASK + "/get/wait/tasks";
        String GETSCHEDULEDTASK = TASK + "/get/scheduled/task";
        String REGISTERTASK = TASK + "/register";
        String GETLOGRECORD = TASK + "/getLogRecord";

        String RECORDTASK = "/addRecord";
        String TASKRECORDURL = "/task/execution"+RECORDTASK;

    }

    interface Pool {
        String POOL = "/pool";
        String UPDATE = POOL + "/update";
        String REGISTER = POOL + "/register";
        String REMOVE = POOL + "/remove";
    }
}

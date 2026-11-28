package cn.xxx.doc_rag_system.controller;

import cn.xxx.doc_rag_system.common.BizException;
import cn.xxx.doc_rag_system.common.ErrorCode;
import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import cn.xxx.doc_rag_system.config.RequireRole;
import cn.xxx.doc_rag_system.dto.QaRecordVO;
import cn.xxx.doc_rag_system.service.QaService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 问答记录接口：API-16 本人记录（学生）、API-17 全部记录（教师只读/管理员）。
 * 数据范围（BR-记录-01）：API-16 以会话用户为 student_id 过滤，服务端保证仅本人；
 * API-17 不提供任何按学生写入的路径，学生访问被拦截器拒绝（AC-记录-02）。
 */
@RestController
@RequestMapping("/api/records")
public class RecordController {

    private final QaService qaService;

    public RecordController(QaService qaService) {
        this.qaService = qaService;
    }

    /** API-16 GET /api/records/my?keyword=&type=&from=&to= （yyyy-MM-dd） */
    @RequireRole("student")
    @GetMapping("/my")
    public Result<List<QaRecordVO>> my(@RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String type,
                                       @RequestParam(required = false) String from,
                                       @RequestParam(required = false) String to,
                                       HttpSession session) {
        LoginUser loginUser = (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
        return Result.ok(qaService.myRecords(loginUser.getId(), trim(keyword), trim(type),
                parseDate(from, "from"), parseDate(to, "to")));
    }

    /** API-17 GET /api/records/all?keyword=&type=&from=&to= （教师只读/管理员） */
    @RequireRole({"teacher", "admin"})
    @GetMapping("/all")
    public Result<List<QaRecordVO>> all(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String type,
                                        @RequestParam(required = false) String from,
                                        @RequestParam(required = false) String to) {
        return Result.ok(qaService.allRecords(trim(keyword), trim(type),
                parseDate(from, "from"), parseDate(to, "to")));
    }

    private String trim(String s) {
        return s == null ? null : s.trim();
    }

    private LocalDate parseDate(String s, String param) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "时间参数 " + param + " 格式应为 yyyy-MM-dd");
        }
    }
}

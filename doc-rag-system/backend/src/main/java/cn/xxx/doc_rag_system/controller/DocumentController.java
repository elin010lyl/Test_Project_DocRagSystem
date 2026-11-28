package cn.xxx.doc_rag_system.controller;

import cn.xxx.doc_rag_system.common.LoginUser;
import cn.xxx.doc_rag_system.common.Result;
import cn.xxx.doc_rag_system.config.RequireRole;
import cn.xxx.doc_rag_system.dto.DocumentVO;
import cn.xxx.doc_rag_system.service.DocumentService;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文档接口（教师侧 + 管理员侧文档操作）：API-04/05/06/07/10/11/12/13/14。
 * 角色由 @RequireRole 限定；教师数据范围（本人文档）在 Service 层校验（BR-文档-02）。
 * 登录态从 HttpSession 读取（M1 约定，7.1 认证原则）。
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    private static LoginUser me(HttpSession session) {
        return (LoginUser) session.getAttribute(LoginUser.SESSION_KEY);
    }

    /** API-04 GET /api/documents/my 本人文档列表（教师） */
    @RequireRole("teacher")
    @GetMapping("/my")
    public Result<List<DocumentVO>> my(HttpSession session) {
        return Result.ok(documentService.listMy(me(session)));
    }

    /** API-05 POST /api/documents 上传文档（multipart，教师，保存为草稿） */
    @RequireRole("teacher")
    @PostMapping
    public Result<DocumentVO> upload(@RequestParam("title") String title,
                                     @RequestParam("file") MultipartFile file,
                                     HttpSession session) {
        return Result.ok(documentService.upload(me(session), title, file));
    }

    /** API-06 POST /api/documents/{id}/submit 提交审核（教师本人，ST-01） */
    @RequireRole("teacher")
    @PostMapping("/{id}/submit")
    public Result<DocumentVO> submit(@PathVariable Long id, HttpSession session) {
        return Result.ok(documentService.submit(me(session), id));
    }

    /** API-07 POST /api/documents/{id}/resubmit 修改重传（教师本人，ST-06） */
    @RequireRole("teacher")
    @PostMapping("/{id}/resubmit")
    public Result<DocumentVO> resubmit(@PathVariable Long id,
                                       @RequestParam("title") String title,
                                       @RequestParam("file") MultipartFile file,
                                       HttpSession session) {
        return Result.ok(documentService.resubmit(me(session), id, title, file));
    }

    /** API-10 GET /api/documents/all 全部文档（管理员） */
    @RequireRole("admin")
    @GetMapping("/all")
    public Result<List<DocumentVO>> all() {
        return Result.ok(documentService.listAll());
    }

    /** API-11 POST /api/documents/{id}/offline 下架（管理员，published → offline） */
    @RequireRole("admin")
    @PostMapping("/{id}/offline")
    public Result<DocumentVO> offline(@PathVariable Long id, HttpSession session) {
        return Result.ok(documentService.offline(me(session), id));
    }

    /** API-12 POST /api/documents/{id}/republish 重新上架（管理员，offline → parsing） */
    @RequireRole("admin")
    @PostMapping("/{id}/republish")
    public Result<DocumentVO> republish(@PathVariable Long id, HttpSession session) {
        return Result.ok(documentService.republish(me(session), id));
    }

    /** API-13 POST /api/documents/{id}/retry-parse 重试解析（管理员，Q-01 已确认） */
    @RequireRole("admin")
    @PostMapping("/{id}/retry-parse")
    public Result<DocumentVO> retryParse(@PathVariable Long id, HttpSession session) {
        return Result.ok(documentService.retryParse(me(session), id));
    }

    /** API-14 POST /api/documents/{id}/delete 逻辑删除（管理员，ST-09） */
    @RequireRole("admin")
    @PostMapping("/{id}/delete")
    public Result<DocumentVO> delete(@PathVariable Long id, HttpSession session) {
        return Result.ok(documentService.delete(me(session), id));
    }

    /** API-21 GET /api/documents/{id}/file 查看文档原文（管理员任意；教师限本人；md 内联，docx/pptx 下载） */
    @RequireRole({"admin", "teacher"})
    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable Long id, HttpSession session) {
        DocumentService.OpenedFile f = documentService.openFile(me(session), id);
        String contentType = switch (f.format()) {
            case "md" -> "text/plain;charset=UTF-8";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default -> "application/octet-stream";
        };
        boolean inline = "md".equals(f.format());
        ContentDisposition disposition = ContentDisposition
                .builder(inline ? "inline" : "attachment")
                .filename(f.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new FileSystemResource(f.path()));
    }
}

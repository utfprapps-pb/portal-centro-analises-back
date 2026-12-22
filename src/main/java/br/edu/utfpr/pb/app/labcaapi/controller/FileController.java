package br.edu.utfpr.pb.app.labcaapi.controller;

import br.edu.utfpr.pb.app.labcaapi.exceptions.ValidationException;
import br.edu.utfpr.pb.app.labcaapi.model.Attachment;
import br.edu.utfpr.pb.app.labcaapi.model.User;
import br.edu.utfpr.pb.app.labcaapi.service.UserService;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageKeys;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageObjectNotFoundException;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageService;
import br.edu.utfpr.pb.app.labcaapi.storage.StoredObject;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * Upload e leitura de anexos. O bucket do RustFS é privado: o navegador busca o
 * arquivo aqui, com o token, em vez de receber uma URL do storage.
 * O acesso exige usuário autenticado (ver WebSecurity).
 */
@RestController
@RequestMapping("/files")
public class FileController {

    private final StorageService storageService;
    private final UserService userService;

    public FileController(StorageService storageService, UserService userService) {
        this.storageService = storageService;
        this.userService = userService;
    }

    /**
     * Grava o arquivo na pasta do usuário logado. O front ainda envia "bucket"
     * (id do usuário), mas a pasta vem do token, para ninguém gravar na pasta de outro.
     */
    @PostMapping("/upload")
    public ResponseEntity<Attachment> upload(@RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ValidationException("Arquivo vazio.");
        }
        User user = userService.findSelfUser();
        if (user == null || user.getId() == null) {
            throw new ValidationException("Usuário não encontrado.");
        }
        String folder = StorageKeys.folderForUser(user.getId());
        String name = StorageKeys.newObjectName(file.getOriginalFilename());
        String contentType = StorageKeys.normalizeContentType(file.getContentType());

        try (InputStream content = file.getInputStream()) {
            storageService.put(StorageKeys.key(folder, name), content, file.getSize(), contentType);
        }

        return ResponseEntity.ok(Attachment.builder()
                .fileName(file.getOriginalFilename())
                .fileHash(name)
                .contentType(contentType)
                .bucket(folder)
                .fileSize(file.getSize())
                .createdAt(LocalDateTime.now())
                .build());
    }

    /**
     * Entrega o arquivo. Imagens conhecidas saem inline; o resto sai como download
     * binário. nosniff e o CSP sandbox impedem o navegador de executar o conteúdo.
     */
    @GetMapping("/{folder}/{name}")
    public ResponseEntity<InputStreamResource> get(@PathVariable String folder, @PathVariable String name) {
        StoredObject object = storageService.get(StorageKeys.key(folder, name));

        String type = StorageKeys.safeResponseType(object.contentType());
        ContentDisposition disposition = StorageKeys.isInlineImage(object.contentType())
                ? ContentDisposition.inline().build()
                : ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build();

        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(type))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; sandbox")
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate());
        if (object.size() >= 0) {
            response.contentLength(object.size());
        }
        return response.body(new InputStreamResource(object.content()));
    }

    @ExceptionHandler(StorageObjectNotFoundException.class)
    public ResponseEntity<Void> notFound() {
        return ResponseEntity.notFound().build();
    }
}

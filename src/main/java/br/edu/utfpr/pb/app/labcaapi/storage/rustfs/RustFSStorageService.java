package br.edu.utfpr.pb.app.labcaapi.storage.rustfs;

import br.edu.utfpr.pb.app.labcaapi.storage.StorageException;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageObjectNotFoundException;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageService;
import br.edu.utfpr.pb.app.labcaapi.storage.StoredItem;
import br.edu.utfpr.pb.app.labcaapi.storage.StoredObject;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Storage no RustFS (S3-compatível). A API acessa o RustFS pela rede docker
 * interna; o bucket é privado e o navegador não fala com ele.
 */
@Slf4j
@Service
public class RustFSStorageService implements StorageService {

    private static final Set<String> NOT_FOUND_CODES = Set.of("NoSuchKey", "NoSuchObject", "NotFound");
    private static final long PART_SIZE = 10L * 1024 * 1024;

    private final MinioClient rustfsClient;
    private final String bucket;

    public RustFSStorageService(MinioClient rustfsClient, @Value("${storage.bucket}") String bucket) {
        this.rustfsClient = rustfsClient;
        this.bucket = bucket;
        checkBucket();
    }

    @Override
    public void put(String key, InputStream content, long size, String contentType) {
        try {
            rustfsClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(content, size, size < 0 ? PART_SIZE : -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Falha ao gravar o arquivo no storage.", e);
        }
    }

    @Override
    public StoredObject get(String key) {
        try {
            GetObjectResponse response = rustfsClient.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .build());
            String contentType = response.headers().get("Content-Type");
            String length = response.headers().get("Content-Length");
            long size = length == null ? -1 : Long.parseLong(length);
            return new StoredObject(response, contentType, size);
        } catch (ErrorResponseException e) {
            if (NOT_FOUND_CODES.contains(e.errorResponse().code())) {
                throw new StorageObjectNotFoundException("Arquivo não encontrado.");
            }
            throw new StorageException("Falha ao ler o arquivo do storage.", e);
        } catch (Exception e) {
            throw new StorageException("Falha ao ler o arquivo do storage.", e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            rustfsClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Falha ao remover o arquivo do storage.", e);
        }
    }

    @Override
    public List<StoredItem> list() {
        try {
            List<StoredItem> items = new ArrayList<>();
            for (Result<Item> result : rustfsClient.listObjects(ListObjectsArgs.builder()
                    .bucket(bucket)
                    .recursive(true)
                    .build())) {
                Item item = result.get();
                if (!item.isDir()) {
                    items.add(new StoredItem(item.objectName(), item.lastModified()));
                }
            }
            return items;
        } catch (Exception e) {
            throw new StorageException("Falha ao listar os arquivos do storage.", e);
        }
    }

    /**
     * Só confere o bucket: ele é criado no console do RustFS, e o usuário da
     * aplicação tem permissão apenas sobre ele (sem s3:CreateBucket).
     */
    private void checkBucket() {
        try {
            if (!rustfsClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                log.error("Bucket '{}' não existe no storage. Crie-o no console do RustFS.", bucket);
            }
        } catch (Exception e) {
            log.error("Falha ao conferir o bucket '{}' no storage.", bucket, e);
        }
    }
}

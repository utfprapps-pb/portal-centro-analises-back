package br.edu.utfpr.pb.app.labcaapi.storage.rustfs;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cliente S3 do RustFS. O RustFS é compatível com a API S3, então usa o SDK Java
 * {@code io.minio} (Apache-2.0) apenas como cliente S3 genérico; não há servidor MinIO.
 */
@Configuration
public class RustFSConfig {

    @Bean
    public MinioClient rustfsClient(@Value("${storage.url}") String url,
                                    @Value("${storage.access-key}") String accessKey,
                                    @Value("${storage.secret-key}") String secretKey) {
        return MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                .build();
    }
}

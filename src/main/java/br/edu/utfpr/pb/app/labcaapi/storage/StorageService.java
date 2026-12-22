package br.edu.utfpr.pb.app.labcaapi.storage;

import java.io.InputStream;
import java.util.List;

/**
 * Armazenamento de anexos (RustFS/S3) em um único bucket por ambiente.
 * O navegador nunca acessa o storage: leitura e escrita passam pela API.
 *
 * <p>A chave do objeto é "{pasta}/{nome}" (ver {@link StorageKeys#key}). A pasta é o
 * valor da coluna {@code bucket} de {@code tb_attachment}, que no MinIO era o nome
 * do bucket de cada usuário ("001", "042"...); o nome é a coluna {@code file_hash}.
 */
public interface StorageService {

    void put(String key, InputStream content, long size, String contentType);

    /**
     * Abre o objeto para leitura. O chamador deve fechar {@link StoredObject#content()}.
     *
     * @throws StorageObjectNotFoundException se o objeto não existir
     */
    StoredObject get(String key);

    void delete(String key);

    /** Todos os objetos do bucket, para a limpeza de órfãos. */
    List<StoredItem> list();
}

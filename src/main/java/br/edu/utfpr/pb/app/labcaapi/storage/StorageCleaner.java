package br.edu.utfpr.pb.app.labcaapi.storage;

import br.edu.utfpr.pb.app.labcaapi.service.AttachmentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Remove do bucket os arquivos que nenhum anexo do banco referencia: uploads de
 * formulários que não foram salvos e anexos excluídos cuja remoção falhou.
 *
 * <p>Só apaga objetos com mais de {@link #MIN_AGE} (o upload acontece antes de o
 * formulário ser salvo) e não roda com o banco sem anexos, para uma falha de
 * leitura do banco não esvaziar o bucket.
 */
@Slf4j
@Component
public class StorageCleaner {

    static final Duration MIN_AGE = Duration.ofDays(2);

    private final StorageService storageService;
    private final AttachmentService attachmentService;

    public StorageCleaner(StorageService storageService, AttachmentService attachmentService) {
        this.storageService = storageService;
        this.attachmentService = attachmentService;
    }

    // Todos os dias à meia-noite.
    @Scheduled(cron = "0 0 0 * * ?")
    public void removeOrphans() {
        Set<String> referenced = attachmentService.getAll().stream()
                .filter(it -> it.getBucket() != null && it.getFileHash() != null)
                .map(it -> it.getBucket() + "/" + it.getFileHash())
                .collect(Collectors.toSet());
        if (referenced.isEmpty()) {
            log.warn("Limpeza do storage ignorada: nenhum anexo no banco.");
            return;
        }

        List<String> orphans = orphanKeys(storageService.list(), referenced, ZonedDateTime.now());
        for (String key : orphans) {
            try {
                storageService.delete(key);
            } catch (StorageException e) {
                log.error("Falha ao remover o arquivo órfão '{}'.", key, e);
            }
        }
        log.info("Limpeza do storage: {} arquivo(s) órfão(s) removido(s).", orphans.size());
    }

    /** Chaves "pasta/nome" sem anexo no banco e mais antigas que {@link #MIN_AGE}. */
    static List<String> orphanKeys(List<StoredItem> items, Set<String> referenced, ZonedDateTime now) {
        ZonedDateTime limit = now.minus(MIN_AGE);
        return items.stream()
                .filter(it -> it.key().split("/", -1).length == 2)
                .filter(it -> !referenced.contains(it.key()))
                .filter(it -> it.lastModified() != null && it.lastModified().isBefore(limit))
                .map(StoredItem::key)
                .toList();
    }
}

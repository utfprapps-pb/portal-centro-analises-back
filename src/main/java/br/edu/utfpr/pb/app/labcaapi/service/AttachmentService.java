package br.edu.utfpr.pb.app.labcaapi.service;

import br.edu.utfpr.pb.app.labcaapi.generic.crud.GenericService;
import br.edu.utfpr.pb.app.labcaapi.model.Attachment;
import br.edu.utfpr.pb.app.labcaapi.model.ObjectReturn;
import br.edu.utfpr.pb.app.labcaapi.repository.AttachmentRepository;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageKeys;
import br.edu.utfpr.pb.app.labcaapi.storage.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AttachmentService extends GenericService<Attachment, Long> {

    private final StorageService storageService;

    public AttachmentService(AttachmentRepository attachmentRepository, StorageService storageService) {
        super(attachmentRepository);
        this.storageService = storageService;
    }

    @Override
    public ObjectReturn deleteById(Long id) throws Exception {
        Attachment attachment = findOneById(id);
        ObjectReturn result = super.deleteById(id);
        // Se a remoção no storage falhar, o arquivo fica órfão e o StorageCleaner o remove depois.
        try {
            storageService.delete(StorageKeys.key(attachment.getBucket(), attachment.getFileHash()));
        } catch (RuntimeException e) {
            log.error("Falha ao remover o anexo {} do storage.", id, e);
        }
        return result;
    }
}

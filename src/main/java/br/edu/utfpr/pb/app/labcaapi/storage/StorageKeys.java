package br.edu.utfpr.pb.app.labcaapi.storage;

import br.edu.utfpr.pb.app.labcaapi.exceptions.ValidationException;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Regras de chaves e tipos dos anexos. Pasta e nome chegam pela URL, então são
 * validados antes de virar chave no bucket: sem isso um "../" sairia da pasta.
 */
public final class StorageKeys {

    /** Pasta do anexo: o antigo bucket do usuário no MinIO ("001", "042"...). */
    private static final Pattern FOLDER = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,62}");
    private static final Pattern EXTENSION = Pattern.compile("[A-Za-z0-9]{1,10}");
    private static final int MAX_NAME_LENGTH = 255;
    private static final int MAX_CONTENT_TYPE_LENGTH = 100;

    /** Formatos exibidos como imagem. SVG fica de fora: pode carregar script. */
    private static final Set<String> INLINE_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp");

    private StorageKeys() {
    }

    public static String key(String folder, String name) {
        return validateFolder(folder) + "/" + validateName(name);
    }

    public static String validateFolder(String folder) {
        if (folder == null || !FOLDER.matcher(folder).matches()) {
            throw new ValidationException("Pasta de arquivo inválida.");
        }
        return folder;
    }

    /**
     * Nome do objeto. Os anexos antigos usam "{uuid}{extensão original}", e a extensão
     * veio do nome do arquivo do usuário; por isso a regra só barra o que é perigoso.
     */
    public static String validateName(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH
                || name.equals(".") || name.equals("..")
                || name.contains("/") || name.contains("\\")) {
            throw new ValidationException("Nome de arquivo inválido.");
        }
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
                throw new ValidationException("Nome de arquivo inválido.");
            }
        }
        return name;
    }

    /** Pasta de um usuário, no mesmo formato do front antigo: id com zeros à esquerda até 3 dígitos. */
    public static String folderForUser(long userId) {
        return String.format("%03d", userId);
    }

    /** Nome novo: uuid sem hífens + extensão do arquivo original, se for simples ("abc.pdf" -> ".pdf"). */
    public static String newObjectName(String originalFilename) {
        String name = UUID.randomUUID().toString().replace("-", "");
        if (originalFilename != null) {
            int dot = originalFilename.lastIndexOf('.');
            if (dot >= 0) {
                String extension = originalFilename.substring(dot + 1);
                if (EXTENSION.matcher(extension).matches()) {
                    name += "." + extension.toLowerCase(Locale.ROOT);
                }
            }
        }
        return name;
    }

    /** Tipo guardado no banco e no storage. Só serve para ícone; a resposta usa {@link #safeResponseType}. */
    public static String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "application/octet-stream";
        }
        int semicolon = contentType.indexOf(';');
        String type = (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType)
                .trim().toLowerCase(Locale.ROOT);
        if (type.isEmpty() || type.length() > MAX_CONTENT_TYPE_LENGTH || !type.matches("[a-z0-9.+-]+/[a-z0-9.+-]+")) {
            return "application/octet-stream";
        }
        return type;
    }

    public static boolean isInlineImage(String contentType) {
        return INLINE_IMAGE_TYPES.contains(normalizeContentType(contentType));
    }

    /**
     * Tipo enviado na leitura. Só imagens conhecidas saem com o próprio tipo; o resto
     * (PDF, planilhas, SVG...) sai como binário, para download, e o navegador não interpreta.
     */
    public static String safeResponseType(String storedType) {
        return isInlineImage(storedType) ? normalizeContentType(storedType) : "application/octet-stream";
    }
}

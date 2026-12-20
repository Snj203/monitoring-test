package kg.safety.monitoring.e2e.pages;

/**
 * Interface strings the tests look for, copied from {@code frontend/src/i18n/ru.ts}.
 * When the UI text changes, change it here too.
 */
public final class UiText {

    public static final String APP_TITLE = "Мониторинг СИЗ";
    public static final String NAV_VIDEOS = "Видео";
    public static final String UPLOAD_TITLE = "Загрузить видео";
    public static final String UPLOAD_WRONG_TYPE = "Неподдерживаемый формат. Загрузите MP4, MOV или AVI.";
    public static final String VIDEOS_TITLE = "Загруженные видео";
    public static final String VIDEOS_EMPTY = "Пока нет видео — загрузите первое.";
    public static final String BACK = "← Все видео";
    public static final String NOT_FOUND = "Видео не найдено.";
    public static final String VIOLATIONS_TITLE = "Нарушения";
    public static final String VIOLATIONS_EMPTY = "Нарушений не найдено.";
    public static final String SHOW_BOXES = "Показывать рамки";

    public static final String STATUS_QUEUED = "В очереди";
    public static final String STATUS_PROCESSING = "Обработка";
    public static final String STATUS_DONE = "Готово";
    public static final String STATUS_FAILED = "Ошибка";

    /** Message of the backend for an {@code .mp4} whose content is not MP4. */
    public static final String SERVER_INVALID_MP4 = "File content is not a valid MP4 video.";

    /** Constants only. */
    private UiText() {
    }
}

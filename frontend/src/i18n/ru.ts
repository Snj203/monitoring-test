import type { VideoJobStatus } from '../api/types'

/**
 * Interface strings in Russian. Kept in one place so the Kyrgyz version (FR-17) is a second file.
 */
export const ru = {
  appTitle: 'Мониторинг СИЗ',
  navVideos: 'Видео',
  uploadTitle: 'Загрузить видео',
  uploadHint: 'MP4, MOV или AVI, до 500 МБ. Перетащите файл сюда или выберите его.',
  uploadChoose: 'Выбрать файл',
  uploading: 'Загрузка',
  uploadWrongType: 'Неподдерживаемый формат. Загрузите MP4, MOV или AVI.',
  uploadTooLarge: 'Файл больше 500 МБ.',
  networkError: 'Сервер недоступен. Проверьте подключение.',
  videosTitle: 'Загруженные видео',
  videosEmpty: 'Пока нет видео — загрузите первое.',
  colFile: 'Файл',
  colSize: 'Размер',
  colStatus: 'Статус',
  colUploaded: 'Загружено',
  loading: 'Загрузка…',
  back: '← Все видео',
  violationsTitle: 'Нарушения',
  violationsEmpty: 'Нарушений не найдено.',
  processingHint: 'Видео обрабатывается. Страница обновится сама.',
  queuedHint: 'Видео в очереди на обработку.',
  failedHint: 'Обработка не удалась',
  notFound: 'Видео не найдено.',
  showBoxes: 'Показывать рамки',
  jumpTo: 'Перейти к',
  status: {
    QUEUED: 'В очереди',
    PROCESSING: 'Обработка',
    DONE: 'Готово',
    FAILED: 'Ошибка',
  } satisfies Record<VideoJobStatus, string>,
  items: {
    NO_HARDHAT: 'Нет каски',
    NO_VEST: 'Нет жилета',
    NO_HEAD_COVER: 'Нет головного убора',
    NO_MASK: 'Нет маски',
    NO_GLOVES: 'Нет перчаток',
  } as Record<string, string>,
}

/**
 * Human-readable name of a violation type.
 *
 * @param itemType violation type, e.g. `NO_HARDHAT`
 * @returns translated name, or the type itself if unknown
 */
export function itemLabel(itemType: string): string {
  return ru.items[itemType] ?? itemType
}

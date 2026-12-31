package com.example.alistmpv.prefs

import java.util.Locale

/**
 * 无 Context 场景（domain / repository / service）的中英文案选择，跟随应用内语言设置。
 * 语言标签由 [AppLocale.wrap] 在 Activity 创建时写入；未写入时回退系统语言。
 */
object AppText {
    @Volatile
    private var tag: String = ""

    /** 核心 UI 文案的全语言译文（key 为简体中文源串），用于 L(zh, en) / AppText.t 的优先查表。 */
    private val GERMAN = mapOf(
        "关闭" to "Schließen", "取消" to "Abbrechen", "返回" to "Zurück", "重置" to "Zurücksetzen",
        "保存" to "Speichern", "删除" to "Löschen", "添加" to "Hinzufügen", "搜索" to "Suchen",
        "完成" to "Fertig", "确认" to "Bestätigen", "播放" to "Abspielen", "暂停" to "Pause",
        "上一首" to "Vorheriger", "下一首" to "Nächster", "设置" to "Einstellungen", "排序" to "Sortieren",
        "文件夹" to "Ordner", "列表" to "Liste", "网格" to "Raster", "文件" to "Dateien", "树形" to "Baum",
        "自动" to "Automatisch", "手动" to "Manuell", "未知歌手" to "Unbekannter Künstler",
        "未知专辑" to "Unbekanntes Album", "未播放" to "Nicht in Wiedergabe", "播放列表" to "Wiedergabelisten",
        "在线歌词" to "Online-Liedtexte", "在线字幕" to "Online-Untertitel", "字幕" to "Untertitel",
        "音轨" to "Tonspur", "媒体信息" to "Medieninfo", "播放速度" to "Wiedergabegeschwindigkeit",
        "音频均衡器" to "Audio-Equalizer", "字幕延迟" to "Untertitelverzögerung", "音频延迟" to "Audioverzögerung",
        "实时字幕" to "Live-Untertitel", "实时 ASR" to "Live-ASR", "下载管理" to "Downloads",
        "应用图标" to "App-Symbol", "通知样式" to "Benachrichtigungsstil",
        "配置存储位置" to "Speicherort der Konfiguration", "Lua 脚本" to "Lua-Skripte",
        "WebDAV 备份与恢复" to "WebDAV-Sicherung & Wiederherstellung", "服务器地址" to "Serveradresse",
        "用户名" to "Benutzername", "密码" to "Passwort", "名称" to "Name", "本地音乐" to "Lokale Musik",
        "本地网络" to "Lokales Netzwerk", "隐私文件夹" to "Private Ordner", "媒体库" to "Mediathek",
        "视频" to "Videos", "音乐" to "Musik", "网络" to "Netzwerk", "我的" to "Profil",
        "主字幕" to "Hauptuntertitel", "字幕设置" to "Untertitelstil", "翻译字幕" to "Untertitel übersetzen",
        "选择分集" to "Folge wählen", "书签" to "Lesezeichen", "视频剪辑" to "Video schneiden",
        "投屏" to "Übertragen", "解码器" to "Dekoder", "屏幕旋转" to "Bildschirm drehen",
        "壁纸" to "Hintergrundbild", "主题" to "Design", "译文" to "Übersetzung", "双语" to "Zweisprachig",
        "实时 ASR：关" to "Live-ASR: Aus", "实时 ASR：开" to "Live-ASR: An",
        "标题 A → Z" to "Titel A → Z", "标题 Z → A" to "Titel Z → A", "日期（最新）" to "Datum (neueste)",
        "大小（最大）" to "Größe (größte)", "视频数量最多" to "Meiste Videos", "最近添加" to "Kürzlich hinzugefügt",
        "编辑 mpv.conf" to "mpv.conf bearbeiten", "编辑 input.conf" to "input.conf bearbeiten",
        "移除" to "Entfernen", "创建" to "Erstellen", "继续" to "Fortsetzen", "删除歌单" to "Wiedergabeliste löschen",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to "Bitte zuerst ein Offline-ASR-Modell in \"KI-Untertitel & Übersetzung\" herunterladen"
    )
    private val JAPANESE = mapOf(
        "关闭" to "閉じる", "取消" to "キャンセル", "返回" to "戻る", "重置" to "リセット",
        "保存" to "保存", "删除" to "削除", "添加" to "追加", "搜索" to "検索",
        "完成" to "完了", "确认" to "確認", "播放" to "再生", "暂停" to "一時停止",
        "上一首" to "前へ", "下一首" to "次へ", "设置" to "設定", "排序" to "並べ替え",
        "文件夹" to "フォルダー", "列表" to "リスト", "网格" to "グリッド", "文件" to "ファイル", "树形" to "ツリー",
        "自动" to "自動", "手动" to "手動", "未知歌手" to "不明なアーティスト", "未知专辑" to "不明なアルバム",
        "未播放" to "再生なし", "播放列表" to "プレイリスト", "在线歌词" to "オンライン歌詞",
        "在线字幕" to "オンライン字幕", "字幕" to "字幕", "音轨" to "音声", "媒体信息" to "メディア情報",
        "播放速度" to "再生速度", "音频均衡器" to "オーディオイコライザー", "字幕延迟" to "字幕遅延",
        "音频延迟" to "音声遅延", "实时字幕" to "リアルタイム字幕", "实时 ASR" to "リアルタイムASR",
        "下载管理" to "ダウンロード管理", "应用图标" to "アプリアイコン", "通知样式" to "通知スタイル",
        "配置存储位置" to "設定の保存場所", "Lua 脚本" to "Luaスクリプト",
        "WebDAV 备份与恢复" to "WebDAVバックアップと復元", "服务器地址" to "サーバーアドレス",
        "用户名" to "ユーザー名", "密码" to "パスワード", "名称" to "名前", "本地音乐" to "ローカル音楽",
        "本地网络" to "ローカルネットワーク", "隐私文件夹" to "プライベートフォルダー", "媒体库" to "ライブラリ",
        "视频" to "動画", "音乐" to "音楽", "网络" to "ネットワーク", "我的" to "マイページ",
        "主字幕" to "メイン字幕", "字幕设置" to "字幕設定", "翻译字幕" to "字幕を翻訳",
        "选择分集" to "エピソードを選択", "书签" to "ブックマーク", "视频剪辑" to "動画クリップ",
        "投屏" to "キャスト", "解码器" to "デコーダー", "屏幕旋转" to "画面回転",
        "壁纸" to "壁紙", "主题" to "テーマ", "译文" to "翻訳", "双语" to "バイリンガル",
        "实时 ASR：关" to "リアルタイムASR：オフ", "实时 ASR：开" to "リアルタイムASR：オン",
        "标题 A → Z" to "タイトル A → Z", "标题 Z → A" to "タイトル Z → A", "日期（最新）" to "日付（新しい順）",
        "大小（最大）" to "サイズ（大きい順）", "视频数量最多" to "動画数が多い順", "最近添加" to "最近追加",
        "编辑 mpv.conf" to "mpv.confを編集", "编辑 input.conf" to "input.confを編集",
        "移除" to "削除", "创建" to "作成", "继续" to "再開", "删除歌单" to "プレイリストを削除",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to "まず「AI字幕と翻訳」でオフラインASRモデルをダウンロードしてください"
    )
    private val FRENCH = mapOf(
        "关闭" to "Fermer", "取消" to "Annuler", "返回" to "Retour", "重置" to "Réinitialiser",
        "保存" to "Enregistrer", "删除" to "Supprimer", "添加" to "Ajouter", "搜索" to "Rechercher",
        "完成" to "Terminé", "确认" to "Confirmer", "播放" to "Lire", "暂停" to "Pause",
        "上一首" to "Précédent", "下一首" to "Suivant", "设置" to "Paramètres", "排序" to "Trier",
        "文件夹" to "Dossiers", "列表" to "Liste", "网格" to "Grille", "文件" to "Fichiers", "树形" to "Arborescence",
        "自动" to "Automatique", "手动" to "Manuel", "未知歌手" to "Artiste inconnu", "未知专辑" to "Album inconnu",
        "未播放" to "Aucune lecture", "播放列表" to "Listes de lecture", "在线歌词" to "Paroles en ligne",
        "在线字幕" to "Sous-titres en ligne", "字幕" to "Sous-titres", "音轨" to "Piste audio",
        "媒体信息" to "Infos média", "播放速度" to "Vitesse de lecture", "音频均衡器" to "Égaliseur audio",
        "字幕延迟" to "Décalage des sous-titres", "音频延迟" to "Décalage audio", "实时字幕" to "Sous-titres en direct",
        "实时 ASR" to "ASR en direct", "下载管理" to "Téléchargements", "应用图标" to "Icône de l'application",
        "通知样式" to "Style de notification", "配置存储位置" to "Emplacement du stockage de configuration",
        "Lua 脚本" to "Scripts Lua", "WebDAV 备份与恢复" to "Sauvegarde et restauration WebDAV",
        "服务器地址" to "Adresse du serveur", "用户名" to "Nom d'utilisateur", "密码" to "Mot de passe",
        "名称" to "Nom", "本地音乐" to "Musique locale", "本地网络" to "Réseau local",
        "隐私文件夹" to "Dossiers privés", "媒体库" to "Bibliothèque", "视频" to "Vidéos", "音乐" to "Musique",
        "网络" to "Réseau", "我的" to "Profil", "主字幕" to "Sous-titre principal", "字幕设置" to "Style des sous-titres",
        "翻译字幕" to "Traduire les sous-titres", "选择分集" to "Choisir l'épisode", "书签" to "Signets",
        "视频剪辑" to "Découper la vidéo", "投屏" to "Caster", "解码器" to "Décodeur", "屏幕旋转" to "Pivoter l'écran",
        "壁纸" to "Fond d'écran", "主题" to "Thème", "译文" to "Traduction", "双语" to "Bilingue",
        "实时 ASR：关" to "ASR en direct : désactivé", "实时 ASR：开" to "ASR en direct : activé",
        "标题 A → Z" to "Titre A → Z", "标题 Z → A" to "Titre Z → A", "日期（最新）" to "Date (récent)",
        "大小（最大）" to "Taille (max)", "视频数量最多" to "Plus de vidéos", "最近添加" to "Ajouté récemment",
        "编辑 mpv.conf" to "Modifier mpv.conf", "编辑 input.conf" to "Modifier input.conf",
        "移除" to "Retirer", "创建" to "Créer", "继续" to "Reprendre", "删除歌单" to "Supprimer la liste",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to "Téléchargez d'abord un modèle ASR hors ligne dans \"Sous-titres IA et traduction\""
    )
    private val SPANISH = mapOf(
        "关闭" to "Cerrar", "取消" to "Cancelar", "返回" to "Volver", "重置" to "Restablecer",
        "保存" to "Guardar", "删除" to "Eliminar", "添加" to "Añadir", "搜索" to "Buscar",
        "完成" to "Listo", "确认" to "Confirmar", "播放" to "Reproducir", "暂停" to "Pausa",
        "上一首" to "Anterior", "下一首" to "Siguiente", "设置" to "Ajustes", "排序" to "Ordenar",
        "文件夹" to "Carpetas", "列表" to "Lista", "网格" to "Cuadrícula", "文件" to "Archivos", "树形" to "Árbol",
        "自动" to "Automático", "手动" to "Manual", "未知歌手" to "Artista desconocido", "未知专辑" to "Álbum desconocido",
        "未播放" to "Sin reproducción", "播放列表" to "Listas de reproducción", "在线歌词" to "Letras en línea",
        "在线字幕" to "Subtítulos en línea", "字幕" to "Subtítulos", "音轨" to "Pista de audio",
        "媒体信息" to "Información de medios", "播放速度" to "Velocidad de reproducción", "音频均衡器" to "Ecualizador de audio",
        "字幕延迟" to "Retardo de subtítulos", "音频延迟" to "Retardo de audio", "实时字幕" to "Subtítulos en vivo",
        "实时 ASR" to "ASR en vivo", "下载管理" to "Descargas", "应用图标" to "Icono de la aplicación",
        "通知样式" to "Estilo de notificación", "配置存储位置" to "Ubicación del almacenamiento de configuración",
        "Lua 脚本" to "Scripts Lua", "WebDAV 备份与恢复" to "Copia y restauración WebDAV",
        "服务器地址" to "Dirección del servidor", "用户名" to "Usuario", "密码" to "Contraseña",
        "名称" to "Nombre", "本地音乐" to "Música local", "本地网络" to "Red local",
        "隐私文件夹" to "Carpetas privadas", "媒体库" to "Biblioteca", "视频" to "Vídeos", "音乐" to "Música",
        "网络" to "Red", "我的" to "Perfil", "主字幕" to "Subtítulo principal", "字幕设置" to "Estilo de subtítulos",
        "翻译字幕" to "Traducir subtítulos", "选择分集" to "Elegir episodio", "书签" to "Marcadores",
        "视频剪辑" to "Recortar vídeo", "投屏" to "Transmitir", "解码器" to "Decodificador", "屏幕旋转" to "Girar pantalla",
        "壁纸" to "Fondo de pantalla", "主题" to "Tema", "译文" to "Traducción", "双语" to "Bilingüe",
        "实时 ASR：关" to "ASR en vivo: desactivado", "实时 ASR：开" to "ASR en vivo: activado",
        "标题 A → Z" to "Título A → Z", "标题 Z → A" to "Título Z → A", "日期（最新）" to "Fecha (reciente)",
        "大小（最大）" to "Tamaño (mayor)", "视频数量最多" to "Más vídeos", "最近添加" to "Añadido recientemente",
        "编辑 mpv.conf" to "Editar mpv.conf", "编辑 input.conf" to "Editar input.conf",
        "移除" to "Quitar", "创建" to "Crear", "继续" to "Reanudar", "删除歌单" to "Eliminar lista",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to "Descarga primero un modelo ASR sin conexión en \"Subtítulos IA y traducción\""
    )
    private val RUSSIAN = mapOf(
        "关闭" to "Закрыть", "取消" to "Отмена", "返回" to "Назад", "重置" to "Сбросить",
        "保存" to "Сохранить", "删除" to "Удалить", "添加" to "Добавить", "搜索" to "Поиск",
        "完成" to "Готово", "确认" to "Подтвердить", "播放" to "Воспроизвести", "暂停" to "Пауза",
        "上一首" to "Предыдущий", "下一首" to "Следующий", "设置" to "Настройки", "排序" to "Сортировка",
        "文件夹" to "Папки", "列表" to "Список", "网格" to "Сетка", "文件" to "Файлы", "树形" to "Дерево",
        "自动" to "Авто", "手动" to "Вручную", "未知歌手" to "Неизвестный исполнитель",
        "未知专辑" to "Неизвестный альбом", "未播放" to "Не воспроизводится", "播放列表" to "Плейлисты",
        "在线歌词" to "Онлайн-тексты песен", "在线字幕" to "Онлайн-субтитры", "字幕" to "Субтитры",
        "音轨" to "Аудиодорожка", "媒体信息" to "Сведения о медиа", "播放速度" to "Скорость воспроизведения",
        "音频均衡器" to "Эквалайзер", "字幕延迟" to "Задержка субтитров", "音频延迟" to "Задержка звука",
        "实时字幕" to "Субтитры в реальном времени", "实时 ASR" to "ASR в реальном времени",
        "下载管理" to "Загрузки", "应用图标" to "Значок приложения", "通知样式" to "Стиль уведомлений",
        "配置存储位置" to "Расположение хранилища конфигурации", "Lua 脚本" to "Скрипты Lua",
        "WebDAV 备份与恢复" to "Резервное копирование и восстановление WebDAV",
        "服务器地址" to "Адрес сервера", "用户名" to "Имя пользователя", "密码" to "Пароль",
        "名称" to "Название", "本地音乐" to "Локальная музыка", "本地网络" to "Локальная сеть",
        "隐私文件夹" to "Приватные папки", "媒体库" to "Медиатека", "视频" to "Видео", "音乐" to "Музыка",
        "网络" to "Сеть", "我的" to "Профиль", "主字幕" to "Основные субтитры", "字幕设置" to "Стиль субтитров",
        "翻译字幕" to "Перевести субтитры", "选择分集" to "Выбрать серию", "书签" to "Закладки",
        "视频剪辑" to "Обрезать видео", "投屏" to "Трансляция", "解码器" to "Декодер",
        "屏幕旋转" to "Повернуть экран", "壁纸" to "Обои", "主题" to "Тема", "译文" to "Перевод",
        "双语" to "Двуязычный", "实时 ASR：关" to "ASR в реальном времени: выкл.",
        "实时 ASR：开" to "ASR в реальном времени: вкл.", "标题 A → Z" to "Название A → Z",
        "标题 Z → A" to "Название Z → A", "日期（最新）" to "Дата (сначала новые)",
        "大小（最大）" to "Размер (сначала большие)", "视频数量最多" to "Больше всего видео",
        "最近添加" to "Недавно добавленные", "编辑 mpv.conf" to "Редактировать mpv.conf",
        "编辑 input.conf" to "Редактировать input.conf", "移除" to "Убрать", "创建" to "Создать",
        "继续" to "Продолжить", "删除歌单" to "Удалить плейлист",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Сначала скачайте офлайн-модель ASR в разделе «ИИ-субтитры и перевод»"
    )
    private val PORTUGUESE = mapOf(
        "关闭" to "Fechar", "取消" to "Cancelar", "返回" to "Voltar", "重置" to "Redefinir",
        "保存" to "Salvar", "删除" to "Excluir", "添加" to "Adicionar", "搜索" to "Pesquisar",
        "完成" to "Concluído", "确认" to "Confirmar", "播放" to "Reproduzir", "暂停" to "Pausar",
        "上一首" to "Anterior", "下一首" to "Próxima", "设置" to "Configurações", "排序" to "Ordenar",
        "文件夹" to "Pastas", "列表" to "Lista", "网格" to "Grade", "文件" to "Arquivos", "树形" to "Árvore",
        "自动" to "Automático", "手动" to "Manual", "未知歌手" to "Artista desconhecido",
        "未知专辑" to "Álbum desconhecido", "未播放" to "Nada em reprodução", "播放列表" to "Playlists",
        "在线歌词" to "Letras online", "在线字幕" to "Legendas online", "字幕" to "Legendas",
        "音轨" to "Faixa de áudio", "媒体信息" to "Informações da mídia", "播放速度" to "Velocidade de reprodução",
        "音频均衡器" to "Equalizador de áudio", "字幕延迟" to "Atraso das legendas",
        "音频延迟" to "Atraso do áudio", "实时字幕" to "Legendas em tempo real",
        "实时 ASR" to "ASR em tempo real", "下载管理" to "Downloads", "应用图标" to "Ícone do aplicativo",
        "通知样式" to "Estilo de notificação",
        "配置存储位置" to "Local do armazenamento da configuração", "Lua 脚本" to "Scripts Lua",
        "WebDAV 备份与恢复" to "Backup e restauração WebDAV", "服务器地址" to "Endereço do servidor",
        "用户名" to "Usuário", "密码" to "Senha", "名称" to "Nome", "本地音乐" to "Música local",
        "本地网络" to "Rede local", "隐私文件夹" to "Pastas privadas", "媒体库" to "Biblioteca",
        "视频" to "Vídeos", "音乐" to "Música", "网络" to "Rede", "我的" to "Perfil",
        "主字幕" to "Legenda principal", "字幕设置" to "Estilo das legendas", "翻译字幕" to "Traduzir legendas",
        "选择分集" to "Escolher episódio", "书签" to "Marcadores", "视频剪辑" to "Cortar vídeo",
        "投屏" to "Transmitir", "解码器" to "Decodificador", "屏幕旋转" to "Girar tela",
        "壁纸" to "Papel de parede", "主题" to "Tema", "译文" to "Tradução", "双语" to "Bilíngue",
        "实时 ASR：关" to "ASR em tempo real: desativado", "实时 ASR：开" to "ASR em tempo real: ativado",
        "标题 A → Z" to "Título A → Z", "标题 Z → A" to "Título Z → A",
        "日期（最新）" to "Data (mais recente)", "大小（最大）" to "Tamanho (maior)",
        "视频数量最多" to "Mais vídeos", "最近添加" to "Adicionado recentemente",
        "编辑 mpv.conf" to "Editar mpv.conf", "编辑 input.conf" to "Editar input.conf",
        "移除" to "Remover", "创建" to "Criar", "继续" to "Retomar", "删除歌单" to "Excluir playlist",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Baixe primeiro um modelo ASR offline em \"Legendas e tradução com IA\""
    )
    private val ITALIAN = mapOf(
        "关闭" to "Chiudi", "取消" to "Annulla", "返回" to "Indietro", "重置" to "Reimposta",
        "保存" to "Salva", "删除" to "Elimina", "添加" to "Aggiungi", "搜索" to "Cerca",
        "完成" to "Fine", "确认" to "Conferma", "播放" to "Riproduci", "暂停" to "Pausa",
        "上一首" to "Precedente", "下一首" to "Successivo", "设置" to "Impostazioni", "排序" to "Ordina",
        "文件夹" to "Cartelle", "列表" to "Elenco", "网格" to "Griglia", "文件" to "File", "树形" to "Albero",
        "自动" to "Automatico", "手动" to "Manuale", "未知歌手" to "Artista sconosciuto",
        "未知专辑" to "Album sconosciuto", "未播放" to "Non in riproduzione", "播放列表" to "Playlist",
        "在线歌词" to "Testi online", "在线字幕" to "Sottotitoli online", "字幕" to "Sottotitoli",
        "音轨" to "Traccia audio", "媒体信息" to "Informazioni media", "播放速度" to "Velocità di riproduzione",
        "音频均衡器" to "Equalizzatore audio", "字幕延迟" to "Ritardo sottotitoli", "音频延迟" to "Ritardo audio",
        "实时字幕" to "Sottotitoli in tempo reale", "实时 ASR" to "ASR in tempo reale",
        "下载管理" to "Download", "应用图标" to "Icona dell'app", "通知样式" to "Stile delle notifiche",
        "配置存储位置" to "Posizione di archiviazione della configurazione", "Lua 脚本" to "Script Lua",
        "WebDAV 备份与恢复" to "Backup e ripristino WebDAV", "服务器地址" to "Indirizzo del server",
        "用户名" to "Nome utente", "密码" to "Password", "名称" to "Nome", "本地音乐" to "Musica locale",
        "本地网络" to "Rete locale", "隐私文件夹" to "Cartelle private", "媒体库" to "Libreria",
        "视频" to "Video", "音乐" to "Musica", "网络" to "Rete", "我的" to "Profilo",
        "主字幕" to "Sottotitolo principale", "字幕设置" to "Stile dei sottotitoli",
        "翻译字幕" to "Traduci sottotitoli", "选择分集" to "Scegli episodio", "书签" to "Segnalibri",
        "视频剪辑" to "Taglia video", "投屏" to "Trasmetti", "解码器" to "Decodificatore",
        "屏幕旋转" to "Ruota schermo", "壁纸" to "Sfondo", "主题" to "Tema", "译文" to "Traduzione",
        "双语" to "Bilingue", "实时 ASR：关" to "ASR in tempo reale: disattivato",
        "实时 ASR：开" to "ASR in tempo reale: attivato", "标题 A → Z" to "Titolo A → Z",
        "标题 Z → A" to "Titolo Z → A", "日期（最新）" to "Data (più recente)",
        "大小（最大）" to "Dimensione (massima)", "视频数量最多" to "Più video",
        "最近添加" to "Aggiunto di recente", "编辑 mpv.conf" to "Modifica mpv.conf",
        "编辑 input.conf" to "Modifica input.conf", "移除" to "Rimuovi", "创建" to "Crea",
        "继续" to "Riprendi", "删除歌单" to "Elimina playlist",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Scarica prima un modello ASR offline in \"Sottotitoli e traduzione IA\""
    )
    private val KOREAN = mapOf(
        "关闭" to "닫기", "取消" to "취소", "返回" to "뒤로", "重置" to "재설정",
        "保存" to "저장", "删除" to "삭제", "添加" to "추가", "搜索" to "검색",
        "完成" to "완료", "确认" to "확인", "播放" to "재생", "暂停" to "일시정지",
        "上一首" to "이전", "下一首" to "다음", "设置" to "설정", "排序" to "정렬",
        "文件夹" to "폴더", "列表" to "목록", "网格" to "그리드", "文件" to "파일", "树形" to "트리",
        "自动" to "자동", "手动" to "수동", "未知歌手" to "알 수 없는 아티스트",
        "未知专辑" to "알 수 없는 앨범", "未播放" to "재생 중 아님", "播放列表" to "재생목록",
        "在线歌词" to "온라인 가사", "在线字幕" to "온라인 자막", "字幕" to "자막",
        "音轨" to "오디오 트랙", "媒体信息" to "미디어 정보", "播放速度" to "재생 속도",
        "音频均衡器" to "오디오 이퀄라이저", "字幕延迟" to "자막 지연", "音频延迟" to "오디오 지연",
        "实时字幕" to "실시간 자막", "实时 ASR" to "실시간 ASR", "下载管理" to "다운로드 관리",
        "应用图标" to "앱 아이콘", "通知样式" to "알림 스타일", "配置存储位置" to "구성 저장 위치",
        "Lua 脚本" to "Lua 스크립트", "WebDAV 备份与恢复" to "WebDAV 백업 및 복원",
        "服务器地址" to "서버 주소", "用户名" to "사용자 이름", "密码" to "비밀번호", "名称" to "이름",
        "本地音乐" to "로컬 음악", "本地网络" to "로컬 네트워크", "隐私文件夹" to "비공개 폴더",
        "媒体库" to "라이브러리", "视频" to "동영상", "音乐" to "음악", "网络" to "네트워크",
        "我的" to "내 정보", "主字幕" to "기본 자막", "字幕设置" to "자막 스타일",
        "翻译字幕" to "자막 번역", "选择分集" to "에피소드 선택", "书签" to "북마크",
        "视频剪辑" to "동영상 자르기", "投屏" to "화면 전송", "解码器" to "디코더",
        "屏幕旋转" to "화면 회전", "壁纸" to "배경화면", "主题" to "테마", "译文" to "번역",
        "双语" to "이중 언어", "实时 ASR：关" to "실시간 ASR: 끔", "实时 ASR：开" to "실시간 ASR: 켬",
        "标题 A → Z" to "제목 A → Z", "标题 Z → A" to "제목 Z → A",
        "日期（最新）" to "날짜(최신순)", "大小（最大）" to "크기(큰 순)",
        "视频数量最多" to "동영상 많은 순", "最近添加" to "최근 추가",
        "编辑 mpv.conf" to "mpv.conf 편집", "编辑 input.conf" to "input.conf 편집",
        "移除" to "제거", "创建" to "만들기", "继续" to "계속", "删除歌单" to "재생목록 삭제",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "먼저 \"AI 자막 및 번역\"에서 오프라인 ASR 모델을 다운로드하세요"
    )
    private val ARABIC = mapOf(
        "关闭" to "إغلاق", "取消" to "إلغاء", "返回" to "رجوع", "重置" to "إعادة تعيين",
        "保存" to "حفظ", "删除" to "حذف", "添加" to "إضافة", "搜索" to "بحث",
        "完成" to "تم", "确认" to "تأكيد", "播放" to "تشغيل", "暂停" to "إيقاف مؤقت",
        "上一首" to "السابق", "下一首" to "التالي", "设置" to "الإعدادات", "排序" to "فرز",
        "文件夹" to "المجلدات", "列表" to "قائمة", "网格" to "شبكة", "文件" to "الملفات", "树形" to "شجرة",
        "自动" to "تلقائي", "手动" to "يدوي", "未知歌手" to "فنان غير معروف", "未知专辑" to "ألبوم غير معروف",
        "未播放" to "لا يتم التشغيل", "播放列表" to "قوائم التشغيل",
        "在线歌词" to "كلمات الأغاني عبر الإنترنت", "在线字幕" to "ترجمات عبر الإنترنت",
        "字幕" to "الترجمات", "音轨" to "مسار الصوت", "媒体信息" to "معلومات الوسائط",
        "播放速度" to "سرعة التشغيل", "音频均衡器" to "معادل الصوت", "字幕延迟" to "تأخير الترجمة",
        "音频延迟" to "تأخير الصوت", "实时字幕" to "ترجمات فورية", "实时 ASR" to "ASR فوري",
        "下载管理" to "التنزيلات", "应用图标" to "أيقونة التطبيق", "通知样式" to "نمط الإشعارات",
        "配置存储位置" to "موقع تخزين الإعدادات", "Lua 脚本" to "نصوص Lua",
        "WebDAV 备份与恢复" to "نسخ WebDAV احتياطيًا واستعادته", "服务器地址" to "عنوان الخادم",
        "用户名" to "اسم المستخدم", "密码" to "كلمة المرور", "名称" to "الاسم",
        "本地音乐" to "الموسيقى المحلية", "本地网络" to "الشبكة المحلية", "隐私文件夹" to "المجلدات الخاصة",
        "媒体库" to "المكتبة", "视频" to "مقاطع الفيديو", "音乐" to "الموسيقى", "网络" to "الشبكة",
        "我的" to "الملف الشخصي", "主字幕" to "الترجمة الرئيسية", "字幕设置" to "نمط الترجمات",
        "翻译字幕" to "ترجمة الترجمات", "选择分集" to "اختيار حلقة", "书签" to "الإشارات المرجعية",
        "视频剪辑" to "قص الفيديو", "投屏" to "بث الشاشة", "解码器" to "وحدة فك الترميز",
        "屏幕旋转" to "تدوير الشاشة", "壁纸" to "الخلفية", "主题" to "السمة", "译文" to "الترجمة",
        "双语" to "ثنائي اللغة", "实时 ASR：关" to "ASR فوري: متوقف",
        "实时 ASR：开" to "ASR فوري: قيد التشغيل", "标题 A → Z" to "العنوان A → Z",
        "标题 Z → A" to "العنوان Z → A", "日期（最新）" to "التاريخ (الأحدث)",
        "大小（最大）" to "الحجم (الأكبر)", "视频数量最多" to "الأكثر مقاطع", "最近添加" to "أضيف مؤخرًا",
        "编辑 mpv.conf" to "تعديل mpv.conf", "编辑 input.conf" to "تعديل input.conf",
        "移除" to "إزالة", "创建" to "إنشاء", "继续" to "متابعة", "删除歌单" to "حذف قائمة التشغيل",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "قم بتنزيل نموذج ASR دون اتصال أولًا من \"ترجمات وترجمة الذكاء الاصطناعي\""
    )
    private val BENGALI = mapOf(
        "关闭" to "বন্ধ করুন", "取消" to "বাতিল", "返回" to "পেছনে", "重置" to "রিসেট",
        "保存" to "সংরক্ষণ", "删除" to "মুছুন", "添加" to "যোগ করুন", "搜索" to "খুঁজুন",
        "完成" to "সম্পন্ন", "确认" to "নিশ্চিত করুন", "播放" to "চালান", "暂停" to "বিরতি",
        "上一首" to "আগের", "下一首" to "পরের", "设置" to "সেটিংস", "排序" to "সাজান",
        "文件夹" to "ফোল্ডার", "列表" to "তালিকা", "网格" to "গ্রিড", "文件" to "ফাইল", "树形" to "ট্রি",
        "自动" to "স্বয়ংক্রিয়", "手动" to "ম্যানুয়াল", "未知歌手" to "অজানা শিল্পী",
        "未知专辑" to "অজানা অ্যালবাম", "未播放" to "চলছে না", "播放列表" to "প্লেলিস্ট",
        "在线歌词" to "অনলাইন গান", "在线字幕" to "অনলাইন সাবটাইটেল", "字幕" to "সাবটাইটেল",
        "音轨" to "অডিও ট্র্যাক", "媒体信息" to "মিডিয়া তথ্য", "播放速度" to "প্লেব্যাক গতি",
        "音频均衡器" to "অডিও ইকুয়ালাইজার", "字幕延迟" to "সাবটাইটেল বিলম্ব",
        "音频延迟" to "অডিও বিলম্ব", "实时字幕" to "লাইভ সাবটাইটেল", "实时 ASR" to "লাইভ ASR",
        "下载管理" to "ডাউনলোড", "应用图标" to "অ্যাপ আইকন", "通知样式" to "বিজ্ঞপ্তির ধরন",
        "配置存储位置" to "কনফিগারেশন সংরক্ষণের স্থান", "Lua 脚本" to "Lua স্ক্রিপ্ট",
        "WebDAV 备份与恢复" to "WebDAV ব্যাকআপ ও পুনরুদ্ধার", "服务器地址" to "সার্ভার ঠিকানা",
        "用户名" to "ব্যবহারকারীর নাম", "密码" to "পাসওয়ার্ড", "名称" to "নাম",
        "本地音乐" to "স্থানীয় সঙ্গীত", "本地网络" to "স্থানীয় নেটওয়ার্ক",
        "隐私文件夹" to "ব্যক্তিগত ফোল্ডার", "媒体库" to "লাইব্রেরি", "视频" to "ভিডিও",
        "音乐" to "সঙ্গীত", "网络" to "নেটওয়ার্ক", "我的" to "প্রোফাইল", "主字幕" to "মূল সাবটাইটেল",
        "字幕设置" to "সাবটাইটেল শৈলী", "翻译字幕" to "সাবটাইটেল অনুবাদ", "选择分集" to "পর্ব বাছাই",
        "书签" to "বুকমার্ক", "视频剪辑" to "ভিডিও কাটুন", "投屏" to "কাস্ট করুন", "解码器" to "ডিকোডার",
        "屏幕旋转" to "স্ক্রিন ঘোরান", "壁纸" to "ওয়ালপেপার", "主题" to "থিম", "译文" to "অনুবাদ",
        "双语" to "দ্বিভাষিক", "实时 ASR：关" to "লাইভ ASR: বন্ধ", "实时 ASR：开" to "লাইভ ASR: চালু",
        "标题 A → Z" to "শিরোনাম A → Z", "标题 Z → A" to "শিরোনাম Z → A",
        "日期（最新）" to "তারিখ (নতুন)", "大小（最大）" to "আকার (বড়)",
        "视频数量最多" to "সর্বাধিক ভিডিও", "最近添加" to "সম্প্রতি যোগ করা হয়েছে",
        "编辑 mpv.conf" to "mpv.conf সম্পাদনা করুন", "编辑 input.conf" to "input.conf সম্পাদনা করুন",
        "移除" to "সরান", "创建" to "তৈরি করুন", "继续" to "চালিয়ে যান", "删除歌单" to "প্লেলিস্ট মুছুন",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "প্রথমে \"AI সাবটাইটেল ও অনুবাদ\"-এ একটি অফলাইন ASR মডেল ডাউনলোড করুন"
    )
    private val DANISH = mapOf(
        "关闭" to "Luk", "取消" to "Annuller", "返回" to "Tilbage", "重置" to "Nulstil",
        "保存" to "Gem", "删除" to "Slet", "添加" to "Tilføj", "搜索" to "Søg",
        "完成" to "Færdig", "确认" to "Bekræft", "播放" to "Afspil", "暂停" to "Pause",
        "上一首" to "Forrige", "下一首" to "Næste", "设置" to "Indstillinger", "排序" to "Sortér",
        "文件夹" to "Mapper", "列表" to "Liste", "网格" to "Gitter", "文件" to "Filer", "树形" to "Træ",
        "自动" to "Automatisk", "手动" to "Manuel", "未知歌手" to "Ukendt kunstner",
        "未知专辑" to "Ukendt album", "未播放" to "Afspiller ikke", "播放列表" to "Playlister",
        "在线歌词" to "Sangtekster online", "在线字幕" to "Undertekster online", "字幕" to "Undertekster",
        "音轨" to "Lydspor", "媒体信息" to "Medieoplysninger", "播放速度" to "Afspilningshastighed",
        "音频均衡器" to "Lyd-Equalizer", "字幕延迟" to "Undertekstforsinkelse",
        "音频延迟" to "Lydforsinkelse", "实时字幕" to "Undertekster i realtid",
        "实时 ASR" to "ASR i realtid", "下载管理" to "Downloads", "应用图标" to "Appikon",
        "通知样式" to "Notifikationsstil", "配置存储位置" to "Placering for konfigurationslager",
        "Lua 脚本" to "Lua-scripts", "WebDAV 备份与恢复" to "WebDAV-sikkerhedskopiering og gendannelse",
        "服务器地址" to "Serveradresse", "用户名" to "Brugernavn", "密码" to "Adgangskode",
        "名称" to "Navn", "本地音乐" to "Lokal musik", "本地网络" to "Lokalt netværk",
        "隐私文件夹" to "Private mapper", "媒体库" to "Mediebibliotek", "视频" to "Videoer",
        "音乐" to "Musik", "网络" to "Netværk", "我的" to "Profil", "主字幕" to "Primær undertekst",
        "字幕设置" to "Undertekststil", "翻译字幕" to "Oversæt undertekster", "选择分集" to "Vælg afsnit",
        "书签" to "Bogmærker", "视频剪辑" to "Klip video", "投屏" to "Cast", "解码器" to "Dekoder",
        "屏幕旋转" to "Rotér skærm", "壁纸" to "Baggrund", "主题" to "Tema", "译文" to "Oversættelse",
        "双语" to "Tosproget", "实时 ASR：关" to "ASR i realtid: Fra",
        "实时 ASR：开" to "ASR i realtid: Til", "标题 A → Z" to "Titel A → Z",
        "标题 Z → A" to "Titel Z → A", "日期（最新）" to "Dato (nyeste)",
        "大小（最大）" to "Størrelse (største)", "视频数量最多" to "Flest videoer",
        "最近添加" to "For nylig tilføjet", "编辑 mpv.conf" to "Rediger mpv.conf",
        "编辑 input.conf" to "Rediger input.conf", "移除" to "Fjern", "创建" to "Opret",
        "继续" to "Fortsæt", "删除歌单" to "Slet playliste",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Download først en offline ASR-model i \"AI-undertekster og oversættelse\""
    )
    private val HINDI = mapOf(
        "关闭" to "बंद करें", "取消" to "रद्द करें", "返回" to "वापस", "重置" to "रीसेट करें",
        "保存" to "सहेजें", "删除" to "हटाएँ", "添加" to "जोड़ें", "搜索" to "खोजें",
        "完成" to "पूर्ण", "确认" to "पुष्टि करें", "播放" to "चलाएँ", "暂停" to "रोकें",
        "上一首" to "पिछला", "下一首" to "अगला", "设置" to "सेटिंग्स", "排序" to "क्रमबद्ध करें",
        "文件夹" to "फ़ोल्डर", "列表" to "सूची", "网格" to "ग्रिड", "文件" to "फ़ाइलें", "树形" to "ट्री",
        "自动" to "स्वचालित", "手动" to "मैन्युअल", "未知歌手" to "अज्ञात कलाकार",
        "未知专辑" to "अज्ञात एल्बम", "未播放" to "चल नहीं रहा", "播放列表" to "प्लेलिस्ट",
        "在线歌词" to "ऑनलाइन गीत", "在线字幕" to "ऑनलाइन उपशीर्षक", "字幕" to "उपशीर्षक",
        "音轨" to "ऑडियो ट्रैक", "媒体信息" to "मीडिया जानकारी", "播放速度" to "प्लेबैक गति",
        "音频均衡器" to "ऑडियो इक्वलाइज़र", "字幕延迟" to "उपशीर्षक विलंब", "音频延迟" to "ऑडियो विलंब",
        "实时字幕" to "लाइव उपशीर्षक", "实时 ASR" to "लाइव ASR", "下载管理" to "डाउनलोड",
        "应用图标" to "ऐप आइकन", "通知样式" to "सूचना शैली",
        "配置存储位置" to "कॉन्फ़िगरेशन संग्रहण स्थान", "Lua 脚本" to "Lua स्क्रिप्ट",
        "WebDAV 备份与恢复" to "WebDAV बैकअप और पुनर्स्थापन", "服务器地址" to "सर्वर पता",
        "用户名" to "उपयोगकर्ता नाम", "密码" to "पासवर्ड", "名称" to "नाम", "本地音乐" to "स्थानीय संगीत",
        "本地网络" to "स्थानीय नेटवर्क", "隐私文件夹" to "निजी फ़ोल्डर", "媒体库" to "लाइब्रेरी",
        "视频" to "वीडियो", "音乐" to "संगीत", "网络" to "नेटवर्क", "我的" to "प्रोफ़ाइल",
        "主字幕" to "मुख्य उपशीर्षक", "字幕设置" to "उपशीर्षक शैली",
        "翻译字幕" to "उपशीर्षक अनुवाद करें", "选择分集" to "एपिसोड चुनें", "书签" to "बुकमार्क",
        "视频剪辑" to "वीडियो काटें", "投屏" to "कास्ट करें", "解码器" to "डिकोडर",
        "屏幕旋转" to "स्क्रीन घुमाएँ", "壁纸" to "वॉलपेपर", "主题" to "थीम", "译文" to "अनुवाद",
        "双语" to "द्विभाषी", "实时 ASR：关" to "लाइव ASR: बंद", "实时 ASR：开" to "लाइव ASR: चालू",
        "标题 A → Z" to "शीर्षक A → Z", "标题 Z → A" to "शीर्षक Z → A",
        "日期（最新）" to "दिनांक (नवीनतम)", "大小（最大）" to "आकार (सबसे बड़ा)",
        "视频数量最多" to "सर्वाधिक वीडियो", "最近添加" to "हाल ही में जोड़ा गया",
        "编辑 mpv.conf" to "mpv.conf संपादित करें", "编辑 input.conf" to "input.conf संपादित करें",
        "移除" to "निकालें", "创建" to "बनाएँ", "继续" to "जारी रखें", "删除歌单" to "प्लेलिस्ट हटाएँ",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "पहले \"AI उपशीर्षक और अनुवाद\" में एक ऑफ़लाइन ASR मॉडल डाउनलोड करें"
    )
    private val HUNGARIAN = mapOf(
        "关闭" to "Bezárás", "取消" to "Mégse", "返回" to "Vissza", "重置" to "Visszaállítás",
        "保存" to "Mentés", "删除" to "Törlés", "添加" to "Hozzáadás", "搜索" to "Keresés",
        "完成" to "Kész", "确认" to "Megerősítés", "播放" to "Lejátszás", "暂停" to "Szünet",
        "上一首" to "Előző", "下一首" to "Következő", "设置" to "Beállítások", "排序" to "Rendezés",
        "文件夹" to "Mappák", "列表" to "Lista", "网格" to "Rács", "文件" to "Fájlok", "树形" to "Fa",
        "自动" to "Automatikus", "手动" to "Kézi", "未知歌手" to "Ismeretlen előadó",
        "未知专辑" to "Ismeretlen album", "未播放" to "Nem játszik", "播放列表" to "Lejátszási listák",
        "在线歌词" to "Online dalszövegek", "在线字幕" to "Online feliratok", "字幕" to "Feliratok",
        "音轨" to "Hangsáv", "媒体信息" to "Médiaadatok", "播放速度" to "Lejátszási sebesség",
        "音频均衡器" to "Hangszóró-kiegyenlítő", "字幕延迟" to "Felirat késleltetése",
        "音频延迟" to "Hang késleltetése", "实时字幕" to "Élő feliratok", "实时 ASR" to "Élő ASR",
        "下载管理" to "Letöltések", "应用图标" to "Alkalmazásikon", "通知样式" to "Értesítési stílus",
        "配置存储位置" to "Konfigurációtároló helye", "Lua 脚本" to "Lua-szkriptek",
        "WebDAV 备份与恢复" to "WebDAV biztonsági mentés és visszaállítás", "服务器地址" to "Szerver címe",
        "用户名" to "Felhasználónév", "密码" to "Jelszó", "名称" to "Név", "本地音乐" to "Helyi zene",
        "本地网络" to "Helyi hálózat", "隐私文件夹" to "Privát mappák", "媒体库" to "Médiatár",
        "视频" to "Videók", "音乐" to "Zene", "网络" to "Hálózat", "我的" to "Profil",
        "主字幕" to "Fő felirat", "字幕设置" to "Feliratstílus", "翻译字幕" to "Feliratok fordítása",
        "选择分集" to "Epizód kiválasztása", "书签" to "Könyvjelzők", "视频剪辑" to "Videó vágása",
        "投屏" to "Kivetítés", "解码器" to "Dekóder", "屏幕旋转" to "Képernyő elforgatása",
        "壁纸" to "Háttérkép", "主题" to "Téma", "译文" to "Fordítás", "双语" to "Kétnyelvű",
        "实时 ASR：关" to "Élő ASR: Ki", "实时 ASR：开" to "Élő ASR: Be",
        "标题 A → Z" to "Cím A → Z", "标题 Z → A" to "Cím Z → A",
        "日期（最新）" to "Dátum (legújabb)", "大小（最大）" to "Méret (legnagyobb)",
        "视频数量最多" to "Legtöbb videó", "最近添加" to "Nemrég hozzáadva",
        "编辑 mpv.conf" to "mpv.conf szerkesztése", "编辑 input.conf" to "input.conf szerkesztése",
        "移除" to "Eltávolítás", "创建" to "Létrehozás", "继续" to "Folytatás",
        "删除歌单" to "Lejátszási lista törlése",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Először töltsön le egy offline ASR-modellt az „AI-feliratok és fordítás” menüben"
    )
    private val INDONESIAN = mapOf(
        "关闭" to "Tutup", "取消" to "Batal", "返回" to "Kembali", "重置" to "Atur ulang",
        "保存" to "Simpan", "删除" to "Hapus", "添加" to "Tambah", "搜索" to "Cari",
        "完成" to "Selesai", "确认" to "Konfirmasi", "播放" to "Putar", "暂停" to "Jeda",
        "上一首" to "Sebelumnya", "下一首" to "Berikutnya", "设置" to "Pengaturan", "排序" to "Urutkan",
        "文件夹" to "Folder", "列表" to "Daftar", "网格" to "Kisi", "文件" to "File", "树形" to "Pohon",
        "自动" to "Otomatis", "手动" to "Manual", "未知歌手" to "Artis tidak dikenal",
        "未知专辑" to "Album tidak dikenal", "未播放" to "Tidak memutar", "播放列表" to "Daftar putar",
        "在线歌词" to "Lirik online", "在线字幕" to "Subtitle online", "字幕" to "Subtitle",
        "音轨" to "Trek audio", "媒体信息" to "Info media", "播放速度" to "Kecepatan pemutaran",
        "音频均衡器" to "Ekualiser audio", "字幕延迟" to "Penundaan subtitle",
        "音频延迟" to "Penundaan audio", "实时字幕" to "Subtitle langsung", "实时 ASR" to "ASR langsung",
        "下载管理" to "Manajemen unduhan", "应用图标" to "Ikon aplikasi", "通知样式" to "Gaya notifikasi",
        "配置存储位置" to "Lokasi penyimpanan konfigurasi", "Lua 脚本" to "Skrip Lua",
        "WebDAV 备份与恢复" to "Cadangan dan pemulihan WebDAV", "服务器地址" to "Alamat server",
        "用户名" to "Nama pengguna", "密码" to "Kata sandi", "名称" to "Nama", "本地音乐" to "Musik lokal",
        "本地网络" to "Jaringan lokal", "隐私文件夹" to "Folder pribadi", "媒体库" to "Pustaka",
        "视频" to "Video", "音乐" to "Musik", "网络" to "Jaringan", "我的" to "Profil",
        "主字幕" to "Subtitle utama", "字幕设置" to "Gaya subtitle", "翻译字幕" to "Terjemahkan subtitle",
        "选择分集" to "Pilih episode", "书签" to "Markah", "视频剪辑" to "Potong video",
        "投屏" to "Transmisikan", "解码器" to "Dekoder", "屏幕旋转" to "Putar layar",
        "壁纸" to "Wallpaper", "主题" to "Tema", "译文" to "Terjemahan", "双语" to "Dwibahasa",
        "实时 ASR：关" to "ASR langsung: Nonaktif", "实时 ASR：开" to "ASR langsung: Aktif",
        "标题 A → Z" to "Judul A → Z", "标题 Z → A" to "Judul Z → A",
        "日期（最新）" to "Tanggal (terbaru)", "大小（最大）" to "Ukuran (terbesar)",
        "视频数量最多" to "Video terbanyak", "最近添加" to "Baru ditambahkan",
        "编辑 mpv.conf" to "Edit mpv.conf", "编辑 input.conf" to "Edit input.conf",
        "移除" to "Hapus", "创建" to "Buat", "继续" to "Lanjutkan", "删除歌单" to "Hapus daftar putar",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Unduh model ASR offline terlebih dahulu di \"Subtitle dan terjemahan AI\""
    )
    private val DUTCH = mapOf(
        "关闭" to "Sluiten", "取消" to "Annuleren", "返回" to "Terug", "重置" to "Opnieuw instellen",
        "保存" to "Opslaan", "删除" to "Verwijderen", "添加" to "Toevoegen", "搜索" to "Zoeken",
        "完成" to "Klaar", "确认" to "Bevestigen", "播放" to "Afspelen", "暂停" to "Pauze",
        "上一首" to "Vorige", "下一首" to "Volgende", "设置" to "Instellingen", "排序" to "Sorteren",
        "文件夹" to "Mappen", "列表" to "Lijst", "网格" to "Raster", "文件" to "Bestanden", "树形" to "Boom",
        "自动" to "Automatisch", "手动" to "Handmatig", "未知歌手" to "Onbekende artiest",
        "未知专辑" to "Onbekend album", "未播放" to "Niet aan het afspelen", "播放列表" to "Afspeellijsten",
        "在线歌词" to "Songteksten online", "在线字幕" to "Ondertitels online", "字幕" to "Ondertitels",
        "音轨" to "Audiotrack", "媒体信息" to "Mediainfo", "播放速度" to "Afspeelsnelheid",
        "音频均衡器" to "Audio-equalizer", "字幕延迟" to "Ondertitelvertraging",
        "音频延迟" to "Audiovertraging", "实时字幕" to "Live ondertitels", "实时 ASR" to "Live ASR",
        "下载管理" to "Downloads", "应用图标" to "App-pictogram", "通知样式" to "Meldingsstijl",
        "配置存储位置" to "Locatie configuratieopslag", "Lua 脚本" to "Lua-scripts",
        "WebDAV 备份与恢复" to "WebDAV-back-up en herstel", "服务器地址" to "Serveradres",
        "用户名" to "Gebruikersnaam", "密码" to "Wachtwoord", "名称" to "Naam",
        "本地音乐" to "Lokale muziek", "本地网络" to "Lokaal netwerk", "隐私文件夹" to "Privémappen",
        "媒体库" to "Mediatheek", "视频" to "Video's", "音乐" to "Muziek", "网络" to "Netwerk",
        "我的" to "Profiel", "主字幕" to "Hoofdondertitel", "字幕设置" to "Ondertitelstijl",
        "翻译字幕" to "Ondertitels vertalen", "选择分集" to "Aflevering kiezen", "书签" to "Bladwijzers",
        "视频剪辑" to "Video bijsnijden", "投屏" to "Casten", "解码器" to "Decoder",
        "屏幕旋转" to "Scherm draaien", "壁纸" to "Achtergrond", "主题" to "Thema",
        "译文" to "Vertaling", "双语" to "Tweetalig", "实时 ASR：关" to "Live ASR: Uit",
        "实时 ASR：开" to "Live ASR: Aan", "标题 A → Z" to "Titel A → Z",
        "标题 Z → A" to "Titel Z → A", "日期（最新）" to "Datum (nieuwste)",
        "大小（最大）" to "Grootte (grootste)", "视频数量最多" to "Meeste video's",
        "最近添加" to "Onlangs toegevoegd", "编辑 mpv.conf" to "mpv.conf bewerken",
        "编辑 input.conf" to "input.conf bewerken", "移除" to "Verwijderen", "创建" to "Maken",
        "继续" to "Hervatten", "删除歌单" to "Afspeellijst verwijderen",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Download eerst een offline ASR-model in \"AI-ondertitels en vertaling\""
    )
    private val POLISH = mapOf(
        "关闭" to "Zamknij", "取消" to "Anuluj", "返回" to "Wstecz", "重置" to "Resetuj",
        "保存" to "Zapisz", "删除" to "Usuń", "添加" to "Dodaj", "搜索" to "Szukaj",
        "完成" to "Gotowe", "确认" to "Potwierdź", "播放" to "Odtwórz", "暂停" to "Pauza",
        "上一首" to "Poprzedni", "下一首" to "Następny", "设置" to "Ustawienia", "排序" to "Sortuj",
        "文件夹" to "Foldery", "列表" to "Lista", "网格" to "Siatka", "文件" to "Pliki", "树形" to "Drzewo",
        "自动" to "Automatycznie", "手动" to "Ręcznie", "未知歌手" to "Nieznany wykonawca",
        "未知专辑" to "Nieznany album", "未播放" to "Nic nie jest odtwarzane", "播放列表" to "Playlisty",
        "在线歌词" to "Teksty online", "在线字幕" to "Napisy online", "字幕" to "Napisy",
        "音轨" to "Ścieżka audio", "媒体信息" to "Informacje o mediach", "播放速度" to "Szybkość odtwarzania",
        "音频均衡器" to "Korektor dźwięku", "字幕延迟" to "Opóźnienie napisów",
        "音频延迟" to "Opóźnienie dźwięku", "实时字幕" to "Napisy na żywo", "实时 ASR" to "ASR na żywo",
        "下载管理" to "Pobieranie", "应用图标" to "Ikona aplikacji", "通知样式" to "Styl powiadomień",
        "配置存储位置" to "Lokalizacja konfiguracji", "Lua 脚本" to "Skrypty Lua",
        "WebDAV 备份与恢复" to "Kopia zapasowa i przywracanie WebDAV", "服务器地址" to "Adres serwera",
        "用户名" to "Nazwa użytkownika", "密码" to "Hasło", "名称" to "Nazwa", "本地音乐" to "Muzyka lokalna",
        "本地网络" to "Sieć lokalna", "隐私文件夹" to "Prywatne foldery", "媒体库" to "Biblioteka",
        "视频" to "Wideo", "音乐" to "Muzyka", "网络" to "Sieć", "我的" to "Profil",
        "主字幕" to "Napisy główne", "字幕设置" to "Styl napisów", "翻译字幕" to "Tłumacz napisy",
        "选择分集" to "Wybierz odcinek", "书签" to "Zakładki", "视频剪辑" to "Przytnij wideo",
        "投屏" to "Przesyłaj", "解码器" to "Dekoder", "屏幕旋转" to "Obróć ekran",
        "壁纸" to "Tapeta", "主题" to "Motyw", "译文" to "Tłumaczenie", "双语" to "Dwujęzyczny",
        "实时 ASR：关" to "ASR na żywo: wył.", "实时 ASR：开" to "ASR na żywo: wł.",
        "标题 A → Z" to "Tytuł A → Z", "标题 Z → A" to "Tytuł Z → A",
        "日期（最新）" to "Data (najnowsze)", "大小（最大）" to "Rozmiar (największy)",
        "视频数量最多" to "Najwięcej wideo", "最近添加" to "Ostatnio dodane",
        "编辑 mpv.conf" to "Edytuj mpv.conf", "编辑 input.conf" to "Edytuj input.conf",
        "移除" to "Usuń", "创建" to "Utwórz", "继续" to "Wznów", "删除歌单" to "Usuń playlistę",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Najpierw pobierz model ASR offline w \"Napisy i tłumaczenie AI\""
    )
    private val ROMANIAN = mapOf(
        "关闭" to "Închide", "取消" to "Anulează", "返回" to "Înapoi", "重置" to "Resetează",
        "保存" to "Salvează", "删除" to "Șterge", "添加" to "Adaugă", "搜索" to "Caută",
        "完成" to "Gata", "确认" to "Confirmă", "播放" to "Redă", "暂停" to "Pauză",
        "上一首" to "Anterior", "下一首" to "Următor", "设置" to "Setări", "排序" to "Sortează",
        "文件夹" to "Dosare", "列表" to "Listă", "网格" to "Grilă", "文件" to "Fișiere", "树形" to "Arbore",
        "自动" to "Automat", "手动" to "Manual", "未知歌手" to "Artist necunoscut",
        "未知专辑" to "Album necunoscut", "未播放" to "Nu se redă nimic", "播放列表" to "Playlisturi",
        "在线歌词" to "Versuri online", "在线字幕" to "Subtitrări online", "字幕" to "Subtitrări",
        "音轨" to "Pista audio", "媒体信息" to "Informații media", "播放速度" to "Viteza redării",
        "音频均衡器" to "Egalizator audio", "字幕延迟" to "Întârzierea subtitrărilor",
        "音频延迟" to "Întârzierea audio", "实时字幕" to "Subtitrări live", "实时 ASR" to "ASR live",
        "下载管理" to "Descărcări", "应用图标" to "Pictograma aplicației",
        "通知样式" to "Stilul notificărilor", "配置存储位置" to "Locația stocării configurației",
        "Lua 脚本" to "Scripturi Lua", "WebDAV 备份与恢复" to "Backup și restaurare WebDAV",
        "服务器地址" to "Adresa serverului", "用户名" to "Nume de utilizator", "密码" to "Parolă",
        "名称" to "Nume", "本地音乐" to "Muzică locală", "本地网络" to "Rețea locală",
        "隐私文件夹" to "Dosare private", "媒体库" to "Bibliotecă", "视频" to "Videoclipuri",
        "音乐" to "Muzică", "网络" to "Rețea", "我的" to "Profil", "主字幕" to "Subtitrare principală",
        "字幕设置" to "Stilul subtitrărilor", "翻译字幕" to "Tradu subtitrările",
        "选择分集" to "Alege episodul", "书签" to "Marcaje", "视频剪辑" to "Decupează videoclipul",
        "投屏" to "Transmite", "解码器" to "Decodor", "屏幕旋转" to "Rotește ecranul",
        "壁纸" to "Fundal", "主题" to "Temă", "译文" to "Traducere", "双语" to "Bilingv",
        "实时 ASR：关" to "ASR live: Oprit", "实时 ASR：开" to "ASR live: Pornit",
        "标题 A → Z" to "Titlu A → Z", "标题 Z → A" to "Titlu Z → A",
        "日期（最新）" to "Data (cele mai recente)", "大小（最大）" to "Dimensiune (cea mai mare)",
        "视频数量最多" to "Cele mai multe videoclipuri", "最近添加" to "Adăugat recent",
        "编辑 mpv.conf" to "Editează mpv.conf", "编辑 input.conf" to "Editează input.conf",
        "移除" to "Elimină", "创建" to "Creează", "继续" to "Reia", "删除歌单" to "Șterge playlistul",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Descarcă mai întâi un model ASR offline în „Subtitrări și traducere AI”"
    )
    private val SWEDISH = mapOf(
        "关闭" to "Stäng", "取消" to "Avbryt", "返回" to "Tillbaka", "重置" to "Återställ",
        "保存" to "Spara", "删除" to "Ta bort", "添加" to "Lägg till", "搜索" to "Sök",
        "完成" to "Klar", "确认" to "Bekräfta", "播放" to "Spela upp", "暂停" to "Pausa",
        "上一首" to "Föregående", "下一首" to "Nästa", "设置" to "Inställningar", "排序" to "Sortera",
        "文件夹" to "Mappar", "列表" to "Lista", "网格" to "Rutnät", "文件" to "Filer", "树形" to "Träd",
        "自动" to "Automatiskt", "手动" to "Manuellt", "未知歌手" to "Okänd artist",
        "未知专辑" to "Okänt album", "未播放" to "Spelar inte", "播放列表" to "Spellistor",
        "在线歌词" to "Sångtexter online", "在线字幕" to "Undertexter online", "字幕" to "Undertexter",
        "音轨" to "Ljudspår", "媒体信息" to "Mediainformation", "播放速度" to "Uppspelningshastighet",
        "音频均衡器" to "Ljudutjämnare", "字幕延迟" to "Undertextfördröjning",
        "音频延迟" to "Ljudfördröjning", "实时字幕" to "Undertexter i realtid",
        "实时 ASR" to "ASR i realtid", "下载管理" to "Nedladdningar", "应用图标" to "Appikon",
        "通知样式" to "Aviseringsstil", "配置存储位置" to "Plats för konfigurationslagring",
        "Lua 脚本" to "Lua-skript", "WebDAV 备份与恢复" to "WebDAV-säkerhetskopiering och återställning",
        "服务器地址" to "Serveradress", "用户名" to "Användarnamn", "密码" to "Lösenord",
        "名称" to "Namn", "本地音乐" to "Lokal musik", "本地网络" to "Lokalt nätverk",
        "隐私文件夹" to "Privata mappar", "媒体库" to "Mediebibliotek", "视频" to "Videor",
        "音乐" to "Musik", "网络" to "Nätverk", "我的" to "Profil", "主字幕" to "Huvudundertext",
        "字幕设置" to "Undertextstil", "翻译字幕" to "Översätt undertexter", "选择分集" to "Välj avsnitt",
        "书签" to "Bokmärken", "视频剪辑" to "Klipp video", "投屏" to "Casta", "解码器" to "Dekoder",
        "屏幕旋转" to "Rotera skärmen", "壁纸" to "Bakgrund", "主题" to "Tema", "译文" to "Översättning",
        "双语" to "Tvåspråkig", "实时 ASR：关" to "ASR i realtid: Av",
        "实时 ASR：开" to "ASR i realtid: På", "标题 A → Z" to "Titel A → Z",
        "标题 Z → A" to "Titel Z → A", "日期（最新）" to "Datum (senaste)",
        "大小（最大）" to "Storlek (störst)", "视频数量最多" to "Flest videor",
        "最近添加" to "Nyligen tillagt", "编辑 mpv.conf" to "Redigera mpv.conf",
        "编辑 input.conf" to "Redigera input.conf", "移除" to "Ta bort", "创建" to "Skapa",
        "继续" to "Återuppta", "删除歌单" to "Ta bort spellista",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Ladda först ner en offline-ASR-modell i \"AI-undertexter och översättning\""
    )
    private val THAI = mapOf(
        "关闭" to "ปิด", "取消" to "ยกเลิก", "返回" to "กลับ", "重置" to "รีเซ็ต",
        "保存" to "บันทึก", "删除" to "ลบ", "添加" to "เพิ่ม", "搜索" to "ค้นหา",
        "完成" to "เสร็จสิ้น", "确认" to "ยืนยัน", "播放" to "เล่น", "暂停" to "หยุดชั่วคราว",
        "上一首" to "ก่อนหน้า", "下一首" to "ถัดไป", "设置" to "การตั้งค่า", "排序" to "เรียงลำดับ",
        "文件夹" to "โฟลเดอร์", "列表" to "รายการ", "网格" to "ตาราง", "文件" to "ไฟล์", "树形" to "แผนผัง",
        "自动" to "อัตโนมัติ", "手动" to "ด้วยตนเอง", "未知歌手" to "ศิลปินที่ไม่รู้จัก",
        "未知专辑" to "อัลบั้มที่ไม่รู้จัก", "未播放" to "ไม่ได้เล่น", "播放列表" to "เพลย์ลิสต์",
        "在线歌词" to "เนื้อเพลงออนไลน์", "在线字幕" to "คำบรรยายออนไลน์", "字幕" to "คำบรรยาย",
        "音轨" to "แทร็กเสียง", "媒体信息" to "ข้อมูลสื่อ", "播放速度" to "ความเร็วการเล่น",
        "音频均衡器" to "อีควอไลเซอร์เสียง", "字幕延迟" to "ความหน่วงคำบรรยาย",
        "音频延迟" to "ความหน่วงเสียง", "实时字幕" to "คำบรรยายสด", "实时 ASR" to "ASR สด",
        "下载管理" to "การจัดการดาวน์โหลด", "应用图标" to "ไอคอนแอป", "通知样式" to "รูปแบบการแจ้งเตือน",
        "配置存储位置" to "ตำแหน่งจัดเก็บการกำหนดค่า", "Lua 脚本" to "สคริปต์ Lua",
        "WebDAV 备份与恢复" to "สำรองและกู้คืน WebDAV", "服务器地址" to "ที่อยู่เซิร์ฟเวอร์",
        "用户名" to "ชื่อผู้ใช้", "密码" to "รหัสผ่าน", "名称" to "ชื่อ", "本地音乐" to "เพลงในเครื่อง",
        "本地网络" to "เครือข่ายท้องถิ่น", "隐私文件夹" to "โฟลเดอร์ส่วนตัว", "媒体库" to "คลังสื่อ",
        "视频" to "วิดีโอ", "音乐" to "เพลง", "网络" to "เครือข่าย", "我的" to "โปรไฟล์",
        "主字幕" to "คำบรรยายหลัก", "字幕设置" to "รูปแบบคำบรรยาย", "翻译字幕" to "แปลคำบรรยาย",
        "选择分集" to "เลือกตอน", "书签" to "บุ๊กมาร์ก", "视频剪辑" to "ตัดวิดีโอ", "投屏" to "แคสต์",
        "解码器" to "ตัวถอดรหัส", "屏幕旋转" to "หมุนหน้าจอ", "壁纸" to "วอลเปเปอร์",
        "主题" to "ธีม", "译文" to "คำแปล", "双语" to "สองภาษา", "实时 ASR：关" to "ASR สด: ปิด",
        "实时 ASR：开" to "ASR สด: เปิด", "标题 A → Z" to "ชื่อเรื่อง A → Z",
        "标题 Z → A" to "ชื่อเรื่อง Z → A", "日期（最新）" to "วันที่ (ใหม่สุด)",
        "大小（最大）" to "ขนาด (ใหญ่สุด)", "视频数量最多" to "วิดีโอมากที่สุด",
        "最近添加" to "เพิ่งเพิ่ม", "编辑 mpv.conf" to "แก้ไข mpv.conf",
        "编辑 input.conf" to "แก้ไข input.conf", "移除" to "นำออก", "创建" to "สร้าง",
        "继续" to "ดำเนินการต่อ", "删除歌单" to "ลบเพลย์ลิสต์",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "ดาวน์โหลดโมเดล ASR ออฟไลน์ก่อนใน \"คำบรรยายและแปลด้วย AI\""
    )
    private val TURKISH = mapOf(
        "关闭" to "Kapat", "取消" to "İptal", "返回" to "Geri", "重置" to "Sıfırla",
        "保存" to "Kaydet", "删除" to "Sil", "添加" to "Ekle", "搜索" to "Ara",
        "完成" to "Tamam", "确认" to "Onayla", "播放" to "Oynat", "暂停" to "Duraklat",
        "上一首" to "Önceki", "下一首" to "Sonraki", "设置" to "Ayarlar", "排序" to "Sırala",
        "文件夹" to "Klasörler", "列表" to "Liste", "网格" to "Izgara", "文件" to "Dosyalar", "树形" to "Ağaç",
        "自动" to "Otomatik", "手动" to "El ile", "未知歌手" to "Bilinmeyen sanatçı",
        "未知专辑" to "Bilinmeyen albüm", "未播放" to "Oynatılmıyor", "播放列表" to "Oynatma listeleri",
        "在线歌词" to "Çevrimiçi şarkı sözleri", "在线字幕" to "Çevrimiçi altyazılar",
        "字幕" to "Altyazılar", "音轨" to "Ses parçası", "媒体信息" to "Medya bilgisi",
        "播放速度" to "Oynatma hızı", "音频均衡器" to "Ses ekolayzırı",
        "字幕延迟" to "Altyazı gecikmesi", "音频延迟" to "Ses gecikmesi",
        "实时字幕" to "Canlı altyazılar", "实时 ASR" to "Canlı ASR", "下载管理" to "İndirmeler",
        "应用图标" to "Uygulama simgesi", "通知样式" to "Bildirim stili",
        "配置存储位置" to "Yapılandırma depolama konumu", "Lua 脚本" to "Lua betikleri",
        "WebDAV 备份与恢复" to "WebDAV yedekleme ve geri yükleme", "服务器地址" to "Sunucu adresi",
        "用户名" to "Kullanıcı adı", "密码" to "Parola", "名称" to "Ad", "本地音乐" to "Yerel müzik",
        "本地网络" to "Yerel ağ", "隐私文件夹" to "Özel klasörler", "媒体库" to "Kitaplık",
        "视频" to "Videolar", "音乐" to "Müzik", "网络" to "Ağ", "我的" to "Profil",
        "主字幕" to "Ana altyazı", "字幕设置" to "Altyazı stili", "翻译字幕" to "Altyazıları çevir",
        "选择分集" to "Bölüm seç", "书签" to "Yer imleri", "视频剪辑" to "Videoyu kırp",
        "投屏" to "Yayınla", "解码器" to "Kod çözücü", "屏幕旋转" to "Ekranı döndür",
        "壁纸" to "Duvar kağıdı", "主题" to "Tema", "译文" to "Çeviri", "双语" to "İki dilli",
        "实时 ASR：关" to "Canlı ASR: Kapalı", "实时 ASR：开" to "Canlı ASR: Açık",
        "标题 A → Z" to "Başlık A → Z", "标题 Z → A" to "Başlık Z → A",
        "日期（最新）" to "Tarih (en yeni)", "大小（最大）" to "Boyut (en büyük)",
        "视频数量最多" to "En çok video", "最近添加" to "Son eklenen",
        "编辑 mpv.conf" to "mpv.conf dosyasını düzenle", "编辑 input.conf" to "input.conf dosyasını düzenle",
        "移除" to "Kaldır", "创建" to "Oluştur", "继续" to "Devam et", "删除歌单" to "Oynatma listesini sil",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Önce \"AI altyazıları ve çeviri\" bölümünde çevrimdışı bir ASR modeli indirin"
    )
    private val UKRAINIAN = mapOf(
        "关闭" to "Закрити", "取消" to "Скасувати", "返回" to "Назад", "重置" to "Скинути",
        "保存" to "Зберегти", "删除" to "Видалити", "添加" to "Додати", "搜索" to "Пошук",
        "完成" to "Готово", "确认" to "Підтвердити", "播放" to "Відтворити", "暂停" to "Пауза",
        "上一首" to "Попередній", "下一首" to "Наступний", "设置" to "Налаштування", "排序" to "Сортування",
        "文件夹" to "Папки", "列表" to "Список", "网格" to "Сітка", "文件" to "Файли", "树形" to "Дерево",
        "自动" to "Авто", "手动" to "Вручну", "未知歌手" to "Невідомий виконавець",
        "未知专辑" to "Невідомий альбом", "未播放" to "Не відтворюється", "播放列表" to "Плейлисти",
        "在线歌词" to "Тексти пісень онлайн", "在线字幕" to "Онлайн-субтитри", "字幕" to "Субтитри",
        "音轨" to "Аудіодоріжка", "媒体信息" to "Відомості про медіа", "播放速度" to "Швидкість відтворення",
        "音频均衡器" to "Еквалайзер", "字幕延迟" to "Затримка субтитрів", "音频延迟" to "Затримка звуку",
        "实时字幕" to "Субтитри в реальному часі", "实时 ASR" to "ASR у реальному часі",
        "下载管理" to "Завантаження", "应用图标" to "Значок застосунку", "通知样式" to "Стиль сповіщень",
        "配置存储位置" to "Розташування сховища конфігурації", "Lua 脚本" to "Скрипти Lua",
        "WebDAV 备份与恢复" to "Резервне копіювання та відновлення WebDAV", "服务器地址" to "Адреса сервера",
        "用户名" to "Ім'я користувача", "密码" to "Пароль", "名称" to "Назва",
        "本地音乐" to "Локальна музика", "本地网络" to "Локальна мережа", "隐私文件夹" to "Приватні папки",
        "媒体库" to "Медіатека", "视频" to "Відео", "音乐" to "Музика", "网络" to "Мережа",
        "我的" to "Профіль", "主字幕" to "Основні субтитри", "字幕设置" to "Стиль субтитрів",
        "翻译字幕" to "Перекласти субтитри", "选择分集" to "Вибрати серію", "书签" to "Закладки",
        "视频剪辑" to "Обрізати відео", "投屏" to "Трансляція", "解码器" to "Декодер",
        "屏幕旋转" to "Повернути екран", "壁纸" to "Шпалери", "主题" to "Тема", "译文" to "Переклад",
        "双语" to "Двомовний", "实时 ASR：关" to "ASR у реальному часі: вимк.",
        "实时 ASR：开" to "ASR у реальному часі: увімк.", "标题 A → Z" to "Назва A → Z",
        "标题 Z → A" to "Назва Z → A", "日期（最新）" to "Дата (спочатку нові)",
        "大小（最大）" to "Розмір (спочатку більші)", "视频数量最多" to "Найбільше відео",
        "最近添加" to "Нещодавно додані", "编辑 mpv.conf" to "Редагувати mpv.conf",
        "编辑 input.conf" to "Редагувати input.conf", "移除" to "Прибрати", "创建" to "Створити",
        "继续" to "Продовжити", "删除歌单" to "Видалити плейлист",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Спершу завантажте офлайн-модель ASR у розділі «ШІ-субтитри та переклад»"
    )
    private val VIETNAMESE = mapOf(
        "关闭" to "Đóng", "取消" to "Hủy", "返回" to "Quay lại", "重置" to "Đặt lại",
        "保存" to "Lưu", "删除" to "Xóa", "添加" to "Thêm", "搜索" to "Tìm kiếm",
        "完成" to "Xong", "确认" to "Xác nhận", "播放" to "Phát", "暂停" to "Tạm dừng",
        "上一首" to "Trước", "下一首" to "Tiếp theo", "设置" to "Cài đặt", "排序" to "Sắp xếp",
        "文件夹" to "Thư mục", "列表" to "Danh sách", "网格" to "Lưới", "文件" to "Tệp", "树形" to "Cây",
        "自动" to "Tự động", "手动" to "Thủ công", "未知歌手" to "Nghệ sĩ không xác định",
        "未知专辑" to "Album không xác định", "未播放" to "Không phát", "播放列表" to "Danh sách phát",
        "在线歌词" to "Lời bài hát trực tuyến", "在线字幕" to "Phụ đề trực tuyến", "字幕" to "Phụ đề",
        "音轨" to "Bản âm thanh", "媒体信息" to "Thông tin phương tiện", "播放速度" to "Tốc độ phát",
        "音频均衡器" to "Bộ cân bằng âm thanh", "字幕延迟" to "Độ trễ phụ đề",
        "音频延迟" to "Độ trễ âm thanh", "实时字幕" to "Phụ đề trực tiếp", "实时 ASR" to "ASR trực tiếp",
        "下载管理" to "Quản lý tải xuống", "应用图标" to "Biểu tượng ứng dụng",
        "通知样式" to "Kiểu thông báo", "配置存储位置" to "Vị trí lưu cấu hình",
        "Lua 脚本" to "Tập lệnh Lua", "WebDAV 备份与恢复" to "Sao lưu và khôi phục WebDAV",
        "服务器地址" to "Địa chỉ máy chủ", "用户名" to "Tên người dùng", "密码" to "Mật khẩu",
        "名称" to "Tên", "本地音乐" to "Nhạc cục bộ", "本地网络" to "Mạng cục bộ",
        "隐私文件夹" to "Thư mục riêng tư", "媒体库" to "Thư viện", "视频" to "Video", "音乐" to "Nhạc",
        "网络" to "Mạng", "我的" to "Hồ sơ", "主字幕" to "Phụ đề chính", "字幕设置" to "Kiểu phụ đề",
        "翻译字幕" to "Dịch phụ đề", "选择分集" to "Chọn tập", "书签" to "Dấu trang",
        "视频剪辑" to "Cắt video", "投屏" to "Truyền phát", "解码器" to "Bộ giải mã",
        "屏幕旋转" to "Xoay màn hình", "壁纸" to "Hình nền", "主题" to "Chủ đề", "译文" to "Bản dịch",
        "双语" to "Song ngữ", "实时 ASR：关" to "ASR trực tiếp: Tắt", "实时 ASR：开" to "ASR trực tiếp: Bật",
        "标题 A → Z" to "Tiêu đề A → Z", "标题 Z → A" to "Tiêu đề Z → A",
        "日期（最新）" to "Ngày (mới nhất)", "大小（最大）" to "Kích thước (lớn nhất)",
        "视频数量最多" to "Nhiều video nhất", "最近添加" to "Mới thêm gần đây",
        "编辑 mpv.conf" to "Chỉnh sửa mpv.conf", "编辑 input.conf" to "Chỉnh sửa input.conf",
        "移除" to "Xóa bỏ", "创建" to "Tạo", "继续" to "Tiếp tục", "删除歌单" to "Xóa danh sách phát",
        "请先在「AI 字幕与翻译」中下载离线 ASR 模型" to
            "Trước tiên hãy tải xuống mô hình ASR ngoại tuyến trong \"Phụ đề và dịch thuật AI\""
    )

    internal val CORE_SOURCE_KEYS: Set<String> = GERMAN.keys

    fun update(tag: String) {
        this.tag = tag
    }

    private fun effectiveTag(): String =
        tag.ifBlank { Locale.getDefault().toLanguageTag() }.lowercase(Locale.ROOT)

    private fun isTraditional(): Boolean {
        val effective = effectiveTag()
        return effective.startsWith("zh-tw") || effective.startsWith("zh-hk") ||
            effective.startsWith("zh-hant") || effective.contains("-tw") ||
            effective.contains("-hk") || effective.contains("-hant")
    }

    fun isChinese(): Boolean = effectiveTag().startsWith("zh")

    /** 按 NeoL10n.Script 名称查找核心译文；无译文返回 null。 */
    fun lookup(scriptName: String, zh: String): String? = when (scriptName) {
        "GERMAN" -> GERMAN[zh]
        "JAPANESE" -> JAPANESE[zh]
        "FRENCH" -> FRENCH[zh]
        "SPANISH" -> SPANISH[zh]
        "RUSSIAN" -> RUSSIAN[zh]
        "PORTUGUESE" -> PORTUGUESE[zh]
        "ITALIAN" -> ITALIAN[zh]
        "KOREAN" -> KOREAN[zh]
        "ARABIC" -> ARABIC[zh]
        "BENGALI" -> BENGALI[zh]
        "DANISH" -> DANISH[zh]
        "HINDI" -> HINDI[zh]
        "HUNGARIAN" -> HUNGARIAN[zh]
        "INDONESIAN" -> INDONESIAN[zh]
        "DUTCH" -> DUTCH[zh]
        "POLISH" -> POLISH[zh]
        "ROMANIAN" -> ROMANIAN[zh]
        "SWEDISH" -> SWEDISH[zh]
        "THAI" -> THAI[zh]
        "TURKISH" -> TURKISH[zh]
        "UKRAINIAN" -> UKRAINIAN[zh]
        "VIETNAMESE" -> VIETNAMESE[zh]
        else -> null
    }

    private fun langCode(): String = effectiveTag().substringBefore('-')

    fun t(zh: String, en: String): String = when (langCode()) {
        "zh" -> if (isTraditional()) TraditionalChinese.convert(zh, effectiveTag()) else zh
        "de" -> GERMAN[zh] ?: en
        "ja" -> JAPANESE[zh] ?: en
        "fr" -> FRENCH[zh] ?: en
        "es" -> SPANISH[zh] ?: en
        "ru" -> RUSSIAN[zh] ?: en
        "pt" -> PORTUGUESE[zh] ?: en
        "it" -> ITALIAN[zh] ?: en
        "ko" -> KOREAN[zh] ?: en
        "ar" -> ARABIC[zh] ?: en
        "bn" -> BENGALI[zh] ?: en
        "da" -> DANISH[zh] ?: en
        "hi" -> HINDI[zh] ?: en
        "hu" -> HUNGARIAN[zh] ?: en
        "id" -> INDONESIAN[zh] ?: en
        "nl" -> DUTCH[zh] ?: en
        "pl" -> POLISH[zh] ?: en
        "ro" -> ROMANIAN[zh] ?: en
        "sv" -> SWEDISH[zh] ?: en
        "th" -> THAI[zh] ?: en
        "tr" -> TURKISH[zh] ?: en
        "uk" -> UKRAINIAN[zh] ?: en
        "vi" -> VIETNAMESE[zh] ?: en
        else -> en
    }
}

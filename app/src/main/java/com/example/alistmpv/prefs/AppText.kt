package com.example.alistmpv.prefs

import java.util.Locale

/**
 * 无 Context 场景（domain / repository / service）的中英文案选择，跟随应用内语言设置。
 * 语言标签由 [AppLocale.wrap] 在 Activity 创建时写入；未写入时回退系统语言。
 */
object AppText {
    @Volatile
    private var tag: String = ""

    /** 核心 UI 文案的德/日/法/西译文（key 为简体中文源串），用于 L(zh, en) / AppText.t 的优先查表。 */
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

    fun update(tag: String) {
        this.tag = tag
    }

    fun isChinese(): Boolean {
        val effective = tag.ifBlank { Locale.getDefault().toLanguageTag() }.lowercase(Locale.ROOT)
        return effective.startsWith("zh")
    }

    /** 按 NeoL10n.Script 名称查找德/日/法/西核心译文；无译文返回 null。 */
    fun lookup(scriptName: String, zh: String): String? = when (scriptName) {
        "GERMAN" -> GERMAN[zh]
        "JAPANESE" -> JAPANESE[zh]
        "FRENCH" -> FRENCH[zh]
        "SPANISH" -> SPANISH[zh]
        else -> null
    }

    private fun langCode(): String {
        val effective = tag.ifBlank { Locale.getDefault().toLanguageTag() }.lowercase(Locale.ROOT)
        return effective.substringBefore('-')
    }

    fun t(zh: String, en: String): String = when (langCode()) {
        "zh" -> zh
        "de" -> GERMAN[zh] ?: en
        "ja" -> JAPANESE[zh] ?: en
        "fr" -> FRENCH[zh] ?: en
        "es" -> SPANISH[zh] ?: en
        else -> en
    }
}
